package fightingarts;

import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Highwood.*;

final class HighwoodSkills {
    private static final String CLOCK="fa_highwood_ready";
    private static final Map<ServerPlayer,State> players=new WeakHashMap<>();
    static final class State {
        long[] ready;
        int action, order, length;
        boolean fan, bounce, held, nocked=true;
        long start, mark, grabStart, focusEnd;
        boolean focusSpent;
        int grabTicks;
        void retrieve(long now,int duration) { grabStart=now; grabTicks=duration; }
        Rain rain;

        State(ServerPlayer p) {
            ready=Arrays.copyOf(p.getPersistentData().getLongArray(CLOCK),14);
            length=Math.clamp(p.getPersistentData().getInt("fa_highwood_rope"),0,50);
        }
        void pose(int id,long now) { action=id; start=now; focusEnd=0; }
        Status view(ServerPlayer p) {
            return new Status(p.getUUID(),action,start,HighwoodQuiver.count(StyleWeapons.of(p).getItem(1)),
                    nocked,fan,bounce,order,mark,length,ready.clone(),grabStart,grabTicks,focusEnd);
        }
    }
    static State state(ServerPlayer p) { return players.computeIfAbsent(p,State::new); }
    static void sync(ServerPlayer p) {
        State s=state(p);
        p.getPersistentData().putLongArray(CLOCK,s.ready);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p,s.view(p));
    }
    static void track(ServerPlayer p,ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher,state(p).view(p)); }
    static void reset(ServerPlayer p) {
        leave(p);
        p.getPersistentData().remove(CLOCK);
        if(StyleWeapons.of(p).highwood()) sync(p);
    }
    static void leave(ServerPlayer p) {
        var s=players.remove(p);
        if(s==null) return;
        long now=p.level().getGameTime();
        if(s.action==7) s.ready[7]=now+600;
        if(s.rain!=null) s.ready[5]=now+600;
        if(s.mark>now) s.ready[6]=now+1200;
        p.getPersistentData().putLongArray(CLOCK,s.ready);
    }
    static boolean busy(ServerPlayer p) {
        var s=players.get(p);
        return s!=null && (s.action==7 || s.action==5);
    }
    private static boolean allowed(ServerPlayer p) {
        return StyleService.canActIgnoringDash(p,StyleId.HIGHWOOD) && !StyleDefense.guarding(p)
                && !StyleDefense.disarmed(p) && !CombatConsumables.using(p) && !SantoryuSkills.stunned(p);
    }
    static void cancel(ServerPlayer p) {
        var s=players.get(p);
        if(s==null || busy(p)) return;
        s.held=false;
        if(s.action==DRAW || s.action==FETCH || s.grabTicks>0) {
            s.grabTicks=0;
            s.pose(0,p.level().getGameTime());
            sync(p);
        }
    }
    static int toggle(int order,int choice) {
        int result=0,shift=0;
        boolean found=false;
        for(;order>0;order>>=3) {
            int n=order&7;
            if(n==choice) found=true;
            else { result|=n<<shift; shift+=3; }
        }
        return found?result:result|(choice<<shift);
    }

    static void input(ServerPlayer p,int key) {
        if(key>=ATTACH && key<=JUMP_OFF) { HighwoodRopes.input(p,key); return; }
        if(key==CANCEL || !allowed(p)) { cancel(p); return; }
        if(busy(p)) return;
        var mode=StyleService.current(p).mode();
        boolean full=mode==StyleMode.AWAKENED;
        long now=p.level().getGameTime();
        State s=state(p);
        int oldOrder=s.order;
        if(key==DRAW || key==AIM) {
            if(s.action==DRAW || HighwoodQuiver.count(StyleWeapons.of(p).getItem(1))==0) return;
            if(key==DRAW) s.held=true;
            if(!s.nocked && s.action!=FETCH) {
                s.pose(FETCH,now);
                sound(p,CombatSounds.ARROW_TAKE,1);
            } else if(s.nocked && key==DRAW) draw(p,s,now);
        } else if(key==RELEASE) {
            s.held=false;
            if(s.action!=DRAW) return;
            s.grabTicks=0;
            long age=now-s.start;
            if(age<4 || !shoot(p,s,now,age,full)) s.pose(0,now);
        } else if(key>=LENGTH && key<=LENGTH+50) {
            s.length=key-LENGTH;
            p.getPersistentData().putInt("fa_highwood_rope",s.length);
        } else if(key>=ELEMENT && key<=CLEAR && mode.hasSkills()) {
            if(key!=CLEAR && !Mastery.mayUse(p,StyleId.HIGHWOOD,2)) return;
            if(key==CLEAR) s.order=0;
            else if(s.ready[key-ELEMENT+8]<=now) s.order=toggle(s.order,key-ELEMENT+1);
        } else {
            if(!mode.allowsSkill(key) || s.ready[key]>now || CombatDash.moving(p) || !Mastery.mayUse(p,StyleId.HIGHWOOD,key)) return;
            switch(key) {
                case 1 -> s.fan=!s.fan;
                case 3 -> s.bounce=!s.bounce;
                case 4 -> {
                    if(mode==StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p,now) : !SantoryuSkills.spendEnergy(p,15)) return;
                    s.ready[4]=now+20;
                    Mastery.used(p,StyleId.HIGHWOOD,4);
                    HighwoodRopes.launch(p,s.length,full,s.mark>now);
                    sound(p,CombatSounds.ROPE_SHOT,1);
                }
                case 5 -> {
                    if(!SantoryuSkills.spendEnergy(p,75)) return;
                    Mastery.used(p,StyleId.HIGHWOOD,5);
                    s.held=false;
                    s.pose(5,now);
                    sound(p,CombatSounds.GALE_CHARGE,1.3f);
                    s.rain=new Rain(p,s,now+ticks("skill5")+15);
                    s.ready[5]=s.rain.start+240+600;
                    s.order=0; s.bounce=false;
                }
                case 6 -> {
                    if(!SantoryuSkills.spendEnergy(p,100)) return;
                    Mastery.used(p,StyleId.HIGHWOOD,6);
                    s.mark=now+600;
                    s.ready[6]=s.mark+1200;
                    sound(p,CombatSounds.HAWK_MARK,1);
                }
                case 7 -> {
                    if(!SantoryuSkills.spendEnergy(p,125)) return;
                    Mastery.used(p,StyleId.HIGHWOOD,7);
                    s.held=false; s.pose(7,now);
                    s.ready[7]=now+60+600;
                    sound(p,CombatSounds.GALE_CHARGE,1);
                }
                default -> { return; }
            }
        }
        if(key==1 && s.fan || key==3 && s.bounce || key>=4 && key<=7 ||
                key>=ELEMENT && key<CLEAR && s.order!=oldOrder && Integer.bitCount(assignment(s.order,1)[0])>Integer.bitCount(assignment(oldOrder,1)[0])) {
            int duration=key==5?8:key==7?13:12;
            s.retrieve(now,duration);
            if(!s.nocked && s.action!=5 && s.action!=7 && HighwoodQuiver.count(StyleWeapons.of(p).getItem(1))>0)
                s.pose(FETCH,now);
            sound(p,CombatSounds.ARROW_TAKE,1.05f);
        }
        sync(p);
    }
    private static void draw(ServerPlayer p,State s,long now) {
        s.pose(DRAW,now);
        // The caller sends the draw and its movement window together.
        updateFocus(p,s,now);
        sound(p,CombatSounds.BOW_DRAW,1);
    }
    private static boolean shoot(ServerPlayer p,State s,long now,long age,boolean full) {
        int count=s.fan?(full?8:3):1;
        int[] payloads=assignment(s.order,count);
        int cost=cost(payloads,s.bounce);
        if(SantoryuSkills.energy(p)<cost || s.fan && now<s.ready[1] || s.bounce && now<s.ready[3]) return false;
        int used=Arrays.stream(payloads).reduce(0,(a,b)->a|b);
        for(int i=0;i<6;i++) if((used & 1<<i)!=0 && s.ready[8+i]>now) return false;
        var kit=StyleWeapons.of(p);
        var bow=kit.getItem(0);
        var bag=kit.getItem(1);
        var load=HighwoodQuiver.plan(p,bow,bag,count);
        if(load==null) return false;
        var lock=now<s.mark?HighwoodFlight.aim(p):null;
        List<HighwoodFlight> batch=new ArrayList<>();
        for(int i=0;i<count;i++) {
            var path=HighwoodFlight.launch(p,age,i,count,s.bounce?(full?12:3):0,lock);
            var f=new HighwoodFlight(p,path,bow,load.rounds().get(i),payloads[i],full,load.free(),age>=16,
                    s.fan?"fan":s.bounce?"bounce":"basic");
            if(!f.spawn()) {
                batch.forEach(HighwoodFlight::abort);
                return false;
            }
            batch.add(f);
        }
        if(!SantoryuSkills.spendEnergy(p,cost)) {
            batch.forEach(HighwoodFlight::abort);
            return false;
        }
        bag.set(DataComponents.CONTAINER,load.remaining());
        bow.hurtAndBreak(1,p.serverLevel(),p,item -> sound(p,() -> SoundEvents.ITEM_BREAK,1));
        kit.setChanged();
        if(s.fan) Mastery.used(p,StyleId.HIGHWOOD,1);
        if(used!=0) Mastery.used(p,StyleId.HIGHWOOD,2);
        if(s.bounce) Mastery.used(p,StyleId.HIGHWOOD,3);
        if(s.fan) s.ready[1]=now+300;
        if(s.bounce) s.ready[3]=now+160;
        for(int i=0;i<6;i++) if((used & 1<<i)!=0) s.ready[i+8]=now+240;
        sound(p,s.fan?CombatSounds.BOW_FAN:CombatSounds.BOW_SHOT,age>=16?.94f:1.04f);
        s.order=0; s.bounce=s.fan=s.nocked=false;
        s.pose(RELEASE,now);
        return true;
    }
    private static boolean updateFocus(ServerPlayer p,State s,long now) {
        if(p.onGround()) s.focusSpent=false;
        boolean freeFall=s.action==DRAW && airborne(p) && !CombatDash.moving(p) && !HighwoodRopes.riders.containsKey(p);
        if(freeFall && !s.focusSpent) {
            s.focusSpent=true;
            s.focusEnd=now+FOCUS_TICKS;
            return true;
        } else if(s.focusEnd!=0 && (!freeFall || now>=s.focusEnd)) {
            s.focusEnd=0;
            return true;
        }
        return false;
    }
    static void tick(ServerPlayer p,long now) {
        var s=state(p);
        if(now>=s.grabStart+s.grabTicks) s.grabTicks=0;
        if(!allowed(p)) cancel(p);
        if(updateFocus(p,s,now)) sync(p);
        if(s.focusEnd>now) slowDescent(p);
        long age=now-s.start;
        switch(s.action) {
            case FETCH -> {
                if(age>=ticks("flecha")) {
                    s.nocked=HighwoodQuiver.count(StyleWeapons.of(p).getItem(1))>0;
                    if(s.held && s.nocked) draw(p,s,now); else s.pose(0,now);
                    sync(p);
                }
            }
            case RELEASE -> {
                if(age>=ticks("hit_final") && allowed(p)) {
                    boolean loaded=HighwoodQuiver.count(StyleWeapons.of(p).getItem(1))>0;
                    s.pose(loaded?FETCH:0,now);
                    if(loaded) sound(p,CombatSounds.ARROW_TAKE,1);
                    sync(p);
                }
            }
            case 5 -> {
                if(age==17) {
                    upward(p,1);
                    sound(p,CombatSounds.STORM_CALL,1);
                }
                if(age>=ticks("skill5")) { s.pose(0,now); sync(p); }
            }
            case 7 -> {
                if(age>=60) {
                    HighwoodFlight.supreme(p,s.mark>now);
                    s.pose(RELEASE,now);
                    s.nocked=false; s.ready[7]=now+600;
                    sync(p);
                }
            }
        }
        if(s.rain!=null && now>=s.rain.start) {
            if(now>=s.rain.start+240) { s.rain=null; sync(p); }
            else {
                if((now-s.rain.start)%42==0) CombatSounds.play(p,s.rain.center,CombatSounds.ARROW_RAIN,2,1);
                if((now-s.rain.start)%4==0) s.rain.emit(p,s,now);
            }
        }
    }
    static final class Rain {
        final long start;
        final int[] cycle;
        final boolean bounce;
        final LivingEntity target;
        final Vec3 center;
        int index,paid;
        Rain(ServerPlayer p,State s,long start) {
            this.start=start; bounce=s.bounce;
            int count=Integer.bitCount(assignment(s.order,1)[0]);
            cycle=assignment(s.order,Math.max(1,count));
            target=HighwoodFlight.aim(p);
            center=target==null?p.pick(60,1,false).getLocation():target.position();
        }
        void emit(ServerPlayer p,State s,long now) {
            boolean dirty=false;
            for(int i=0;i<RAIN_CLUSTER;i++) {
                double a=p.getRandom().nextDouble()*2*Math.PI,r=15*Math.sqrt(p.getRandom().nextDouble());
                Vec3 at=center.add(r*Math.cos(a),18+i*.26,r*Math.sin(a));
                if(!HighwoodFlight.loaded(p.level(),at)) continue;
                int mask=cycle[index%cycle.length];
                int id=8+Integer.numberOfTrailingZeros(mask);
                boolean canPay=(mask==0 || (paid&mask)!=0 || now>=s.ready[id])
                        && (!bounce || (paid&64)!=0 || now>=s.ready[3])
                        && SantoryuSkills.energy(p)>=(mask==0?0:25)+(bounce?40:0);
                var path=new HighwoodFlight.Path(at,new Vec3(0,-2.7,0),canPay && bounce?12:0,now<s.mark?target:null);
                if(!new HighwoodFlight(p,path,ItemStack.EMPTY,new ItemStack(Items.ARROW),canPay?mask:0,true,true,false,"rain").spawn()) continue;
                index++;
                if(!canPay) continue;
                SantoryuSkills.spendEnergy(p,(mask==0?0:25)+(bounce?40:0));
                if(mask!=0 && (paid&mask)==0) { s.ready[id]=now+240; paid|=mask; dirty=true; }
                if(bounce && (paid&64)==0) { s.ready[3]=now+160; paid|=64; dirty=true; }
            }
            if(dirty) sync(p);
        }
    }

    static void sound(ServerPlayer p, java.util.function.Supplier<SoundEvent> sound,float pitch) {
        CombatSounds.play(p,p.position(),sound,1,pitch);
    }
    static void upward(ServerPlayer p,int n) {
        CombatSounds.play(p,p.position(),n>1?CombatSounds.BOW_FAN:CombatSounds.BOW_SHOT,2,1);
        for(int i=0;i<n;i++) HighwoodFlight.fx(p,Effect.SHOT,p.getEyePosition(),
                p.getEyePosition().add((i-(n-1)*.5)*.7,22,0),0,10);
    }
    static void scene(ServerPlayer p,String phase,long age) {
        if(phase.equals(StyleService.AWAKENING)) {
            if(age==17 || age==52) upward(p,age==17?1:6);
            if(age==87) CombatSounds.play(p,p.position(),CombatSounds.BIRD_HIT,2,1);
            if(age==109) {
                Vec3 front=Vec3.directionFromRotation(0,p.getYRot());
                Vec3 bird=p.position().add(front.scale(2)).add(front.cross(new Vec3(0,1,0)).scale(1.4));
                p.serverLevel().sendParticles(ParticleTypes.POOF,bird.x,bird.y+.22,bird.z,24,.34,.23,.28,.07);
            }
        } else if(age==34) {
            sound(p,CombatSounds.LEAVES,1);
            p.serverLevel().sendParticles(ParticleTypes.CHERRY_LEAVES,p.getX(),p.getY()+1,p.getZ(),32,.8,.7,.8,.03);
        }
    }
}
