package fightingarts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class MatterRecall {
    public static final double RANGE = 20;
    public static final double MAX_RECALL_RANGE = 12 * 16;
    public static final int DEPARTURE = 9;
    public static final int ARRIVAL = 13;

    private MatterRecall() {}

    public static Vec3 aim(Player player) {
        Vec3 eye = player.getEyePosition();
        var hit = MatterTargeting.wall(player, eye, eye.add(player.getLookAngle().scale(RANGE)));
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        var floor = player.level().getBlockState(pos).getCollisionShape(player.level(), pos);
        if (floor.isEmpty()) return null;
        Vec3 top = Vec3.atBottomCenterOf(pos).add(0, floor.max(Direction.Axis.Y), 0);
        return safe(player, top) ? top : null;
    }

    public static boolean safe(Player player, Vec3 point) {
        var level = player.level();
        var pos = BlockPos.containing(point);
        var body = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(point);
        return level.hasChunkAt(pos) && level.getWorldBorder().isWithinBounds(body)
                && level.noCollision(player, body) && !level.containsAnyLiquid(body)
                && !level.noCollision(player, body.move(0, -.0625, 0));
    }

    public static boolean withinRange(Vec3 from, Vec3 to) {
        return from.distanceToSqr(to) <= MAX_RECALL_RANGE * MAX_RECALL_RANGE;
    }

}
