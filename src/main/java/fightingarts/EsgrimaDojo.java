package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** An open concert hall. The audience came forty years ago and never left. */
final class EsgrimaDojo extends Dojo.Theme {
    EsgrimaDojo() {
        rim = Blocks.QUARTZ_PILLAR; path = Blocks.POLISHED_DIORITE; pathWorn = Blocks.SNOW_BLOCK; base = Blocks.POLISHED_DEEPSLATE; baseWorn = Blocks.DEEPSLATE_BRICKS;
        pillar = Blocks.QUARTZ_PILLAR; beam = Blocks.CRIMSON_PLANKS; wall = Blocks.QUARTZ_BRICKS; mat = Blocks.CRIMSON_PLANKS; trim = Blocks.DARK_OAK_PLANKS;
        stairs = Blocks.PURPUR_STAIRS; slab = Blocks.PURPUR_SLAB; fence = Blocks.DARK_OAK_FENCE; cloth = Blocks.PURPLE_WOOL; lamp = Blocks.SOUL_LANTERN;
    }

    /** Five lines go around it, and the notes on them are the floor of a ballroom. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.8) return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        for (int i = 0; i < 5; i++) if (Math.abs(d - 8.5 - i * 1.7) < .42) return Blocks.DEEPSLATE_TILES.defaultBlockState();
        if (d > 8 && Math.hypot(Math.cos(a * 8) - 1, (d - 10.2 - 1.7 * Math.floorMod((int) Math.round(a * 8 / Math.TAU), 3)) * .9) < .55) return Blocks.PURPLE_TERRACOTTA.defaultBlockState();
        if (d < 7.6) return (d > 6.8 ? Blocks.GOLD_BLOCK : Math.floorMod(x + z, 2) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.PURPLE_TERRACOTTA).defaultBlockState();
        return (r.nextInt(12) == 0 ? Blocks.POLISHED_DIORITE : Blocks.SMOOTH_QUARTZ).defaultBlockState();
    }

    /** A shell of four arches around an organ. */
    @Override void hall(Dojo d) {
        d.fill(-17, -1, -44, 17, -1, -28, Blocks.CRIMSON_PLANKS);
        for (int k = 0; k < 4; k++) {
            int z = -29 - k * 4;
            double rx = 18 - k * 2.3, ry = 20 - k * 2.4;
            for (int x = -19; x <= 19; x++) for (int y = 0; y <= 22; y++) {
                double q = Math.hypot(x / rx, y / ry);
                if (q > 1 || q < 1 - 2.2 / rx) continue;
                for (int w = 0; w < 4; w++) if (Dojo.inside(x, z - w)) d.set(x, y, z - w, w == 0 ? q > 1 - 1.1 / rx ? Blocks.GOLD_BLOCK : Blocks.QUARTZ_BRICKS : w == 3 ? Blocks.PURPUR_BLOCK : Blocks.SMOOTH_QUARTZ);
            }
        }
        // Pipes, the tall ones outside.
        for (int x = -9; x <= 9; x++) {
            int h = 7 + Math.abs(x) * 3 / 4 + (x % 2 == 0 ? 2 : 0);
            for (int y = 0; y <= h; y++) d.set(x, y, -42, y < 3 ? Blocks.DARK_OAK_PLANKS : y == 3 ? Blocks.POLISHED_BLACKSTONE : x % 2 == 0 ? Blocks.WAXED_CUT_COPPER : Blocks.IRON_BLOCK);
            d.set(x, h + 1, -42, x % 2 == 0 ? Blocks.LIGHTNING_ROD : Blocks.END_ROD);
        }
        for (int x = -3; x <= 3; x++) { d.set(x, 1, -41, d.stair(x % 2 == 0 ? Blocks.QUARTZ_STAIRS : Blocks.BLACKSTONE_STAIRS, Direction.NORTH, true, StairsShape.STRAIGHT)); d.set(x, 2, -41, x % 2 == 0 ? Blocks.STONE_BUTTON : Blocks.AIR); }
        d.set(0, 0, -39, d.stair(Blocks.CRIMSON_STAIRS, Direction.SOUTH, false, StairsShape.STRAIGHT));
        // The orchestra: chairs, stands, and who still sits there.
        for (int row = 0; row < 2; row++) for (int i = -4; i <= 4; i++) {
            if (Math.abs(i) < 2) continue;
            int x = i * 2 + (i > 0 ? row : -row), z = -37 + row * 3;
            if (Math.abs(x) > 11) continue;
            d.set(x, 0, z, d.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false, StairsShape.STRAIGHT));
            if (d.r.nextInt(3) > 0) d.set(x, 1, z, Blocks.SKELETON_SKULL.defaultBlockState().setValue(SkullBlock.ROTATION, d.r.nextInt(3)));
            d.set(x, 0, z + 1, i % 2 == 0 ? Blocks.NOTE_BLOCK : Blocks.DARK_OAK_FENCE);
        }
        for (int x = -6; x <= 6; x += 6) for (int y = 11; y <= 16; y++) { if (y == 11) d.hang(x, y, -33, lamp); else if (d.free(x, y, -33)) d.set(x, y, -33, Blocks.CHAIN); }
    }

    /** A candlestick as tall as a man. */
    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.POLISHED_DEEPSLATE); d.set(x, 1, z, Blocks.QUARTZ_PILLAR); d.set(x, 2, z, Blocks.QUARTZ_PILLAR); d.set(x, 3, z, Blocks.GOLD_BLOCK);
        d.set(x, 4, z, Blocks.PURPLE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 4).setValue(CandleBlock.LIT, true));
        for (Direction way : Direction.Plane.HORIZONTAL) if ((way.getStepX() != 0) == (Math.abs(z) > Math.abs(x))) { d.set(x + way.getStepX(), 3, z + way.getStepZ(), Blocks.QUARTZ_SLAB); d.set(x + way.getStepX(), 4, z + way.getStepZ(), Blocks.PURPLE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 2).setValue(CandleBlock.LIT, true)); }
    }

    /** The dressing room: curtains and a long mirror. */
    @Override void shed(Dojo d) {
        for (int z = -14; z <= 14; z += 7) { d.post(25, z, 0, 5, pillar); d.post(33, z, 0, 5, pillar); }
        d.fill(24, 6, -15, 34, 6, 15, Blocks.SMOOTH_QUARTZ); d.fill(25, 7, -14, 33, 7, 14, Blocks.PURPUR_BLOCK); d.fill(27, 8, -12, 31, 8, 12, Blocks.PURPUR_BLOCK);
        for (int z = -13; z <= 13; z++) { if (z % 7 == 0) continue; for (int y = 0; y <= 5; y++) d.set(33, y, z, y == 0 || y == 5 ? Blocks.DARK_OAK_PLANKS : Blocks.LIGHT_BLUE_STAINED_GLASS_PANE); d.set(25, 5, z, Blocks.PURPLE_WOOL); if (Math.floorMod(z, 7) == 1 || Math.floorMod(z, 7) == 6) for (int y = 1; y <= 4; y++) d.set(25, y, z, Blocks.PURPLE_WOOL); }
        for (int z = -10; z <= 10; z += 5) d.hang(28, 5, z, lamp);
    }

    /** A key as high as a house. */
    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) {
            d.fill(s * 6 - 1, 0, 25, s * 6 + 1, 0, 27, Blocks.POLISHED_DEEPSLATE);
            d.post(s * 6, 26, 1, 9, Blocks.QUARTZ_PILLAR);
            d.set(s * 6, 10, 26, Blocks.GOLD_BLOCK);
            for (int y = 3; y <= 8; y++) d.set(s * 5, y, 26, y > 5 ? Blocks.PURPLE_WOOL : Blocks.AIR);
        }
        d.fill(-7, 11, 26, 7, 11, 26, Blocks.SMOOTH_QUARTZ);
        for (int x = -6; x <= 6; x++) d.set(x, 10, 26, Math.abs(x) == 6 ? Blocks.GOLD_BLOCK : Blocks.PURPLE_WOOL);
        int[][] clef = {{0, 12}, {1, 12}, {-1, 13}, {2, 13}, {2, 14}, {1, 15}, {0, 15}, {-1, 16}, {-2, 17}, {-1, 18}, {0, 19}, {1, 19}, {1, 20}, {0, 21}, {-1, 20}, {0, 18}, {0, 17}, {0, 16}, {0, 14}, {0, 13}, {1, 17}, {2, 16}};
        for (int[] c : clef) d.set(c[0], c[1], 26, Blocks.GOLD_BLOCK);
    }

    @Override void decorate(Dojo d) {
        // Rows of seats rise in the west.
        for (int row = 0; row < 5; row++) for (int z = -17; z <= 17; z++) {
            int x = -24 - row * 2;
            if (!Dojo.inside(x - 2, z) || Math.hypot(x, z) < 23.5) continue;
            for (int y = 0; y < row; y++) for (int w = 0; w < 2; w++) d.set(x - w, y, z, Blocks.CRIMSON_PLANKS);
            if (z % 9 == 0) { d.set(x, row, z, Blocks.PURPLE_CARPET); continue; }
            d.set(x - 1, row, z, d.stair(Blocks.DARK_OAK_STAIRS, Direction.WEST, false, StairsShape.STRAIGHT));
            if (d.r.nextInt(5) < 2) d.set(x - 1, row + 1, z, (d.r.nextInt(6) == 0 ? Blocks.WITHER_SKELETON_SKULL : Blocks.SKELETON_SKULL).defaultBlockState().setValue(SkullBlock.ROTATION, 11 + d.r.nextInt(3)));
        }
        violin(d, 25, 21);
        // Winter stayed too.
        for (int x = -33; x <= 35; x++) for (int z = -45; z <= 29; z++) {
            if (!Dojo.inside(x, z) || !d.get(x, -1, z).is(Blocks.GRASS_BLOCK)) continue;
            d.set(x, -1, z, Blocks.SNOW_BLOCK);
            if (d.free(x, 0, z)) { if (d.r.nextInt(70) == 0) { int h = 2 + d.r.nextInt(4); for (int y = 0; y < h; y++) d.set(x, y, z, Blocks.PACKED_ICE); d.set(x, h, z, Blocks.AMETHYST_CLUSTER); } else d.set(x, 0, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1 + d.r.nextInt(2))); }
        }
    }

    private static void violin(Dojo d, int cx, int z) {
        for (int y = 0; y <= 13; y++) {
            double w = y < 6 ? 3.6 * Math.sqrt(Math.max(0, 1 - Math.pow((y - 3) / 3.6, 2))) + .6 : y < 8 ? 2 : 2.9 * Math.sqrt(Math.max(0, 1 - Math.pow((y - 10) / 3.2, 2))) + .4;
            for (int x = -4; x <= 4; x++) if (Math.abs(x) <= w) for (int k = 0; k < 2; k++) d.set(cx + x, y, z + k, Math.abs(x) > w - 1 ? Blocks.DARK_OAK_PLANKS : k == 0 && x == 0 ? Blocks.POLISHED_BLACKSTONE : k == 0 && Math.abs(x) == 2 && y > 3 && y < 9 ? Blocks.BLACK_TERRACOTTA : Blocks.ACACIA_PLANKS);
        }
        for (int y = 14; y <= 22; y++) d.set(cx, y, z, y > 20 ? Blocks.DARK_OAK_PLANKS : Blocks.POLISHED_BLACKSTONE);
        for (int s = -1; s <= 1; s += 2) { d.set(cx + s, 21, z, Blocks.DARK_OAK_FENCE); d.set(cx + s, 20, z, Blocks.DARK_OAK_FENCE); }
        d.set(cx, 23, z, Blocks.DARK_OAK_PLANKS); d.set(cx, 23, z - 1, Blocks.DARK_OAK_PLANKS);
        d.line(new Vec3(cx + 6, 0, z), new Vec3(cx + 3, 20, z), .2, () -> Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState());
    }
}
