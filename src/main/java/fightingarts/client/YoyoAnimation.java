package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Yoyo;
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
import static fightingarts.Yoyo.*;

/**
 * Escolhe qual clipe toca em cada quadro. As pernas seguem o proprio ciclo, o golpe so pega tronco e bracos e toda troca
 * de clipe e misturada. Normalmente so observe() e aim() mudam de um estilo para outro.
 */
public final class YoyoAnimation {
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

    private YoyoAnimation() {}

    private static JsonObject resource(String name) throws java.io.IOException {
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name + ".json");
        try (var reader = new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static void load() {
        if (!CLIPS.isEmpty()) return;
        try {
            for (var raw : resource("styles/yoyo_rig").getAsJsonArray("groups")) {
                var g = raw.getAsJsonObject();
                RIG.put(g.get("name").getAsString(), g);
            }
            for (var e : resource("animations/yoyo").getAsJsonObject("animations").entrySet())
                CLIPS.put(e.getKey().substring(3), Clip.read(e.getValue().getAsJsonObject()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("yoyo rig", e);
        }
    }

    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(CLIPS.getOrDefault(name, CLIPS.get("idle")), RIG);
    }

    static void jump(AbstractClientPlayer actor, boolean right) {
        CYCLES.computeIfAbsent(actor, p -> new LegCycle()).leadJump(right);
    }

    /** Estes ficam rodando enquanto a acao durar. */
    private static final java.util.Set<String> LOOPS = java.util.Set.of("held", "swing", "ride", "plunge");
    /** Estes so acabam quando o servidor manda outra acao. */
    private static final java.util.Set<String> KEPT = java.util.Set.of("leap", "dive", "held", "swing", "ride", "plunge");
    /** O corpo inteiro e do clipe: pendurado, montado, ou plantado no chao por uma cena da skill. */
    private static final java.util.Set<String> WHOLE = java.util.Set.of("leap", "dive", "swing", "flip", "ride", "plunge", "skill6", "skill7"), PLANTED = java.util.Set.of("dive_land", "skill5", "crash");

    /** Acao do servidor -> nome do clipe em tools/art/yoyo_poses.py. */
    static String clip(int action, int combo, boolean awake) {
        return switch (action) {
            case 0 -> null;
            case BASIC -> "hit" + Math.clamp(combo, 1, 3);
            case LEAP -> "leap";
            case DIVE -> "dive";
            case DIVE_LAND -> "dive_land";
            case SLEEP -> "sleep";
            case RETURN -> "return";
            case GUST -> awake ? "gust_awake" : "gust";
            case UP -> awake ? "up_awake" : "up";
            case HELD -> "held";
            case HURL -> combo == 2 ? "hurl" : "tug";
            case HOOKED -> "hook";
            case PLANT -> "plant";
            case SWAP -> "swap";
            case RIDE -> "ride";
            case PLUNGE -> "plunge";
            case CRASH -> "crash";
            // As teclas 1 a 3 tem um clipe desperto. As outras so existem no Despertado.
            default -> "skill" + action + (awake && action <= 3 ? "_awake" : "");
        };
    }

    /** Guarda qual clipe o aviso do servidor comeca. */
    static void observe(AbstractClientPlayer p, Status s) {
        String clip = clip(s.action(), s.combo(), awake(p));
        var last = MOVES.get(p);
        if (clip != null) {
            if (last == null || !last.clip.equals(clip) || last.start != s.start()) MOVES.put(p, new Move(clip, s.start()));
        } else if (last != null && last.clip.equals("hook") && !p.onGround()) MOVES.put(p, new Move("flip", p.level().getGameTime()));
        // Quem pousou, soltou ou desmontou larga a pose na hora.
        else if (last != null && KEPT.contains(last.clip)) MOVES.remove(p);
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
        boolean kept = KEPT.contains(move.clip) || move.clip.equals("hook");
        if (move.clip.equals("flip") && p.onGround() && t > .15) return null;
        if (t < -.1 || !kept && t >= CLIPS.get(move.clip).length() || t > (move.clip.equals("hook") ? 30 : 9)) return null;
        var k = YoyoClient.state(p);
        // A linha esticou: dai em diante ele balanca.
        return move.clip.equals("hook") && k != null && now - k.start() >= k.combo() ? new Move("swing", move.start + k.combo()) : move;
    }

    private static Pose sample(String name, String clip, double t) {
        var track = CLIPS.get(name);
        return LOOPS.contains(clip) ? track.sample(t) : track.sampleOnce(t);
    }

    // ---------------------------------------------------------------- o corpo que acompanha a linha e o grifo

    /** Gira o corpo inteiro em volta de um ponto dele. Graus; x positivo deita para tras, z positivo sobe o lado direito. */
    private static void tip(Pose pose, double x, double y, double z, double high) {
        float[] turn = {(float) x, (float) y, (float) z}, at = pose.transform("root");
        var arm = new org.joml.Vector3f(0, (float) high - 12, 0);
        var far = new Matrix4f().rotateZYX((float) Math.toRadians(z), (float) Math.toRadians(y), (float) Math.toRadians(x)).transformDirection(new org.joml.Vector3f(arm));
        pose.rotation().put("root", turn);
        pose.position().put("root", new float[]{at[0] + arm.x - far.x, at[1] + arm.y - far.y, at[2] + arm.z - far.z});
    }

    /** Um vetor do mundo visto pelo corpo: x = direita, y = cima, z = para tras. */
    private static net.minecraft.world.phys.Vec3 seen(AbstractClientPlayer p, net.minecraft.world.phys.Vec3 v, float partial) {
        return v.yRot((float) Math.toRadians(net.minecraft.util.Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot) + 180));
    }

    private static void carry(AbstractClientPlayer p, Pose pose, Move move, double now, float partial) {
        var k = YoyoClient.state(p);
        if (k == null) return;
        double t = now - move.start, body = net.minecraft.util.Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
        switch (move.clip) {
            case "swing" -> {
                if (k.action() != HOOKED) return;
                var rope = seen(p, k.anchor().subtract(p.getPosition(partial).add(0, p.getBbHeight() * .78, 0)).normalize(), partial);
                double in = ease(t / 3), x = Math.toDegrees(Math.asin(Math.clamp(rope.z, -1, 1))), z = Math.toDegrees(Math.atan2(-rope.x, rope.y));
                // Acima da barra ele fica de cabeca para baixo: a volta do ginasta.
                if (Math.abs(z) > 90) {
                    x = 180 - x;
                    z = z > 0 ? z - 180 : z + 180;
                }
                tip(pose, x * in, 0, z * in, 22);
                // As pernas chegam depois do corpo: contra o caminho, e juntas quando ele vai depressa.
                var v = seen(p, new net.minecraft.world.phys.Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo), partial);
                float lag = (float) Math.clamp(v.z * 34, -38, 38), aside = (float) Math.clamp(-v.x * 26, -26, 26);
                for (String leg : LEGS) {
                    float[] r = pose.transform(leg);
                    pose.rotation().put(leg, new float[]{r[3] * (1 - Math.min(.6f, Math.abs(lag) / 60)) + lag, r[4], r[5] + aside});
                }
            }
            case "ride", "plunge" -> {
                double turn = net.minecraft.util.Mth.wrapDegrees(YoyoStage.yaw(p) - body);
                tip(pose, YoyoStage.pitch(p) * (move.clip.equals("ride") ? .8 : .9), -turn, YoyoStage.roll(p), 12);
            }
            case "skill6" -> {
                double w = YoyoModel.stormTurn(t), end = Math.ceil(YoyoModel.stormTurn(STORM_END) / Math.TAU) * Math.TAU;
                if (t > STORM_END) w = w - (w - YoyoModel.stormTurn(STORM_END)) + (end - YoyoModel.stormTurn(STORM_END)) * (1 - Math.pow(1 - Math.min(1, (t - STORM_END) / 9), 2));
                float[] root = pose.transform("root");
                pose.rotation().put("root", new float[]{root[3], (float) -Math.toDegrees(w), root[5]});
            }
            default -> {}
        }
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
        // A mao parada anda junto com o yo-yo que cai e sobe, entao as duas contam o mesmo relogio.
        double time = fp && !name.equals("fp_idle") ? (now - stage.start) / 20 : now / 20;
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
            double t = Math.max(0, now - move.start) / 20;
            // Golpe e tronco e bracos. As pernas ficam paradas ou andando por conta propria.
            boolean whole = WHOLE.contains(move.clip) || PLANTED.contains(move.clip) && !moving && !air;
            if (fp) {
                pose = sample("fp_" + move.clip, move.clip, t);
                name = "fp_" + move.clip + "@" + move.start;
            } else {
                over(pose, sample(whole ? move.clip : move.clip + "_upper", move.clip, t), !whole, p.isCrouching() && !air, moving && !whole);
                carry(p, pose, move, now, partial);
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
            case "hit1", "hit2" -> StyleService.strikeAimWeight(t, .45);
            case "hit3" -> StyleService.strikeAimWeight(t - .08, .6);
            case "sleep" -> (float) ease(t / .15);
            case "return" -> (float) (1 - ease(t / .2));
            case "skill1", "skill1_awake" -> (float) ease((t - .1) / .15);
            case "gust", "gust_awake" -> (float) (1 - ease((t - .3) / .3));
            case "skill3", "skill3_awake" -> StyleService.strikeAimWeight(t - .22, .7);
            case "hurl" -> StyleService.strikeAimWeight(t - .05, .6);
            case "plant" -> StyleService.strikeAimWeight(t, .4);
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

    static Pose rest() {
        load();
        return CLIPS.get("idle").sample(0);
    }

    public static boolean hand(RenderHandEvent event) {
        if (!YoyoClient.equipped()) return false;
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
        YoyoModel.hands(pose, event.getMultiBufferSource(), event.getPackedLight(), p, state, frame, arms[0], arms[1], event.getPartialTick());
        return true;
    }
}
