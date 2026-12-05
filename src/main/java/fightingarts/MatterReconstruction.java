package fightingarts;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Shared placement envelope and timing for the reconstruction preview, restoration and surface flow. */
public final class MatterReconstruction {
    public static final double RANGE = 20;
    public static final int RADIUS = 16;
    public static final int DESCENT = 17;
    public static final int ARRIVAL = DESCENT + 1;
    public static final int RECOVERY = 68;
    static final double SPEED = 1.05;

    private MatterReconstruction() {}

    public static Vec3 center(Player player) {
        Vec3 eye = player.getEyePosition();
        var ray = MatterTargeting.wall(player, eye, eye.add(player.getLookAngle().scale(RANGE)));
        return ray.getType() == HitResult.Type.BLOCK ? ray.getLocation()
                : ground(player.level(), ray.getLocation(), .1, 12);
    }

    public static Vec3 ground(Level level, Vec3 point, double above, double below) {
        var hit = level.clip(new ClipContext(point.add(0, above, 0), point.add(0, -below, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation().add(0, .047, 0) : point;
    }
}
