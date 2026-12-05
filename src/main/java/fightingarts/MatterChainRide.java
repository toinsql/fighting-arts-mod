package fightingarts;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server state for a player holding another player's pinned chain. */
final class MatterChainRide {
    private static final Map<ServerPlayer, Ride> RIDERS = new WeakHashMap<>();
    private static final double GRAB_RANGE = 3.5;

    private MatterChainRide() {}

    static boolean riding(ServerPlayer player) { return RIDERS.containsKey(player); }

    static void grab(ServerPlayer player, int selection) {
        if (selection < 2 || riding(player) || !eligible(player) || MatterSkills.busy(player)) return;
        int arm = selection & 1;
        if (!(player.level().getEntity(selection >>> 1) instanceof ServerPlayer owner) || owner == player) return;
        long hookStart = MatterSkills.chainStart(owner, arm);
        var line = MatterSkills.chain(owner, arm, hookStart);
        if (line == null || line.span() < .8) return;
        Vec3 eye = player.getEyePosition();
        Vec3 reach = eye.add(player.getLookAngle().scale(GRAB_RANGE));
        var obstacle = player.level().clip(new ClipContext(eye, reach, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double progress = line.grab(eye, obstacle.getLocation());
        if (progress < 0 || eye.distanceToSqr(line.point(progress)) > GRAB_RANGE * GRAB_RANGE
                || obstacle.getType() == HitResult.Type.BLOCK && obstacle.getLocation().distanceToSqr(eye) + .22
                        < line.point(progress).distanceToSqr(eye)
                || !reachable(player, line.feet(player, progress))) return;
        var ride = new Ride(owner, arm, hookStart, progress);
        RIDERS.put(player, ride);
        player.stopUsingItem();
        player.setDeltaMovement(line.rideMotion(player, progress));
        player.hurtMarked = true;
        player.resetFallDistance();
        publish(player, ride);
    }

    static void input(ServerPlayer player, int keys) {
        var ride = RIDERS.get(player);
        if (ride == null) return;
        if (!eligible(player) || line(player, ride) == null) {
            detach(player, false);
        } else if ((keys & MatterGrapple.RIDE_JUMP_KEY) != 0) {
            detach(player, true);
        } else {
            ride.keys = keys & (MatterGrapple.RIDE_FORWARD | MatterGrapple.RIDE_BACK);
            ride.controlsAt = player.level().getGameTime();
        }
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var ride = RIDERS.get(player);
        if (ride == null) return;
        var line = line(player, ride);
        if (line == null || !eligible(player) || line.span() < .65
                || player.position().distanceToSqr(line.feet(player, ride.progress)) > 10) {
            detach(player, false);
            return;
        }
        long now = player.level().getGameTime();
        int controls = now - ride.controlsAt <= 8 ? ride.keys : 0;
        double next = line.travel(player, ride.progress, controls);
        if (reachable(player, line.feet(player, next))) ride.progress = next;
        player.setDeltaMovement(line.rideMotion(player, ride.progress));
        player.resetFallDistance();
        if (now % 3 == 0) publish(player, ride);
    }

    @SubscribeEvent
    static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof ServerPlayer rider) {
            PacketDistributor.sendToPlayer(watcher, view(rider, RIDERS.get(rider)));
        }
    }

    @SubscribeEvent
    static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) detach(player, false);
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) detach(player, false);
    }

    private static boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && !player.isPassenger()
                && !player.isFallFlying() && !player.getAbilities().flying
                && !SantoryuSkills.stunned(player) && !MatterDomain.restricted(player);
    }

    private static boolean reachable(ServerPlayer player, Vec3 feet) {
        Vec3 displacement = feet.subtract(player.position());
        return player.level().noCollision(player, player.getBoundingBox().move(displacement));
    }

    private static MatterGrapple.Chain line(ServerPlayer player, Ride ride) {
        return player.level() == ride.owner.level() ? MatterSkills.chain(ride.owner, ride.arm, ride.start) : null;
    }

    private static void detach(ServerPlayer player, boolean jump) {
        if (RIDERS.remove(player) == null) return;
        if (jump) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, MatterGrapple.RIDE_JUMP, motion.z);
            player.hurtMarked = true;
            player.resetFallDistance();
        }
        publish(player, null);
    }

    private static MatterNetwork.RideView view(ServerPlayer rider, Ride ride) {
        return ride == null ? new MatterNetwork.RideView(rider.getUUID(), 0, 0, 0, 0)
                : new MatterNetwork.RideView(rider.getUUID(), ride.owner.getId(), ride.arm, ride.start, (float)ride.progress);
    }

    private static void publish(ServerPlayer player, Ride ride) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, view(player, ride));
    }

    private static final class Ride {
        final ServerPlayer owner;
        final int arm;
        final long start;
        double progress;
        int keys;
        long controlsAt;

        Ride(ServerPlayer owner, int arm, long start, double progress) {
            this.owner = owner;
            this.arm = arm;
            this.start = start;
            this.progress = progress;
        }
    }
}
