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

final class Form21 extends AtlasSkills {
    Form21(School s) { super(s); }
    final List<Integer> orders=new ArrayList<>();
    int lastOrder=1;
    @Override void jump(ServerPlayer p) { propel(p,forward(p).scale(1.34).add(0,.29,0)); }
    @Override void travel(ServerPlayer p,int age,double power) {
        if(action==4 && age<25) { p.fallDistance=0; if(age%3==0) propel(p,forward(p).scale(.76).add(0,.12,0)); }
        else super.travel(p,age,power);
    }
    @Override int flight() { return 31; }
    @Override void stage(ServerPlayer p,int ticks) { super.stage(p,ticks); orders.clear(); if(visible(p,anchor,12)) center=anchor; }
    @Override void order(ServerPlayer p,int key) {
        if(orders.size()<3) { orders.add(key); sign(p,52,17,center,center.add(side(p).scale(key*2))); }
    }
    @Override void command(ServerPlayer p,int t) { center=point(p,8); zone(p,center,3,12); }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==10 && !frozen) lastOrder=p.getDeltaMovement().dot(forward(p))<-.04?3:p.getDeltaMovement().horizontalDistance()>.05?2:1;
        if(action==10 && !frozen) {
            if(history.size()==2) history.removeFirst();
            history.add(lastOrder);
        }
        if(action==1) place(p,b.lerp(a,.01),180);
        if(action==2 || action==7 || action==5 || action==6) {
            Vec3 spot=action==7?center:visible(p,anchor,12)?anchor:b;
            var ranks=action==7 && !orders.isEmpty()?orders:action==2 && awake && !history.isEmpty()?history:List.of(action==5?3:action==6?1:lastOrder);
            for(int rank:ranks) sign(p,79,14,spot,new Vec3(rank,0,p.getYRot()));
            for(int rank:ranks) for(int i=-1;i<=1;i++) {
                Vec3 loc=spot.add(side(p).scale(i*1.6));
                if(rank==3) { trace(p,loc.add(0,8,0),loc); burst(p,loc,1.8,d); }
                else for(var e:cut(p,loc.subtract(forward(p).scale(4)),loc.add(forward(p).scale(3)),1,d)) shove(e,forward(p).scale(rank==1?.76:-.57));
            }
            return;
        }
        for(var e:cut(p,a,b,note.width(),d)) if(action==3) shove(e,side(p).scale(pos(e).subtract(a).dot(side(p))>0?.82:-.82));
    }
    final List<Integer> history=new ArrayList<>();
    boolean frozen;
    @Override void special(ServerPlayer p) { frozen=!frozen; zone(p,chest(p),frozen?1:2,9); }
    @Override void prepare(ServerPlayer p,int age) {
        super.prepare(p,age);
        if(action==7 && age%5==0) for(int i=0;i<orders.size();i++) {
            Vec3 foot=center.add(locked.scale(i*2-2));
            sign(p,79,6,foot,new Vec3(orders.get(i),0,p.getYRot()));
        }
    }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(anchor!=null && now%6==0) sign(p,80,7,anchor,side(p));
    }
    @Override int gauge() { return lastOrder; }
}
