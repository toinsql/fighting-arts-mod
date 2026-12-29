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

final class Form40 extends AtlasSkills {
    Form40(School s) { super(s); }
    final List<Vec3> path=new ArrayList<>();
    Vec3 disc;
    LivingEntity satellite;
    long orbitUntil;
    double radius=3;
    int plane;
    boolean aligned;
    @Override void special(ServerPlayer p) { plane=(plane+1)%3; }
    @Override void jump(ServerPlayer p) {
        Vec3 c=visible(p,disc,9)?disc:point(p,5);
        propel(p,c.subtract(chest(p)).normalize().scale(1.15).add(side(p).scale(.28)).add(0,.3,0));
    }
    @Override void passive(ServerPlayer p,long now) {
        if(now>orbitUntil) { satellite=null; disc=null; }
        if(action!=7 && now>orbitUntil) return;
        if(now%2!=0) return;
        radius=Math.clamp(radius+(held?.37:-.24),2,8);
        Vec3 c=action==7?center:valid(p,satellite) && satellite.distanceTo(p)<12?pos(satellite):chest(p);
        double angle=now*.24;
        Vec3 aim=c.add(Math.cos(angle)*radius,Math.sin(angle)*plane*.36*radius,Math.sin(angle)*radius);
        if(!visible(p,c,14)) return;
        Vec3 next=clip(p,c,aim).getLocation();
        if(disc!=null) sign(p,52,4,disc,next);
        disc=next;
        if(path.size()==30) path.removeFirst();
        path.add(disc);
    }
    @Override void command(ServerPlayer p,int t) {
        if(taps++<2) { locked=p.getLookAngle(); plane=(plane+1)%3; }
        aligned=Math.abs(t%24-12)<=4;
        if(aligned) trace(p,center,point(p,14));
    }
    @Override void prepare(ServerPlayer p,int t) { super.prepare(p,t); if(action==7 && t==0) aligned=false; }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            if(aligned) cut(p,center,clip(p,center,center.add(locked.scale(16))).getLocation(),2,d);
            else { brace(p,12); burst(p,center,radius,d*.59); }
            return;
        }
        if(action==6 && path.size()>1) {
            for(int i=path.size()-1;i>0;i--) cut(p,path.get(i),path.get(i-1),.87,d);
            path.clear(); return;
        }
        if(action==5) { plane=2; brace(p,16); }
        if(action==1 && disc!=null) { b=a; a=disc; radius=2; }
        if(action==2) satellite=first(p,9);
        if(action==3 && disc!=null) { a=disc; b=clip(p,a,a.add(side(p).scale(10))).getLocation(); }
        if(action==10) {
            radius=Math.clamp(2+charge*.29,2,8);
            b=point(p,radius);
            if(visible(p,disc,10)) a=disc;
        }
        orbitUntil=p.level().getGameTime()+60;
        cut(p,a,b,note.width(),d);
    }
    @Override int gauge() { return plane+1; }
}
