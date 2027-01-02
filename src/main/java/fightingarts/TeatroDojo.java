package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** A theatre. From the front everything is real. From the side everything is one block thick. */
final class TeatroDojo extends Dojo.Theme {
    TeatroDojo() {
        rim = Blocks.STRIPPED_BIRCH_LOG; path = Blocks.BIRCH_PLANKS; pathWorn = Blocks.STRIPPED_BIRCH_WOOD; base = Blocks.SPRUCE_PLANKS; baseWorn = Blocks.OAK_PLANKS;
        pillar = Blocks.STRIPPED_OAK_LOG; beam = Blocks.OAK_PLANKS; mat = Blocks.OAK_PLANKS; trim = Blocks.RED_WOOL; fence = Blocks.BIRCH_FENCE; cloth = Blocks.RED_WOOL;
        stairs = Blocks.OAK_STAIRS; slab = Blocks.OAK_SLAB;
    }

    /** A ring of the circus with a star in it. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.8) return Blocks.YELLOW_CONCRETE.defaultBlockState();
        double five = Math.abs(Math.IEEEremainder(a + Math.PI / 2, Math.TAU / 5));
        double star = 8.8 / (Math.cos(five) + Math.sin(five) * 2.1);
        if (d < star) return (d < 1.5 ? Blocks.RED_CONCRETE : Blocks.YELLOW_TERRACOTTA).defaultBlockState();
        if (d < star + 1) return Blocks.BROWN_TERRACOTTA.defaultBlockState();
        boolean red = Math.floorMod((int) Math.floor((a + Math.PI) / Math.TAU * 16), 2) == 0;
        return (red ? Blocks.RED_TERRACOTTA : Blocks.BIRCH_PLANKS).defaultBlockState();
    }

    @Override void hall(Dojo d) {
        // The stage.
        d.fill(-15, 0, -43, 15, 0, -30, Blocks.DARK_OAK_PLANKS);
        d.fill(-15, 0, -29, 15, 0, -29, Blocks.STRIPPED_OAK_WOOD);
        for (int x = -3; x <= 3; x++) { d.set(x, 0, -28, d.stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false, StairsShape.STRAIGHT)); }
        for (int x = -14; x <= 14; x += 2) if (Math.abs(x) > 3) d.set(x, 1, -29, x % 4 == 0 ? Blocks.LANTERN.defaultBlockState() : Blocks.YELLOW_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
        // The frame with its two masks.
        for (int x = -19; x <= 19; x++) for (int y = 0; y <= 22; y++) {
            double arch = 15 + 4 * Math.sqrt(Math.max(0, 1 - Math.pow(x / 15., 2)));
            boolean open = Math.abs(x) < 14 && y < Math.min(14, arch);
            double top = 20 - Math.abs(x) * .18 + (Math.abs(x) < 7 ? 2 : 0);
            if (open || y > top) continue;
            boolean edge = y > top - 1 || Math.abs(x) == 19 || Math.abs(x) == 14 || y == 14 && Math.abs(x) < 15;
            d.set(x, y, -30, edge ? Blocks.STRIPPED_OAK_WOOD : (x + y & 7) == 0 ? Blocks.YELLOW_TERRACOTTA : Blocks.RED_TERRACOTTA);
        }
        for (int s = -1; s <= 1; s += 2) for (int y = 1; y <= 13; y++) for (int x = 7; x <= 13; x++) {
            if (x >= (y > 4 ? 7 + (13 - y) * .45 : 11)) d.set(s * x, y, -31 - (x & 1), (x & 1) == 0 ? Blocks.RED_WOOL : Blocks.RED_CONCRETE);
        }
        for (int x = -13; x <= 13; x++) { d.set(x, 13, -31, Blocks.RED_WOOL); d.set(x, 12 - (Math.floorMod(x, 5) == 2 ? 1 : 0), -31, Math.floorMod(x, 5) == 2 ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL); }
        mask(d, -5, 18, true); mask(d, 5, 18, false);
        // The scenery: hills, a house, a sun on a chain. All of it flat.
        for (int x = -14; x <= 14; x++) for (int y = 1; y <= 13; y++) d.set(x, y, -43, y > 9 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.LIGHT_BLUE_WOOL);
        for (int x = -13; x <= 13; x++) { int h = (int) Math.round(3.5 + 2 * Math.sin(x * .45)); for (int y = 1; y <= h; y++) d.set(x, y, -41, y == h ? Blocks.STRIPPED_OAK_WOOD : Blocks.LIME_WOOL); int g = (int) Math.round(2.5 + 1.5 * Math.sin(x * .6 + 2)); for (int y = 1; y <= g; y++) d.set(x, y, -38, y == g ? Blocks.STRIPPED_OAK_WOOD : Blocks.GREEN_WOOL); }
        sun(d, 7, 10, -40, 2.6);
        for (int y = 13; y <= 13; y++) d.set(7, y, -40, Blocks.CHAIN);
        house(d, -8, -36, 1);
    }

    private static void mask(Dojo d, int cx, int cy, boolean glad) {
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) {
            if (Math.hypot(x, y * .85) > 3.3) continue;
            boolean eye = y == 1 && Math.abs(x) == 1, mouth = glad ? y == -2 && Math.abs(x) < 2 || y == -1 && Math.abs(x) == 2 : y == -1 && Math.abs(x) < 2 || y == -2 && Math.abs(x) == 2;
            d.set(cx + x, cy + y, -29, eye || mouth ? Blocks.BLACK_CONCRETE : glad ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        }
    }

    private static void sun(Dojo d, double cx, double cy, int z, double r) {
        d.wheel(cx, cy, z, r + 1.6, (q, a) -> q < r ? 0 : Math.cos(a * 8) > .2 ? 1 : -1, Blocks.YELLOW_WOOL, Blocks.ORANGE_WOOL);
        for (int s = -1; s <= 1; s += 2) d.set((int) cx + s, (int) cy + 1, z, Blocks.BLACK_WOOL);
        for (int x = -1; x <= 1; x++) d.set((int) cx + x, (int) cy - 1, z, Blocks.BLACK_WOOL);
    }

    /** A front without a house. */
    private static void house(Dojo d, int cx, int z, int y0) {
        for (int x = -3; x <= 3; x++) for (int y = 0; y <= 8; y++) {
            int top = y <= 4 ? 3 : 8 - y;
            if (Math.abs(x) > top) continue;
            boolean edge = Math.abs(x) == top || y == 0;
            d.set(cx + x, y0 + y, z, y > 4 ? edge ? Blocks.STRIPPED_OAK_WOOD : Blocks.RED_WOOL : Math.abs(x) < 1 && y < 3 ? Blocks.BROWN_WOOL : Math.abs(x) == 2 && (y == 2 || y == 3) ? Blocks.YELLOW_STAINED_GLASS : edge ? Blocks.STRIPPED_OAK_WOOD : Blocks.WHITE_WOOL);
        }
        for (int s = -1; s <= 1; s += 2) { d.set(cx + s * 2, y0, z - 1, Blocks.OAK_FENCE); d.set(cx + s * 2, y0 + 1, z - 1, Blocks.OAK_FENCE); }
    }

    private static void tree(Dojo d, int cx, int z, int h) {
        for (int y = 0; y < 3; y++) d.set(cx, y, z, Blocks.BROWN_WOOL);
        for (int y = 3; y <= h; y++) { double w = (h - y) * .5 + (y % 2) * .6; for (int x = -4; x <= 4; x++) if (Math.abs(x) <= w) d.set(cx + x, y, z, Math.abs(x) > w - 1 ? Blocks.STRIPPED_OAK_WOOD : Blocks.LIME_WOOL); }
        d.set(cx + 1, 0, z - 1, Blocks.OAK_FENCE);
    }

    /** Footlights, turned up. */
    @Override void light(Dojo d, int x, int z) {
        d.post(x, z, 0, 2, Blocks.BIRCH_FENCE);
        d.set(x, 3, z, Blocks.YELLOW_STAINED_GLASS); d.set(x, 4, z, Blocks.OAK_SLAB);
        d.set(x, 3, z, Blocks.OCHRE_FROGLIGHT);
    }

    /** A striped tent with pennants. */
    @Override void shed(Dojo d) {
        for (int z = -14; z <= 14; z += 14) for (int x : new int[]{25, 33}) d.post(x, z, 0, 5, Blocks.STRIPPED_BIRCH_LOG);
        for (int z = -16; z <= 16; z++) {
            double peak = 3 + 3.5 * Math.pow(Math.abs(Math.cos(z * Math.PI / 32 * 2)), 2);
            for (int x = 24; x <= 34; x++) { int y = 5 + (int) Math.round(peak * Math.pow(1 - Math.abs(x - 29) / 5.5, 1.2)); Block b = Math.floorMod(x, 2) == 0 ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL; d.set(x, y, z, b); if (Math.abs(x - 29) < 5 && y > 6) d.set(x, y - 1, z, b); }
            if (Math.floorMod(z, 2) == 0) { d.set(24, 4, z, z % 4 == 0 ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL); }
        }
        for (int z = -10; z <= 10; z += 5) { d.set(27, 6, z, Blocks.CHAIN); d.hang(27, 5, z, lamp); }
        for (int z = -12; z <= 12; z += 6) { d.set(33, 0, z, Blocks.BARREL); d.set(33, 1, z, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.WEST)); }
    }

    /** The ticket booth and the sign. */
    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) { d.fill(s * 6, 0, 26, s * 6, 9, 26, Blocks.STRIPPED_OAK_LOG); d.fill(s * 6 - 1, 0, 25, s * 6 + 1, 0, 27, Blocks.OAK_PLANKS); }
        for (int x = -9; x <= 9; x++) for (int y = 9; y <= 14; y++) {
            double q = Math.hypot(x / 9.4, (y - 11.5) / 3.2);
            if (q > 1) continue;
            boolean bulb = q > .8 && Math.floorMod(x + y, 2) == 0;
            d.set(x, y, 26, q > .8 ? bulb ? Blocks.OCHRE_FROGLIGHT : Blocks.STRIPPED_OAK_WOOD : Blocks.RED_WOOL);
        }
        int[][] star = {{0, 13}, {-2, 12}, {-1, 12}, {0, 12}, {1, 12}, {2, 12}, {-1, 11}, {0, 11}, {1, 11}, {-2, 10}, {-1, 10}, {1, 10}, {2, 10}};
        for (int[] p : star) d.set(p[0], p[1], 26, Blocks.YELLOW_WOOL);
        d.fill(8, 0, 24, 11, 0, 27, Blocks.RED_TERRACOTTA); d.fill(8, 1, 27, 11, 3, 27, Blocks.RED_TERRACOTTA); d.fill(8, 4, 24, 11, 4, 27, Blocks.YELLOW_WOOL);
        for (int x : new int[]{8, 11}) { d.post(x, 24, 1, 3, Blocks.BIRCH_FENCE); }
    }

    @Override void decorate(Dojo d) {
        // A street that is only seen from the sand.
        int[][] trees = {{-24, -25, 11}, {21, -27, 12}, {-20, 25, 9}, {22, 25, 10}};
        for (int[] t : trees) tree(d, t[0], t[1], t[2]);
        for (int i = 0; i < 4; i++) front(d, -30 + (i & 1) * 2, -15 + i * 9, i);
        // Who watches is flat too.
        for (int row = 0; row < 2; row++) for (int z = -17; z <= 17; z += 2) {
            int x = -24 - row * 2;
            if (Math.hypot(x, z) < 23.6 || !Dojo.inside(x - 1, z)) continue;
            d.set(x, 0, z, d.stair(Blocks.BIRCH_STAIRS, Direction.WEST, false, StairsShape.STRAIGHT));
            if (d.r.nextInt(3) > 0) d.set(x, 1, z, (d.r.nextInt(3) == 0 ? Blocks.JACK_O_LANTERN : Blocks.CARVED_PUMPKIN).defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.EAST));
        }
        for (int i = 0; i < 90; i++) { int x = -33 + d.r.nextInt(68), z = -28 + d.r.nextInt(56); if (Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.GRASS_BLOCK) && d.free(x, 0, z)) d.set(x, 0, z, d.r.nextInt(3) == 0 ? Blocks.ORANGE_TULIP : d.r.nextBoolean() ? Blocks.OXEYE_DAISY : Blocks.SHORT_GRASS); }
    }

    /** A house front that looks east. */
    private static void front(Dojo d, int x, int cz, int n) {
        Block[] paint = {Blocks.LIGHT_BLUE_WOOL, Blocks.PINK_WOOL, Blocks.YELLOW_WOOL, Blocks.LIME_WOOL};
        int h = 6 + n % 2 * 2;
        for (int z = -3; z <= 3; z++) for (int y = 0; y <= h + 4; y++) {
            int top = y <= h ? 3 : 3 - (y - h);
            if (Math.abs(z) > top || !Dojo.inside(x - 1, cz + z)) continue;
            boolean edge = Math.abs(z) == top || y == 0;
            d.set(x, y, cz + z, edge ? Blocks.STRIPPED_OAK_WOOD : y > h ? Blocks.RED_WOOL : z == 0 && y < 4 && y > 0 ? Blocks.BROWN_WOOL : Math.abs(z) == 1 && y == h - 1 ? Blocks.YELLOW_STAINED_GLASS : paint[n]);
        }
        for (int y = 0; y < 4; y++) d.set(x - 1, y, cz, Blocks.BIRCH_FENCE);
    }
}
