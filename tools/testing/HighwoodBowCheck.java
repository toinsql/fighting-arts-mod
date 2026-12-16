package fightingarts;

import com.mojang.blaze3d.platform.NativeImage;
import fightingarts.client.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import static fightingarts.Highwood.*;

final class HighwoodBowCheck {
    private static final Minecraft MC=Minecraft.getInstance();
    private static final Vec3 BASE=new Vec3(211.5,105,-290.5);
    private static volatile int tick=-1;
    private static final Set<String> captured=new LinkedHashSet<>();
    private static Cow target;
    private static int hits,pre=80;
    private static int credits;
    private static void clearField(ServerPlayer p) {
        for(var f:List.copyOf(HighwoodFlight.active.values())) f.abort();
        for(var b:BlockPos.betweenClosed(200,105,-303,222,108,-266))
            if(!p.level().isEmptyBlock(b)) p.level().setBlockAndUpdate(b,Blocks.AIR.defaultBlockState());
    }
    private static boolean done,webPass;
    private static void require(boolean ok,String message) {
        if(!ok) throw new AssertionError("FA-HIGHWOOD FAIL "+tick+" "+message);
    }
    static void install() {
        FixtureCommands.prepareAfterClearingKit(p->{
            var w=p.serverLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            w.setDayTime(6000);
            w.setWeatherParameters(10000,0,false,false);
            for(var b:BlockPos.betweenClosed(200,104,-303,222,119,-266))
                w.setBlockAndUpdate(b,b.getY()==104?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
            home(p);
            var recipe=w.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("fightingarts","highwood_quiver")).orElseThrow();
            var craft=net.minecraft.world.item.crafting.CraftingInput.of(3,3,List.of(
                    new ItemStack(Items.STRING),ItemStack.EMPTY,new ItemStack(Items.LEATHER),
                    new ItemStack(Items.LEATHER),ItemStack.EMPTY,new ItemStack(Items.LEATHER),
                    ItemStack.EMPTY,new ItemStack(Items.LEATHER),new ItemStack(Items.LEATHER)));
            require(recipe.value() instanceof net.minecraft.world.item.crafting.CraftingRecipe r &&
                    r.matches(craft,w) && r.assemble(craft,p.registryAccess()).is(QUIVER.get()),"recipe");
            var kit=StyleWeapons.of(p);
            var bow=new ItemStack(Items.BOW);
            bow.setDamageValue(10);
            bow.enchant(p.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(Enchantments.INFINITY),1);
            var quiver=new ItemStack(QUIVER.get());
            require(new StyleWeaponSlot(p,0).mayPlace(bow),"bow slot");
            kit.setItem(0,bow);
            require(new StyleWeaponSlot(p,1).mayPlace(quiver),"second slot");
            kit.setItem(1,quiver);
            List<ItemStack> all=new ArrayList<>();
            for(int i=0;i<6;i++) {
                ItemStack a=new ItemStack(i%3==0?Items.ARROW:i%3==1?Items.SPECTRAL_ARROW:Items.TIPPED_ARROW,16+i);
                if(a.is(Items.TIPPED_ARROW)) a.set(DataComponents.POTION_CONTENTS,
                        new net.minecraft.world.item.alchemy.PotionContents(i==2?net.minecraft.world.item.alchemy.Potions.POISON:net.minecraft.world.item.alchemy.Potions.SLOWNESS));
                a.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("group "+i));
                all.add(a);
            }
            var container=new net.minecraft.world.SimpleContainer(quiver,ItemStack.EMPTY);
            var slot=new net.minecraft.world.inventory.Slot(container,0,0,0);
            var cursor=net.minecraft.world.entity.SlotAccess.forContainer(container,1);
            var click=net.minecraft.world.inventory.ClickAction.SECONDARY;
            for(var item:all) {
                cursor.set(item.copy());
                require(QUIVER.get().overrideOtherStackedOnMe(quiver,cursor.get(),slot,click,p,cursor) && cursor.get().isEmpty(),"load stack");
            }
            cursor.set(new ItemStack(Items.ARROW,3));
            QUIVER.get().overrideOtherStackedOnMe(quiver,cursor.get(),slot,click,p,cursor);
            require(cursor.get().getCount()==3 && HighwoodQuiver.count(quiver)==111,"reject seventh stack");
            var sample=quiver.copy();
            container.setItem(0,sample);
            for(var item:all) {
                cursor.set(ItemStack.EMPTY);
                require(QUIVER.get().overrideOtherStackedOnMe(sample,cursor.get(),slot,click,p,cursor) &&
                        ItemStack.matches(cursor.get(),item),"take oldest stack");
            }
            require(HighwoodQuiver.plan(p,bow,sample,3)==null && HighwoodQuiver.count(quiver)==111,"reject empty volley");
            enchantments(p,bow);
            corridor(p);
            var tag=kit.serializeNBT(p.registryAccess());
            kit.clearContent(); kit.deserializeNBT(p.registryAccess(),tag);
            require(kit.highwood() && kit.visibleSlots()==2,"saved kit");
            for(int i=0;i<6;i++) require(ItemStack.matches(HighwoodQuiver.contents(bag(p)).get(i),all.get(i)),"saved stack "+i);
            require(HighwoodQuiver.plan(p,bow,bag(p),1).free(),"Infinity ordinary arrow");
            require(!HighwoodQuiver.plan(p,bow,bag(p),3).free(),"physical fan");
            for(int i=1;i<=2;i++) {
                var test=bag(p).copy();
                test.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(all.get(i))));
                require(!HighwoodQuiver.plan(p,bow,test,1).free(),"special arrow consumption");
            }
            int order=1|(2<<3)|(3<<6);
            require(Arrays.equals(assignment(order,8),new int[]{1,2,4,1,2,4,1,2}),"cycle");
            require(cost(assignment(order,8),false)==230 && cost(assignment(order,8),true)==270,"fan prices");
            require(cost(assignment(1|(3<<3),1),false)==50,"single pair");
            int six=0;
            for(int i=1;i<=6;i++) six=HighwoodSkills.toggle(six,i);
            require(cost(assignment(six,1),false)==150 && cost(assignment(six,3),false)==105,"all six");
            require(Highwood.duration("DRAWING",StyleMode.COMMON)==69 && Highwood.duration("AWAKENING",StyleMode.AWAKENED)==195,"holds");
            reset(p); tick=0;
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.BreakEvent e)->{
            if(e.getPos().equals(protectedPos)) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e)->{
            if(guest==null || e.getEntity()!=target || !(e.getSource().getEntity() instanceof ServerPlayer p)) return;
            if(e.getSource().getLocalizedDeathMessage(guest).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text &&
                    text.getKey().startsWith("death.attack.fightingarts.highwood_") && text.getArgs()[1].equals(p.getDisplayName()))
                lethal.add(text.getKey().substring(text.getKey().lastIndexOf('_')+1));
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,(PlayerTickEvent.Post e)->{
            if(tick>=0 && e.getEntity() instanceof ServerPlayer p && --pre<=0) run(p,++tick);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->{
            if(MC.player==null || tick<0 || done) return;
            MC.options.pauseOnLostFocus=false;
            if(MC.screen!=null) MC.setScreen(null);
            int t=tick;
            if(t>=1 && t<12) MC.player.yBodyRotO=MC.player.yBodyRot=MC.player.getYRot();
            renderRider();
            driveMovement(t);
            if(!StyleClient.isCinematic()) MC.options.setCameraType(t>=114 && t<156 || t>=405 && t<490 || t>=900 && t<=920 || t>=990 && t<1010 || t>=1045 && t<1067 || t>=1135 && t<1144 || t>=1151 && t<1159 || t>=1168 && t<1190 || t>=1202 && t<1214?
                    CameraType.FIRST_PERSON:t<=29 || t>=155 && t<195 || t>=492 && t<850 || t>920 && t<950 || t>=1010 && t<1045 || t>=1144 && t<1230?CameraType.THIRD_PERSON_BACK:CameraType.THIRD_PERSON_FRONT);
            if(t>=1073 && t<1083 && Highwood.clientWebPass.test(MC.player,BlockPos.containing(BASE.add(3,0,0)))) webPass=true;
            int scale=t>=530 && t<556?1:2;
            if(MC.options.guiScale().get()!=scale) { MC.options.guiScale().set(scale); MC.resizeDisplay(); }
            observe(t);
            if(t>=1360) {
                done=true;
                require(!StyleClient.attackMode(),"kit cleanup");
                require(webPass,"client temporary web exemption");
                require(captured.contains("signature"),"signature observed");
                System.out.println("FA-REVIEW PASS Highwood Bow "+captured);
                MC.stop();
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e)->{
            if(tick<714 || tick>=731) return;
            try {
                var wheel=HighwoodClient.class.getDeclaredMethod("selector",net.minecraft.client.gui.GuiGraphics.class);
                wheel.setAccessible(true);
                wheel.invoke(null,e.getGuiGraphics());
            } catch(ReflectiveOperationException ex) { throw new AssertionError(ex); }
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e)->render());
    }
    private static ItemStack bag(ServerPlayer p) { return StyleWeapons.of(p).getItem(1); }
    private static void reset(ServerPlayer p) { HighwoodSkills.reset(p); SantoryuSkills.debugReset(p); }
    private static void home(ServerPlayer p) {
        p.connection.teleport(BASE.x,BASE.y,BASE.z,0,0);
        p.setDeltaMovement(Vec3.ZERO); p.fallDistance=0;
    }
    private static void spawn(ServerPlayer p,double z) {
        if(target!=null) target.discard();
        target=EntityType.COW.create(p.serverLevel());
        target.setNoAi(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        target.setHealth(500); target.setPos(BASE.add(0,0,z));
        p.serverLevel().addFreshEntity(target);
    }
    static int hits(ServerPlayer p) {
        try {
            var method=SantoryuSkills.class.getDeclaredMethod("combat",ServerPlayer.class);
            method.setAccessible(true); var c=method.invoke(null,p);
            var field=c.getClass().getDeclaredField("awakeningHits"); field.setAccessible(true); return field.getInt(c);
        } catch(Exception e) { throw new AssertionError(e); }
    }
    private static void corridor(ServerPlayer p) {
        var w=p.serverLevel();
        var cows=new ArrayList<Cow>();
        for(int x:new int[]{1,3}) {
            var mob=EntityType.COW.create(w);
            mob.setPos(BASE.add(x,0,0)); mob.setNoAi(true);
            w.addFreshEntity(mob); cows.add(mob);
        }
        for(int x:new int[]{-5,5}) for(int y=0;y<4;y++)
            w.setBlockAndUpdate(BlockPos.containing(BASE.add(x,y,0)),Blocks.STONE.defaultBlockState());
        for(int max:new int[]{3,12}) {
            var path=new HighwoodFlight.Path(BASE.add(0,1,0),new Vec3(1.8,0,0),max,null);
            int n=0;
            var contacts=new ArrayList<Integer>();
            for(int i=0;i<180 && !path.done;i++) for(var leg:path.step(p)) {
                if(leg.rebound()) {
                    if(n==0) require(path.velocity.x<0 && Math.abs(leg.to().x-216)<.001,"reflected face");
                    n++;
                }
                if(leg.enemy()!=null) contacts.add(cows.indexOf(leg.enemy()));
            }
            require(n==max && path.done && path.remaining==0,"bounce limit "+n);
            require(contacts.size()>=4 && contacts.subList(0,4).equals(List.of(0,1,1,0)),"pass dedup "+contacts);
        }
        cows.forEach(Cow::discard);
        for(int x:new int[]{-5,5}) for(int y=0;y<4;y++)
            w.setBlockAndUpdate(BlockPos.containing(BASE.add(x,y,0)),Blocks.AIR.defaultBlockState());
    }
    private static ServerPlayer guest;
    private static net.minecraft.client.player.RemotePlayer standIn;
    private static volatile Vec3 guestPosition;
    private static void renderRider() {
        var at=guestPosition;
        if(at==null) {
            if(standIn!=null) standIn.discard();
            standIn=null;
            return;
        }
        if(standIn==null) {
            standIn=new net.minecraft.client.player.RemotePlayer(MC.level,guest.getGameProfile());
            standIn.setId(-4265); standIn.moveTo(at.x,at.y,at.z,180,0);
            MC.level.addEntity(standIn);
        }
        standIn.setPos(at);
    }
    private static void clearFireNearRope(ServerPlayer p) {
        for(var b:BlockPos.betweenClosed(BlockPos.containing(BASE).offset(-7,0,-6),BlockPos.containing(BASE).offset(7,2,5)))
            if(p.level().getBlockState(b).is(net.minecraft.tags.BlockTags.FIRE)) p.level().removeBlock(b,false);
    }
    private static void sharing(ServerPlayer p) {
        var w=p.serverLevel();
        var block=BlockPos.containing(BASE.add(0,8,3));
        w.setBlockAndUpdate(block,Blocks.STONE.defaultBlockState());
        var anchor=block.getCenter().add(0,-.85,0);
        var r=new HighwoodRopes.Rope(900,w,p.getUUID(),block,anchor,7,w.getGameTime()+42);
        HighwoodRopes.ropes.add(r); HighwoodRopes.send(r,25);
        guest.moveTo(BASE.x,BASE.y+3,BASE.z,0,0);
        HighwoodRopes.input(guest,ATTACH);
        HighwoodRopes.input(p,ATTACH);
        var top=HighwoodRopes.riders.get(guest);
        var bottom=HighwoodRopes.riders.get(p);
        require(top!=null && bottom!=null && top.rope==r && bottom.rope==r && bottom.at>top.at+1.85,"shared rope");
        require(!HighwoodRopes.space(r,p,top.at+.17) && !HighwoodRopes.space(r,guest,bottom.at),"no passing");
        guestPosition=anchor.add(0,-top.at-1.3,0);
        guest.setPos(guestPosition);
        HighwoodRopes.input(guest,DOWN); HighwoodRopes.input(p,UP);
    }
    private static void reactions(ServerPlayer p) {
        var level=p.serverLevel();
        var point=BASE.add(0,0,-17);
        var center=BlockPos.containing(point);
        var area=new net.minecraft.world.phys.AABB(point,point).inflate(11);
        var masks=new ArrayList<Integer>();
        for(int bits=1;bits<64;bits++) if(Integer.bitCount(bits)<=2) masks.add(bits);
        masks.addAll(List.of(FIRE|ICE|WIND,ICE|WIND|LIGHTNING|WEB,63));
        for(boolean full:new boolean[]{false,true}) for(int mask:masks) {
            for(var b:BlockPos.betweenClosed(center.offset(-9,-1,-9),center.offset(9,1,9))) {
                var state=b.getY()==104?Blocks.BEDROCK.defaultBlockState():Blocks.AIR.defaultBlockState();
                if(level.getBlockState(b)!=state) level.setBlockAndUpdate(b,state);
            }
            // Keep the surface stable while comparing impulses and the damage budget.
            var victim=EntityType.COW.create(level);
            victim.setNoAi(true); victim.setPos(point);
            victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500); victim.setHealth(500);
            level.addFreshEntity(victim);
            HighwoodEffects.impact(p,point,victim,mask,full,new Vec3(0,0,1));
            String id=mask+" full="+full;
            if((mask&ICE)!=0) require(victim.getTicksFrozen()>0 && !victim.isOnFire(),"cold "+id);
            if((mask&WIND)!=0) require(Math.abs(victim.getDeltaMovement().y-(full?1.5:1.19))<.001,"impulse "+id);
            if((mask&BLAST)!=0) require(victim.getHealth()<500 && victim.getHealth()>365,"blast budget "+id);
            else if((mask&3)==3) require(victim.getHealth()==494,"single steam "+id);
            if(mask==WEB) require(level.getBlockState(center).is(Blocks.COBWEB),"placed web "+id+" state="+level.getBlockState(center));
            var mobs=level.getEntitiesOfClass(net.minecraft.world.entity.monster.CaveSpider.class,area,
                    e->e.getTags().contains("highwood_spider"));
            require(mobs.size()==(full && (mask&WEB)!=0?8:0),"spider count "+id+" "+mobs.size());
            mobs.forEach(e->e.discard());
            level.getEntitiesOfClass(net.minecraft.world.entity.LightningBolt.class,area,
                    e->e.getTags().contains("highwood_bolt")).forEach(e->e.discard());
            victim.discard();
        }
        System.out.println("FA-HIGHWOOD 48 elemental cases passed");
    }
    private static Object field(Object owner,String name) {
        try {
            var f=owner.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(owner);
        } catch(ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void enchantments(ServerPlayer p,ItemStack original) {
        var kit=StyleWeapons.of(p);
        var enchant=p.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var bow=new ItemStack(Items.BOW);
        bow.setDamageValue(17);
        for(var id:List.of(Enchantments.MENDING,Enchantments.FLAME,Enchantments.POWER,Enchantments.PUNCH))
            bow.enchant(enchant.getOrThrow(id),1);
        kit.setItem(0,bow);
        var orb=new net.minecraft.world.entity.ExperienceOrb(p.serverLevel(),p.getX(),p.getY(),p.getZ(),2);
        p.takeXpDelay=0;
        orb.playerTouch(p);
        require(bow.getDamageValue()==13,"equipped Mending "+bow.getDamageValue());
        var path=HighwoodFlight.launch(p,16,0,1,0,null);
        var shot=new HighwoodFlight(p,path,bow,new ItemStack(Items.ARROW),0,false,false,false,"basic");
        var arrow=(net.minecraft.world.entity.projectile.AbstractArrow)field(shot,"arrow");
        require(arrow.isOnFire() && arrow.getWeaponItem()!=null,"Flame from actual bow");
        var cow=EntityType.COW.create(p.serverLevel());
        var source=p.damageSources().arrow(arrow,p);
        require(net.minecraft.world.item.enchantment.EnchantmentHelper.modifyDamage(p.serverLevel(),bow,cow,source,2)>2 &&
                net.minecraft.world.item.enchantment.EnchantmentHelper.modifyKnockback(p.serverLevel(),bow,cow,source,0)>0,"Power and Punch");
        shot.abort();
        kit.setItem(0,original);
    }
    private static void cleanupHooks(ServerPlayer p) {
        var original=StyleService.current(p);
        HighwoodSkills.input(p,1);
        HighwoodSkills.input(p,DRAW);
        StyleService.dimension(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent(
                p,net.minecraft.world.level.Level.NETHER,p.level().dimension()));
        var current=HighwoodSkills.state(p);
        require(current.action==0 && !current.fan && StyleService.current(p).mode()==original.mode(),"dimension handler");
        HighwoodSkills.input(p,20);
        require(current.order!=0,"select before logout");
        StyleService.logout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(p));
        require(StyleService.current(p)==null,"logout");
        StyleService.login(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(p));
        require(StyleService.current(p).mode()==original.mode() && HighwoodSkills.state(p).order==0,"restore mode");
        StyleService.death(new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(p,p.damageSources().drown()));
        require(StyleService.current(p)==null,"death handler");
        StyleService.toggle(p,StyleMode.SIMPLE);
    }
    private static void playerMessages(ServerPlayer p) {
        for(var key:List.of("basic","fan","bounce","rain","burn","smoke","steam","ice","wind",
                "shock","lightning","blast","spider","supreme","trail","awakening")) {
            var original=p.damageSources().playerAttack(p);
            var source=StyleWeaponEffects.source(StyleDeathMessage.source(original,"highwood_"+key),List.of(StyleWeapons.of(p).getItem(0)));
            require(source.getLocalizedDeathMessage(guest).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text &&
                    text.getKey().equals("death.attack.fightingarts.highwood_"+key) && text.getArgs().length==2 &&
                    text.getArgs()[0].equals(guest.getDisplayName()) && text.getArgs()[1].equals(p.getDisplayName()) &&
                    source.getEntity()==p && source.typeHolder()==original.typeHolder(),"localized "+key);
        }
    }
    private static void markBoundary(ServerPlayer p,long now) {
        spawn(p,9);
        var state=HighwoodSkills.state(p);
        state.mark=now+1;
        require(HighwoodFlight.aim(p)==target,"aim for mark");
        state.fan=true;
        state.bounce=true;
        state.nocked=true;
        state.pose(DRAW,now-16);
        HighwoodSkills.input(p,RELEASE);
        var marked=List.copyOf(HighwoodFlight.active.values());
        require(marked.size()==3,"marked fan");
        state.nocked=true; state.pose(DRAW,now-16);
        state.mark=now;
        HighwoodSkills.input(p,RELEASE);
        require(HighwoodFlight.active.size()==4,"cutoff single");
        for(var f:HighwoodFlight.active.values()) {
            var path=(HighwoodFlight.Path)field(f,"path");
            require(field(path,"target")== (marked.contains(f)?target:null),"lock at launch");
        }
        clearField(p); target.discard();
    }
    private static final BlockPos WEB_TEST=BlockPos.containing(BASE.add(0,0,-22));
    private static Cow rainVictim,webVictim;
    private static final Set<String> lethal=new HashSet<>();
    private static BlockPos protectedPos;
    private static int spiders(ServerPlayer p) {
        return p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.CaveSpider.class,
                new net.minecraft.world.phys.AABB(WEB_TEST).inflate(12),e->e.getTags().contains("highwood_spider")).size();
    }
    private static void webTest(ServerPlayer p) {
        var level=p.serverLevel();
        for(var b:BlockPos.betweenClosed(WEB_TEST.offset(-5,-1,-5),WEB_TEST.offset(5,4,5)))
            level.setBlockAndUpdate(b,b.getY()==104?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
        HighwoodEffects.impact(p,Vec3.atBottomCenterOf(WEB_TEST),null,WEB,true,Vec3.ZERO);
        require(level.getBlockState(WEB_TEST).is(Blocks.COBWEB) && spiders(p)==8,"awake web");
        require(HighwoodEffects.spare(level,WEB_TEST,p),"archer exempt");
        var pet=EntityType.WOLF.create(level); pet.tame(p);
        require(!Highwood.valid(p,pet) && HighwoodEffects.spare(level,WEB_TEST,pet),"pet exempt");
        level.setBlockAndUpdate(WEB_TEST.east(),Blocks.GOLD_BLOCK.defaultBlockState());
    }
    private static void eligibility(ServerPlayer p) {
        var level=p.serverLevel();
        var ally=EntityType.COW.create(level);
        var board=level.getScoreboard();
        var old=p.getTeam();
        var group=board.addPlayerTeam("highwood_test");
        try {
            board.addPlayerToTeam(p.getScoreboardName(),group);
            board.addPlayerToTeam(ally.getScoreboardName(),group);
            require(!valid(p,ally) && HighwoodEffects.spare(level,WEB_TEST,ally),"allied web");
            boolean enabled=p.server.isPvpAllowed();
            try {
                p.server.setPvpAllowed(false);
                require(!valid(p,guest),"PvP disabled");
            } finally { p.server.setPvpAllowed(enabled); }
        } finally {
            board.removePlayerTeam(group);
            if(old!=null) board.addPlayerToTeam(p.getScoreboardName(),old);
        }
    }
    private static void terrain(ServerPlayer p) {
        var level=p.serverLevel();
        // Run on a separate platform so the combined fire/web case cannot
        // immediately fill an excavated block with another hazard.
        protectedPos=WEB_TEST.offset(21,0,0);
        for(var b:BlockPos.betweenClosed(protectedPos.offset(-2,-1,-2),protectedPos.offset(2,2,2)))
            level.setBlockAndUpdate(b,b.getY()==104?Blocks.BEDROCK.defaultBlockState():Blocks.AIR.defaultBlockState());
        var neighbor=protectedPos.west();
        var point=Vec3.atBottomCenterOf(protectedPos);
        level.setBlockAndUpdate(protectedPos,Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(neighbor,Blocks.DIRT.defaultBlockState());
        HighwoodEffects.impact(p,point,null,BLAST,true,Vec3.ZERO);
        require(level.getBlockState(protectedPos).is(Blocks.DIRT) && level.isEmptyBlock(neighbor),"blast protection "+level.getBlockState(protectedPos)+" / "+level.getBlockState(neighbor));
        require(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(neighbor).inflate(2),e->e.getItem().is(Items.DIRT)).isEmpty(),"debris created no item");
        protectedPos=null;
    }
    private static void actualDamage(ServerPlayer p) {
        spawn(p,5);
        HighwoodEffects.impact(p,target.position(),target,WIND,true,Vec3.ZERO);
        int hitsBefore=hits(p);
        target.hurt(target.damageSources().fall(),8);
        require(target.getHealth()==486 && hitsBefore==hits(p),"one 1.75x fall, no credit "+target.getHealth());
        target.invulnerableTime=0;
        target.hurt(target.damageSources().fall(),8);
        require(target.getHealth()==478,"no multiplier on next fall");
        spawn(p,5); target.setHealth(1);
        HighwoodEffects.ignite(p,target,100);
        HighwoodSkills.input(p,3);
        target.hurt(target.damageSources().onFire(),2);
        require(lethal.contains("burn"),"lethal burn after another action");
        spawn(p,5); target.setHealth(1);
        HighwoodEffects.impact(p,target.position(),target,FIRE|ICE,false,Vec3.ZERO);
        require(lethal.contains("steam"),"lethal mixed effect");
        target.discard();
    }
    private static void driveMovement(int t) {
        if(t<1134 || t>1251) return;
        var o=MC.options;
        o.keyUp.setDown(t>=1136 && t<1166 || t>=1210 && t<1230);
        o.keySprint.setDown(t>=1151 && t<1166);
        o.keyShift.setDown(t>=1168 && t<1182);
        o.keyJump.setDown(t>=1186 && t<1189);
        o.keyUse.setDown(t>=1170 && t<1182);
    }
    private static void sightTests(ServerPlayer p) {
        var block=BlockPos.containing(BASE.add(0,1,5));
        var level=p.serverLevel();
        level.setBlockAndUpdate(block,Blocks.AIR.defaultBlockState());
        var enemy=EntityType.COW.create(level);
        enemy.setNoAi(true); enemy.setPos(BASE.add(0,0,10));
        level.addFreshEntity(enemy);
        var guided=HighwoodFlight.launch(p,16,0,1,0,enemy);
        var straight=HighwoodFlight.launch(p,16,0,1,0,null);
        level.setBlockAndUpdate(block,Blocks.STONE.defaultBlockState());
        int contacts=0;
        for(int i=0;i<10 && !guided.done;i++) for(var leg:guided.step(p))
            if(leg.enemy()==enemy) contacts++;
        for(int i=0;i<10 && !straight.done;i++) straight.step(p);
        require(contacts==1 && straight.done && straight.pos.z<enemy.getZ(),"guided around cover, ordinary hit wall "+guided.pos);
        enemy.discard();
        level.setBlockAndUpdate(block,Blocks.AIR.defaultBlockState());
    }
    private static void limitedAmmo(ServerPlayer p,long now) {
        var quiver=bag(p);
        var saved=quiver.get(DataComponents.CONTAINER);
        quiver.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.ARROW,2))));
        var state=HighwoodSkills.state(p);
        state.nocked=true; state.fan=true; state.pose(DRAW,now-16);
        int energy=SantoryuSkills.energy(p),wear=StyleWeapons.of(p).getItem(0).getDamageValue();
        HighwoodSkills.input(p,RELEASE);
        require(state.fan && state.ready[1]==0 && energy==SantoryuSkills.energy(p) && HighwoodQuiver.count(quiver)==2 &&
                wear==StyleWeapons.of(p).getItem(0).getDamageValue() && HighwoodFlight.active.isEmpty(),"insufficient physical arrows");
        quiver.set(DataComponents.CONTAINER,saved);
    }
    private static final List<Cow> conductors=new ArrayList<>();
    private static void branch(ServerPlayer p) {
        var level=p.serverLevel();
        var o=BASE.add(18,0,-20);
        for(var b:BlockPos.betweenClosed(BlockPos.containing(o).offset(-5,-1,-6),BlockPos.containing(o).offset(5,3,6)))
            level.setBlockAndUpdate(b,b.getY()==104 || b.getX()==(int)o.x+2 ? Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
        for(var point:List.of(o,o.add(0,0,4),o.add(0,0,-4),o.add(4,0,0))) {
            var cow=EntityType.COW.create(level);
            cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            cow.setHealth(100); cow.setNoAi(true); cow.setPos(point);
            level.addFreshEntity(cow);
            conductors.add(cow);
        }
        // Isolate the branching stage from the vanilla bolt's independent radius.
        try {
            var method=HighwoodEffects.class.getDeclaredMethod("chain",ServerPlayer.class,Vec3.class,List.class);
            method.setAccessible(true);
            method.invoke(null,p,o,List.of(conductors.getFirst()));
        } catch(ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void hook(ServerPlayer p,int length,boolean full,boolean homing) {
        var arrow=HighwoodRopes.launch(p,length,full,homing);
        for(int i=0;i<17;i++) HighwoodRopes.advance(arrow);
    }
    private static void ropes(ServerPlayer p) {
        var w=p.serverLevel();
        for(int n=0;n<13;n++) hook(p,7,true,false);
        var placed=List.copyOf(HighwoodRopes.ropes);
        require(placed.size()==12 && placed.getLast().length()==7 && placed.getLast().expires()==w.getGameTime()+12000,"full cap and expiry");
        w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,5)),Blocks.AIR.defaultBlockState());
        for(int z=5;z<=51;z++) w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,z)),
                z==51?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
        hook(p,0,false,false);
        require(placed.equals(HighwoodRopes.ropes),"50-block miss preserves older ropes");
        var ceiling=BlockPos.containing(BASE.add(0,8,0));
        w.setBlockAndUpdate(ceiling,Blocks.STONE.defaultBlockState());
        p.setXRot(-90);
        hook(p,6,false,false);
        p.setXRot(0);
        require(HighwoodRopes.ropes.size()==3 && HighwoodRopes.ropes.getLast().block().equals(ceiling) &&
                HighwoodRopes.ropes.getFirst()==placed.get(10),"horizontal anchor and lower cap");
        w.setBlockAndUpdate(ceiling,Blocks.AIR.defaultBlockState());
        w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,5)),Blocks.STONE.defaultBlockState());
    }
    private static net.minecraft.client.player.RemotePlayer observer;
    private static void observe(int t) {
        boolean blast=t>=804 && t<819, hook=t>=1243 && t<1256;
        if(!blast && !hook) {
            if(observer!=null) { MC.setCameraEntity(MC.player); MC.options.hideGui=false; observer=null; }
            return;
        }
        MC.options.setCameraType(CameraType.FIRST_PERSON);
        if(observer!=null) return;
        observer=new net.minecraft.client.player.RemotePlayer(MC.level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"ObserverQA"));
        Vec3 eye=BASE.add(blast?-16:-10,blast?5:3,blast?-6:1);
        observer.moveTo(eye.x,eye.y,eye.z,blast?-38:-62,blast?13:4);
        observer.yHeadRotO=observer.yHeadRot=observer.getYRot();
        MC.options.hideGui=true;
        MC.setCameraEntity(observer);
    }
    private static void revisions(ServerPlayer p) {
        var w=p.serverLevel();
        // Equal interpolated pose produces the same sight regardless of walking speed.
        p.setDeltaMovement(Vec3.ZERO);
        var idle=HighwoodFlight.launch(p,16,0,1,0,null);
        p.setDeltaMovement(.25,.35,.16);
        var moving=HighwoodFlight.launch(p,16,0,1,0,null);
        require(idle.pos.equals(moving.pos) && idle.velocity.equals(moving.velocity),"movement independent reticle");
        p.setDeltaMovement(Vec3.ZERO);
        require(Math.abs(idle.velocity.length()-4.35)<.001,"full charge speed");
        double start=idle.pos.z;
        for(int i=0;i<12 && !idle.done;i++) {
            idle.step(p);
            if(idle.pos.y<105) break;
        }
        require(idle.pos.z-start>33,"horizontal range at original ground height "+(idle.pos.z-start));
        // Move a live lock outside the radius. A nearer visible candidate should take over.
        spawn(p,8);
        var marked=HighwoodFlight.launch(p,16,0,1,0,target);
        var ordinary=HighwoodFlight.launch(p,16,0,1,0,null);
        var replacement=EntityType.COW.create(w);
        replacement.setNoAi(true); replacement.setPos(BASE.add(2,0,5));
        w.addFreshEntity(replacement);
        target.setPos(BASE.add(0,0,70));
        marked.steer(p,false); ordinary.steer(p,false);
        require(field(marked,"target")==replacement && field(ordinary,"target")==null,"range retarget, empty lock stays empty");
        replacement.discard(); target.discard();
        try {
            var wheel=HighwoodClient.class.getDeclaredMethod("wheelChoice",double.class,double.class);
            wheel.setAccessible(true);
            double[][] centers={{0,-66},{63,-33},{63,33},{0,66},{-63,33},{-63,-33},{0,0}};
            for(int i=0;i<centers.length;i++)
                require((int)wheel.invoke(null,centers[i][0],centers[i][1])==i,"wheel sector "+i);
            var hand=Class.forName("fightingarts.client.HighwoodModel").getDeclaredMethod("hand",StyleState.class,double.class);
            hand.setAccessible(true);
            var s=StyleService.current(p);
            require(!(boolean)hand.invoke(null,s,.3299) && (boolean)hand.invoke(null,s,.33),"bow transfer 0.33s");
        } catch(ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void verifySkill(ServerPlayer p,int key,long now) {
        var state=HighwoodSkills.state(p);
        state.grabStart=0;
        HighwoodSkills.input(p,key);
        require(state.grabStart==now && state.view(p).retrieval(now+2)>0,"flecha on skill "+key);
    }
    private static void run(ServerPlayer p,int t) {
        var s=StyleService.current(p);
        var w=p.serverLevel();
        long now=w.getGameTime();
        if(t>=100 && t<990) require(SantoryuSkills.energy(p)<=200,"energy cap");
        switch(t) {
            case 5 -> {
                guest=new net.neoforged.neoforge.common.util.FakePlayer(w,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"RiderQA"));
                playerMessages(p);
            }
            case 12 -> StyleService.toggle(p,StyleMode.SIMPLE);
            case 13 -> revisions(p);
            case 25 -> {
                require(s.style()==StyleId.HIGHWOOD && s.phase().equals("ACTIVE"),"simple");
                HighwoodSkills.input(p,1);
                require(!HighwoodSkills.state(p).fan,"simple gate");
                HighwoodSkills.input(p,4);
                require(HighwoodSkills.state(p).ready[4]==now+20,"simple hook cooldown");
                HighwoodSkills.input(p,DETACH);
            }
            case 32 -> { home(p); StyleService.toggle(p,StyleMode.COMMON); }
            case 35 -> { webTest(p); eligibility(p); }
            case 40 -> {
                spawn(p,6);
                HighwoodEffects.impact(p,target.position(),target,ICE,true,Vec3.ZERO);
                var victim=EntityType.COW.create(w);
                victim.setNoAi(true); victim.moveTo(Vec3.atBottomCenterOf(WEB_TEST));
                w.addFreshEntity(victim);
                webVictim=victim;
            }
            case 63 -> {
                require(target.getHealth()<=494,"rising crystal damage");
                require(w.getEntitiesOfClass(net.minecraft.world.entity.monster.CaveSpider.class,
                    webVictim.getBoundingBox().inflate(1.1),e->e.getTags().contains("highwood_spider") && e.onGround()).size()>0,"spiders reach trapped victim");
                webVictim.discard(); target.discard();
            }
            case 100 -> require(s.phase().equals("UPGRADING"),"hold tick 68");
            case 102 -> {
                require(s.phase().equals("ACTIVE") && s.mode()==StyleMode.COMMON,"upgrade");
                reset(p); verifySkill(p,1,now); HighwoodSkills.input(p,DRAW);
            }
            case 105 -> {
                HighwoodSkills.input(p,RELEASE);
                require(HighwoodSkills.state(p).fan && HighwoodQuiver.count(bag(p))==111,"early release");
                HighwoodSkills.input(p,DRAW); StyleDefense.setHeld(p,true);
                require(HighwoodSkills.state(p).action==0 && HighwoodSkills.state(p).fan,"guard cancel");
            }
            case 113 -> StyleDefense.setHeld(p,false);
            case 115 -> {
                HighwoodSkills.input(p,DRAW); CombatConsumables.setHeld(p,true);
                require(HighwoodSkills.state(p).action==0 && HighwoodSkills.state(p).fan,"Q cancel");
                CombatConsumables.setHeld(p,false);
            }
            case 121 -> { spawn(p,2.2); hits=hits(p); HighwoodSkills.input(p,DRAW); }
            case 131 -> {
                require(HighwoodSkills.state(p).action==DRAW && now-HighwoodSkills.state(p).start==10,"hit loop");
                require(HighwoodFlight.launch(p,10,0,1,0,null).velocity.length()<SHOT_SPEED,"still charging");
            }
            case 140 -> {
                HighwoodSkills.input(p,RELEASE); HighwoodSkills.input(p,RELEASE);
                require(HighwoodQuiver.count(bag(p))==108 && HighwoodSkills.state(p).ready[1]==now+300,"physical volley once");
            }
            case 144 -> {
                require(hits(p)==Math.min(65,hits+3) && target.getHealth()<490,"three hits "+hits+" -> "+hits(p)+" hp="+target.getHealth());
                target.discard(); HighwoodSkills.input(p,AIM);
                require(HighwoodSkills.state(p).action==FETCH,"early aim retrieval");
            }
            case 164 -> {
                require(HighwoodSkills.state(p).nocked,"new nock");
                reset(p);
                for(int k:new int[]{1,20,21,22,23}) verifySkill(p,k,now);
                HighwoodSkills.input(p,DRAW);
            }
            case 186 -> {
                SantoryuSkills.spendEnergy(p,190);
                HighwoodSkills.input(p,RELEASE);
                var a=HighwoodSkills.state(p);
                require(a.fan && a.order!=0 && a.ready[1]==0 && HighwoodQuiver.count(bag(p))==108,"atomic rejection");
                SantoryuSkills.debugReset(p); HighwoodSkills.input(p,DRAW);
            }
            case 190 -> {
                HighwoodSkills.input(p,RELEASE);
                var a=HighwoodSkills.state(p);
                require(a.ready[8]==now+240 && a.ready[10]==now+240 && a.ready[11]==0 && SantoryuSkills.energy(p)==95,"4t fan used elements");
            }
            case 198 -> {
                clearField(p);
                home(p); reset(p); SantoryuSkills.debugFillAwakening(p);
                StyleService.toggle(p,StyleMode.AWAKENED);
            }
            case 238 -> require(spiders(p)==0 && w.getBlockState(WEB_TEST).is(Blocks.COBWEB),"summon lifetime");
            case 392 -> require(s.phase().equals("AWAKENING"),"195 ticks hold");
            case 395 -> {
                require(s.phase().equals("ACTIVE") && s.mode()==StyleMode.AWAKENED,"awakened");
                home(p); reset(p); verifySkill(p,6,now);
                var a=HighwoodSkills.state(p);
                require(a.mark==now+600 && a.ready[6]==now+1800 && SantoryuSkills.energy(p)==100,"mark");
                for(int k:new int[]{1,20,21,22,3}) verifySkill(p,k,now);
                HighwoodSkills.input(p,DRAW);
            }
            case 412 -> {
                SantoryuSkills.debugReset(p);
                HighwoodSkills.input(p,RELEASE);
                require(HighwoodQuiver.count(bag(p))==105 && SantoryuSkills.energy(p)==200,"over cap preserved");
                HighwoodSkills.input(p,CLEAR);
                HighwoodSkills.state(p).pose(DRAW,now-16);
                HighwoodSkills.input(p,RELEASE);
                require(HighwoodQuiver.count(bag(p))==97 && SantoryuSkills.energy(p)==130,"eight physical cost");
            }
            case 418 -> {
                clearField(p);
                home(p); reset(p); spawn(p,9);
                w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,5)),Blocks.STONE.defaultBlockState());
                verifySkill(p,7,now); StyleService.toggle(p,StyleMode.AWAKENED);
                require(HighwoodSkills.state(p).action==7 && SantoryuSkills.energy(p)==75,"commitment");
            }
            case 477 -> require(HighwoodSkills.state(p).action==7 && target.getHealth()==500,"prepare 59");
            case 478 -> {
                require(HighwoodSkills.state(p).ready[7]==now+600 && target.getHealth()==436,"pierce 64 at release "+target.getHealth());
                require(!HighwoodSkills.busy(p),"action ends at t60");
            }
            case 493 -> {
                System.out.println("FA-HIGHWOOD free recoil "+(BASE.z-p.getZ()));
                require(Math.abs(BASE.z-p.getZ()-3)<.8,"free recoil");
                require(target.getHealth()==424,"dedup trail "+target.getHealth());
                target.discard(); home(p); reset(p);
                require(w.getBlockState(BlockPos.containing(BASE.add(0,1,5))).is(Blocks.STONE),"trail protects terrain");
                HighwoodSkills.input(p,LENGTH+7); verifySkill(p,4,now);
                require(!HighwoodRopes.riders.containsKey(p),"no pull before impact");
            }
            case 496 -> {
                require(p.isNoGravity() && (p.getDeltaMovement().z>1.2 || p.getZ()>BASE.z+1.2),"immediate awakened grapple "+p.getDeltaMovement());
                require(!HighwoodRopes.ropes.isEmpty() && HighwoodRopes.riders.containsKey(p),"block anchor");
            }
            case 501 -> {
                HighwoodSkills.input(p,DETACH);
                require(!HighwoodRopes.ropes.isEmpty() && !HighwoodRopes.riders.containsKey(p),"detached rope");
            }
            case 510 -> {
                w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,5)),Blocks.AIR.defaultBlockState());
                w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,20)),Blocks.STONE.defaultBlockState());
                home(p); reset(p); HighwoodSkills.input(p,20); HighwoodSkills.input(p,21);
                verifySkill(p,5,now);
                require(HighwoodSkills.state(p).rain.start==now+45 && SantoryuSkills.energy(p)==125,"rain cast");
            }
            case 554 -> {
                var rain=HighwoodSkills.state(p).rain;
                require(rain.index==0 && Arrays.equals(rain.cycle,new int[]{FIRE,ICE}),"rain delay and order");
                require(rain.center.distanceTo(BASE.add(0,1.6,20))<1,"aimed rain center");
            }
            case 555 -> {
                var a=HighwoodSkills.state(p);
                require(a.rain.index==12 && a.ready[8]==now+240 && a.ready[9]==now+240,"ordered emissions");
                var shots=HighwoodFlight.active.entrySet().stream().filter(e->field(e.getValue(),"kind").equals("rain"))
                        .sorted(Comparator.comparingDouble(e->e.getKey().getY())).toList();
                require(shots.size()==12,"rain cluster");
                for(int i=0;i<12;i++) {
                    var arrow=shots.get(i).getKey();
                    require((int)field(shots.get(i).getValue(),"mask")==(i>=5?0:(i&1)==0?FIRE:ICE) &&
                        arrow.position().subtract(a.rain.center).horizontalDistance()<=15.00001,"paid cycle "+i);
                }
                var first=shots.getFirst().getKey().position();
                rainVictim=EntityType.COW.create(w);
                rainVictim.setPos(first.add(0,-6,0)); rainVictim.setNoGravity(true); rainVictim.setNoAi(true);
                w.addFreshEntity(rainVictim);
                SantoryuSkills.spendEnergy(p,SantoryuSkills.energy(p));
            }
            case 558 -> {
                // Only passive regeneration can contribute.
                require(SantoryuSkills.energy(p)<3,"rain has no hit refund");
                SantoryuSkills.spendEnergy(p,SantoryuSkills.energy(p));
            }
            case 560 -> {
                require(rainVictim.getArrowCount()>0 && rainVictim.getHealth()<rainVictim.getMaxHealth(),"rain direct hit");
                rainVictim.discard();
                require(HighwoodFlight.active.values().stream().filter(f->field(f,"kind").equals("rain") && (int)field(f,"mask")==0).count()>=12,"unpaid basic group");
            }
            case 566 -> require(HighwoodSkills.state(p).rain.index==36,"fallback rain");
            case 639 -> require(w.isEmptyBlock(WEB_TEST) && w.getBlockState(WEB_TEST.east()).is(Blocks.GOLD_BLOCK),"expiry preserves edits");
            case 645 -> { home(p); clearFireNearRope(p); sharing(p); }
            case 650 -> {
                var ride=HighwoodRopes.riders.get(guest);
                require(ride!=null,"guest retained");
                guestPosition=ride.rope.anchor().add(0,-ride.at-1.3,0);
                guest.setPos(guestPosition);
                HighwoodRopes.input(guest,DOWN); HighwoodRopes.input(p,UP);
                p.connection.teleport(p.getX(),p.getY(),p.getZ(),45,-24);
            }
            case 670 -> {
                guestPosition=null;
                var top=HighwoodRopes.riders.get(guest);
                var bottom=HighwoodRopes.riders.get(p);
                require(top!=null && bottom!=null && bottom.at>=top.at+1.85,"climb separation");
                HighwoodRopes.detach(guest); HighwoodRopes.detach(p);
            }
            case 689 -> {
                require(HighwoodRopes.ropes.stream().noneMatch(r->r.id()==900),"rope expiry");
                w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,8,3)),Blocks.AIR.defaultBlockState());
                home(p);
            }
            case 690 -> branch(p);
            case 792 -> {
                for(int i=0;i<4;i++) {
                    var cow=conductors.get(i);
                    require(cow.getHealth()==(i==3?100:90),"five charges, clear branch, no crossing "+i+" hp="+cow.getHealth());
                    cow.discard();
                }
            }
            case 794 -> {
                require(HighwoodSkills.state(p).rain.index==720,"12 seconds of rain");
                System.out.println("FA-HIGHWOOD 720 successful rain spawns, paid cycle, direct hit, energy fallback");
            }
            case 795 -> require(HighwoodSkills.state(p).rain==null && HighwoodSkills.state(p).ready[5]==now+600,"rain ended cooldown");
            case 796 -> {
                require(s.awakeningEndsAt()-s.phaseStart()==StyleService.AWAKENED_TICKS,"standard duration");
                try {
                    var states=StyleService.class.getDeclaredField("STATES");
                    states.setAccessible(true);
                    var state=((Map<?,?>)states.get(null)).get(p.getUUID());
                    var end=state.getClass().getDeclaredField("awakeningEndsAt");
                    end.setAccessible(true); end.setLong(state,now+1);
                } catch(ReflectiveOperationException e) { throw new AssertionError(e); }
            }
            case 799 -> require(s.mode()==StyleMode.COMMON && HighwoodSkills.state(p).mark==0,"expiration");
            case 800 -> {
                for(var pos:BlockPos.betweenClosed(BlockPos.containing(BASE).offset(-20,0,-7),BlockPos.containing(BASE).offset(20,1,42)))
                    if(w.getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE)) w.removeBlock(pos,false);
                for(int y=0;y<=3;y++) w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,y,-2)),Blocks.STONE.defaultBlockState());
                HighwoodFlight.supreme(p,false);
            }
            case 815 -> {
                require(p.getZ()>BASE.z-1.5,"wall recoil");
                System.out.println("FA-HIGHWOOD stopped recoil "+(BASE.z-p.getZ()));
            }
            case 820 -> {clearField(p);reset(p); home(p); StyleService.toggle(p,StyleMode.COMMON);}
            case 840 -> { require(s==null,"exit"); StyleService.toggle(p,StyleMode.COMMON); }
            case 910 -> {
                clearField(p);
                require(s.phase().equals("ACTIVE"),"direct common");
                reset(p); HighwoodSkills.input(p,DRAW);
            }
            case 926 -> {
                HighwoodSkills.input(p,RELEASE);
                require(HighwoodQuiver.count(bag(p))==97,"infinity single");
                HighwoodSkills.input(p,DRAW);
                require(HighwoodSkills.state(p).action==FETCH,"left retrieval");
            }
            case 950 -> {
                require(HighwoodSkills.state(p).action==DRAW,"held draw");
                CombatDash.request(p,0,1);
                require(CombatDash.moving(p) && HighwoodSkills.state(p).action==DRAW,"dash compatibility");
            }
            case 955 -> { HighwoodSkills.input(p,1); SantoryuSkills.stun(p,3); }
            case 957 -> require(HighwoodSkills.state(p).action==0 && HighwoodSkills.state(p).fan,"stun preserves selection");
            case 960 -> home(p);
            case 962 -> {
                spawn(p,4); var v=target.position();
                HighwoodEffects.impact(p,v,target,FIRE,false,Vec3.ZERO);
                require(target.isOnFire(),"burn");
                HighwoodEffects.impact(p,v,target,ICE,false,Vec3.ZERO);
                require(!target.isOnFire() && target.getHealth()==494 && target.getTicksFrozen()>0,"thermal shock once");
                HighwoodEffects.impact(p,v,target,WIND,false,Vec3.ZERO);
                require(target.getDeltaMovement().y>1,"wind");
            }
            case 968 -> {
                spawn(p,6);
                HighwoodEffects.impact(p,target.position(),target,FIRE|ICE|WIND,false,Vec3.ZERO);
                require(!target.isOnFire() && target.getHealth()==494 && target.getTicksFrozen()>0,"combined thermal shock");
                require(HighwoodEffects.attribute(target,target.damageSources().fall()).getEntity()==p &&
                        HighwoodEffects.attribute(target,target.damageSources().fall()).getEntity()==null,"one attributed fall");
                var ordinary=target.damageSources().drown();
                require(HighwoodEffects.attribute(target,ordinary)==ordinary,"unrelated cause");
            }
            case 975 -> {
                spawn(p,8);
                HighwoodEffects.impact(p,target.position(),target,FIRE|BLAST,false,Vec3.ZERO);
                require(target.isOnFire() && target.getHealth()<500 && target.getHealth()>420,"single incendiary blast");
                var src=HighwoodEffects.attribute(target,target.damageSources().onFire());
                require(src.getEntity()==p && src.getLocalizedDeathMessage(guest).getString().contains("RiderQA"),"residual owner");
            }
            case 985 -> {
                clearField(p); home(p);
                spawn(p,8);
                var lock=HighwoodFlight.aim(p);
                require(lock==target,"acquire aimed target");
                w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,1,5)),Blocks.STONE.defaultBlockState());
                var guided=HighwoodFlight.launch(p,16,0,1,0,lock);
                var normal=HighwoodFlight.launch(p,16,0,1,0,null);
                require(guided.steer(p,false).subtract(normal.velocity).length()>.01,"steer at cover");
                target.discard();
                require(guided.steer(p,false).equals(normal.velocity),"lost lock");
                ropes(p);
                for(int n=0;n<4;n++) hook(p,0,false,false);
                var owned=HighwoodRopes.ropes.stream().filter(r->r.owner().equals(p.getUUID())).toList();
                require(owned.size()==3 && owned.getLast().length()<5,"adaptive length and cap");
                HighwoodRopes.detach(p);
                for(var r:owned) HighwoodRopes.remove(r);
            }
            case 990 -> {
                 clearField(p); reset(p); home(p);
                HighwoodSkills.input(p,20); HighwoodSkills.input(p,21); HighwoodSkills.input(p,22);
                HighwoodSkills.input(p,1); HighwoodSkills.input(p,DRAW);
            }
            case 1030 -> HighwoodSkills.input(p,RELEASE);
            case 1048 -> {
                home(p); reset(p);
                p.setDeltaMovement(.08,.42,0); p.hurtMarked=true;
            }
            case 1066 -> {
                clearField(p); home(p);
                HighwoodEffects.impact(p,BASE.add(3,0,0),null,WEB,false,Vec3.ZERO);
            }
            case 1070 -> {
                home(p); reset(p);
                HighwoodSkills.input(p,7);
                require(HighwoodSkills.state(p).action==0,"common gate");
                HighwoodSkills.input(p,DRAW);
            }
            case 1088 -> {
                HighwoodSkills.input(p,CANCEL); clearField(p); reset(p); home(p);
                sightTests(p); limitedAmmo(p,now); reset(p); markBoundary(p,now);
            }
            case 1091 -> {
                reset(p); home(p); spawn(p,4); target.setHealth(1);
                HighwoodSkills.input(p,DRAW);
            }
            case 1108 -> HighwoodSkills.input(p,RELEASE);
            case 1115 -> { require(lethal.contains("basic"),"lethal basic"); actualDamage(p); }
            case 1121 -> { reset(p); cleanupHooks(p); }
            case 1136 -> {
                require(s.phase().equals("ACTIVE") && s.mode()==StyleMode.SIMPLE,"simple after cleanup");
                home(p); clearField(p); reset(p);
            }
            case 1151 -> HighwoodSkills.input(p,DRAW);
            case 1167 -> { require(HighwoodSkills.state(p).action==DRAW,"sprinting draw"); home(p); }
            case 1178 -> require(HighwoodSkills.state(p).action==DRAW,"crouch and aim");
            case 1183 -> { home(p); HighwoodSkills.input(p,CANCEL); }
            case 1202 -> {
                home(p);
                for(var pos:BlockPos.betweenClosed(BlockPos.containing(BASE).offset(-2,0,-2),BlockPos.containing(BASE).offset(2,1,6)))
                    w.setBlockAndUpdate(pos,Blocks.WATER.defaultBlockState());
            }
            case 1207 -> HighwoodSkills.input(p,DRAW);
            case 1223 -> {
                require(p.isInWater() && HighwoodSkills.state(p).action==DRAW,"water draw");
                HighwoodSkills.input(p,CANCEL);
            }
            case 1231 -> { clearField(p); home(p); }
            case 1236 -> {
                home(p);
                for(int y=6;y<=8;y++) w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,y,10)),Blocks.OAK_LOG.defaultBlockState());
                p.connection.teleport(BASE.x,BASE.y,BASE.z,0,-30);
            }
            case 1239 -> {
                HighwoodRopes.launch(p,7,false,false);
                require(!HighwoodRopes.riders.containsKey(p),"arrow in flight");
            }
            case 1244 -> require(HighwoodRopes.riders.containsKey(p) && p.isNoGravity(),"grapple attached");
            case 1246 -> { HighwoodRopes.input(p,JUMP_OFF); require(!p.isNoGravity() && p.getDeltaMovement().y>.63,"jump release"); }
            case 1253 -> require(!HighwoodRopes.riders.containsKey(p) && !HighwoodRopes.ropes.isEmpty(),"released rope persists");
            case 1257 -> {
                for(int y=6;y<=8;y++) w.setBlockAndUpdate(BlockPos.containing(BASE.add(0,y,10)),Blocks.AIR.defaultBlockState());
                home(p); reset(p); HighwoodSkills.input(p,DRAW);
            }
            case 1273 -> HighwoodSkills.input(p,RELEASE);
            case 1315 -> require(HighwoodSkills.state(p).action==RELEASE,"last hit_final tick");
            case 1316 -> require(HighwoodSkills.state(p).action==FETCH && !HighwoodSkills.state(p).nocked,"automatic flecha");
            case 1335 -> require(HighwoodSkills.state(p).action==0 && HighwoodSkills.state(p).nocked,"automatic nock");
            case 1340 -> {
                var slot=(StyleWeaponSlot)p.inventoryMenu.slots.stream().filter(slot0->slot0 instanceof StyleWeaponSlot wslot && wslot.position()==1).findFirst().orElseThrow();
                var stack=HighwoodQuiver.contents(bag(p)).getFirst().copyWithCount(1);
                int before=HighwoodQuiver.count(bag(p));
                p.inventoryMenu.setCarried(stack);
                p.inventoryMenu.clicked(slot.index,1,net.minecraft.world.inventory.ClickType.PICKUP,p);
                require(slot.locked() && p.inventoryMenu.getCarried().isEmpty() && HighwoodQuiver.count(bag(p))==before+1,"combat reload");
                System.out.println("FA-HIGHWOOD immediate pull, retained line and automatic retrieval passed");
                HighwoodSkills.input(p,DRAW);
            }
            case 1341 -> StyleWeapons.of(p).clearContent();
            case 1346 -> {
                require(s==null,"invalid kit");
                reactions(p);
            }
            case 1349 -> { require(HighwoodRopes.riders.isEmpty(),"no dangling riders"); terrain(p); System.out.println("FA-HIGHWOOD protected terrain and cleanup passed"); }
        }
    }
    private static void render() {
        if(MC.player==null || tick<1 || MC.screen!=null) return;
        if(CombatFeedbackClient.isSceneFrozen() && !captured.contains("signature")) {
            try {
                var field=Class.forName("fightingarts.client.CombatScreenPass").getDeclaredField("frozen");
                field.setAccessible(true);
                try(var image=Screenshot.takeScreenshot((com.mojang.blaze3d.pipeline.RenderTarget)field.get(null))) {
                    var palette=new HashSet<Integer>();
                    for(int y=0;y<image.getHeight();y++) for(int x=0;x<image.getWidth();x++)
                        palette.add(image.getPixelRGBA(x,y)&0xffffff);
                    require(palette.equals(Set.of(0x191e06,0x8ad6ff)),"signature palette "+palette.size());
                }
                capture("signature");
            } catch(ReflectiveOperationException ex) { throw new AssertionError(ex); }
        }
        for(int t:new int[]{8,15,17,20,23,26,52,55,71,108,117,131,137,141,150,174,181,191,199,208,214,216,228,250,252,254,288,293,310,315,321,327,340,357,391,398,410,436,475,479,481,485,489,492,495,499,507,509,541,557,574,610,647,657,663,721,800,805,810,815,880,923,934,955,970,977,1007,1023,1033,1051,1056,1061,1079,1140,1147,1156,1163,1176,1188,1191,1196,1212,1219,1241,1244,1247,1252,1323})
            if(tick>=t && tick<t+(t==23?7:4)) capture("t"+t);
    }
    private static void capture(String name) {
        if(!captured.add(name)) return;
        try(var image=Screenshot.takeScreenshot(MC.getMainRenderTarget())) {
            Files.createDirectories(Path.of("screenshots"));
            image.writeToFile(Path.of("screenshots",name+"-"+MC.options.getCameraType()+"-"+tick+".png"));
        } catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
    }
}
