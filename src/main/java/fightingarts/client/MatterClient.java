package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.MatterGrapple;
import fightingarts.MatterNetwork;
import fightingarts.MatterRecall;
import fightingarts.MatterSkillSpec;
import fightingarts.MatterSpin;
import fightingarts.MatterTargeting;
import fightingarts.SantoryuSkills;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

public final class MatterClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final KeyMapping FORM = new KeyMapping("key.fightingarts.matter.form", GLFW.GLFW_KEY_R, "Fighting Arts");
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final Map<UUID, TimedStatus> STATES = new HashMap<>();
    private static final Map<UUID, Lean> LEANS = new HashMap<>();
    private static ClientLevel world;
    private static long lastControls = Long.MIN_VALUE, lastJump = Long.MIN_VALUE, nextPreview;
    private static long titleAt = Long.MIN_VALUE;
    private static int lastBits;
    private static long releasedHook = Long.MIN_VALUE, pullJumpAt = -1, localPullJump = -1;
    private static final RopePrediction[] ROPES = {new RopePrediction(), new RopePrediction()};
    private static boolean jumped;
    private static int aimingSkill;
    private static StyleMode aimingMode;
    private static boolean aimingMatter;
    private static net.minecraft.world.entity.LivingEntity aimTarget;
    private static Vec3 aimMark;
    private static MatterNetwork.DomainView domain;
    private static MatterNetwork.DomainItems items;
    private static long revealAt;
    private static net.minecraft.client.CameraType domainPerspective;

    private MatterClient() {}

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("fightingarts", "textures/matter/" + name + ".png");
    }

    static void install(IEventBus bus) {
        bus.addListener(MatterBladeMaterial::register);
        bus.addListener(MatterEyesMaterial::register);
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(FORM));
        bus.addListener((RegisterClientReloadListenersEvent event) -> event.registerReloadListener(
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener)manager -> {
                    MatterBloom.reload();
                    MatterRebuildEffects.reload();
                }));
        MatterNetwork.clientStatus = status -> {
            updateWorld();
            TimedStatus previous = STATES.get(status.owner());
            long received = MC.level == null ? 0 : MC.level.getGameTime();
            SpinExit exit = previous == null ? null : previous.spinExit;
            if (status.action() != 0 || status.bladeMask() != 0) exit = null;
            else if (previous != null && previous.value.action() == 3)
                exit = new SpinExit(previous.value.start(), received);
            STATES.put(status.owner(), new TimedStatus(status, previous == null ? status : previous.value, received, exit));
            var style = AnimationRenderer.STATES.get(status.owner());
            if (style != null) MatterCinematic.observe(style);
            if (MC.player != null && status.owner().equals(MC.player.getUUID()) && !status.has(MatterNetwork.MARK))
                MatterVisuals.clearMark();
            if (MC.player != null && status.owner().equals(MC.player.getUUID()) && status.action() != 4)
                releasedHook = Long.MIN_VALUE;
            if (MC.player != null && status.owner().equals(MC.player.getUUID()) && status.start() != releasedHook) {
                for (int arm = 0; arm < 2; arm++) ROPES[arm].receive(status.hook(arm));
            }
        };
        MatterNetwork.clientEffect = effect -> { updateWorld(); MatterVisuals.receive(effect); };
        MatterNetwork.clientRecall = recall -> { updateWorld(); MatterDissolve.receive(recall); };
        MatterNetwork.clientRide = ride -> { updateWorld(); MatterChainClient.receive(ride); };
        MatterNetwork.clientRebuilt = effect -> { updateWorld(); MatterRebuildEffects.receive(effect); };
        MatterNetwork.clientRebuildFlow = flow -> { updateWorld(); MatterRebuildEffects.branches(flow); };
        MatterNetwork.clientRebuildPreview = preview -> {
            if (rebuildPreview()) MatterRebuildEffects.preview(preview);
        };
        MatterNetwork.clientDomain = next -> {
            updateWorld();
            long tick = MC.level == null ? 0 : MC.level.getGameTime();
            if (next.stage() == 0) revealAt = tick;
            if (next.stage() == 2 && domain != null && domain.stage() == 2 && next.role() == domain.role())
                next = new MatterNetwork.DomainView(next.caster(), next.target(), next.role(), domain.start(), 2);
            domain = next.stage() == 0 ? null : next;
            if (domain == null) {
                restoreDomainCamera();
                items = null;
                MatterDomainPanel.clear();
            }
        };
        MatterNetwork.clientItems = next -> items = next;
        var events = NeoForge.EVENT_BUS;
        events.addListener((InputEvent.Key event) -> {
            if (event.getAction() == GLFW.GLFW_PRESS && MC.options.keySprint.matches(event.getKey(), event.getScanCode()))
                reelPress();
        });
        events.addListener((InputEvent.MouseButton.Post event) -> {
            if (event.getAction() == GLFW.GLFW_PRESS && MC.options.keySprint.matchesMouse(event.getButton()))
                reelPress();
        });
        events.addListener(MatterClient::tick);
        events.addListener(MatterClient::ropeMovement);
        events.addListener(EventPriority.LOWEST, MatterClient::hud);
        events.addListener(EventPriority.HIGHEST, MatterClient::domainLayers);
        events.addListener(EventPriority.HIGH, MatterCloudPass::render);
        events.addListener(MatterVisuals::render);
        events.addListener(MatterBloom::composite);
        events.addListener(MatterClient::hideEntity);
        events.addListener(MatterClient::hideName);
        events.addListener(MatterClient::focusCamera);
        events.addListener(MatterVisuals::lightningShake);
        events.addListener(MatterCinematic::shakePickup);
        events.addListener(EventPriority.LOWEST, MatterClient::fog);
        events.addListener(EventPriority.LOWEST, MatterClient::fogDepth);
        AwakeningAtmosphere.register(MatterVisuals::atmosphere);
        AwakeningAtmosphere.register(MatterCinematic::atmosphere);
    }

    private static void reelPress() {
        if (MC.screen != null || MC.getOverlay() != null || MC.options.keyShift.isDown() || !equipped()) return;
        var status = local();
        if (status != null && status.action() == 4 && status.start() != releasedHook
                && (tethered(status, 0) || tethered(status, 1)))
            MatterNetwork.input(MatterNetwork.REEL_PRESS, 0);
    }

    private static void updateWorld() {
        if (world == MC.level) return;
        world = MC.level;
        STATES.clear();
        LEANS.clear();
        MatterChainClient.clear();
        MatterVisuals.clear();
        MatterRebuildEffects.clear();
        MatterWeaponRig.clear();
        MatterAnimation.clear();
        MatterCinematic.clear();
        MatterCloudPass.clear();
        MatterDomainPanel.clear();
        MatterBloom.release();
        lastControls = lastJump = Long.MIN_VALUE;
        lastBits = 0;
        releasedHook = Long.MIN_VALUE;
        pullJumpAt = localPullJump = -1;
        for (var rope : ROPES) rope.receive(null);
        jumped = false;
        clearAim();
        if (world == null) {
            restoreDomainCamera();
            domain = null;
            items = null;
            titleAt = Long.MIN_VALUE;
            revealAt = Long.MIN_VALUE;
        }
    }

    public static boolean equipped() {
        var style = StyleClient.local();
        return style != null && style.style() == StyleId.MATERIA;
    }

    public static boolean hands() {
        StyleState style = StyleClient.local();
        return equipped() && style.swords().size() == 2 && !style.phase().equals("OFF");
    }

    public static boolean blackSky() {
        return MC.level != null && MC.level.dimension().location().toString().equals("fightingarts:matter_domain");
    }

    public static boolean domainLocked() { return domain != null; }

    static MatterNetwork.Status status(UUID owner) {
        TimedStatus state = STATES.get(owner);
        return state == null ? null : state.value;
    }

    public static float spin(net.minecraft.world.entity.Entity player, float partial) {
        TimedStatus sample = STATES.get(player.getUUID());
        if (!(player instanceof AbstractClientPlayer) || sample == null) return 0;
        double now = player.level().getGameTime() + partial;
        var status = sample.value;
        if (status.action() == 3)
            return (float)(-((now - status.start()) * 32 * AttackHotbar.ease((now - status.start()) / 5) % 360));
        SpinExit exit = sample.spinExit;
        if (exit == null || now - exit.end >= 12) return 0;
        double active = exit.end - exit.start;
        double angle = active * 32 * AttackHotbar.ease(active / 5);
        double t = Math.clamp((now - exit.end) / 12, 0, 1);
        double finish = Math.ceil((angle + 130) / 360) * 360;
        return (float)(-((angle + (finish - angle) * AttackHotbar.ease(t) + 32 * 12 * t * (1 - t) * (1 - t)) % 360));
    }

    static double spinTail(UUID owner, double now) {
        TimedStatus sample = STATES.get(owner);
        return sample == null || sample.spinExit == null ? 0 : 1 - AttackHotbar.ease((now - sample.spinExit.end) / 12);
    }

    static double spinAge(UUID owner, double now) {
        TimedStatus sample = STATES.get(owner);
        return sample == null ? 0 : now - (sample.spinExit == null ? sample.value.start() : sample.spinExit.start);
    }

    static MatterNetwork.Status local() {
        return MC.player == null ? null : status(MC.player.getUUID());
    }

    static Vec3 blade(UUID owner, int blade, float partial) {
        TimedStatus sample = STATES.get(owner);
        if (sample == null) return null;
        if (sample.value.action() == 3 && MC.level.getPlayerByUUID(owner) instanceof AbstractClientPlayer actor) {
            double age = MC.level.getGameTime() + partial - sample.value.start();
            return MatterSpin.blade(actor.getPosition(partial), age, blade, MatterSpin.extend(age));
        }
        if (sample.spinExit != null && MC.level.getPlayerByUUID(owner) instanceof AbstractClientPlayer actor) {
            double now = MC.level.getGameTime() + partial;
            double tail = spinTail(owner, now);
            if (tail > .003) {
                double age = sample.spinExit.end - sample.spinExit.start + (now - sample.spinExit.end) * .55;
                double reach = MatterSpin.extend(sample.spinExit.end - sample.spinExit.start);
                Vec3 tip = MatterSpin.blade(actor.getPosition(partial), age, blade, reach);
                var anchors = MatterWeaponRig.anchors(owner, now);
                Vec3 hand = anchors == null ? actor.getPosition(partial).add(0, 1.08, 0) : anchors.pommels()[blade];
                return hand.lerp(tip, tail);
            }
        }
        if ((sample.value.bladeMask() & (1 << blade)) == 0) return null;
        Vec3 to = blade == 0 ? sample.value.right() : sample.value.left();
        if ((sample.previous.bladeMask() & (1 << blade)) == 0 || MC.level.getGameTime() > sample.received) return to;
        Vec3 from = blade == 0 ? sample.previous.right() : sample.previous.left();
        return from.lerp(to, partial);
    }

    static Vec3 bladeHeading(UUID owner, int blade, Vec3 fallback) {
        TimedStatus sample = STATES.get(owner);
        if (sample == null) return fallback;
        if (sample.value.action() == 3) {
            double angle = MatterSpin.angle(MC.level.getGameTime() - sample.value.start()) + blade * Math.PI;
            return new Vec3(-Math.sin(angle), .08, Math.cos(angle));
        }
        if (sample.value.pinned(blade) && sample.value.hook(blade) != null) return sample.value.hook(blade).direction();
        if ((sample.previous.bladeMask() & 1 << blade) == 0) return fallback;
        Vec3 direction = blade == 0 ? sample.value.right().subtract(sample.previous.right())
                : sample.value.left().subtract(sample.previous.left());
        return direction.lengthSqr() < .0009 ? fallback : direction.normalize();
    }

    static void styleChanged(StyleState before, StyleState next) {
        if (MC.player == null || !MC.player.getUUID().equals(next.playerId()) || next.style() != StyleId.MATERIA) return;
        if (next.phase().equals("ACTIVE") && (before == null || before.phase().equals("ACTIVE")
                || before.mode() != next.mode()) && next.mode().hasSkills()) titleAt = next.phaseStart();
    }

    static net.minecraft.network.chat.Component formKey() { return FORM.getTranslatedKeyMessage(); }

    static void globalKeys() {
        while (FORM.consumeClick()) {
            if (equipped()) MatterNetwork.input(MatterNetwork.VARIANT, 0);
            else if (KungFuClient.equipped()) fightingarts.KungFu.input(fightingarts.KungFu.SWITCH);
        }
    }

    static void keys() {
        StyleState style = StyleClient.local();
        for (int i = 0; i < MC.options.keyHotbarSlots.length; i++) {
            while (MC.options.keyHotbarSlots[i].consumeClick()) {
                var status = local();
                boolean matter = isMatter(style, status);
                int skill = MatterSkillSpec.skillForSlot(i + 1, style.mode(), matter);
                if (!style.phase().equals("ACTIVE") || !style.mode().allowsSkill(skill)) continue;
                if (skill == 4 && !matter && domain == null) {
                    if (status != null && (status.action() == 0 || status.action() == 4)
                            && (status.availableHands() != 0 || status.start() == releasedHook))
                        MatterNetwork.input(4, 0);
                } else if (domain == null && wantsAim(skill, matter) && canAim(skill, style, status)) {
                    aimingSkill = skill;
                    aimingMode = style.mode();
                    aimingMatter = matter;
                    updateAim();
                } else if (domain != null || !wantsAim(skill, matter)) MatterNetwork.input(skill, 0);
            }
        }
    }

    private static boolean isMatter(StyleState style, MatterNetwork.Status status) {
        return style != null && style.mode() == StyleMode.AWAKENED && status != null && status.has(MatterNetwork.MATTER);
    }

    private static boolean wantsAim(int skill, boolean matter) {
        return skill >= 1 && skill <= 7 && MatterSkillSpec.get(skill, matter).aim() != MatterSkillSpec.Aim.NONE;
    }

    private static KeyMapping skillKey(int skill, StyleMode mode, boolean matter) {
        return MC.options.keyHotbarSlots[MatterSkillSpec.slotForSkill(skill, mode, matter) - 1];
    }

    private static boolean canAim(int skill, StyleState style, MatterNetwork.Status status) {
        return style != null && style.phase().equals("ACTIVE") && style.mode().allowsSkill(skill) && status != null
                && status.action() == 0 && !status.has(MatterNetwork.ANGEL) && !status.has(MatterNetwork.RECALL) && domain == null
                && (skill == 2 || !DefenseClient.localGuarding()) && status.ready().get(skill - 1) <= MC.level.getGameTime();
    }

    private static void updateAim() {
        Vec3 eye = MC.player.getEyePosition(), direction = MC.player.getLookAngle();
        if (aimingSkill == 2 || aimingSkill == 7)
            aimTarget = MatterTargeting.target(MC.player, eye, direction, aimingSkill == 2
                    ? MatterTargeting.THROW_RANGE : MatterTargeting.DOMAIN_RANGE, MatterTargeting.TARGET_MARGIN);
        if (aimingSkill == 6) aimMark = MatterRecall.aim(MC.player);
        if (aimingSkill == 5 && skillKey(5, aimingMode, aimingMatter).isDown() && MC.level.getGameTime() >= nextPreview) {
            MatterNetwork.input(MatterNetwork.REBUILD_PREVIEW, 0);
            nextPreview = MC.level.getGameTime() + 6;
        }
    }

    private static void clearAim() {
        if (aimingSkill == 5) MatterRebuildEffects.clearPreview();
        nextPreview = 0;
        aimingSkill = 0;
        aimingMode = null;
        aimTarget = null;
        aimMark = null;
    }

    public static boolean outlinedTarget(net.minecraft.world.entity.Entity entity) {
        return aimingSkill != 0 && aimTarget == entity;
    }

    static Vec3 markAim() { return aimMark; }

    public static boolean interceptAttack() {
        if (domain != null) {
            if (domain.role() == 1 && domain.stage() == 2) MatterDomainPanel.click();
            return true;
        }
        if (!equipped() || !StyleClient.attackMode()) return false;
        var status = local();
        if (status != null && StyleClient.local().phase().equals("ACTIVE"))
            MatterNetwork.input(MatterNetwork.STRIKE, 0);
        return true;
    }

    private static void tick(ClientTickEvent.Post event) {
        updateWorld();
        MatterChainClient.keys();
        if (domainTargetView()) {
            if (domainPerspective == null) domainPerspective = MC.options.getCameraType();
            MC.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
        }
        if (MC.level == null || MC.player == null || !equipped()) { clearAim(); return; }
        long now = MC.level.getGameTime();
        var status = local();
        if (status == null) return;
        if (aimingSkill != 0) {
            var style = StyleClient.local();
            if (MC.screen != null || style.mode() != aimingMode || isMatter(style, status) != aimingMatter
                    || !canAim(aimingSkill, style, status)) clearAim();
            else if (skillKey(aimingSkill, aimingMode, aimingMatter).isDown()) updateAim();
            else {
                updateAim();
                int selection = aimTarget == null ? -1 : aimTarget.getId();
                if (aimingSkill == 5 || aimMark != null || aimTarget != null)
                    MatterNetwork.input(aimingSkill, Math.max(0, selection));
                clearAim();
            }
        }
        boolean jump = MC.screen == null && MC.options.keyJump.isDown();
        if (status.action() == 3 || status.action() == 4) {
            int bits = MC.screen != null ? 0 : (MC.options.keyHotbarSlots[2].isDown() ? MatterNetwork.SPIN_HELD : 0)
                    | (MC.options.keySprint.isDown() ? MatterNetwork.CLIMB : 0)
                    | (MC.options.keyShift.isDown() ? MatterNetwork.DESCEND : 0)
                    | (jump && !jumped && status.action() == 4 ? MatterNetwork.RELEASE : 0);
            if ((bits & MatterNetwork.RELEASE) != 0 && releasedHook != status.start()) {
                if (tethered(status, 0) || tethered(status, 1)) {
                    releaseHook(status, now);
                    bits |= MatterNetwork.RELEASE_PREDICTED;
                } else releasedHook = status.start();
            }
            sendControls(bits, now);
        } else if (jump && !jumped && status.has(MatterNetwork.MATTER) && domain == null) {
            if (lastJump != Long.MIN_VALUE && now - lastJump <= 7) {
                if (!MC.player.getAbilities().mayfly && now >= status.flightEnd()) MatterNetwork.input(MatterNetwork.FLIGHT, 0);
                lastJump = Long.MIN_VALUE;
            } else lastJump = now;
        }
        jumped = jump;
    }

    private static void releaseHook(MatterNetwork.Status status, long now) {
        releasedHook = status.start();
        var player = MC.player;
        var speed = player.getDeltaMovement();
        double jumpStrength = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH);
        var slingshot = status.slingshot();
        player.setDeltaMovement(slingshot == null ? MatterGrapple.jump(speed, jumpStrength)
                : slingshot.release(now, speed, jumpStrength));
    }

    private static void sendControls(int bits, long now) {
        if (lastControls == Long.MIN_VALUE || bits != lastBits || now - lastControls >= 4) {
            MatterNetwork.input(0, bits);
            lastControls = now;
            lastBits = bits;
        }
    }

    private static void ropeMovement(net.neoforged.neoforge.event.tick.PlayerTickEvent.Pre event) {
        if (event.getEntity() != MC.player) return;
        MatterChainClient.predict();
        if (!equipped()) return;
        var status = local();
        var style = StyleClient.local();
        if (status == null || status.action() != 4 || status.start() == releasedHook || !style.phase().equals("ACTIVE")) return;
        int controls = MC.screen != null ? 0
                : (MC.options.keySprint.isDown() ? MatterNetwork.CLIMB : 0)
                | (MC.options.keyShift.isDown() ? MatterNetwork.DESCEND : 0);
        Vec3 motion = MC.player.getDeltaMovement();
        Vec3 harness = MatterGrapple.harness(MC.player);
        boolean right = tethered(status, 0), left = tethered(status, 1);
        if (!right && !left) return;
        long now = MC.level.getGameTime();
        if (MC.screen == null && MC.options.keyJump.isDown() && !jumped) {
            // Take the launch speed before vanilla movement applies ground friction.
            releaseHook(status, now);
            jumped = true;
            sendControls(controls | MatterNetwork.RELEASE | MatterNetwork.RELEASE_PREDICTED, now);
            return;
        }
        var slingshot = (controls & MatterNetwork.DESCEND) == 0 ? status.slingshot() : null;
        if (status.pullJumpAt() >= 0 && status.pullJumpAt() != pullJumpAt) {
            pullJumpAt = status.pullJumpAt();
            localPullJump = -1;
            if (MC.player.onGround()) {
                localPullJump = now;
                motion = MatterGrapple.pullJump(motion);
                MC.player.resetFallDistance();
            }
        }
        boolean hopping = localPullJump >= 0 && status.pullJumpAt() == pullJumpAt
                && now - localPullJump < MatterGrapple.PULL_JUMP_TICKS;
        if (MC.screen == null) {
            int forward = keyAxis(MC.options.keyUp, MC.options.keyDown);
            int side = keyAxis(MC.options.keyLeft, MC.options.keyRight);
            Vec3 anchor = right && left ? status.right().lerp(status.left(), .5) : right ? status.right() : status.left();
            motion = motion.add(MatterGrapple.swingInput(MC.player, anchor, motion, forward, side));
        }
        for (int arm = 0; arm < 2; arm++) {
            if (!tethered(status, arm)) continue;
            var rope = ROPES[arm];
            if ((controls & MatterNetwork.DESCEND) != 0) rope.reeling = false;
            double previous = rope.length;
            rope.length = MatterGrapple.length(previous, style.mode(), rope.reeling, controls);
            if (slingshot != null) rope.length = slingshot.reel(now, harness, arm, rope.length, previous);
        }
        double extra = right && left ? MatterGrapple.sharedSlack(status.right(), ROPES[0].length,
                status.left(), ROPES[1].length) : 0;
        for (int arm = 0; arm < 2; arm++) if (tethered(status, arm)) {
            ROPES[arm].length += extra;
            motion = MatterGrapple.tensionDuringPull(harness, motion, arm == 0 ? status.right() : status.left(),
                    ROPES[arm].length, hopping);
        }
        MC.player.setDeltaMovement(slingshot == null ? motion : slingshot.accelerate(now, harness, motion));
    }

    private static int keyAxis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1 : 0) - (negative.isDown() ? 1 : 0);
    }

    private static boolean tethered(MatterNetwork.Status status, int arm) {
        var hook = status.hook(arm);
        return hook != null && hook.tethered();
    }

    static Vec3 hookAnchor(AbstractClientPlayer player, int arm) {
        var status = status(player.getUUID());
        if (status == null || !status.pinned(arm) || player == MC.player && releasedHook == status.start()) return null;
        return arm == 0 ? status.right() : status.left();
    }

    public static void renderThirdPersonPose(AbstractClientPlayer player, PlayerModel<?> model, PoseStack pose, float partial) {
        var style = AnimationRenderer.STATES.get(player.getUUID());
        var status = status(player.getUUID());
        if (style == null || style.style() != StyleId.MATERIA || !style.phase().equals("ACTIVE") || status == null) return;
        MatterAnimation.applyAttackParts(model, player, style, status, partial);
        var right = hookAnchor(player, 0);
        var left = hookAnchor(player, 1);
        if (right == null && left == null) return;
        var inverse = new org.joml.Matrix4f(pose.last().pose()).invert();
        var eye = MC.gameRenderer.getMainCamera().getPosition();
        double now = player.level().getGameTime() + (double)partial;
        for (int i = 0; i < 2; i++) {
            Vec3 anchor = i == 0 ? right : left;
            if (anchor == null) continue;
            var arm = i == 0 ? model.rightArm : model.leftArm;
            var target = inverse.transformPosition(anchor.subtract(eye).toVector3f())
                    .sub(arm.x / 16, arm.y / 16, arm.z / 16);
            if (target.lengthSquared() < .004f) continue;
            var current = new org.joml.Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot);
            var down = current.transform(new org.joml.Vector3f(0, 1, 0));
            var aimed = new org.joml.Quaternionf().rotationTo(down, target.normalize()).mul(current);
            float weight = (float)fightingarts.MatterAnimationTiming.ease((now - status.hook(i).start() - 1) / 6);
            var angles = new org.joml.Matrix4f().rotation(current.slerp(aimed, weight)).getEulerAnglesZYX(new org.joml.Vector3f());
            arm.setRotation(angles.x, angles.y, angles.z);
            (i == 0 ? model.rightSleeve : model.leftSleeve).copyFrom(arm);
        }
    }

    public static void grappleRotation(net.minecraft.world.entity.LivingEntity entity, PoseStack pose,
                                       float bodyYaw, float partial) {
        if (!(entity instanceof AbstractClientPlayer player)) return;
        Vec3 right = hookAnchor(player, 0), left = hookAnchor(player, 1);
        var id = player.getUUID();
        var lean = LEANS.get(id);
        if (right == null && left == null && lean == null) return;
        double now = player.level().getGameTime() + (double)partial;
        Vec3 target = Vec3.ZERO;
        if (right != null || left != null) {
            Vec3 anchor = right != null && left != null ? right.lerp(left, .5) : right == null ? left : right;
            Vec3 motion = player == MC.player ? player.getDeltaMovement()
                    : player.position().subtract(new Vec3(player.xo, player.yo, player.zo));
            Vec3 inward = anchor.subtract(MatterGrapple.harness(player)).normalize();
            Vec3 heading = Vec3.directionFromRotation(0, bodyYaw);
            Vec3 side = new Vec3(-heading.z, 0, heading.x);
            Vec3 support = inward.scale(.70).add(motion.multiply(.38, .10, .38));
            target = new Vec3(Math.clamp(support.dot(heading) * 56, -54, 54), 0,
                    Math.clamp(-support.dot(side) * 58, -57, 57));
        }
        Vec3 angle = lean == null ? Vec3.ZERO : lean.angle.lerp(target,
                1 - Math.pow(.62, Math.clamp(now - lean.at, 0, 3)));
        if (right == null && left == null && angle.lengthSqr() < .013) LEANS.remove(id);
        else LEANS.put(id, new Lean(angle, now));
        double pivot = player.getBbHeight() * .52;
        pose.translate(0, pivot, 0);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float)angle.x));
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float)angle.z));
        pose.translate(0, -pivot, 0);
    }

    private record Lean(Vec3 angle, double at) {}

    private static final class RopePrediction {
        long start = Long.MIN_VALUE;
        double length;
        boolean reeling;

        void receive(MatterNetwork.HookView hook) {
            if (hook == null || !hook.tethered()) {
                start = Long.MIN_VALUE;
                length = 0;
                reeling = false;
                return;
            }
            if (start != hook.start() || Math.abs(length - hook.length()) > .92) length = hook.length();
            start = hook.start();
            reeling = hook.reeling();
        }
    }

    static boolean movement(MovementInputUpdateEvent event) {
        if (MatterChainClient.movement(event)) return true;
        var status = local();
        if (status != null && status.action() == 4) event.getInput().jumping = false;
        if ((status == null || !status.has(MatterNetwork.RECALL) && !status.has(MatterNetwork.ANGEL_PREPARING))
                && (domain == null || domain.role() != 2 && domain.stage() == 2)) return false;
        var input = event.getInput();
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        input.forwardImpulse = input.leftImpulse = 0;
        return true;
    }

    public static void riderPose(AbstractClientPlayer player, PlayerModel<?> model) {
        MatterChainClient.pose(player, model);
    }

    private static void focusCamera(ViewportEvent.ComputeCameraAngles event) {
        if (domain == null || MC.level == null || MC.player == null
                || !(domain.role() == 2 || domain.role() == 1 && domain.stage() == 1 && !blackSky())) return;
        var focus = MC.level.getEntity(domain.role() == 2 ? domain.caster() : domain.target());
        if (focus == null) return;
        Vec3 d = focus.getEyePosition().subtract(MC.player.getEyePosition());
        float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float)-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
        event.setYaw(yaw);
        event.setPitch(pitch);
        MC.player.setYRot(yaw);
        MC.player.setXRot(pitch);
    }

    private static void hideEntity(RenderLivingEvent.Pre<?, ?> event) {
        double now = event.getEntity().level().getGameTime() + event.getPartialTick();
        if (hide(event.getEntity().getId()) || MatterDissolve.replaces(event.getEntity().getId(), now))
            event.setCanceled(true);
    }

    private static void hideName(RenderNameTagEvent event) {
        if (hide(event.getEntity().getId())) event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
    }

    private static boolean hide(int entity) {
        return blackSky() && domain != null && domain.role() != 3 && entity != domain.caster() && entity != domain.target();
    }

    private static void fog(ViewportEvent.ComputeFogColor event) {
        if (blackSky()) {
            event.setRed(0);
            event.setGreen(0);
            event.setBlue(0);
        }
    }

    private static void fogDepth(ViewportEvent.RenderFog event) {
        if (!blackSky() || event.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) return;
        event.setNearPlaneDistance(5.5f);
        event.setFarPlaneDistance(19);
        event.setCanceled(true);
    }

    public static boolean domainTargetView() {
        return blackSky() && domain != null && domain.role() == 2;
    }

    private static void restoreDomainCamera() {
        if (domainPerspective == null) return;
        MC.options.setCameraType(domainPerspective);
        domainPerspective = null;
    }

    private static void domainLayers(RenderGuiLayerEvent.Pre event) {
        double now = MC.level == null ? 0 : MC.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (domainTargetView() || domainBlack(now) >= 1) event.setCanceled(true);
    }

    public static boolean renderHand(RenderHandEvent event) {
        if (domainTargetView()) return true;
        var status = local();
        if (status != null && status.has(MatterNetwork.RECALL)) return true;
        if (!hands() || MC.player == null) return false;
        if (event.getHand() == InteractionHand.MAIN_HAND)
            MatterWeaponRig.firstPerson(event, MC.player, StyleClient.local());
        return true;
    }

    static void thirdPerson(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                            PlayerModel<AbstractClientPlayer> model, StyleState style, float partial) {
        var status = status(player.getUUID());
        double now = player.level().getGameTime() + (double)partial;
        MatterCinematic.actor(pose, buffers, player, model, style, status, partial);
        if (style.swords().size() == 2 && style.swords().stream().noneMatch(net.minecraft.world.item.ItemStack::isEmpty))
            MatterWeaponRig.render(pose, buffers, light, player, model, style, status, now, partial);
    }

    static boolean hotbarEye(StyleState style) {
        return style != null && style.style() == StyleId.MATERIA && isMatter(style, local());
    }

    static void hotbar(GuiGraphics g, StyleState style, int x, int y, double now) {
        int center = x + 9;
        int left = center - 19, right = center + 1;
        int wingLeft = left - 84, wingRight = right + 18, wingY = y - 5;
        var status = local();
        boolean eye = hotbarEye(style);
        boolean luminous = style.mode() == StyleMode.AWAKENED && status != null && !eye;
        float pulse = (float)(.78 + .17 * Math.sin(now * .115));
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        if (luminous) {
            g.setColor(1, 1, 1, pulse);
            hotbarArt(g, "hotbar_wing_glow", wingLeft - 4, wingY - 4, 92, 30, 184, 60, false);
            hotbarArt(g, "hotbar_wing_glow", wingRight - 4, wingY - 4, 92, 30, 184, 60, true);
            g.setColor(1, 1, 1, 1);
        }
        hotbarArt(g, "hotbar_wing", wingLeft, wingY, 84, 22, 168, 44, false);
        hotbarArt(g, "hotbar_wing", wingRight, wingY, 84, 22, 168, 44, true);
        for (int position : new int[]{left, right}) {
            g.fill(position - 1, y - 1, position + 19, y + 19, luminous ? 0xffecf5ff : 0xffaaa5b5);
            g.blitSprite(SLOT, position, y, 18, 18);
            if (luminous) {
                int glint = Math.round(pulse * 236) << 24 | 0xd7eeff;
                g.hLine(position - 2, position + 19, y - 1, glint);
                g.hLine(position, position + 17, y + 18, glint);
            }
        }
        if (eye) {
            double elapsed = Math.max(0, now - style.phaseStart());
            double blink = elapsed % 79;
            double shut = AttackHotbar.ease((blink - 63) / 4) * (1 - AttackHotbar.ease((blink - 69) / 4));
            hotbarEye(g, center, y - 8, shut);
        }
        itemSlot(g, style, 1, left + 1, y + 1, true);
        itemSlot(g, style, 0, right + 1, y + 1, false);
        var shared = SkillHud.local();
        if (style.mode() == StyleMode.SIMPLE && shared != null) {
            for (int i = 0; i < 5; i++) {
                int xx = center - 14 + i * 6;
                g.fill(xx, y - 5, xx + 4, y - 3, shared.guardReady(i) <= now ? 0xfff7f5ff : 0xff656176);
            }
            boolean available = status != null && shared.hasSimpleCharge(now) && status.ready().get(3) <= now;
            int iconX = center + 108;
            g.setColor(available ? 1 : .52f, available ? 1 : .52f, available ? 1 : .52f, 1);
            sprite(g, "hook", iconX, y, 15, 15, false);
            g.setColor(1, 1, 1, 1);
            g.drawString(MC.font, skillKey(4, StyleMode.SIMPLE, false).getTranslatedKeyMessage(), iconX + 16, y + 4, 0xfff3f0fc);
        }
    }

    private static void hotbarEye(GuiGraphics g, int x, int y, double shut) {
        int left = x - 12, top = y - 5;
        if (shut < .01) {
            hotbarArt(g, "hotbar_eye", left, top, 24, 10, 46, 20, false);
            return;
        }
        int aperture = Math.round((float)(5 * (1 - shut)));
        ResourceLocation eye = texture("hotbar_eye");
        for (int column = 1; column < 23; column++) {
            double t = (column - 11.5) / 11;
            int opening = (int)Math.round(aperture * Math.sqrt(Math.max(0, 1 - t * t)));
            int px = left + column;
            if (opening > 0) {
                g.blit(eye, px, y - opening, 1, opening * 2, column * 46f / 24, 10 - opening * 2,
                        2, opening * 4, 46, 20);
                g.fill(px, y - opening - 1, px + 1, y - opening, 0xffe7e1dd);
            } else g.fill(px, y, px + 1, y + 1, 0xffa6a3ad);
        }
    }

    private static void hotbarArt(GuiGraphics g, String art, int x, int y, int width, int height,
                                  int textureWidth, int textureHeight, boolean mirror) {
        g.blit(texture(art), x, y, width, height, mirror ? textureWidth : 0, 0,
                mirror ? -textureWidth : textureWidth, textureHeight, textureWidth, textureHeight);
    }

    private static void itemSlot(GuiGraphics g, StyleState style, int index, int x, int y, boolean mirror) {
        if (index >= style.swords().size() || style.swords().get(index).isEmpty()) return;
        // Both icons use the same iron texture. Mirrored UV turns the left point outward.
        g.blit(ResourceLocation.withDefaultNamespace("textures/item/iron_sword.png"), x, y,
                16, 16, mirror ? 16 : 0, 0, mirror ? -16 : 16, 16, 16, 16);
    }

    static void panel(GuiGraphics g, StyleState style, SantoryuSkills.Status shared, double now,
                      double visibility, float energyFill, float awakeningFill) {
        MatterHud.render(g, style, shared, local(), now, visibility, energyFill, awakeningFill, FORM, aimingSkill);
    }

    static void sprite(GuiGraphics g, String name, int x, int y, int w, int h, boolean mirror) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(texture(name), x, y, w, h, mirror ? 64 : 0, 0, mirror ? -64 : 64, 64, 64, 64);
    }

    private static void hud(RenderGuiEvent.Post event) {
        if (MC.level == null || MC.player == null) return;
        GuiGraphics g = event.getGuiGraphics();
        double now = MC.level.getGameTime() + (double)event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (domain != null) {
            domainHud(g, now);
            return;
        }
        if (now - revealAt >= 0 && now - revealAt < 8)
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), ((int)(255 * (1 - (now - revealAt) / 8))) << 24);
        var status = local();
        if (!MC.options.hideGui && status != null && status.slingshot() != null && status.start() != releasedHook) {
            var sling = status.slingshot();
            long tick = MC.level.getGameTime();
            if (!sling.expired(tick)) {
                int x = g.guiWidth() / 2, y = g.guiHeight() / 2 + 12;
                boolean ready = sling.releaseReady(tick, MC.player.getDeltaMovement());
                int charge = (int)Math.clamp(sling.progress(MatterGrapple.harness(MC.player)) * 18, 1, 18);
                g.fill(x - 10, y, x + 10, y + 3, 0xa0292734);
                g.fill(x - 9, y + 1, x - 9 + (ready ? 18 : charge), y + 2, ready ? 0xffa5ffc3 : 0xffe8dcff);
            }
        }
        if (MC.options.hideGui || !equipped() || now - titleAt < 0 || now - titleAt > 45) return;
        StyleState style = StyleClient.local();
        if (!style.phase().equals("ACTIVE")) return;
        boolean matter = status != null && status.has(MatterNetwork.MATTER);
        String variant = style.mode() != StyleMode.AWAKENED ? "iron" : matter ? "matter" : "cut";
        int width = g.guiWidth(), top = g.guiHeight() / 11;
        float alpha = (float)Math.clamp((45 - (now - titleAt)) / 10, .02, 1);
        g.setColor(1, 1, 1, alpha);
        sprite(g, matter ? "halo" : "eye", width / 2 - 15, top, 30, 30, false);
        g.setColor(1, 1, 1, 1);
        g.drawCenteredString(MC.font, Component.translatable("fightingarts.matter." + variant), width / 2, top + 32,
                ((int)(255 * alpha) << 24) | 0xffffff);
    }

    static double domainBlack(double now) {
        if (domain == null) return 0;
        double age = Math.max(0, now - domain.start());
        return switch (domain.stage()) {
            case 1 -> age >= 14 || age % 6 < 3 ? 1 : 0;
            case 2 -> 1 - Math.clamp(age / 6, 0, 1);
            case 3 -> age >= 12 || age % 6 < 3 ? 1 : 0;
            default -> 0;
        };
    }

    private static void domainHud(GuiGraphics g, double now) {
        double black = domainBlack(now);
        if (black <= 0) return;
        g.flush();
        g.pose().pushPose();
        g.pose().setIdentity();
        g.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), 0, 0, g.guiWidth(), g.guiHeight(),
                ((int)(black * 255)) << 24);
        g.flush();
        g.pose().popPose();
    }

    static boolean rebuildPreview() { return aimingSkill == 5; }
    static boolean visibleInDomain(int entity) { return !hide(entity); }
    static MatterNetwork.DomainItems domainItems() { return items; }
    static MatterNetwork.DomainView domain() { return domain; }

    private record SpinExit(long start, long end) {}
    private record TimedStatus(MatterNetwork.Status value, MatterNetwork.Status previous, long received, SpinExit spinExit) {}
}
