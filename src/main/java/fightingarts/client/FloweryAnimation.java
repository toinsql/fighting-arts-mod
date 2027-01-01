package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Flowery;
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
import static fightingarts.Flowery.*;

/**
 * Escolhe qual clipe toca em cada quadro. As pernas seguem o proprio ciclo, o golpe so pega tronco e bracos e toda troca
 * de clipe e misturada. Normalmente so observe() e aim() mudam de um estilo para outro.
 */
public final class FloweryAnimation {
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

    private FloweryAnimation() {}

    private static JsonObject resource(String name) throws java.io.IOException {
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name + ".json");
        try (var reader = new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static void load() {
        if (!CLIPS.isEmpty()) return;
        try {
            for (var raw : resource("styles/flowery_rig").getAsJsonArray("groups")) {
                var g = raw.getAsJsonObject();
                RIG.put(g.get("name").getAsString(), g);
            }
            for (var e : resource("animations/flowery").getAsJsonObject("animations").entrySet())
                CLIPS.put(e.getKey().substring(3), Clip.read(e.getValue().getAsJsonObject()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("flowery rig", e);
        }
    }

    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(CLIPS.get(name), RIG);
    }

    static void jump(AbstractClientPlayer actor, boolean right) {
        CYCLES.computeIfAbsent(actor, p -> new LegCycle()).leadJump(right);
    }

    /** Acao do servidor -> nome do clipe em tools/art/flowery_poses.py. */
    static String clip(Status s, boolean awake) {
        return switch (s.action()) {
            case 0 -> null;
            case BASIC -> "hit" + s.combo();
            case JARONA -> s.combo() > 0 ? "skill1_next" : s.has(FEINT) ? "skill1_feint" : "skill1";
            case LEAP -> s.combo() == 0 ? "leap" : s.combo() % 2 == 1 ? "leap_pad" : "leap_pad2";
            case DIVE -> "dive";
            case DIVE_LAND -> "dive_land";
            case SKID -> s.combo() > 0 ? "skill1_hit" : "skill1_miss";
            case FALL -> "fall";
            case RETURN -> "return";
            case PLUNGE -> "plunge";
            case CONDUCT -> "conduct" + new int[]{1, 1, 2, 2, 1, 2, 3, 3}[s.combo() & 7];
            default -> "skill" + s.action() + (awake && s.action() <= THORNS ? "_awake" : "");
        };
    }

    /** Guarda qual clipe o aviso do servidor comeca. */
    static void observe(AbstractClientPlayer p, Status s) {
        String clip = clip(s, awake(p));
        if (clip != null) MOVES.put(p, new Move(clip, s.start()));
        else {
            // O salto que pousa larga a pose na hora.
            var last = MOVES.get(p);
            if (last != null && held(last.clip)) MOVES.remove(p);
        }
    }

    private static boolean jarona(String clip) { return clip.equals("skill1") || clip.equals("skill1_next") || clip.equals("skill1_feint"); }

    /** Clipes que esperam o servidor dizer que acabou: voo, salto e mergulho. */
    private static boolean held(String clip) { return clip.startsWith("leap") || clip.equals("dive") || jarona(clip) || clip.equals("skill7"); }

    /** O corpo inteiro so entra no que tira o pe do chao. */
    private static boolean whole(String clip, boolean moving) { return held(clip) || clip.startsWith("skill1_") || clip.equals("hit3") || clip.equals("fall") || clip.equals("plunge") || (clip.equals("dive_land") || clip.equals("return")) && !moving; }

    /** A perna que chuta no clique. Andando ou no ar, a outra continua no ciclo dela. */
    private static String kicker(String clip) { return clip.equals("hit1") ? "right_leg" : clip.equals("hit2") ? "left_leg" : null; }

    // ---------------------------------------------------------------- skate do modo Simples
    private record Ride(double start, double seen, double air) {}
    private static final Map<AbstractClientPlayer, Ride> RIDES = new WeakHashMap<>();

    /** Correndo no modo Simples ele anda de skate. null = a pe. */
    private static Ride ride(AbstractClientPlayer p, StyleState s, double now, boolean air) {
        var old = RIDES.get(p);
        boolean can = s.mode() == fightingarts.StyleMode.SIMPLE && s.phase().equals("ACTIVE") && !p.isInWater() && !p.isCrouching() && !p.isFallFlying() && !p.getAbilities().flying;
        boolean on = can && (p.isSprinting() || old != null && (air || now - old.seen < 4));
        if (!on || air && old == null) { RIDES.remove(p); return null; }
        var ride = new Ride(old == null ? now : old.start, p.isSprinting() || air ? now : old.seen, !air ? -1 : old.air < 0 ? now : old.air);
        RIDES.put(p, ride);
        return ride;
    }

    /** Ha quantos ticks o skate esta no chao debaixo dele {idade, no ar}, ou null. no ar = -1 quando rola. */
    static double[] board(AbstractClientPlayer p, double now) {
        var ride = RIDES.get(p);
        return ride == null || now - ride.seen > 6 ? null : new double[]{now - ride.start, ride.air < 0 ? -1 : now - ride.air};
    }

    static void forget(AbstractClientPlayer p) {
        MOVES.remove(p);
    }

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
        var ride = fp ? null : ride(p, s, now, air);
        if (ride != null && transition == null) {
            pose = ride.air < 0 ? CLIPS.get("skate").sample((now - ride.start) / 20) : CLIPS.get("skate_flip").sampleOnce((now - ride.air) / 20);
            name = ride.air < 0 ? "skate" : "skate_flip";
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
            // Golpe e tronco e bracos. As pernas ficam paradas ou andando por conta propria.
            boolean whole = whole(move.clip, moving);
            if (fp) {
                pose = CLIPS.getOrDefault("fp_" + move.clip, CLIPS.get("fp_idle")).sampleOnce(t);
                name = "fp_" + move.clip + "@" + move.start;
            } else {
                over(pose, CLIPS.get(whole ? move.clip : move.clip + "_upper").sampleOnce(t), !whole, p.isCrouching() && !air, moving);
                String leg = kicker(move.clip);
                if (leg != null) take(pose, CLIPS.get(move.clip).sampleOnce(t), moving || air || ride != null ? List.of(leg) : LEGS);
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
            pose.rotation().put("head", flip ? new float[]{0, 0, 0} : new float[]{(float) Math.toDegrees(level.x) * .8f, (float) Math.toDegrees(level.y), (float) Math.toDegrees(level.z) * .7f});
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

    /** A ultima pose desenhada, para a arma. */
    static Pose drawn(AbstractClientPlayer p) {
        var last = BODY.get(p);
        return last == null ? null : last.pose;
    }

    /** Lugar de um osso visto do osso que o carrega, em blocos. */
    static Matrix4f inside(Pose pose, String bone, String parent) {
        load();
        var worlds = new HashMap<String, Matrix4f>();
        var child = new Matrix4f(AnimationRenderer.world(bone, pose, worlds, RIG));
        var m = new Matrix4f(AnimationRenderer.world(parent, pose, worlds, RIG)).invert().mul(child);
        return m.setTranslation(m.m30() / 16, m.m31() / 16, m.m32() / 16);
    }

    static Clip raw(String clip) { load(); return CLIPS.get(clip); }

    static Pose rest() {
        load();
        return CLIPS.get("idle").sample(0);
    }

    public static boolean hand(RenderHandEvent event) {
        if (!FloweryClient.equipped()) return false;
        var p = MC.player;
        if (event.getHand() != InteractionHand.MAIN_HAND || p.isInvisible()
                || !(MC.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer renderer)) return true;
        var model = renderer.getModel();
        var state = StyleClient.local();
        var frame = frame(p, state, event.getPartialTick(), true);
        var use = ConsumableClient.frame(p, event.getPartialTick());
        var pose = event.getPoseStack();
        int flat = FloweryModel.flat(p, p.level().getGameTime() + (double) event.getPartialTick());
        // Na Forma da Fonte as maos tambem sao noite.
        if (flat == 0 && FloweryDark.open(p) && state.phase().equals("ACTIVE")) flat = 0xff25255a;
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
            var skin = skin(event, p, flat);
            FirstPersonStyleRenderer.renderDetached(right ? model.rightArm : model.leftArm, pose, skin, event.getPackedLight());
            FirstPersonStyleRenderer.renderDetached(right ? model.rightSleeve : model.leftSleeve, pose, skin, event.getPackedLight());
            pose.popPose();
            pose.popPose();
        }
        foot(event, p, model, flat);
        return true;
    }

    private static com.mojang.blaze3d.vertex.VertexConsumer skin(RenderHandEvent event, AbstractClientPlayer p, int flat) {
        return flat == 0 ? event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(p.getSkin().texture())) : new Flora.Flat(event.getMultiBufferSource().getBuffer(Flora.type()), flat, true);
    }

    /** Estilo de chute: o proprio pe entra na tela. */
    private static void foot(RenderHandEvent event, AbstractClientPlayer p, PlayerModel<?> model, int flat) {
        double now = p.level().getGameTime() + (double) event.getPartialTick();
        var move = current(p, now);
        if (move == null) return;
        double t = now - move.start, reach, across = 0, turn = 6;
        boolean left = false;
        switch (move.clip) {
            case "hit1" -> reach = ease((t - .8) / 2) * (1 - ease((t - 5) / 4));
            case "hit2" -> {
                left = true;
                reach = ease((t - .6) / 1.8) * (1 - ease((t - 6) / 4));
                // Varre a tela da esquerda para a direita.
                across = -.75 + 1.15 * ease((t - 1) / 4.5);
                turn = 62 - 96 * ease((t - 1) / 4.5);
            }
            case "hit3" -> reach = ease((t - 3) / 2) * (1 - ease((t - 8) / 3));
            case "skill1_hit", "skill1_miss" -> reach = 1 - ease(t / 4);
            case "fall" -> { reach = ease((t - 2) / 4) * (1 - ease((t - 20) / 4)) * .8; turn = -14; }
            case "dive" -> reach = ease((t - 1) / 3);
            default -> {
                if (!jarona(move.clip) && !move.clip.equals("skill7")) return;
                int from = move.clip.equals("skill7") ? OFF_AT : TAKEOFF[move.clip.equals("skill1") ? 0 : move.clip.equals("skill1_next") ? 1 : 2];
                reach = Math.max(ease((t - from + 1) / 2), move.clip.equals("skill1_next") ? 1 - ease(t / 3) : 0);
            }
        }
        if (reach <= .01) return;
        var stack = event.getPoseStack();
        stack.pushPose();
        stack.translate((left ? -.1 : .22) - .09 * reach + across * .55, -.95 + .62 * reach, -.30 - .14 * reach);
        stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) turn));
        stack.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float) (25 + 72 * reach)));
        if (left) stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-38));
        stack.scale(.91f, -.91f, .91f);
        var skin = skin(event, p, flat);
        FirstPersonStyleRenderer.renderDetached(left ? model.leftLeg : model.rightLeg, stack, skin, event.getPackedLight());
        FirstPersonStyleRenderer.renderDetached(left ? model.leftPants : model.rightPants, stack, skin, event.getPackedLight());
        stack.popPose();
    }
}
