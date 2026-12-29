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

final class Form10 extends AtlasSkills {
    Form10(School s) { super(s); }
    long fasting;
    float savedHeal;
    Vec3 shieldDirection;
    @Override boolean intercept(ServerPlayer owner,LivingEntity victim) {
        if(anchor==null || shieldDirection==null || owner.level().getGameTime()>=expiry) return false;
        Vec3 relative=pos(victim).subtract(anchor);
        if(relative.length()>4 || relative.dot(shieldDirection)>0 || !visible(owner,anchor,12)) return false;
        sign(owner,69,13,anchor,shieldDirection);
        anchor=null;
        return true;
    }
    double debt;
    long deadline;
    void offer(ServerPlayer p) {
        float cost=Math.min(p.getMaxHealth()*.08f,p.getHealth()-2);
        if(cost<=0) return;
        p.setHealth(p.getHealth()-cost);
        debt+=cost; deadline=p.level().getGameTime()+100;
    }
    @Override void jump(ServerPlayer p) { buff(p,MobEffects.DAMAGE_RESISTANCE,22,0); propel(p,forward(p).scale(.88)); }
    @Override void counter(ServerPlayer p,LivingEntity e) { debt+=2; deadline=p.level().getGameTime()+100; }
    @Override void command(ServerPlayer p,int t) { if(!p.isShiftKeyDown() && taps<3 && p.getHealth()>2) { offer(p); taps++; } else buff(p,MobEffects.ABSORPTION,100,0); }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(now>deadline) debt=0;
        if(anchor!=null && now%6==0) sign(p,72,7,anchor,shieldDirection);
        if(fasting>0 && now>=fasting) {
            fasting=0;
            float gain=Math.min(8,savedHeal);
            if(gain>0) for(var ally:p.level().players()) {
                if((ally==p || p.isAlliedTo(ally)) && ally.distanceTo(p)<5) {
                    buff(ally,MobEffects.ABSORPTION,100,(int)Math.ceil(gain/4)-1);
                    ally.setAbsorptionAmount(Math.min(ally.getAbsorptionAmount(),gain));
                }
            }
            zone(p,chest(p),5,18);
        }
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==2 && t==1) brace(p,15);
        if(action==7 && t%20==1) {
            sound(p,center,SoundEvents.BELL_BLOCK,1,.6f+t*.01f);
            zone(p,center,2+taps,17);
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==5) { shieldDirection=forward(p); place(p,b.lerp(a,.05),100); return; }
        if(action==6) { savedHeal=0; fasting=p.level().getGameTime()+80; zone(p,a,4,22); return; }
        if(action==10 && combo==3 && held) offer(p);
        if(action==2) return;
        for(var e:action==7?burst(p,center,2.6+taps,d):cut(p,a,b,note.width(),d)) {
            if(action==3) { buff(e,MobEffects.GLOWING,60,0); slow(e,30,1); deadline+=40; }
            if((action==1 && e.distanceTo(p)>1.8 || action==7 && pos(e).distanceTo(center)<2) && debt>0) { p.heal((float)debt); debt=0; }
        }
    }
    @Override int gauge() { return (int)Math.ceil(debt/2); }
}
