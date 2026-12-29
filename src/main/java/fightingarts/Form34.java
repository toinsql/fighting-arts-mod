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

final class Form34 extends AtlasSkills {
    Form34(School s) { super(s); }
    int part,heat;
    Vec3 direction;
    @Override void special(ServerPlayer p) { part=(part+1)%3; zone(p,chest(p),1+part*.42,9); }
    @Override void jump(ServerPlayer p) { propel(p,(direction==null?forward(p):direction).scale(1.13).add(0,part==0?.47:.1,0)); }
    @Override void command(ServerPlayer p,int t) { special(p); }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(anchor!=null && now%5==0 && visible(p,anchor,12)) {
            trace(p,anchor,anchor.add(direction.scale(2)));
            for(var e:around(p,anchor,1.24)) {
                if(part==0) shove(e,new Vec3(0,.86,0));
                if(part==1) slow(e,20,2);
                if(part==2) shove(e,direction.scale(.82));
            }
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==10 && ++heat>=3) {
            heat=0;
            if(belt.size()>=(awake?3:2)) belt.removeFirst();
            belt.add(part);
            sign(p,86,11,a.add(forward(p).scale(2)),new Vec3(part,0,p.getYRot()));
            special(p);
        }
        if(action==1 && anchor!=null) direction=forward(p);
        if(action==2 || action==6) { direction=forward(p); place(p,b,action==6?160:80); return; }
        if(action==3) { heat=0; meter=1; zone(p,a,3,14); return; }
        if(action==5 && anchor!=null) { cut(p,anchor,a,1,d); anchor=null; return; }
        if(action==7) {
            if((assembled&2)!=0) buff(p,MobEffects.DAMAGE_RESISTANCE,65,1);
            if((assembled&1)!=0 && part!=0) propel(p,new Vec3(0,.68,0));
            if((assembled&4)!=0) d*=1.12;
            if(part==0) {
                for(net.minecraft.world.entity.player.Player ally:p.level().players()) if(ally==p || p.isAlliedTo(ally) && ally.isShiftKeyDown() && ally.distanceTo(p)<3) {
                    if(ally instanceof ServerPlayer rider) {
                        propel(rider,forward(p).scale(1.55).add(0,1,0));
                        buff(rider,MobEffects.SLOW_FALLING,40,0);
                    }
                }
                burst(p,center,4,d);
            }
            if(part==1) { propel(p,forward(p).scale(1.44)); for(var e:cut(p,a,b,2,d)) shove(e,forward(p).scale(1.3)); }
            if(part==2) cut(p,visible(p,anchor,10)?anchor:a,point(p,14),1.25,d);
            return;
        }
        if(meter==1) { d*=1.35; meter=0; }
        cut(p,a,b,note.width(),d);
    }
    final List<Integer> belt=new ArrayList<>();
    int assembled;
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==7) {
            if(t==0) { assembled=0; for(int piece:belt) assembled|=1<<piece; belt.clear(); }
            if(t%4==0) sign(p,86,5,center,new Vec3(part,assembled,p.getYRot()));
        }
    }
    @Override boolean intercept(ServerPlayer owner,LivingEntity victim) {
        if(part!=1 || anchor==null || owner.level().getGameTime()>=expiry || anchor.distanceTo(pos(victim))>2.4) return false;
        trace(owner,anchor,pos(victim)); anchor=null; return true;
    }
    @Override int gauge() { return part+1; }
}
