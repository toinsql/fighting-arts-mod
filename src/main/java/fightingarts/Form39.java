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

final class Form39 extends AtlasSkills {
    Form39(School s) { super(s); }
    final List<Vec3> echoes=new ArrayList<>();
    Vec3 reflection;
    @Override void jump(ServerPlayer p) {
        Vec3 v=visible(p,reflection,12)?reflection.subtract(chest(p)).normalize():forward(p);
        propel(p,v.scale(1.17).add(0,.43,0)); buff(p,MobEffects.SLOW_FALLING,35,0);
    }
    @Override void command(ServerPlayer p,int t) {
        if(echoes.size()==3) return;
        Vec3 v=point(p,14).lerp(chest(p),.01);
        sign(p,52,kit.impact()-t,echoes.isEmpty()?chest(p):echoes.getLast(),v); echoes.add(v);
    }
    @Override void prepare(ServerPlayer p,int t) { super.prepare(p,t); if(action==7 && t==0) echoes.clear(); }
    void ping(ServerPlayer p,Vec3 origin) {
        zone(p,origin,6,16);
        for(var e:around(p,origin,6)) if(Bodies.sees(p,e)) buff(e,MobEffects.GLOWING,45,0);
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            if(echoes.isEmpty()) echoes.add(b);
            for(var v:echoes.reversed()) { cut(p,v,a,1.33,d); a=v; }
            return;
        }
        if(action==1 || action==10 && combo==1) {
            ping(p,a); if(anchor!=null) ping(p,anchor);
            reflection=b.lerp(a,.01);
            if(action==1) return;
        }
        if(action==5) { place(p,b.lerp(a,.01),115); return; }
        if(action==2) { reflection=b.lerp(a,.01); propel(p,b.subtract(a).normalize().scale(1.05)); }
        if(action==6 && visible(p,reflection,12)) a=reflection;
        for(var e:cut(p,a,b,note.width(),d)) if(action==3 && e.getDeltaMovement().horizontalDistance()>.05) stun(p,e,11,false);
    }
    @Override int gauge() { return echoes.size(); }
}
