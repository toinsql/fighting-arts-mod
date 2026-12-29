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
    @Override void special(ServerPlayer p) { if(pool!=null && anchor!=null) { Vec3 old=pool; pool=anchor; anchor=old; } }
    @Override void jump(ServerPlayer p) {
        Vec3 target=visible(p,pool,12)?pool:point(p,5);
        propel(p,target.subtract(chest(p)).normalize().scale(pool==null?.8:1.6).add(0,.29,0));
    }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(p.isInWaterRainOrBubble() || anchor!=null && chest(p).distanceTo(anchor)<2) meter=3;
        if(anchor==null) pool=null;
        if(pool!=null && now%6==0) zone(p,pool,1.7,7);
    }
    @Override void command(ServerPlayer p,int t) { if(t-breach>22) { breach=t; locked=p.getLookAngle(); } }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action!=7 || t>=kit.impact()) return;
        if(t==0) { whale=origin; breach=-30; }
        whale=whale.lerp(point(p,9),.115);
        if(t%3==0) {
            center=whale.add(0,Math.max(0,Math.sin(Math.min(1,(t-breach)/21.)*Math.PI)*5),0);
            sign(p,60,5,center,p.getLookAngle());
            if(t-breach<21) for(var e:around(p,whale,2.7)) if(Bodies.sees(p,e)) shove(e,new Vec3(0,.14,0));
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) { for(var e:burst(p,whale,4.5,d)) shove(e,new Vec3(0,.88,0)); return; }
        if(action==1) { pool=anchor; place(p,b,160); zone(p,b,1.7,32); }
        if(action==2 && visible(p,anchor,12)) { b=a; a=anchor; }
        if(action==3 && meter>0) { d*=1.25; meter--; }
        if(action==5 || action==6) {
            Vec3 c=visible(p,anchor,12)?anchor:a;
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
