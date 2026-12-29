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

final class Form25 extends AtlasSkills {
    Form25(School s) { super(s); }
    int length=4;
    Vec3 mirror;
    @Override void special(ServerPlayer p) { length=length==8?2:length*2; trace(p,chest(p),point(p,length)); }
    @Override void jump(ServerPlayer p) { propel(p,side(p).scale(.38).add(forward(p).scale(.64)).add(0,.45+.068*length,0)); }
    @Override void command(ServerPlayer p,int t) { taps=1; locked=p.getLookAngle(); }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==2 && t<12) for(var arrow:arrows(p,chest(p),2.45)) {
            arrow.setOwner(p); redirect(p,arrow,p.getLookAngle());
        }
        if(action==7 && t%4==0 && taps==0) {
            Vec3 top=origin.add(0,Math.min(7,t*.15),0).add(forward(p).scale(Math.min(3,t*.05)));
            top=clip(p,origin,top).getLocation();
            sign(p,83,5,origin,top);
            if(!p.isShiftKeyDown() && visible(p,top,11) && chest(p).distanceTo(top)<4) {
                propel(p,top.subtract(chest(p)).scale(.22).add(0,.21,0));
                p.fallDistance=0;
            }
        }
        if(action==2 && t==1) brace(p,12);
        if(action==7 && taps==0 && t%4==0) {
            locked=p.getLookAngle();
            sign(p,40,5,chest(p),point(p,30));
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) buff(p,MobEffects.SLOW_FALLING,55,0);
        if(action==7 && taps>0) { for(var e:burst(p,a,4,d)) shove(e,new Vec3(0,1.12,0)); return; }
        if(action==3) { mirror=a; propel(p,new Vec3(0,.9,0)); zone(p,a,2,16); }
        if(action==6) {
            clouds.clear(); fadeAt=p.level().getGameTime()+90;
            for(int i=1;i<=3;i++) {
                Vec3 step=p.position().add(forward(p).scale(i*2.7)).add(0,.25+(i-1)*1.14,0);
                if(!visible(p,step,11)) break;
                clouds.add(step);
            }
            buff(p,MobEffects.SLOW_FALLING,100,0); return;
        }
        if(action==5 && visible(p,mirror,15)) { a=mirror; mirror=null; }
        if(action==1 || action==10) b=point(p,length);
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==1 && pos(e).distanceTo(b)<1.2) { stun(p,e,9,false); mirror=a; }
            if(action==2) shove(e,side(p).scale(.65));
        }
    }
    final List<Vec3> clouds=new ArrayList<>();
    long fadeAt;
    @Override void passive(ServerPlayer p,long now) {
        if(now>=fadeAt) clouds.clear();
        for(Vec3 cloud:clouds) {
            if(!visible(p,cloud,14)) continue;
            if(now%5==0) sign(p,82,6,cloud,forward(p));
            Vec3 diff=p.position().subtract(cloud);
            if(!p.isShiftKeyDown() && diff.horizontalDistance()<1.35 && diff.y>-.56 && diff.y<.35 &&
                    p.getDeltaMovement().y<=.04) {
                propel(p,forward(p).scale(.36).add(0,.46,0));
                p.fallDistance=0; break;
            }
        }
    }
    @Override int gauge() { return length; }
}
