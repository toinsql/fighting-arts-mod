package fightingarts;

import java.util.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import static fightingarts.HighwoodRopes.Rope;

/** Server-side Verlet chain. The hook stays pinned. The other end is free
 * after release and keeps its previous velocity while it falls and settles. */
final class HighwoodCord {
    private final Rope rope;
    private final Vec3[] point,previous;
    private int settling;
    private Vec3 floor;
    private boolean pinned;
    HighwoodCord(Rope rope, Vec3 harness) {
        this.rope=rope;
        int n=Math.clamp((int)Math.ceil(rope.length()/.8),3,63);
        point=new Vec3[n+1]; previous=new Vec3[n+1];
        floor=rope.end();
        pinned=harness!=null;
        for(int i=0;i<=n;i++) point[i]=previous[i]=rope.anchor().lerp(pinned?harness:floor,i/(double)n);
    }
    List<Vec3> points() { return List.copyOf(Arrays.asList(point)); }
    boolean active() { return pinned || settling>0; }
    private Vec3 collide(Vec3 a,Vec3 b) {
        if(a.distanceToSqr(b)<.000001) return a;
        if(!HighwoodFlight.loaded(rope.level(),b)) return a;
        var hit=rope.level().clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,CollisionContext.empty()));
        return hit.getType()==HitResult.Type.MISS?b:hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.025));
    }
    void solve(Vec3 harness,double span,long now) {
        int n=point.length-1;
        if(pinned && harness==null) settling=100;
        pinned=harness!=null;
        if(!pinned && now%10==0) {
            Vec3 bottom=rope.end();
            if(floor.distanceToSqr(bottom)>.001) settling=85;
            floor=bottom;
        }
        if(!active()) return;
        double rest=(pinned?Math.max(harness.distanceTo(point[0]),span):point[0].distanceTo(floor))/n;
        for(int i=1;i<=n;i++) {
            Vec3 x=point[i];
            var v=x.subtract(previous[i]).scale(pinned?.88:.955);
            previous[i]=x;
            point[i]=pinned && i==n?harness:x.add(v).add(0,-.075,0);
            if(!pinned) {
                // Floor contact shortens the freely hanging portion. Gradually
                // damp the last oscillations so stationary lines stop ticking.
                double settle=Highwood.ease(1-settling/100.);
                point[i]=point[i].lerp(point[0].lerp(floor,i/(double)n),.007+.23*settle);
            }
        }
        for(int pass=0;pass<8;pass++) for(int k=1;k<=n;k++) {
            int i=(pass&1)==0?k:n+1-k;
            Vec3 axis=point[i].subtract(point[i-1]);
            double length=axis.length();
            if(length<.00001) continue;
            var delta=axis.scale((length-rest)/length);
            boolean left=i>1,right=!pinned || i<n;
            if(left) point[i-1]=point[i-1].add(delta.scale(right?.5:1));
            if(right) point[i]=point[i].subtract(delta.scale(left?.5:1));
        }
        for(int i=1;i<=(pinned?n-1:n);i++) point[i]=collide(previous[i],point[i]);
        if(!pinned && --settling==0)
            for(int i=1;i<=n;i++) previous[i]=point[i]=point[0].lerp(floor,i/(double)n);
    }
    double length() {
        double d=0;
        for(int i=1;i<point.length;i++) d+=point[i-1].distanceTo(point[i]);
        return d;
    }
    Vec3 at(double distance) {
        for(int i=1;i<point.length;i++) {
            double d=point[i-1].distanceTo(point[i]);
            if(distance<=d && d>0) return point[i-1].lerp(point[i],distance/d);
            distance-=d;
        }
        return point[point.length-1];
    }
}
