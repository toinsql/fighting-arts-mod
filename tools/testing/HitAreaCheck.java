package fightingarts;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Who the ordinary blow of every weapon reaches, in the open, behind a wall and inside tall grass. */
final class HitAreaCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 ARENA = new Vec3(520.5, 100, -290.5);
    private static final int IDLE = 62;

    private enum Scene { RING, CHAIN, WALL, PET, GRASS }

    private record Case(StyleId style, int combo, boolean fist, Scene scene, Set<String> hit) {
        /** The fastest rhythm the game accepts, or a little slower. */
        int beat() { return scene == Scene.CHAIN ? StyleService.COMBO12_LOCK_TICKS : 12; }
        int hits() { return scene == Scene.CHAIN ? combo : 1; }
        String name() { return style.id() + (fist ? " fists" : "") + " blow " + combo + " " + scene; }
    }

    private static final Deque<Case> CASES = new ArrayDeque<>(List.of(
            new Case(StyleId.SANTORYU, 1, false, Scene.RING, Set.of("front", "right", "left")),
            new Case(StyleId.SANTORYU, 2, false, Scene.RING, Set.of("front", "right", "left")),
            new Case(StyleId.SANTORYU, 3, false, Scene.RING, Set.of("front", "right", "left")),
            new Case(StyleId.SANTORYU, 3, false, Scene.CHAIN, Set.of("front", "right", "left")),
            new Case(StyleId.SANTORYU, 1, false, Scene.WALL, Set.of()),
            new Case(StyleId.SANTORYU, 1, false, Scene.PET, Set.of("front")),
            new Case(StyleId.SANTORYU, 1, false, Scene.GRASS, Set.of("front")),
            new Case(StyleId.ENXADA, 1, false, Scene.RING, Set.of("front", "right", "left")),
            new Case(StyleId.ENXADA, 2, false, Scene.RING, Set.of("front")),
            new Case(StyleId.ENXADA, 1, false, Scene.WALL, Set.of()),
            new Case(StyleId.ENXADA, 1, false, Scene.PET, Set.of("front")),
            new Case(StyleId.ENXADA, 1, false, Scene.GRASS, Set.of("front")),
            new Case(StyleId.KUNGFU, 1, false, Scene.RING, Set.of("front", "right", "left")),
            new Case(StyleId.KUNGFU, 1, false, Scene.WALL, Set.of()),
            new Case(StyleId.KUNGFU, 1, false, Scene.GRASS, Set.of("front")),
            new Case(StyleId.KUNGFU, 1, true, Scene.RING, Set.of("front")),
            new Case(StyleId.MATERIA, 1, false, Scene.GRASS, Set.of("front"))));

    private static final Map<String, Mob> mobs = new LinkedHashMap<>();
    private static final Map<String, Float> health = new LinkedHashMap<>(), taken = new LinkedHashMap<>();
    private static final Map<String, Integer> first = new LinkedHashMap<>(), times = new LinkedHashMap<>();
    private static final List<String> failures = new ArrayList<>();
    private static StyleId worn;
    private static Case current;
    private static int timeout, tick;
    private static volatile boolean click, finished;
    private static volatile String aimedAt = "";

    static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> client());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            var players = event.getServer().getPlayerList().getPlayers();
            if (!players.isEmpty() && !finished) server(players.getFirst());
        });
    }

    private static void client() {
        if (MC.player == null || MC.getSingleplayerServer() == null) return;
        MC.options.pauseOnLostFocus = false;
        if (MC.screen != null) MC.setScreen(null);
        if (++timeout > 6000) throw new AssertionError("FA-AREA FAIL fixture timeout in " + current);
        if (click) {
            click = false;
            var hit = MC.hitResult;
            aimedAt = hit == null ? "nothing" : hit.getType() == HitResult.Type.BLOCK ? "plant" : hit.getType().name();
            KeyMapping.click(MC.options.keyAttack.getKey());
        }
        if (finished) {
            if (!failures.isEmpty()) throw new AssertionError("FA-AREA FAIL " + String.join("; ", failures));
            System.out.println("FA-REVIEW PASS area of every weapon, walls, pets and plants");
            MC.stop();
        }
    }

    private static void server(ServerPlayer p) {
        if (current == null) {
            if (CASES.isEmpty()) {
                finished = true;
                return;
            }
            if (!wear(p, CASES.peek().style)) return;
            current = CASES.poll();
            tick = 0;
            arena(p);
        }
        tick++;
        p.getPersistentData().putBoolean("fightingarts_kungfu_fist", current.fist);
        if (current.style == StyleId.KUNGFU && tick == 5 && current.fist) KungFuSkills.input(p, KungFu.SWITCH);
        for (var entry : mobs.entrySet()) {
            float now = entry.getValue().getHealth(), before = health.get(entry.getKey());
            if (now >= before) continue;
            first.putIfAbsent(entry.getKey(), tick);
            times.merge(entry.getKey(), 1, Integer::sum);
            taken.merge(entry.getKey(), before - now, Float::sum);
            health.put(entry.getKey(), now);
        }
        int beat = current.beat(), last = IDLE + beat * (current.combo - 1);
        for (int blow = 1; blow < current.combo; blow++)
            if (tick == IDLE + beat * (blow - 1)) StyleService.attack(p, false);
        if (tick == (current.scene == Scene.CHAIN ? IDLE : last) - 4) place(p);
        if (tick == last) {
            if (current.scene == Scene.GRASS) click = true;
            else StyleService.attack(p, false);
        }
        if (tick == last + 24) {
            judge(p);
            current = null;
        }
    }

    private static void judge(ServerPlayer p) {
        String name = current.name();
        System.out.println("FA-AREA " + name + " damage=" + taken + " first=" + first + " times=" + times
                + (current.scene == Scene.GRASS ? " aim=" + aimedAt : ""));
        var state = StyleService.current(p);
        check(state != null && state.combo() == current.combo, name + ": the blow is " + (state == null ? "off" : state.combo()));
        check(taken.keySet().equals(current.hit), name + " reaches " + taken.keySet() + ", expected " + current.hit);
        for (var entry : times.entrySet()) check(entry.getValue() == current.hits(), name + " hits " + entry.getKey() + " " + entry.getValue() + " times");
        check(taken.values().stream().map(Math::round).distinct().count() <= 1, name + " deals the same to everyone: " + taken);
        if (current.scene == Scene.GRASS) check(aimedAt.equals("plant"), name + ": the plant stands in the aim, not " + aimedAt);
        // The weapon crosses the arc from the side of the hand that strikes.
        if (current.scene == Scene.RING && first.containsKey("right") && first.containsKey("left")) {
            int lead = first.get("left") - first.get("right");
            if (current.style == StyleId.SANTORYU && current.combo == 1 || current.style == StyleId.ENXADA)
                check(lead > 0, name + " runs from the right to the left");
            if (current.style == StyleId.SANTORYU && current.combo == 2) check(lead < 0, name + " runs from the left to the right");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) failures.add(message);
    }

    /** Takes the kit of the style and waits until it is ready. */
    private static boolean wear(ServerPlayer p, StyleId style) {
        var state = StyleService.current(p);
        if (worn == style) return state != null && state.phase().equals("ACTIVE") && p.onGround();
        if (state != null) {
            if (state.phase().equals("ACTIVE") && p.onGround()) StyleService.toggle(p, state.mode());
            return false;
        }
        if (worn == null) MC.execute(() -> {
            MC.options.renderDistance().set(6);
            MC.options.simulationDistance().set(5);
        });
        arena(p);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().selected = 8;
        p.getInventory().setItem(8, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var kit = StyleWeapons.of(p);
        kit.clearContent();
        switch (style) {
            case SANTORYU -> { for (int i = 0; i < 3; i++) kit.setItem(i, new ItemStack(Items.IRON_SWORD)); }
            case ENXADA -> kit.setItem(0, new ItemStack(Items.IRON_HOE));
            case KUNGFU -> kit.setItem(0, new ItemStack(KungFu.SCROLL.get()));
            default -> { for (int i = 0; i < 2; i++) kit.setItem(i, new ItemStack(MatterItems.BLADE.get())); }
        }
        StyleService.toggle(p, StyleMode.SIMPLE);
        worn = style;
        return false;
    }

    private static void arena(ServerPlayer p) {
        mobs.values().forEach(Mob::discard);
        mobs.clear();
        health.clear();
        taken.clear();
        first.clear();
        times.clear();
        aimedAt = "";
        var level = p.serverLevel();
        level.setDayTime(6000);
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, p.server);
        for (int x = 508; x <= 532; x++) for (int z = -303; z <= -278; z++) {
            for (int y = 104; y >= 100; y--) level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2 | 16);
            level.setBlock(new BlockPos(x, 99, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        }
        p.connection.teleport(ARENA.x, ARENA.y, ARENA.z, 0, 0);
        p.setHealth(p.getMaxHealth());
    }

    /** The player looks to the south, so the right hand is on the side of negative x. */
    private static void place(ServerPlayer p) {
        var level = p.serverLevel();
        spawn(p, EntityType.HUSK, "front", 0, 2.3);
        switch (current.scene) {
            case RING -> {
                spawn(p, EntityType.HUSK, "right", 60, 2.4);
                spawn(p, EntityType.HUSK, "left", -60, 2.4);
                spawn(p, EntityType.HUSK, "behind", 180, 1.6);
                spawn(p, EntityType.HUSK, "far", 20, 5.6);
            }
            case CHAIN -> {
                spawn(p, EntityType.HUSK, "right", 60, 2.4);
                spawn(p, EntityType.HUSK, "left", -60, 2.4);
                for (var mob : mobs.values()) mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            }
            case WALL -> {
                for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++)
                    level.setBlock(BlockPos.containing(ARENA.x + x, 100 + y, ARENA.z + 1), Blocks.STONE.defaultBlockState(), 2);
            }
            case PET -> {
                var wolf = (TamableAnimal) spawn(p, EntityType.WOLF, "pet", 45, 1.8);
                wolf.tame(p);
                health.put("pet", wolf.getHealth());
            }
            case GRASS -> {
                for (int x = -1; x <= 1; x++) for (int z = 1; z <= 3; z++) for (int y = 0; y < 2; y++)
                    level.setBlock(BlockPos.containing(ARENA.x + x, 100 + y, ARENA.z + z),
                            (z == 1 ? Blocks.TALL_GRASS : Blocks.LARGE_FERN).defaultBlockState().setValue(DoublePlantBlock.HALF,
                                    y == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER), 2 | 16);
            }
        }
    }

    /** @param angle to the right of the aim */
    private static Mob spawn(ServerPlayer p, EntityType<? extends Mob> type, String name, double angle, double distance) {
        double turn = Math.toRadians(angle);
        Mob mob = type.create(p.serverLevel());
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        mob.setHealth(400);
        mob.setSilent(true);
        mob.moveTo(ARENA.x - Math.sin(turn) * distance, ARENA.y, ARENA.z + Math.cos(turn) * distance, 180, 0);
        p.serverLevel().addFreshEntity(mob);
        mobs.put(name, mob);
        health.put(name, mob.getHealth());
        return mob;
    }
}
