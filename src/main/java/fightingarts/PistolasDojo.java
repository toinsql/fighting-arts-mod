package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** The last saloon on the road. Something very long died around it, and then it did not stay dead. */
final class PistolasDojo extends Dojo.Theme {
    PistolasDojo() {
        rim = Blocks.STRIPPED_MANGROVE_LOG; path = Blocks.CUT_RED_SANDSTONE; pathWorn = Blocks.SMOOTH_RED_SANDSTONE; base = Blocks.RED_SANDSTONE; baseWorn = Blocks.CUT_RED_SANDSTONE; ground = Blocks.ORANGE_TERRACOTTA;
        pillar = Blocks.STRIPPED_SPRUCE_LOG; beam = Blocks.SPRUCE_PLANKS; wall = Blocks.DARK_OAK_PLANKS; mat = Blocks.SPRUCE_PLANKS; stairs = Blocks.SPRUCE_STAIRS; slab = Blocks.SPRUCE_SLAB; roof = Blocks.SPRUCE_PLANKS;
        trim = Blocks.HAY_BLOCK; steps = Blocks.RED_SANDSTONE_STAIRS; fence = Blocks.SPRUCE_FENCE; cloth = Blocks.LIME_WOOL;
    }

    /** The drum of a revolver, seen from the side on which one should not stand. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.8) return Blocks.WAXED_CUT_COPPER.defaultBlockState();
        for (int i = 0; i < 6; i++) {
            double w = i * Math.TAU / 6 + Math.PI / 6, q = Math.hypot(x - Math.cos(w) * 10.2, z - Math.sin(w) * 10.2);
            if (q < 1.3) return Blocks.LIME_TERRACOTTA.defaultBlockState();
            if (q < 3.3) return Blocks.BLACK_TERRACOTTA.defaultBlockState();
            if (q < 4.5) return Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
        }
        if (d < 2.4) return Blocks.WAXED_COPPER_BLOCK.defaultBlockState();
        if (d < 3.4) return Blocks.BLACK_TERRACOTTA.defaultBlockState();
        return (r.nextInt(5) == 0 ? Blocks.CYAN_TERRACOTTA : r.nextInt(4) == 0 ? Blocks.GRAY_CONCRETE : Blocks.GRAY_TERRACOTTA).defaultBlockState();
    }

    @Override void hall(Dojo d) {
        d.fill(-15, -1, -43, 15, 0, -29, Blocks.SPRUCE_PLANKS);
        for (int x = -5; x <= 5; x++) d.set(x, 0, -28, d.stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, false, StairsShape.STRAIGHT));
        // The house is wood. The front is a lie, two storeys taller than the house.
        for (int x = -15; x <= 15; x++) for (int y = 1; y <= 11; y++) {
            boolean frame = Math.abs(x) % 5 == 0 || y == 6 || y == 11, window = !frame && (y > 2 && y < 5 || y > 7 && y < 10) && Math.abs(x) % 5 > 1;
            d.set(x, y, -43, frame ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.DARK_OAK_PLANKS);
            d.set(x, y, -33, Math.abs(x) < 4 && y < 5 ? Blocks.AIR : frame ? Blocks.STRIPPED_SPRUCE_LOG : window ? Blocks.YELLOW_STAINED_GLASS : Blocks.MANGROVE_PLANKS);
        }
        for (int s = -1; s <= 1; s += 2) for (int z = -42; z <= -34; z++) for (int y = 1; y <= 11; y++) d.set(s * 15, y, z, z % 4 == 0 || y == 6 || y == 11 ? Blocks.STRIPPED_SPRUCE_LOG : y > 2 && y < 5 ? Blocks.YELLOW_STAINED_GLASS : Blocks.DARK_OAK_PLANKS);
        d.fill(-15, 12, -43, 15, 12, -33, Blocks.SPRUCE_PLANKS);
        for (int x = -15; x <= 15; x++) { int top = Math.abs(x) < 7 ? 20 : Math.abs(x) < 12 ? 17 : 14; for (int y = 12; y <= top; y++) d.set(x, y, -33, y == top ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.MANGROVE_PLANKS); d.set(x, top + 1, -33, slab); }
        // The sign: an eye that follows you.
        for (int x = -6; x <= 6; x++) for (int y = 13; y <= 19; y++) {
            double q = Math.abs(y - 16) / (3.2 * Math.max(.05, 1 - Math.pow(x / 6.6, 2)));
            if (q < 1) d.set(x, y, -32, Math.abs(x) < 1 ? Blocks.BLACK_CONCRETE : Math.hypot(x, y - 16) < 2.7 ? Blocks.SHROOMLIGHT : Blocks.LIME_CONCRETE);
        }
        // Porch and balcony.
        for (int x = -15; x <= 15; x += 5) { d.post(x, -29, 1, 5, Blocks.STRIPPED_SPRUCE_LOG); if (x != 0) d.hang(x + (x < 0 ? 2 : -2), 5, -30, lamp); }
        d.fill(-15, 6, -32, 15, 6, -29, Blocks.SPRUCE_PLANKS);
        for (int x = -15; x <= 15; x++) { d.set(x, 7, -29, Blocks.SPRUCE_FENCE); d.set(x, 5, -29, Math.abs(x) % 5 == 0 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP)); }
        for (int s = -1; s <= 1; s += 2) { d.set(s * 3, 2, -33, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, s < 0 ? Direction.EAST : Direction.WEST)); d.set(s * 3, 3, -33, d.get(s * 3, 2, -33)); d.set(s * 3, 1, -33, Blocks.SPRUCE_FENCE); d.set(s * 9, 1, -30, Blocks.BARREL); d.set(s * 12, 1, -30, d.stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, false, StairsShape.STRAIGHT)); }
        // The bar.
        for (int x = -11; x <= 5; x++) { d.set(x, 1, -39, Blocks.DARK_OAK_PLANKS); d.set(x, 2, -39, Blocks.SPRUCE_SLAB); d.set(x, 1, -42, x % 3 == 0 ? Blocks.BARREL : Blocks.BOOKSHELF); d.set(x, 2, -42, x % 2 == 0 ? Blocks.BREWING_STAND : Blocks.GREEN_CANDLE); d.set(x, 4, -42, Blocks.SPRUCE_SLAB); if (x % 3 == 1) { d.set(x, 5, -42, Blocks.POTTED_CACTUS); d.set(x, 1, -37, Blocks.SPRUCE_FENCE); d.set(x, 2, -37, Blocks.SPRUCE_PRESSURE_PLATE); } }
        for (int x = 8; x <= 12; x++) { d.set(x, 1, -42, Blocks.JUKEBOX); d.set(x, 2, -42, x == 10 ? Blocks.NOTE_BLOCK : Blocks.DARK_OAK_PLANKS); }
        for (int x = -9; x <= 9; x += 6) { d.set(x, 11, -38, Blocks.CHAIN); for (int y = 8; y < 11; y++) d.set(x, y, -38, Blocks.CHAIN); d.hang(x, 7, -38, lamp); }
    }

    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.BARREL); d.post(x, z, 1, 3, Blocks.SPRUCE_FENCE); d.set(x, 4, z, lamp);
        int s = x > 0 ? 1 : -1;
        if ((x + z & 1) == 0 && d.free(x + s, 0, z)) { d.set(x + s, 0, z, Blocks.HAY_BLOCK); d.set(x + s, 1, z, Blocks.TARGET); }
    }

    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) { d.fill(s * 6, 0, 26, s * 6, 10, 26, Blocks.STRIPPED_SPRUCE_LOG); d.fill(s * 6 - 1, 0, 25, s * 6 + 1, 1, 27, Blocks.CUT_RED_SANDSTONE); d.hang(s * 4, 7, 26, lamp); }
        d.beam(-8, 9, 26, 8, 26, Blocks.STRIPPED_SPRUCE_LOG);
        d.beam(-7, 8, 26, 7, 26, Blocks.STRIPPED_MANGROVE_LOG);
        // A longhorn, and it was a big one.
        d.fill(-2, 10, 26, 2, 13, 26, Blocks.BONE_BLOCK); d.fill(-1, 9, 27, 1, 11, 27, Blocks.BONE_BLOCK);
        for (int s = -1; s <= 1; s += 2) { d.set(s, 12, 27, Blocks.SHROOMLIGHT); for (int i = 0; i < 6; i++) d.set(s * (3 + i), 12 + i * i / 7, 26, Blocks.BONE_BLOCK); }
    }

    @Override void decorate(Dojo d) {
        bones(d);
        tower(d, 24, -28);
        int[][] graves = {{-22, 22}, {-25, 20}, {-19, 25}, {22, 20}, {26, 20}, {24, 24}};
        for (int[] g : graves) { d.set(g[0], 0, g[1], Blocks.COBBLED_DEEPSLATE_WALL); d.set(g[0], 1, g[1], Blocks.COBBLED_DEEPSLATE_WALL); d.set(g[0], 2, g[1], Blocks.DEEPSLATE_TILE_SLAB); d.set(g[0], -1, g[1] + 1, Blocks.COARSE_DIRT); if (d.r.nextBoolean()) d.set(g[0], 0, g[1] + 1, Blocks.DEAD_BUSH); }
        int[][] cactus = {{-32, 16}, {-31, -19}, {31, 18}, {33, -19}, {-23, -25}, {16, -27}};
        for (int[] c : cactus) { int h = 4 + d.r.nextInt(3); for (int y = 0; y < h; y++) d.set(c[0], y, c[1], Blocks.GREEN_CONCRETE); for (int s = -1; s <= 1; s += 2) { int y = 1 + d.r.nextInt(2); if (!Dojo.inside(c[0] + s * 2, c[1])) continue; d.set(c[0] + s, y, c[1], Blocks.GREEN_TERRACOTTA); d.fill(c[0] + s * 2, y, c[1], c[0] + s * 2, y + 2, c[1], Blocks.GREEN_CONCRETE); } }
        for (int i = 0; i < 130; i++) {
            int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(73);
            if (!Dojo.inside(x, z) || !d.get(x, -1, z).is(ground) || !d.free(x, 0, z)) continue;
            if (i % 2 == 0) d.set(x, -1, z, i % 4 == 0 ? Blocks.RED_SANDSTONE : Blocks.TERRACOTTA);
            else d.set(x, 0, z, d.r.nextInt(6) == 0 ? Blocks.POTTED_DEAD_BUSH : Blocks.DEAD_BUSH);
        }
    }

    /** Ribs like the beams of a church, all around the west, and a head that rests beside the saloon. */
    private static void bones(Dojo d) {
        int n = 46;
        for (int i = 0; i <= n; i++) {
            double u = i / (double) n, a = Math.toRadians(112 + 118 * u), q = 27.5 + 1.2 * Math.sin(u * 15), high = 1.2 + 1.2 * Math.sin(u * 9);
            int x = (int) Math.round(Math.cos(a) * q), z = (int) Math.round(Math.sin(a) * q);
            if (!Dojo.inside(x - 2, z) || !Dojo.inside(x, z + 2)) continue;
            for (int k = 0; k <= 1; k++) for (int y = 0; y <= high; y++) d.set(x + k, y, z, Blocks.BONE_BLOCK);
            if (i % 4 != 2) continue;
            double size = 2.2 + 3.6 * Math.sin(Math.PI * Math.min(1, u * 1.1 + .1));
            // Two ribs bend over the back and do not meet.
            for (int s = -1; s <= 1; s += 2) for (int k = 0; k <= 12; k++) {
                double w = -.4 + k / 12. * 1.75, r = size * Math.cos(w * .9), h = high + size * 1.5 * Math.sin(Math.max(0, w));
                int px = (int) Math.round(x + Math.cos(a) * s * r), pz = (int) Math.round(z + Math.sin(a) * s * r);
                if (Dojo.inside(px, pz) && Math.hypot(px, pz) > 22.6 && h >= 0) d.set(px, (int) Math.round(h), pz, Blocks.BONE_BLOCK);
            }
        }
        int x = -21, z = -28;
        d.ball(x, 3, z, 4.6, () -> Blocks.BONE_BLOCK.defaultBlockState(), false);
        d.fill(x - 2, 2, z + 3, x + 3, 4, z + 7, Blocks.BONE_BLOCK);
        d.fill(x - 2, 0, z + 2, x + 3, 0, z + 6, Blocks.BONE_BLOCK);
        d.fill(x - 1, 1, z + 2, x + 2, 1, z + 7, Blocks.AIR);
        for (int s = 0; s <= 1; s++) { d.set(x - 2 + s * 5, 1, z + 7, Blocks.QUARTZ_BLOCK); d.set(x - 2 + s * 5, 0, z + 7, Blocks.POINTED_DRIPSTONE); d.fill(x - 3 + s * 6, 4, z + 2, x - 3 + s * 6, 5, z + 3, Blocks.SHROOMLIGHT); d.set(x - 3 + s * 6, 4, z + 2, Blocks.BLACK_CONCRETE); }
    }

    /** Water, or so it says on the barrel. */
    private static void tower(Dojo d, int cx, int cz) {
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) d.line(new Vec3(cx + s * 4, 0, cz + t * 4), new Vec3(cx + s * 2, 12, cz + t * 2), 0, () -> Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState());
        for (int y = 12; y <= 21; y++) for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            double q = Math.hypot(x, z), r = y < 18 ? 4.3 : 5.2 - (y - 18) * 1.5;
            if (q > r || y > 12 && y < 18 && q < r - 1.3) continue;
            d.set(cx + x, y, cz + z, y >= 18 ? Blocks.MANGROVE_PLANKS : y == 13 || y == 16 ? Blocks.WAXED_COPPER_BLOCK : (x + z & 1) == 0 ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD);
        }
        d.fill(cx, 10, cz + 4, cx, 11, cz + 4, Blocks.WAXED_COPPER_BLOCK);
    }
}
