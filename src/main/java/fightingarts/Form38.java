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

final class Form38 extends AtlasSkills {
    Form38(School s) { super(s); }
    int spin=1;
    Vec3 wind;
    int heat;
    @Override void special(ServerPlayer p) { spin=-spin; }
    @Override void jump(ServerPlayer p) { buff(p,MobEffects.SLOW_FALLING,48,0); propel(p,forward(p).scale(.88).add(0,.64,0)); }
    @Override void command(ServerPlayer p,int t) { spin=-spin; }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(anchor!=null && now%4==0) {
            trace(p,anchor,anchor.add(wind.scale(5)));
            for(var arrow:arrows(p,anchor,4)) redirect(p,arrow,arrow.getDeltaMovement().normalize().add(wind.scale(.48)));
            for(var e:around(p,anchor,3)) shove(e,wind.scale(.15));
        }
    }
    @Override void prepare(ServerPlayer p,int t) {
        super.prepare(p,t);
        if(action==7 && t==0) heat=0;
        if(action==7 && t%4==0) {
            if(held && ++heat>=14) { release(p); return; }
            center=chest(p);
            Vec3 gate=forward(p).yRot(t*.081f*spin);
            sign(p,63,5,center,gate);
            for(var e:around(p,chest(p),5)) {
                Vec3 v=pos(e).subtract(center);
                if(v.length()>2.3 && v.normalize().dot(gate)<.84 && Bodies.sees(p,e)) shove(e,v.normalize().yRot(spin*1.57f).scale(.21));
            }
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==10) { meter=Math.min(3,meter+1+charge/8); if(p.isShiftKeyDown()) spin=-1; else spin=1; }
        if(action==5) { wind=forward(p); place(p,b,100); return; }
        if(action==6) {
            for(var arrow:arrows(p,a,4+meter)) {
                Vec3 orbit=a.subtract(arrow.position()).normalize().yRot(spin*.65f);
                redirect(p,arrow,orbit);
            }
            p.clearFire(); for(var e:burst(p,a,4+meter,d)) gather(e,a); meter=0; return; }
        if(action==7) {
            if(heat>=14) { zone(p,a,5,12); return; }
            Vec3 gate=forward(p).yRot(kit.impact()*.081f*spin);
            Vec3 start=a.add(gate.scale(2.35));
            cut(p,start,clip(p,start,start.add(gate.scale(10))).getLocation(),1.6,d);
            return;
        }
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==1) shove(e,forward(p).scale(spin*(.53+.15*meter)));
            if(action==3) stun(p,e,5+meter*2,false);
        }
        if(action==3) meter=0;
    }
    @Override int gauge() { return meter; }
}
