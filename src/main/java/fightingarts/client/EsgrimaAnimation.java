package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Esgrima;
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
import static fightingarts.Esgrima.*;

/**
 * Poses of a fencer. The legs follow their own cycle while the fighter moves, the blow only takes the trunk and the
 * arms, and every change of clip is blended, like in the other styles.
 */
public final class EsgrimaAnimation {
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
    /** The clip of the last move. It plays to its end even when the move itself is already over. */
    record Move(String clip, long start) {}

    private EsgrimaAnimation() {}

    private static JsonObject resource(String name) throws java.io.IOException {
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name + ".json");
        try (var reader = new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(CLIPS.get(name), RIG);
    }

    private static void load() {
        if (!CLIPS.isEmpty()) return;
        try {
            for (var raw : resource("styles/esgrima_rig").getAsJsonArray("groups")) {
                var g = raw.getAsJsonObject();
                RIG.put(g.get("name").getAsString(), g);
            }
            for (var e : resource("animations/esgrima").getAsJsonObject("animations").entrySet())
                CLIPS.put(e.getKey().substring(3), Clip.read(e.getValue().getAsJsonObject()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Esgrima rig", e);
        }
    }

    static void jump(AbstractClientPlayer actor, boolean right) {
        CYCLES.computeIfAbsent(actor, p -> new LegCycle()).leadJump(right);
    }

    /** Remembers which clip a snapshot of the server starts. */
    static void observe(AbstractClientPlayer p, Status s) {
        String clip = switch (s.action()) {
            case THROW -> "throw";
            case PIERCE -> "pierce";
            case CUT -> awake(p) ? "cut_awake" : "cut";
            case LEAP -> "leap";
            case RECALL -> "hit1";
            case REQUIEM -> "requiem";
            case LULLABY -> "lullaby";
            case HUSH -> "hush";
            case BASIC -> "hit" + s.combo();
            case DIVE -> "dive";
            case DIVE_LAND -> "dive_land";
            case CATCH -> "catch";
            case FINALE -> "finale";
            default -> null;
        };
        if (clip != null) MOVES.put(p, new Move(clip, s.start()));
        else {
            // A leap that lands leaves its pose at once.
            var last = MOVES.get(p);
            if (last != null && (last.clip.equals("leap") || last.clip.equals("dive"))) MOVES.remove(p);
        }
    }

    static void forget(AbstractClientPlayer p) {
        MOVES.remove(p);
    }

    private static boolean awake(AbstractClientPlayer p) {
        var s = AnimationRenderer.STATES.get(p.getUUID());
        return s != null && s.mode() == fightingarts.StyleMode.AWAKENED;
    }

    /** The clip that runs now and how far it is, in seconds, or null. */
    static Move current(AbstractClientPlayer p, double now) {
        load();
        var move = MOVES.get(p);
        if (move == null) return null;
        double t = (now - move.start) / 20;
        boolean held = move.clip.equals("leap") || move.clip.equals("dive");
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
        // The leg that is ahead when the steps end stays ahead.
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
            // A blow belongs to the trunk and the arms. The legs keep their own stance or their own steps under it.
            boolean whole = move.clip.equals("leap") || move.clip.equals("dive") || move.clip.equals("dive_land") && !moving;
            if (fp) {
                pose = CLIPS.get("fp_" + move.clip).sampleOnce(t);
                name = "fp_" + move.clip + "@" + move.start;
            } else {
                over(pose, CLIPS.get(whole ? move.clip : move.clip + "_upper").sampleOnce(t), !whole, p.isCrouching() && !air, moving);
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
        // A thrust is over in three ticks, so its beginning may not melt into the pose before.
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

    /** While the legs walk, the blow keeps the turn of the trunk but not its step, and a crouch keeps its bend. */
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
            // The eyes stay on the opponent while the trunk bends under them. A little of the bend goes along.
            pose.rotation().put("head", flip ? new float[]{0, 0, 0} : new float[]{(float) Math.toDegrees(level.x) * .8f, (float) Math.toDegrees(level.y), (float) Math.toDegrees(level.z) * .7f});
        }
        AnimationRenderer.apply(model, pose, active, RIG);
        if (active) {
            float weight = aim(p, p.level().getGameTime() + (double) partial);
            if (weight > 0) AnimationRenderer.aimArm(model.rightArm, p, partial, weight);
            ConsumableClient.poseLeftArm(model, p, partial);
        }
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }

    /** How much the arm follows the look up and down. */
    private static float aim(AbstractClientPlayer p, double now) {
        var move = current(p, now);
        if (move == null) return 0;
        double t = (now - move.start) / 20;
        return switch (move.clip) {
            case "hit1", "hit2" -> StyleService.strikeAimWeight(t, .5);
            case "hit3" -> StyleService.strikeAimWeight(t, .5);
            case "pierce" -> StyleService.strikeAimWeight(t - .05, 1.1);
            case "cut", "cut_awake" -> StyleService.strikeAimWeight(t - .22, .8);
            default -> 0;
        };
    }

    /** The pose that was drawn last, for the blade and the sheath. */
    static Pose drawn(AbstractClientPlayer p) {
        var last = BODY.get(p);
        return last == null ? null : last.pose;
    }

    /** Where a bone sits, seen from the bone that carries it, in blocks. */
    static Matrix4f inside(Pose pose, String bone, String parent) {
        load();
        var worlds = new HashMap<String, Matrix4f>();
        var child = new Matrix4f(AnimationRenderer.world(bone, pose, worlds, RIG));
        var m = new Matrix4f(AnimationRenderer.world(parent, pose, worlds, RIG)).invert().mul(child);
        return m.setTranslation(m.m30() / 16, m.m31() / 16, m.m32() / 16);
    }

    /** Where every bone of a clip is, in the units of the rig. */
    static Map<String, Matrix4f> bones(String clip, double t) {
        load();
        var pose = CLIPS.get(clip).sampleOnce(t);
        var worlds = new HashMap<String, Matrix4f>();
        for (String bone : RIG.keySet()) AnimationRenderer.world(bone, pose, worlds, RIG);
        return worlds;
    }

    static float[] origin(String bone) { return Clip.vec(RIG.get(bone).get("origin")); }

    static Pose rest() {
        load();
        return CLIPS.get("idle").sample(0);
    }

    public static boolean hand(RenderHandEvent event) {
        if (!EsgrimaClient.equipped()) return false;
        var p = MC.player;
        if (event.getHand() != InteractionHand.MAIN_HAND || p.isInvisible()
                || !(MC.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer renderer)) return true;
        var model = renderer.getModel();
        var state = StyleClient.local();
        var frame = frame(p, state, event.getPartialTick(), true);
        var use = ConsumableClient.frame(p, event.getPartialTick());
        var pose = event.getPoseStack();
        Matrix4f[] arms = new Matrix4f[2];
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
            arms[right ? 0 : 1] = at;
            pose.mulPose(at);
            pose.pushPose();
            // The mesh is made for a mirrored space. Without this step the hand would stand beside the grip and not around it.
            float slim = SwordModel.slimHandOffset(p, !right);
            pose.translate(((right ? 2 : -2) + 2 * slim) / 16, 0, 0);
            pose.scale(arm[6], -arm[7], arm[8]);
            var skin = event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(p.getSkin().texture()));
            FirstPersonStyleRenderer.renderDetached(right ? model.rightArm : model.leftArm, pose, skin, event.getPackedLight());
            FirstPersonStyleRenderer.renderDetached(right ? model.rightSleeve : model.leftSleeve, pose, skin, event.getPackedLight());
            pose.popPose();
            pose.popPose();
        }
        EsgrimaModel.hands(pose, event.getMultiBufferSource(), event.getPackedLight(), p, state, frame, arms[0], arms[1], event.getPartialTick());
        return true;
    }
}
