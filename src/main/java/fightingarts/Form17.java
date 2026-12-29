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

final class Form17 extends AtlasSkills {
    Form17(School s) { super(s); }
    final List<Vec3> nodes=new ArrayList<>();
    final Map<LivingEntity,Boolean> poles=new WeakHashMap<>();
    @Override void special(ServerPlayer p) { poles.replaceAll((e,v)->!v); zone(p,chest(p),3,10); }
    @Override void jump(ServerPlayer p) {
        Vec3 to=anchor!=null && visible(p,anchor,12)?anchor:point(p,4);
        propel(p,to.subtract(chest(p)).normalize().scale(anchor==null?.71:1.75).add(0,.36,0));
    }
    @Override void stage(ServerPlayer p,int ticks) { super.stage(p,ticks); nodes.clear(); nodes.add(chest(p)); }
    @Override void command(ServerPlayer p,int t) {
        if(nodes.size()>=4) return;
        Vec3 next=point(p,12);
        LivingEntity e=first(p,12);
        if(e!=null) next=pos(e);
        if(nodes.getLast().distanceTo(next)<.6) return;
        sign(p,40,kit.impact()-t,nodes.getLast(),next);
        nodes.add(next);
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            if(nodes.size()==1) nodes.add(b);
            for(int i=1;i<nodes.size();i++) {
                Vec3 l=nodes.get(i-1),r=nodes.get(i);
                if(!visible(p,r,15) || clip(p,l,r).getType()!=HitResult.Type.MISS) break;
                cut(p,l,r,1.15,d);
                trace(p,r,r.add(0,13,0));
                burst(p,r,2.2,d);
            }
            return;
        }
        if(action==1) { burst(p,a,3,d); if(awake) place(p,a,120); return; }
        if(action==5) { zone(p,a,4,60); brace(p,18); return; }
        if(action==6) {
            for(var e:burst(p,a,6,d)) {
                boolean plus=poles.getOrDefault(e,false);
                shove(e,pos(e).subtract(a).normalize().scale(plus?.88:-.88)); poles.put(e,!plus);
            }
            return;
        }
        if(action==3 && visible(p,anchor,12)) a=anchor;
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==2 || action==10) { poles.put(e,held); place(p,pos(e),100); buff(e,MobEffects.GLOWING,55,0); }
            if(action==3 && poles.containsKey(e)) stun(p,e,9,false);
        }
    }
    @Override int gauge() { return poles.size(); }
}
