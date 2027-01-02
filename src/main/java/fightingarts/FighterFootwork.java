package fightingarts;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Score landing points, not just headings. Angles are relative to the opponent. */
final class FighterFootwork {
    private FighterFootwork() {}
    static double spacing(StyleId style, boolean fist, boolean exposed, boolean punish) {
        double reach = switch (style) {
            case HIGHWOOD -> 10;
            case PISTOLAS -> 7.5;
            case YOYO -> 4.6;
            case ESGRIMA -> 3.4;
            case SAQUE -> 3.2;
            case TEATRO -> 2.6;
            case FLOWERY -> 2.8;
            case DIABLE -> 2.4;
            case MATERIA -> 4;
            case KUNGFU -> fist ? 3.6 : 2.1;
            default -> 2.25;
        };
        return punish && style != StyleId.HIGHWOOD && style != StyleId.PISTOLAS ? 2 : exposed ? Math.max(5.5,reach) : reach;
    }

    static Vec3 route(Mob actor, LivingEntity foe, double ideal, double travel, int side, boolean evade) {
        var delta = foe.position().subtract(actor.position()).multiply(1,0,1);
        var predicted = delta.add(foe.getDeltaMovement().multiply(3,0,3));
        Vec3 best = Vec3.ZERO;
        double score = -Double.MAX_VALUE;
        boolean retreat = delta.length()+.45 < ideal;
        for (int a : new int[]{0,35,-35,65,-65,90,-90,125,-125,150,-150,180}) {
            var heading = delta.normalize().yRot((float)Math.toRadians(a*side));
            if (retreat && heading.dot(delta) > .01) continue;
            for (double scale : new double[]{1,.7,.45}) {
                var step = heading.scale(travel*scale);
                double end = delta.subtract(step).length();
                if (end < 1.55 || retreat && end <= delta.length()) continue;
                double value = -Math.abs(predicted.subtract(step).length()-ideal)
                        + (evade ? 2.4 : .25)*Math.abs(Math.sin(Math.toRadians(a))) + .15*scale;
                if (value <= score || !clear(actor,foe,step)) continue;
                score = value;
                best = step;
            }
        }
        return best;
    }

    private static boolean clear(Mob mob, LivingEntity foe, Vec3 delta) {
        var level = mob.level();
        int steps = (int)Math.ceil(delta.length()/.45);
        for (int i=1;i<=steps;i++) {
            var shift = delta.scale((double)i/steps);
            var box = mob.getBoundingBox().move(shift);
            if (!level.hasChunkAt(BlockPos.containing(mob.position().add(shift)))
                    || !level.getWorldBorder().isWithinBounds(box) || !level.noCollision(mob,box)
                    || level.noCollision(mob,box.move(0,-1.2,0)) || box.intersects(foe.getBoundingBox())) return false;
            var pos = BlockPos.containing(mob.position().add(shift));
            var ground = level.getBlockState(pos.below());
            if (!level.getFluidState(pos).isEmpty() || level.getBlockState(pos).is(Blocks.FIRE)
                    || ground.is(Blocks.MAGMA_BLOCK) || ground.is(Blocks.CAMPFIRE)
                    || ground.is(Blocks.SWEET_BERRY_BUSH) || ground.is(Blocks.POWDER_SNOW)) return false;
        }
        return true;
    }
}
