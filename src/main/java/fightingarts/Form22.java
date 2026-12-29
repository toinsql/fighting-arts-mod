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

final class Form22 extends AtlasSkills {
    Form22(School s) { super(s); }
    boolean turned;
    double gap;
    @Override void jump(ServerPlayer p) { propel(p,side(p).scale(1.17).add(forward(p).scale(.32)).add(0,.24,0)); }
    @Override void command(ServerPlayer p,int t) { if(!turned) { locked=locked.yRot(1.5708f); turned=true; } }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==7) {
            if(t==0) { turned=false; gap=3; }
            gap=Math.clamp(gap+forward(p).dot(locked.yRot(1.5708f))*.11,1,5);
            if(t%5==0) for(int i:new int[]{-1,1}) {
                Vec3 hinge=center.add(locked.yRot(1.5708f).scale(i*gap));
                sign(p,52,6,hinge,hinge.add(0,4,0));
            }
        }
    }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(now<sequenceUntil && sequence<3 && now%5==0) zone(p,chest(p),2+sequence*2,6);
        if(anchor!=null && !around(p,anchor,1.45).isEmpty()) {
            done.clear();
            for(var e:burst(p,anchor,2,power(p)*2.4)) shove(e,side(p).scale(.85));
            anchor=null;
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            for(var e:cut(p,center.subtract(locked.scale(4)),center.add(locked.scale(4)),gap,d)) gather(e,center);
            return;
        }
        if(action==6) { sequence=0; sequenceUntil=p.level().getGameTime()+65; zone(p,a,2,10); return; }
        if(action==3 || action==5) { place(p,b,action==3?60:80); return; }
        for(var e:cut(p,a,b,note.width(),d)) {
            double dist=e.distanceTo(p);
            int zone=dist<2?1:dist<4?2:3;
            if(action==10) {
                if(zone!=meter) { meter=zone; slow(e,20,1); }
                else meter=0;
            }
            if(action==2) shove(e,side(p).scale(.74));
            if(action==1 && zone==1) shove(e,forward(p).scale(1));
            if(action==1 && zone==3 && awake) stun(p,e,9,false);
        }
    }
    int sequence;
    long sequenceUntil;
    @Override void control(ServerPlayer p,int key,int age) {
        super.control(p,key,age);
        if(key!=8 || action==7 || p.level().getGameTime()>=sequenceUntil || sequence>=3 ||
                p.level().getGameTime()<nextSpecial) return;
        nextSpecial=p.level().getGameTime()+6;
        double reach=2+sequence*2;
        Vec3 a=chest(p),b=point(p,reach);
        trace(p,a,b);
        for(var e:line(p,a,b,.63)) {
            double dist=e.distanceTo(p);
            if(dist>reach+.4 || dist<reach-2 || !Bodies.sees(p,e)) continue;
            if(hit(p,e,power(p)*(.85+.47*sequence),"6")) {
                if(++sequence<3) shove(e,forward(p).scale(.54));
                else stun(p,e,10,false);
                break;
            }
        }
    }
    @Override int gauge() { return meter; }
}
