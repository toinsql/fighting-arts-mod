package fightingarts;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Project the player's brush through space. Only the ink cuts, never the filled polygon. */
final class NeveCanvas {
    static final int RANGE=48, RELEASE=54, SPEED=3;
    private static final int MAX_RAYS=384, MAX_BREAKS=32;
    private final List<Vec3> rays=new ArrayList<>();
    private final Set<BlockPos> blocked=new HashSet<>();
    private Vec3 eye, previous;
    private int breaks, flashes;
    private double power;

    void begin(ServerPlayer player) {
        rays.clear();
        blocked.clear();
        previous=null;
        eye=player.getEyePosition();
    }

    void sample(ServerPlayer player,NeveSkills style,Vec3 dir,int age) {
        if (rays.size()>=MAX_RAYS) return;
        if (previous==null) {
            previous=dir;
            rays.add(dir);
            style.sign(player,94,RELEASE,eye.add(dir.scale(2)),eye.add(dir.scale(9)));
            return;
        }
        double angle=Math.acos(Math.clamp(previous.dot(dir),-1.,1.));
        if (angle<.006) return;
        // Subdivide by angle so the stroke remains continuous even at the far wall.
        int steps=(int)Math.ceil(angle*RANGE/.58);
        Vec3 axis=previous.cross(dir);
        if (axis.lengthSqr()<1e-10) axis=previous.cross(new Vec3(0,1,0));
        if (axis.lengthSqr()<1e-10) axis=new Vec3(1,0,0);
        Vec3 tangent=axis.normalize().cross(previous);
        int count=Math.min(MAX_RAYS-rays.size(),steps);
        for (int i=1;i<=count;i++) {
            double a=angle*i/steps;
            rays.add(previous.scale(Math.cos(a)).add(tangent.scale(Math.sin(a))));
        }
        Vec3 tip=rays.getLast();
        style.sign(player,94,RELEASE-age,eye.add(previous.scale(6)),eye.add(tip.scale(6)));
        previous=tip;
    }

    void release(ServerPlayer p,NeveSkills style,double damage) {
        if (p.isShiftKeyDown() && !rays.isEmpty()) sample(p,style,rays.getFirst(),RELEASE-1);
        power=damage;
        advance(p,style,0);
    }

    void advance(ServerPlayer p,NeveSkills style,int tick) {
        if (rays.isEmpty() || tick*SPEED>=RANGE || eye.distanceToSqr(p.getEyePosition())>64) {
            rays.clear();
            return;
        }
        int distance=tick*SPEED;
        breaks=flashes=0;
        var targets=Bodies.near(p,new AABB(eye,eye).inflate(distance+SPEED+2),
                e->SchoolCombat.valid(p,e) && !BasicArea.spared(p,e) && !style.done.contains(e.getUUID()));
        int spacing=Math.max(1,(rays.size()+10)/11);
        for (int i=0;i<rays.size();i++) {
            Vec3 dir=rays.get(i);
            if (dir==null) continue;
            Vec3 from=eye.add(dir.scale(distance)), to=from.add(dir.scale(SPEED));
            var level=p.serverLevel();
            if (!level.hasChunkAt(BlockPos.containing(to)) || !level.getWorldBorder().isWithinBounds(BlockPos.containing(to))) {
                rays.set(i,null);
                continue;
            }
            // A rejected break absorbs this part of the wave, including all later ticks.
            for (;;) {
                var block=level.clip(new ClipContext(from,to,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p));
                if (block.getType()==HitResult.Type.MISS) break;
                BlockPos pos=block.getBlockPos();
                var state=level.getBlockState(pos);
                if (!blocked.contains(pos) && breaks<MAX_BREAKS && !state.hasBlockEntity()
                        && state.getFluidState().isEmpty() && state.getDestroySpeed(level,pos)>=0) {
                    // Use the existing, permission-aware game-mode break path.
                    MatterTerrain.cut(p,List.of(pos),50);
                    if (level.getBlockState(pos).isAir()) {
                        breaks++;
                        if (flashes++<5) style.sign(p,95,12,Vec3.atCenterOf(pos),dir);
                        continue;
                    }
                }
                blocked.add(pos);
                to=block.getLocation();
                rays.set(i,null);
                break;
            }
            if (i%spacing==0 && to.distanceToSqr(from)>.01) style.sign(p,93,7,from,to);
            for (var target:targets) {
                if (style.done.contains(target.getUUID()) || !SchoolCombat.valid(p,target)) continue;
                AABB box=Bodies.box(target).inflate(.58);
                if (!box.contains(from) && box.clip(from,to).isEmpty()) continue;
                Vec3 center=Bodies.box(target).getCenter();
                Vec3 projected=eye.add(dir.scale(center.subtract(eye).dot(dir)));
                if (SchoolCombat.clip(p,eye,projected).getType()!=HitResult.Type.MISS) continue;
                if (style.hit(p,target,power,"7")) {
                    style.done.add(target.getUUID());
                    style.sign(p,95,15,Bodies.box(target).getCenter(),dir);
                }
            }
        }
        if (breaks>0 && tick%2==0) SchoolCombat.sound(p,p.position(),
                net.minecraft.sounds.SoundEvents.GLASS_BREAK,.6f,.7f+tick*.051f);
    }
}
