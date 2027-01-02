package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** A fair that the wind took with it, and then put down again with great care. */
final class YoyoDojo extends Dojo.Theme {
    YoyoDojo() {
        rim = Blocks.STRIPPED_BIRCH_LOG; path = Blocks.SMOOTH_QUARTZ; pathWorn = Blocks.CALCITE; base = Blocks.QUARTZ_BRICKS; baseWorn = Blocks.CALCITE; pillar = Blocks.STRIPPED_BIRCH_LOG; beam = Blocks.BIRCH_PLANKS; wall = Blocks.WHITE_CONCRETE; mat = Blocks.BIRCH_PLANKS;
        stairs = Blocks.QUARTZ_STAIRS; slab = Blocks.QUARTZ_SLAB; roof = Blocks.LIGHT_BLUE_CONCRETE; ridge = Blocks.YELLOW_CONCRETE; trim = Blocks.LIGHT_BLUE_TERRACOTTA; steps = Blocks.QUARTZ_STAIRS; fence = Blocks.BIRCH_FENCE; cloth = Blocks.LIGHT_BLUE_WOOL;
    }

    /** A spiral. If you look at it for long, it turns. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d < 1.5) return Blocks.GOLD_BLOCK.defaultBlockState();
        if (d < 2.7) return Blocks.WHITE_CONCRETE.defaultBlockState();
        if (d > 16.6) return Blocks.YELLOW_TERRACOTTA.defaultBlockState();
        double w = (a + d * .16) / Math.TAU * 8;
        int k = Math.floorMod((int) Math.floor(w), 4);
        return (k == 0 ? Blocks.LIGHT_BLUE_CONCRETE : k == 2 ? Blocks.LIGHT_BLUE_WOOL : r.nextInt(7) == 0 ? Blocks.CALCITE : Blocks.WHITE_CONCRETE).defaultBlockState();
    }

    private static Block stripe(int i) { return Math.floorMod(i, 4) < 2 ? Blocks.LIGHT_BLUE_WOOL : Blocks.WHITE_WOOL; }

    /** The big top, with one side rolled up. */
    @Override void hall(Dojo d) {
        int cz = -36;
        for (int x = -19; x <= 19; x++) for (int z = -45; z <= -28; z++) {
            double q = Math.hypot(x / 1.0, (z - cz) * 2.1), a = Math.atan2((z - cz) * 2.1, x);
            int s = (int) Math.floor((a + Math.PI) / Math.TAU * 32);
            if (q > 19 || !Dojo.inside(x, z)) continue;
            d.set(x, -1, z, (int) q % 6 < 3 ? Blocks.BIRCH_PLANKS : Blocks.STRIPPED_BIRCH_WOOD);
            boolean open = z > cz && Math.abs(x) < 11;
            boolean skin = q > 17.2 || Math.hypot(Math.abs(x) + 1, (z - cz) * 2.1) > 19 || Math.hypot(x, (Math.abs(z - cz) + 1) * 2.1) > 19;
            if (skin && !open) for (int y = 0; y <= 7; y++) d.set(x, y, z, stripe(s));
            // The roof hangs like cloth hangs.
            double top = 8 + 20 * Math.pow(1 - q / 19.5, 1.7);
            double next = 8 + 20 * Math.pow(Math.max(0, 1 - (q + 1.6) / 19.5), 1.7);
            for (int y = (int) Math.floor(next); y <= top; y++) d.set(x, y, z, q > 17.2 && y < 9 ? Blocks.YELLOW_WOOL : stripe(s));
        }
        for (int s = -1; s <= 1; s += 2) { d.post(s * 11, -28, 0, 9, pillar); d.set(s * 11, 10, -28, Blocks.GOLD_BLOCK); }
        for (int x = -10; x <= 10; x++) if (x % 3 == 0) { d.set(x, 7, -28, stripe(x)); d.set(x, 8, -28, Blocks.YELLOW_WOOL); } else d.set(x, 8, -28, stripe(x));
        d.post(0, cz, 0, 31, Blocks.STRIPPED_BIRCH_LOG);
        for (int i = 0; i < 6; i++) d.fill(1 + i, 31 - i / 3, cz, 1 + i, 30 - (i < 4 ? 1 : 0), cz, i % 2 == 0 ? Blocks.YELLOW_WOOL : Blocks.LIGHT_BLUE_WOOL);
        d.set(0, 32, cz, Blocks.GOLD_BLOCK);
        // Trapeze, hoops, a wall full of toys.
        for (int s = -1; s <= 1; s += 2) {
            for (int y = 6; y <= 13; y++) { d.set(s * 5, y, -35, Blocks.CHAIN); d.set(s * 8, y, -35, y < 12 ? Blocks.CHAIN : d.get(s * 8, y, -35).getBlock()); }
            for (int x = 5; x <= 8; x++) d.set(s * x, 5, -35, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            for (int x = 3; x <= 9; x += 3) { toy(d, s * x, 3, -42, 1.4, x % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.CYAN_CONCRETE); d.set(s * x, 0, -41, Blocks.BARREL); }
            d.set(s * 9, 0, -32, Blocks.BIRCH_PLANKS); d.set(s * 9, 1, -32, Blocks.CAKE);
            d.hang(s * 3, 9, -32, lamp); d.set(s * 3, 10, -32, Blocks.CHAIN);
        }
    }

    /** A yo-yo that looks south. */
    private static void toy(Dojo d, int cx, int cy, int z, double r, Block body) {
        for (int x = (int) -r - 1; x <= r + 1; x++) for (int y = (int) -r - 1; y <= r + 1; y++) {
            double q = Math.hypot(x, y);
            if (q > r + .3) continue;
            d.set(cx + x, cy + y, z, q < r * .3 ? Blocks.GOLD_BLOCK : q > r - .8 && r > 2 ? Blocks.WHITE_CONCRETE : body);
        }
    }

    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.QUARTZ_PILLAR); d.post(x, z, 1, 3, Blocks.BIRCH_FENCE); d.set(x, 4, z, lamp);
        Block b = (x + z & 1) == 0 ? Blocks.YELLOW_WOOL : Blocks.LIGHT_BLUE_WOOL;
        d.set(x, 3, z, b);
    }

    @Override void shed(Dojo d) {
        for (int z = -14; z <= 14; z += 14) for (int x : new int[]{25, 33}) d.post(x, z, 0, 4, pillar);
        for (int z = -15; z <= 15; z++) for (int x = 24; x <= 34; x++) { int y = 5 + (5 - Math.abs(x - 29)) / 2; d.set(x, y, z, stripe(z)); if (x == 24 || x == 34) if (Math.floorMod(z, 3) != 1) d.set(x, 4, z, stripe(z)); }
        for (int z = -10; z <= 10; z += 5) { d.set(27, 6, z, Blocks.CHAIN); d.hang(27, 5, z, lamp); }
        for (int z = -12; z <= 12; z += 3) d.set(33, 0, z, z % 2 == 0 ? Blocks.BARREL : Blocks.YELLOW_WOOL);
    }

    /** Two toys as high as a house, and one string between them. */
    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) {
            d.fill(s * 9 - 2, 0, 24, s * 9 + 2, 0, 28, Blocks.QUARTZ_BRICKS);
            for (int k = 0; k < 3; k++) toy(d, s * 9, 5, 25 + k, k == 1 ? 1.6 : 4, k == 1 ? Blocks.STRIPPED_BIRCH_WOOD : s < 0 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.YELLOW_CONCRETE);
        }
        for (int x = -8; x <= 8; x++) { int y = 11 + (int) Math.round(1.6 * Math.cos(x * .39)); d.set(x, y, 26, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X)); if (x % 2 == 0) d.set(x, y - 1, 26, x % 4 == 0 ? Blocks.YELLOW_WOOL : Blocks.LIGHT_BLUE_WOOL); }
        for (int s = -1; s <= 1; s += 2) for (int y = 9; y <= 11; y++) d.set(s * 9, y, 26, Blocks.CHAIN);
    }

    @Override void decorate(Dojo d) {
        mill(d, -28, -9, 17, 7); mill(d, -29, 13, 12, 5); mill(d, 24, -28, 15, 6);
        balloon(d, 27, 24); nest(d, -25, -22);
        // Bits of cloud that forgot to go home.
        int[][] clouds = {{-31, 3, 20}, {33, 9, -20}, {31, 14, 4}, {-20, 15, 24}, {-31, 21, -28}, {16, 4, 27}};
        for (int[] c : clouds) for (int k = 0; k < 3; k++) cloud(d, c[0] - 2 + k * 2, c[1] + k % 2, c[2], 1.8 + k % 2 * .7);
        Block[] low = {Blocks.DANDELION, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.SHORT_GRASS, Blocks.AZURE_BLUET, Blocks.SHORT_GRASS};
        for (int i = 0; i < 260; i++) { int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(73); if (Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.GRASS_BLOCK) && d.free(x, 0, z)) d.set(x, 0, z, low[d.r.nextInt(low.length)]); }
    }

    private static void cloud(Dojo d, double cx, double cy, double cz, double r) {
        for (int x = (int) -r - 1; x <= r + 1; x++) for (int y = -1; y <= 1; y++) for (int z = (int) -r - 1; z <= r + 1; z++) { int px = (int) cx + x, py = (int) cy + y, pz = (int) cz + z; if (Math.sqrt(x * x + y * y * 3 + z * z) < r && Dojo.inside(px, pz) && Math.hypot(px, pz) > 21 && d.free(px, py, pz)) d.set(px, py, pz, y < 0 ? Blocks.WHITE_STAINED_GLASS : Blocks.WHITE_WOOL); }
    }

    /** It looks east, over the sand. */
    private static void mill(Dojo d, int cx, int cz, int h, int sail) {
        for (int y = 0; y <= h; y++) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
            double r = 3.2 - 1.1 * y / h, q = Math.hypot(x, z);
            if (q > r || q < r - 1.25 && y < h) continue;
            if (Dojo.inside(cx + x, cz + z)) d.set(cx + x, y, cz + z, y % 6 == 5 ? Blocks.LIGHT_BLUE_TERRACOTTA : y % 6 == 2 && (x == 0 || z == 0) ? Blocks.YELLOW_STAINED_GLASS : d.r.nextInt(5) == 0 ? Blocks.CALCITE : Blocks.WHITE_CONCRETE);
        }
        for (int y = 1; y <= 3; y++) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (Math.hypot(x, z) < 3.4 - y && Dojo.inside(cx + x, cz + z)) d.set(cx + x, h + y, cz + z, Blocks.LIGHT_BLUE_CONCRETE);
        int x = cx + 4;
        d.set(cx + 3, h - 1, cz, Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        d.set(x, h - 1, cz, Blocks.GOLD_BLOCK);
        for (int k = 0; k < 4; k++) for (int i = 1; i <= sail; i++) {
            double a = k * Math.PI / 2 + .45, ca = Math.cos(a), sa = Math.sin(a);
            d.set(x, h - 1 + (int) Math.round(sa * i), cz + (int) Math.round(ca * i), Blocks.STRIPPED_BIRCH_WOOD);
            if (i > 1) for (int w = 1; w <= 2; w++) d.set(x, h - 1 + (int) Math.round(sa * i + ca * w), cz + (int) Math.round(ca * i - sa * w), k % 2 == 0 ? Blocks.YELLOW_WOOL : Blocks.WHITE_WOOL);
        }
    }

    private static void balloon(Dojo d, int cx, int cz) {
        for (int x = -6; x <= 6; x++) for (int y = -6; y <= 7; y++) for (int z = -6; z <= 6; z++) {
            double r = y < 0 ? 5.6 * Math.pow(Math.max(0, 1 + y / 7.), .6) : 5.6 * Math.sqrt(Math.max(0, 1 - y * y / 44.)), q = Math.hypot(x, z);
            if (q > r || q < r - 1.3 && y < 6) continue;
            if (Dojo.inside(cx + x, cz + z)) d.set(cx + x, 22 + y, cz + z, Math.abs(y) == 1 ? Blocks.YELLOW_WOOL : stripe((int) Math.floor((Math.atan2(z, x) + Math.PI) / Math.TAU * 16)));
        }
        d.fill(cx - 1, 11, cz - 1, cx + 1, 12, cz + 1, Blocks.BARREL); d.set(cx, 12, cz, Blocks.CAMPFIRE);
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) for (int y = 13; y <= 16; y++) d.set(cx + s, y, cz + t, Blocks.CHAIN);
        for (int y = 0; y <= 10; y++) d.set(cx, y, cz, Blocks.CHAIN);
    }

    /** Somebody big sleeps up here. There are eggs, and a crown of sticks. */
    private static void nest(Dojo d, int cx, int cz) {
        d.fill(cx - 1, 0, cz - 1, cx + 1, 15, cz + 1, Blocks.CALCITE);
        d.ball(cx, 6, cz, 3, () -> Blocks.QUARTZ_BRICKS.defaultBlockState(), true);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            double q = Math.hypot(x, z);
            if (q > 5.3 || !Dojo.inside(cx + x, cz + z)) continue;
            d.set(cx + x, 16, cz + z, q > 3.6 ? Blocks.STRIPPED_OAK_WOOD : Blocks.HAY_BLOCK);
            if (q > 3.6) d.set(cx + x, 17, cz + z, d.r.nextInt(3) == 0 ? Blocks.OAK_FENCE : Blocks.HAY_BLOCK);
        }
        for (int[] e : new int[][]{{-1, -1}, {1, 0}, {-1, 1}}) { d.fill(cx + e[0], 17, cz + e[1], cx + e[0], 18, cz + e[1], Blocks.WHITE_CONCRETE); d.set(cx + e[0], 17, cz + e[1], Blocks.LIGHT_BLUE_CONCRETE); }
        d.set(cx + 2, 17, cz + 2, Blocks.GOLD_BLOCK);
    }
}
