package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** The top of a mountain, between two hands that somebody left there. */
final class BastaoDojo extends Dojo.Theme {
    BastaoDojo() {
        rim = Blocks.STRIPPED_SPRUCE_LOG; path = Blocks.STONE; pathWorn = Blocks.GRAVEL; base = Blocks.STONE; baseWorn = Blocks.ANDESITE; pillar = Blocks.STRIPPED_SPRUCE_LOG; beam = Blocks.SPRUCE_PLANKS;
        pathWorn = Blocks.COBBLESTONE; wall = Blocks.STONE_BRICKS; mat = Blocks.PACKED_MUD; stairs = Blocks.SPRUCE_STAIRS; slab = Blocks.SPRUCE_SLAB; roof = Blocks.SPRUCE_PLANKS; trim = Blocks.MUD_BRICKS; steps = Blocks.STONE_STAIRS; fence = Blocks.COBBLESTONE_WALL; cloth = Blocks.YELLOW_WOOL;
    }

    /** Rings like in the wood of an old tree, and a crack full of gold from the heart to the rim. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        for (int i = 0; i < 5; i++) { double w = i * Math.TAU / 5 + .5 + .16 * Math.sin(d * .7 + i * 2), off = Math.abs(Math.IEEEremainder(a - w, Math.TAU)) * d; if (d > 3 && off < .75) return Blocks.RAW_GOLD_BLOCK.defaultBlockState(); if (d > 3 && off < 1.5) return Blocks.BROWN_TERRACOTTA.defaultBlockState(); }
        if (d < 2.6) return Blocks.RAW_GOLD_BLOCK.defaultBlockState();
        if (d < 3.6) return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        if (d > 16.7) return Blocks.POLISHED_ANDESITE.defaultBlockState();
        double ring = (d + .5 * Math.sin(a * 5)) % 3.4;
        return (ring < .9 ? Blocks.TUFF : r.nextInt(6) == 0 ? Blocks.COBBLESTONE : r.nextInt(4) == 0 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
    }

    private static BlockState rock(Dojo d, int y) {
        int k = d.r.nextInt(12);
        return (y > 27 ? k < 9 ? Blocks.SNOW_BLOCK : Blocks.STONE : k < 2 ? Blocks.ANDESITE : k == 2 ? Blocks.TUFF : k == 3 ? Blocks.COBBLESTONE : k == 4 && y < 12 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE).defaultBlockState();
    }

    /** The peak behind the sand has a face. He lives in the mouth of it. */
    @Override void hall(Dojo d) {
        for (int x = -20; x <= 20; x++) for (int z = -45; z <= -29; z++) {
            if (!Dojo.inside(x, z)) continue;
            double n = Math.sin(x * .7) * 1.4 + Math.sin(z * .9 + x * .3) * 1.2 + Math.sin(x * .23 + 2) * 2;
            double high = 33 - Math.abs(x) * 1.25 - Math.pow(Math.max(0, z + 37), 1.35) * .9 - Math.max(0, -43 - z) * 2 + n;
            if (Math.abs(x) < 9 && z < -30) high = Math.max(high, 24 + n * .4 - Math.max(0, z + 34) * 1.2);
            for (int y = 0; y <= Math.min(high, Dojo.HIGH - 2); y++) d.set(x, y, z, rock(d, y));
        }
        // Brow, nose, eyes.
        for (int x = -9; x <= 9; x++) for (int k = 0; k < 2; k++) d.fill(x, 18 - Math.abs(x) / 5 + k, -33, x, 18 - Math.abs(x) / 5 + k, -29 - k, k == 0 ? Blocks.STONE : Blocks.ANDESITE);
        for (int y = 9; y <= 17; y++) { int w = y < 11 ? 2 : 1, out = (17 - y) / 3; d.fill(-w, y, -33, w, y, -31 + out, Blocks.STONE); }
        for (int s = -1; s <= 1; s += 2) {
            d.fill(s * 3, 13, -32, s * 7, 16, -30, Blocks.AIR);
            d.fill(s * 3, 13, -33, s * 7, 16, -33, Blocks.BLACK_CONCRETE);
            d.fill(s * 4, 14, -33, s * 6, 15, -33, Blocks.SHROOMLIGHT);
            d.fill(s * 2, 12, -32, s * 8, 12, -30, Blocks.ANDESITE);
            d.fill(s * 10, 3, -33, s * 11, 11, -30, Blocks.STONE);
        }
        // Beard of roots and a mouth that is a room.
        for (int x = -8; x <= 8; x++) { d.set(x, 7, -30, Blocks.ANDESITE); d.set(x, 8, -30, Blocks.STONE); if (Math.abs(x) % 3 == 1) d.fill(x, 6, -30, x, 7, -30, Blocks.CALCITE); }
        for (int x = -8; x <= 8; x++) for (int z = -42; z <= -28; z++) for (int y = 0; y <= 6; y++) if (Math.abs(x) < 8 - Math.max(0, y - 3) && z > -42) d.set(x, y, z, y == 6 && z == -30 && Math.abs(x) % 3 == 1 ? Blocks.CALCITE : Blocks.AIR);
        d.fill(-9, -1, -42, 9, -1, -28, Blocks.PACKED_MUD);
        d.fill(-3, -1, -40, 3, -1, -30, Blocks.YELLOW_TERRACOTTA);
        for (int i = -5; i <= 5; i += 2) { d.fill(i, 1, -41, i, 5, -41, Blocks.STRIPPED_SPRUCE_LOG); d.set(i, 0, -41, Blocks.CHISELED_STONE_BRICKS); d.set(i, 5, -41, Blocks.RAW_GOLD_BLOCK); d.set(i, 1, -41, Blocks.RAW_GOLD_BLOCK); }
        d.set(0, 0, -37, Blocks.CAMPFIRE);
        for (int s = -1; s <= 1; s += 2) { d.set(s * 6, 0, -36, Blocks.HAY_BLOCK); d.set(s * 6, 0, -35, Blocks.HAY_BLOCK); d.set(s * 6, 0, -32, Blocks.DECORATED_POT); d.set(s * 7, 0, -39, Blocks.BARREL); d.set(s * 5, 5, -34, Blocks.CHAIN); d.hang(s * 5, 4, -34, lamp); d.set(s * 5, 6, -34, Blocks.STONE); }
    }

    /** Stones on stones. Nobody glued them. */
    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.ANDESITE); d.set(x, 1, z, Blocks.COBBLESTONE_WALL); d.set(x, 2, z, Blocks.TUFF); d.set(x, 3, z, Blocks.COBBLESTONE_WALL); d.set(x, 4, z, lamp);
        int s = x > 0 ? 1 : -1, t = z > 0 ? 1 : -1;
        if (d.free(x + s, 0, z)) d.set(x + s, 0, z, Blocks.COBBLESTONE_SLAB);
        if (d.free(x, 0, z + t)) d.set(x, 0, z + t, Blocks.MOSSY_COBBLESTONE_SLAB);
    }

    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) { int q = s; d.line(new Vec3(s * 7, 0, 26), new Vec3(s * 6, 9, 26), 1, () -> rock(d, 5)); d.set(q * 6, 5, 28, Blocks.RAW_GOLD_BLOCK); d.fill(q * 9, 0, 26, q * 9, 12, 26, Blocks.STRIPPED_SPRUCE_LOG); d.set(q * 9, 13, 26, Blocks.RAW_GOLD_BLOCK); }
        for (int x = -9; x <= 9; x++) for (int z = 25; z <= 27; z++) for (int y = 10; y <= 12 - Math.abs(x) / 6; y++) d.set(x, y, z, rock(d, 5));
        for (int x = -4; x <= 4; x += 4) d.hang(x, 9, 26, lamp);
        d.ball(1, 15, 26, 2.6, () -> rock(d, 5), true);
    }

    @Override void decorate(Dojo d) {
        hand(d, -28, 0, 1);
        int[][] firs = {{-29, -19, 13}, {-24, -24, 11}, {-30, 16, 12}, {-24, 21, 14}, {24, 21, 12}, {31, 18, 10}, {23, -25, 14}, {31, -20, 12}, {27, -29, 15}, {-19, 25, 9}};
        for (int[] f : firs) fir(d, f[0], f[1], f[2]);
        int[][] stones = {{20, 24, 2}, {-26, 24, 2}, {33, -24, 2}, {-32, -14, 2}, {28, 25, 1}, {17, -25, 2}};
        for (int[] s : stones) if (Dojo.inside(s[0] + 2, s[1] + 2) && Dojo.inside(s[0] - 2, s[1] - 2)) d.ball(s[0], 0, s[1], s[2] + .6, () -> rock(d, 3), true);
        // Flags for the wind to read.
        Block[] wool = {Blocks.YELLOW_WOOL, Blocks.WHITE_WOOL, Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.BLUE_WOOL};
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i <= 12; i++) { int x = s * (9 + i), y = 12 - (int) Math.round(2.4 * Math.sin(Math.PI * i / 12.)) - i / 3, z = 26 - i / 2; if (Dojo.inside(x, z) && Math.hypot(x, z) > 21) d.set(x, y + 1, z, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X)); if (i % 2 == 1 && Dojo.inside(x, z) && Math.hypot(x, z) > 21) d.set(x, y, z, wool[(i / 2 + (s > 0 ? 2 : 0)) % 5]); }
        for (int i = 0; i < 220; i++) { int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(73); if (Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.GRASS_BLOCK) && d.free(x, 0, z)) d.set(x, 0, z, i % 5 == 0 ? Blocks.SNOW : i % 3 == 0 ? Blocks.FERN : i % 7 == 0 ? Blocks.DANDELION : Blocks.SHORT_GRASS); }
    }

    /** It is open, and it is warm. side is where the palm looks. */
    private static void hand(Dojo d, int cx, int cz, int side) {
        for (int z = -9; z <= 9; z++) for (int y = 0; y <= 10; y++) for (int k = 0; k <= 3; k++) {
            if (Math.abs(z) > 7.5 - Math.pow(Math.max(0, 3 - y), 1.3) * .7 + (y > 8 ? -.5 : 0)) continue;
            int x = cx - side * (k - 1);
            if (Dojo.inside(x, cz + z)) d.set(x, y, cz + z, k == 0 && y > 2 && y < 9 && (Math.abs(z * .8 - y + 5) < .8 || Math.abs(y - 6 + z * .25) < .7) ? Blocks.RAW_GOLD_BLOCK.defaultBlockState() : rock(d, 5));
        }
        for (int f = 0; f < 4; f++) {
            double z = cz - 6 + f * 4, h = f == 0 ? 7 : f == 3 ? 6 : f == 1 ? 10 : 9;
            Vec3 a = new Vec3(cx, 10, z), b = a.add(side * 1., h * .55, (f - 1.5) * .5), c = b.add(side * 3.2, h * .45, (f - 1.5) * .3);
            d.line(a, b, 1.1, () -> rock(d, 5));
            d.line(b, c, .9, () -> rock(d, 5));
            d.line(b.add(side * 1.3, -.3, -.9), b.add(side * 1.3, -.3, .9), 0, () -> Blocks.RAW_GOLD_BLOCK.defaultBlockState());
        }
        d.line(new Vec3(cx, 4, cz + 8), new Vec3(cx + side, 9, cz + 11), 1.1, () -> rock(d, 5));
        d.line(new Vec3(cx + side, 9, cz + 11), new Vec3(cx + side * 2.5, 12.5, cz + 10.5), .9, () -> rock(d, 5));
    }

    private static void fir(Dojo d, int x, int z, int h) {
        if (!Dojo.inside(x, z)) return;
        for (int y = 0; y < h; y++) d.set(x, y, z, Blocks.SPRUCE_LOG);
        for (int y = 3; y <= h + 1; y++) {
            double r = (h + 2 - y) * .33 + (y % 2 == 0 ? .9 : -.1);
            for (int a = -5; a <= 5; a++) for (int b = -5; b <= 5; b++) if (Math.hypot(a, b) < r && Dojo.inside(x + a, z + b) && Math.hypot(x + a, z + b) > 20 && d.free(x + a, y, z + b)) { d.set(x + a, y, z + b, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)); if (y % 2 == 0 && Math.hypot(a, b) > r - 1.2 && d.free(x + a, y + 1, z + b) && d.r.nextInt(3) == 0) d.set(x + a, y + 1, z + b, Blocks.SNOW); }
        }
    }
}
