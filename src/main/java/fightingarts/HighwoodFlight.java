package fightingarts;

import fightingarts.mixin.HighwoodArrowAccess;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.*;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Highwood.*;

/** One integrator for the client sight and the server entity. Legs end on real collision faces. */
public final class HighwoodFlight {
    static final Map<AbstractArrow,HighwoodFlight> active=new IdentityHashMap<>();
    static boolean rainDamage(net.minecraft.world.damagesource.DamageSource source) {
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow)) return false;
        var flight=active.get(arrow);
        return flight!=null && flight.kind.equals("rain");
    }
    private static final Map<ServerLevel,List<Fx>> trails=new IdentityHashMap<>();
    @SubscribeEvent static void flush(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel level)) return;
        var frames=trails.remove(level);
        if(frames==null) return;
        for(var viewer:level.players()) {
            var local=frames.stream().filter(f->viewer.distanceToSqr(f.from())<96*96).toList();
            for(int i=0;i<local.size();i+=255)
                PacketDistributor.sendToPlayer(viewer,new RainTrails(viewer.position(),level.getGameTime(),
                        local.subList(i,Math.min(i+255,local.size()))));
        }
    }
    private final ServerPlayer p;
    private final AbstractArrow arrow;
    private final Path path;
    private final boolean full,pierce,critical;
    private final int mask;
    private final String kind;
    private int life;

    public static boolean loaded(Level l,Vec3 v) {
        BlockPos pos=BlockPos.containing(v);
        return l.getWorldBorder().isWithinBounds(pos) && !l.isOutsideBuildHeight(pos) && l.hasChunkAt(pos);
    }
    public static LivingEntity aim(Player p) {
        return aim(p,1);
    }
    public static LivingEntity aim(Player p,float partial) {
        Vec3 a=p.getEyePosition(partial),b=a.add(p.getViewVector(partial).scale(MARK_RANGE));
        return Bodies.near(p, new AABB(a,b).inflate(.65),
                e->valid(p,e) && Bodies.sees(p, e) && Bodies.box(e).inflate(.38).clip(a,b).isPresent())
                .stream().min(Comparator.comparingDouble(e->Bodies.distanceToSqr(p,e))).orElse(null);
    }
    public static Vec3 origin(Player p) {
        return origin(p,1);
    }
    private static Vec3 origin(Player p,float partial) {
        Vec3 eye=p.getEyePosition(partial),v=eye.add(p.getViewVector(partial).scale(.52)).add(0,-.12,0)
                .add(Vec3.directionFromRotation(0,p.getViewYRot(partial)+90).scale(.075));
        return clip(p,eye,v).getType()==HitResult.Type.MISS?v:eye;
    }
    public static Path launch(Player p,double age,int i,int count,int rebounds,LivingEntity lock) {
        return launch(p,age,i,count,rebounds,lock,1);
    }
    public static Path launch(Player p,double age,int i,int count,int rebounds,LivingEntity lock,float partial) {
        double t=Math.clamp(age/16,0,1);
        double speed=(t*t+2*t)*SHOT_SPEED/3;
        float angle=(float)((i-(count-1)*.5)*(count==8?4:6));
        Vec3 forward=p.getViewVector(partial),side=Vec3.directionFromRotation(0,p.getViewYRot(partial)+90);
        Vec3 velocity=forward.scale(Math.cos(Math.toRadians(angle))).add(side.scale(Math.sin(Math.toRadians(angle))))
                .scale(speed);
        return new Path(origin(p,partial),velocity,rebounds,lock);
    }
    static BlockHitResult clip(LivingEntity p,Vec3 from,Vec3 to) {
        return p.level().clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
    }
    public record Leg(Vec3 from, Vec3 to, BlockHitResult wall, LivingEntity enemy, boolean rebound) {}
    public static final class Path {
        public Vec3 pos,velocity;
        public int remaining;
        public boolean done;
        final boolean pierce;
        private LivingEntity target;
        private int straight;
        private final Set<Integer> inside=new HashSet<>();
        public Path(Vec3 pos,Vec3 velocity,int rebounds,LivingEntity target) {
            this.pos=pos; this.velocity=velocity; this.remaining=rebounds; this.target=target; pierce=rebounds>0;
        }
        private static boolean valid(LivingEntity p,LivingEntity e) {
            if (p instanceof Player player) return Highwood.valid(player,e);
            return p instanceof Mob mob && p != e && e.isAlive() && e.level()==p.level()
                    && mob.canAttack(e) && !mob.isAlliedTo(e) && !(e instanceof TamableAnimal pet && pet.isTame());
        }
        private LivingEntity replacement(LivingEntity p,boolean phase) {
            Vec3 forward=velocity.normalize();
            return Bodies.near(p, new AABB(pos,pos).inflate(MARK_RANGE),
                    e->e!=target && valid(p,e) && Bodies.box(e).getCenter().distanceToSqr(pos)<=MARK_RANGE*MARK_RANGE
                            && (phase || clip(p,pos,Bodies.box(e).getCenter()).getType()==HitResult.Type.MISS))
                    .stream().min(Comparator.<LivingEntity>comparingDouble(e->{
                        var d=Bodies.box(e).getCenter().subtract(pos);
                        return d.length()+16*(1-forward.dot(d.normalize()));
                    }).thenComparingInt(Entity::getId)).orElse(null);
        }
        Vec3 steer(LivingEntity p,boolean phase) {
            if(target==null || straight-->0) return velocity;
            if(target.level()!=p.level() || Bodies.box(target).getCenter().distanceToSqr(pos)>MARK_RANGE*MARK_RANGE)
                target=replacement(p,phase);
            if(target==null || !valid(p,target)) { target=null; return velocity; }
            Vec3 goal=Bodies.box(target).getCenter();
            Vec3 dir=goal.subtract(pos).normalize();
            if(!phase) {
                var obstacle=clip(p,pos,goal);
                if(obstacle.getType()==HitResult.Type.MISS && goal.distanceTo(pos)<=velocity.length()*1.6)
                    return dir.scale(velocity.length());
                if(obstacle.getType()!=HitResult.Type.MISS) {
                    Vec3 side=dir.cross(new Vec3(0,1,0)).normalize();
                    for(int n=1;n<=5;n++) for(Vec3 offset:List.of(new Vec3(0,n,0),side.scale(n),side.scale(-n))) {
                        Vec3 via=obstacle.getLocation().add(offset).subtract(dir.scale(.6));
                        if(loaded(p.level(),via) && clip(p,pos,via).getType()==HitResult.Type.MISS &&
                                clip(p,via,goal).getType()==HitResult.Type.MISS) {
                            Vec3 turn=via.subtract(pos).normalize();
                            Vec3 blended=velocity.normalize().lerp(turn,.6).normalize().scale(velocity.length());
                            // Turn fully when the eased heading would hit the near face.
                            if(clip(p,pos,pos.add(blended)).getType()!=HitResult.Type.MISS)
                                return turn.scale(velocity.length());
                            return blended;
                        }
                    }
                }
            }
            return velocity.normalize().lerp(dir,phase?.33:.48).normalize().scale(velocity.length());
        }
        public List<Leg> step(Player p) { return step((LivingEntity)p); }
        List<Leg> step(LivingEntity p) {
            List<Leg> legs=new ArrayList<>();
            if(done) return legs;
            velocity=steer(p,false);
            Vec3 end=pos.add(velocity);
            if(!loaded(p.level(),end)) { done=true; return legs; }
            BlockHitResult hit=clip(p,pos,end);
            boolean wall=hit.getType()!=HitResult.Type.MISS;
            if(wall) end=hit.getLocation();
            Vec3 a=pos,b=end;
            var mobs=Bodies.near(p, new AABB(a,b).inflate(.4),e->valid(p,e));
            mobs.sort(Comparator.comparingDouble(e->Bodies.box(e).inflate(.22).clip(a,b).orElse(a).distanceToSqr(a)));
            for(var e:mobs) {
                var box=Bodies.box(e).inflate(.22);
                Vec3 at=box.contains(a)?a:box.clip(a,b).orElse(null);
                if(at==null || inside.contains(e.getId())) continue;
                legs.add(new Leg(pos,at,null,e,false));
                pos=at;
                inside.add(e.getId());
                if(!pierce) { done=true; return legs; }
            }
            inside.removeIf(id->!(p.level().getEntity(id) instanceof LivingEntity e) || !Bodies.box(e).inflate(.22).contains(b));
            boolean bounce=wall && remaining>0;
            legs.add(new Leg(pos,end,wall?hit:null,null,bounce));
            pos=end;
            if(bounce) {
                Vec3 normal=Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                velocity=velocity.subtract(normal.scale(2*velocity.dot(normal)));
                pos=end.add(normal.scale(.003));
                remaining--; straight=1;
            } else if(wall) done=true;
            else velocity=velocity.scale(p.level().getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER)?.6:.994).add(0,-.04,0);
            return legs;
        }
    }

    HighwoodFlight(ServerPlayer p,Path path,ItemStack bow,ItemStack ammo,int mask,boolean full,boolean free,boolean crit,String kind) {
        this.p=p; this.path=path; this.mask=mask; this.full=full; this.kind=kind; pierce=path.pierce;
        arrow=((ArrowItem)ammo.getItem()).createArrow(p.level(),ammo,p,bow.isEmpty()?null:bow.copy());
        critical=crit;
        // The critical roll is in the damage below. Every arrow has its own trail, so the brown vanilla sparks stay out.
        arrow.setCritArrow(false);
        if(free) arrow.pickup=AbstractArrow.Pickup.CREATIVE_ONLY;
        arrow.setPos(path.pos);
        arrow.shoot(path.velocity.x,path.velocity.y,path.velocity.z,(float)path.velocity.length(),0);
        arrow.setDeltaMovement(path.velocity);
    }
    boolean spawn() {
        if(!loaded(p.level(),path.pos) || !p.level().addFreshEntity(arrow)) return false;
        active.put(arrow,this);
        arrow.addTag("highwood_flight");
        return true;
    }
    void abort() { active.remove(arrow); arrow.discard(); }
    @SubscribeEvent static void unload(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
        if(event.getEntity() instanceof AbstractArrow a && !event.getLevel().isClientSide()) { active.remove(a); MobFlight.remove(a); }
    }
    @SubscribeEvent static void tick(EntityTickEvent.Pre event) {
        if(!(event.getEntity() instanceof AbstractArrow a) || a.level().isClientSide()) return;
        if (a.getTags().contains(MobFlight.TAG)) {
            event.setCanceled(true);
            MobFlight.advance(a);
            return;
        }
        if(a.getTags().contains("highwood_rain_ground") && a.tickCount>=40) {
            a.discard(); event.setCanceled(true); return;
        }
        if(!a.getTags().contains("highwood_flight")) return;
        event.setCanceled(true);
        var f=active.get(a);
        if(f==null) { a.discard(); return; }
        f.advance();
    }
    private void advance() {
        if(p.isRemoved() || !p.isAlive() || p.level()!=arrow.level() || ++life>1200) { abort(); return; }
        for(var leg:path.step(p)) {
            var incoming=leg.to.subtract(leg.from);
            if(incoming.lengthSqr()>.000001) arrow.setDeltaMovement(incoming.normalize().scale(arrow.getDeltaMovement().length()));
            if(kind.equals("rain")) {
                if(life%2==1 || leg.wall!=null || leg.enemy!=null)
                    trails.computeIfAbsent(p.serverLevel(),l->new ArrayList<>()).add(new Fx(Effect.RAIN,p.getId(),mask,p.level().getGameTime(),7,leg.from,leg.to));
            } else if(mask!=0 || pierce || kind.equals("fan")) fx(p,Effect.VOLLEY,leg.from,leg.to,mask,7);
            if(leg.enemy==null && Bodies.smash(p,leg.from,leg.to,.22,(float)Math.ceil(arrow.getBaseDamage()*arrow.getDeltaMovement().length()),null) && !pierce) {
                if(mask!=0) HighwoodEffects.impact(p,leg.to,null,mask,full,arrow.getDeltaMovement());
                abort();
                return;
            }
            if(leg.enemy!=null) {
                arrow.setPos(leg.to);
                hit(leg.enemy);
            }
            if(mask!=0 && (leg.enemy!=null || leg.wall!=null))
                HighwoodEffects.impact(p,leg.to,leg.enemy,mask,full,arrow.getDeltaMovement());
            if(leg.wall!=null && !leg.rebound) {
                active.remove(arrow);
                arrow.removeTag("highwood_flight");
                if(kind.equals("rain")) arrow.addTag("highwood_rain_ground");
                arrow.setPos(leg.from);
                ((HighwoodArrowAccess)arrow).highwood$land(leg.wall);
                arrow.setPos(leg.to.subtract(arrow.getDeltaMovement().normalize().scale(.04)));
                return;
            }
        }
        if(path.done) { abort(); return; }
        arrow.setPos(path.pos);
        arrow.setDeltaMovement(path.velocity);
        arrow.setYRot((float)Math.toDegrees(Math.atan2(path.velocity.x,path.velocity.z)));
        arrow.setXRot((float)Math.toDegrees(Math.atan2(path.velocity.y,path.velocity.horizontalDistance())));
        arrow.hasImpulse=true;
        if(p.level().getFluidState(arrow.blockPosition()).is(FluidTags.WATER)) arrow.clearFire();
    }
    private void hit(LivingEntity e) {
        var source=StyleDeathMessage.source(p.damageSources().arrow(arrow,p),"highwood_"+kind);
        var weapon=arrow.getWeaponItem();
        float base=(float)arrow.getBaseDamage();
        if(weapon!=null) base=EnchantmentHelper.modifyDamage(p.serverLevel(),weapon,e,source,base);
        int damage=(int)Math.ceil(base*arrow.getDeltaMovement().length());
        if(critical) damage+=p.getRandom().nextInt(damage/2+2);
        int old=e.invulnerableTime;
        if(pierce || kind.equals("fan")) e.invulnerableTime=0;
        if(!SantoryuSkills.hitWithWeapon(p,e,source,damage,kind.equals("rain"),List.of())) {
            e.invulnerableTime=old;
            return;
        }
        if(arrow.isOnFire()) HighwoodEffects.ignite(p,e,100);
        if(!pierce) e.setArrowCount(e.getArrowCount()+1);
        if(weapon!=null) {
            float kb=EnchantmentHelper.modifyKnockback(p.serverLevel(),weapon,e,source,0);
            Vec3 push=arrow.getDeltaMovement().multiply(1,0,1).normalize().scale(kb*.6);
            if(kb>0 && !Bodies.unshaken(e)) e.push(push.x,.1,push.z);
            EnchantmentHelper.doPostAttackEffectsWithItemSource(p.serverLevel(),e,source,weapon);
        }
        ((HighwoodArrowAccess)arrow).highwood$effect(e);
        e.playSound(SoundEvents.ARROW_HIT,1,1.15f);
    }

    static void fx(ServerPlayer p,Effect kind,Vec3 from,Vec3 to,int detail,int duration) {
        PacketDistributor.sendToPlayersNear(p.serverLevel(),null,from.x,from.y,from.z,96,
                new Fx(kind,p.getId(),detail,p.level().getGameTime(),duration,from,to));
    }

    static void supreme(ServerPlayer p,boolean homing) {
        Vec3 dir=p.getLookAngle(),start=origin(p);
        CombatFeedback.frame(p,CombatFeedback.Kind.VENDAVAL,start,dir);
        HighwoodSkills.sound(p,SoundEvents.WARDEN_SONIC_BOOM,1.25f);
        HighwoodSkills.sound(p,SoundEvents.TRIDENT_THUNDER.value(),.78f);
        Path route=new Path(start,dir,0,homing?aim(p):null);
        Set<UUID> direct=new HashSet<>(),secondary=new HashSet<>();
        Vec3 segment=start;
        for(int i=0;i<60;i++) {
            Vec3 a=route.pos;
            route.velocity=route.steer(p,true);
            Vec3 b=a.add(route.velocity);
            if(!loaded(p.level(),b)) break;
            for(var e:Bodies.near(p, new AABB(a,b).inflate(.6),t->valid(p,t))) {
                var box=Bodies.box(e).inflate(.48);
                if((box.contains(a) || box.clip(a,b).isPresent()) && direct.add(e.getUUID())) {
                    if(route.target==e) route.target=null;
                    HighwoodEffects.hurt(p,e,SUPREME_DAMAGE,"supreme",false);
                }
            }
            Bodies.smash(p,a,b,.48,SUPREME_DAMAGE,secondary);
            if(i%3==2) {
                fx(p,Effect.BURST,segment,b,i-2,24);
                HighwoodEffects.blastLater(p,b,i/3+3,secondary);
                segment=b;
            }
            route.pos=b;
        }
        Vec3 recoil=dir.multiply(1,0,1).normalize().scale(-.805);
        p.setDeltaMovement(recoil.add(0,.13,0)); p.hurtMarked=true;
    }
}
