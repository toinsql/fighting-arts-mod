package fightingarts;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Corta um navio de verdade do Sable, com o Toin's Sable Seas junto, e confere que a batalha comeca e que da para consertar. */
final class SaqueShipCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 BASE = new Vec3(411.5, 105, -290.5);
    private static final BlockPos KEEL = new BlockPos(411, 105, -277);
    private record Step(int after, String name, Consumer<ServerPlayer> act) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static ServerPlayer actor;
    private static int at, left;
    private static volatile boolean ready, done;
    private static boolean reported;
    private static Object ship;
    private static int before;

    private static void require(boolean ok, String what) { if (!ok) throw new AssertionError("FA-NAVIO FAIL " + what); }

    private static Object call(Object on, Class<?> type, String name, int count, Object... args) {
        try {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) for (var m : c.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == count) {
                m.setAccessible(true);
                return m.invoke(on, args);
            }
            throw new AssertionError("FA-NAVIO sem o metodo " + type.getName() + "." + name);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("FA-NAVIO " + name, e);
        }
    }

    private static Class<?> type(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            throw new AssertionError("FA-NAVIO falta " + name, e);
        }
    }

    private static List<BlockPos> hull() {
        var list = new ArrayList<BlockPos>();
        for (int y = 0; y < 5; y++) for (int z = 0; z < 15; z++) for (int x = -4; x <= 4; x++)
            if (y == 0 || y == 4 || Math.abs(x) == 4 || z == 0 || z == 14) list.add(KEEL.offset(x, y, z));
        return list;
    }

    private static int solid(ServerLevel level) {
        Object plot = call(ship, ship.getClass(), "getPlot", 0);
        int n = 0;
        var min = (net.minecraft.world.level.ChunkPos) call(plot, plot.getClass(), "getChunkMin", 0);
        var max = (net.minecraft.world.level.ChunkPos) call(plot, plot.getClass(), "getChunkMax", 0);
        for (int cx = min.x; cx <= max.x; cx++) for (int cz = min.z; cz <= max.z; cz++) {
            var chunk = level.getChunk(cx, cz);
            for (var section : chunk.getSections()) if (!section.hasOnlyAir())
                for (int i = 0; i < 4096; i++) if (!section.getBlockState(i & 15, i >> 8, i >> 4 & 15).isAir()) n++;
        }
        return n;
    }

    private static int wreck(ServerLevel level) {
        var combat = type("com.toin.piratesableseas.navigation.NavalCombat");
        return ((Map<?, ?>) call(null, combat, "wreckage", 2, level, id())).size();
    }

    private static UUID id() { return (UUID) call(ship, ship.getClass(), "getUniqueId", 0); }

    private static int bodies(ServerLevel level) {
        return SaqueShips.touching(level, new net.minecraft.world.phys.AABB(KEEL).inflate(60)).size();
    }

    static void install() {
        STEPS.add(new Step(1, "despertar", p -> { SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.COMMON); }));
        STEPS.add(new Step(80, "despertar", p -> { SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); }));
        STEPS.add(new Step(Saque.duration(StyleService.AWAKENING, StyleMode.AWAKENED) + 10, "navio", p -> {
            var level = p.serverLevel();
            for (BlockPos b : hull()) level.setBlock(b, b.getY() == KEEL.getY() ? Blocks.SPRUCE_LOG.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState(), 2 | 16);
            level.setBlock(KEEL.offset(0, 5, 7), Blocks.CHEST.defaultBlockState(), 2);
            var all = hull();
            all.add(KEEL.offset(0, 5, 7));
            Object box;
            try {
                box = type("dev.ryanhcode.sable.companion.math.BoundingBox3i").getConstructor(BlockPos.class, BlockPos.class).newInstance(KEEL.offset(-4, 0, 0), KEEL.offset(4, 5, 14));
            } catch (ReflectiveOperationException e) {
                throw new AssertionError("FA-NAVIO caixa", e);
            }
            ship = call(null, type("dev.ryanhcode.sable.api.SubLevelAssemblyHelper"), "assembleBlocks", 4, level, KEEL, all, box);
            require(ship != null, "o navio nao montou");
        }));
        STEPS.add(new Step(40, "corte no navio", p -> {
            before = solid(p.serverLevel());
            require(before > 200, "o navio tem " + before + " blocos");
            require(bodies(p.serverLevel()) == 1, "navios perto: " + bodies(p.serverLevel()));
            p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
            SantoryuSkills.debugReset(p);
            SaqueSkills.reset(p);
            SaqueSkills.input(p, Saque.CUT);
            require(SaqueSkills.peek(p).action() == Saque.CUT, "a 7 nao abriu");
        }));
        STEPS.add(new Step(16, "riscou", p -> {
            var level = p.serverLevel();
            Vec3 eye = p.getEyePosition();
            for (var s : SaqueShips.touching(level, new net.minecraft.world.phys.AABB(KEEL).inflate(60))) {
                System.out.println("[QA] navio olho " + eye + " no navio " + s.in().apply(eye) + " quilha " + s.in().apply(KEEL.getCenter()));
                for (int y = 0; y < 6; y++) {
                    BlockPos at = BlockPos.containing(s.in().apply(KEEL.offset(0, y, 0).getCenter()));
                    System.out.println("[QA] navio frente " + at + " " + level.getBlockState(at) + " dono " + SaqueShips.owns(level, s, at) + " chunk " + level.hasChunkAt(at));
                }
            }
            SaqueSkills.release(p, -.9f, -.35f, .9f, .1f);
            require(SaqueSkills.peek(p).action() == Saque.RELEASE, "nao cortou");
        }));
        STEPS.add(new Step(70, "navio cortado", p -> {
            System.out.println("[QA] navio cicatrizes " + SaqueShips.log);
            var level = p.serverLevel();
            int now = solid(level), missing = wreck(level);
            System.out.println("[QA] navio: " + before + " blocos antes, " + now + " depois, " + missing + " para reconstruir");
            require(now < before - 12, "o corte tirou so " + (before - now));
            require(missing == before - now, "sumiram " + (before - now) + " e o Sable Seas guardou " + missing);
            require(bodies(level) == 1, "o navio se partiu em " + bodies(level));
            require((boolean) call(null, type("com.toin.piratesableseas.navigation.NavalCombat"), "engaged", 2, level, id()), "a batalha nao comecou");
        }));
        FixtureCommands.prepareAfterClearingKit(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            for (var b : BlockPos.betweenClosed(390, 104, -310, 432, 130, -250))
                p.level().setBlockAndUpdate(b, b.getY() == 104 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
            StyleWeapons.of(p).setItem(0, Saque.sample());
            actor = p;
            left = 60;
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] navio " + step.name);
            step.act.accept(actor);
            if (++at == STEPS.size()) done = true;
            else left = STEPS.get(at).after;
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (MC.player == null) return;
            MC.options.pauseOnLostFocus = false;
            if (MC.player.tickCount >= 10 && MC.screen == null) ready = true;
            if (MC.screen != null && !MC.player.isDeadOrDying()) MC.setScreen(null);
            if (done && !reported) {
                reported = true;
                System.out.println("FA-REVIEW PASS SaqueShip");
                MC.stop();
            }
        });
    }
}
