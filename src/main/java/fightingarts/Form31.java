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

final class Form31 extends AtlasSkills {
    Form31(School s) { super(s); }
    final Map<Integer,Vec3> hours=new HashMap<>();
    Vec3 edge;
    long delay;
    @Override void jump(ServerPlayer p) { aim=forward(p); trace(p,chest(p),point(p,5)); }
    @Override void travel(ServerPlayer p,int age,double power) {
        if(action==4 && age==7) propel(p,aim.scale(1.26).add(0,.34,0));
        if(age>8 || action==11) super.travel(p,age,power);
    }
    @Override void command(ServerPlayer p,int t) {
        int hour=Math.floorMod(Math.round(p.getYRot()/30),12);
        if(hours.size()<3 && hour*20>t) hours.put(hour,origin.add(Vec3.directionFromRotation(0,hour*30).scale(8)));
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==7) {
            if(t==0) hours.clear();
            if(t%5==0) for(var v:hours.values()) sign(p,51,6,v,forward(p));
            if(t%20==0 && hours.containsKey(t/20)) {
                Vec3 end=hours.remove(t/20);
                trace(p,origin,end);
                for(var e:line(p,origin,end,.92)) if(done.add(e.getUUID())) hit(p,e,power(p)*2.15,"7");
            }
        }
        if(action==5 && t==1) brace(p,18);
    }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(edge!=null && (now>=delay || action==1 && !held)) {
            if(visible(p,edge,12)) {
                trace(p,edge.add(0,6,0),edge);
                for(var e:around(p,edge,2)) if(Bodies.sees(p,e)) hit(p,e,power(p)*2,"2");
            }
            edge=null;
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==1 && held || action==2 || action==6) {
            edge=b; delay=p.level().getGameTime()+(action==2?22:34); zone(p,b,2,22);
            if(action!=6) return;
        }
        if(action==7) { burst(p,origin,5,d*.72); return; }
        for(var e:cut(p,a,b,note.width(),d)) if(action==3 && e.getHealth()<e.getMaxHealth()*.35) slow(e,40,2);
    }
    @Override int gauge() { return hours.size(); }
}
