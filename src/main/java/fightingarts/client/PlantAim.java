package fightingarts.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The game aims at the outline of a plant before it aims at a creature inside. A blow in combat looks through it. */
public final class PlantAim {
    private PlantAim() {}

    /** The creature in the aim, when only blocks without a body are in front of it. */
    public static EntityHitResult behind(Minecraft mc, BlockHitResult hit) {
        if (mc.player == null || mc.level == null || hit.getType() != HitResult.Type.BLOCK
                || !mc.level.getBlockState(hit.getBlockPos()).getCollisionShape(mc.level, hit.getBlockPos()).isEmpty()) return null;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
        Vec3 eye = mc.player.getEyePosition(partial), way = mc.player.getViewVector(partial).scale(mc.player.entityInteractionRange());
        Vec3 end = mc.level.clip(new ClipContext(eye, eye.add(way), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getLocation();
        return ProjectileUtil.getEntityHitResult(mc.player, eye, end, mc.player.getBoundingBox().expandTowards(way).inflate(1),
                target -> !target.isSpectator() && target.isPickable(), eye.distanceToSqr(end));
    }
}
