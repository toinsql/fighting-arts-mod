package fightingarts;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.KungFu.*;
import static fightingarts.KungFu.Effect.*;

/** State belongs to one server actor. No client coordinates, hit lists or resource deltas. */
final class KungFuSkills {
    private static final Map<ServerPlayer, KungFuSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_kungfu_";
    private boolean fist, awake, forward, fallingUsed;
    private int action, limit, combo;
    private long start, contact = -1, last = -1;
    private LivingEntity target;
    private Vec3 anchor, leap, drift=Vec3.ZERO;
    private final Map<LivingEntity,Vec3> caught = new HashMap<>();
    private final List<Shot> shots = new ArrayList<>();
    private final Map<LivingEntity,Long> drowned = new HashMap<>();
    private final List<Pool> pools = new ArrayList<>();
    private Push push;
    private Pin pin;
    private record Shot(Vec3 pos, Vec3 step, int life, boolean rapid) {}
    private record Pool(Vec3 center, long start) {}
    private record Pin(LivingEntity victim, long end, boolean water) {}
    private record Push(LivingEntity victim, Vec3 from, Vec3 step, long start, int ticks, float damage) {}

    private KungFuSkills(ServerPlayer p) { fist = p.getPersistentData().getBoolean(PREFIX+"fist"); }
    private static KungFuSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, KungFuSkills::new); }
    private long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX+move(fist,key).id()); }
    private void cooldown(ServerPlayer p, int key) {
        Move m = move(fist,key);
        p.getPersistentData().putLong(PREFIX+m.id(),p.level().getGameTime()+m.cooldown());
    }
    static void reset(ServerPlayer p) {
        for (int i=1;i<=6;i++) for (boolean b : new boolean[]{false,true})
            p.getPersistentData().remove(PREFIX+move(b,i).id());
        if (ACTIVE.containsKey(p)) sync(p);
    }
    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[7];
        for(int i=1;i<=6;i++) ready[i]=ready(p,i);
        return new Status(p.getUUID(),fist,action,start,target==null?-1:target.getId(),contact,ready);
    }
    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,of(p).snapshot(p)); }
    static void track(ServerPlayer p, ServerPlayer watcher) {
        var k=of(p);
        PacketDistributor.sendToPlayer(watcher,k.snapshot(p));
        k.drowned.forEach((victim,at)->PacketDistributor.sendToPlayer(watcher,new Fx(
                DROWN,p.getId(),victim.getId(),at,400,p.getEyePosition(),victim.getEyePosition())));
        for(var pool:k.pools) PacketDistributor.sendToPlayer(watcher,new Fx(
                POOL,p.getId(),-1,pool.start,POOL_TICKS,p.getEyePosition(),pool.center));
        if(k.pin!=null) {
            int ticks=k.pin.water?40:30;
            PacketDistributor.sendToPlayer(watcher,new Fx(k.pin.water?PIN:SLAM,p.getId(),
                    k.pin.victim.getId(),k.pin.end-ticks,ticks,k.pin.victim.position(),Vec3.ZERO));
        }
        if(k.action==6 && !k.fist && k.target!=null) PacketDistributor.sendToPlayer(watcher,
                new Fx(Effect.DRAGONS,p.getId(),k.target.getId(),k.start,k.limit,k.anchor,k.target.position()));
    }
    static boolean canBasic(ServerPlayer p) {
        var k=of(p);
        return !CombatConsumables.using(p) && (k.action==0 || k.action==4 || k.action>=BASIC);
    }
    static boolean draining(ServerPlayer p) {
        var k=ACTIVE.get(p);
        return k!=null && k.channel();
    }
    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k!=null && k.action>0 && k.action<BASIC;
    }
    private boolean channel() { return action==1 || (action==6 && fist); }
    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k!=null && k.channel()) k.cooldown(p,k.action);
    }
    private void end(ServerPlayer p) {
        if (channel()) cooldown(p,action);
        action=0;
        target=null;
        contact=-1;
        caught.clear();
        forward=false;
        sync(p);
    }
    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s==null || s.style()!=StyleId.KUNGFU) return;
        KungFuSkills k=of(p);
        if ((key<0 && k.channel() && key==-k.action) || (key==DROP && k.action==4)) { k.end(p); return; }
        if (Math.abs(key)==FORWARD && k.action==4) { k.forward=key>0; return; }
        long now=p.level().getGameTime();
        if (!StyleService.canAct(p,StyleId.KUNGFU) || StyleDefense.disarmed(p) || StyleDefense.guarding(p)
                || CombatConsumables.using(p) || k.action!=0 && k.action!=4 || p.containerMenu!=p.inventoryMenu) return;
        if (key==SWITCH && k.action==0) {
            if (!Mastery.may(p,StyleId.KUNGFU,"fists")) return;
            k.fist=!k.fist;
            p.getPersistentData().putBoolean(PREFIX+"fist",k.fist);
            CombatBuffer.clear(p);
            sync(p);
            CombatSounds.play(p,p.position(),CombatSounds.KATA,1,k.fist?1.1f:.95f);
            return;
        }
        if (!enabled(s.mode(),key) || now<k.ready(p,key) || key==4 && p.getAbilities().flying) return;
        if (!Mastery.mayUse(p,StyleId.KUNGFU,key)) return;
        var lock = key==6 && !k.fist ? aim(p,24,.8) : null;
        if (key==6 && !k.fist && lock==null) return;
        Vec3 floor = key==5 && k.fist ? poolFloor(p) : null;
        if (key==5 && k.fist && floor==null) return;
        if (s.mode()==StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p,now)
                : !SantoryuSkills.spendEnergy(p,key==1 ? MatterSkills.drainForTick(move(k.fist,1).energy(),0) : move(k.fist,key).energy())) return;
        CombatBuffer.clear(p);
        Mastery.used(p,StyleId.KUNGFU,key);
        k.begin(p,s,key);
        k.target=lock;
        if (!k.channel()) k.cooldown(p,key);
        k.limit=switch(key) {
            case 1 -> 200;
            case 2 -> k.fist ? 15 : 14;
            case 3 -> k.fist ? 12 : 22;
            case 4 -> s.mode()==StyleMode.SIMPLE ? 40 : k.awake ? 80 : 60;
            case 5 -> 14;
            default -> k.fist ? Integer.MAX_VALUE : 58;
        };
        if (key==4) {
            var plan=LeapTrajectory.acrobat(p,p.position(),p.getEyePosition(),p.getLookAngle());
            k.leap=plan.velocity();
            k.drift=k.leap.multiply(.28,0,.28);
            if(p.isFallFlying()) p.stopFallFlying();
            p.setOnGround(false);
            propel(p,k.leap);
            p.fallDistance=0;
            fx(p,JUMP,null,14,p.position(),plan.landing());
        } else if (key==5) {
            if (k.fist) {
                k.pools.add(new Pool(floor,now));
                fx(p,POOL,null,POOL_TICKS,p.getEyePosition(),floor);
            } else {
                for (var e : Bodies.near(p, p.getBoundingBox().inflate(15),
                        e -> valid(p,e) && Bodies.distanceToSqr(p,e)<=225 && Bodies.sees(p, e))) {
                    k.drowned.put(e,now);
                    fx(p,DROWN,e,400,p.getEyePosition(),e.getEyePosition());
                    drown(p,e);
                }
            }
        } else if (lock!=null) {
            fx(p,Effect.DRAGONS,lock,k.limit,p.getEyePosition(),lock.position());
        }
        sync(p);
        k.advance(p,now);
    }
    private void begin(ServerPlayer p,StyleState s,int key) {
        action=key;
        start=p.level().getGameTime();
        contact=last=-1;
        awake=s.mode()==StyleMode.AWAKENED;
        anchor=p.position();
        forward=false;
    }
    static void basic(ServerPlayer p,StyleState s) {
        KungFuSkills k=of(p);
        if (!canBasic(p)) return;
        boolean fall=!p.onGround() && !p.isInWater() && !k.fallingUsed && (p.fallDistance>.15f || k.action==4);
        k.begin(p,s,fall?FALL:p.isShiftKeyDown()?CROUCH:BASIC);
        if (fall) k.fallingUsed=true;
        k.combo=s.combo();
        k.limit=RECOVERY;
        sound(p,p.position(),false,k.fist?1.18f:.98f);
    }
    static void tick(ServerPlayer p,long now) {
        var k=of(p);
        if (p.onGround()) k.fallingUsed=false;
        if (k.action!=0 && (CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p)
                || StyleDefense.guarding(p) || CombatConsumables.using(p) || p.containerMenu!=p.inventoryMenu)) k.end(p);
        k.advance(p,now);
        k.aftereffects(p,now);
    }
    private void advance(ServerPlayer p,long now) {
        if (action==0 || last==now) return;
        last=now;
        int age=(int)(now-start);
        if (age>=limit) { end(p); return; }
        switch(action) {
            case BASIC,CROUCH,FALL -> {
                if (action==FALL && age<8 && !p.onGround()) {
                    p.setDeltaMovement(p.getDeltaMovement().multiply(.96,0,.96).add(0,-.085,0));
                    p.hurtMarked=true;
                }
                if (age==3) {
                    var e=aim(p,action==FALL?5:3,.38);
                    strike(p,awake,combo);
                    var blow=fist && action==BASIC?BasicArea.Blow.PUNCH:BasicArea.Blow.KICK;
                    var done=new HashSet<UUID>();
                    if(e!=null) { done.add(e.getUUID()); hit(p,e,awake?8:5,"basic"); }
                    for(var near:BasicArea.reached(p,blow,1,done))
                        hit(p,near,awake?8:5,"basic");
                    BasicArea.smash(p,blow,1,awake?8:5,done);
                }
            }
            case 1 -> {
                if (age>0 && !SantoryuSkills.spendEnergy(p,MatterSkills.drainForTick(move(fist,1).energy(),age))) { end(p); return; }
                place(p,anchor);
                caught.entrySet().removeIf(e->!valid(p,e.getKey()) || !Bodies.sees(p, e.getKey()));
                caught.forEach((e,pos)->{ place(e,pos); SantoryuSkills.stun(e,2); });
                if (age%4==3) {
                    strike(p,awake,age/4);
                    Vec3 eye=p.getEyePosition(), end=eye.add(p.getLookAngle().scale(3.8));
                    Bodies.smash(p,eye,end,1.15,awake?10.5f:6,null);
                    for (var e : Bodies.near(p, new AABB(eye,end).inflate(1.25),
                            l->valid(p,l) && Bodies.sees(p, l))) {
                        AABB box=Bodies.box(e).inflate(1.15);
                        if (!box.contains(eye) && box.clip(eye,end).isEmpty()) continue;
                        if (hit(p,e,awake?10.5f:6,fist?"fists":"kicks")) {
                            caught.putIfAbsent(e,e.position());
                            place(e,e.position());
                            SantoryuSkills.stun(e,2);
                            if(awake) slow(e,40,1);
                        }
                    }
                }
            }
            case 2 -> {
                if (!fist) grab(p,now,age);
                else if(age==3) {
                    Vec3 dir=Vec3.directionFromRotation(0,p.getYRot());
                    fx(p,PALM,null,10,p.getEyePosition(),dir);
                    var e=aim(p,3.6,.6);
                    float damage=awake?15:10;
                    if(e!=null && hit(p,e,damage,"palm")) {
                        CombatFeedback.frame(p,CombatFeedback.Kind.CHARGE,e.getEyePosition(),dir);
                        slow(e,65,2);
                        place(e,e.position());
                        int ticks=awake?7:10;
                        if(!Bodies.unshaken(e)) push=new Push(e,e.position(),dir.scale((awake?15.:8.)/ticks),now,ticks,damage);
                    }
                }
            }
            case 3 -> {
                if (age==1 && !fist) fx(p,HEEL,null,9,p.getEyePosition(),p.getLookAngle());
                if (age==4) {
                    if (fist) launch(p,false,0);
                    else {
                        var e=aim(p,3.7,.72);
                        if(e!=null && hit(p,e,10,"heel")) {
                            SantoryuSkills.stun(e,60);
                            CombatFeedback.frame(p,CombatFeedback.Kind.CROSS,e.getEyePosition(),p.getLookAngle());
                        }
                    }
                }
            }
            case 4 -> {
                if (p.isShiftKeyDown()) { end(p); return; }
                p.fallDistance=0;
                if(age>2 && p.onGround()) {end(p); return;}
                if(age>=14 || age>3 && p.verticalCollision) {
                    Vec3 dir=Vec3.directionFromRotation(0,p.getYRot());
                    drift=drift.scale(.64).add(dir.scale(forward?.17:0));
                    double lift=.022*Math.cos((age-14)*.3);
                    propel(p,drift.add(0,lift,0));
                }
            }
            case 6 -> {
                if (!fist) dragons(p,age);
                else if(age%2==0) {
                    if(age!=0 && !SantoryuSkills.spendEnergy(p,5)) { end(p); return; }
                    launch(p,true,age/2);
                }
            }
        }
    }
    private static void propel(ServerPlayer p,Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hasImpulse=true;
        p.hurtMarked=true;
    }
    private void grab(ServerPlayer p,long now,int age) {
        if(target==null) {
            if(age==0) {
                p.setOnGround(false);
                propel(p,Vec3.directionFromRotation(0,p.getYRot()).scale(.54).add(0,.46,0));
                fx(p,JUMP,null,9,p.position(),p.position());
                return;
            }
            if(age<2) return;
            target=aim(p,2.3,1.35);
            if(target==null) return;
            if(Bodies.unshaken(target)) {
                // Nobody throws a colossus. The fighter drives the same blow into it and stays on the own feet.
                if(hit(p,target,10,"throw")) {
                    if(awake) pin=new Pin(target,now+40,true);
                    Vec3 at=Bodies.feet(target);
                    fx(p,SLAM,null,20,at,Vec3.directionFromRotation(0,p.getYRot()));
                    CombatFeedback.frame(p,CombatFeedback.Kind.CHOP,at,Vec3.directionFromRotation(0,p.getYRot()));
                }
                end(p);
                return;
            }
            CombatSounds.play(p,target.position(),CombatSounds.GRAB_THROW,1,1);
            contact=now;
            limit=age+31;
            anchor=target.position();
            sync(p);
        }
        if(!valid(p,target) || !Bodies.sees(p, target) || p.distanceToSqr(target)>25) { end(p); return; }
        int elapsed=(int)(now-contact);
        double turn=ease(elapsed/20.);
        Vec3 radial=Vec3.directionFromRotation(0,p.getYRot());
        Vec3 center=anchor.add(0,Math.sin(turn*Math.PI)*1.25,0);
        place(target,center.add(radial.scale(.44*turn+.68*Math.sin(2*Math.PI*turn))));
        // Resolve the victim against terrain first. Both fighters share its actual head position.
        if(elapsed<20) {
            Vec3 hold=grip(target,p.getYRot());
            place(p,hold);
            if(p.distanceToSqr(hold)>.36) { end(p); return; }
            SantoryuSkills.stunWithMomentum(target,2);
            return;
        }
        place(p,center.subtract(radial.scale(1.08)));
        place(target,target.position().add(0,-6,0));
        if(hit(p,target,10,"throw")) {
            int ticks=awake?40:30;
            place(target,target.position());
            SantoryuSkills.stun(target,ticks);
            pin=new Pin(target,now+ticks,awake);
            fx(p,awake?PIN:SLAM,target,ticks,target.position(),radial);
            CombatFeedback.frame(p,CombatFeedback.Kind.CHOP,target.position(),radial);
        }
        end(p);
    }
    private void dragons(ServerPlayer p,int age) {
        if (!valid(p,target) || p.distanceToSqr(target)>1600 || !Bodies.sees(p, target)) { end(p); return; }
        if(age<12) return;
        if(age==12) anchor=target.position();
        if(age==24) {
            if(!hit(p,target,12.5f,"dragons")) { end(p); return; }
            CombatFeedback.frame(p,CombatFeedback.Kind.DRAGON,target.getEyePosition(),p.getLookAngle());
            CombatSounds.play(p,target.position(),CombatSounds.DRAGON_LIFT,2,1);
        }
        place(target,anchor.add(0,10*ease((age-25)/10.),0));
        SantoryuSkills.stunWithMomentum(target,2);
        if(age>=39 && (age-39)%7==0 && (age-39)/7<KungFu.DRAGONS) hit(p,target,10,"dragons");
    }
    private void launch(ServerPlayer p,boolean rapid,int n) {
        Vec3 look=p.getLookAngle();
        Vec3 from=p.getEyePosition().add(look.scale(rapid?1.24:.45));
        if (rapid) from=from.add(dropOffset(look,n));
        if (!clear(p,p.getEyePosition(),from)) from=p.getEyePosition();
        Vec3 step=p.getEyePosition().add(look.scale(16)).subtract(from).normalize().scale(rapid?2.1:1.45);
        shots.add(new Shot(from,step,rapid?14:20,rapid));
        CombatSounds.play(p,from,rapid?CombatSounds.WATER_BULLET:CombatSounds.WATER_WAVE,1,rapid?1+.06f*(n%3-1):1);
    }
    private void aftereffects(ServerPlayer p,long now) {
        if (push!=null) drag(p,now);
        if (pin!=null && (!valid(p,pin.victim) || now>=pin.end-1)) {
            if (pin.water && valid(p,pin.victim)) hit(p,pin.victim,10,"throw");
            pin=null;
        }
        drowned.entrySet().removeIf(entry->{
            long age=now-entry.getValue();
            if (!valid(p,entry.getKey()) || age>=400) return true;
            if (age>0 && age%20==0) drown(p,entry.getKey());
            return false;
        });
        pools.removeIf(pool->{
            long age=now-pool.start;
            if (age>POOL_TICKS || !loaded(p,pool.center)) return true;
            LivingEntity victim=null;
            for(var e:Bodies.near(p, new AABB(pool.center,pool.center).inflate(POOL_RADIUS,1,POOL_RADIUS),
                    l->valid(p,l) && Bodies.feet(l).subtract(pool.center).horizontalDistance()<=POOL_RADIUS
                        && clear(p,pool.center.add(0,.2,0),l.getEyePosition()))) {
                if(age%5==0) slow(e,10,4);
                if(victim==null || e.distanceToSqr(pool.center)<victim.distanceToSqr(pool.center)) victim=e;
            }
            if(age>0 && age%30==0 && victim!=null) {
                fx(p,RISE,victim,14,pool.center,victim.getEyePosition());
                hit(p,victim,12.5f,"pool");
            }
            return false;
        });
        for(int i=shots.size()-1;i>=0;i--) {
            Shot s=shots.get(i);
            Vec3 dest=s.pos.add(s.step);
            if (!loaded(p,dest)) { shots.remove(i); continue; }
            BlockHitResult wall=clip(p,s.pos,dest);
            Vec3 stop=wall.getLocation();
            LivingEntity first=null;
            double nearest=Double.MAX_VALUE;
            double radius=s.rapid?.22:.6;
            for(var e:Bodies.near(p, new AABB(s.pos,stop).inflate(radius),l->valid(p,l))) {
                AABB box=Bodies.box(e).inflate(radius);
                Vec3 point=box.contains(s.pos)?s.pos:box.clip(s.pos,stop).orElse(null);
                if(point!=null && point.distanceToSqr(s.pos)<nearest && clear(p,s.pos,Bodies.box(e).getCenter())) {
                    nearest=point.distanceToSqr(s.pos);
                    first=e;
                }
            }
            boolean broke=first==null && Bodies.smash(p,s.pos,stop,radius,s.rapid?3:12.5f,null);
            if(first!=null) stop=s.pos.add(s.step.normalize().scale(Math.sqrt(nearest)));
            fx(p,s.rapid?RAIN:SURGE,first,3,s.pos,stop);
            if(first!=null || broke || wall.getType()!=HitResult.Type.MISS || s.life<=1) {
                if(first!=null) hit(p,first,s.rapid?3:12.5f,s.rapid?"rain":"surge");
                fx(p,SPLASH,first,7,stop,s.step);
                if(!s.rapid) CombatSounds.play(p,stop,CombatSounds.WATER_BURST,1,1);
                shots.remove(i);
            } else shots.set(i,new Shot(stop,s.step,s.life-1,s.rapid));
        }
    }
    private void drag(ServerPlayer p,long now) {
        LivingEntity e=push.victim;
        int age=(int)(now-push.start);
        if(!valid(p,e) || age>push.ticks) { push=null; return; }
        Vec3 wanted=push.from.add(push.step.scale(age));
        Vec3 pos=new Vec3(wanted.x,e.getY(),wanted.z);
        if(e.distanceToSqr(pos)>16 || !loaded(p,pos)) { push=null; return; }
        double vertical=e.getDeltaMovement().y;
        place(e,pos);
        e.setDeltaMovement(0,Math.min(0,vertical),0);
        if(e.onGround() || !e.level().noCollision(e,Bodies.box(e).move(0,-.12,0))) {
            fx(p,DRAG,e,10,e.position(),push.step);
            if(age==1) CombatSounds.play(p,e.position(),CombatSounds.PALM_DRAG,1,1);
        }
        if(e.distanceToSqr(pos)>.0025) {
            hit(p,e,push.damage,"palm");
            place(e,e.position());
            fx(p,WALL,e,20,e.position(),push.step);
            BlockPos wall=BlockPos.containing(e.position().add(push.step.normalize().scale(e.getBbWidth()/2+.1)).add(0,.5,0));
            var block=p.level().getBlockState(wall);
            if(!block.isAir()) p.serverLevel().sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,block),
                    e.getX(),e.getY()+.65,e.getZ(),32,.4,.55,.4,.16);
            push=null;
        }
    }
    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e!=null && !e.isRemoved() && e.level()==p.level() && CombatTargets.valid(p,e);
    }
    private static boolean loaded(ServerPlayer p,Vec3 pos) {
        var block=BlockPos.containing(pos);
        return p.level().getWorldBorder().isWithinBounds(block) && p.level().hasChunkAt(block);
    }
    private static BlockHitResult clip(ServerPlayer p,Vec3 a,Vec3 b) {
        return p.level().clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
    }
    private static boolean clear(ServerPlayer p,Vec3 a,Vec3 b) { return clip(p,a,b).getType()==HitResult.Type.MISS; }
    private static Vec3 poolFloor(ServerPlayer p) {
        var hit=clip(p,p.getEyePosition(),p.getEyePosition().add(p.getLookAngle().scale(25)));
        Vec3 pos=hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(.02));
        if(!loaded(p,pos)) return null;
        var ground=clip(p,pos,pos.add(0,-20,0));
        return ground.getType()==HitResult.Type.MISS || ground.getDirection()!=net.minecraft.core.Direction.UP
                ? null : ground.getLocation().add(0,.025,0);
    }
    static void place(LivingEntity entity,Vec3 wanted) {
        if (Bodies.unshaken(entity) || !entity.level().hasChunkAt(BlockPos.containing(wanted))) return;
        Vec3 step=Entity.collideBoundingBox(entity,wanted.subtract(entity.position()),entity.getBoundingBox(),entity.level(),List.of());
        Vec3 to=entity.position().add(step);
        if (!entity.level().getWorldBorder().isWithinBounds(BlockPos.containing(to))) return;
        if (step.lengthSqr()>.00001) {
            if(entity instanceof ServerPlayer sp) sp.connection.teleport(to.x,to.y,to.z,sp.getYRot(),sp.getXRot());
            else entity.setPos(to);
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked=true;
        entity.fallDistance=0;
    }
    private static void slow(LivingEntity e,int duration,int level) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,duration,level));
    }
    private static void drown(ServerPlayer p,LivingEntity e) {
        var type=p.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.DROWN);
        var source=StyleDeathMessage.source(new DamageSource(type,p),"kungfu_drown");
        int previous=e.invulnerableTime;
        e.invulnerableTime=0;
        if (!StyleWeaponEffects.hurt(p,e,source,2,List.of(),false,true)) e.invulnerableTime=previous;
    }
    private boolean hit(ServerPlayer p,LivingEntity e,float damage,String id) {
        if(!valid(p,e)) return false;
        var source=StyleDeathMessage.source(p.damageSources().playerAttack(p),"kungfu_"+id);
        int old=e.invulnerableTime;
        e.invulnerableTime=0;
        boolean ok=SantoryuSkills.hitWithWeapon(p,e,source,damage,!id.equals("basic"),List.of());
        if(!ok) e.invulnerableTime=old;
        return ok;
    }
    private void strike(ServerPlayer p,boolean water,int n) {
        Vec3 eye=p.getEyePosition().add(0,fist?-.24:-.65,0);
        fx(p,water?WATER:WIND,null,6,eye,p.getLookAngle().scale(2.4).add(dropOffset(p.getLookAngle(),n).scale(.68)));
        // The swing of a single blow already sounded when it left.
        if(water || action==1) sound(p,eye,water,(fist?1.08f:.94f)+.05f*(n%3));
    }
    static void fx(ServerPlayer p,Effect type,LivingEntity e,int ticks,Vec3 from,Vec3 to) {
        StyleVoices.kungfu(p,type,e,ticks,from);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,new Fx(type,p.getId(),e==null?-1:e.getId(),p.level().getGameTime(),ticks,from,to));
    }
    static void sound(ServerPlayer p,Vec3 at,boolean water,float pitch) {
        CombatSounds.play(p,at,water?CombatSounds.WATER_BLOW:CombatSounds.SWING_KICK,1,pitch);
    }
}

