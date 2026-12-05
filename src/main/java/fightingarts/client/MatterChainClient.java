package fightingarts.client;

import fightingarts.MatterGrapple;
import fightingarts.MatterNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

/** Local prediction and the holding pose shared by local and remote riders. */
final class MatterChainClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<UUID, MatterNetwork.RideView> RIDERS = new HashMap<>();
    private static MatterNetwork.RideView active;
    private static double progress;
    private static boolean used, jumped, releasing;
    private static int sentKeys;
    private static long sentAt;

    private MatterChainClient() {}

    static void clear() {
        RIDERS.clear();
        active = null;
        used = jumped = releasing = false;
        sentAt = Long.MIN_VALUE;
    }

    static void receive(MatterNetwork.RideView ride) {
        if (ride.owner() == 0) RIDERS.remove(ride.rider());
        else RIDERS.put(ride.rider(), ride);
        if (MC.player == null || !ride.rider().equals(MC.player.getUUID())) return;
        if (ride.owner() == 0) {
            active = null;
            releasing = false;
        } else {
            if (active == null || active.owner() != ride.owner() || active.arm() != ride.arm()
                    || active.hookStart() != ride.hookStart()) {
                progress = ride.progress();
                sentAt = Long.MIN_VALUE;
            } else if (Math.abs(progress - ride.progress()) > .07) {
                progress = ride.progress();
            }
            active = ride;
        }
    }

    static void keys() {
        if (MC.player == null || MC.level == null || MC.getConnection() == null) return;
        boolean usable = MC.screen == null && !MC.player.isSpectator() && MC.player.isAlive();
        boolean use = usable && MC.options.keyUse.isDown(), jump = usable && MC.options.keyJump.isDown();
        if (active == null) {
            if (use && !used) grab();
        } else if (!releasing) {
            int keys = controls();
            long now = MC.level.getGameTime();
            if (jump && !jumped) {
                MatterNetwork.input(MatterNetwork.CHAIN_MOVE, MatterGrapple.RIDE_JUMP_KEY);
                Vec3 motion = MC.player.getDeltaMovement();
                MC.player.setDeltaMovement(motion.x, MatterGrapple.RIDE_JUMP, motion.z);
                releasing = true;
            } else if (sentAt == Long.MIN_VALUE || sentKeys != keys || now - sentAt >= 4) {
                MatterNetwork.input(MatterNetwork.CHAIN_MOVE, keys);
                sentKeys = keys;
                sentAt = now;
            }
        }
        jumped = jump;
        used = use;
    }

    private static void grab() {
        Vec3 eye = MC.player.getEyePosition();
        Vec3 reach = eye.add(MC.player.getLookAngle().scale(3.5));
        Vec3 stop = MC.level.clip(new ClipContext(eye, reach, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player)).getLocation();
        double nearest = Double.POSITIVE_INFINITY;
        int selection = 0;
        for (var owner : MC.level.players()) {
            if (owner == MC.player || !owner.isAlive()) continue;
            var status = MatterClient.status(owner.getUUID());
            if (status == null || status.action() != 4) continue;
            for (int arm = 0; arm < 2; arm++) {
                var hook = status.hook(arm);
                var line = hook == null ? null : line(owner, status, arm, hook.start());
                if (line == null || line.span() < .8) continue;
                double t = line.grab(eye, stop);
                if (t < 0) continue;
                double distance = line.point(t).distanceToSqr(eye);
                if (distance < nearest) {
                    selection = owner.getId() << 1 | arm;
                    nearest = distance;
                }
            }
        }
        if (selection != 0) MatterNetwork.input(MatterNetwork.CHAIN_GRAB, selection);
    }

    static void predict() {
        if (active == null || releasing || MC.level == null || MC.player == null) return;
        if (!(MC.level.getEntity(active.owner()) instanceof AbstractClientPlayer owner)) return;
        var line = line(owner, MatterClient.status(owner.getUUID()), active.arm(), active.hookStart());
        if (line == null) return;
        double next = line.travel(MC.player, progress, controls());
        Vec3 displacement = line.feet(MC.player, next).subtract(MC.player.position());
        if (MC.level.noCollision(MC.player, MC.player.getBoundingBox().move(displacement))) progress = next;
        MC.player.setDeltaMovement(line.rideMotion(MC.player, progress));
        MC.player.resetFallDistance();
    }

    static boolean movement(MovementInputUpdateEvent event) {
        if (active == null) return false;
        var input = event.getInput();
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
        input.forwardImpulse = input.leftImpulse = 0;
        return true;
    }

    static void pose(AbstractClientPlayer player, PlayerModel<?> model) {
        if (!RIDERS.containsKey(player.getUUID()) || player == MC.player && releasing) return;
        model.rightArm.xRot = model.leftArm.xRot = -2.99f;
        model.rightArm.yRot = model.leftArm.yRot = 0;
        model.rightArm.zRot = .23f;
        model.leftArm.zRot = -.23f;
        model.leftSleeve.copyFrom(model.leftArm);
        model.rightSleeve.copyFrom(model.rightArm);
    }

    private static int controls() {
        return MC.screen == null ? (MC.options.keyUp.isDown() ? MatterGrapple.RIDE_FORWARD : 0)
                | (MC.options.keyDown.isDown() ? MatterGrapple.RIDE_BACK : 0) : 0;
    }

    private static MatterGrapple.Chain line(AbstractClientPlayer owner, MatterNetwork.Status status, int arm, long start) {
        var hook = status == null ? null : status.hook(arm);
        if (hook == null || !status.pinned(arm) || hook.start() != start) return null;
        Vec3 blade = arm == 0 ? status.right() : status.left();
        return new MatterGrapple.Chain(MatterGrapple.chainHand(owner, arm),
                MatterGrapple.pinnedPommel(blade, hook.direction()), hook.length());
    }
}
