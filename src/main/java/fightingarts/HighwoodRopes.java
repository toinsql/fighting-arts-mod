package fightingarts;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Highwood.*;

public final class HighwoodRopes {
    private static int sequence;
    private static final Map<Rope,HighwoodCord> cords=new IdentityHashMap<>();
    private static HighwoodCord cord(Rope rope) {
        return cords.computeIfAbsent(rope,r->new HighwoodCord(r,null));
    }
    static final List<Rope> ropes=new ArrayList<>();
    static final Map<ServerPlayer,Ride> riders=new IdentityHashMap<>();
    record Rope(int id,ServerLevel level,UUID owner,BlockPos block,Vec3 anchor,double length,long expires) {
        Vec3 end() {
            Vec3 bottom=anchor.add(0,-length,0);
            return level.clip(new ClipContext(anchor,bottom,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,
                    net.minecraft.world.phys.shapes.CollisionContext.empty())).getLocation();
        }
    }
    static final class Ride {
        final Rope rope;
        final boolean swing,full;
        double at;
        int move;
        long input,started;
        Vec3 last;
        boolean gravityDisabled;
        Ride(Rope rope,double at,boolean swing,boolean full) {
            this.rope=rope; this.at=at; this.swing=swing; this.full=full;
        }
    }
    static net.minecraft.world.entity.projectile.Arrow launch(ServerPlayer p,int length,boolean full,boolean homing) {
        var a=p.getEyePosition();
        var arrow=new net.minecraft.world.entity.projectile.Arrow(p.level(),p,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW),null);
        arrow.pickup=net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        arrow.setNoGravity(true);
        arrow.setPos(a);
        var aim=p.getLookAngle();
        arrow.shoot(aim.x,aim.y,aim.z,3,0);
        arrow.addTag("highwood_hook");
        if(p.level().addFreshEntity(arrow))
            flying.put(arrow,new Hook(p,length,full,new HighwoodFlight.Path(a,aim,0,homing?HighwoodFlight.aim(p):null)));
        return arrow;
    }
    private static final Map<net.minecraft.world.entity.projectile.Arrow,Hook> flying=new IdentityHashMap<>();
    private static final Map<Rope,net.minecraft.world.entity.projectile.Arrow> pins=new IdentityHashMap<>();
    private static final class Hook {
        final ServerPlayer owner;
        final int length;
        final boolean full;
        final HighwoodFlight.Path path;
        int traveled;
        Hook(ServerPlayer p,int length,boolean full,HighwoodFlight.Path path) {
            owner=p; this.length=length; this.full=full; this.path=path;
        }
    }
    @SubscribeEvent static void flight(EntityTickEvent.Pre event) {
        if(!(event.getEntity() instanceof net.minecraft.world.entity.projectile.Arrow arrow)
                || arrow.level().isClientSide() || !arrow.getTags().contains("highwood_hook")) return;
        event.setCanceled(true);
        if(flying.containsKey(arrow)) advance(arrow);
        else if(!pins.containsValue(arrow)) arrow.discard();
    }
    static void advance(net.minecraft.world.entity.projectile.Arrow arrow) {
        var hook=flying.get(arrow);
        if(hook==null) return;
        var p=hook.owner;
        var path=hook.path;
        int length=hook.length;
        boolean full=hook.full;
        for(int i=0;i<3;i++) {
            if(hook.traveled++>=50 || !eligible(p) || p.level()!=arrow.level() || !StyleWeapons.of(p).highwood()) break;
            path.velocity=path.steer(p,false).normalize();
            Vec3 b=path.pos.add(path.velocity);
            if(!HighwoodFlight.loaded(p.level(),b)) break;
            var hit=HighwoodFlight.clip(p,path.pos,b);
            path.pos=b;
            if(hit.getType()!=HitResult.Type.BLOCK) {
                arrow.setPos(b);
                arrow.setDeltaMovement(path.velocity.scale(3));
                arrow.hasImpulse=true;
                continue;
            }
            var normal=Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            var point=hit.getLocation().add(normal.scale(.025));
            flying.remove(arrow);
            arrow.setPos(point.subtract(path.velocity.scale(.3)));
            ((fightingarts.mixin.HighwoodArrowAccess)arrow).highwood$land(hit);
            arrow.setPos(hit.getLocation().subtract(path.velocity.scale(.045)));
            arrow.setDeltaMovement(Vec3.ZERO);
            arrow.hasImpulse=true;
            HighwoodSkills.sound(p,SoundEvents.TRIDENT_HIT_GROUND,1.35f);
            double span=length==0?Math.clamp(p.getEyePosition().distanceTo(point),1,50):length;
            var owned=ropes.stream().filter(r->r.owner.equals(p.getUUID())).toList();
            for(int n=0;n<=owned.size()-(full?12:3);n++) remove(owned.get(n));
            Rope rope=new Rope(++sequence,p.serverLevel(),p.getUUID(),hit.getBlockPos(),point,span,p.level().getGameTime()+12000);
            ropes.add(rope); pins.put(rope,arrow);
            detach(p);
            Vec3 chest=MatterGrapple.harness(p);
            var ride=new Ride(rope,chest.distanceTo(point),true,full);
            ride.started=p.level().getGameTime();
            ride.last=chest;
            ride.gravityDisabled=p.isNoGravity(); p.setNoGravity(true);
            riders.put(p,ride);
            cords.put(rope,new HighwoodCord(rope,chest));
            // Apply the launch impulse here, even when input arrives after LevelTick.
            pull(p,ride,chest,0);
            send(rope,25);
            publish(p,rope.id);
            return;
        }
        if(hook.traveled>=50 || !eligible(p) || !HighwoodFlight.loaded(p.level(),path.pos.add(path.velocity)) || p.level()!=arrow.level() || !StyleWeapons.of(p).highwood()) { flying.remove(arrow); arrow.discard(); }
    }
    private static void pull(ServerPlayer p,Ride ride,Vec3 chest,long age) {
        Vec3 delta=ride.rope.anchor.subtract(chest);
        double distance=delta.length(),power=ride.full?1.7:1;
        Vec3 inward=delta.normalize(),v=p.getDeltaMovement();
        if(age>0) {
            var measured=chest.subtract(ride.last);
            if(measured.lengthSqr()>.0001 && measured.lengthSqr()<6.25) v=measured.multiply(.97,.98,.97).add(0,-.0784,0);
        }
        ride.last=chest;
        if(age<MatterGrapple.AUTO_REEL_TICKS) {
            v=v.subtract(inward.scale(v.dot(inward))).multiply(.36,0,.36);
            double speed=.9*power;
            ride.at=Math.max(MatterGrapple.REST_LENGTH,ride.at-speed);
            double desired=Math.min(speed,Math.max(0,(distance-.85)*.58));
            v=v.add(inward.scale(Math.max(0,desired-v.dot(inward))));
            if(age==0 && p.onGround() && delta.horizontalDistance()>1.9 && v.y<.32)
                v=v.add(0,.32-v.y,0);
        } else {
            p.setNoGravity(ride.gravityDisabled);
            v=MatterGrapple.tension(chest,v,ride.rope.anchor,ride.at);
            // Project away outward speed at maximum extension without touching
            // the tangential component. Normal player travel supplies collisions.
            var next=chest.add(v).subtract(ride.rope.anchor);
            if(next.length()>ride.at) v=v.subtract(next.normalize().scale(Math.min(.7,next.length()-ride.at)));
        }
        if(v.length()>2.1) v=v.normalize().scale(2.1);
        p.setDeltaMovement(v); p.hurtMarked=true; p.resetFallDistance();
    }
    private static void shape(Rope r) {
        Vec3 a=r.anchor;
        PacketDistributor.sendToPlayersNear(r.level,null,a.x,a.y,a.z,112,new Line(r.id,r.level.getGameTime(),cord(r).points()));
    }
    static void send(Rope r,int ttl) {
        Vec3 a=r.anchor;
        PacketDistributor.sendToPlayersNear(r.level,null,a.x,a.y,a.z,112,
                new Fx(Effect.ROPE,r.id,0,r.level.getGameTime(),ttl,a,ttl==0?a:r.end()));
        if(ttl!=0) shape(r);
    }
    static void publish(ServerPlayer p,int id) {
        var seat=riders.get(p);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,new Fx(Effect.RIDER,p.getId(),id,
                p.level().getGameTime(),15,p.position(),seat==null?Vec3.ZERO:new Vec3(seat.swing?1:0,seat.at,0)));
    }
    static void remove(Rope rope) {
        ropes.remove(rope);
        var pin=pins.remove(rope); if(pin!=null) pin.discard();
        cords.remove(rope);
        for(var p:List.copyOf(riders.keySet())) if(riders.get(p).rope==rope) detach(p);
        send(rope,0);
    }
    static void detach(ServerPlayer p) {
        var old=riders.remove(p);
        if(old!=null) {
            p.setNoGravity(old.gravityDisabled);
            if(p.isRemoved()) return;
            p.resetFallDistance(); publish(p,0);
            HighwoodSkills.sound(p,SoundEvents.FISHING_BOBBER_RETRIEVE,1.32f);
        }
    }
    public static double grab(Player p,List<Vec3> line) {
        Vec3 eye=p.getEyePosition(),look=p.getLookAngle();
        double best=.15,result=-1,along=0;
        for(int i=1;i<line.size();i++) {
            Vec3 a=line.get(i-1),segment=line.get(i).subtract(a);
            double len=segment.length();
            if(len<.0001) continue;
            if(eye.distanceTo(a)<3.5+len) for(double d=.25;d<=3.5;d+=.1) {
                Vec3 ray=eye.add(look.scale(d));
                double t=Math.clamp(ray.subtract(a).dot(segment)/(len*len),0,1);
                Vec3 contact=a.add(segment.scale(t));
                double dist=ray.distanceToSqr(contact);
                if(dist<best && HighwoodFlight.clip(p,eye,contact).getType()==HitResult.Type.MISS) {
                    result=along+len*t; best=dist;
                }
            }
            along+=len;
        }
        return result;
    }
    static boolean space(Rope r,ServerPlayer p,double at) {
        return riders.entrySet().stream().noneMatch(e->e.getKey()!=p && e.getValue().rope==r
                && Math.abs(at-e.getValue().at)<1.85);
    }
    private static Vec3 foot(Rope r,double at) {
        Vec3 grip=cord(r).at(at).add(0,-1.3,0);
        Vec3 d=r.anchor.subtract(r.block.getCenter());
        // Keep a hanging player outside the supporting wall, within arm's reach.
        if(Math.abs(d.x)>.51) return grip.add(Math.copySign(.34,d.x),0,0);
        if(Math.abs(d.z)>.51) return grip.add(0,0,Math.copySign(.34,d.z));
        return grip;
    }
    static void input(ServerPlayer p,int key) {
        if(key==DETACH || key==JUMP_OFF) {
            if(!riders.containsKey(p)) return;
            detach(p);
            if(key==JUMP_OFF) {
                var v=p.getDeltaMovement();
                p.setDeltaMovement(v.x,.68475,v.z); p.hurtMarked=true;
            }
            return;
        }
        if(!eligible(p)) return;
        var ride=riders.get(p);
        if(ride!=null) {
            ride.move=key==UP?-1:key==DOWN?1:0;
            ride.input=p.level().getGameTime();
        } else if(key==ATTACH) for(var rope:ropes) {
            if(rope.level!=p.level() || rope.anchor.distanceToSqr(p.position())>56*56) continue;
            double at=grab(p,cord(rope).points());
            if(at<0 || !space(rope,p,at)) continue;
            var seat=new Ride(rope,at,false,false);
            var grip=foot(rope,at);
            if(!p.level().noCollision(p,p.getBoundingBox().move(grip.subtract(p.position())))) continue;
            seat.gravityDisabled=p.isNoGravity();
            p.setNoGravity(true);
            p.connection.teleport(grip.x,grip.y,grip.z,p.getYRot(),p.getXRot());
            p.setDeltaMovement(Vec3.ZERO); p.hurtMarked=true;
            riders.put(p,seat);
            p.stopUsingItem();
            publish(p,rope.id);
            HighwoodSkills.sound(p,SoundEvents.LEASH_KNOT_PLACE,1);
            break;
        }
    }
    static boolean eligible(ServerPlayer p) {
        return p.isAlive() && !p.isRemoved() && !p.isPassenger() && !p.isSpectator() && !MatterChainRide.riding(p)
                && !CombatRestrictions.blocksCombatActions(p);
    }
    @SubscribeEvent static void tick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel level)) return;
        long now=level.getGameTime();
        for(var r:List.copyOf(ropes)) if(r.level==level) {
            if(now>=r.expires || !level.hasChunkAt(r.block) || level.getBlockState(r.block).getCollisionShape(level,r.block).isEmpty())
                remove(r);
            else {
                Vec3 harness=null;
                double span=r.length;
                for(var entry:riders.entrySet()) if(entry.getValue().rope==r && entry.getValue().swing) {
                    harness=MatterGrapple.harness(entry.getKey()); span=entry.getValue().at; break;
                }
                var chain=cord(r);
                chain.solve(harness,span,now);
                if(now%10==0) send(r,25);
                else if(chain.active() && now%2==0) shape(r);
            }
        }
        for(var p:List.copyOf(riders.keySet())) {
            var ride=riders.get(p);
            var r=ride.rope;
            if(r.level!=level) continue;
            if(!eligible(p) || p.level()!=level || p.distanceToSqr(r.anchor)>56*56) { detach(p); continue; }
            Vec3 chest=p.position().add(0,1.3,0);
            Vec3 motion;
            if(ride.swing) {
                if(now>ride.started) pull(p,ride,MatterGrapple.harness(p),now-ride.started);
                if(now%4==0) publish(p,r.id);
                continue;
            } else {
                double next=Math.clamp(ride.at+(now-ride.input<=6?ride.move*.17:0),0,cord(r).length());
                Vec3 dest=foot(r,next);
                if(space(r,p,next) && level.noCollision(p,p.getBoundingBox().move(dest.subtract(p.position())))) ride.at=next;
                Vec3 diff=foot(r,ride.at).subtract(p.position());
                if(diff.length()>4) { detach(p); continue; }
                motion=Vec3.ZERO;
                if(diff.lengthSqr()>.0004 && level.noCollision(p,p.getBoundingBox().move(diff))) {
                    Vec3 grip=p.position().add(diff);
                    p.connection.teleport(grip.x,grip.y,grip.z,p.getYRot(),p.getXRot());
                }
            }
            p.setDeltaMovement(motion); p.hurtMarked=true; p.resetFallDistance();
            if(now%5==0) publish(p,r.id);
        }
    }
    @SubscribeEvent static void unload(net.neoforged.neoforge.event.level.LevelEvent.Unload e) {
        flying.keySet().removeIf(a->a.level()==e.getLevel());
        pins.keySet().removeIf(r->r.level==e.getLevel());
        cords.keySet().removeIf(r->r.level==e.getLevel());
        ropes.removeIf(r->r.level==e.getLevel());
        for(var p:List.copyOf(riders.keySet())) if(riders.get(p).rope.level==e.getLevel()) detach(p);
    }
    @SubscribeEvent static void leave(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) detach(p);
        if(e.getEntity() instanceof net.minecraft.world.entity.projectile.Arrow a) flying.remove(a);
    }
}
