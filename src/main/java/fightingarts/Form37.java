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

final class Form37 extends AtlasSkills {
    Form37(School s) { super(s); }
    double drop;
    @Override void special(ServerPlayer p) { if(meter>0) { meter--; propel(p,p.getLookAngle().scale(.86)); } }
    @Override void jump(ServerPlayer p) { propel(p,forward(p).scale(.55).add(0,1.15,0)); meter=Math.min(3,meter+1); }
    @Override void counter(ServerPlayer p,LivingEntity e) { meter=Math.min(3,meter+1); }
    @Override void command(ServerPlayer p,int t) {
        if(taps>=3 || meter==0) return;
        meter--; taps++; locked=p.getLookAngle(); surface(p);
        propel(p,locked.scale(1.27)); zone(p,center,3.5,20);
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==2 && t==1) brace(p,13);
        if(action==3 && t==1) { drop=Math.min(24,p.fallDistance); propel(p,new Vec3(0,-1.4,0)); }
        if(action==3 || action==7) p.fallDistance=0;
        if(action==7) {
            if(t==0) { meter=3; distance=0; lastPosition=p.position(); surface(p); }
            distance=Math.min(24,distance+lastPosition.distanceTo(p.position()));
            lastPosition=p.position();
            if(t%3==0) sign(p,88,4,center,normal);
        }
        if(action==5 && t<12) for(var e:p.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class,p.getBoundingBox().inflate(4))) {
            if(e.getOwner()!=p && visible(p,e.position(),5)) { e.setDeltaMovement(side(p).scale(.89)); e.hurtMarked=true; }
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            sign(p,88,17,center,normal);
            if(!visible(p,center,16)) return;
            double radius=3.2+distance*.065;
            for(var e:Bodies.near(p,new AABB(center,center).inflate(5),v->valid(p,v) && !BasicArea.spared(p,v))) {
                Vec3 offset=pos(e).subtract(center);
                Vec3 planar=offset.subtract(normal.scale(offset.dot(normal)));
                if(planar.length()>radius || Math.abs(offset.dot(normal))>2.1 || !Bodies.sees(p,e)) continue;
                if(hit(p,e,d*(.8+distance/80),"7")) shove(e,planar.normalize().scale(.88).add(normal.scale(.45)));
            }
            if(chest(p).distanceTo(center)<2) meter=Math.min(3,meter+1);
            return;
        }
        if(action==6) { for(var e:burst(p,b,5,d)) gather(e,b); return; }
        if(action==3) { if(!burst(p,a,3,d*(1+drop/28)).isEmpty()) propel(p,new Vec3(0,.52,0)); return; }
        if(action==1 || action==10) d*=1+Math.min(24,p.fallDistance)/32;
        for(var e:cut(p,a,b,note.width(),d)) if(action==1) shove(e,new Vec3(0,-.84,0));
    }
    Vec3 normal=new Vec3(0,1,0);
    double distance;
    Vec3 lastPosition;
    void surface(ServerPlayer p) {
        Vec3 a=chest(p),dir=p.getLookAngle();
        var block=clip(p,a,a.add(dir.scale(10)));
        if(block.getType()==HitResult.Type.BLOCK) {
            normal=Vec3.atLowerCornerOf(block.getDirection().getNormal());
            center=block.getLocation().add(normal.scale(.13));
        } else {
            normal=new Vec3(0,1,0); center=point(p,6);
        }
    }
    @Override int gauge() { return meter; }
}
