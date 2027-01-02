package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Boxe;
import fightingarts.FightingArts;
import fightingarts.StyleService;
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
import static fightingarts.Boxe.*;

/**
 * Escolhe qual clipe toca em cada quadro. A forca do boxe sai do chao, entao todo golpe pega o corpo inteiro. So os cliques e a
 * barragem, andando, deixam as pernas no proprio passo. Toda troca de clipe e misturada.
 */
public final class BoxeAnimation {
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

    private BoxeAnimation() {}

    private static JsonObject resource(String name) throws java.io.IOException {
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name + ".json");
        try (var reader = new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static void load() {
        if (!CLIPS.isEmpty()) return;
        try {
            for (var raw : resource("styles/boxe_rig").getAsJsonArray("groups")) {
                var g = raw.getAsJsonObject();
                RIG.put(g.get("name").getAsString(), g);
            }
            for (var e : resource("animations/boxe").getAsJsonObject("animations").entrySet())
                CLIPS.put(e.getKey().substring(3), Clip.read(e.getValue().getAsJsonObject()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("boxe rig", e);
        }
    }

    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(CLIPS.getOrDefault(name, CLIPS.get("idle")), RIG);
    }

    static void jump(AbstractClientPlayer actor, boolean right) {
        CYCLES.computeIfAbsent(actor, p -> new LegCycle()).leadJump(right);
    }

    /** Acao do servidor -> nome do clipe em tools/art/boxe_poses.py. */
    static String clip(int action, int combo, boolean awake) {
        return switch (action) {
            case 0 -> null;
            case BASIC -> "hit" + combo;
            case DASH -> "leap";
            case SMASH -> "dive";
            case GAZELLE -> "dive_land";
            case RISE_LAND -> "skill1_land";
            // As teclas 1 a 3 tem um clipe desperto. As outras so existem no Despertado.
            default -> "skill" + action + (awake && action <= 3 ? "_awake" : "");
        };
    }

    /** Guarda qual clipe o aviso do servidor comeca. */
    static void observe(AbstractClientPlayer p, Status s) {
        String clip = clip(s.action(), s.combo(), awake(p));
        if (clip != null) MOVES.put(p, new Move(clip, s.start()));
        else {
            // Quem para no meio larga a pose na hora.
            var last = MOVES.get(p);
            if (last != null && held(last.clip)) MOVES.remove(p);
        }
    }

    static void forget(AbstractClientPlayer p) {
        MOVES.remove(p);
    }

    /** Clipes que esperam o servidor dizer que acabou: a subida do Shoryuken e a investida. */
    private static boolean held(String clip) { return clip.equals("leap") || clip.equals("skill1") || clip.equals("skill1_awake"); }

    /** Andando, estes usam so o tronco e as pernas seguem o passo. */
    private static boolean stepping(String clip, boolean moving) { return moving && (clip.startsWith("hit") || clip.startsWith("skill2")); }

    private static boolean awake(AbstractClientPlayer p) {
        var s = AnimationRenderer.STATES.get(p.getUUID());
        return s != null && s.mode() == fightingarts.StyleMode.AWAKENED;
    }

    /** O clipe que toca agora, ou null. */
    static Move current(AbstractClientPlayer p, double now) {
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
        String rest = (p.isCrouching() ? "idle_crouch" : "idle") + (step >= .17 && step < .55 ? "2" : "");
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
            boolean whole = !stepping(move.clip, moving || air);
            if (fp) {
                pose = CLIPS.get("fp_" + move.clip).sampleOnce(t);
                name = "fp_" + move.clip + "@" + move.start;
            } else {
                over(pose, CLIPS.get(whole ? move.clip : move.clip + "_upper").sampleOnce(t), !whole, p.isCrouching() && !air && !whole, moving && !whole);
                name = move.clip + "@" + move.start + (whole ? "" : "|" + gait);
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
            if (move == null || stepping(move.clip, Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) > .014)) pose.rotation().put("head", flip ? new float[]{0, 0, 0} : new float[]{(float) Math.toDegrees(level.x) * .8f, (float) Math.toDegrees(level.y), (float) Math.toDegrees(level.z) * .7f});
        }
        float weight = active ? aim(p, p.level().getGameTime() + (double) partial) : 0;
        if (weight > 0) {
            float[] trunk = pose.transform("body");
            pose.rotation().put("body", new float[]{trunk[3] - p.getViewXRot(partial) * weight * .75f, trunk[4], trunk[5]});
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

    /** Quanto o tronco inteiro se inclina para a mira, para cima e para baixo. Os dois punhos vao junto. */
    private static float aim(AbstractClientPlayer p, double now) {
        var move = current(p, now);
        if (move == null) return 0;
        double t = (now - move.start) / 20;
        return switch (move.clip) {
            case "hit1", "hit2" -> StyleService.strikeAimWeight(t, .5);
            case "skill2", "skill2_awake" -> StyleService.strikeAimWeight(t - .1, 2.0);
            case "skill5" -> StyleService.strikeAimWeight(t - .5, 1.1);
            case "skill6" -> StyleService.strikeAimWeight(t - .5, 1.3);
            case "skill7" -> StyleService.strikeAimWeight(t - 1.3, .8);
            default -> 0;
        };
    }

    public static boolean hand(RenderHandEvent event) {
        if (!BoxeClient.equipped()) return false;
        var p = MC.player;
        if (event.getHand() != InteractionHand.MAIN_HAND || p.isInvisible()
                || !(MC.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer renderer)) return true;
        var model = renderer.getModel();
        var state = StyleClient.local();
        var frame = frame(p, state, event.getPartialTick(), true);
        var use = ConsumableClient.frame(p, event.getPartialTick());
        var pose = event.getPoseStack();
        double now = p.level().getGameTime() + (double) event.getPartialTick();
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
            BoxeModel.hand(pose, event.getMultiBufferSource(), event.getPackedLight(), p, state, right, now);
            pose.popPose();
            pose.popPose();
        }
        knee(event, p, model, state, now);
        return true;
    }

    /** O proprio joelho sobe na tela: a coxa vem de baixo e a ponta e o joelho, nao o pe. */
    private static void knee(RenderHandEvent event, AbstractClientPlayer p, PlayerModel<?> model, StyleState state, double now) {
        var move = state.phase().equals("ACTIVE") ? current(p, now) : null;
        if (move == null || !move.clip.startsWith("skill3")) return;
        double t = now - move.start, up = rise(t, KNEE_AT, move.clip.endsWith("_awake") ? 2 : 6), two = move.clip.endsWith("_awake") ? rise(t, KNEE2_AT, 3) : 0;
        boolean left = two > up;
        double reach = Math.max(up, two);
        if (reach <= .02) return;
        var stack = event.getPoseStack();
        stack.pushPose();
        stack.translate(left ? -.10 : .12, -1.05 + .68 * reach, -.35 - .25 * reach);
        stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(left ? -7 : 7));
        stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float) (35 + 75 * reach)));
        stack.translate(0, -.62, 0);
        stack.scale(1.05f, .82f, 1.05f);
        var skin = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(p.getSkin().texture()));
        FirstPersonStyleRenderer.renderDetached(left ? model.leftLeg : model.rightLeg, stack, skin, event.getPackedLight());
        FirstPersonStyleRenderer.renderDetached(left ? model.leftPants : model.rightPants, stack, skin, event.getPackedLight());
        stack.popPose();
    }

    private static double rise(double t, int at, int hold) { return ease((t - at + 3) / 3) * (1 - ease((t - at - hold) / 4)); }
}
