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

final class Form24 extends AtlasSkills {
    Form24(School s) { super(s); }
    Vec3 pool,whale;
    int breach;
    boolean inverted;
    Vec3 dry;
    long dryUntil;
    void tide(ServerPlayer p,int t) {
        Vec3 level=origin.add(0,1.25+.55*Math.sin(t*.12),0);
        sign(p,81,5,level,locked);
        for(var e:p.level().getEntitiesOfClass(LivingEntity.class,new AABB(level,level).inflate(8,3,8))) {
            Vec3 at=pos(e);
            if(!e.isAlive() || e.isSpectator() || at.distanceTo(level)>8 || !visible(p,at,16) ||
                    dry!=null && p.level().getGameTime()<dryUntil && at.distanceTo(dry)<3.3) continue;
            if(e instanceof ServerPlayer swimmer) {
                if(swimmer.isShiftKeyDown() || swimmer.getAbilities().flying) continue;
                Vec3 v=swimmer.getDeltaMovement(),look=swimmer.getLookAngle();
                double lift=Math.clamp((level.y-at.y)*.31+.18+look.y*.25,-.35,.47);
                propel(swimmer,new Vec3(v.x*.78+look.x*.12,lift,v.z*.78+look.z*.12));
                swimmer.fallDistance=0;
            } else if(valid(p,e)) shove(e,new Vec3(0,Math.clamp(level.y-at.y,-.5,1)*.22,0));
        }
    }
    @Override void special(ServerPlayer p) { if(action==7 && !inverted) { inverted=true; breach=(int)(p.level().getGameTime()-start); return; } if(pool!=null && anchor!=null) { Vec3 old=pool; pool=anchor; anchor=old; } }
    @Override void jump(ServerPlayer p) {
        Vec3 target=visible(p,pool,12)?pool:point(p,5);
        propel(p,target.subtract(chest(p)).normalize().scale(pool==null?.8:1.6).add(0,.29,0));
    }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(p.isInWaterRainOrBubble() || anchor!=null && chest(p).distanceTo(anchor)<2) meter=3;
        if(anchor==null) pool=null;
        else if(now%2==0) for(var arrow:arrows(p,anchor,1.8)) {
            arrow.setDeltaMovement(arrow.getDeltaMovement().scale(.25));
            arrow.hurtMarked=true;
        }
        if(dry!=null && now<dryUntil && now%6==0) zone(p,dry,3.3,7);
        if(pool!=null && now%6==0) zone(p,pool,1.7,7);
    }
    @Override void command(ServerPlayer p,int t) { if(t-breach>22) { breach=t; locked=p.getLookAngle(); } }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action!=7 || t>=kit.impact()) return;
        if(t==0) { whale=origin; breach=-30; inverted=false; }
        whale=whale.lerp(point(p,9),.115);
        if(t%3==0) {
            tide(p,t);
            center=whale.add(0,Math.max(0,Math.sin(Math.min(1,(t-breach)/21.)*Math.PI)*5),0);
            if(inverted) center=whale.add(0,Math.max(0,7-(t-breach)*.38),0);
            sign(p,60,5,center,inverted?p.getLookAngle().scale(-1):p.getLookAngle());
            if(t-breach<21) for(var e:around(p,whale,2.7)) if(Bodies.sees(p,e)) shove(e,new Vec3(0,.14,0));
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) { for(var e:burst(p,whale,4.5,d)) shove(e,new Vec3(0,inverted?-1:.88,0)); return; }
        if(action==1) { pool=anchor; place(p,b,160); zone(p,b,1.7,32); }
        if(action==2 && visible(p,anchor,12)) { b=a; a=anchor; }
        if(action==3 && meter>0) { d*=1.25; meter--; }
        if(action==5 || action==6) {
            Vec3 c=visible(p,anchor,12)?anchor:a;
            if(action==6) { dry=c; dryUntil=p.level().getGameTime()+60; }
            for(var e:burst(p,c,5,d)) if(action==5) buff(e,MobEffects.GLOWING,100,0); else gather(e,c);
            return;
        }
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==2) gather(e,b);
            if(action==3) shove(e,forward(p).scale(.9).add(0,.35,0));
        }
    }
    @Override int gauge() { return meter; }
}
