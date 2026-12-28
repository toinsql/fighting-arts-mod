package fightingarts;

import fightingarts.client.StyleClient;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Measures the ground given on a guard, on a parry and on every blow of a combo, and how the bodies brake. */
final class SlideCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 ARENA = new Vec3(420.5, 100, -290.5);
    private static volatile int stage;
    private static int timeout, tick, setup;
    private static Mob mob;
    private static Vec3 playerStart, mobStart;
    private static float health;
    private static final List<Vec3> playerPath = new ArrayList<>(), mobPath = new ArrayList<>();
    private static double lightBlow;
    // The local player owns motion. Under a render stall all twenty server
    // samples can arrive before the first client tick processes Start.
    private static final List<Vec3> localPath = new ArrayList<>();
    private static int sampleStage;
    private static List<Vec3> confirmedPath = List.of();

    static void install() {
        require(StyleService.isDashLocked("ACTIVE", 1, 5) && !StyleService.isDashLocked("ACTIVE", 1, 6),
                "a sidestep leaves a light blow after six ticks");
        require(StyleService.isDashLocked("ACTIVE", 3, 8) && !StyleService.isDashLocked("ACTIVE", 3, 9),
                "a sidestep leaves the last blow after nine ticks");
        require(StyleService.isDashLocked("DRAWING", 0, 0) && StyleService.isDashLocked("AWAKENING", 0, 90),
                "no sidestep while drawing or awakening");
        for (int ticks : new int[]{6, 11}) for (int age = 0; age < ticks; age++)
            require(CombatSlide.grip(age + 1, ticks) < CombatSlide.grip(age, ticks), "a slide always loses speed");
        var original = StyleNetwork.clientSlideReceiver;
        StyleNetwork.clientSlideReceiver = start -> {
            original.accept(start);
            if (MC.player != null && start.entity() == MC.player.getId() && (stage == 2 || stage == 3)) {
                sampleStage = stage;
                localPath.clear();
                localPath.add(MC.player.position());
            }
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> client());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            var players = event.getServer().getPlayerList().getPlayers();
            if (!players.isEmpty()) server(players.getFirst());
        });
    }

    private static void client() {
        if (MC.player == null || MC.getSingleplayerServer() == null) return;
        MC.options.pauseOnLostFocus = false;
        if (MC.screen != null) MC.setScreen(null);
        require(++timeout < 2400, "fixture timeout at stage " + stage);
        MC.options.keyUse.setDown(stage == 2 || stage == 3);
        if (sampleStage != 0) {
            localPath.add(MC.player.position());
            if (localPath.size() == 21) {
                var samples = List.copyOf(localPath);
                int measured = sampleStage;
                sampleStage = 0;
                MC.getSingleplayerServer().execute(() -> {
                    if (stage == measured) confirmedPath = samples;
                });
            }
        }
        if (stage == 100) {
            stage = 101;
            System.out.println("FA-REVIEW PASS guard, parry, combo, resistance and braking");
            MC.stop();
        }
    }

    private static void server(ServerPlayer p) {
        tick++;
        if (!playerPath.isEmpty() && mob != null) {
            playerPath.add(p.position());
            mobPath.add(mob.position());
        }
        switch (stage) {
            case 0 -> {
                MC.execute(() -> {
                    MC.options.renderDistance().set(6);
                    MC.options.simulationDistance().set(5);
                });
                StyleWeapons.of(p).clearContent();
                go(-1);
            }
            case -1 -> {
                if (StyleService.current(p) != null) return;
                arena(p);
                for (int i = 0; i < 3; i++) StyleWeapons.of(p).setItem(i, new ItemStack(Items.IRON_SWORD));
                StyleService.toggle(p, StyleMode.COMMON);
                go(1);
            }
            case 1 -> {
                var style = StyleService.current(p);
                if (style == null || !style.phase().equals("ACTIVE") || tick < 80) return;
                go(2);
            }
            // Held well past the two ticks of a parry.
            case 2 -> {
                if (!StyleDefense.guarding(p)) tick = 0;
                else if (tick == 5) place(p, EntityType.HUSK, 2.2);
                else if (tick == 14) {
                    record(p);
                    p.invulnerableTime = 0;
                    p.hurt(p.damageSources().mobAttack(mob), 6);
                } else if (tick >= 34 && sampled(p)) {
                    double moved = away(p), hit = away(mob);
                    System.out.println("FA-SLIDE guard defender=" + moved + " attacker=" + hit + " speeds=" + speeds(playerPath));
                    require(p.getHealth() == health, "the guard still takes the whole damage");
                    require(moved < -.8 && moved > -2.4, "the defender gives ground: " + moved);
                    require(hit > .12 && hit < .8, "the attacker feels the clash: " + hit);
                    brakes(playerPath, "defender");
                    place(p, EntityType.HUSK, 2.2);
                    mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
                    go(3);
                }
            }
            // A creature that cannot be moved, and then a stronger blow.
            case 3 -> {
                if (tick == 10) {
                    record(p);
                    p.invulnerableTime = 0;
                    p.hurt(p.damageSources().mobAttack(mob), 18);
                } else if (tick >= 30 && sampled(p)) {
                    double moved = away(p);
                    System.out.println("FA-SLIDE heavy guard defender=" + moved + " attacker=" + away(mob));
                    require(moved < -1.6 && moved > -3.6, "a stronger blow pushes the guard farther: " + moved);
                    require(Math.abs(away(mob)) < .02, "full knockback resistance holds the attacker");
                    go(4);
                }
            }
            case 4 -> {
                if (tick < 30 || StyleDefense.guarding(p)) return;
                place(p, EntityType.HUSK, 2.2);
                go(5);
            }
            case 5 -> {
                if (tick != 6) return;
                record(p);
                StyleDefense.setHeld(p, true);
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().mobAttack(mob), 6);
                require(StyleDefense.disarmed(mob), "the parry opens the attacker");
                StyleDefense.setHeld(p, false);
                go(6);
            }
            case 6 -> {
                if (tick != 20) return;
                double moved = away(p), hit = away(mob);
                System.out.println("FA-SLIDE parry defender=" + moved + " attacker=" + hit + " speeds=" + speeds(mobPath));
                require(Math.abs(moved) < .1, "who parries stands still: " + moved);
                require(hit > 1 && hit < 3, "only the attacker is thrown back: " + hit);
                brakes(mobPath, "attacker");
                place(p, EntityType.HUSK, 2.2);
                go(7);
            }
            // Three blows, each one against the same target, with the time of a real combo.
            case 7 -> {
                if (tick < 40) return;
                if (tick >= 40 && tick % 10 == 2) System.out.println("FA-SLIDE reach tick=" + tick + " " + reach(p));
                if (tick == 40) blow(p, 1);
                else if (tick == 50) {
                    lightBlow = away(mob);
                    require(lightBlow > .3 && lightBlow < 1.4, "a light blow moves the target a little: " + lightBlow);
                    require(p.canInteractWithEntity(mob, 0), "the target stays in reach of the second blow: " + reach(p));
                } else if (tick == 51) blow(p, 2);
                else if (tick == 61) require(p.canInteractWithEntity(mob, 0), "the target stays in reach of the last blow: " + reach(p));
                else if (tick == 62) blow(p, 3);
                else if (tick == 66) require(!mob.onGround(), "the last blow lifts the target");
                else if (tick == 92) {
                    double last = away(mob);
                    System.out.println("FA-SLIDE combo light=" + lightBlow + " last=" + last + " speeds=" + speeds(mobPath));
                    require(last > lightBlow * 2.5 && last < 9, "the last blow throws the target: " + last);
                    require(mob.onGround() && mob.getDeltaMovement().horizontalDistance() < .1, "the target came to rest");
                    stage = 100;
                }
            }
            default -> { }
        }
    }

    /** From the eyes to the body of the target. The game allows three blocks. */
    private static double reach(ServerPlayer p) {
        return Math.sqrt(mob.getBoundingBox().distanceToSqr(p.getEyePosition()));
    }

    private static void blow(ServerPlayer p, int combo) {
        mob.invulnerableTime = 0;
        record(p);
        p.attack(mob);
        var style = StyleService.current(p);
        require(style != null && style.combo() == combo, "blow " + combo + " of the combo");
        require(mob.getHealth() < mob.getMaxHealth(), "blow " + combo + " hurts");
    }

    private static void go(int next) {
        stage = next;
        tick = 0;
    }

    private static boolean sampled(ServerPlayer p) {
        require(tick < 140, "client slide acknowledgement missing at stage " + stage);
        if (confirmedPath.isEmpty()) return false;
        double travel = confirmedPath.getLast().z - confirmedPath.getFirst().z;
        System.out.println("FA-SLIDE client travel=" + travel + " speeds=" + speeds(confirmedPath));
        brakes(confirmedPath, "local defender");
        require(Math.abs(travel - away(p)) < .06, "client/server slide mismatch " + travel + " vs " + away(p));
        return true;
    }

    private static void record(ServerPlayer p) {
        confirmedPath = List.of();
        playerStart = p.position();
        mobStart = mob.position();
        health = p.getHealth();
        playerPath.clear();
        mobPath.clear();
        playerPath.add(playerStart);
        mobPath.add(mobStart);
    }

    /** Distance along the line of the fight. The attacker stands on the positive side. */
    private static double away(LivingEntity entity) {
        return entity.getZ() - (entity == mob ? mobStart : playerStart).z;
    }

    private static List<Double> speeds(List<Vec3> path) {
        var result = new ArrayList<Double>();
        for (int i = 1; i < path.size(); i++) result.add(Math.round(path.get(i).subtract(path.get(i - 1)).horizontalDistance() * 1000) / 1000d);
        return result;
    }

    /** Fast at first and slower with every step, up to small differences of the network. */
    private static void brakes(List<Vec3> path, String who) {
        var speeds = speeds(path);
        double peak = speeds.stream().mapToDouble(d -> d).max().orElse(0);
        int top = speeds.indexOf(peak);
        double early = 0, late = 0;
        for (int i = top; i < speeds.size(); i++) if (i < top + 4) early += speeds.get(i); else late += speeds.get(i);
        require(early > late, who + " loses speed over the slide: " + speeds);
        require(speeds.getLast() < .03, who + " comes to rest: " + speeds);
    }

    private static void arena(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        var level = p.serverLevel();
        level.setDayTime(6000);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
        for (int x = 406; x <= 436; x++) for (int z = -310; z <= -270; z++) {
            level.setBlock(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState(), 2);
            for (int y = 100; y <= 108; y++) level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        p.connection.teleport(ARENA.x, ARENA.y, ARENA.z, 0, 0);
        p.getInventory().selected = 8;
        p.getInventory().setItem(8, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setHealth(p.getMaxHealth());
    }

    private static void place(ServerPlayer p, EntityType<? extends Mob> type, double distance) {
        if (mob != null) mob.discard();
        playerPath.clear();
        p.connection.teleport(ARENA.x, ARENA.y, ARENA.z, 0, 0);
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2), "fightingarts debug reset");
        mob = type.create(p.level());
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        mob.setHealth(400);
        mob.setSilent(true);
        mob.moveTo(ARENA.x, ARENA.y, ARENA.z + distance, 180, 0);
        p.serverLevel().addFreshEntity(mob);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError("FA-SLIDE FAIL " + message);
    }
}
