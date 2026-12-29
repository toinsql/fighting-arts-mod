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
    boolean flown;
    @Override boolean repeat(ServerPlayer p,int key,long now) {
        if(action!=7 || key!=4 || flown || reflection==null || !visible(p,reflection,14)) return false;
        flown=true; jump(p); return true;
    }
    @Override void jump(ServerPlayer p) {
        Vec3 v=visible(p,reflection,12)?reflection.subtract(chest(p)).normalize():forward(p);
        propel(p,v.scale(1.17).add(0,.43,0)); buff(p,MobEffects.SLOW_FALLING,35,0);
    }
    @Override void command(ServerPlayer p,int t) {
        if(taps>=3) return;
        Vec3 a=chest(p),dir=p.getLookAngle();
        var block=clip(p,a,a.add(dir.scale(13)));
        if(block.getType()==HitResult.Type.MISS && taps>0) return;
        taps++;
        Vec3 v=block.getLocation().lerp(a,.01);
        echoes.add(a); echoes.add(v); reflection=v;
        if(block.getType()==HitResult.Type.BLOCK) {
            Vec3 n=Vec3.atLowerCornerOf(block.getDirection().getNormal());
            Vec3 reflected=dir.subtract(n.scale(2*dir.dot(n)));
            Vec3 end=clip(p,v,v.add(reflected.scale(8))).getLocation();
            echoes.add(v); echoes.add(end);
        }
    }
    @Override void prepare(ServerPlayer p,int t) { super.prepare(p,t); if(action==7) {
            if(t==0) { echoes.clear(); flown=false; }
            if(t%5==0) for(int i=0;i<echoes.size();i+=2) sign(p,52,6,echoes.get(i),echoes.get(i+1));
        } }
    void ping(ServerPlayer p,Vec3 origin) {
        zone(p,origin,6,16);
        for(var e:around(p,origin,6)) if(Bodies.sees(p,e)) buff(e,MobEffects.GLOWING,45,0);
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            if(echoes.isEmpty()) { echoes.add(a); echoes.add(b); }
            for(int i=echoes.size()-1;i>0;i-=2) {
                Vec3 from=echoes.get(i).lerp(echoes.get(i-1),.02);
                Vec3 end=clip(p,from,echoes.get(i-1)).getLocation();
                cut(p,from,end,1.33,d);
                sign(p,89,12,from,end);
            }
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
