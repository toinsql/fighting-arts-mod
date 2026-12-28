package fightingarts;

import com.mojang.blaze3d.platform.NativeImage;
import fightingarts.client.CombatFeedbackClient;
import fightingarts.client.StyleClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.client.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Real player inputs at the server boundary and rendered observations on the integrated client. */
final class KungFuCheck {
    private static final Minecraft MC=Minecraft.getInstance();
    private static final Vec3 BASE=new Vec3(211.5,105,-290.5);
    private static volatile int tick=-1;
    private static volatile boolean done, ready;
    private static volatile KungFu.Status client;
    private static final Set<String> captured=new HashSet<>();
    private static int frozen, frames, replays, originalScale=-1, warmup, waiting;
    private static boolean reported, heldTarget, releasedTarget, sawOrbit, cameraReturned;
    private static final Map<String,Long> hashes=new HashMap<>();
    private static String lastContact;
    private static Cow target;
    private static float hp;
    private static int energy;
    private static long entry;
    private static double atApex;

    static void install() {
        var receive=KungFu.status;
        KungFu.status=s->{receive.accept(s); if(MC.player!=null && MC.player.getUUID().equals(s.actor())) client=s;};
        FixtureCommands.prepareAfterClearingKit(p->{
            var w=p.serverLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
            w.setDayTime(6000);
            for(var b:BlockPos.betweenClosed(203,104,-298,220,119,-269))
                w.setBlockAndUpdate(b,b.getY()==104?Blocks.STONE.defaultBlockState():Blocks.AIR.defaultBlockState());
            home(p);
            var item=new ItemStack(KungFu.SCROLL.get());
            var slots=StyleWeapons.of(p);
            require(new StyleWeaponSlot(p,0).mayPlace(item),"scroll fits");
            slots.setItem(0,item);
            require(slots.visibleSlots()==1 && !new StyleWeaponSlot(p,1).mayPlace(new ItemStack(Items.IRON_SWORD)),"exclusive slot");
            var copy=new net.minecraft.nbt.CompoundTag();
            copy=slots.serializeNBT(p.registryAccess());
            slots.clearContent();
            slots.deserializeNBT(p.registryAccess(),copy);
            require(StyleService.hasKit(p),"saved scroll");
            p.getPersistentData().putBoolean("fightingarts_kungfu_fist",false);
            reset(p);
            tick=0;
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,(PlayerTickEvent.Post e)->{
            if(ready && tick>=0 && !done && e.getEntity() instanceof ServerPlayer p) run(p,++tick);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->{
            if(MC.player==null) return;
            // First chunk uploads on the software renderer can stall for seconds.
            // Wait for arrival and full local ticks before starting the fixed server timeline.
            if (!ready && tick == 0) {
                require(++waiting < 800, "arena did not load");
                if (MC.screen == null && MC.player.onGround() && MC.player.distanceToSqr(BASE)<4) {
                    if (++warmup >= 100) ready = true;
                } else warmup = 0;
            }
            MC.options.pauseOnLostFocus=false;
            if(tick>=925 && tick<995 && originalScale<0) {
                originalScale=MC.options.guiScale().get();
                MC.options.guiScale().set(1);
                MC.resizeDisplay();
            } else if(tick>=995 && originalScale>=0) {
                MC.options.guiScale().set(originalScale);
                MC.resizeDisplay();
                originalScale=-1;
            }
            if(MC.screen!=null) MC.setScreen(null);
            if(tick>=180 && tick<193 && fightingarts.client.KungFuClient.orbit(0)>0 && MC.gameRenderer.getMainCamera().getXRot() < -1
                    && MC.options.getCameraType()==CameraType.THIRD_PERSON_BACK) sawOrbit=true;
            if(tick>=201 && tick<213 && MC.options.getCameraType()==CameraType.THIRD_PERSON_FRONT) cameraReturned=true;
            if(tick>=511 && tick<533) MC.player.setXRot(-42);
            if(tick>=485 && tick<510 && client!=null && client.action()==6) {
                var victim=MC.level.getEntity(client.target());
                var key=MC.options.keyHotbarSlots[5];
                key.setDown(true);
                if(victim!=null && fightingarts.client.KungFuClient.outline(victim)) {
                    heldTarget=true;
                    key.setDown(false);
                    releasedTarget=!fightingarts.client.KungFuClient.outline(victim);
                }
            } else if(tick>=510 && tick<514) MC.options.keyHotbarSlots[5].setDown(false);
            if((tick<173 || tick>=215) && !StyleClient.isCinematic()) MC.options.setCameraType((tick>=295 && tick<361 || tick>=896 && tick<920 || tick>=1091 && tick<1174 || tick>=482 && tick<539 || tick>=390 && tick<416 || tick>=570 && tick<608)?CameraType.FIRST_PERSON:
                    tick>=361 || tick>=131 && tick<170?CameraType.THIRD_PERSON_BACK:CameraType.THIRD_PERSON_FRONT);
            if(done && !reported) {
                reported=true;
                require(heldTarget && releasedTarget,"outline follows held key");
                require(sawOrbit && cameraReturned,"orbit and previous perspective "+sawOrbit+" "+cameraReturned);
                require(frozen>=2 && hashes.size()==2 && lastContact==null,"signature camera coverage "+captured);
                System.out.println("FA-REVIEW PASS Kung-Fu "+frames+" frames, "+frozen+" frozen, "+replays+" replays, "+captured);
                MC.stop();
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e)->render());
    }
    private static void reset(ServerPlayer p) { KungFuSkills.reset(p); SantoryuSkills.debugReset(p); }
    private static void home(ServerPlayer p) {
        p.connection.teleport(BASE.x,BASE.y,BASE.z,0,0);
        p.setDeltaMovement(Vec3.ZERO); p.fallDistance=0;
    }
    private static void spawn(ServerPlayer p) {
        home(p);
        if(target!=null) target.discard();
        target=EntityType.COW.create(p.serverLevel());
        target.setNoAi(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        target.setHealth(500);
        target.setPos(BASE.add(0,0,2.2));
        p.serverLevel().addFreshEntity(target);
        hp=500;
    }
    private static void cost(ServerPlayer p,int key,int price) {
        reset(p);
        KungFuSkills.input(p,key);
        require(SantoryuSkills.energy(p)==200-price,"cost "+key+" actual "+SantoryuSkills.energy(p)+" at "+tick);
    }
    private static void damage(float amount) {
        require(Math.abs(hp-target.getHealth()-amount)<.01,"damage at "+tick+" expected "+amount+" got "+(hp-target.getHealth()));
    }
    private static void run(ServerPlayer p,int t) {
        var s=StyleService.current(p);
        long now=p.level().getGameTime();
        switch(t) {
            case 20 -> {
                home(p);
                p.serverLevel().setWeatherParameters(6000,0,false,false);
                StyleService.toggle(p,StyleMode.SIMPLE); entry=now;}
            case 52 -> {
                require(p.distanceToSqr(BASE)<4,"fixture arrival "+p.position());
                require(s.style()==StyleId.KUNGFU && s.phase().equals("ACTIVE") && s.swords().isEmpty(),"unarmed simple");
                KungFuSkills.input(p,1);
                require(!KungFuSkills.busy(p),"simple gate");
                KungFuSkills.input(p,4);
                require(p.getPersistentData().getLong("fightingarts_kungfu_leap")==now+100,"immediate cooldown");
            }
            case 68 -> {
                require(p.getY()>BASE.y+5,"apex "+p.position());
                atApex=p.getZ();
                MC.execute(()->MC.options.keyUp.setDown(true));
                KungFuSkills.input(p,KungFu.FORWARD);
            }
            case 80 -> {
                MC.execute(()->MC.options.keyUp.setDown(false));
                require(p.getZ()>atApex+1,"forward "+p.position()+" from "+atApex);
                KungFuSkills.input(p,KungFu.DROP);
                require(!KungFuSkills.busy(p),"early drop");
                home(p);
            }
            case 83 -> StyleService.toggle(p,StyleMode.COMMON);
            case 138 -> {
                require(s.phase().equals("ACTIVE") && s.mode()==StyleMode.COMMON,"upgrade");
                spawn(p); SantoryuSkills.spendEnergy(p,40); energy=SantoryuSkills.energy(p);
                StyleService.attack(p,false);
            }
            case 140 -> damage(0);
            case 142 -> {
                damage(5);
                require(SantoryuSkills.energy(p)-energy>=2 && SantoryuSkills.energy(p)-energy<=3,"basic gain");
            }
            case 143 -> StyleService.attack(p,false);
            case 145 -> require(s.combo()==2 && now-s.comboStart()==0,"buffered at tick seven");
            case 153 -> { damage(10); require(s.combo()==2,"buffered combo"); }
            case 161 -> { spawn(p); cost(p,1,1); }
            case 170 -> { require(SantoryuSkills.energy(p)==192,"continuous debit"); damage(12); KungFuSkills.input(p,-1); KungFuSkills.input(p,1); require(!KungFuSkills.busy(p),"release cooldown"); }
            case 173 -> { spawn(p); cost(p,2,65); }
            case 179,184,189,193,423,428,433 -> require(p.distanceToSqr(KungFu.grip(target,p.getYRot()))<.04,
                    "head contact at "+t+" actor "+p.position()+" victim "+target.getEyePosition());
            case 197 -> { damage(10); require(SantoryuSkills.stunned(target),"throw pin"); }
            case 229 -> { require(!SantoryuSkills.stunned(target),"throw release"); target.discard(); home(p); }
            case 235 -> {
                require(p.onGround(),"ground");
                SantoryuSkills.debugFillAwakening(p);
                StyleService.toggle(p,StyleMode.AWAKENED);
                entry=now;
            }
            case 267 -> require(p.getY()>BASE.y+5.8,"six block lift "+p.getY());
            case 285 -> require(Math.abs(p.getY()-BASE.y)<.2,"landing");
            case 341 -> {
                require(s.phase().equals("ACTIVE") && s.mode()==StyleMode.AWAKENED && now-entry==106,"awakening duration");
                spawn(p);
            }
            case 347 -> cost(p,3,50);
            case 350 -> damage(0);
            case 352 -> {damage(10);require(SantoryuSkills.stunned(target),"heel stun");}
            case 364 -> {
                reset(p);
                KungFuSkills.input(p,3);
                require(SantoryuSkills.energy(p)==200,"cannot restart during heel recovery");
            }
            case 370 -> { spawn(p); cost(p,3,50); }
            case 376 -> damage(10);
            case 393 -> {spawn(p);StyleService.attack(p,false);}
            case 398 -> damage(8);
            case 405 -> {spawn(p);cost(p,1,1);}
            case 413 -> {
                damage(21);
                require(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"water slow");
                KungFuSkills.input(p,-1);
            }
            case 417 -> {spawn(p);cost(p,2,65);}
            case 440 -> damage(10);
            case 481 -> {damage(20); require(!SantoryuSkills.stunned(target),"second squeeze");}
            case 482 -> {spawn(p);target.setPos(BASE.add(0,0,5.5));cost(p,6,175);}
            case 508 -> damage(12.5f);
            case 519 -> require(target.getY()>BASE.y+9.6,"dragon launch");
            case 539 -> damage(42.5f);
            case 544 -> {
                spawn(p); KungFuSkills.input(p,5); damage(2);
                require(SantoryuSkills.energy(p)<130,"drowning cost");
            }
            case 565 -> {damage(4); KungFuSkills.input(p,KungFu.SWITCH);}
            case 571 -> {
                require(client!=null && client.fist(),"R replicated");
                spawn(p);cost(p,2,55);
            }
            case 585 -> {
                damage(15);
                require(Math.abs(target.getZ()-BASE.z-17.2)<.2,"15-block push "+target.position());
            }
            case 590 -> {
                spawn(p);
                for(int y=105;y<=106;y++) p.level().setBlockAndUpdate(new BlockPos(211,y,-284),Blocks.STONE.defaultBlockState());
                cost(p,2,55);
            }
            case 603 -> {
                damage(30);
                for(int y=105;y<=106;y++) p.level().setBlockAndUpdate(new BlockPos(211,y,-284),Blocks.AIR.defaultBlockState());
            }
            case 608 -> {spawn(p);cost(p,3,35);}
            case 618 -> damage(12.5f);
            case 624 -> {spawn(p);cost(p,1,1);}
            case 633 -> {damage(21); KungFuSkills.input(p,-1);}
            case 638 -> {spawn(p);p.setXRot(32);cost(p,5,75);}
            case 670 -> {damage(12.5f); require(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"pool slow");}
            case 676 -> {spawn(p);cost(p,6,5);}
            case 693 -> {
                require(SantoryuSkills.energy(p)<=160,"per-drop cost");
                KungFuSkills.input(p,-6);
                require(p.getPersistentData().getLong("fightingarts_kungfu_rain")==now+400,"rain release");
                require(!KungFuSkills.busy(p),"release");
            }
            case 701 -> {
                target.discard();home(p);
                StyleService.toggle(p,StyleMode.COMMON);
                System.out.println("FA-KUNGFU PASS both stances, impacts, skills, costs, terrain, phases");
            }
            case 725 -> {require(s==null,"exit");StyleService.toggle(p,StyleMode.COMMON);}
            case 810 -> {
                require(s!=null && s.phase().equals("ACTIVE"),"direct common");
                spawn(p); reset(p);
                StyleDefense.setHeld(p,true);
                float health=p.getHealth();
                require(!p.hurt(p.damageSources().mobAttack(target),5) && p.getHealth()==health,"perfect guard");
                require(StyleDefense.disarmed(target) && SantoryuSkills.energy(p)==165,"parry costs 35 and disarms");
            }
            case 818 -> {
                spawn(p);
                float health=p.getHealth();
                require(!p.hurt(p.damageSources().mobAttack(target),5) && p.getHealth()==health,"held guard");
                require(!StyleDefense.disarmed(target) && SantoryuSkills.energy(p)==130,"ordinary block");
                StyleDefense.setHeld(p,false);
            }
            case 826 -> {
                p.setShiftKeyDown(true);
                StyleService.attack(p,false);
                p.setShiftKeyDown(false);
            }
            case 831 -> { damage(5); require(client.action()==KungFu.CROUCH,"low strike"); }
            case 839 -> {
                spawn(p);
                p.connection.teleport(BASE.x,BASE.y+2,BASE.z,0,40);
                p.setOnGround(false); p.fallDistance=2;
                StyleService.attack(p,false);
            }
            case 845 -> { damage(5); require(client.action()==KungFu.FALL,"falling strike"); }
            case 856 -> { spawn(p); cost(p,2,55); }
            case 871 -> {
                damage(10);
                require(Math.abs(target.getZ()-BASE.z-10.2)<.2,"normal 8-block push");
                cost(p,2,55);
            }
            case 881 -> {
                damage(10);
                require(SantoryuSkills.energy(p)<=147,"no refund on miss");
            }
            case 890 -> {
                target.discard(); home(p); cost(p,1,1);
                require(KungFuSkills.busy(p),"channel active");
            }
            case 1089 -> require(KungFuSkills.busy(p) && SantoryuSkills.energy(p)==50,"ten payments");
            case 1090 -> require(!KungFuSkills.busy(p),"ten-second automatic release");
            case 1098 -> home(p);
            case 1110 -> MC.execute(()->MC.options.keyUp.setDown(true));
            case 1130 -> MC.execute(()->{
                MC.options.keyUp.setDown(false);
                MC.options.keyJump.setDown(true);
            });
            case 1134 -> MC.execute(()->MC.options.keyJump.setDown(false));
            case 1151 -> StyleService.attack(p,false);
            case 1158 -> StyleService.attack(p,false);
            case 1176 -> {
                spawn(p);
                require(client.fist(),"saved fist stance");
                MC.execute(()->{
                    var variant=Arrays.stream(MC.options.keyMappings)
                            .filter(key->key.getName().equals("key.fightingarts.matter.form")).findFirst().orElseThrow();
                    KeyMapping.click(variant.getKey());
                });
            }
            case 1196 -> {
                require(!client.fist(),"R key round trip");
                MC.execute(()->KeyMapping.click(MC.options.keyAttack.getKey()));
            }
            case 1216 -> {damage(5); cost(p,1,1);}
            case 1222 -> StyleWeapons.of(p).clearContent();
            case 1236 -> { require(s==null && !KungFuSkills.busy(p),"invalid kit cancellation"); done=true; }
        }
    }
    private static void render() {
        if(MC.player==null || tick<1 || MC.screen!=null) return;
        frames++;
        int t=tick;
        if(CombatFeedbackClient.isSceneFrozen() && t>=341 && t<390) {
            String name=MC.options.getCameraType().isFirstPerson()?"fp-contact":"f5-contact";
            verify(name,true);
            lastContact=name;
            return;
        }
        if(lastContact!=null) {
            // The render target must still contain the same frame on the first live frame,
            // even if a slow GPU only showed one frame during the 50 ms freeze.
            verify(lastContact,false);
            lastContact=null;
        }
        require(t<876 || t>=889 || !CombatFeedbackClient.isSceneFrozen(),"no signature freeze on miss");
        if(t>=56 && t<59) capture("leap-start");
        if(t>=60 && t<63) capture("simple-leap");
        if(t>=64 && t<67) capture("leap-turn");
        if(t>=69 && t<74) capture("leap-end");
        if(t>=139 && t<145) capture("kick");
        if(t>=167 && t<170) capture("barrage");
        if(t>=260 && t<267) capture("water-rise");
        if(t>=275 && t<280) capture("water-title");
        if(t>=309 && t<328) capture("water-landing");
        if(t>=347 && t<351 && MC.options.getCameraType().isFirstPerson()) capture("fp-windup");
        if(t>=357 && t<361) capture("fp-release");
        if(t>=370 && t<374) capture("f5-windup");
        if(t>=381 && t<389) capture("f5-release");
        if(t>=396 && t<399) capture("foot");
        if(t>=183 && t<189) capture("orbit");
        if(t>=597 && t<600) capture("wall");
        if(t>=602 && t<606) capture("dust");
        if(t>=199 && t<205) capture("slam");
        if(t>=211 && t<216) capture("return");
        if(t>=406 && t<411) capture("fp-burst");
        if(t>=673 && t<676) capture("pool-recovery");
        if(t>=178 && t<181) capture("grab-start");
        if(t>=188 && t<191) capture("grab-drop");
        if(t>=490 && t<493) capture("flight");
        if(t>=902 && t<905) capture("fist-burst");
        if(t>=1105 && t<1109) capture("fp-idle");
        if(t>=1120 && t<1125) capture("fp-walk");
        if(t>=1135 && t<1137) capture("fp-jump");
        if(t>=1140 && t<1143) capture("fp-fall");
        if(t>=1155 && t<1158) capture("fp-punch1");
        if(t>=1162 && t<1165) capture("fp-punch2");
        if(t>=496 && t<499) capture("encircle");
        if(t>=500 && t<505) capture("dragons");
        if(t>=505 && t<508) capture("coil");
        if(t>=518 && t<522) capture("clouds");
        if(t>=580 && t<584) capture("skid");
        if(t>=611 && t<615) capture("plume");
        if(t>=650 && t<665) capture("pool");
        if(t>=668 && t<671) capture("pool-strike");
        if(t>=681 && t<691) capture("rain");
        if(t>=789 && t<799) capture("common-title");
        if(t>=815 && t<818) capture("parry");
        if(t>=831 && t<835) capture("crouch");
        if(t>=844 && t<849) capture("falling");
        if(t>=876 && t<885) capture("palm-miss");
        if(t>=945 && t<976) capture("native-scale");
        if(t>=1189 && t<1195) capture("neutral");
        if(t>=1219 && t<1222) capture("before-cancel");
        if(t>=1226 && t<1236) capture("cancel");
        if(t>=1232 && t<1236) {
            require(!StyleClient.attackMode(),"client restored after kit removal");
            try {
                var panel=Class.forName("fightingarts.client.SkillHud").getDeclaredMethod("panelVisibility",double.class);
                panel.setAccessible(true);
                require((double)panel.invoke(null,(double)MC.level.getGameTime())==0,"panel reset after scroll removal");
            } catch(ReflectiveOperationException ex) { throw new AssertionError(ex); }
            capture("restored");
        }
    }
    private static void verify(String name,boolean held) {
        try {
            var field=Class.forName("fightingarts.client.CombatScreenPass").getDeclaredField("frozen");
            field.setAccessible(true);
            var buffer=(com.mojang.blaze3d.pipeline.RenderTarget)field.get(null);
            try(NativeImage image=Screenshot.takeScreenshot(buffer)) {
                boolean dark=false, light=false;
                long h=1;
                for(int y=0;y<image.getHeight();y++) for(int x=0;x<image.getWidth();x++) {
                    int rgb=image.getPixelRGBA(x,y)&0xffffff;
                    if(rgb==0x331706) dark=true;
                    else if(rgb==0xffffad) light=true;
                    else throw new AssertionError("FA-KUNGFU unexpected ABGR "+Integer.toHexString(rgb));
                    h=h*31+rgb;
                }
                require(dark && light,"both palette colors");
                if(captured.add(name)) {
                    save(image,name); hashes.put(name,h);
                } else {
                    require(hashes.get(name)==h,"stable held pixels");
                    if(held) replays++;
                }
                if(held) frozen++;
            }
        } catch(ReflectiveOperationException ex) { throw new AssertionError(ex); }
    }
    private static void capture(String name) {
        if(!captured.add(name)) return;
        try(var image=Screenshot.takeScreenshot(MC.getMainRenderTarget())) {save(image,name+"-"+tick);}
    }
    private static void save(NativeImage image,String name) {
        try { Files.createDirectories(Path.of("screenshots")); image.writeToFile(Path.of("screenshots",name+".png")); }
        catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
    }
    private static void require(boolean condition,String detail) {
        if(!condition) throw new AssertionError("FA-KUNGFU FAIL "+tick+" "+detail);
    }
}
