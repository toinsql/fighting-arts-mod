package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fightingarts.MatterAnimationTiming;
import fightingarts.MatterNetwork;
import fightingarts.StyleState;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Samples the authored body and the two independent weapon attachments on the same clock. */
final class MatterAnimation {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<AbstractClientPlayer, Playback> ACTORS = new WeakHashMap<>();
    private static final Map<String, AnimationRenderer.Clip> CLIPS = new HashMap<>();
    private static final Map<String, JsonObject> RIG = new HashMap<>();
    private static final List<String> ARMS = List.of("right_arm", "left_arm");
    private static final List<String> LEGS = List.of("right_leg", "left_leg");
    private static boolean loaded;

    private MatterAnimation() {}

    static void clear() { ACTORS.clear(); }

    static void jump(AbstractClientPlayer player, boolean rightLeading) {
        ACTORS.computeIfAbsent(player, ignored -> new Playback()).legs.leadJump(rightLeading);
    }

    static boolean matter(AbstractClientPlayer player) {
        var status = MatterClient.status(player.getUUID());
        return status != null && status.has(MatterNetwork.MATTER);
    }

    static double age(AbstractClientPlayer player, StyleState style, float partial) {
        return Math.max(0, (player.level().getGameTime() + (double)partial - style.phaseStart()) / 20);
    }

    static void apply(PlayerModel<?> model, AbstractClientPlayer player, StyleState style, float partial) {
        var pose = frame(player, style, partial, false);
        if (pose == null) {
            var playback = ACTORS.get(player);
            if (playback != null) playback.body.fadeToVanilla(model, player.level().getGameTime() + (double)partial);
            return;
        }
        if (MatterPunchy.flightAvailable() && MatterPunchy.usesFlight(player)) return;
        boolean active = style.phase().equals("ACTIVE");
        AnimationRenderer.apply(model, pose, active, RIG);
        if (active && (attackArms(MatterClient.status(player.getUUID())) & 2) == 0)
            ConsumableClient.poseLeftArm(model, player, partial);
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
        ACTORS.get(player).body.rememberModel(model);
    }

    static AnimationRenderer.Pose frame(AbstractClientPlayer player, StyleState style, float partial, boolean fp) {
        if (style.phase().equals("OFF")) return null;
        load();
        double now = player.level().getGameTime() + (double)partial;
        var playback = ACTORS.computeIfAbsent(player, ignored -> new Playback());
        var status = MatterClient.status(player.getUUID());
        int action = status == null ? 0 : status.action();
        double actionAge = status == null ? 0 : Math.max(0,
                (CombatFeedbackClient.poseTick(player.getUUID(), now, status.start()) - status.start()) / 20);
        boolean matter = matter(player);
        double age = age(player, style, partial);
        String phase = style.phase();
        String transition = MatterAnimationTiming.clip(phase, style.mode(), matter);
        double dx = player.getX() - player.xo, dz = player.getZ() - player.zo;
        double speed = Math.hypot(dx, dz);
        boolean bodyAirborne = AnimationRenderer.usesAirPose(player, false);
        boolean airborne = AnimationRenderer.usesAirPose(player, fp);
        boolean moving = speed > .014;
        String gait = !moving ? null : action == 3 || MatterClient.spinTail(player.getUUID(), now) > .003
                ? AnimationRenderer.directionalGait(player.getYRot() - MatterClient.spin(player, partial), dx, dz, false)
                : AnimationRenderer.walkingGait(player, dx, dz);
        if (!fp && (player != MC.player || transition != null)) AnimationRenderer.tickMotion(player);
        playback.legs.update(now, bodyAirborne, gait == null && bodyAirborne ? "fa_walk" : gait,
                speed, player.getAbilities().flying, CLIPS, "_legs");
        if (bodyAirborne && !playback.airborne) playback.takeoff = now;
        playback.airborne = bodyAirborne;
        double vertical = player == MC.player ? player.getDeltaMovement().y : player.getY() - player.yo;
        double cycle = now / 20 + Math.floorMod(player.getId(), 7) * .173;
        double airAge = Math.max(0, (now - playback.takeoff) / 20);
        double landing = AnimationRenderer.landingAge(player, now);
        String base = airborne ? vertical > .02 ? "jump" : airAge < .42 ? "fall" : "fall_loop"
                : fp ? AnimationRenderer.firstPersonGait(player, moving, player.isSprinting())
                : moving ? gait.substring(3) : player.isCrouching() ? "idle_crouch" : "idle";
        double baseTime = airborne ? airAge : cycle;
        var pose = sample("fa_" + (fp ? "fp_" : "") + base, baseTime, false);
        String source = base;
        if (!fp && !airborne && landing >= 0 && landing < 1.5) {
            boolean walking = AnimationRenderer.walkingLanding(player, (long)now, speed);
            pose = sample(walking ? "fa_fall_ground_walk_transition" : "fa_fall_ground", landing, true);
            source = walking ? "landing_walk" : "landing";
        }

        if (transition != null) {
            pose = fp ? fpTransition(phase, transition, age, pose) : sample("fa_" + transition, age, true);
            source = transition;
        } else {
            source += actionPose(pose, player, style, status, action, actionAge, now, fp);
            if (fp && (status == null || status.strike() == null)) {
                playback.gesture(pose, now, action == 0 && !player.isUsingItem());
            }
            var guard = DefenseClient.pose(player, style);
            int guardingArms = status == null ? 3 : status.availableHands();
            if (guard != null && guardingArms != 0) {
                String prefix = fp ? "fa_fp_defend_" : "fa_defend_";
                var guarding = AnimationRenderer.guardAnimation(guard, now, CLIPS.get(prefix + "start"), CLIPS.get(prefix + "loop"));
                if (guarding != null) overlayArms(pose, guarding, guardingArms, AnimationRenderer.guardWeight(guard, now));
            }
        }
        if (!fp && playback.legs.gait() != null
                && (transition == null || AnimationRenderer.keepsLegMotion(phase))
                && (airborne || moving) && !source.startsWith("landing")) {
            String name = playback.legs.gait();
            var clip = CLIPS.get(name + "_legs");
            var legs = clip.sample(playback.legs.phase() * clip.length());
            for (String bone : LEGS) pose.blendChannels(legs, bone, 1);
            source += "|" + name;
        }
        var blended = (fp ? playback.hand : playback.body).blend(pose, source, now,
                !fp && attackArms(status) != 0 ? 2 : fp ? 4 : 7);
        if (transition == null && status != null && status.strike() != null) {
            blended = blended.copy();
            liveStrike(blended, status.strike(), playback, now, fp, player.isCrouching());
        }
        return blended;
    }

    static int attackArms(MatterNetwork.Status status) {
        if (status == null) return 0;
        int arms = switch (status.action()) {
            case 1, 3, 7 -> 3;
            case 2 -> 1;
            case 5 -> status.has(MatterNetwork.MATTER) ? 0 : 2;
            default -> 0;
        };
        return status.strike() == null ? arms : arms | status.strike().combo();
    }

    static void applyAttackParts(PlayerModel<?> model, AbstractClientPlayer player, StyleState style,
                                 MatterNetwork.Status status, float partial) {
        int arms = attackArms(status);
        if (arms == 0) return;
        var pose = frame(player, style, partial, false);
        if (pose == null) return;
        if ((arms & 1) != 0) {
            AnimationRenderer.applyRigPart(model.rightArm, "right_arm", pose, RIG);
            model.rightSleeve.copyFrom(model.rightArm);
        }
        if ((arms & 2) != 0) {
            AnimationRenderer.applyRigPart(model.leftArm, "left_arm", pose, RIG);
            model.leftSleeve.copyFrom(model.leftArm);
        }
        if ((status.strike() != null && status.strike().combo() == 3
                && status.strike().caught() != 3) || status.action() == 3
                || (status.action() == 5 && !status.has(MatterNetwork.MATTER))) {
            AnimationRenderer.applyRigPart(model.body, "torso", pose, RIG);
            model.jacket.copyFrom(model.body);
        }
    }

    private static AnimationRenderer.Pose fpTransition(String phase, String clip, double age, AnimationRenderer.Pose fallback) {
        var pose = sample("fa_fp_idle", 0, true);
        if (phase.equals("SHEATHING") && clip.equals("exit_mode"))
            return sample("fa_fp_embainhar", age, true);
        if (!phase.equals("SHEATHING") && !phase.equals("SIMPLE_DRAWING")) return fallback;
        var action = sample("fa_" + clip, age, true);
        var reference = sample("fa_" + clip, phase.equals("SHEATHING") ? 0 : MatterAnimationTiming.seconds(clip), true);
        for (String arm : ARMS) {
            float[] current = action.transform(arm), rest = reference.transform(arm), idle = pose.transform(arm);
            pose.position().put(arm, new float[]{idle[0] + current[0] - rest[0], idle[1] + current[1] - rest[1],
                    idle[2] + current[2] - rest[2]});
            pose.rotation().put(arm, new float[]{idle[3] + current[3] - rest[3], idle[4] + current[4] - rest[4],
                    idle[5] + current[5] - rest[5]});
        }
        return pose;
    }

    private static String actionPose(AnimationRenderer.Pose pose, AbstractClientPlayer player, StyleState style,
                                     MatterNetwork.Status status, int action, double age, double now, boolean fp) {
        boolean crouch = player.isCrouching();
        switch (action) {
            case 1 -> {
                strike(pose, 1, age, fp);
                strike(pose, 2, age, fp);
            }
            case 2 -> strike(pose, 1, age, fp);
            case 3 -> overlayUpper(pose, sample(fp ? "fa_fp_skill3" : "fa_skill3", age, false), crouch, 3, 1);
            case 4 -> {
                if (!matter(player)) {
                    for (int arm = 0; arm < 2; arm++) {
                        var hook = status.hook(arm);
                        if (hook == null) continue;
                        double hookAge = Math.max(0, (now - hook.start()) / 20);
                        String clip = MatterAnimationTiming.hitClip(arm + 1, fp) + (status.pinned(arm) ? "_meioloop" : "_inicio");
                        strikeArms(pose, clip, hookAge, 1 << arm, 1, !status.pinned(arm));
                    }
                }
            }
            case 5 -> {
                if (!matter(player)) overlayUpper(pose, sample(fp ? "fa_fp_skillslash" : "fa_skillslash", age, true), crouch, 2, 1);
            }
            case 7 -> {
                if (!matter(player)) strike(pose, 3, age, fp);
            }
            default -> {
                double tail = MatterClient.spinTail(player.getUUID(), now);
                if (tail > .003) overlayUpper(pose, sample(fp ? "fa_fp_skill3" : "fa_skill3",
                        MatterClient.spinAge(player.getUUID(), now) / 20, false), crouch, 3, (float)tail);
            }
        }
        return action == 0 ? "" : "|skill" + action + "@" + status.start();
    }

    private static void strike(AnimationRenderer.Pose pose, int combo, double age, boolean fp) {
        double release = MatterAnimationTiming.HIT_THROW, arrival = MatterAnimationTiming.HIT_CATCH;
        String prefix = MatterAnimationTiming.hitClip(combo, fp);
        if (age < release) strikeArms(pose, prefix + "_inicio", age, combo, 1, true);
        else if (age < arrival) strikeArms(pose, prefix + "_meioloop", age - release, combo, 1, false);
        else catchArms(pose, prefix, age - arrival, combo, fp);
    }

    private static void liveStrike(AnimationRenderer.Pose pose, MatterNetwork.StrikeView strike, Playback playback,
                                     double now, boolean fp, boolean crouch) {
        int combo = strike.combo();
        String prefix = MatterAnimationTiming.hitClip(combo, fp);
        double age = Math.max(0, now - strike.start());
        int release = MatterAnimationTiming.HIT_RELEASE_TICK;
        if (age < release) {
            strikeArms(pose, prefix + "_inicio", age / 20, combo, 1, true);
            return;
        }
        for (int blade = 0; blade < 2; blade++) {
            int bit = 1 << blade;
            if ((combo & bit) == 0) continue;
            if (strike.caught(blade)) catchArms(pose, prefix, Math.max(0, age - strike.arrival(blade)) / 20, bit, fp);
            else strikeArms(pose, prefix + "_meioloop", (age - release) / 20, bit, 1, false);
        }
        if (!fp && combo == 3 && strike.caught() != combo) {
            var torso = CLIPS.get("fa_hit_combo3_meiotorsoloop");
            int lastArrival = Math.max(strike.rightArrival(), strike.leftArrival());
            double progress = playback.torsoPhase(strike.start(), age, release, lastArrival);
            pose.blendChannels(torso.sampleOnce(torso.length() * progress), "body", 1, !crouch, false);
        }
    }

    private static void catchArms(AnimationRenderer.Pose pose, String prefix, double age, int arms, boolean fp) {
        String name = prefix + "_final";
        double duration = MatterAnimationTiming.seconds(name);
        double playback = age * (fp ? 2.6 : 1);
        float weight = (float)MatterAnimationTiming.ease((duration - playback) / .19);
        if (weight > 0) strikeArms(pose, name, playback, arms, weight, true);
    }

    private static void strikeArms(AnimationRenderer.Pose pose, String name, double age, int arms,
                                   float weight, boolean once) {
        overlayArms(pose, sample("fa_" + name, age, once), arms, weight);
    }

    private static void overlayArms(AnimationRenderer.Pose pose, AnimationRenderer.Pose layer, int arms, float weight) {
        for (int blade = 0; blade < 2; blade++) if ((arms & 1 << blade) != 0) {
            pose.blendChannels(layer, ARMS.get(blade), weight);
            pose.blendChannels(layer, blade == 0 ? "right_item" : "left_item", weight);
        }
    }

    private static void overlayUpper(AnimationRenderer.Pose pose, AnimationRenderer.Pose layer,
                                     boolean crouch, int arms, float weight) {
        pose.blendChannels(layer, "body", weight, !crouch, false);
        pose.blendChannels(layer, "head", weight, !crouch, false);
        overlayArms(pose, layer, arms, weight);
    }

    static AnimationRenderer.Pose sample(String name, double age, boolean once) {
        load();
        var clip = CLIPS.get(name);
        if (clip == null) return new AnimationRenderer.Pose(new HashMap<>(), new HashMap<>(), new HashMap<>());
        return once ? clip.sampleOnce(age) : clip.sample(age);
    }

    static Matrix4f bone(AnimationRenderer.Pose pose, String name) {
        return new Matrix4f(AnimationRenderer.world(name, pose, new HashMap<>(), RIG));
    }

    static float[] origin(String name) {
        return AnimationRenderer.Clip.vec(RIG.get(name).get("origin"));
    }

    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(CLIPS.get("fa_" + name), RIG);
    }

    private static void load() {
        if (loaded) return;
        for (var entry : read("animations/matter.json").getAsJsonObject("animations").entrySet())
            CLIPS.put(entry.getKey(), AnimationRenderer.Clip.read(entry.getValue().getAsJsonObject()));
        for (var element : read("styles/matter_rig.json").getAsJsonArray("groups")) {
            var group = element.getAsJsonObject();
            RIG.put(group.get("name").getAsString(), group);
        }
        loaded = true;
    }

    private static JsonObject read(String file) {
        try (var stream = MC.getResourceManager().getResourceOrThrow(ResourceLocation.fromNamespaceAndPath("fightingarts", file)).open();
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load Matter animation resource " + file, exception);
        }
    }

    private static final class Playback {
        final AnimationRenderer.LegCycle legs = new AnimationRenderer.LegCycle();
        final Blend hand = new Blend(), body = new Blend();
        boolean airborne;
        double takeoff, gestureStart, nextGesture;
        int gesturing = -1;
        long torsoStrike = Long.MIN_VALUE;
        double lastTorsoAge, torsoProgress;

        double torsoPhase(long strike, double age, int launch, int catchAt) {
            if (torsoStrike != strike) {
                torsoStrike = strike;
                torsoProgress = Math.clamp((age - launch) / Math.max(1, catchAt - launch), 0, 1);
            } else if (age > lastTorsoAge) {
                // Keep the current keyframe when an impact shortens the remaining flight.
                double step = (age - lastTorsoAge) / Math.max(.01, catchAt - lastTorsoAge);
                torsoProgress += (1 - torsoProgress) * Math.clamp(step, 0, 1);
            }
            lastTorsoAge = age;
            return torsoProgress;
        }

        void gesture(AnimationRenderer.Pose pose, double now, boolean free) {
            if (nextGesture == 0) nextGesture = now + 1200 + ThreadLocalRandom.current().nextInt(1201);
            if (gesturing < 0 && free && now >= nextGesture) {
                gesturing = ThreadLocalRandom.current().nextInt(2);
                gestureStart = now;
            }
            if (gesturing < 0) return;
            double age = (now - gestureStart) / 20;
            if (!free || age >= 3) {
                gesturing = -1;
                nextGesture = now + 1200 + ThreadLocalRandom.current().nextInt(1201);
                return;
            }
            String side = gesturing == 0 ? "right" : "left";
            var gesture = sample("fa_fp_random_" + side, age, true);
            float weight = (float)(MatterAnimationTiming.ease(age / .18) * MatterAnimationTiming.ease((3 - age) / .18));
            pose.blendChannels(gesture, side + "_arm", weight);
            pose.blendChannels(gesture, side + "_item", weight);
        }
    }

    private static final class Blend {
        String source = "";
        AnimationRenderer.Pose previous;
        AnimationRenderer.PoseTransition transition;
        final net.minecraft.client.model.geom.PartPose[] modelPose = new net.minecraft.client.model.geom.PartPose[6];
        double vanillaSince = Double.NaN;
        double last;

        AnimationRenderer.Pose blend(AnimationRenderer.Pose target, String next, double now, double duration) {
            now = Math.max(last, now);
            if (previous != null && now - last < 12) {
                transition = AnimationRenderer.PoseTransition.between(next, now, source, previous, transition, duration);
                if (transition != null) target = transition.sample(target, now, duration);
            } else transition = null;
            source = next;
            previous = target;
            last = now;
            return target;
        }

        void fadeToVanilla(PlayerModel<?> model, double now) {
            if (modelPose[0] == null || now - last >= 12) return;
            if (Double.isNaN(vanillaSince)) vanillaSince = now;
            float weight = (float)(1 - MatterAnimationTiming.ease((now - vanillaSince) / 7));
            if (weight <= 0) return;
            var parts = modelParts(model);
            for (int i = 0; i < parts.length; i++) {
                var part = parts[i];
                var old = modelPose[i];
                part.x = Mth.lerp(weight, part.x, old.x);
                part.y = Mth.lerp(weight, part.y, old.y);
                part.z = Mth.lerp(weight, part.z, old.z);
                part.xRot += Mth.wrapDegrees((old.xRot - part.xRot) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * weight;
                part.yRot += Mth.wrapDegrees((old.yRot - part.yRot) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * weight;
                part.zRot += Mth.wrapDegrees((old.zRot - part.zRot) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * weight;
            }
            model.hat.copyFrom(model.head);
            model.jacket.copyFrom(model.body);
            model.leftSleeve.copyFrom(model.leftArm);
            model.rightSleeve.copyFrom(model.rightArm);
            model.leftPants.copyFrom(model.leftLeg);
            model.rightPants.copyFrom(model.rightLeg);
        }

        void rememberModel(PlayerModel<?> model) {
            var parts = modelParts(model);
            for (int i = 0; i < parts.length; i++) modelPose[i] = parts[i].storePose();
            vanillaSince = Double.NaN;
        }

        private static net.minecraft.client.model.geom.ModelPart[] modelParts(PlayerModel<?> model) {
            return new net.minecraft.client.model.geom.ModelPart[]{
                    model.head, model.body, model.leftArm, model.rightArm, model.leftLeg, model.rightLeg};
        }
    }
}
