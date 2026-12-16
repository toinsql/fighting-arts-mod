package fightingarts;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import static fightingarts.Highwood.*;
import static fightingarts.HighwoodFlight.fx;

/** Area ownership is separate from the shot which triggers a subsequent reaction. */
public final class HighwoodEffects {
    private record Cell(ServerLevel world,BlockPos pos) {}
    private record Field(ServerPlayer owner,long end,int mask,boolean full) {}
    private record Later(ServerLevel world,long at,Runnable action) {}
    private record Spider(ServerPlayer owner,long end) {}
    private static final Map<Cell,Field> cells=new HashMap<>();
    private static final Map<LivingEntity,Field> burning=new IdentityHashMap<>(), frozen=new IdentityHashMap<>(),
            launched=new IdentityHashMap<>(), charged=new IdentityHashMap<>();
    private static final Map<LivingEntity,Long> webChargeUntil=new WeakHashMap<>();
    private static final Map<CaveSpider,Spider> spiders=new IdentityHashMap<>();
    private static final List<Later> queue=new ArrayList<>();
    private static final Map<DamageSource,Float> attributed=new WeakHashMap<>();
    private static final Map<LivingEntity,Field> struck=new WeakHashMap<>();
    private static final Map<LivingEntity,Long> steamUntil=new WeakHashMap<>();
    private static DamageSource residual;
    private static BlockEvent.BreakEvent checking;
    static boolean checking(BlockEvent.BreakEvent event) { return checking==event; }

    static boolean indirect(DamageSource source) { return source==residual || attributed.containsKey(source); }
    static void hurt(ServerPlayer p,LivingEntity e,float amount,String key,boolean periodic) {
        if(!valid(p,e)) return;
        var src=StyleDeathMessage.source(p.damageSources().indirectMagic(p,p),"highwood_"+key);
        int old=e.invulnerableTime;
        e.invulnerableTime=0;
        var previous=residual;
        try {
            if(periodic) {
                residual=src;
                StyleWeaponEffects.hurt(p,e,src,amount,List.of(),false,true);
            } else SantoryuSkills.hitWithWeapon(p,e,src,amount,true,List.of());
        } finally { residual=previous; e.invulnerableTime=Math.max(old,e.invulnerableTime); }
    }
    private static void later(ServerPlayer p,int ticks,Runnable action) {
        var w=p.serverLevel();
        queue.add(new Later(w,w.getGameTime()+ticks,()->{
            if(p.level()==w && !p.isRemoved()) action.run();
        }));
    }
    static void blastLater(ServerPlayer p,Vec3 at,int delay,Set<UUID> hit) {
        later(p,delay,()->{
            fx(p,Effect.AFTERSHOCK,at,Vec3.ZERO,delay,23);
            if(delay%2==0) particles(p,at,ParticleTypes.EXPLOSION,1,.47);
            if(delay%5==3) {
                p.serverLevel().playSound(null,BlockPos.containing(at),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,1.45f,.74f+delay*.015f);
                particles(p,at,ParticleTypes.GUST,2,.7);
            }
            for(var e:near(p,at,TRAIL_RADIUS,true)) if(hit.add(e.getUUID())) hurt(p,e,TRAIL_DAMAGE,"trail",true);
        });
    }
    static void ignite(ServerPlayer p,LivingEntity e,int ticks) {
        if(!valid(p,e) || e.fireImmune() || steamUntil.getOrDefault(e,0L)>p.level().getGameTime()) return;
        e.setRemainingFireTicks(Math.max(ticks,e.getRemainingFireTicks()));
        burning.put(e,new Field(p,p.level().getGameTime()+ticks,FIRE,false));
    }
    private static void freeze(ServerPlayer p,LivingEntity e,int ticks) {
        if(!valid(p,e) || !e.canFreeze()) return;
        e.setTicksFrozen(e.getTicksRequiredToFreeze()+2);
        long end=p.level().getGameTime()+ticks;
        var previous=frozen.get(e);
        if(previous==null || end>=previous.end) frozen.put(e,new Field(p,end,ICE,false));
    }
    private static List<LivingEntity> near(ServerPlayer p,Vec3 at,double radius,boolean visible) {
        return p.level().getEntitiesOfClass(LivingEntity.class,new AABB(at,at).inflate(radius),e->
                valid(p,e) && e.getBoundingBox().distanceToSqr(at)<=radius*radius
                && (!visible || clear(p,at,e.getBoundingBox().getCenter())));
    }
    private static boolean clear(ServerPlayer p,Vec3 a,Vec3 b) {
        return HighwoodFlight.clip(p,a,b).getType()==HitResult.Type.MISS;
    }
    private static void particles(ServerPlayer p,Vec3 at,ParticleOptions type,int count,double width) {
        p.serverLevel().sendParticles(type,at.x,at.y,at.z,count,width,width*.6,width,.04);
    }
    private static boolean allowed(ServerPlayer p,BlockPos pos) {
        var l=p.serverLevel();
        return p.mayBuild() && l.hasChunkAt(pos) && !l.isOutsideBuildHeight(pos) && !MatterDomain.isArena(l)
                && l.getWorldBorder().isWithinBounds(pos) && l.mayInteract(p,pos);
    }
    private static boolean remove(ServerPlayer p,BlockPos pos) {
        if(!allowed(p,pos)) return false;
        var l=p.serverLevel();
        var state=l.getBlockState(pos);
        if(state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getDestroySpeed(l,pos)<0) return false;
        checking=new BlockEvent.BreakEvent(l,pos,state,p);
        try {
            if(NeoForge.EVENT_BUS.post(checking).isCanceled()) return false;
        } finally { checking=null; }
        if(!l.getBlockState(pos).equals(state)) return false;
        HighwoodTerrain.forget(l,pos);
        dropCell(new Cell(l,pos));
        return l.removeBlock(pos,false);
    }
    private static void place(ServerPlayer p,BlockPos pos,int mask,boolean full,long end) {
        var l=p.serverLevel();
        if(!allowed(p,pos) || !l.getBlockState(pos).isAir()) return;
        boolean web=(mask&WEB)!=0;
        if(!web && !l.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) return;
        var state=web?Blocks.COBWEB.defaultBlockState():BaseFireBlock.getState(l,pos);
        if(state.canSurvive(l,pos) && MatterTerrain.place(p,l,pos,state)) {
            HighwoodTerrain.add(l,pos,web,end);
            var cell=new Cell(l,pos.immutable());
            var field=new Field(p,end,mask,full);
            cells.put(cell,field);
            if(web) syncWeb(cell,field,(int)Math.min(25,end-l.getGameTime()));
        }
    }
    private static BlockPos surface(ServerPlayer p,Vec3 at) {
        var hit=HighwoodFlight.clip(p,at.add(0,1.6,0),at.add(0,-3,0));
        return hit.getType()==HitResult.Type.MISS?BlockPos.containing(at):hit.getBlockPos().above();
    }
    // Vanilla predicts web slowdown locally. Only tell nearby exempt clients
    // about their own passable positions, including players who joined late.
    private static void dropCell(Cell cell) {
        var old=cells.remove(cell);
        if(old!=null && (old.mask&WEB)!=0) syncWeb(cell,old,0);
    }
    private static void syncWeb(Cell cell,Field field,int duration) {
        for(var viewer:cell.world.players()) {
            if(!cell.pos.closerToCenterThan(viewer.position(),7) || duration>0 && valid(field.owner,viewer)) continue;
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(viewer,
                    new Fx(Effect.WEB_PASS,field.owner.getId(),0,cell.world.getGameTime(),duration,cell.pos.getCenter(),Vec3.ZERO));
        }
    }
    public static boolean spare(Level l,BlockPos pos,Entity e) {
        if(e.getTags().contains("highwood_spider")) return true;
        if(!(l instanceof ServerLevel world)) return Highwood.clientWebPass.test(e,pos);
        var field=cells.get(new Cell(world,pos));
        if(field==null || !(e instanceof LivingEntity victim)) return false;
        if(!valid(field.owner,victim)) return true;
        if((field.mask&ICE)!=0) slow(victim,30);
        if((field.mask&LIGHTNING)!=0 && webChargeUntil.getOrDefault(victim,0L)<field.end) {
            webChargeUntil.put(victim,field.end);
            if(!charged.containsKey(victim)) charge(field.owner,victim);
        }
        return false;
    }
    public static boolean flame(Level l,BlockPos pos,Entity e) {
        if(!(l instanceof ServerLevel world) || !(e instanceof LivingEntity victim)) return false;
        var field=cells.get(new Cell(world,pos));
        if(field==null || (field.mask&FIRE)==0) return false;
        if(valid(field.owner,victim)) ignite(field.owner,victim,100);
        return true;
    }
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST) static void broken(BlockEvent.BreakEvent event) {
        if(event!=checking && event.getLevel() instanceof ServerLevel w && !event.isCanceled()) {
            HighwoodTerrain.forget(w,event.getPos());
            dropCell(new Cell(w,event.getPos()));
        }
    }
    @SubscribeEvent(priority=net.neoforged.bus.api.EventPriority.LOWEST) static void replaced(BlockEvent.EntityPlaceEvent event) {
        if(event.getLevel() instanceof ServerLevel w && !event.isCanceled()) {
            HighwoodTerrain.forget(w,event.getPos());
            dropCell(new Cell(w,event.getPos()));
        }
    }
    @SubscribeEvent static void lightning(EntityStruckByLightningEvent event) {
        var bolt=event.getLightning();
        if(!bolt.getTags().contains("highwood_bolt") || bolt.getCause()==null) return;
        var p=bolt.getCause();
        if(!(event.getEntity() instanceof LivingEntity e) || !valid(p,e)) event.setCanceled(true);
        else { struck.put(e,new Field(p,p.level().getGameTime(),LIGHTNING,false)); ignite(p,e,100); }
    }
    @SubscribeEvent static void damage(LivingIncomingDamageEvent event) {
        if(event.getEntity().level().isClientSide()) return;
        var multiplier=attributed.get(event.getSource());
        if(multiplier!=null && multiplier!=1) event.setAmount(event.getAmount()*multiplier);
    }
    public static DamageSource attribute(LivingEntity e,DamageSource source) {
        if(e.level().isClientSide() || source.getEntity() instanceof ServerPlayer) return source;
        Field f=null;
        String key="";
        if(source.is(DamageTypes.ON_FIRE)) { f=burning.get(e); key="burn"; }
        if(source.is(DamageTypes.FREEZE)) { f=frozen.get(e); key="ice"; }
        if(source.is(DamageTypes.FALL)) { f=launched.remove(e); key="wind"; }
        if(source.is(DamageTypes.LIGHTNING_BOLT)) {
            f=struck.remove(e); key="lightning";
            if(f!=null && steamUntil.getOrDefault(e,0L)>e.level().getGameTime()) e.clearFire();
        }
        if(f==null || f.end<e.level().getGameTime() || !valid(f.owner,e)) return source;
        var tagged=StyleDeathMessage.source(new DamageSource(source.typeHolder(),source.getDirectEntity(),f.owner,
                source.sourcePositionRaw()),"highwood_"+key);
        attributed.put(tagged,key.equals("wind") && f.full?1.75f:1f);
        return tagged;
    }
    private static void slow(LivingEntity e,int duration) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,duration,2));
    }
    private static void charge(ServerPlayer p,LivingEntity e) {
        charged.put(e,new Field(p,p.level().getGameTime()+100,LIGHTNING,true));
    }
    private static void chain(ServerPlayer p,Vec3 origin,List<LivingEntity> seeds) {
        Set<LivingEntity> visited=new HashSet<>();
        Deque<LivingEntity> pending=new ArrayDeque<>();
        for(var e:seeds) if(visited.add(e)) {
            charge(p,e); pending.add(e);
            fx(p,Effect.ARC,origin,e.getEyePosition(),LIGHTNING,8);
        }
        while(!pending.isEmpty()) {
            var e=pending.remove();
            Vec3 a=e.getEyePosition();
            var next=near(p,a,5,false);
            next.sort(Comparator.comparing(t->!launched.containsKey(t)));
            for(var t:next) if(!visited.contains(t) && e.distanceToSqr(t)<=25 && clear(p,a,t.getEyePosition())) {
                visited.add(t); pending.add(t); charge(p,t);
                fx(p,Effect.ARC,a,t.getEyePosition(),LIGHTNING,8);
            }
        }
    }
    private static void bolt(ServerPlayer p,Vec3 at,boolean ignite) {
        if(!HighwoodFlight.loaded(p.level(),at)) return;
        var bolt=EntityType.LIGHTNING_BOLT.create(p.level());
        bolt.addTag("highwood_bolt");
        bolt.setCause(p);
        bolt.moveTo(at);
        p.level().addFreshEntity(bolt);
        if(ignite) place(p,surface(p,at),FIRE,false,p.level().getGameTime()+200);
    }

    static void impact(ServerPlayer p,Vec3 point,LivingEntity contact,int mask,boolean full,Vec3 incoming) {
        Vec3 at=point.subtract(incoming.normalize().scale(.03));
        var l=p.serverLevel();
        long now=l.getGameTime();
        fx(p,Effect.IMPACT,at,incoming.normalize(),mask|(full?64:0),full?38:24);
        int context=mask;
        if(contact!=null) {
            if(contact.isOnFire()) context|=FIRE;
            if(frozen.containsKey(contact) || contact.getTicksFrozen()>0) context|=ICE;
            if(launched.containsKey(contact)) context|=WIND;
            if(charged.containsKey(contact)) context|=LIGHTNING;
        }
        long webEnd=now+600;
        List<Cell> local=new ArrayList<>();
        for(var entry:cells.entrySet()) {
            var cell=entry.getKey();
            if(cell.world!=l || !cell.pos.closerToCenterThan(at,3) || !l.hasChunkAt(cell.pos)) continue;
            // Another effect or world edit can remove a cell before the level tick.
            var field=entry.getValue();
            var current=l.getBlockState(cell.pos);
            if(now>=field.end || ((field.mask&WEB)!=0 ? !current.is(Blocks.COBWEB) : !current.is(BlockTags.FIRE))) continue;
            local.add(cell);
            context|=field.mask;
            if((field.mask&WEB)!=0) webEnd=Math.min(webEnd,field.end);
        }
        boolean fire=(context&FIRE)!=0, ice=(context&ICE)!=0, wind=(context&WIND)!=0,
                electric=(context&LIGHTNING)!=0, blast=(mask&BLAST)!=0, web=(context&WEB)!=0;
        boolean gust=(mask&WIND)!=0, cold=(mask&ICE)!=0, hot=(mask&FIRE)!=0;
        double radius=(full?7:4)+(fire?1.5:0);
        Vec3 direction=incoming.multiply(1,0,1).normalize();
        if(direction.lengthSqr()<.01) direction=Vec3.directionFromRotation(0,p.getYRot());
        Set<LivingEntity> shocks=new HashSet<>();
        var caught=near(p,at,3,false);
        var targets=near(p,at,Math.max(8,2*radius),true);
        if(contact!=null && valid(p,contact) && !targets.contains(contact)) targets.add(contact);
        if(cold || hot && ice) for(var e:caught) {
            if(e.isOnFire() || hot && (e==contact || frozen.containsKey(e))) shocks.add(e);
            e.clearFire(); burning.remove(e);
        }
        if(cold) for(var pos:BlockPos.betweenClosed(BlockPos.containing(at).offset(-3,-3,-3),BlockPos.containing(at).offset(3,3,3)))
            if(pos.closerToCenterThan(at,3) && l.hasChunkAt(pos) && l.getBlockState(pos).is(BlockTags.FIRE)) remove(p,pos.immutable());
        if(cold && contact!=null) freeze(p,contact,full?400:200);
        for(var e:shocks) {
            steamUntil.put(e,now+20);
            fx(p,Effect.IMPACT,e.getBoundingBox().getCenter(),Vec3.ZERO,128,17);
            hurt(p,e,6,"steam",true);
            particles(p,e.getEyePosition(),ParticleTypes.CLOUD,22,.48);
        }
        if(gust) fx(p,Effect.GUST,at,at.add(direction.scale(8)),context,18);
        if(blast) {
            particles(p,at,ParticleTypes.EXPLOSION_EMITTER,1,0);
            l.playSound(null,BlockPos.containing(at),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.PLAYERS,2,.9f);
            int r=(int)Math.ceil(radius);
            for(var b:BlockPos.betweenClosed(BlockPos.containing(at).offset(-r,-r,-r),BlockPos.containing(at).offset(r,r,r))) {
                if(!b.closerToCenterThan(at,radius*.74) || !l.hasChunkAt(b)) continue;
                var state=l.getBlockState(b);
                if(state.getBlock().getExplosionResistance()>=(full?18:6) || !remove(p,b.immutable())) continue;
                if(full) fx(p,Effect.DEBRIS,b.getCenter(),b.getCenter().add(b.getCenter().subtract(at).normalize().scale(5)).add(0,1,0),Block.getId(state),22);
            }
        }
        for(var e:targets) {
            double d=e.getBoundingBox().getCenter().distanceTo(at);
            boolean push=gust && d<=8, explode=blast && d<radius*2;
            if(explode) {
                double exposure=1-d/(radius*2);
                hurt(p,e,(float)((exposure*exposure+exposure)*7*radius+1),"blast",true);
                if(ice) { slow(e,50); particles(p,e.position(),ParticleTypes.SNOWFLAKE,18,.6); }
            }
            if((hot && e==contact || fire && (push || explode)) && !(ice && d<=3.5) && !shocks.contains(e)) ignite(p,e,full?400:200);
            if(push || explode) {
                Vec3 outward=e.position().subtract(at).multiply(1,0,1).normalize();
                Vec3 impulse=outward.scale((full?1.3:.75)*(explode?1.25:1)).add(direction.scale(wind?.42:0));
                e.setDeltaMovement(impulse.add(0,push?(full?1.5:1.19):full?.9:.55,0)); e.hurtMarked=true;
                if(push) {
                    launched.put(e,new Field(p,now+160,WIND,full));
                    if(frozen.containsKey(e) || e.getTicksFrozen()>0) freeze(p,e,(int)Math.max(0,frozen.getOrDefault(e,new Field(p,now,ICE,full)).end-now)+200);
                }
            }
        }
        if(cold && full) for(int tick=0;tick<160;tick+=30) later(p,tick,()->{
            for(var e:near(p,at,6,true)) {
                Vec3 spot=e.position();
                fx(p,Effect.ICE,spot.add(0,-3.25,0),spot,0,20);
                later(p,14,()->{
                    for(var victim:near(p,spot,1.5,true)) {
                        hurt(p,victim,6,"ice",true); slow(victim,65); freeze(p,victim,400);
                    }
                    particles(p,spot,ParticleTypes.SNOWFLAKE,28,.75);
                });
            }
        });
        if((mask&LIGHTNING)!=0) {
            bolt(p,at,!ice);
            if(full) for(int i=0;i<6;i++) {
                double angle=i*Math.PI/3;
                Vec3 site=at.add(Math.cos(angle)*5,0,Math.sin(angle)*5);
                later(p,3+i*3,()->bolt(p,site,true));
            }
            if(full) for(var e:near(p,at,6,true)) SantoryuSkills.stunWithMomentum(e,30);
        }
        if(electric && (full || web || blast)) chain(p,at,near(p,at,blast?radius*2:full?6:3,true));
        if(electric && (ice || fire)) {
            particles(p,at,ParticleTypes.ELECTRIC_SPARK,28,.8);
            particles(p,at,ice?ParticleTypes.SNOWFLAKE:ParticleTypes.FLAME,18,.6);
            l.playSound(null,BlockPos.containing(at),SoundEvents.TRIDENT_THUNDER.value(),SoundSource.PLAYERS,.45f,1.65f);
        }
        for(var cell:local) {
            var old=cells.get(cell);
            if(old==null || (old.mask&WEB)==0) continue;
            if(hot && clear(p,at,cell.pos.getCenter()) && remove(p,cell.pos)) particles(p,cell.pos.getCenter(),ParticleTypes.SMOKE,8,.25);
            else cells.put(cell,new Field(old.owner,old.end,old.mask|(context&(ICE|LIGHTNING)),old.full));
        }
        if(fire && (hot || gust || blast || electric)) {
            int r=blast?(int)radius:full?5:1;
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++) {
                if(x*x+z*z>r*r || ice && x*x+z*z<=9) continue;
                place(p,surface(p,at.add(x,0,z)),FIRE,full,now+(full?400:200));
            }
        }
        if(web && ((mask&WEB)!=0 || blast || gust)) {
            int r=blast?(int)radius:full?3:1;
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++) {
                if(x*x+z*z>r*r || blast && (x*x+z*z<r*r*.45 || (x+z)%2!=0)) continue;
                var b=surface(p,at.add(x,0,z));
                if(fire && clear(p,at,b.getCenter())) { particles(p,b.getCenter(),ParticleTypes.SMOKE,5,.15); continue; }
                place(p,b,WEB|(context&(ICE|LIGHTNING)),full,webEnd);
            }
            if(full && (mask&WEB)!=0) for(int i=0;i<8;i++) {
                var spider=EntityType.CAVE_SPIDER.create(l);
                spider.setNoAi(true); spider.addTag("highwood_spider");
                spider.moveTo(at.add(Math.cos(i*.785)*2,.25,Math.sin(i*.785)*2));
                if(l.addFreshEntity(spider)) spiders.put(spider,new Spider(p,now+200));
            }
        }
        if(gust) for(int n=1;n<=8;n++) {
            Vec3 pointAlong=at.add(direction.scale(n));
            particles(p,pointAlong,ice?ParticleTypes.SNOWFLAKE:electric?ParticleTypes.ELECTRIC_SPARK:ParticleTypes.CLOUD,5,.32);
            if(fire && (!ice || n>3)) {
                particles(p,pointAlong.add(0,.28,0),ParticleTypes.SMALL_FLAME,4,.24);
                place(p,surface(p,pointAlong),FIRE,full,now+(full?400:200));
            }
            if(web) place(p,surface(p,pointAlong.add(direction.z,0,-direction.x)),WEB|(context&(ICE|LIGHTNING)),full,webEnd);
        }
    }

    @SubscribeEvent static void tick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel l)) return;
        long now=l.getGameTime();
        var due=queue.stream().filter(j->j.world==l && j.at<=now).toList();
        queue.removeAll(due);
        for(var job:due) job.action.run();
        for(var map:List.of(burning,frozen,charged,launched)) for(var e:List.copyOf(map.keySet())) {
            var f=map.get(e);
            if(f==null || e.level()!=l) continue;
            if(!e.isAlive() || f.owner.level()!=l || f.owner.isRemoved() || now>f.end ||
                    map==burning && !e.isOnFire() || map==launched && (e.isInWater() || e.isFallFlying() || e.isPassenger() || e.onGround() && f.end-now<157)) {
                map.remove(e);
                if(map==frozen && !e.isInPowderSnow) e.setTicksFrozen(0);
                continue;
            }
            if(map==frozen) e.setTicksFrozen(e.getTicksRequiredToFreeze()+2);
            if(map==charged && (f.end-now)%20==0 && now>f.end-100) {
                particles(f.owner,e.getEyePosition(),ParticleTypes.ELECTRIC_SPARK,8,.28);
                hurt(f.owner,e,2,"shock",true);
            }
        }
        steamUntil.entrySet().removeIf(entry->entry.getKey().level()==l && now>=entry.getValue());
        HighwoodTerrain.expire(l,now);
        Set<LivingEntity> smoked=new HashSet<>();
        for(var cell:List.copyOf(cells.keySet())) {
            if(cell.world!=l || !l.hasChunkAt(cell.pos)) continue;
            var f=cells.get(cell);
            if(f==null) continue;
            boolean web=(f.mask&WEB)!=0;
            var state=l.getBlockState(cell.pos);
            if(!(web?state.is(Blocks.COBWEB):state.is(BlockTags.FIRE))) { dropCell(cell); continue; }
            if(now>=f.end) { dropCell(cell); continue; }
            if(web && (cell.pos.hashCode()+now)%15==0) syncWeb(cell,f,(int)Math.min(25,f.end-now));
            if(!web && f.owner.level()==l && !f.owner.isRemoved()) {
                Vec3 center=cell.pos.getCenter();
                // Use an even spatial sample. Overlapping fires share the same smoke column.
                boolean column=!f.full || Math.floorMod(cell.pos.getX()+cell.pos.getZ()*3,5)==0;
                boolean puff=column && Math.floorMod(now+cell.pos.hashCode(),f.full?32:12)==0;
                if(puff) particles(f.owner,center,ParticleTypes.CAMPFIRE_COSY_SMOKE,1,.22);
                if(f.full) {
                    if(puff) particles(f.owner,center.add(0,1,0),ParticleTypes.LARGE_SMOKE,1,.42);
                    if(now%20==0 && column) for(var e:near(f.owner,center.add(0,1,0),2.5,true))
                        if(smoked.add(e)) hurt(f.owner,e,2,"smoke",true);
                }
            }
        }
        for(var mob:List.copyOf(spiders.keySet())) {
            if(mob.level()!=l) continue;
            var s=spiders.get(mob);
            if(now>=s.end || !mob.isAlive() || s.owner.level()!=l || s.owner.isRemoved()) {
                mob.discard(); spiders.remove(mob); continue;
            }
            var target=near(s.owner,mob.position(),8,true).stream().filter(t->{
                var cell=cells.get(new Cell(l,t.blockPosition()));
                return cell!=null && (cell.mask&WEB)!=0;
            }).min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            // NoAI prevents vanilla attacks against allies. Move through real terrain
            // explicitly, including when the summon has no eligible victim.
            Vec3 toward=target==null?Vec3.ZERO:target.position().subtract(mob.position()).multiply(1,0,1);
            Vec3 step=toward.length()>.85?toward.normalize().scale(.24):Vec3.ZERO;
            double dy=mob.horizontalCollision && mob.onGround()?.38:Math.max(-.8,mob.getDeltaMovement().y-.08);
            mob.move(net.minecraft.world.entity.MoverType.SELF,step.add(0,dy,0));
            mob.setDeltaMovement(0,mob.onGround()?0:dy,0);
            if(target!=null) {
                mob.setYRot((float)Math.toDegrees(Math.atan2(-toward.x,toward.z)));
                mob.setYHeadRot(mob.getYRot());
                if(now%20==0 && mob.distanceToSqr(target)<2.25) hurt(s.owner,target,3,"spider",true);
            }
        }
    }
    @SubscribeEvent static void loaded(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if(event.loadedFromDisk() && event.getEntity() instanceof CaveSpider mob &&
                mob.getTags().contains("highwood_spider") && !event.getLevel().isClientSide()) event.setCanceled(true);
    }
    @SubscribeEvent static void unload(net.neoforged.neoforge.event.level.LevelEvent.Unload event) {
        if(!(event.getLevel() instanceof ServerLevel l)) return;
        cells.keySet().removeIf(c->c.world==l);
        queue.removeIf(j->j.world==l);
        for(var map:List.of(burning,frozen,charged,launched)) map.keySet().removeIf(e->e.level()==l);
        spiders.keySet().removeIf(e->e.level()==l);
        steamUntil.keySet().removeIf(e->e.level()==l);
        struck.keySet().removeIf(e->e.level()==l);
        webChargeUntil.keySet().removeIf(e->e.level()==l);
    }
}
