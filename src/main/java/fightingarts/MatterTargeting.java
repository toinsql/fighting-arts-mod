package fightingarts;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Resolves the same aim ray for a local preview and a freshly validated server cast. */
public final class MatterTargeting {
    public static final double THROW_RANGE = 8;
    public static final double DOMAIN_RANGE = 40;
    public static final double TARGET_MARGIN = .24;

    private MatterTargeting() {}

    public static BlockHitResult wall(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    public static LivingEntity target(Player player, Vec3 from, Vec3 direction, double range, double margin) {
        Vec3 to = wall(player, from, from.add(direction.scale(range))).getLocation();
        double distance = from.distanceToSqr(to);
        LivingEntity selected = null;
        for (LivingEntity candidate : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(from, to).inflate(margin), entity -> valid(player, entity))) {
            AABB box = candidate.getBoundingBox().inflate(margin);
            var crossing = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (crossing == null) continue;
            double crossed = from.distanceToSqr(crossing);
            if (crossed >= distance && selected != null) continue;
            if (crossed >= from.distanceToSqr(to)) continue;
            distance = crossed;
            selected = candidate;
        }
        return selected;
    }

    private static boolean valid(Player player, LivingEntity entity) {
        if (player instanceof ServerPlayer server) return SantoryuSkills.validTarget(server, entity)
                && !MatterDomain.restricted(entity);
        return entity != player && entity.isAlive() && !entity.isSpectator() && entity.isAttackable()
                && !player.isAlliedTo(entity) && (!(entity instanceof Player other) || player.canHarmPlayer(other));
    }
}
