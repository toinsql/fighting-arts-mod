package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Nunchaku;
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
import static fightingarts.Nunchaku.*;

/**
 * Escolhe qual clipe toca em cada quadro. As pernas seguem o proprio ciclo, o golpe so pega tronco e bracos e toda troca
 * de clipe e misturada. Normalmente so observe() e aim() mudam de um estilo para outro.
 */
public final class NunchakuAnimation {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final List<String> LEGS = List.of("right_leg", "left_leg");
    private static final List<String> ARMS = List.of("right_arm", "left_arm", "right_item", "left_item", "flail_item");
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

    private NunchakuAnimation() {}

    private static JsonObject resource(String name) throws java.io.IOException {
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name + ".json");
        try (var reader = new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static void load() {
        if (!CLIPS.isEmpty()) return;
        try {
            for (var raw : resource("styles/nunchaku_rig").getAsJsonArray("groups")) {
                var g = raw.getAsJsonObject();
                RIG.put(g.get("name").getAsString(), g);
            }
            for (var e : resource("animations/nunchaku").getAsJsonObject("animations").entrySet())
                CLIPS.put(e.getKey().substring(3), Clip.read(e.getValue().getAsJsonObject()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("nunchaku rig", e);
        }
    }

    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(CLIPS.getOrDefault(name, CLIPS.get("idle")), RIG);
    }

    static void jump(AbstractClientPlayer actor, boolean right) {
        CYCLES.computeIfAbsent(actor, p -> new LegCycle()).leadJump(right);
    }

    /** Acao do servidor -> nome do clipe em tools/art/nunchaku_poses.py. */
    static String clip(int action, int combo, boolean awake) {
        return switch (action) {
            case 0 -> null;
            case BASIC -> "hit" + combo;
            case LEAP -> "leap";
            case DIVE -> "dive";
            case DIVE_LAND -> "dive_land";
            case MILL_END -> "skill1_end";
            // As teclas 1 a 3 tem um clipe desperto. As outras so existem no Despertado.
            default -> "skill" + action + (awake && action <= 3 ? "_awake" : "");
        };
    }

    /** Guarda qual clipe o aviso do servidor comeca. */
    static void observe(AbstractClientPlayer p, Status s) {
        String clip = clip(s.action(), s.combo(), awake(p));
        if (clip != null) MOVES.put(p, new Move(clip, s.start()));
        else {
            // O que dura enquanto o servidor quiser larga a pose na hora.
            var last = MOVES.get(p);
            if (last != null && held(last.clip)) MOVES.remove(p);
        }
    }

    /** Poses sustentadas: o moinho, o helicoptero e o mergulho. */
    private static boolean held(String clip) { return clip.startsWith("skill1") && !clip.endsWith("_end") || clip.equals("leap") || clip.equals("dive"); }

    /** O moinho roda em circulo, e o helicoptero passa da subida para o giro parado. */
    private static String stage(Move move, double t) { return move.clip.equals("leap") && t >= CLIPS.get("leap").length() ? "hover" : move.clip; }

    private static Pose play(Move move, double t, String prefix, String suffix) {
        String name = stage(move, t);
        var clip = CLIPS.get(prefix + name + suffix);
        return name.equals("hover") ? clip.sample(t - CLIPS.get("leap").length()) : name.equals("skill1") || name.equals("skill1_awake") ? clip.sample(t) : clip.sampleOnce(t);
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
        return t < -.1 || !held(move.clip) && t >= CLIPS.get(move.clip).length() || t > 9 ? null : move;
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
        Play play = null;
        if (transition != null) play = new Play(CLIPS.getOrDefault((fp ? "fp_" : "") + transition, CLIPS.get("idle")), age, false);
        Move move = acting ? current(p, now) : null;
        if (move != null) {
            double t = Math.max(0, now - move.start) / 20;
            boolean hovering = stage(move, t).equals("hover");
            play = new Play(CLIPS.get((fp ? "fp_" : "") + stage(move, t)), hovering ? t - CLIPS.get("leap").length() : t, hovering || move.clip.startsWith("skill1") && held(move.clip));
            // Golpe e tronco e bracos. As pernas ficam paradas ou andando por conta propria.
            boolean whole = move.clip.equals("leap") || move.clip.equals("dive") || move.clip.startsWith("skill2") || move.clip.startsWith("skill3") || move.clip.equals("dive_land") && !moving;
            if (fp) {
                pose = play(move, t, "fp_", "");
                name = "fp_" + stage(move, t) + "@" + move.start;
            } else {
                over(pose, play(move, t, "", whole ? "" : "_upper"), !whole, p.isCrouching() && !air, moving);
                name = stage(move, t) + "@" + move.start + (whole ? "" : "|" + gait);
            }
        }
        (fp ? HAND_PLAY : BODY_PLAY).put(p, play);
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
        double duration = move != null ? now - move.start < 4 ? .8 : 2.4 : 3;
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

    /** Quanto o braco segue a mira para cima e para baixo. Ligue nos golpes que saem para onde o jogador olha. */
    private static float aim(AbstractClientPlayer p, double now) {
        var move = current(p, now);
        if (move == null) return 0;
        double t = (now - move.start) / 20;
        return switch (move.clip) {
            case "hit1", "hit2" -> StyleService.strikeAimWeight(t, .4);
            case "hit3" -> StyleService.strikeAimWeight(t, .5);
            case "skill1", "skill1_awake" -> .8f * (float) ease(t / .15);
            default -> 0;
        };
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

    /** Um osso no espaco do rig, em unidades de um dezesseis avos de bloco. */
    static Matrix4f world(Pose pose, String bone) { return new Matrix4f(AnimationRenderer.world(bone, pose, new HashMap<>(), RIG)); }

    /** Para onde o bastao solto aponta, visto da mao que segura o outro. */
    static org.joml.Vector3f free(Pose pose) {
        float[] v = pose.transform("flail_item");
        var d = new org.joml.Vector3f(v[0], v[1], v[2]);
        if (d.lengthSquared() < .01f) d.set(0, -1, 0);
        var worlds = new HashMap<String, Matrix4f>();
        new Matrix4f(AnimationRenderer.world("torso", pose, worlds, RIG)).transformDirection(d);
        return new Matrix4f(AnimationRenderer.world("right_item", pose, worlds, RIG)).invert().transformDirection(d).normalize();
    }

    /** O clipe que move a arma agora, para o rastro. */
    record Play(Clip clip, double time, boolean loop) {}

    private static final Map<AbstractClientPlayer, Play> BODY_PLAY = new WeakHashMap<>(), HAND_PLAY = new WeakHashMap<>();

    static Play playing(AbstractClientPlayer p, boolean fp) { return (fp ? HAND_PLAY : BODY_PLAY).get(p); }

    static Clip raw(String clip) { load(); return CLIPS.get(clip); }

    /** Os ossos de um clipe num instante. Sem clipe, os da ultima pose desenhada do jogador, ou null. */
    static Map<String, Matrix4f> bones(AbstractClientPlayer p) {
        var pose = drawn(p);
        return pose == null ? null : bones(pose);
    }

    static Map<String, Matrix4f> bones(Pose pose) {
        load();
        var worlds = new HashMap<String, Matrix4f>();
        for (String bone : RIG.keySet()) AnimationRenderer.world(bone, pose, worlds, RIG);
        return worlds;
    }

    static Map<String, com.google.gson.JsonObject> rig() { load(); return RIG; }

    static float[] origin(String bone) { return Clip.vec(RIG.get(bone).get("origin")); }

    static Pose rest() {
        load();
        return CLIPS.get("idle").sample(0);
    }

    public static boolean hand(RenderHandEvent event) {
        if (!NunchakuClient.equipped()) return false;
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
        NunchakuModel.hands(pose, event.getMultiBufferSource(), event.getPackedLight(), p, state, frame, arms[0], event.getPartialTick());
        return true;
    }
}
