package fightingarts;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class CombatDash {
    public static final int COOLDOWN = 28;
    private static final double[] STEPS = {.46, .29, .17, .08};
    public static final int DURATION = STEPS.length;
    private static final Set<RelativeMovement> UNCHANGED = Set.of(
            RelativeMovement.Y, RelativeMovement.Y_ROT, RelativeMovement.X_ROT);
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

    private CombatDash() {}

    static boolean moving(ServerPlayer player) {
        State state = STATES.get(player);
        return state != null && state.move != null && state.move.level == player.level();
    }

    static void request(ServerPlayer player, int forward, int left) {
        if (Math.abs(forward) > 1 || Math.abs(left) > 1 || !eligible(player)) return;
        var level = player.serverLevel();
        long now = level.getGameTime();
        State state = STATES.computeIfAbsent(player, ignored -> new State());
        if (state.move != null || now < state.ready || !player.onGround() && state.airUsed) return;
        Vec3 heading = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 lateral = new Vec3(heading.z, 0, -heading.x);
        Vec3 direction = forward == 0 && left == 0 ? heading
                : heading.scale(forward).add(lateral.scale(left)).normalize();
        boolean air = !player.onGround();
        double distance = air ? 2.4 : 3;
        if (allowed(player, direction.scale(distance * STEPS[0])).lengthSqr() < .0025) return;

        CombatBuffer.clear(player);
        state.ready = now + COOLDOWN;
        if (air) state.airUsed = true;
        state.move = new Move(level, direction, distance, now);
        CombatFeedback.emit(player, null, CombatFeedback.Kind.DASH_START, player.position(), direction, air ? 1 : 0);
    }

    private static boolean eligible(ServerPlayer player) {
        StyleState style = StyleService.current(player);
        long now = player.level().getGameTime();
        return style != null && StyleService.canActIgnoringDash(player, style.style())
                && !StyleService.isDashLocked(style.phase(), style.combo(), now - style.comboStart())
                && !StyleService.specialMovement(player) && !StyleDefense.guarding(player) && !StyleDefense.disarmed(player)
                && !CombatConsumables.using(player) && !player.isUsingItem()
                && !SantoryuSkills.busy(player) && !SantoryuSkills.visionActive(player) && !EnxadaSkills.busy(player) && !KungFuSkills.busy(player) && !LancaSkills.busy(player) && !SabreSkills.busy(player) && !EsgrimaSkills.busy(player) && !EsgrimaSkills.walksOnly(player) && !HighwoodSkills.busy(player)
                && !MatterSkills.busy(player) && !MatterSkills.bladesAway(player) && !MatterChainRide.riding(player)
                && !player.getAbilities().flying && !player.isFallFlying() && !player.onClimbable()
                && !player.isInWater() && !player.isInLava() && player.containerMenu == player.inventoryMenu;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        // The connection restores its pre-tick position after PlayerTickEvent.Post.
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) tick(player);
    }

    private static void tick(ServerPlayer player) {
        State state = STATES.get(player);
        if (state == null) return;
        if (player.onGround() && !player.level().noCollision(player, player.getBoundingBox().move(0, -.05, 0))) {
            if (++state.groundTicks >= 2) state.airUsed = false;
        } else state.groundTicks = 0;
        Move move = state.move;
        if (move == null) return;
        if (move.level != player.level() || !eligible(player)) {
            end(player, state);
            return;
        }
        long now = player.level().getGameTime();
        if (now >= move.nextTick) advance(player, state, now);
    }

    private static void advance(ServerPlayer player, State state, long now) {
        Move move = state.move;
        move.nextTick = now + 1;
        Vec3 requested = move.direction.scale(move.distance * STEPS[move.step++]);
        Vec3 step = allowed(player, requested);
        if (step.lengthSqr() > 1e-6) {
            Vec3 next = player.position().add(step);
            player.connection.teleport(next.x, next.y, next.z, player.getYRot(), player.getXRot(), UNCHANGED);
            player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
        }
        if (move.step == STEPS.length || step.distanceToSqr(requested) > 1e-6) end(player, state);
    }

    private static Vec3 allowed(ServerPlayer player, Vec3 step) {
        var level = player.serverLevel();
        var bounds = player.getBoundingBox().expandTowards(step);
        var min = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        var max = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        if (!level.hasChunksAt(min, max)) return Vec3.ZERO;
        Vec3 clipped = Entity.collideBoundingBox(player, step, player.getBoundingBox(), level,
                level.getEntityCollisions(player, bounds));
        // Keep the dash on its original axis when it reaches a corner.
        double fraction = 1;
        if (Math.abs(step.x) > 1e-6) fraction = Math.min(fraction, clipped.x / step.x);
        if (Math.abs(step.z) > 1e-6) fraction = Math.min(fraction, clipped.z / step.z);
        Vec3 result = step.scale(Math.clamp(fraction, 0, 1));
        var border = level.getWorldBorder();
        var end = player.getBoundingBox().move(result);
        return end.minX >= border.getMinX() && end.maxX <= border.getMaxX()
                && end.minZ >= border.getMinZ() && end.maxZ <= border.getMaxZ() ? result : Vec3.ZERO;
    }

    private static void end(ServerPlayer player, State state) {
        Move move = state.move;
        state.move = null;
        if (move.level == player.level())
            CombatFeedback.emit(player, null, CombatFeedback.Kind.DASH_END, player.position(), move.direction, 0);
    }

    @SubscribeEvent
    public static void damaged(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getEntity() instanceof ServerPlayer player)) return;
        State state = STATES.get(player);
        if (state != null && state.move != null) end(player, state);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) STATES.remove(player);
    }

    private static final class State {
        long ready;
        boolean airUsed;
        int groundTicks;
        Move move;
    }

    private static final class Move {
        final ServerLevel level;
        final Vec3 direction;
        final double distance;
        int step;
        long nextTick;

        Move(ServerLevel level, Vec3 direction, double distance, long nextTick) {
            this.level = level;
            this.direction = direction;
            this.distance = distance;
            this.nextTick = nextTick;
        }
    }
}
