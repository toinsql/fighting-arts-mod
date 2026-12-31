package fightingarts;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class MobGearCheck {
    static final Minecraft MC = Minecraft.getInstance();
    static volatile String shot;
    static int survival = -1;
    static boolean reacted;
    static int ticks = -60, wakeIndex, age, demo;
    static volatile int count;
    static Mob actor, target;
    static String select;
    static FighterGoal goal;
    static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError("FA-GEAR " + name);
    }

    static void install() {
        FixtureCommands.prepareAfterClearingKit(p -> {
            MobDuelCheck.arena(p);
            actor = MobDuelCheck.right;
            target = MobDuelCheck.left;
            MobStyles.assign(target,null);
            actor.moveTo(.5,80,.5,158,0);
            actor.setYBodyRot(158);
            actor.setYHeadRot(158);
            target.moveTo(8,80,.5,90,0);
            p.connection.teleport(.5,79.42,-2.6,0,0);
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> {
            if (shot==null || MC.player==null) return;
            String file = shot;
            shot = null;
            Screenshot.grab(MC.gameDirectory,file+".png",MC.getMainRenderTarget(),message -> {});
            count++;
        });
        NeoForge.EVENT_BUS.addListener((MobStyles.Decision event) -> {
            if (event.mob==actor && survival>=0) {
                check(event.target instanceof ServerPlayer,"natural target");
                check(actor.level().getGameTime()>=goal.reactAt && actor.hasLineOfSight(event.target),"premature reaction");
                reacted=true;
            }
            if (event.mob==actor && select!=null)
                event.scores.replaceAll((name,v)->name.equals(select)?1000.:0.);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || actor==null || ++ticks<0) return;
            if (survival>=0) {
                if (++survival>220) throw new AssertionError("FA-GEAR survival timeout "+goal.action);
                if (reacted && p.getHealth()<p.getMaxHealth()) {
                    System.out.println("FA-REVIEW PASS gear=6 awaken=6 once flight=3 approach retreat fists kicks cooldown cancel spawn survival="+goal.action);
                    actor.discard();
                    actor=null;
                    MC.execute(MC::stop);
                }
                return;
            }
            int index = ticks/36;
            if (index<StyleId.values().length) {
                var style = StyleId.values()[index];
                if (ticks%36==0) MobStyles.assign(actor,style);
                if (ticks%36==30) shot = "gear-"+style.id();
                return;
            }
            int time = ticks - StyleId.values().length*36;
            if (wakeIndex < StyleId.values().length) {
                var style = StyleId.values()[wakeIndex];
                int duration = MobTechnique.awakening(style);
                if (age == 0) {
                    if (wakeIndex == 0) {
                        check(count==StyleId.values().length,"captures");
                        p.connection.teleport(.5,81,-9,0,5);
                        target.setHealth(2);
                    }
                    // Each style represents a fresh life in this reused screenshot rig.
                    actor.getPersistentData().remove(FighterGoal.AWAKENED_ONCE);
                    MobStyles.assign(actor, style);
                    actor.setTarget(target);
                    goal = MobStyles.opponent(actor);
                    actor.setOnGround(true);
                    goal.start(); goal.reactAt=0;
                    goal.charge = MobStyles.CHARGE.get();
                    select = "awaken";
                }
                actor.setNoAi(false);
                goal.tick();
                actor.setNoAi(true);
                if (age == 0) check(goal.waking && goal.charge==0,"entry "+style);
                if (age == 10) {
                    goal.stop();
                    goal.start(); goal.reactAt=0;
                    check(goal.waking,"restart interrupted entry");
                }
                int sample = switch (style) {
                    case SANTORYU -> 62;
                    case KUNGFU -> 32;
                    case ENXADA -> 108;
                    case ESGRIMA, SAQUE -> duration / 2;
                    case HIGHWOOD -> 114;
                    case MATERIA -> 152;
                };
                if (age == Math.min(sample,duration-4)) shot = "gear-awaken-"+style.id();
                if (++age > duration) {
                    check(!goal.waking && goal.awakeUntil > p.level().getGameTime(),"complete "+style);
                    System.out.println("FA-GEAR awakened "+style+" duration="+duration);
                    wakeIndex++;
                    age = 0;
                }
                return;
            }
            if (demo<100) {
                if (demo==0) {
                    MobStyles.assign(actor,StyleId.ESGRIMA);
                    goal=MobStyles.opponent(actor);
                    actor.setTarget(target);
                    goal.start(); goal.reactAt=0;
                    for(int i=0;i<20;i++) goal.reward(0,p.level().getGameTime());
                    check(goal.charge==0,"recharged after reattach");
                    goal.charge=MobStyles.CHARGE.get();
                    select="awaken";
                }
                if (demo==10 || demo==40 || demo==70) {
                    MobStyles.assign(actor,demo==10 ? StyleId.ESGRIMA : StyleId.MATERIA);
                    select=demo==10 ? "bainha" : demo==40 ? "corrente" : "basic";
                    actor.moveTo(-2,80,.5,-90,0);
                    target.moveTo(demo==70?2.8:5,80,.5,90,0);
                    target.setHealth(100);
                    target.invulnerableTime=0;
                    actor.setTarget(target);
                    goal=MobStyles.opponent(actor);
                    goal.start(); goal.reactAt=0;
                    p.connection.teleport(1,79.7,-5.8,0,3);
                }
                actor.setNoAi(false);
                goal.tick();
                actor.setNoAi(true);
                check(!goal.waking,"repeat awakening");
                if (demo==16 || demo==46 || demo==77) {
                    check(goal.flight!=null && goal.flight.point(demo==16?1:0)!=null,"missing flight "+demo);
                    shot="flight-"+select;
                }
                if (demo==30 || demo==68 || demo==94) {
                    check(goal.flight==null && target.getHealth()<100,"contact and return "+demo);
                }
                if (++demo==100) {
                    actor.moveTo(.5,80,.5,158,0);
                    target.moveTo(8,80,.5,90,0);
                }
                return;
            }
            time = age++;
            if (time == 0) {
                check(count==StyleId.values().length*2+3,"captures");
                target.setHealth(target.getMaxHealth());
                var close = FighterFootwork.route(actor,target,2,4,1,false);
                check(actor.position().add(close).distanceTo(target.position())<5,"approach");
                target.moveTo(2.5,80,.5,90,0);
                var away = FighterFootwork.route(actor,target,6,4,1,true);
                check(actor.position().add(away).distanceTo(target.position())>4,"retreat");
                target.moveTo(8,80,.5,90,0);
                MobStyles.assign(actor,StyleId.KUNGFU);
                actor.setTarget(target);
                goal=MobStyles.opponent(actor);
                goal.start(); goal.reactAt=0;
                goal.awakeUntil=p.level().getGameTime()+200;
                select="onda";
            }
            if (time==18) {
                target.moveTo(2.5,80,.5,90,0);
                select="calcanhar";
            }
            actor.setNoAi(false);
            goal.tick();
            actor.setNoAi(true);
            if (time==0) check(goal.fist && goal.cast==null && goal.energy==200,"switch to fist");
            if (time==4) check(goal.cast!=null && goal.cast.id().equals("onda"),"wave after switch");
            if (time==18) {
                check(goal.ready.get(3)>p.level().getGameTime(),"slot on cooldown");
                check(goal.cast==null,"no bypass");
                select="chave";
                goal.nextThink = p.level().getGameTime()+4;
            }
            if (time==22) check(!goal.fist && goal.cast==null,"switch to kick");
            if (time==26) {
                check(goal.cast!=null && goal.cast.id().equals("chave"),"grab after switch");
                StyleDefense.disarm(actor,p.level().getGameTime());
            }
            if (time==27) {
                check(goal.cast==null && !actor.isAggressive(),"cancel before contact");
                actor.discard();
                target.discard();
                select=null;
                var level=p.serverLevel();
                double chance=MobStyles.CHANCE.get();
                MobStyles.CHANCE.set(0.);
                var plain=net.minecraft.world.entity.EntityType.HUSK.create(level);
                plain.moveTo(2,80,.5,90,0);
                level.addFreshEntity(plain);
                check(MobStyles.style(plain)==null,"chance zero");
                plain.discard();
                MobStyles.CHANCE.set(1.);
                level.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                p.setHealth(p.getMaxHealth());
                p.connection.teleport(.5,80,.5,0,0);
                actor=net.minecraft.world.entity.EntityType.HUSK.create(level);
                actor.moveTo(.5,80,5,180,0);
                level.addFreshEntity(actor);
                MobStyles.CHANCE.set(chance);
                check(MobStyles.style(actor)==StyleId.KUNGFU,"spawn tag");
                goal=MobStyles.opponent(actor);
                survival=0;
            }
        });
    }
}
