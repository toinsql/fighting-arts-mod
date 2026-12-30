package fightingarts;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Authoritative, display-only equipment. The swept segment decides contact, not the release tick. */
final class MobBladeFlight {
    private final Mob actor;
    private final Vec3 origin, forward, side;
    private final String id;
    private final int mask, release, limit;
    private final long start;
    private final Vec3[] points = new Vec3[2], launch = new Vec3[2], turn = new Vec3[2];
    private final int[] back = {-1,-1};
    boolean hit, resolved;

    static MobBladeFlight begin(Mob actor, StyleId style, String id, int combo, Vec3 aim, long now) {
        if (style == StyleId.ESGRIMA && id.equals("bainha"))
            return new MobBladeFlight(actor,id,2,aim,now,3,7);
        if (style != StyleId.MATERIA) return null;
        return switch(id) {
            case "basic" -> new MobBladeFlight(actor,id,1+combo%3,aim,now,
                    MatterAnimationTiming.HIT_RELEASE_TICK, MatterAnimationTiming.HIT_FLIGHT_TICKS);
            case "corrente" -> new MobBladeFlight(actor,id,1,aim,now,1,10);
            case "gancho" -> new MobBladeFlight(actor,id,1,aim,now,2,9);
            case "faisca" -> new MobBladeFlight(actor,id,3,aim,now,2,8);
            case "giro" -> new MobBladeFlight(actor,id,3,aim,now,1,28);
            default -> null;
        };
    }

    private MobBladeFlight(Mob actor,String id,int mask,Vec3 aim,long now,int release,int limit) {
        this.actor=actor; this.id=id; this.mask=mask; start=now;
        this.release=release; this.limit=limit;
        origin=actor.getBoundingBox().getCenter();
        forward=aim.subtract(origin).normalize();
        side=forward.cross(new Vec3(0,1,0)).normalize();
        for(int i=0;i<2;i++) launch[i]=hand(i);
    }

    private Vec3 hand(int i) {
        return actor.getBoundingBox().getCenter().add(side.scale(i==0?.32:-.32));
    }

    Vec3 point(int i) { return points[i]; }

    boolean tick(long now, LivingEntity target) {
        int age=(int)(now-start)-release;
        if (age<0) return true;
        boolean active=false, outbound=false;
        for(int i=0;i<2;i++) {
            if ((mask & (1<<i))==0) continue;
            Vec3 hand=hand(i);
            if (back[i]>=0) {
                double t=(age-back[i])/(double)MatterAnimationTiming.HIT_IMPACT_RETURN_TICKS;
                points[i]=t>=1 ? null : turn[i].lerp(hand,MatterAnimationTiming.ease(t));
                active |= points[i]!=null;
                continue;
            }
            double t=(double)age/limit;
            Vec3 old=points[i]==null?launch[i]:points[i];
            Vec3 next=switch(id) {
                case "giro" -> MatterSpin.blade(actor.position(),age,i,MatterSpin.extend(age));
                case "faisca" -> launch[i].lerp(origin.add(forward.scale(5)),t)
                        .add(side.scale((i==0?1:-1)*Math.sin(t*Math.PI)*1.1));
                case "basic" -> launch[i].add(forward.scale(5*MatterAnimationTiming.ease(t/.29)))
                        .add(side.scale(mask==3?0:(i==0?-.9:.9)*MatterAnimationTiming.ease((t-.25)/.24)))
                        .lerp(hand,MatterAnimationTiming.ease((t-.46)/.54));
                default -> launch[i].add(forward.scale(age*(id.equals("corrente")?.8:1.3)));
            };
            var wall=actor.level().clip(new ClipContext(old,next,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,actor));
            points[i]=wall.getLocation();
            boolean sweep=id.equals("giro") || id.equals("faisca");
            boolean contact=false;
            if (!sweep && !resolved && target!=null && target.isAlive() && (!id.equals("basic") || t<=.66)) {
                var box=Bodies.box(target).inflate(.46);
                var touch=box.clip(old,points[i]);
                if (touch.isPresent() || box.contains(points[i])) {
                    points[i]=touch.orElse(points[i]);
                    contact=true;
                    hit=true;
                }
            }
            if (age>=limit || contact || wall.getType()!=HitResult.Type.MISS) {
                turn[i]=points[i];
                back[i]=age;
                if (id.equals("basic") && age>=limit) points[i]=null;
            } else outbound=true;
            active |= points[i]!=null;
        }
        resolved |= hit || !outbound;
        return active;
    }
}
