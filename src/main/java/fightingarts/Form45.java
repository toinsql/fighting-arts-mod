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
    long expires;
    boolean trap;
    int crank,rail,orders;
    long crankAt,cartAt;
    Vec3 cartStart,cartEnd;
    @Override boolean breakAt(ServerPlayer p,java.util.function.Predicate<Vec3> test) {
        if(stand!=null && test.test(stand)) { stand=null; return true; }
        return pins.removeIf(test);
    }
    @Override boolean repeat(ServerPlayer p,int key,long now) {
        if(key!=1 || !awake || pins.isEmpty() || action==7 || pins.size()==3 || !spend(p,1)) return false;
        pins.add(point(p,14).lerp(chest(p),.025)); trace(p,pins.getFirst(),pins.getLast()); return true;
    }
    @Override void control(ServerPlayer p,int key,int age) {
        super.control(p,key,age);
        if(key!=8 || action!=3 || age-crankAt<3 || age>10) return;
        crankAt=age; crank=Math.min(3,crank+1);
        sound(p,chest(p),SoundEvents.CHAIN_PLACE,.75f,1+crank*.16f);
    }
    @Override void prepare(ServerPlayer p,int age) {
        super.prepare(p,age);
        if(action==3 && age==0) { crank=0; crankAt=-3; }
        if(action==7 && age==0) { tower=0; orders=0; }
        if(action==7 && age%4==0) for(int i=0;i<3;i++) {
            if((orders&1<<i)!=0) continue;
            Vec3 from=mount(p,i);
            if(visible(p,from,19)) sign(p,i==tower%3?93:92,5,from,point(p,18).subtract(from).normalize());
        }
    }
    @Override void travel(ServerPlayer p,int age,double power) {
        if(action==4 && age<16 && !pins.isEmpty() && visible(p,pins.getLast(),18)) {
            Vec3 remaining=pins.getLast().subtract(chest(p));
            if(remaining.length()>1.5 && !p.isShiftKeyDown()) {
                if(age%2==0) propel(p,remaining.normalize().scale(.94));
                p.fallDistance=0; return;
            }
        }
        super.travel(p,age,power);
    }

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
        if(dual) from=from.add(side(p).scale((rail++%2==0?1:-1)*.28));
        Vec3 dir=to.subtract(from);
        for(int j=scatter?-1:0;j<=(scatter?1:0);j++) {
            Vec3 end=clip(p,from,from.add(dir.yRot(j*(action==7 && p.getDeltaMovement().horizontalDistance()<.03?.075f:.155f)))).getLocation();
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
        if(cartEnd!=null) {
            double k=(now-cartAt)/24.;
            if(k>=1 || clip(p,cartStart,cartEnd).getType()!=HitResult.Type.MISS) cartEnd=null;
            else {
                Vec3 cart=cartStart.lerp(cartEnd,k);
                if(now%2==0) sign(p,94,3,cart,cartEnd.subtract(cartStart).normalize());
                for(var item:p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(cart,cart).inflate(.85))) {
                    if(item.getItem().is(net.minecraft.world.item.Items.ARROW) && visible(p,item.position(),17))
                        item.setDeltaMovement(cartEnd.subtract(item.position()).normalize().scale(.6));
                }
            }
        }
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
        if(i<pins.size()) return pins.get(i);
        Vec3 top=origin.add(locked.yRot(1.5708f).multiply(1,0,1).normalize().scale((i-1)*2.6)).add(0,2,0);
        return clip(p,origin,top).getLocation().lerp(origin,.04);
    }
    @Override void command(ServerPlayer p,int t) {
        if(taps>=3) return;
        while((orders&1<<(tower%3))!=0) tower++;
        orders|=1<<(tower%3);
        bolt(p,mount(p,tower%3),point(p,18),power(p)*1.65);
        taps++; tower++;
    }
    @Override void strike(ServerPlayer p, SchoolScore.Beat note, Vec3 a, Vec3 b, double d) {
        switch(action) {
            case 10 -> {
                meter=Math.min(3,1+charge/(item(p).equals("heavy_crossbow")?9:6));
                bolt(p,stand!=null && p.isShiftKeyDown()?stand:a,b,d*(1+.16*meter));
            }
            case 1 -> {
                if(!spend(p,1)) return;
                if(pins.size()==3) pins.removeFirst();
                pins.add(b.lerp(a,.02)); cut(p,a,b,note.width(),d);
            }
            case 2 -> { trap=true; zone(p,pins.isEmpty()?b:pins.getLast(),1.6,14); }
            case 3 -> { meter=Math.max(1,crank); bolt(p,a,point(p,18),d*(.7+.15*meter)); }
            case 5 -> { stand=b.lerp(a,.025); expires=p.level().getGameTime()+160; }
            case 6 -> {
                cartAt=p.level().getGameTime();
                cartStart=pins.isEmpty()?b.lerp(a,.02):pins.getFirst();
                cartEnd=stand==null?a:stand;
                cut(p,cartStart,cartEnd,1.3,d);
            }
            case 7 -> {
                for(int i=0;i<3;i++) if((orders&1<<i)==0) bolt(p,mount(p,i),point(p,18),d/3);
                trap=true;
            }
        }
    }
    @Override int gauge() { return meter; }
}
