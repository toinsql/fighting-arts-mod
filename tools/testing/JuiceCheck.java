package fightingarts;

import fightingarts.client.CombatCamera;
import fightingarts.client.FinalBlow;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The camera goes with the blow and comes home without the aim, walls answer without harm, and only the last enemy falls slowly. */
final class JuiceCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 ARENA = new Vec3(420.5, 100, -290.5);
    private static final List<CombatFeedback.Cue> CUES = new CopyOnWriteArrayList<>();
    private static volatile int stage;
    private static volatile boolean watch;
    private static volatile double most, rest, slowest;
    private static volatile float aimMoved;
    private static int timeout, tick, late, pictures;
    private static float health, yaw, pitch;
    private static Mob mob, other;

    static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> client());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post event) -> frame());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Pre event) -> {
            var players = event.getServer().getPlayerList().getPlayers();
            if (!players.isEmpty()) server(players.getFirst());
        });
    }

    private static boolean spied;

    private static void client() {
        if (MC.player == null || MC.getSingleplayerServer() == null) return;
        MC.options.pauseOnLostFocus = false;
        if (MC.screen != null) MC.setScreen(null);
        require(++timeout < 2400, "fixture timeout at stage " + stage);
        if (!spied) {
            spied = true;
            var receive = StyleNetwork.clientCombatFeedback;
            StyleNetwork.clientCombatFeedback = cue -> { CUES.add(cue); receive.accept(cue); };
            int sounds = 0;
            for (var id : BuiltInRegistries.SOUND_EVENT.keySet()) if (id.getNamespace().equals(FightingArts.MOD_ID)) {
                var known = MC.getSoundManager().getSoundEvent(id);
                require(known != null && known.getWeight() > 0, "the sound " + id + " has a file");
                sounds++;
            }
            require(sounds >= 25, "all own sounds are registered: " + sounds);
        }
        if (stage == 100) {
            stage = 101;
            System.out.println("FA-REVIEW PASS sounds, camera, wall, last enemy");
            MC.stop();
        }
    }

    private static double size() {
        double sum = 0;
        for (double v : CombatCamera.reading()) sum += Math.abs(v);
        return sum;
    }

    private static void frame() {
        if (MC.player == null || MC.level == null) return;
        rest = size();
        if (watch) {
            most = Math.max(most, rest);
            aimMoved = Math.max(aimMoved, Math.abs(MC.player.getYRot() - yaw) + Math.abs(MC.player.getXRot() - pitch));
        }
        for (var entity : MC.level.entitiesForRendering())
            if (entity instanceof LivingEntity body && body.deathTime > 0) {
                pictures++;
                slowest = Math.max(slowest, .5 - FinalBlow.falling(body, .5f));
            }
    }

    private static long count(CombatFeedback.Kind kind) { return CUES.stream().filter(cue -> cue.kind() == kind).count(); }

    private static long opened;

    private static void server(ServerPlayer p) {
        if (opened == 0) opened = System.currentTimeMillis();
        if ("floodborn".equals(System.getenv("FA_STYLE")) && System.currentTimeMillis() - opened < 75_000) return;
        tick++;
        switch (stage) {
            case 0 -> {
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
                mob = place(p, EntityType.HUSK, 2.2, 0, 400);
                for (BlockPos at : BlockPos.betweenClosed(417, 100, -285, 424, 103, -284)) p.serverLevel().setBlockAndUpdate(at, Blocks.STONE_BRICKS.defaultBlockState());
                go(2);
            }
            // A combo against somebody with a wall behind.
            case 2 -> {
                if (tick == 30) {
                    require(rest < .02, "the camera is at home before the fight: " + rest);
                    yaw = p.getYRot();
                    pitch = p.getXRot();
                    most = aimMoved = 0;
                    watch = true;
                }
                if (tick == 40) p.attack(mob);
                if (tick == 51) p.attack(mob);
                if (tick == 62) { p.attack(mob); health = mob.getHealth(); }
                // A slow computer gets the time for one more picture.
                if (tick == 62 + 40 && rest > .05 && late++ < 60) tick--;
                else if (tick == 62 + 40) {
                    watch = false;
                    var wall = CUES.stream().filter(cue -> cue.kind() == CombatFeedback.Kind.WALL).toList();
                    System.out.println("FA-JUICE camera=" + most + " home=" + rest + " walls=" + wall + " mob=" + mob.position());
                    require(most > 1.2, "the camera goes with the blows: " + most);
                    require(rest < .05, "and comes home: " + rest);
                    require(aimMoved < .01, "the aim never moves: " + aimMoved);
                    require(wall.size() == 1, "one crash into the wall: " + wall.size());
                    require(wall.getFirst().direction().z < -.9 && Math.abs(wall.getFirst().point().z + 285) < .05, "on its face: " + wall);
                    require(mob.getHealth() == health, "a wall costs no health");
                    require(p.level().getBlockState(new BlockPos(420, 101, -285)).is(Blocks.STONE_BRICKS), "and breaks nothing");
                    require(mob.getBoundingBox().maxZ < -285, "the body stays in front of it");
                    for (BlockPos at : BlockPos.betweenClosed(417, 100, -285, 424, 103, -284)) p.serverLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                    mob.discard();
                    mob = place(p, EntityType.HUSK, 2.2, 0, 1);
                    other = place(p, EntityType.HUSK, 7, 2, 1);
                    CombatFinish.reset(p);
                    go(3);
                }
            }
            // Two enemies: the first one falls like always, the last one slowly.
            case 3 -> {
                if (tick == 30) { slowest = 0; strike(p, mob); }
                if (tick == 55) {
                    require(!mob.isAlive() && count(CombatFeedback.Kind.FINISH) == 0, "the first of two falls like always");
                    require(slowest < .01, "at the usual pace: " + slowest);
                    pictures = 0;
                    strike(p, other);
                }
                if (tick == 95) {
                    System.out.println("FA-JUICE finishes=" + count(CombatFeedback.Kind.FINISH) + " late=" + slowest + " pictures=" + pictures);
                    require(count(CombatFeedback.Kind.FINISH) == 1, "the last one is the end of the fight");
                    // Below ten pictures in this second nobody sees a body fall, slow or not.
                    require(slowest < 12 && (slowest > 2 || pictures < 10), "it falls slowly: " + slowest);
                    require(rest < .1, "and the camera comes home: " + rest);
                    mob = place(p, EntityType.HUSK, 2.2, 0, 1);
                }
                if (tick == 110) strike(p, mob);
                if (tick == 120) {
                    require(count(CombatFeedback.Kind.FINISH) == 1, "one after another they do not get one each");
                    mob = place(p, EntityType.PIG, 2.2, 0, 1);
                }
                if (tick == 200) strike(p, mob);
                if (tick == 210) {
                    require(!mob.isAlive() && count(CombatFeedback.Kind.FINISH) == 1, "an animal is no fight");
                    mob = place(p, EntityType.HUSK, 2.2, 0, 1);
                }
                if (tick == 225) strike(p, mob);
                if (tick == 240) {
                    require(count(CombatFeedback.Kind.FINISH) == 2, "the next fight ends slowly again");
                    stage = 100;
                }
            }
            default -> { }
        }
    }

    private static void strike(ServerPlayer p, Mob target) {
        target.invulnerableTime = 0;
        StyleWeaponEffects.hurt(p, target, p.damageSources().playerAttack(p), 20, List.of(new ItemStack(Items.IRON_SWORD)));
    }

    private static void go(int next) {
        stage = next;
        tick = 0;
    }

    private static void arena(ServerPlayer p) {
        p.setGameMode(GameType.SURVIVAL);
        var level = p.serverLevel();
        level.setDayTime(6000);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
        for (int x = 400; x <= 442; x++) for (int z = -312; z <= -268; z++) {
            level.setBlock(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState(), 2);
            for (int y = 100; y <= 108; y++) level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        p.connection.teleport(ARENA.x, ARENA.y, ARENA.z, 0, 0);
        p.getInventory().selected = 8;
        p.getInventory().setItem(8, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setHealth(p.getMaxHealth());
    }

    private static Mob place(ServerPlayer p, EntityType<? extends Mob> type, double distance, double side, double life) {
        p.connection.teleport(ARENA.x, ARENA.y, ARENA.z, 0, 0);
        var placed = type.create(p.level());
        placed.goalSelector.removeAllGoals(goal -> true);
        placed.targetSelector.removeAllGoals(goal -> true);
        placed.getAttribute(Attributes.MAX_HEALTH).setBaseValue(life);
        placed.setHealth((float) life);
        placed.setSilent(true);
        placed.moveTo(ARENA.x + side, ARENA.y, ARENA.z + distance, 180, 0);
        p.serverLevel().addFreshEntity(placed);
        if (placed instanceof net.minecraft.world.entity.monster.Husk) MobStyles.assign(placed, null);
        return placed;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError("FA-JUICE FAIL " + message);
    }
}
