package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Diable;
import fightingarts.FightingArts;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Clip;
import fightingarts.client.AnimationRenderer.LegCycle;
import fightingarts.client.AnimationRenderer.Pose;
import fightingarts.client.AnimationRenderer.PoseTransition;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import static fightingarts.Diable.*;

/**
 * Escolhe qual clipe toca em cada quadro. Aqui quem luta e a perna, entao quase todo golpe pega o corpo inteiro. So os dois primeiros
 * cliques, andando, deixam a outra perna seguir o proprio ciclo. Toda troca de clipe e misturada.
 */
public final class DiableAnimation {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final List<String> LEGS = List.of("right_leg", "left_leg");
    private static final List<String> ARMS = List.of("right_arm", "left_arm", "right_item", "left_item");
    private static final Map<String, Clip> CLIPS = new HashMap<>();
    static final Map<String, JsonObject> RIG = new LinkedHashMap<>();
    private static final Map<AbstractClientPlayer, LegCycle> CYCLES = new WeakHashMap<>();
    private static final Map<AbstractClientPlayer, Playback> BODY = new WeakHashMap<>(), HANDS = new WeakHashMap<>();
    private static final Map<AbstractClientPlayer, Stage> GAITS = new WeakHashMap<>();
    private static final Map<AbstractClientPlayer, Move> MOVES = new WeakHashMap<>();

    private record Playback(String source, double tick, Pose pose, PoseTransition transition) {}
    private record Stage(String name, double start) {}
    /** Clipe da ultima acao. Toca ate o fim mesmo quando a acao ja acabou. */
    record Move(String clip, long start) {}

    private DiableAnimation() {}

    private static JsonObject resource(String name) throws java.io.IOException {
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name + ".json");
        try (var reader = new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static void load() {
        if (!CLIPS.isEmpty()) return;
        try {
            for (var raw : resource("styles/diable_rig").getAsJsonArray("groups")) {
                var g = raw.getAsJsonObject();
                RIG.put(g.get("name").getAsString(), g);
            }
            for (var e : resource("animations/diable").getAsJsonObject("animations").entrySet())
                CLIPS.put(e.getKey().substring(3), Clip.read(e.getValue().getAsJsonObject()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("diable rig", e);
        }
    }

    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(CLIPS.getOrDefault(name, CLIPS.get("idle")), RIG);
    }

    static void jump(AbstractClientPlayer actor, boolean right) {
        CYCLES.computeIfAbsent(actor, p -> new LegCycle()).leadJump(right);
    }

    /** Acao do servidor -> nome do clipe em tools/art/diable_poses.py. */
    static String clip(int action, int combo, boolean awake) {
        return switch (action) {
            case 0 -> null;
            case BASIC -> "hit" + combo;
            case LEAP -> combo == 0 ? "leap" : combo % 2 == 1 ? "sky1" : "sky2";
            case DIVE -> "dive";
            case DIVE_LAND -> "dive_land";
            case STOMP -> "skill2_land";
            case BURST -> "skill7_hit";
            default -> "skill" + action + (awake && action <= HACHIS ? "_awake" : "");
        };
    }

    /** Guarda qual clipe o aviso do servidor comeca. */
    static void observe(AbstractClientPlayer p, Status s) {
        String clip = clip(s.action(), s.combo(), awake(p));
        if (clip != null) MOVES.put(p, new Move(clip, s.start()));
        else {
            // O salto que pousa larga a pose na hora.
            var last = MOVES.get(p);
            if (last != null && held(last.clip)) MOVES.remove(p);
        }
    }

    static void forget(AbstractClientPlayer p) {
        MOVES.remove(p);
    }

    /** Clipes que esperam o servidor dizer que acabou: salto, chute no ar, mergulho e os mortais. */
    private static boolean held(String clip) { return clip.equals("leap") || clip.startsWith("sky") || clip.equals("dive") || clip.equals("skill2") || clip.equals("skill2_awake"); }

    /** Andando, os dois primeiros cliques usam a versao de frente, e so a perna que chuta sai do ciclo. */
    private static boolean running(String clip, boolean moving) { return moving && (clip.equals("hit1") || clip.equals("hit2")); }

    static Clip raw(String clip) { load(); return CLIPS.get(clip); }

    private static boolean awake(AbstractClientPlayer p) {
        var s = AnimationRenderer.STATES.get(p.getUUID());
        return s != null && s.mode() == fightingarts.StyleMode.AWAKENED;
    }

    /** O clipe que toca agora, ou null. Um golpe passa na frente da pose em que o corpo pega fogo. */
    static Move current(AbstractClientPlayer p, double now) {
        var move = struck(p, now);
        if (move != null) return move;
        var k = DiableClient.state(p);
        if (k == null || k.hell() == 0 || k.action() != 0) return null;
        double t = (now - k.hell()) / 20;
        return t < 0 || t >= CLIPS.get("hell").length() ? null : new Move("hell", k.hell());
    }

    private static Move struck(AbstractClientPlayer p, double now) {
        load();
        var move = MOVES.get(p);
        if (move == null) return null;
        double t = (now - move.start) / 20;
        boolean held = held(move.clip);
        return t < -.1 || !held && t >= CLIPS.get(move.clip).length() || t > 9 ? null : move;
    }

    private static Pose frame(AbstractClientPlayer p, StyleState s, float partial, boolean fp) {
        load();
        double now = p.level().getGameTime() + (double) partial;
        double age = Math.max(0, now - s.phaseStart()) / 20;
        double dx = p.getX() - p.xo, dz = p.getZ() - p.zo, speed = Math.hypot(dx, dz);
        boolean moving = speed > .014, air = AnimationRenderer.usesAirPose(p, fp);
        String transition = EnxadaAnimationTiming.transition(s.phase(), s.mode());
        if (transition != null && age >= CLIPS.get(transition).length() && !s.phase().equals("SHEATHING")) transition = null;
        boolean acting = s.phase().equals("ACTIVE");
        String gait = moving ? AnimationRenderer.walkingGait(p, dx, dz).substring(3) : null;
        var cycle = CYCLES.computeIfAbsent(p, x -> new LegCycle());
        double step = AnimationRenderer.wrapCycle(cycle.phase());
        // A perna que estava na frente quando parou de andar continua na frente.
        boolean burning = s.mode() == fightingarts.StyleMode.AWAKENED && acting && !p.isCrouching() && !p.isInWater();
        // Desperto e parado, ele fica na pose do cartaz: mao no bolso e a perna em brasa levantada.
        String rest = burning ? "idle_awake" : (p.isCrouching() ? "idle_crouch" : "idle") + (step >= .17 && step < .55 ? "2" : "");
        String name = fp ? "fp_" + AnimationRenderer.firstPersonGait(p, moving, p.isSprinting()) : moving ? gait : rest;
        if (air) name = (fp ? "fp_" : "") + (p.getDeltaMovement().y > .015 ? "jump" : p.fallDistance > 2 ? "fall_loop" : "fall");
        Stage stage = null;
        if (fp) {
            stage = GAITS.get(p);
            if (stage == null || !name.equals(stage.name) || now < stage.start) GAITS.put(p, stage = new Stage(name, now));
        }
        double time = fp ? (now - stage.start) / 20 : now / 20;
        Pose pose = CLIPS.getOrDefault(name, CLIPS.get(fp ? "fp_idle" : "idle")).sample(time);

        if (!fp && (transition == null || AnimationRenderer.keepsLegMotion(s.phase()))) {
            cycle.update(now, air, air && gait == null ? "walk" : gait, speed, p.getAbilities().flying, CLIPS, "_legs");
            Clip track = cycle.gait() == null ? null : CLIPS.get(cycle.gait());
            double landed = AnimationRenderer.landingAge(p, now);
            if (track != null && (moving || air)) {
                double at = AnimationRenderer.wrapCycle(cycle.phase()) * track.length();
                if (moving && !air) pose = track.sample(at);
                else take(pose, CLIPS.get(cycle.gait() + "_legs").sample(at), LEGS);
            }
            if (transition == null && !air && landed >= 0 && landed < 1.5) {
                name = AnimationRenderer.walkingLanding(p, (long) now, speed) ? "fall_ground_walk_transition" : "fall_ground";
                pose = pose.mix(CLIPS.get(name).sampleOnce(landed), (float) ease((1.5 - landed) / .25));
            }
        }
        if (transition != null) {
            name = transition;
            if (!fp) {
                boolean walking = AnimationRenderer.keepsLegMotion(s.phase()) && (moving || air);
                Pose scene = CLIPS.get(walking ? transition + "_upper" : transition).sampleOnce(age);
                over(pose, scene, walking, false, walking);
            } else pose = CLIPS.getOrDefault("fp_" + transition, CLIPS.get("fp_idle")).sampleOnce(age);
        }
        Move move = acting ? current(p, now) : null;
        if (move != null) {
            double t = Math.max(0, CombatFeedbackClient.poseTick(p.getUUID(), now, move.start) - move.start) / 20;
            // Andando, a pose de pegar fogo so usa o tronco, e as pernas seguem o passo.
            boolean run = running(move.clip, moving), apart = run || move.clip.equals("hell") && (moving || air);
            if (fp) {
                pose = CLIPS.getOrDefault("fp_" + move.clip, CLIPS.get("fp_idle")).sampleOnce(t);
                name = "fp_" + move.clip + "@" + move.start;
            } else {
                Pose kick = CLIPS.get(run ? move.clip + "_run" : move.clip).sampleOnce(t);
                over(pose, kick, apart, p.isCrouching() && !air, moving && apart);
                if (run) take(pose, kick, List.of("right_leg"));
                name = move.clip + "@" + move.start + (apart ? "|" + gait : "");
            }
        }
        var guard = DefenseClient.pose(p, s);
        if (guard != null) {
            String prefix = fp ? "fp_defend_" : "defend_";
            var raised = AnimationRenderer.guardAnimation(guard, now, CLIPS.get(prefix + "start"), CLIPS.get(prefix + "loop"));
            float weight = AnimationRenderer.guardWeight(guard, now);
            if (raised != null) {
                for (String bone : ARMS) pose.blendChannels(raised, bone, weight);
                if (!fp) pose.blendChannels(raised, "body", weight, false, false);
                if (!fp) pose.blendChannels(raised, "head", weight, false, false);
            }
        }
        var history = fp ? HANDS : BODY;
        Playback previous = history.get(p);
        PoseTransition blend = null;
        // Um golpe acaba em tres ticks, entao o comeco dele nao pode derreter na pose anterior.
        double duration = move != null ? now - move.start < 4 ? 1.2 : 2.4 : 3;
        if (previous != null && now >= previous.tick && now - previous.tick < 15)
            blend = PoseTransition.between(name, now, previous.source, previous.pose, previous.transition, duration);
        if (blend != null) pose = blend.sample(pose, now, duration);
        history.put(p, new Playback(name, now, pose, blend));
        return pose;
    }

    private static void take(Pose pose, Pose from, List<String> bones) {
        for (String bone : bones) pose.overlayChannels(from, bone, Pose.ALL, Pose.ALL, Pose.ALL);
    }

    /** Andando, o golpe gira o tronco mas nao o desloca. Agachado, o tronco continua curvado. */
    private static void over(Pose pose, Pose action, boolean apart, boolean crouching, boolean stepping) {
        take(pose, action, ARMS);
        pose.overlayChannels(action, "body", crouching ? Pose.Y | Pose.Z : Pose.ALL, stepping || crouching ? 0 : Pose.ALL, Pose.ALL);
        pose.overlayChannels(action, "head", Pose.ALL, stepping ? 0 : Pose.ALL, Pose.ALL);
        if (apart) return;
        pose.overlayChannels(action, "root", Pose.ALL, Pose.ALL, Pose.ALL);
        take(pose, action, LEGS);
    }

    static void apply(PlayerModel<?> model, AbstractClientPlayer p, StyleState s, float partial) {
        if (s.phase().equals("OFF")) return;
        AnimationRenderer.tickMotion(p);
        var pose = frame(p, s, partial, false);
        boolean active = s.phase().equals("ACTIVE");
        if (active) {
            boolean flip = pose.rotation().containsKey("root") && Math.abs(pose.transform("root")[3]) > 30;
            float[] trunk = pose.transform("body");
            var level = new Quaternionf().rotationZYX((float) Math.toRadians(trunk[5]), (float) Math.toRadians(trunk[4]), (float) Math.toRadians(trunk[3])).invert().getEulerAnglesZYX(new org.joml.Vector3f());
            // Os olhos ficam no inimigo enquanto o tronco se dobra.
            // Num golpe de corpo inteiro o clipe ja diz para onde a cabeca olha.
            var move = current(p, p.level().getGameTime() + (double) partial);
            if (move == null || running(move.clip, Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) > .014)) pose.rotation().put("head", flip ? new float[]{0, 0, 0} : new float[]{(float) Math.toDegrees(level.x) * .8f, (float) Math.toDegrees(level.y), (float) Math.toDegrees(level.z) * .7f});
        }
        AnimationRenderer.apply(model, pose, active, RIG);
        if (active) {
            ConsumableClient.poseLeftArm(model, p, partial);
        }
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }

    public static boolean hand(RenderHandEvent event) {
        if (!DiableClient.equipped()) return false;
        var p = MC.player;
        if (event.getHand() != InteractionHand.MAIN_HAND || p.isInvisible()
                || !(MC.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer renderer)) return true;
        var model = renderer.getModel();
        var state = StyleClient.local();
        var frame = frame(p, state, event.getPartialTick(), true);
        var use = ConsumableClient.frame(p, event.getPartialTick());
        var pose = event.getPoseStack();
        for (boolean right : new boolean[]{true, false}) {
            if (!right && use != null && use.draw() > .4f) {
                FirstPersonStyleRenderer.renderConsumable(MC, p, model, event, use);
                continue;
            }
            String bone = right ? "right_arm" : "left_arm";
            float[] arm = frame.transform(bone), pivot = Clip.vec(RIG.get(bone).get("origin"));
            pose.pushPose();
            var at = new Matrix4f().translation((pivot[0] + arm[0]) / 16, (pivot[1] + arm[1] - 28) / 16, (pivot[2] + arm[2] - 3) / 16)
                    .rotateZYX((float) Math.toRadians(arm[5]), (float) Math.toRadians(arm[4]), (float) Math.toRadians(arm[3]));
            pose.mulPose(at);
            pose.pushPose();
            // A malha do braco e espelhada. Sem este passo a mao fica ao lado do cabo e nao em volta dele.
            float slim = SwordModel.slimHandOffset(p, !right);
            pose.translate(((right ? 2 : -2) + 2 * slim) / 16, 0, 0);
            pose.scale(arm[6], -arm[7], arm[8]);
            var skin = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(p.getSkin().texture()));
            FirstPersonStyleRenderer.renderDetached(right ? model.rightArm : model.leftArm, pose, skin, event.getPackedLight());
            FirstPersonStyleRenderer.renderDetached(right ? model.rightSleeve : model.leftSleeve, pose, skin, event.getPackedLight());
            pose.popPose();
            pose.popPose();
        }
        feet(event, p, model, state);
        return true;
    }

    /** O proprio pe entra na tela. t = ticks desde o comeco do golpe. */
    private static void feet(RenderHandEvent event, AbstractClientPlayer p, PlayerModel<?> model, StyleState state) {
        double now = p.level().getGameTime() + (double) event.getPartialTick();
        var move = state.phase().equals("ACTIVE") ? current(p, now) : null;
        if (move == null) return;
        double t = now - move.start;
        boolean awake = move.clip.endsWith("_awake");
        int a = awake ? 1 : 0;
        switch (move.clip) {
            case "hit1" -> foot(event, p, model, state, false, in(t, 1, 3, 6, 9), 0, 0, 6, 0);
            case "hit2" -> foot(event, p, model, state, false, in(t, .8, 3, 7, 10), -.04, .22, -4, 0);
            case "hit3" -> sweep(event, p, model, state, true, t, 3, 7.5);
            case "skill1", "skill1_awake" -> {
                int[] at = MOUTON_AT[a];
                foot(event, p, model, state, false, in(t, at[0] - 2, at[0], at[0] + 1.5, at[0] + 3), -.08, .18, 8, 0);
                sweep(event, p, model, state, true, t, at[1] - 2.2, at[1] + 2.5);
                foot(event, p, model, state, false, in(t, at[2] - 2, at[2], at[2] + 5, at[2] + 9), -.12, .06, 0, 0);
            }
            case "skill2", "skill2_awake" -> foot(event, p, model, state, false, in(t, CONCASSE_DOWN[a] - 4, CONCASSE_DOWN[a] - 1, 200, 201), -.14, t > CONCASSE_DOWN[a] ? -.10 : .30, 0, 0);
            case "skill2_land" -> foot(event, p, model, state, false, in(t, -1, 0, 4, 8), -.14, -.24, 0, 0);
            case "skill3", "skill3_awake" -> {
                barrage(event, p, model, state, a, t);
                foot(event, p, model, state, false, in(t, HACHIS_END[a] - 2, HACHIS_END[a], HACHIS_END[a] + 4, HACHIS_END[a] + 8), -.12, .08, 0, 0);
            }
            case "dive" -> foot(event, p, model, state, false, in(t, 0, 2.5, 200, 201), -.10, -.12, 0, 0);
            case "skill6" -> {
                double end = WHEEL_AT + WHEEL_STEP * WHEEL_KICKS;
                if (t > WHEEL_UP && t < end + 2) for (int i = 0; i < 2; i++) {
                    double w = (t - WHEEL_AT) / (WHEEL_STEP * 2) + i * .5, turn = (w - Math.floor(w)) * Math.TAU;
                    foot(event, p, model, state, i == 1, .80 + .20 * Math.cos(turn), i == 0 ? .02 : .06, .10 + .26 * Math.sin(turn), i == 0 ? 4 : -4, 0);
                }
                foot(event, p, model, state, false, in(t, GRILL_AT - 2, GRILL_AT, GRILL_AT + 5, GRILL_AT + 9), -.12, .02, 0, 0);
            }
            case "skill7_hit" -> foot(event, p, model, state, false, in(t, BURST_AT - 2.5, BURST_AT, BURST_AT + 14, BURST_AT + 20), -.12, .05, 0, 0);
            default -> {}
        }
    }

    /** Entra de a ate b, fica, e sai de c ate d. */
    private static double in(double t, double a, double b, double c, double d) { return ease((t - a) / (b - a)) * (1 - ease((t - c) / (d - c))); }

    /** O pe varre a tela de um lado ao outro. */
    private static void sweep(RenderHandEvent event, AbstractClientPlayer p, PlayerModel<?> model, StyleState state, boolean left, double t, double from, double to) {
        double k = (t - from) / (to - from);
        if (k <= 0 || k >= 1) return;
        // O giro dele vai da direita para a esquerda da tela.
        foot(event, p, model, state, left, Math.sin(Math.PI * Math.min(1, k * 1.05)), .75 - 1.5 * ease(k), .10, -58 + 116 * ease(k), 0);
    }

    /** A rajada vista dos olhos dele: as pernas entram por todos os lados e fecham no alvo. */
    private static void barrage(RenderHandEvent event, AbstractClientPlayer p, PlayerModel<?> model, StyleState state, int a, double t) {
        double now = p.level().getGameTime() + (double) event.getPartialTick();
        double burn = DiableModel.burn(p, state, DiableClient.state(p), true, now);
        int blue = DiableClient.tone(p, state, now) == AZURE ? 1 : 0;
        var stack = event.getPoseStack();
        for (int i = 0; i < DiableModel.LEGS[a]; i++) {
            var k = DiableModel.kick(i * 2, a, t);
            if (k == null || k.seen() <= .03) continue;
            // Elas entram por todas as bordas da tela e apontam para a mira. As pontas param antes, e o meio fica livre.
            double r = Math.max(.05, Math.hypot(k.across(), k.high())), ex = k.across() / r, ey = k.high() / r;
            var hip = new org.joml.Vector3f((float) (1.30 * ex), (float) (1.02 * ey - .06), -.40f);
            var way = new org.joml.Vector3f((float) (.42 * k.across() + .10 * ex), (float) (.34 * k.high() + .08 * ey), -1.75f).sub(hip);
            float full = way.length(), tall = (float) (.91 * (.9 + 1.15 * k.reach()));
            way.normalize();
            float out = (float) (full * (.45 + .55 * k.reach())) - .75f * tall;
            stack.pushPose();
            stack.translate(hip.x + way.x * out, hip.y + way.y * out, hip.z + way.z * out);
            stack.mulPose(new Quaternionf().rotationTo(new org.joml.Vector3f(0, -1, 0), way));
            stack.scale(.68f, -tall, .68f);
            int color = (int) (255 * Math.min(1, k.seen() * 1.1)) << 24 | 0xffffff;
            var skin = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(p.getSkin().texture()));
            FirstPersonStyleRenderer.renderDetached(model.rightLeg, stack, skin, event.getPackedLight(), color);
            FirstPersonStyleRenderer.renderDetached(model.rightPants, stack, skin, event.getPackedLight(), color);
            if (burn > .01) DiableModel.foot(stack, event.getMultiBufferSource(), burn, blue, now + i * 3, k.seen());
            stack.popPose();
        }
    }

    private static void foot(RenderHandEvent event, AbstractClientPlayer p, PlayerModel<?> model, StyleState state, boolean left, double reach, double across, double high, double turn, double deep) {
        if (reach <= .02) return;
        double now = p.level().getGameTime() + (double) event.getPartialTick();
        var stack = event.getPoseStack();
        stack.pushPose();
        stack.translate((left ? -.10 : .22) - .09 * reach + across * .7, -.95 + (.62 + high) * reach, -.30 - .14 * reach - deep);
        stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) turn));
        stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float) (25 + 72 * reach)));
        stack.scale(.91f, -.91f, .91f);
        var skin = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(p.getSkin().texture()));
        FirstPersonStyleRenderer.renderDetached(left ? model.leftLeg : model.rightLeg, stack, skin, event.getPackedLight());
        FirstPersonStyleRenderer.renderDetached(left ? model.leftPants : model.rightPants, stack, skin, event.getPackedLight());
        double burn = DiableModel.burn(p, state, DiableClient.state(p), !left, now);
        if (burn > .01) DiableModel.foot(stack, event.getMultiBufferSource(), burn, DiableClient.tone(p, state, now) == AZURE ? 1 : 0, now, 1);
        stack.popPose();
    }
}
