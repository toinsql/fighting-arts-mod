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

final class Form45 extends AtlasSkills {
    Form45(School s) { super(s); }
    final List<Vec3> pins=new ArrayList<>();
    Vec3 stand;
    int tower;
    long expires,armed;
    boolean trap;
    String item(ServerPlayer p) { return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(StyleWeapons.of(p).getItem(0).getItem()).getPath(); }
    boolean spend(ServerPlayer p,int count) {
        if(p.getAbilities().instabuild) return true;
        var inv=p.getInventory();
        if(inv.countItem(net.minecraft.world.item.Items.ARROW)<count) return false;
        for(int i=0;i<36 && count>0;i++) {
            ItemStack stack=inv.getItem(i);
            if(stack.is(net.minecraft.world.item.Items.ARROW)) {
                int used=Math.min(stack.getCount(),count); stack.shrink(used); count-=used;
            }
        }
        return count==0;
    }
    void bolt(ServerPlayer p,Vec3 from,Vec3 to,double damage) {
        if(!visible(p,from,19)) return;
        String type=item(p);
        boolean scatter=type.equals("scatter_crossbow"), dual=type.equals("dual_crossbow");
        if(!spend(p,scatter?3:1)) { sound(p,chest(p),SoundEvents.STONE_STEP,.5f,2); return; }
        if(dual) from=from.add(side(p).scale((tower++%2==0?1:-1)*.28));
        Vec3 dir=to.subtract(from);
        for(int j=scatter?-1:0;j<=(scatter?1:0);j++) {
            Vec3 end=clip(p,from,from.add(dir.yRot(j*.155f))).getLocation();
            trace(p,from,end);
            final Vec3 start=from;
            var victims=new ArrayList<>(line(p,from,end,.36));
            victims.sort(java.util.Comparator.comparingDouble(e->pos(e).distanceToSqr(start)));
            int remaining=type.equals("heavy_crossbow") && meter==3?2:1;
            for(var e:victims) if(Bodies.sees(p,e) && hit(p,e,damage*(scatter?.45:dual?.6:1),action==10?"basic":""+action) && --remaining==0) break;
        }
    }
    @Override void special(ServerPlayer p) { tower=(tower+1)%3; }
    @Override void jump(ServerPlayer p) {
        Vec3 to=pins.isEmpty()?point(p,4):pins.getLast();
        propel(p,to.subtract(chest(p)).normalize().scale(1.28).add(0,.28,0));
    }
    @Override void passive(ServerPlayer p,long now) {
        if(now>expires) stand=null;
        pins.removeIf(v->v.distanceTo(chest(p))>19);
        if(now%8==0) {
            if(stand!=null) sign(p,51,9,stand,forward(p));
            for(var v:pins) sign(p,52,9,v,stand==null?chest(p):stand);
        }
        if(trap && !pins.isEmpty()) {
            Vec3 at=pins.getLast();
            for(var e:line(p,at,stand==null?chest(p):stand,.42)) if(e.getDeltaMovement().horizontalDistance()>.13 && Bodies.sees(p,e)) {
                slow(e,32,2); trap=false; break;
            }
        }
    }
    Vec3 mount(ServerPlayer p,int i) {
        return i<pins.size()?pins.get(i):chest(p).add(side(p).scale(i%2==0?2:-2)).add(0,1,0);
    }
    @Override void command(ServerPlayer p,int t) {
        if(taps>=3) return;
        bolt(p,mount(p,tower%3),point(p,18),power(p)*1.65);
        taps++; tower++;
    }
    @Override void beginMove(ServerPlayer p,long now) {
        super.beginMove(p,now); if(action==10) armed=now;
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        switch(action) {
            case 10 -> {
                meter=held?Math.min(3,meter+1):1;
                bolt(p,stand!=null && p.isShiftKeyDown()?stand:a,b,d*(1+.16*meter));
            }
            case 1 -> {
                if(!spend(p,1)) return;
                if(pins.size()==3) pins.removeFirst();
                pins.add(b.lerp(a,.02)); cut(p,a,b,note.width(),d);
            }
            case 2 -> { trap=true; zone(p,pins.isEmpty()?b:pins.getLast(),1.6,14); }
            case 3 -> { meter=3; bolt(p,a,point(p,18),d); }
            case 5 -> { stand=b.lerp(a,.025); expires=p.level().getGameTime()+160; }
            case 6 -> { Vec3 end=pins.isEmpty()?b:pins.getFirst(); cut(p,stand==null?a:stand,end,1.3,d); }
            case 7 -> {
                for(int i=taps;i<3;i++) bolt(p,mount(p,i),point(p,18),d/3);
                trap=true;
            }
        }
    }
}
