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
        if(action==5) { cage=a; cageEnd=p.level().getGameTime()+60; zone(p,a,4,12); return; }
        if(action==3 && stored>0) { d*=1.38; stored=0; }
        if(action==6) {
            for(var e:burst(p,a,6,d)) {
                boolean plus=poles.getOrDefault(e,false);
                var nearest=poles.keySet().stream().filter(other->other!=e && valid(p,other) && pos(e).distanceTo(pos(other))<7)
                        .min(java.util.Comparator.comparingDouble(other->pos(other).distanceTo(pos(e)))).orElse(null);
                if(nearest!=null && clip(p,pos(e),pos(nearest)).getType()==HitResult.Type.MISS) {
                    trace(p,pos(e),pos(nearest));
                    shove(e,pos(nearest).subtract(pos(e)).normalize().scale(plus==poles.get(nearest)?-.9:.9));
                    continue;
                }
                shove(e,pos(e).subtract(a).normalize().scale(plus?.88:-.88)); poles.put(e,!plus);
            }
            return;
        }
        if(action==3 && visible(p,anchor,12)) {
            a=anchor;
            var other=first(p,12);
            if(other!=null && poles.containsKey(other) && pos(other).distanceTo(a)>1) b=pos(other);
            if(clip(p,a,b).getType()!=HitResult.Type.MISS) return;
            trace(p,a,b);
        }
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==2 || action==10) { poles.put(e,held); place(p,pos(e),100); buff(e,MobEffects.GLOWING,55,0); }
            if(action==3 && poles.containsKey(e)) stun(p,e,9,false);
        }
    }
    Vec3 cage;
    long cageEnd;
    int stored;
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        poles.keySet().removeIf(e->!valid(p,e) || e.distanceTo(p)>16);
        if(cage==null) return;
        if(now>=cageEnd || chest(p).distanceTo(cage)>4) { cage=null; return; }
        if(now%4==0) sign(p,77,5,cage,forward(p));
        for(var arrow:arrows(p,cage,4)) {
            trace(p,arrow.position(),cage);
            arrow.discard(); stored=1; cage=null; break;
        }
    }
    @Override boolean repeat(ServerPlayer p,int key,long now) {
        if(key!=2 || !awake || action==7) return false;
        var e=first(p,11);
        if(e==null || !poles.containsKey(e)) return false;
        poles.put(e,!poles.get(e)); trace(p,chest(p),pos(e)); return true;
    }
    @Override int gauge() { return poles.size(); }
}
