package fightingarts.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.EnxadaAwakening;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.EnxadaNetwork;
import fightingarts.EnxadaSkills;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class EnxadaAnimation {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<String, AnimationRenderer.Clip> CLIPS = new HashMap<>();
    private static final Map<String, JsonObject> RIG = new LinkedHashMap<>();
    private static final String ARM = "right_arm";
    private static final String ITEM = "right_item";
    private static final String ADJUST = "espada_right_item_AJUSTE";
    private static final Map<Integer, EnxadaNetwork.Effect> ACTIONS = new HashMap<>();
    private static final Map<Integer, EnxadaNetwork.Effect> AIM_ARMS = new HashMap<>();
    private static final Map<AbstractClientPlayer, Playback> BODY_PLAYBACK = new WeakHashMap<>();
    private static final Map<AbstractClientPlayer, Playback> HAND_PLAYBACK = new WeakHashMap<>();
    private static final Map<AbstractClientPlayer, Landing> LANDINGS = new WeakHashMap<>();
    private static final Map<AbstractClientPlayer, AnimationRenderer.LegCycle> LEG_CYCLES = new WeakHashMap<>();
    private static final String[] LEGS = {"right_leg", "left_leg"};
    private static final ModelPart RIGHT_SOLE = detachedLeg(-1.9f);
    private static final ModelPart LEFT_SOLE = detachedLeg(1.9f);
    private static final String[] ATTACK_BONES = {
            "body", ARM, ITEM, ADJUST, "left_arm", "left_item", "left_item2", "right_item2"
    };
    private static final double TRANSITION_TICKS = 3;
    private static final double DRAW_HOE = .21;
    private static final double SIMPLE_SHEATH_HOE = .58;
    private static final double TOSS_RELEASE = 2.125;
    private static final double TOSS_CATCH = 2.83333;
    private static final double UPGRADE_TOSS_OFFSET = TOSS_RELEASE - 1.70833;
    private static boolean loaded;

    private EnxadaAnimation() {}

    static void cue(EnxadaNetwork.Effect effect) {
        var channel = effect.data() == EnxadaNetwork.Animation.VINES.ordinal() ? AIM_ARMS : ACTIONS;
        if (effect.duration() == 0) channel.remove(effect.subject());
        else channel.put(effect.subject(), effect);
    }

    static EnxadaNetwork.Animation action(net.minecraft.world.entity.Entity actor) {
        var cue = ACTIONS.get(actor.getId());
        return cue == null || actor.level().getGameTime() - cue.start() > cue.duration() ? null : EnxadaNetwork.Animation.values()[cue.data()];
    }

    static void tick(long now) {
        ACTIONS.values().removeIf(effect -> now - effect.start() >= effect.duration());
        AIM_ARMS.values().removeIf(effect -> now - effect.start() >= effect.duration());
        for (var actor : MC.level.players()) {
            var state = AnimationRenderer.STATES.get(actor.getUUID());
            if (state != null && state.style() == fightingarts.StyleId.ENXADA) AnimationRenderer.tickMotion(actor);
            if (state == null || state.style() != fightingarts.StyleId.ENXADA
                    || !(state.phase().equals("ACTIVE") || AnimationRenderer.keepsLegMotion(state.phase()))) {
                LANDINGS.remove(actor);
                LEG_CYCLES.remove(actor);
                continue;
            }
            boolean inAir = AnimationRenderer.usesAirPose(actor, false);
            Landing landing = LANDINGS.computeIfAbsent(actor, ignored -> new Landing());
            if (inAir && !landing.airborne) {
                landing.takeoff = now;
                if (now >= landing.remoteLeadUntil) legCycle(actor).leadJump(landing.rightLeading);
            }
            if (!inAir && landing.airborne && now - landing.takeoff >= 4) {
                landing.rightLeading = !landing.rightLeading;
            }
            landing.airborne = inAir;
        }
    }

    static void remoteJump(AbstractClientPlayer actor, boolean rightLeading) {
        Landing landing = LANDINGS.computeIfAbsent(actor, ignored -> new Landing());
        landing.rightLeading = rightLeading;
        landing.remoteLeadUntil = actor.level().getGameTime() + 4;
        legCycle(actor).leadJump(rightLeading);
    }

    private static AnimationRenderer.LegCycle legCycle(AbstractClientPlayer player) {
        return LEG_CYCLES.computeIfAbsent(player, ignored -> new AnimationRenderer.LegCycle());
    }

    private static void overlayLegs(AnimationRenderer.Pose pose, AnimationRenderer.LegCycle legs) {
        var gait = legs.gait() == null ? null : CLIPS.get(legs.gait());
        if (gait == null) return;
        var sample = gait.sample(AnimationRenderer.wrapCycle(legs.phase()) * gait.length());
        for (String leg : LEGS) pose.overlayChannels(sample, leg, 7, 7, 7);
    }

    static void clear() {
        ACTIONS.clear();
        AIM_ARMS.clear();
        BODY_PLAYBACK.clear();
        HAND_PLAYBACK.clear();
        LANDINGS.clear();
        LEG_CYCLES.clear();
    }

    private static JsonObject resource(String path) throws java.io.IOException {
        var id = ResourceLocation.fromNamespaceAndPath("fightingarts", path);
        try (var stream = MC.getResourceManager().getResourceOrThrow(id).open();
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    static MobPresentation.Track mobTrack(String name) {
        load();
        return new MobPresentation.Track(CLIPS.get(name), RIG);
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            for (var entry : resource("animations/enxada.json").getAsJsonObject("animations").entrySet()) {
                if (!entry.getKey().endsWith("_legs") && !entry.getKey().endsWith("_upper"))
                    CLIPS.put(entry.getKey().substring(3), AnimationRenderer.Clip.read(entry.getValue().getAsJsonObject()));
            }
            for (var raw : resource("styles/enxada_rig.json").getAsJsonArray("groups")) {
                var group = raw.getAsJsonObject();
                RIG.put(group.get("name").getAsString(), group);
            }
            var walk = CLIPS.get("walk");
            for (String name : new String[]{"walk_left", "walk_right"}) CLIPS.get(name).inheritSwordTracks(walk);
        } catch (Exception exception) {
            com.mojang.logging.LogUtils.getLogger().error("Could not load the Enxada animation rig", exception);
            CLIPS.clear();
            RIG.clear();
        }
    }

    private static float[] property(String bone, String key) {
        return AnimationRenderer.Clip.vec(RIG.get(bone).get(key));
    }

    static boolean drawn(StyleState state, double now) {
        double seconds = (now - state.phaseStart()) / 20;
        return switch (state.phase()) {
            case "OFF" -> false;
            case "DRAWING", StyleService.SIMPLE_DRAWING -> seconds >= DRAW_HOE;
            case "SHEATHING" -> seconds < (state.mode() == StyleMode.SIMPLE ? SIMPLE_SHEATH_HOE : 1.47);
            default -> true;
        };
    }

    private static Frame frame(AbstractClientPlayer player, StyleState state, float partial, boolean fp) {
        load();
        if (CLIPS.isEmpty() || RIG.isEmpty() || state.phase().equals("OFF")) return null;
        double now = player.level().getGameTime() + partial;
        double time = EnxadaAwakening.seconds(now - state.phaseStart());
        double dx = player.getX() - player.xo, dz = player.getZ() - player.zo;
        double speed = Math.hypot(dx, dz);
        boolean moving = speed > .014;
        boolean airborne = AnimationRenderer.usesAirPose(player, fp);
        String transition = EnxadaAnimationTiming.transition(state.phase(), state.mode());
        if (transition != null) {
            boolean sheathing = state.phase().equals("SHEATHING");
            var pose = fp && sheathing && state.mode().hasSkills()
                    ? clip("fp_embainhar", time) : perspective(transition, time, fp);
            if (!fp && AnimationRenderer.keepsLegMotion(state.phase())) {
                String gait = moving ? AnimationRenderer.walkingGait(player, dx, dz).substring(3) : null;
                var legs = legCycle(player);
                legs.update(now, airborne, airborne && gait == null ? "walk" : gait, speed, player.getAbilities().flying, CLIPS, "");
                if (legs.gait() != null) {
                    overlayLegs(pose, legs);
                    transition += "|" + legs.gait();
                }
            }
            return blend(player, fp, now, transition, pose, 0);
        }

        double cycle = (now / 20 + Math.floorMod(player.getId(), 7) * .173);
        String movingGait = moving ? (EnxadaEffects.fogRunner(player) || EnxadaEffects.sliding(player) ? "run"
                : AnimationRenderer.walkingGait(player, dx, dz).substring(3)) : null;
        String gait;
        if (airborne) {
            gait = player.getDeltaMovement().y > .015 ? "jump" : player.fallDistance > 2 ? "fall_loop" : "fall";
            Landing air = LANDINGS.get(player);
            if (air != null && air.airborne) cycle = Math.max(0, (now - air.takeoff) / 20);
        } else if (moving) {
            gait = fp ? AnimationRenderer.firstPersonGait(player, true, player.isSprinting() || EnxadaEffects.fogRunner(player)) : movingGait;
        } else if (fp) {
            gait = "idle";
        } else {
            boolean secondary = Math.floorMod((int)(now / 80 + player.getId()), 4) == 1;
            gait = (player.isCrouching() ? "idle_crouch" : "idle") + (secondary ? "2" : "");
        }
        AnimationRenderer.Pose base = clip(fp ? "fp_" + gait : gait, cycle);
        String source = gait;
        var cue = ACTIONS.get(player.getId());
        EnxadaNetwork.Animation action = null;
        String footfallGait = null;
        float attackAim = 0;
        if (active(cue, now)) {
            double age = Math.max(0, (CombatFeedbackClient.poseTick(player.getUUID(), now, cue.start()) - cue.start()) / 20);
            action = EnxadaNetwork.Animation.values()[cue.data()];
            String name = actionClip(action, age);
            var skill = fp && action == EnxadaNetwork.Animation.SLIDE ? firstPersonSlide(age, player.onGround())
                    : perspective(name, actionTime(action, age), fp);
            source += "|" + name;
            switch (action) {
                case CHARGE, SLIDE, GRAB, BURY -> {
                    base = skill;
                    source = name;
                }
                case HIT_ONE, HIT_TWO -> {
                    int combo = action == EnxadaNetwork.Animation.HIT_ONE ? 1 : 2;
                    var strike = perspective(name, strikeSample(combo, age), fp);
                    attackAim = strikeWeight(combo, age);
                    blendStrike(base, strike, player.isCrouching() && !fp, attackAim);
                }
                default -> {
                    float weight = (float)AttackHotbar.ease((cue.start() + cue.duration() - now) / TRANSITION_TICKS);
                    for (String bone : ATTACK_BONES) base.blendChannels(skill, bone, weight);
                }
            }
        }
        if (action == null || action == EnxadaNetwork.Animation.CHARGE || action == EnxadaNetwork.Animation.SLIDE
                || action == EnxadaNetwork.Animation.HIT_ONE || action == EnxadaNetwork.Animation.HIT_TWO) {
            if (!fp) {
                double touchAge = AnimationRenderer.landingAge(player, now);
                var groundClip = CLIPS.get("fall_ground");
                double duration = groundClip.length();
                if (!airborne && touchAge >= 0 && touchAge < duration) {
                    String name = AnimationRenderer.walkingLanding(player, (long)now, speed)
                            ? "fall_ground_walk_transition" : "fall_ground";
                    var landing = CLIPS.get(name).sampleOnce(touchAge);
                    float weight = (float)(1 - AttackHotbar.ease((touchAge - (duration - .25)) / .25));
                    if (attackAim > 0) {
                        for (String leg : LEGS) base.blendChannels(landing, leg, weight);
                    } else base = base.mix(landing, weight);
                    source += "|" + name;
                }
                var legs = legCycle(player);
                if (action == EnxadaNetwork.Animation.CHARGE || action == EnxadaNetwork.Animation.SLIDE) movingGait = "run";
                if (airborne && movingGait == null) movingGait = "walk";
                legs.update(now, airborne, movingGait, speed, player.getAbilities().flying, CLIPS, "");
                boolean stepping = action == null || action == EnxadaNetwork.Animation.HIT_ONE
                        || action == EnxadaNetwork.Animation.HIT_TWO;
                if (airborne || stepping && touchAge >= duration) {
                    overlayLegs(base, legs);
                    if (!airborne && moving) footfallGait = legs.gait();
                }
            }
        }
        float aim = 0;
        var vines = AIM_ARMS.get(player.getId());
        if (active(vines, now)) {
            double elapsed = Math.max(0, now - vines.start());
            aim = (float)(AttackHotbar.ease(elapsed / TRANSITION_TICKS)
                    * AttackHotbar.ease((vines.duration() - elapsed) / TRANSITION_TICKS));
            base.blendChannels(perspective("skill5", elapsed / 20, fp), ARM, aim);
        }
        if (fp) {
            double gesture = ((now + Math.floorMod(player.getId(), 127)) % 421 - 376) / 20;
            if (gesture >= 0) {
                float weight = (float)(AttackHotbar.ease(gesture / .15) * AttackHotbar.ease((2.25 - gesture) / .16));
                var gesturePose = clip("fp_random_right", gesture);
                base.blendChannels(gesturePose, ARM, weight);
                base.blendChannels(gesturePose, ITEM, weight);
            }
        }
        var guard = DefenseClient.pose(player, state);
        if (guard != null) {
            String prefix = fp ? "fp_defend_" : "defend_";
            var guarding = AnimationRenderer.guardAnimation(guard, now, CLIPS.get(prefix + "start"), CLIPS.get(prefix + "loop"));
            if (guarding != null) {
                float weight = AnimationRenderer.guardWeight(guard, now);
                base.blendChannels(guarding, ARM, weight);
                base.blendChannels(guarding, ITEM, weight);
                base.blendChannels(guarding, "left_arm", weight);
                aim = 0;
                attackAim = 0;
            }
        }
        Frame frame = blend(player, fp, now, source, base, Math.max(aim, attackAim));
        if (guard != null && guard.raiseProgress(now) > 0) return frame;
        double strikeAge = (now - state.comboStart()) / 20;
        int combo = state.combo();
        if ((combo != 1 && combo != 2) || strikeAge < 0 || strikeAge >= .5)
            return new Frame(frame.pose, frame.aim, footfallGait);
        float weight = strikeWeight(combo, strikeAge);
        var pose = frame.pose.copy();
        blendStrike(pose, perspective(combo == 1 ? "hit_combo1" : "hit_combo2", strikeSample(combo, strikeAge), fp),
                player.isCrouching() && !fp, weight);
        return new Frame(pose, frame.aim + (1 - frame.aim) * weight, footfallGait);
    }

    private static void blendStrike(AnimationRenderer.Pose base, AnimationRenderer.Pose strike, boolean crouching,
                                    float weight) {
        base.blendChannels(strike, ARM, weight, true, false);
        if (crouching) {
            base.blendChannels(strike, "body", weight, false, false);
            base.blendChannels(strike, "head", weight, false, false);
        }
    }

    private static double strikeSample(int combo, double age) {
        // Combo two opens at the apex of the backswing. Give that pose time to read before following through.
        double motion = Math.max(0, age - (combo == 2 ? .093 : 0));
        return motion < .16 ? motion : .16 + (motion - .16) * 3;
    }

    private static float strikeWeight(int combo, double age) {
        double rise = AttackHotbar.ease(age / (combo == 2 ? .09 : .035));
        return (float)(rise * AttackHotbar.ease((.5 - age) / .14));
    }

    private static AnimationRenderer.Pose firstPersonSlide(double age, boolean grounded) {
        var slide = clip("skill4", age).transform(ARM);
        var start = clip("skill4", 0).transform(ARM);
        var pose = clip("fp_idle", 0);
        var grip = pose.transform(ARM);
        float bob = grounded ? .28f : .12f;
        pose.position().put(ARM, new float[]{grip[0] + .20f, grip[1] - 1.55f + (slide[1] - start[1]) * bob,
                grip[2] - 1.40f});
        pose.rotation().put(ARM, new float[]{grip[3] - 13 + (slide[3] - start[3]) * .32f, grip[4] + 9, grip[5] - 6});
        return pose;
    }

    private static boolean active(EnxadaNetwork.Effect cue, double now) {
        return cue != null && now < cue.start() + cue.duration();
    }

    private static String actionClip(EnxadaNetwork.Animation action, double age) {
        return switch (action) {
            case CHARGE -> "run";
            case SLIDE -> "skill4";
            case HIT_ONE -> "hit_combo1";
            case HIT_TWO -> "hit_combo2";
            case CHOP_PREPARE -> "attack_falling";
            case CHOP_FAST_PREPARE -> age < .10 ? "hit_falling" : "attack_falling";
            case CHOP_HIT, CHOP_FAST_HIT -> "hit_falling";
            case GRAB -> "skill1";
            case VINES -> "skill5";
            case BURY -> "skill6";
        };
    }

    private static double actionTime(EnxadaNetwork.Animation action, double age) {
        return switch (action) {
            case CHOP_FAST_PREPARE -> (age < .10 ? age : age - .10) * 1.5;
            case CHOP_FAST_HIT -> age * 1.5;
            case GRAB -> age * EnxadaSkills.GRAB_SPEED;
            default -> age;
        };
    }

    private static Frame blend(AbstractClientPlayer player, boolean fp, double tick, String source,
                               AnimationRenderer.Pose pose, float aim) {
        var playback = fp ? HAND_PLAYBACK : BODY_PLAYBACK;
        var previous = playback.get(player);
        AnimationRenderer.PoseTransition transition = null;
        if (previous != null && tick >= previous.tick && tick - previous.tick < 20) {
            transition = AnimationRenderer.PoseTransition.between(source, tick, previous.source, previous.pose,
                    previous.transition, TRANSITION_TICKS);
        }
        if (transition != null) pose = transition.sample(pose, tick, TRANSITION_TICKS);
        playback.put(player, new Playback(source, tick, transition, pose));
        return new Frame(pose, aim, null);
    }

    private static AnimationRenderer.Pose perspective(String name, double time, boolean fp) {
        if (!fp) return clip(name, time);
        String view = switch (name) {
            case "hit_combo1" -> "fp_hitcombo1";
            case "hit_combo2" -> "fp_hitcombo2";
            case "hit_falling" -> "fp_hitfalling";
            default -> "fp_" + name;
        };
        return CLIPS.containsKey(view) ? clip(view, time) : adapted(name, time);
    }

    private static AnimationRenderer.Pose clip(String name, double time) {
        var clip = CLIPS.getOrDefault(name, CLIPS.get(name.startsWith("fp_") ? "fp_idle" : "idle"));
        return clip.sample(Math.max(0, time));
    }

    private static AnimationRenderer.Pose adapted(String name, double time) {
        var source = clip(name, time);
        var reference = clip("idle", 0);
        var fp = clip("fp_idle", time);
        for (String bone : new String[]{ARM, ITEM}) {
            float[] base = fp.transform(bone), action = source.transform(bone), rest = reference.transform(bone);
            fp.position().put(bone, new float[]{base[0] + (action[0] - rest[0]) * .39f,
                    base[1] + (action[1] - rest[1]) * .39f, base[2] + (action[2] - rest[2]) * .39f});
            fp.rotation().put(bone, new float[]{base[3] + Mth.wrapDegrees(action[3] - rest[3]) * .46f,
                    base[4] + Mth.wrapDegrees(action[4] - rest[4]) * .46f,
                    base[5] + Mth.wrapDegrees(action[5] - rest[5]) * .46f});
        }
        return fp;
    }

    static void apply(PlayerModel<?> model, AbstractClientPlayer player, StyleState state, float partial) {
        var frame = frame(player, state, partial, false);
        if (frame == null) return;
        AnimationRenderer.apply(model, frame.pose, state.phase().equals("ACTIVE"), RIG);
        AnimationRenderer.aimArm(model.rightArm, player, partial, frame.aim);
        if (state.phase().equals("ACTIVE")) ConsumableClient.poseLeftArm(model, player, partial);
        model.hat.copyFrom(model.head);
        model.jacket.copyFrom(model.body);
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
    }

    private static ModelPart detachedLeg(float x) {
        var part = new ModelPart(List.of(), Map.of());
        part.setInitialPose(PartPose.offset(x, 12, .1f));
        return part;
    }

    static FootfallPose footfallPose(AbstractClientPlayer player, StyleState state) {
        var frame = frame(player, state, 0, false);
        return frame == null ? null : new FootfallPose(frame.pose, frame.footfallGait,
                AnimationRenderer.wrapCycle(legCycle(player).phase()));
    }

    record FootfallPose(AnimationRenderer.Pose pose, String gait, double phase) {
        double markerPhase() {
            return markerTime() / CLIPS.get(gait).length();
        }

        private double markerTime() {
            return switch (gait) {
                case "run" -> .29167;
                case "walk_crouch" -> .5;
                default -> .41667;
            };
        }

        Vec3[] soles(AbstractClientPlayer player, Vec3 position, float yaw, int marker) {
            var sampled = pose;
            if (marker >= 0) {
                sampled = pose.copy();
                var contact = CLIPS.get(gait).sampleOnce(marker == 0 ? 0 : markerTime());
                for (String leg : LEGS) sampled.overlayChannels(contact, leg, 7, 7, 7);
            }
            return EnxadaAnimation.soles(player, sampled, position, yaw);
        }
    }

    private static Vec3[] soles(AbstractClientPlayer player, AnimationRenderer.Pose pose, Vec3 position, float yaw) {
        AnimationRenderer.applyLegs(RIGHT_SOLE, LEFT_SOLE, pose, RIG);
        // Match PlayerRenderer's body rotation, model scale and crouch offset.
        var renderer = MC.getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer instanceof PlayerRenderer playerRenderer)) return null;
        Vec3 offset = playerRenderer.getRenderOffset(player, 1);
        float scale = .9375f * player.getScale();
        var stack = new PoseStack();
        stack.mulPose(Axis.YP.rotationDegrees(180 - yaw - (float)spin(player, 0)));
        stack.scale(-scale, -scale, scale);
        stack.translate(0, -1.501, 0);
        Vec3 base = position.add(offset);
        return new Vec3[]{sole(stack, RIGHT_SOLE).add(base), sole(stack, LEFT_SOLE).add(base)};
    }

    private static Vec3 sole(PoseStack stack, ModelPart leg) {
        stack.pushPose();
        leg.translateAndRotate(stack);
        var transform = stack.last().pose();
        var heel = transform.transformPosition(0, 12 / 16f, 2 / 16f, new Vector3f());
        var toe = transform.transformPosition(0, 12 / 16f, -2 / 16f, new Vector3f());
        stack.popPose();
        // Use the part of the sole nearest the ground, moving continuously from heel to toe.
        return new Vec3(heel).lerp(new Vec3(toe), Math.clamp(.5 + (heel.y - toe.y) * 18, 0, 1));
    }

    static double spin(AbstractClientPlayer player, float partial) {
        var cue = ACTIONS.get(player.getId());
        if (cue == null || cue.data() != EnxadaNetwork.Animation.GRAB.ordinal()) return 0;
        return EnxadaSkills.spinDegrees((player.level().getGameTime() + partial - cue.start()) / 20);
    }

    static double simpleHandDrop(StyleState state, double seconds) {
        if (state.mode() != StyleMode.SIMPLE) return 0;
        if (state.phase().equals(StyleService.SIMPLE_DRAWING)) {
            if (seconds < DRAW_HOE) return AttackHotbar.ease(seconds / DRAW_HOE);
            return 1 - AttackHotbar.ease((seconds - DRAW_HOE) / .42);
        }
        if (state.phase().equals("SHEATHING")) return AttackHotbar.ease((seconds - .24) / (SIMPLE_SHEATH_HOE - .24));
        return 0;
    }

    private static Vec3 commonTossOffset(double time, AnimationRenderer.Clip clip, boolean upgrading) {
        double release = TOSS_RELEASE - (upgrading ? UPGRADE_TOSS_OFFSET : 0);
        double catchAt = TOSS_CATCH - (upgrading ? UPGRADE_TOSS_OFFSET : 0);
        if (time < release || time >= catchAt) return Vec3.ZERO;
        double progress = (time - release) / (catchAt - release);
        double arc = 4 * progress * (1 - progress);
        if (clip != null) {
            var item = clip.sampleOnce(time).transform(ITEM);
            var held = clip.sampleOnce(release - .001).transform(ITEM);
            Vec3 offset = new Vec3(held[0] - item[0], held[1] - item[1], item[2] - held[2]).scale(1 / 16.0);
            if (Double.isFinite(offset.lengthSqr()) && offset.lengthSqr() >= .36 * arc * arc) return offset;
        }
        // Keep a continuous toss if the authored item track is missing or flat.
        return new Vec3(-.7, 2.15, -.25).scale(arc);
    }

    static Vec3 commonTossOffset(double time, boolean upgrading) {
        load();
        return commonTossOffset(time, CLIPS.get(upgrading ? "enter_mode_common2" : "enter_mode_common"), upgrading);
    }

    static double commonTossFraming(double time, boolean upgrading) {
        if (upgrading) time += UPGRADE_TOSS_OFFSET;
        return AttackHotbar.ease((time - (TOSS_RELEASE - .28)) / .50)
                * AttackHotbar.ease(((TOSS_CATCH + .20) - time) / .43);
    }

    static void firstPerson(AbstractClientPlayer player, StyleState state, RenderHandEvent event) {
        var frame = frame(player, state, event.getPartialTick(), true);
        if (frame == null || !(MC.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        var model = renderer.getModel();
        var pose = event.getPoseStack();
        var buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        float[] arm = frame.pose.transform(ARM);
        float[] pivot = property(ARM, "origin");
        double now = player.level().getGameTime() + (double)event.getPartialTick();
        double handDrop = simpleHandDrop(state, (now - state.phaseStart()) / 20);
        pose.pushPose();
        pose.translate((pivot[0] + arm[0] - 1.25) / 16, (pivot[1] + arm[1] - 28) / 16 - 1.25 * handDrop,
                (pivot[2] + arm[2] - 3) / 16);
        rotate(pose, arm[3], arm[4], arm[5]);
        pose.scale(arm[6], arm[7], arm[8]);
        pose.pushPose();
        pose.scale(1, -1, 1);
        var skin = buffers.getBuffer(RenderType.entityCutoutNoCull(player.getSkin().texture()));
        FirstPersonStyleRenderer.renderDetached(model.rightArm, pose, skin, light);
        FirstPersonStyleRenderer.renderDetached(model.rightSleeve, pose, skin, light);
        pose.popPose();
        if (drawn(state, now))
            item(pose, buffers, light, player, state.swords().getFirst(), frame.pose, true, Vec3.ZERO);
        pose.popPose();
    }

    static void thirdPerson(AbstractClientPlayer player, StyleState state, PlayerModel<?> model, PoseStack pose,
                            MultiBufferSource buffers, int light, float partial) {
        var hoe = state.swords().getFirst();
        boolean drawn = drawn(state, player.level().getGameTime() + partial);
        var frame = drawn ? frame(player, state, partial, false) : null;
        pose.pushPose();
        if (drawn && frame != null) {
            model.rightArm.translateAndRotate(pose);
            double seconds = (player.level().getGameTime() + partial - state.phaseStart()) / 20;
            Vec3 toss = switch (state.phase()) {
                case "DRAWING" -> commonTossOffset(seconds, false);
                case "UPGRADING" -> commonTossOffset(seconds, true);
                default -> Vec3.ZERO;
            };
            item(pose, buffers, light, player, hoe, frame.pose, false, toss);
        } else if (!drawn) {
            model.body.translateAndRotate(pose);
            // Horizontal across the lower back, with the blade on the player's left.
            pose.translate(0, .62, .196);
            pose.mulPose(Axis.ZP.rotationDegrees(-135));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(1.02f, 1.02f, 1.02f);
            MC.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, hoe, ItemDisplayContext.NONE, false,
                    pose, buffers, light);
        }
        pose.popPose();
    }

    static void item(PoseStack pose, MultiBufferSource buffers, int light, net.minecraft.world.entity.LivingEntity player,
                             ItemStack item, AnimationRenderer.Pose animation, boolean fp, Vec3 toss) {
        float[] a = animation.transform(ITEM), b = animation.transform(ADJUST);
        float[] angles = property(ADJUST, "rotation");
        int sy = fp ? 1 : -1;
        pose.pushPose();
        float gripX = (1 + SwordModel.slimHandOffset(player, false)) / 16;
        pose.translate(fp ? gripX : -gripX, fp ? -8.5 / 16 : 8.5 / 16, 0);
        if (fp) pose.translate(0, 0, .035);
        else pose.translate(toss.x, toss.y, toss.z);
        rotate(pose, sy * a[3], sy * a[4], a[5]);
        rotate(pose, sy * (angles[0] + b[3]), sy * (angles[1] + b[4]), angles[2] + b[5]);
        if (fp) {
            pose.scale(.84f * b[6], .84f * b[7], .84f * b[8]);
            pose.mulPose(new Quaternionf().rotationAxis(Mth.PI, .70710677f, .70710677f, 0));
        } else {
            // Convert the item's mesh to the third-person rig axes just like its locator.
            pose.scale(.84f, .84f, .84f);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.mulPose(new Quaternionf().rotationAxis(Mth.PI, .70710677f, .70710677f, 0));
        }
        // The grip is at (4.5, 12.5) in the 16-pixel hoe sprite in both views.
        pose.translate(7 / 32.0, 9 / 32.0, 0);
        MC.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player, item, ItemDisplayContext.NONE, false,
                pose, buffers, light);
        pose.popPose();
    }

    private static void rotate(PoseStack pose, float x, float y, float z) {
        pose.mulPose(new Quaternionf().rotationZYX(z * Mth.DEG_TO_RAD, y * Mth.DEG_TO_RAD, x * Mth.DEG_TO_RAD));
    }

    private record Frame(AnimationRenderer.Pose pose, float aim, String footfallGait) {}
    private record Playback(String source, double tick, AnimationRenderer.PoseTransition transition, AnimationRenderer.Pose pose) {}
    private static final class Landing {
        long takeoff;
        long remoteLeadUntil;
        boolean airborne, rightLeading = true;
    }
}
