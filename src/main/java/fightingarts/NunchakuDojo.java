package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** A quiet place under white trees. The dead like it here, and they help with the sweeping. */
final class NunchakuDojo extends Dojo.Theme {
    NunchakuDojo() {
        rim = Blocks.STRIPPED_WARPED_STEM; path = Blocks.POLISHED_DIORITE; pathWorn = Blocks.DIORITE; base = Blocks.STONE_BRICKS; baseWorn = Blocks.MOSSY_STONE_BRICKS;
        pillar = Blocks.STRIPPED_WARPED_STEM; beam = Blocks.WARPED_PLANKS; wall = Blocks.LIGHT_GRAY_CONCRETE; mat = Blocks.BIRCH_PLANKS; stairs = Blocks.DARK_PRISMARINE_STAIRS; slab = Blocks.DARK_PRISMARINE_SLAB; roof = Blocks.DARK_PRISMARINE; ridge = Blocks.PRISMARINE_BRICKS;
        trim = Blocks.BIRCH_PLANKS; steps = Blocks.STONE_BRICK_STAIRS; fence = Blocks.WARPED_FENCE; lamp = Blocks.SOUL_LANTERN; cloth = Blocks.LIGHT_BLUE_WOOL;
    }

    /** Two links of one chain. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        double p = Math.hypot(x + 4.6, z), q = Math.hypot(x - 4.6, z);
        boolean left = Math.abs(p - 7.3) < 1.05, right = Math.abs(q - 7.3) < 1.05;
        if (left && right) return (z > 0 ? Blocks.WARPED_WART_BLOCK : Blocks.CALCITE).defaultBlockState();
        if (left) return Blocks.WARPED_WART_BLOCK.defaultBlockState();
        if (right) return Blocks.CALCITE.defaultBlockState();
        if (d > 16.8) return Blocks.DARK_PRISMARINE.defaultBlockState();
        if (d > 14.4 && d < 15.4) return (Math.floorMod((int) Math.floor(a * 14), 2) == 0 ? Blocks.CALCITE : Blocks.CYAN_TERRACOTTA).defaultBlockState();
        return (r.nextInt(6) == 0 ? Blocks.TUFF : r.nextInt(4) == 0 ? Blocks.LIGHT_GRAY_TERRACOTTA : Blocks.CYAN_TERRACOTTA).defaultBlockState();
    }

    /** A bell so big that it got the house. */
    @Override void hall(Dojo d) {
        d.fill(-12, -1, -44, 12, 0, -28, Blocks.STONE_BRICKS);
        for (int x = -4; x <= 4; x++) d.set(x, 0, -28, d.stair(steps, Direction.NORTH, false, StairsShape.STRAIGHT));
        d.fill(-11, 0, -43, 11, 0, -30, Blocks.BIRCH_PLANKS);
        for (int s = -1; s <= 1; s += 2) for (int z : new int[]{-43, -36, -30}) { d.fill(s * 11, 1, z, s * 11, 13, z, pillar); d.set(s * 11, 1, z, Blocks.CHISELED_STONE_BRICKS); }
        for (int s = -1; s <= 1; s += 2) { d.beam(s * 11, 13, -43, s * 11, -30, pillar); d.beam(s * 11, 10, -43, s * 11, -30, pillar); }
        d.beam(-12, 13, -43, 12, -43, pillar); d.beam(-12, 13, -30, 12, -30, pillar); d.beam(-12, 13, -36, 12, -36, pillar);
        for (int x = -10; x <= 10; x++) for (int y = 11; y <= 12; y++) if (x % 2 == 0) { d.set(x, y, -30, Blocks.WARPED_FENCE); d.set(x, y, -43, Blocks.WARPED_FENCE); }
        d.roof(0, 14, -36, 15, 11, 6);
        d.fill(-9, 19, -40, 9, 19, -32, roof);
        for (int s = -1; s <= 1; s += 2) for (int z : new int[]{-39, -33}) d.fill(s * 6, 20, z, s * 6, 23, z, pillar);
        d.fill(-5, 20, -39, 5, 23, -39, wall); d.fill(-5, 21, -33, 5, 22, -33, Blocks.LIGHT_BLUE_STAINED_GLASS);
        d.roof(0, 24, -36, 10, 7, 7);
        d.beam(-4, 31, -36, 4, -36, ridge);
        // The bell itself.
        for (int y = 3; y <= 11; y++) {
            double r = y == 3 ? 4.7 : y > 10 ? 2.4 : y > 9 ? 3.4 : 4.2;
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
                double q = Math.hypot(x, z);
                if (q > r || y < 10 && q < r - 1.2) continue;
                d.set(x, y, -36 + z, y == 3 || y == 8 ? Blocks.WAXED_OXIDIZED_CUT_COPPER : y == 5 && (x + z & 1) == 0 ? Blocks.WAXED_EXPOSED_COPPER : Blocks.WAXED_WEATHERED_COPPER);
            }
        }
        d.fill(0, 12, -36, 0, 12, -36, Blocks.CHAIN);
        d.set(0, 4, -36, Blocks.SEA_LANTERN);
        // The log that strikes it.
        d.beam(6, 6, -36, 10, -36, Blocks.STRIPPED_BIRCH_LOG);
        for (int x = 7; x <= 9; x += 2) for (int y = 7; y <= 12; y++) d.set(x, y, -36, Blocks.CHAIN);
        for (int s = -1; s <= 1; s += 2) { d.hang(s * 9, 12, -33, lamp); d.hang(s * 9, 12, -40, lamp); d.set(s * 8, 1, -42, Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true)); d.set(s * 6, 1, -42, Blocks.POTTED_LILY_OF_THE_VALLEY); d.set(s * 7, 1, -42, Blocks.DECORATED_POT); }
    }

    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.POLISHED_DIORITE); d.set(x, 1, z, Blocks.DIORITE_WALL); d.set(x, 2, z, Blocks.POLISHED_DIORITE); d.set(x, 3, z, lamp); d.set(x, 4, z, Blocks.DARK_PRISMARINE_SLAB);
    }

    /** One weapon, put down by somebody very tall. People walk under the chain. */
    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) {
            int q = s;
            for (int y = 0; y <= 15; y++) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (Math.abs(a) + Math.abs(b) < 2) {
                int x = q * (8 - y / 6) + a;
                d.set(x, y, 26 + b, y % 5 == 1 ? Blocks.CALCITE : y > 13 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.STRIPPED_WARPED_HYPHAE);
            }
            d.fill(q * 8 - 2, 0, 24, q * 8 + 2, 0, 28, Blocks.POLISHED_DIORITE);
        }
        for (int x = -6; x <= 6; x++) {
            int y = 12 + (int) Math.round(x * x * .09);
            if (Math.floorMod(x, 2) == 0) { d.set(x, y, 26, Blocks.WAXED_OXIDIZED_COPPER); d.set(x, y + 1, 26, Blocks.WAXED_OXIDIZED_COPPER); } else { d.set(x, y, 25, Blocks.CALCITE); d.set(x, y, 27, Blocks.CALCITE); d.set(x, y, 26, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X)); }
        }
        for (int x = -4; x <= 4; x += 4) { d.set(x, 11, 26, Blocks.CHAIN); d.hang(x, 10, 26, lamp); }
    }

    @Override void decorate(Dojo d) {
        int[][] trees = {{-28, -18, 9}, {-29, 15, 10}, {24, 21, 8}, {22, -27, 9}, {31, -21, 7}, {-20, 24, 7}};
        for (int[] t : trees) tree(d, t[0], t[1], t[2]);
        // Graves in rows. Each has a light, and most have a cup.
        for (int x = -31; x <= -24; x += 3) for (int z = -11; z <= 11; z += 4) {
            if (Math.hypot(x, z) < 24.5 || !Dojo.inside(x - 1, z)) continue;
            int k = d.r.nextInt(4);
            d.set(x, 0, z, k == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS);
            d.set(x, 1, z, k == 1 ? Blocks.STONE_BRICK_WALL : k == 2 ? Blocks.CHISELED_STONE_BRICKS : Blocks.DIORITE_WALL);
            if (k > 1) d.set(x, 2, z, Blocks.STONE_BRICK_SLAB);
            d.set(x + 1, 0, z, d.r.nextInt(3) == 0 ? lamp : d.r.nextInt(2) == 0 ? Blocks.POTTED_WHITE_TULIP : Blocks.WHITE_CANDLE);
            d.set(x + 1, -1, z, Blocks.POLISHED_DIORITE);
        }
        // Strings of lanterns from tree to tree.
        double[][] ropes = {{-28, 11, -18, -29, 12, 15}, {24, 10, 21, -20, 9, 24}};
        for (double[] s : ropes) for (int i = 0; i <= 30; i++) {
            double u = i / 30., sag = 2.5 * Math.sin(Math.PI * u);
            int x = (int) Math.round(s[0] + (s[3] - s[0]) * u), y = (int) Math.round(s[1] + (s[4] - s[1]) * u - sag), z = (int) Math.round(s[2] + (s[5] - s[2]) * u);
            if (Math.hypot(x, z) < 19 || i % 3 != 0) continue;
            if (d.free(x, y, z)) { d.set(x, y, z, Blocks.CHAIN); if (d.free(x, y - 1, z)) d.hang(x, y - 1, z, i % 2 == 0 ? lamp : Blocks.LANTERN); }
        }
        // Hands, half out of the earth, that wave.
        int[][] hands = {{-22, -21}, {24, -20}, {20, 23}};
        for (int[] h : hands) { int x = h[0], z = h[1]; d.fill(x - 1, 0, z, x + 1, 2, z, Blocks.PRISMARINE_BRICKS); for (int k = -1; k <= 1; k++) d.fill(x + k, 3, z, x + k, k == 0 ? 5 : 4, z, Blocks.DARK_PRISMARINE); d.fill(x + 2, 1, z, x + 2, 3, z, Blocks.DARK_PRISMARINE); }
        Block[] low = {Blocks.WHITE_TULIP, Blocks.LILY_OF_THE_VALLEY, Blocks.BLUE_ORCHID, Blocks.FERN, Blocks.SHORT_GRASS, Blocks.AZURE_BLUET};
        for (int i = 0; i < 260; i++) { int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(73); if (Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.GRASS_BLOCK) && d.free(x, 0, z)) d.set(x, 0, z, low[d.r.nextInt(low.length)]); }
    }

    /** White wood that bends, and a crown that keeps falling and is never less. */
    private static void tree(Dojo d, int x, int z, int h) {
        Vec3 root = new Vec3(x, 0, z), top = new Vec3(x + (x < 0 ? 2 : -2), h, z);
        d.line(root, top, .4, () -> Blocks.BIRCH_WOOD.defaultBlockState());
        for (int i = 0; i < 5; i++) {
            double a = i * 1.257 + .4;
            Vec3 tip = top.add(Math.cos(a) * 3.4, -1 + i % 2 * 2, Math.sin(a) * 3.4);
            d.line(top.add(0, -2, 0), tip, 0, () -> Blocks.BIRCH_WOOD.defaultBlockState());
            crown(d, tip, 3);
        }
        crown(d, top.add(0, 1, 0), 3.6);
        for (int i = 0; i < 26; i++) { int px = x - 5 + d.r.nextInt(11), pz = z - 5 + d.r.nextInt(11); if (Dojo.inside(px, pz) && Math.hypot(px, pz) > 22.5 && d.free(px, 0, pz) && d.get(px, -1, pz).is(Blocks.GRASS_BLOCK)) d.set(px, 0, pz, Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + d.r.nextInt(4))); }
    }

    private static void crown(Dojo d, Vec3 at, double r) {
        for (int x = -4; x <= 4; x++) for (int y = -2; y <= 2; y++) for (int z = -4; z <= 4; z++) {
            int px = (int) Math.round(at.x) + x, py = (int) Math.round(at.y) + y, pz = (int) Math.round(at.z) + z;
            if (Math.sqrt(x * x + y * y * 2.4 + z * z) > r - d.r.nextDouble() * .7 || !Dojo.inside(px, pz) || Math.hypot(px, pz) < 20 || !d.free(px, py, pz)) continue;
            d.set(px, py, pz, Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
    }
}
