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

final class Form12 extends AtlasSkills {
    Form12(School s) { super(s); }
    LivingEntity sewn;
    long until;
    @Override void jump(ServerPlayer p) { boolean wall=!p.level().noCollision(p,p.getBoundingBox().inflate(.65,0,.65)); propel(p,forward(p).scale(wall?1.5:.83).add(0,wall?.47:.12,0)); }
    @Override void counter(ServerPlayer p,LivingEntity e) { propel(p,side(p).scale(1.05)); if(awake) buff(e,MobEffects.GLOWING,60,0); }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(anchor!=null && now%9==0) {
            sound(p,anchor,SoundEvents.STONE_STEP,.9f,1);
            for(var e:around(p,anchor,6)) if(e instanceof net.minecraft.world.entity.Mob m && m.getTarget()==null) m.getNavigation().moveTo(anchor.x,anchor.y,anchor.z,1.1);
        }
        if(valid(p,sewn) && now<until && Bodies.sees(p,sewn) && sewn.distanceTo(p)<10 && (sewn.isSprinting() || awake && !sewn.onGround() || sewn.getDeltaMovement().horizontalDistance()>.2)) {
            hit(p,sewn,power(p),"2"); sewn=null;
        }
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==3 && t==1) brace(p,11);
        if(action==7 && t%6==0) for(int i=0;i<4;i++) {
            Vec3 tip=center.add(forward(p).yRot(i*1.5708f+t*.025f).scale(4));
            sign(p,52,7,center,tip);
        }
    }
    @Override void command(ServerPlayer p,int t) {
        Vec3 delta=chest(p).subtract(center);
        if(delta.length()>5) return;
        int q=Math.floorMod((int)Math.round((Math.atan2(delta.x,delta.z)-t*.025)/1.5708),4);
        taps|=1<<q; trace(p,chest(p),center);
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==1) { place(p,b,85); return; }
        if(action==3) return;
        if(action==5) { zone(p,b,4,60); for(var e:around(p,b,4)) buff(e,MobEffects.BLINDNESS,25,0); return; }
        if(action==6) { if(anchor==null) place(p,b,100); buff(p,MobEffects.INVISIBILITY,75,0); return; }
        if(action==7) { burst(p,center,4,d*(.32+.23*Math.min(3,Integer.bitCount(taps)))); return; }
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==2) { sewn=e; until=p.level().getGameTime()+40; }
            if(action==10 && e.getLookAngle().dot(forward(p))>.4) { hit(p,e,d*.54,"basic"); slow(e,13,1); }
        }
    }
    @Override int gauge() { return Integer.bitCount(taps); }
}
