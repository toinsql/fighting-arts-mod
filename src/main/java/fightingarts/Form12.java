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
    final Vec3[] lamps=new Vec3[4];
    int broken;
    LivingEntity quarry;
    Vec3 curtain,across;
    long smoke;
    @Override boolean breakAt(ServerPlayer owner,java.util.function.Predicate<Vec3> test) {
        if(action==7) for(int i=0;i<4;i++) {
            if(lamps[i]!=null && ((taps|broken)&1<<i)==0 && test.test(lamps[i])) { broken|=1<<i; return true; }
        }
        return super.breakAt(owner,test);
    }
    LivingEntity sewn;
    long until;
    @Override void jump(ServerPlayer p) { boolean wall=!p.level().noCollision(p,p.getBoundingBox().inflate(.65,0,.65)); propel(p,forward(p).scale(wall?1.5:.83).add(0,wall?.47:.12,0)); }
    @Override void counter(ServerPlayer p,LivingEntity e) { propel(p,side(p).scale(1.05)); if(awake) buff(e,MobEffects.GLOWING,60,0); }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(now<smoke && now%4==0 && visible(p,curtain,12)) {
            Vec3 left=clip(p,curtain,curtain.subtract(across)).getLocation();
            Vec3 right=clip(p,curtain,curtain.add(across)).getLocation();
            sign(p,73,6,left,right);
            for(var e:line(p,left,right,.58)) {
                buff(e,MobEffects.BLINDNESS,13,0);
                buff(e,MobEffects.GLOWING,10,0);
            }
            if(Math.abs(chest(p).subtract(curtain).dot(across.yRot(1.5708f).normalize()))<.6 &&
                    chest(p).distanceTo(curtain)<4) buff(p,MobEffects.GLOWING,10,0);
        }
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
        if(action==7 && t==0) { broken=0; quarry=first(p,8); if(quarry!=null) center=pos(quarry); }
        if(action==7 && t%3==0) for(int i=0;i<4;i++) {
            if(((taps|broken)&1<<i)!=0) continue;
            Vec3 tip=center.add(locked.multiply(1,0,1).normalize().yRot(i*1.5708f+t*.025f).scale(4));
            lamps[i]=clip(p,center,tip).getLocation().lerp(center,.025);
            sign(p,74,4,center,lamps[i]);
        }
    }
    @Override void command(ServerPlayer p,int t) {
        Vec3 delta=chest(p).subtract(center);
        if(delta.length()>4.6 || delta.length()<.6) return;
        for(int q=0;q<4;q++) if(((taps|broken)&1<<q)==0 && lamps[q]!=null &&
                lamps[q].subtract(center).normalize().dot(delta.normalize())>.90) {
            taps|=1<<q; trace(p,chest(p),center); break;
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==1) { place(p,b,85); return; }
        if(action==3) return;
        if(action==5) { curtain=b.lerp(a,.04); across=side(p).scale(4); smoke=p.level().getGameTime()+60; return; }
        if(action==6) { if(anchor==null) place(p,b,100); buff(p,MobEffects.INVISIBILITY,75,0); return; }
        if(action==7) { if(quarry==null) burst(p,center,4,d*.55);
            else if(valid(p,quarry) && pos(quarry).distanceTo(center)<4.4 && Bodies.sees(p,quarry)) {
                trace(p,a,pos(quarry)); hit(p,quarry,d*(.32+.23*Math.min(3,Integer.bitCount(taps))),"7");
            } return; }
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==2) { sewn=e; until=p.level().getGameTime()+40; }
            if(action==10 && e.getLookAngle().dot(forward(p))>.4) { hit(p,e,d*.54,"basic"); slow(e,13,1); }
        }
    }
    @Override int gauge() { return Integer.bitCount(taps); }
}
