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

final class Form9 extends AtlasSkills {
    Form9(School s) { super(s); }
    @Override void jump(ServerPlayer p) { propel(p,forward(p).scale(.64+meter*.28).add(0,.89,0)); meter=0; }
    @Override void counter(ServerPlayer p,LivingEntity e) { meter=2; }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(anchor!=null && !around(p,anchor,1.3).isEmpty()) {
            trace(p,anchor.subtract(side(p).scale(3)),anchor.add(side(p).scale(3)));
            done.clear();
            burst(p,anchor,2.8,power(p)*3);
            anchor=null;
        }
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==2 && t==1) brace(p,14);
        if(action==3 && (t==2 || t==7)) {
            sound(p,chest(p),SoundEvents.TRIDENT_RETURN,1,t==2?1:1.8f);
            if(held) meter=Math.min(2,meter+1);
        }
        if(action==6 && t<14) {
            for(var arrow:p.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class,p.getBoundingBox().inflate(4))) {
                if(arrow.getOwner()==p || arrow.getDeltaMovement().dot(forward(p))>=0 || !visible(p,arrow.position(),5)) continue;
                arrow.setOwner(p);
                arrow.setDeltaMovement(p.getLookAngle().scale(2));
                arrow.hurtMarked=true;
                trace(p,arrow.position(),point(p,8));
            }
        }
        if(action==7 && t%10==0 && t<51) {
            locked=p.getLookAngle();
            trace(p,chest(p),point(p,28));
        }
    }
    @Override void command(ServerPlayer p,int t) { super.command(p,t); locked=p.getLookAngle(); propel(p,locked.scale(1.45)); }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==10) {
            if(charge>=6 && charge<13) { propel(p,forward(p).scale(.56)); d*=1.16; meter=1; }
            if(charge>=13 && charge<20) { meter=2; b=point(p,6.8); d*=1.28; }
            if(charge>=20) meter=0;
        }
        switch(action) {
            case 2 -> { zone(p,a,1,8); return; }
            case 5 -> { place(p,b,120); return; }
            case 3 -> { if(meter<2) b=point(p,4); }
            case 7 -> { propel(p,locked.scale(1.7)); d*=.82+.06*taps; }
        }
        for(var e:cut(p,a,b,action==3 && meter==2?2.45:note.width(),d)) {
            if(action==1) slow(e,awake?36:21,2);
            if(action==3 && meter<2) shove(e,new Vec3(0,.7,0));
            if(action==10 && held) meter=Math.min(2,meter+1);
        }
        if(action==3) meter=0;
    }
    @Override int gauge() { return meter; }
}
