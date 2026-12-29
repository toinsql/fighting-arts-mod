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

final class Form13 extends AtlasSkills {
    Form13(School s) { super(s); }
    final List<Vec3> feathers=new ArrayList<>();
    int axes;
    long decay;
    @Override void jump(ServerPlayer p) { brace(p,6); propel(p,side(p).scale(1.13).add(0,.19,0)); }
    @Override void counter(ServerPlayer p,LivingEntity e) {
        if(feathers.size()<3) feathers.add(side(p));
        decay=p.level().getGameTime()+80;
        propel(p,side(p).scale(.87));
    }
    @Override void passive(ServerPlayer p,long now) { if(now>=decay) feathers.clear(); }
    @Override void command(ServerPlayer p,int t) { int axis=Math.floorMod(Math.round(p.getYRot()/30),6);
        if((axes&1<<axis)!=0) { release(p); return; }
        axes|=1<<axis;
        super.command(p,t);
        propel(p,p.getLookAngle().scale(.85).add(0,.49,0));
        sign(p,71,10,chest(p),forward(p)); }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==7 && t==0) axes=0;
        if(action==3 && t<11) for(var arrow:arrows(p,chest(p),2.8)) {
            if(arrow.getDeltaMovement().dot(forward(p))<0) {
                redirect(p,arrow,awake?side(p):forward(p).scale(-1));
                arrow.setOwner(p);
                counter(p,p);
            }
        }
        if(action==2 && t==1) { brace(p,6); propel(p,forward(p).scale(.43).add(0,.52,0)); }
        if(action==3 && t==1) brace(p,10);
        if(action==5 && t<11 && t%2==0) propel(p,forward(p).scale(.47).add(0,.055,0));
        if(action==7) p.fallDistance=0;
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==6) {
            if(feathers.isEmpty()) feathers.add(forward(p));
            for(var v:feathers.reversed()) cut(p,a,a.add(v.scale(6)),1.3,d);
            feathers.clear(); return;
        }
        if(action==7) { for(var e:burst(p,a,3+taps*.7,d)) shove(e,new Vec3(0,.64,0)); return; }
        if(action==10 && p.getDeltaMovement().dot(forward(p))<-.03) d*=1.32;
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==1 && awake && !feathers.isEmpty()) { feathers.removeLast(); shove(e,new Vec3(0,.64,0)); }
            else if(action==1) slow(e,25,1);
            if(action==5) shove(e,new Vec3(0,.75,0));
        }
    }
    @Override int gauge() { return feathers.size(); }
}
