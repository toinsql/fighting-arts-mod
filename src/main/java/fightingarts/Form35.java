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

final class Form35 extends AtlasSkills {
    Form35(School s) { super(s); }
    final List<Vec3> sensors=new ArrayList<>();
    final List<Integer> arrivals=new ArrayList<>();
    long echo;
    @Override void special(ServerPlayer p) { if(!sensors.isEmpty()) { sensors.add(sensors.removeFirst()); zone(p,sensors.getFirst(),1.3,12); } }
    @Override void jump(ServerPlayer p) { propel(p,forward(p).scale(p.level().getGameTime()-echo<20?1.6:.93).add(0,.28,0)); }
    @Override void command(ServerPlayer p,int t) {
        if(arrivals.size()>=3) return;
        Vec3 v=arrivals.size()<sensors.size()?sensors.get(arrivals.size()):chest(p);
        int travel=travelTime(p,v,center);
        if(travel<0) return;
        arrivals.add(t+travel);
        sign(p,61,travel,v,center);
    }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        sensors.removeIf(v->v.distanceTo(chest(p))>16);
        if(now%8==0) for(var v:sensors) sign(p,51,9,v,forward(p));
        if(anchor!=null && now>=echo && around(p,anchor,2).stream().anyMatch(LivingEntity::onGround)) {
            done.clear();
            for(var e:burst(p,anchor,2.6,power(p)*2.35)) shove(e,new Vec3(0,.67,0));
            anchor=null;
        }
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==7 && t==0) arrivals.clear();
        if(action==7 && arrivals.contains(t)) {
            int sync=0;
            for(int at:arrivals) if(at<=t && at>=t-6) sync++;
            zone(p,center,1+sync,9);
            if(sync==3) sign(p,62,18,center,UPWARD);
        }
        if(action==2 && t==1 && Math.abs(p.level().getGameTime()-echo)<12) brace(p,12);
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            int count=0;
            for(int i:arrivals) if(i<kit.impact()) count=Math.max(count,(int)arrivals.stream().filter(v->v>=i && v-i<=6 && v<kit.impact()).count());
            if(count==3) sign(p,62,19,center,UPWARD);
            for(var e:burst(p,center,3+count,d*(.46+.18*count))) shove(e,new Vec3(0,.32*count,0));
            return;
        }
        if(action==5) { if(sensors.size()==3) sensors.removeFirst(); sensors.add(b.lerp(a,.025)); return; }
        if(action==3 || action==6) { place(p,b,75); echo=p.level().getGameTime()+(action==6?38:5); return; }
        if(action==1) {
            if(travelTime(p,a,b)<0) return;
            echo=p.level().getGameTime()+26;
            sign(p,61,26,a,b);
            for(var v:sensors) if(visible(p,v,15)) burst(p,v,3,d);
            for(var e:cut(p,a,b,1.1,d)) buff(e,MobEffects.GLOWING,55,0);
        } else cut(p,a,b,note.width(),d);
    }
    static final Vec3 UPWARD=new Vec3(0,1,0);
    @Override boolean breakAt(ServerPlayer owner,java.util.function.Predicate<Vec3> test) {
        return sensors.removeIf(test) || super.breakAt(owner,test);
    }
    int travelTime(ServerPlayer p,Vec3 a,Vec3 b) {
        int steps=Math.max(1,(int)Math.ceil(a.distanceTo(b)));
        double elevation=a.y;
        int ticks=5;
        for(int i=0;i<=steps;i++) {
            Vec3 sample=a.lerp(b,(double)i/steps);
            Vec3 high=new Vec3(sample.x,elevation+1.2,sample.z);
            var floor=clip(p,high,high.add(0,-4,0));
            if(floor.getType()==HitResult.Type.MISS) return -1;
            double y=floor.getLocation().y;
            if(i>0 && Math.abs(y-elevation)>1.1) return -1;
            ticks+=2+(int)Math.round(Math.abs(y-elevation)*2);
            elevation=y;
            sign(p,87,10,floor.getLocation().add(0,.04,0),forward(p));
        }
        return ticks;
    }
    @Override int gauge() { return sensors.size(); }
}
