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

final class Form15 extends AtlasSkills {
    Form15(School s) { super(s); }
    long grip;
    int gate;
    @Override void jump(ServerPlayer p) { propel(p,forward(p).scale(.86).add(side(p).scale(.25))); brace(p,6); }
    @Override void counter(ServerPlayer p,LivingEntity e) {
        grip=p.level().getGameTime()+50;
        if(action==7 && (gate==1 && e.getY()>=p.getY() || gate==2 && e.getY()<=p.getY() || gate==3 && e.distanceTo(p)>4)) {
            taps=Math.min(3,taps+1);
            trace(p,pos(e),chest(p));
        }
    }
    @Override void order(ServerPlayer p,int key) { gate=key; brace(p,12); }
    @Override void prepare(ServerPlayer p,int t) { super.prepare(p,t);
        if(action==2 && t<14 && !caughtArrow) for(var arrow:arrows(p,chest(p),2.1)) {
            if(arrow.getDeltaMovement().dot(forward(p))>=0) continue;
            trace(p,arrow.position(),chest(p));
            arrow.discard(); caughtArrow=true; grip=p.level().getGameTime()+50; break;
        }
        if(action==7 && t==0) gate=0;
         if(action==2 && t==1) brace(p,15); }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==10 && caughtArrow) {
            caughtArrow=false;
            cut(p,a,point(p,16),.32,d*1.45);
            trace(p,a,point(p,16));
        }
        if(action==2) return;
        if(action==6) {
            zone(p,a,5,55);
            guarded.clear(); ward=p.level().getGameTime()+60;
            p.level().players().stream().filter(e->e!=p && p.isAlliedTo(e) && e.distanceTo(p)<5 && Bodies.sees(p,e))
                    .limit(2).forEach(e->{guarded.add(e.getUUID());trace(p,a,pos(e));});
            if(guarded.isEmpty()) guarded.add(p.getUUID());
            return;
        }
        if(action==7) { for(var e:burst(p,a,5,d*(.48+.17*taps))) gather(e,a); return; }
        boolean caught=grip>p.level().getGameTime();
        if(action==5 && caught) d*=1.28;
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==1 && caught) stun(p,e,14,false);
            if(action==3) shove(e,side(p).scale(caught?1.2:.68).add(0,.25,0));
            if(action==5) gather(e,a);
        }
        if(action==1 || action==5) grip=0;
    }
    final Set<UUID> guarded=new HashSet<>();
    long ward;
    boolean caughtArrow;
    @Override boolean intercept(ServerPlayer owner,LivingEntity victim) {
        if(owner.level().getGameTime()>=ward || victim.distanceTo(owner)>6 || owner!=victim && !Bodies.sees(owner,victim) || !guarded.remove(victim.getUUID())) return false;
        trace(owner,chest(owner),pos(victim));
        grip=owner.level().getGameTime()+50;
        return true;
    }
    @Override int gauge() { return taps; }
}
