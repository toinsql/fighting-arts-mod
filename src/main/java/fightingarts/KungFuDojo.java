package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** A monastery between two waterfalls. A stone dragon sleeps on the roof of the mountain. */
final class KungFuDojo extends Dojo.Theme {
    KungFuDojo() {
        rim = Blocks.STRIPPED_MANGROVE_LOG; path = Blocks.POLISHED_ANDESITE; pathWorn = Blocks.ANDESITE; base = Blocks.STONE_BRICKS; baseWorn = Blocks.MOSSY_STONE_BRICKS;
        pillar = Blocks.STRIPPED_MANGROVE_LOG; beam = Blocks.MANGROVE_PLANKS; wall = Blocks.WHITE_TERRACOTTA; mat = Blocks.BAMBOO_MOSAIC;
        stairs = Blocks.DARK_PRISMARINE_STAIRS; slab = Blocks.DARK_PRISMARINE_SLAB; roof = Blocks.DARK_PRISMARINE; ridge = Blocks.PRISMARINE_BRICKS;
        trim = Blocks.BAMBOO_PLANKS; fence = Blocks.MANGROVE_FENCE; cloth = Blocks.ORANGE_WOOL;
    }

    /** Two fish that chase each other. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.8) return Blocks.DARK_PRISMARINE.defaultBlockState();
        if (d > 15.8) return Blocks.PRISMARINE_BRICKS.defaultBlockState();
        double up = Math.hypot(x, z + 7.9), down = Math.hypot(x, z - 7.9);
        boolean light = up < 7.9 || down >= 7.9 && x > 0;
        if (up < 2.3) light = false;
        if (down < 2.3) light = true;
        return (light ? r.nextInt(6) == 0 ? Blocks.DIORITE : Blocks.POLISHED_DIORITE : r.nextInt(6) == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILES).defaultBlockState();
    }

    /** Three roofs, each smaller than the one below. */
    @Override void hall(Dojo d) {
        d.fill(-10, -1, -42, 10, -1, -29, Blocks.MANGROVE_PLANKS);
        int[][] tier = {{9, 6, 0, 6}, {6, 4, 10, 4}, {4, 3, 18, 4}};
        for (int[] t : tier) {
            int w = t[0], l = t[1], y0 = t[2], h = t[3];
            if (y0 > 0) d.fill(-w, y0 - 1, -36 - l, w, y0 - 1, -36 + l, beam);
            for (int x = -w; x <= w; x++) for (int z = -l; z <= l; z++) {
                if (Math.abs(x) != w && Math.abs(z) != l) continue;
                boolean post = Math.abs(x) == w && Math.abs(z) == l || Math.abs(z) == l && x % 3 == 0 || Math.abs(x) == w && z % 3 == 0;
                for (int y = y0; y < y0 + h; y++) {
                    if (y0 == 0 && z == l && Math.abs(x) < 6 && y < 5) { if (post && Math.abs(x) == 3) d.set(x, y, -36 + z, pillar); continue; }
                    d.set(x, y, -36 + z, post ? pillar : y == y0 + h - 1 ? trim : y0 > 0 && y > y0 ? Blocks.BAMBOO_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, Math.abs(z) == l ? z > 0 ? Direction.SOUTH : Direction.NORTH : x > 0 ? Direction.EAST : Direction.WEST).getBlock() : wall);
                }
            }
            d.roof(0, y0 + h, -36, w + 3, l + 3, 4);
        }
        d.fill(-1, 26, -37, 1, 26, -35, roof);
        d.post(0, -36, 27, 31, Blocks.CUT_COPPER);
        d.set(0, 32, -36, Blocks.LIGHTNING_ROD);
        // The altar: a drop of water that never falls.
        d.fill(-3, 0, -41, 3, 0, -40, Blocks.PRISMARINE_BRICKS);
        d.set(0, 1, -41, Blocks.SEA_LANTERN);
        d.set(-2, 1, -41, Blocks.DECORATED_POT);
        d.set(2, 1, -41, Blocks.DECORATED_POT);
        for (int x = -6; x <= 6; x += 3) if (x != 0) d.hang(x, 5, -33, lamp);
        for (int s = -1; s <= 1; s += 2) for (int z = -39; z <= -33; z += 2) d.set(s * 7, 0, z, Blocks.ORANGE_CARPET);
    }

    @Override void light(Dojo d, int x, int z) {
        d.post(x, z, 0, 2, Blocks.STRIPPED_MANGROVE_LOG);
        d.set(x, 3, z, Blocks.MANGROVE_PLANKS);
        int s = x > 0 ? 1 : -1;
        d.set(x + s, 3, z, Blocks.MANGROVE_FENCE);
        d.hang(x + s, 2, z, lamp);
        d.set(x, 4, z, slab);
    }

    /** A round door. */
    @Override void gate(Dojo d) {
        for (int x = -9; x <= 9; x++) for (int y = 0; y <= 11; y++) {
            double q = Math.hypot(x, y - 4);
            if (q < 4.6 || y > 11 - Math.abs(x) / 5) continue;
            d.set(x, y, 26, q < 5.6 ? Blocks.PRISMARINE_BRICKS : y == 0 ? base : Blocks.RED_TERRACOTTA);
        }
        for (int x = -10; x <= 10; x++) {
            int y = 11 - Math.abs(x) / 5 + (Math.abs(x) > 8 ? 1 : 0);
            d.set(x, y + 1, 26, roof);
            d.set(x, y + 1, 27, d.stair(stairs, Direction.NORTH, false, StairsShape.STRAIGHT));
            d.set(x, y + 1, 25, d.stair(stairs, Direction.SOUTH, false, StairsShape.STRAIGHT));
        }
    }

    @Override void decorate(Dojo d) {
        mountain(d, -21, -37, 11, 25);
        mountain(d, 23, -36, 10, 19);
        dragon(d);
        posts(d);
        bamboo(d);
    }

    /** A cliff with a fall in front of it. */
    private static void mountain(Dojo d, int cx, int cz, int wide, int high) {
        for (int x = cx - wide; x <= cx + wide; x++) for (int z = cz - 8; z <= cz + 7; z++) {
            if (!Dojo.inside(x, z) || Math.abs(x) < 13) continue;
            double q = Math.hypot((x - cx) / (double) wide, (z - cz + 2) / 7.5);
            int top = (int) Math.round(high * Math.pow(Math.max(0, 1 - q * q), .55) + d.r.nextInt(3) - 1);
            for (int y = 0; y < top; y++) d.set(x, y, z, y == top - 1 && d.r.nextInt(3) > 0 ? Blocks.MOSS_BLOCK : d.r.nextInt(7) == 0 ? Blocks.MOSSY_COBBLESTONE : d.r.nextInt(3) == 0 ? Blocks.ANDESITE : d.r.nextInt(6) == 0 ? Blocks.TUFF : Blocks.STONE);
            if (top > 8 && d.r.nextInt(9) == 0) d.set(x, top, z, Blocks.AZALEA);
        }
        // The fall is cut into the face.
        int face = cz + 5;
        for (int x = cx - 2; x <= cx + 2; x++) {
            int lip = 0;
            for (int z = cz; z <= face + 1; z++) for (int y = high; y > 0; y--) if (!d.free(x, y, z)) { lip = Math.max(lip, y); break; }
            lip = Math.min(lip, high - 4);
            for (int y = 0; y <= lip; y++) { d.set(x, y, face, Blocks.STONE); d.set(x, y, face + 1, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, y == lip ? 0 : 8)); }
            for (int y = lip + 1; y < high + 3; y++) for (int z = face; z <= face + 1; z++) d.set(x, y, z, Blocks.AIR);
        }
        // The rock holds the water on both sides.
        for (int s = -1; s <= 1; s += 2) for (int k = 3; k <= 5; k++) for (int z = face - 2; z <= face + 1; z++) {
            int top = 0;
            for (int y = high; y > 0; y--) if (d.get(cx + s * 2, y, face + 1).is(Blocks.WATER)) { top = y; break; }
            for (int y = 0; y <= top + 2 - (k - 3) * 3 - d.r.nextInt(2); y++) if (Dojo.inside(cx + s * k, z)) d.set(cx + s * k, y, z, d.r.nextInt(4) == 0 ? Blocks.MOSSY_COBBLESTONE : d.r.nextInt(3) == 0 ? Blocks.ANDESITE : Blocks.STONE);
        }
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = face + 1; z <= face + 6; z++) {
            double q = Math.hypot((x - cx) / 5., (z - face - 2) / 4.);
            if (q > 1.1 || !Dojo.inside(x - 1, z) || !Dojo.inside(x + 1, z) || Math.hypot(x, z) < 23) continue;
            if (q > .85) { d.set(x, 0, z, d.r.nextBoolean() ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE); continue; }
            d.set(x, -1, z, Blocks.WATER);
            d.set(x, -2, z, d.r.nextInt(4) == 0 ? Blocks.SEA_LANTERN : Blocks.PRISMARINE);
            if (q > .5 && d.r.nextInt(5) == 0) d.set(x, 0, z, Blocks.LILY_PAD);
        }
    }

    /** It lies around the western side and looks at the sand. */
    private static void dragon(Dojo d) {
        Vec3 last = null;
        for (int i = 0; i <= 60; i++) {
            double u = i / 60.;
            Vec3 at = new Vec3(-28 + 2.6 * Math.sin(u * 15), 3 + 4 * Math.abs(Math.sin(u * 9.5)) + 3 * u, -24 + 40 * u);
            if (last != null && i % 1 == 0) {
                double r = .6 + 1.3 * Math.sin(Math.PI * Math.min(1, u * 1.15 + .05));
                d.ball(at.x, at.y, at.z, r + .6, () -> (d.r.nextInt(4) == 0 ? Blocks.PRISMARINE_BRICKS : d.r.nextInt(3) == 0 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE).defaultBlockState(), true);
                if (i % 3 == 0) d.set((int) Math.round(at.x), (int) Math.round(at.y + r + .6), (int) Math.round(at.z), Blocks.CUT_COPPER);
            }
            last = at;
        }
        int x = -26, y = 12, z = 17;
        d.ball(x, y, z, 2.9, () -> Blocks.PRISMARINE.defaultBlockState(), false);
        d.fill(x + 2, y - 1, z - 1, x + 5, y, z + 1, Blocks.PRISMARINE_BRICKS);
        d.fill(x + 2, y - 3, z - 1, x + 4, y - 3, z + 1, Blocks.DARK_PRISMARINE);
        for (int s = -1; s <= 1; s += 2) {
            d.set(x + 2, y + 1, z + s, Blocks.SEA_LANTERN);
            d.set(x + 5, y - 2, z + s, Blocks.QUARTZ_BLOCK);
            for (int k = 0; k < 4; k++) d.set(x - k, y + 2 + k, z + s * 2, Blocks.CUT_COPPER);
            d.set(x + 5, y + 1, z + s * 2, Blocks.CHAIN);
        }
        d.fill(x - 1, 0, z, x - 1, y - 2, z, Blocks.PRISMARINE);
    }

    /** Poles of different height, for feet that do not trust the ground. */
    private static void posts(Dojo d) {
        for (int i = 0; i < 9; i++) {
            int x = 22 + i % 3 * 3, z = 17 + i / 3 * 3;
            if (Dojo.inside(x + 1, z + 1) && Math.hypot(x, z) > 24) { d.post(x, z, 0, 1 + (i * 5 % 4), Blocks.STRIPPED_SPRUCE_LOG); d.set(x, 2 + (i * 5 % 4), z, Blocks.STONE_PRESSURE_PLATE); }
        }
    }

    private static void bamboo(Dojo d) {
        for (int i = 0; i < 130; i++) {
            int x = -33 + d.r.nextInt(68), z = -28 + d.r.nextInt(56);
            if (!Dojo.inside(x, z) || Math.hypot(x, z) < 24 || !d.get(x, -1, z).is(Blocks.GRASS_BLOCK) || !d.free(x, 0, z) || !d.free(x, 6, z)) continue;
            if ((x < -20 && z > 6 || z < -20) && d.r.nextInt(3) > 0) {
                int h = 5 + d.r.nextInt(6);
                for (int y = 0; y < h; y++) d.set(x, y, z, Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE, 1).setValue(BambooStalkBlock.LEAVES, y > h - 3 ? BambooLeaves.LARGE : y > h - 5 ? BambooLeaves.SMALL : BambooLeaves.NONE));
            } else d.set(x, 0, z, d.r.nextInt(4) == 0 ? Blocks.BLUE_ORCHID : Blocks.FERN);
        }
    }
}
