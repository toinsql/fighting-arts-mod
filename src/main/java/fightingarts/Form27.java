package fightingarts;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Atlas.*;

final class Form27 extends AtlasSkills {
    Form27(School s) { super(s); }
    final Map<LivingEntity,Vec3> echoes=new HashMap<>();
    long expires;
    LivingEntity toll;
    final Set<UUID> recovered=new HashSet<>();
    Vec3 rescue;
    long rescueUntil;
    @Override boolean intercept(ServerPlayer owner,LivingEntity victim) {
        if(rescue==null || owner.level().getGameTime()>=rescueUntil || pos(victim).distanceTo(rescue)>3 ||
                !visible(owner,rescue,16)) return false;
        sign(owner,69,10,rescue,forward(owner)); rescue=null; return true;
    }
    @Override void jump(ServerPlayer p) { Vec3 to=echoes.values().stream().findFirst().orElse(point(p,4)); propel(p,to.subtract(chest(p)).normalize().scale(1.25).add(0,.21,0)); }
    @Override void passive(ServerPlayer p,long now) {
        if(now>=expires) echoes.clear();
        if(rescue!=null && now<rescueUntil && now%6==0) sign(p,51,7,rescue,forward(p));
        if(action==7) echoes.entrySet().removeIf(entry->{
            if(pos(entry.getKey()).distanceTo(entry.getValue())>.78) return false;
            recovered.add(entry.getKey().getUUID()); return true;
        });
        echoes.keySet().removeIf(e->!valid(p,e) || e.distanceTo(p)>16);
        if(toll!=null && echoes.containsKey(toll) && pos(toll).distanceTo(echoes.get(toll))>6 && Bodies.sees(p,toll)) {
            slow(toll,34,2); trace(p,pos(toll),echoes.get(toll)); toll=null;
        }
        if(now%7==0) echoes.forEach((e,v)->sign(p,52,8,v,pos(e)));
    }
    @Override void command(ServerPlayer p,int t) {
        if(!echoes.isEmpty()) {
            var it=echoes.keySet().iterator(); it.next(); it.remove();
            for(var e:p.level().players()) if(e==p || p.isAlliedTo(e) && e.distanceTo(p)<5) e.heal(2);
        }
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==7 && t==0) recovered.clear();
        if(action==7 && t%6==0) {
            center=point(p,6); sign(p,51,7,center,forward(p));
            for(var e:around(p,center,2.6)) if(echoes.size()<5 && !recovered.contains(e.getUUID()) && Bodies.sees(p,e)) echoes.putIfAbsent(e,center);
            expires=p.level().getGameTime()+120;
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7 || action==6) {
            for(var entry:echoes.entrySet()) cut(p,entry.getValue().add(0,.6,0),pos(entry.getKey()),.9,d);
            if(action==7) { zone(p,center,2,13); echoes.clear(); }
            return;
        }
        if(action==5) {
            if(!echoes.isEmpty()) {
                var it=echoes.values().iterator(); rescue=it.next(); it.remove();
                rescueUntil=p.level().getGameTime()+100;
            }
            return;
        }
        if(action==3) { echoes.replaceAll((e,v)->clip(p,v,v.add(forward(p).scale(5))).getLocation()); return; }
        for(var e:cut(p,a,b,note.width(),d)) {
            if((action==1 || action==10 && combo==3) && echoes.size()<5) { echoes.put(e,pos(e)); expires=p.level().getGameTime()+100; }
            if(action==2) toll=e;
        }
    }
    @Override int gauge() { return echoes.size(); }
}
