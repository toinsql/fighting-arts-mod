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

final class Form14 extends AtlasSkills {
    Form14(School s) { super(s); }
    int sand,plume;
    boolean inside=true;
    @Override void jump(ServerPlayer p) { propel(p,forward(p).scale(1.2).add(0,plume>sand?.42:.13,0)); }
    @Override void special(ServerPlayer p) { if(p.isShiftKeyDown()) sand=0; else plume=0; zone(p,chest(p),1.8,9); }
    @Override void command(ServerPlayer p,int t) { if(p.isShiftKeyDown()) sand=0; else plume=0; }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==7 && t%6==0) for(int i:new int[]{-1,1}) zone(p,center.add(side(p).scale(3*i)),2.8,7);
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7) {
            Vec3 l=center.add(side(p).scale(3)),r=center.subtract(side(p).scale(3));
            int balance=sand-plume+around(p,l,2.8).size()-around(p,r,2.8).size();
            if(balance==0) cut(p,l,r,2,d);
            else for(var at:List.of(l,r)) for(var e:burst(p,at,2.8,d)) shove(e,new Vec3(0,(at==l)==(balance>0)?-.8:1,0));
            sand=plume=0; return;
        }
        if(action==5) {
            stored=sand>=plume?sand:-plume;
            if(stored>=0) sand=0; else plume=0;
            place(p,b.lerp(a,.04),140); return;
        }
        if(action==2) { ramp=b.lerp(a,.05); slope=forward(p); crumble=p.level().getGameTime()+64; }
        if(action==10 && ramp!=null && ramp.distanceTo(b)<2) { burst(p,ramp,2,d); ramp=null; return; }
        if(action==6 || action==2) {
            Vec3 c=action==6 && anchor!=null?anchor:b;
            for(var e:burst(p,c,action==6?5:2,d)) shove(e,pos(e).subtract(c).normalize().scale(.65).add(0,.49,0));
            return;
        }
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==3) sand=Math.min(4,sand+1);
            if(action==10) {
                if(inside) sand=Math.min(4,sand+1); else plume=Math.min(4,plume+1);
                if(!p.isShiftKeyDown()) inside=!inside;
            }
            if(action==1 && sand==plume && awake) stun(p,e,12,false);
            else shove(e,action==1 && sand<plume?side(p).scale(.69):forward(p).scale((action==1?sand>=plume:inside)?-.48:.48));
        }
    }
    Vec3 ramp,slope;
    long crumble;
    int stored;
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(ramp!=null && now<crumble && visible(p,ramp,12)) {
            if(now%4==0) sign(p,76,5,ramp,slope);
            Vec3 delta=chest(p).subtract(ramp);
            if(delta.horizontalDistance()<1.8 && delta.y<1.1 && delta.y>-.6)
                propel(p,slope.scale(.43).add(0,.39,0));
            if(awake && plume>sand && !around(p,ramp,1.3).isEmpty()) {
                for(var e:around(p,ramp,1.5)) slow(e,35,2);
                ramp=null;
            }
        } else ramp=null;
        if(anchor!=null && !around(p,anchor,1.4).isEmpty()) {
            for(var e:around(p,anchor,2)) slow(e,40,3);
            zone(p,anchor,2,16); anchor=null; stored=0;
        }
    }
    @Override boolean repeat(ServerPlayer p,int key,long now) {
        if(key!=5 || anchor==null || !visible(p,anchor,12)) return false;
        if(stored>0) sand=Math.min(4,sand+stored); else plume=Math.min(4,plume-stored);
        anchor=null; stored=0; return true;
    }
    @Override int gauge() { return sand-plume; }
}
