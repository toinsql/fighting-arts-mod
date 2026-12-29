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

final class Form29 extends AtlasSkills {
    Form29(School s) { super(s); }
    Vec3 majority=Vec3.ZERO;
    int beatIndex,miss,missed;
    @Override void jump(ServerPlayer p) { propel(p,forward(p).scale(1.05).add(0,.19,0)); }
    @Override void counter(ServerPlayer p,LivingEntity e) { meter=Math.min(3,meter+1); }
    @Override void passive(ServerPlayer p,long now) {
        if(now%20==0 && action!=7) { zone(p,chest(p),1.45,6); sound(p,chest(p),SoundEvents.STONE_STEP,.38f,.52f); }
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==3 && t==1) brace(p,12);
        if(action==7 && t%20==4) {
            if(t==4) { majority=Vec3.ZERO; beatIndex=-1; miss=missed=0; }
            else if(beatIndex<t/20-1 && ++missed==2) release(p);
            sound(p,chest(p),SoundEvents.MACE_SMASH_GROUND_HEAVY,1,.6f);
            zone(p,chest(p),2.5,10);
        }
    }
    @Override void command(ServerPlayer p,int t) {
        if(t%20>11 || beatIndex==t/20) return;
        beatIndex=t/20;
        if(p.isShiftKeyDown()) { miss++; buff(p,MobEffects.DAMAGE_RESISTANCE,30,1); }
        else {
            majority=majority.add(forward(p)); taps++;
            Vec3 end=point(p,10);
            sign(p,84,11,chest(p),end);
            for(var e:line(p,chest(p),end,.62)) if(Bodies.sees(p,e)) hit(p,e,power(p)*.56,"7");
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            if(miss>taps) {
                for(var e:p.level().players()) if(e==p || p.isAlliedTo(e) && e.distanceTo(p)<4) e.heal(6);
                zone(p,a,4,30); return;
            }
            if(majority.lengthSqr()>.01) b=clip(p,a,a.add(majority.normalize().scale(11))).getLocation();
            cut(p,a,b,1.9,d*(.5+.1*taps)); return;
        }
        if(action==2) { p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN); for(var e:burst(p,a,4,d)) shove(e,pos(e).subtract(a).normalize().scale(.76)); return; }
        if(action==5) { buff(p,MobEffects.DAMAGE_RESISTANCE,60,1); slow(p,60,0); meter=3; return; }
        if(action==6) { burst(p,a,3+meter,d); meter=0; return; }
        if(p.level().getGameTime()%20<6) { d*=1.22; meter=Math.min(3,meter+1); }
        for(var e:cut(p,a,b,note.width(),d)) if(action==1 && meter>0) gather(e,a);
    }
    @Override int gauge() { return meter; }
}
