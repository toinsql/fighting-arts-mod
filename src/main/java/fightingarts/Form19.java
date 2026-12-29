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

final class Form19 extends AtlasSkills {
    Form19(School s) { super(s); }
    final List<Vec3> darts=new ArrayList<>();
    void pin(Vec3 v) { if(darts.size()==3) darts.removeFirst(); darts.add(v); }
    @Override void passive(ServerPlayer p,long now) {
        darts.removeIf(v->v.distanceTo(chest(p))>19);
        if(now%8==0) for(var v:darts) sign(p,51,9,v,forward(p));
    }
    @Override void special(ServerPlayer p) { if(!darts.isEmpty()) { darts.add(darts.removeFirst()); zone(p,darts.getLast(),1.3,12); } }
    @Override void jump(ServerPlayer p) { propel(p,forward(p).scale(1.02).add(0,darts.stream().anyMatch(v->v.distanceTo(chest(p))<4)?1.05:.52,0)); }
    @Override void command(ServerPlayer p,int t) { if(taps++<3) { pin(point(p,11)); trace(p,chest(p),darts.getLast()); } }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7 || action==3) {
            if(darts.isEmpty()) pin(b);
            for(var v:darts) if(visible(p,v,19)) {
                Vec3 end=action==3?a:point(p,3);
                cut(p,v,end,.87,d);
                if(action==7) trace(p,v.add(0,6,0),v);
                if(held && action==3) break;
            }
            darts.clear(); return;
        }
        if(action==5 && !darts.isEmpty()) {
            Vec3 v=darts.removeFirst(); trace(p,v,a);
            for(var e:burst(p,v,3,d)) buff(e,MobEffects.GLOWING,70,0);
            return;
        }
        if((action==2 || action==6) && !darts.isEmpty()) a=darts.removeLast();
        if(action==10 && charge>=5) b=point(p,13);
        for(var e:cut(p,a,b,note.width(),d)) if(action==1 && !p.level().noCollision(e,e.getBoundingBox().move(forward(p)))) stun(p,e,10,false);
        if(action!=10 || charge>=5) pin(b.lerp(a,.015));
    }
    @Override int gauge() { return darts.size(); }
}
