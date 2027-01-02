package fightingarts;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Two moments of a fight that only the server can see: a body that was thrown and meets a wall, and the last enemy that
 * falls. Both are only told to the clients. Neither costs health nor breaks a block.
 */
public final class CombatFinish {
    /** How long somebody who was struck still counts as part of the fight. */
    private static final int FIGHT_TICKS = 200;
    /** A throw that lasts longer than this has lost its force. */
    private static final int THROW_TICKS = 16;
    /** Blocks in a tick from which on a wall is a crash and not a stumble. */
    public static final double CRASH = .20;
    /** One after another, lonely enemies do not get a slow motion each. */
    static final int REST_TICKS = 100;
    private static final double NEAR = 16, FAR = 24;

    private static final Map<LivingEntity, Struck> STRUCK = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>();

    private CombatFinish() {}

    private static final class Struck {
        ServerPlayer by;
        long tick;
        boolean crashed;
        Vec3 at, step = Vec3.ZERO;
    }

    static void struck(ServerPlayer by, LivingEntity target) {
        var s = STRUCK.computeIfAbsent(target, e -> new Struck());
        if (s.at == null || s.tick < target.level().getGameTime() - THROW_TICKS) s.at = target.position();
        s.by = by;
        s.tick = target.level().getGameTime();
        s.crashed = false;
    }

    @SubscribeEvent
    public static void follow(ServerTickEvent.Post event) {
        if (STRUCK.isEmpty()) return;
        STRUCK.entrySet().removeIf(entry -> {
            LivingEntity body = entry.getKey();
            Struck s = entry.getValue();
            long age = body.level().getGameTime() - s.tick;
            if (body.isRemoved() || age < 0 || age > FIGHT_TICKS) return true;
            if (age > THROW_TICKS || s.crashed) return false;
            if (CombatSlide.light(body)) s.step = Vec3.ZERO;
            Vec3 now = body.position(), step = now.subtract(s.at).multiply(1, 0, 1);
            double before = s.step.length(), after = step.length();
            if (before >= CRASH && before < 3 && after < before * .45) crash(body, s, before);
            s.at = now;
            s.step = step;
            return false;
        });
    }

    private static void crash(LivingEntity body, Struck s, double speed) {
        if (Bodies.unshaken(body) || body.noPhysics || body.isPassenger()) return;
        Vec3 way = s.step.normalize();
        BlockHitResult wall = null;
        for (double high : new double[]{.62, .3}) {
            Vec3 from = body.position().add(0, body.getBbHeight() * high, 0);
            var hit = body.level().clip(new ClipContext(from, from.add(way.scale(body.getBbWidth() * .71 + .45)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body));
            if (hit.getType() == HitResult.Type.BLOCK && hit.getDirection().getAxis() != Direction.Axis.Y) {
                wall = hit;
                break;
            }
        }
        if (wall == null) return;
        s.crashed = true;
        Vec3 out = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
        CombatFeedback.emit(s.by, body, CombatFeedback.Kind.WALL, wall.getLocation(), out, (float) speed);
        if (body instanceof Mob && body.isAlive()) {
            // It comes off the wall by a hand's width instead of sticking to it.
            CombatSlide.stop(body);
            body.setDeltaMovement(out.x * .04, body.getDeltaMovement().y, out.z * .04);
            body.hasImpulse = true;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fall(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || victim == player || victim.level() != player.level()) return;
        StyleState style = StyleService.current(player);
        if (style == null || !style.phase().equals("ACTIVE") || !foe(player, victim)) return;
        long now = player.level().getGameTime();
        Long last = LAST.get(player);
        if (last != null && now - last >= 0 && now - last < REST_TICKS || others(player, victim)) return;
        LAST.put(player, now);
        Vec3 way = victim.position().subtract(player.position()).multiply(1, 0, 1);
        CombatFeedback.emit(player, victim, CombatFeedback.Kind.FINISH, Bodies.box(victim).getCenter(),
                way.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, player.getYRot()) : way.normalize(), 1);
    }

    private static boolean foe(ServerPlayer player, LivingEntity victim) {
        return victim instanceof Enemy || victim instanceof Player || victim instanceof Mob mob && (mob.getTarget() == player || mob.getLastHurtMob() == player);
    }

    /** Whether somebody is still standing in this fight. */
    private static boolean others(ServerPlayer player, LivingEntity victim) {
        long now = player.level().getGameTime();
        for (var body : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(FAR, FAR / 2, FAR),
                e -> e != victim && e != player && !(e instanceof PaperEntity) && !(e instanceof GhostEntity) && CombatTargets.valid(player, e))) {
            Struck s = STRUCK.get(body);
            boolean fought = s != null && s.by == player && now - s.tick <= FIGHT_TICKS;
            if (body instanceof Player) {
                if (fought || player.getLastHurtByMob() == body && player.tickCount - player.getLastHurtByMobTimestamp() <= FIGHT_TICKS) return true;
            } else if (body instanceof Mob mob) {
                if (mob.getTarget() == player || fought && (mob instanceof Enemy || mob.getTarget() != null)) return true;
                boolean calm = mob instanceof NeutralMob neutral && !neutral.isAngry();
                if (mob instanceof Enemy && !calm && mob.distanceToSqr(player) < NEAR * NEAR && mob.hasLineOfSight(player)) return true;
            }
        }
        return false;
    }

    /** For the tests. */
    static void reset(ServerPlayer player) { LAST.remove(player); }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof LivingEntity body) STRUCK.remove(body);
    }
}
