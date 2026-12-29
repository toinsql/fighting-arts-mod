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

final class Form34 extends AtlasSkills {
    Form34(School s) { super(s); }
    int part,heat;
    Vec3 direction;
    @Override void special(ServerPlayer p) { part=(part+1)%3; zone(p,chest(p),1+part*.42,9); }
    @Override void jump(ServerPlayer p) { propel(p,(direction==null?forward(p):direction).scale(1.13).add(0,part==0?.47:.1,0)); }
    @Override void command(ServerPlayer p,int t) { special(p); }
    @Override void passive(ServerPlayer p,long now) {
        super.passive(p,now);
        if(anchor!=null && now%5==0 && visible(p,anchor,12)) {
            trace(p,anchor,anchor.add(direction.scale(2)));
            for(var e:around(p,anchor,1.24)) {
                if(part==0) shove(e,new Vec3(0,.86,0));
                if(part==1) slow(e,20,2);
                if(part==2) shove(e,direction.scale(.82));
            }
        }
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        if(action==10 && ++heat>=3) { heat=0; special(p); }
        if(action==1 && anchor!=null) direction=forward(p);
        if(action==2 || action==6) { direction=forward(p); place(p,b,action==6?160:80); return; }
        if(action==3) { heat=0; meter=1; zone(p,a,3,14); return; }
        if(action==5 && anchor!=null) { cut(p,anchor,a,1,d); anchor=null; return; }
        if(action==7) {
            if(part==0) { propel(p,forward(p).scale(1.55).add(0,1,0)); buff(p,MobEffects.SLOW_FALLING,40,0); burst(p,center,4,d); }
            if(part==1) { propel(p,forward(p).scale(1.44)); for(var e:cut(p,a,b,2,d)) shove(e,forward(p).scale(1.3)); }
            if(part==2) cut(p,visible(p,anchor,10)?anchor:a,point(p,14),1.25,d);
            return;
        }
        if(meter==1) { d*=1.35; meter=0; }
        cut(p,a,b,note.width(),d);
    }
    @Override int gauge() { return part+1; }
}
