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
        if(action==2 && t==1) brace(p,12);
        if(action==7 && taps==0 && t%4==0) {
            locked=p.getLookAngle();
            sign(p,40,5,chest(p),point(p,30));
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==7 && taps>0) { for(var e:burst(p,a,4,d)) shove(e,new Vec3(0,1.12,0)); return; }
        if(action==3) { mirror=a; propel(p,new Vec3(0,.9,0)); zone(p,a,2,16); }
        if(action==6) { buff(p,MobEffects.SLOW_FALLING,60,0); buff(p,MobEffects.JUMP,60,2); zone(p,a,2,40); return; }
        if(action==5 && visible(p,mirror,15)) { a=mirror; mirror=null; }
        if(action==1 || action==10) b=point(p,length);
        for(var e:cut(p,a,b,note.width(),d)) {
            if(action==1 && pos(e).distanceTo(b)<1.2) { stun(p,e,9,false); mirror=a; }
            if(action==2) shove(e,side(p).scale(.65));
        }
    }
    @Override int gauge() { return length; }
}
