package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** The night in which the moon was cut. Everything here has a clean edge where something is missing. */
final class SaqueDojo extends Dojo.Theme {
    SaqueDojo() {
        rim = Blocks.POLISHED_BASALT; path = Blocks.POLISHED_BLACKSTONE; pathWorn = Blocks.BLACKSTONE; base = Blocks.POLISHED_BLACKSTONE_BRICKS; baseWorn = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS;
        ground = Blocks.PODZOL; pillar = Blocks.STRIPPED_DARK_OAK_LOG; beam = Blocks.DARK_OAK_PLANKS; wall = Blocks.BLACK_TERRACOTTA; mat = Blocks.DARK_OAK_PLANKS; trim = Blocks.CRIMSON_PLANKS;
        stairs = Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS; slab = Blocks.POLISHED_BLACKSTONE_BRICK_SLAB; roof = Blocks.POLISHED_BLACKSTONE_BRICKS; ridge = Blocks.CRIMSON_PLANKS; fence = Blocks.NETHER_BRICK_FENCE; cloth = Blocks.RED_WOOL;
    }

    /** One line from side to side. The halves do not quite fit any more. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        double line = x * .5 + z * .866;
        if (Math.abs(line) < .55) return Blocks.RED_CONCRETE.defaultBlockState();
        if (Math.abs(line) < 1.2) return Blocks.NETHER_WART_BLOCK.defaultBlockState();
        double shift = line > 0 ? 1.6 : -1.6, q = Math.hypot(x + shift * .866, z - shift * .5);
        if (q > 11 && q < 12.2 || q > 5 && q < 5.8) return Blocks.RED_NETHER_BRICKS.defaultBlockState();
        if (d > 16.8) return Blocks.BLACKSTONE.defaultBlockState();
        return (r.nextInt(7) == 0 ? Blocks.BLACKSTONE : r.nextInt(3) == 0 ? Blocks.BLACK_TERRACOTTA : Blocks.POLISHED_BLACKSTONE).defaultBlockState();
    }

    @Override void hall(Dojo d) {
        // A low shrine, so that the moon has room.
        d.fill(-11, -1, -41, 11, -1, -29, Blocks.DARK_OAK_PLANKS);
        for (int x = -10; x <= 10; x += 5) for (int z = -40; z <= -30; z += 5) if (Math.abs(x) == 10 || z == -40 || z == -30) d.post(x, z, 0, 4, pillar);
        for (int x = -9; x <= 9; x++) if (x % 5 != 0) for (int y = 0; y <= 4; y++) d.set(x, y, -40, y == 2 ? Blocks.CRIMSON_PLANKS : wall);
        for (int s = -1; s <= 1; s += 2) for (int z = -39; z <= -31; z++) if (z % 5 != 0) for (int y = 0; y <= 4; y++) d.set(s * 10, y, z, y == 0 || y == 4 ? beam : Blocks.BLACK_STAINED_GLASS_PANE);
        d.fill(-10, 5, -40, 10, 5, -30, beam);
        d.roof(0, 6, -35, 13, 8, 5);
        d.fill(-8, 11, -38, 8, 11, -32, roof);
        // The blade on its stand.
        d.fill(-3, 0, -39, 3, 0, -39, Blocks.POLISHED_BLACKSTONE);
        for (int x = -2; x <= 2; x++) d.set(x, 1, -39, x == 2 ? Blocks.CRIMSON_FENCE.defaultBlockState() : Blocks.END_ROD.defaultBlockState().setValue(RodBlock.FACING, Direction.EAST));
        for (int s = -1; s <= 1; s += 2) { d.set(s * 4, 0, -39, Blocks.RED_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true)); d.hang(s * 5, 4, -33, lamp); }
        moon(d);
    }

    /** Most of it is still up there. */
    private static void moon(Dojo d) {
        double cx = 0, cy = 26;
        for (int x = -12; x <= 12; x++) for (int y = 14; y <= 39; y++) for (int w = 0; w < 2; w++) {
            double q = Math.hypot(x - cx, y - cy), line = (x - cx) * .62 + (y - cy) * .78;
            if (q > 11.6 || Math.abs(line - 2.2) < 1.1) continue;
            int far = line > 2.2 ? 2 : 0;
            double crater = Math.min(Math.hypot(x + 4, y - 23) - 2.4, Math.min(Math.hypot(x - 3, y - 20) - 1.6, Math.hypot(x + 2, y - 31) - 1.5));
            Block b = crater < 0 ? Blocks.RED_NETHER_BRICKS : Math.abs(line - 2.2) < 2 ? Blocks.SHROOMLIGHT : q > 10.4 ? Blocks.RED_CONCRETE : d.r.nextInt(5) == 0 ? Blocks.REDSTONE_BLOCK : Blocks.RED_CONCRETE;
            int px = x + far, py = y + far;
            if (py < Dojo.HIGH) d.set(px, py, -43 - w, b);
        }
        for (int i = 0; i < 12; i++) { double t = -9 + i * 1.7; d.ball(t * .78 + 2 + d.r.nextInt(3), cy - t * .62 + 2, -43, .9 + d.r.nextDouble() * .7, () -> Blocks.RED_CONCRETE.defaultBlockState(), true); }
    }

    /** A stone lantern with its head beside it. */
    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.POLISHED_BLACKSTONE); d.set(x, 1, z, Blocks.BLACKSTONE_WALL);
        if (Math.floorMod(x * 7 + z * 3, 3) == 0) {
            int s = x > 0 ? 1 : -1;
            d.set(x, 2, z, slab); d.set(x + s, 0, z, Blocks.POLISHED_BLACKSTONE); d.set(x + s, 1, z, lamp);
        } else { d.set(x, 2, z, Blocks.POLISHED_BLACKSTONE); d.set(x, 3, z, Blocks.LANTERN); d.set(x, 4, z, slab); }
    }

    /** The gate was cut too. Its upper half slid a step to the side. */
    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) {
            int cut = s < 0 ? 6 : 4;
            d.fill(s * 6, 0, 26, s * 6, cut, 26, Blocks.STRIPPED_CRIMSON_STEM);
            d.fill(s * 6 - 1, 0, 25, s * 6 + 1, 0, 27, Blocks.POLISHED_BLACKSTONE);
            d.fill(s * 6 + 2, cut + 1, 26, s * 6 + 2, 9, 26, Blocks.STRIPPED_CRIMSON_STEM);
            d.set(s * 6, cut, 26, Blocks.SHROOMLIGHT); d.set(s * 6 + 2, cut + 1, 26, Blocks.SHROOMLIGHT);
        }
        d.beam(-7, 7, 26, 11, 26, Blocks.STRIPPED_CRIMSON_STEM);
        for (int x = -8; x <= 12; x++) { int lift = x < -6 || x > 10 ? 1 : 0; d.set(x, 10 + lift, 26, Blocks.CRIMSON_PLANKS); for (int w = -1; w <= 1; w++) d.set(x, 11 + lift, 26 + w, slab); }
    }

    @Override void decorate(Dojo d) {
        int[][] at = {{-27, -22, 15}, {-31, -12, 12}, {-26, 20, 14}, {-31, 11, 11}, {24, 21, 13}, {31, 19, 10}, {23, -26, 15}, {30, -22, 12}, {-20, -33, 13}, {19, -36, 12}};
        for (int i = 0; i < at.length; i++) pine(d, at[i][0], at[i][1], at[i][2], i % 3 == 1);
        statue(d, -27, -3); statue(d, -28, 4);
        // A black pond that still shows a whole moon.
        for (int x = -32; x <= -22; x++) for (int z = -11; z <= -6; z++) {
            double q = Math.hypot((x + 27) / 4.6, (z + 8.5) / 2.6);
            if (q > 1 || Math.hypot(x, z) < 23.5) continue;
            d.set(x, -1, z, Blocks.WATER); d.set(x, -2, z, Math.hypot(x + 27, z + 8.5) < 1.9 ? Blocks.SHROOMLIGHT : Blocks.BLACK_CONCRETE);
        }
        Block[] low = {Blocks.CRIMSON_ROOTS, Blocks.DEAD_BUSH, Blocks.POPPY, Blocks.FERN, Blocks.RED_TULIP};
        for (int i = 0; i < 150; i++) {
            int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(73);
            if (!Dojo.inside(x, z) || !d.get(x, -1, z).is(Blocks.PODZOL) || !d.free(x, 0, z)) continue;
            Block b = low[d.r.nextInt(low.length)];
            d.set(x, 0, z, b == Blocks.CRIMSON_ROOTS ? Blocks.DEAD_BUSH : b);
        }
    }

    private static void pine(Dojo d, int x, int z, int h, boolean cut) {
        int top = cut ? h / 2 : h;
        for (int y = 0; y < top; y++) d.set(x, y, z, y == top - 1 && cut ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_LOG);
        if (cut) { for (int k = 0; k < 6; k++) { int px = x + 1 + k, pz = z + 2; if (Dojo.inside(px + 1, pz) && Math.hypot(px, pz) > 24 && d.free(px, 0, pz)) d.set(px, 0, pz, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X)); } return; }
        for (int y = 4; y <= h + 1; y++) {
            double r = (h + 2 - y) * .34 + (y % 3 == 0 ? 1.1 : -.2);
            for (int a = -5; a <= 5; a++) for (int b = -5; b <= 5; b++) if (Math.hypot(a, b) < r && Dojo.inside(x + a, z + b) && d.free(x + a, y, z + b)) d.set(x + a, y, z + b, Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
    }

    /** A warrior who did not see it coming. */
    private static void statue(Dojo d, int x, int z) {
        d.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, Blocks.POLISHED_BLACKSTONE);
        d.fill(x, 1, z - 1, x, 2, z - 1, Blocks.STONE); d.fill(x, 1, z + 1, x, 2, z + 1, Blocks.STONE);
        d.fill(x, 3, z - 1, x, 3, z + 1, Blocks.POLISHED_ANDESITE);
        d.fill(x, 4, z - 1, x, 5, z + 1, Blocks.STONE); d.set(x, 4, z - 1, d.stair(Blocks.STONE_STAIRS, Direction.SOUTH, false, StairsShape.STRAIGHT)); d.set(x, 5, z - 1, Blocks.AIR);
        d.fill(x + 1, 5, z, x + 1, 6, z + 1, Blocks.ANDESITE); d.set(x + 1, 7, z, Blocks.POLISHED_ANDESITE);
        d.set(x + 2, 0, z - 1, Blocks.COBBLESTONE_SLAB);
    }
}
