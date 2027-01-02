package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** A restaurant that used to be a ship. Its bow still looks for the sea, and the floor of the arena is a pan. */
final class DiableDojo extends Dojo.Theme {
    DiableDojo() {
        rim = Blocks.BASALT;
        path = Blocks.POLISHED_DIORITE;
        pathWorn = Blocks.DIORITE;
        base = Blocks.STONE_BRICKS;
        baseWorn = Blocks.CRACKED_STONE_BRICKS;
        pillar = Blocks.STRIPPED_DARK_OAK_LOG;
        beam = Blocks.DARK_OAK_PLANKS;
        wall = Blocks.WHITE_CONCRETE;
        mat = Blocks.SPRUCE_PLANKS;
        stairs = Blocks.RED_NETHER_BRICK_STAIRS;
        slab = Blocks.RED_NETHER_BRICK_SLAB;
        trim = Blocks.BIRCH_PLANKS;
        steps = Blocks.STONE_BRICK_STAIRS;
        fence = Blocks.DARK_OAK_FENCE;
        cloth = Blocks.RED_WOOL;
    }

    /** Cast iron with the marks of the grill, and a rim that somebody polishes. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.7) return Blocks.POLISHED_BASALT.defaultBlockState();
        if (d > 15.7) return Blocks.GRAY_CONCRETE.defaultBlockState();
        if (d < 1.6) return Blocks.ORANGE_TERRACOTTA.defaultBlockState();
        if (Math.floorMod(x + z, 6) == 0) return (r.nextInt(7) == 0 ? Blocks.MAGMA_BLOCK : Blocks.RED_TERRACOTTA) == Blocks.MAGMA_BLOCK ? Blocks.ORANGE_TERRACOTTA.defaultBlockState() : Blocks.RED_TERRACOTTA.defaultBlockState();
        return (r.nextInt(5) == 0 ? Blocks.POLISHED_BLACKSTONE : r.nextInt(4) == 0 ? Blocks.BLACK_TERRACOTTA : Blocks.CYAN_TERRACOTTA).defaultBlockState();
    }

    /** The hull lies across behind the sand; the dining room is cut out of its side. */
    @Override void hall(Dojo d) {
        for (int x = -25; x <= 19; x++) {
            // Long axis x, bow in the west.
            double u = (x + 2) / 22.5, wide = x < -14 ? 7.2 * Math.sqrt(Math.max(0, 1 - Math.pow((x + 14) / 11.5, 2))) : 7.2;
            int lift = x < -14 ? (-14 - x) / 3 : x > 12 ? (x - 12) / 3 : 0;
            for (int y = 0; y <= 8 + lift; y++) {
                double w = wide * (.62 + .38 * Math.min(1, (y + 1) / 5.)) ;
                for (int z = -7; z <= 7; z++) {
                    double q = Math.abs(z);
                    if (q > w) continue;
                    boolean skin = q > w - 1.1 || x == 19 || x == -25;
                    boolean floor = y == 0 || y == 8;
                    if (!skin && !floor) { d.set(x, y, -36 + z, Blocks.AIR); continue; }
                    Block b = floor && !skin ? Blocks.SPRUCE_PLANKS : y == 7 ? Blocks.RED_CONCRETE : y == 6 ? Blocks.BIRCH_PLANKS : (x + y * 2) % 7 == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS;
                    d.set(x, y, -36 + z, b);
                }
            }
            // Rail of the deck.
            int w = (int) Math.round(wide);
            for (int s = -1; s <= 1; s += 2) if (wide > 1 && x < 19 && d.free(x, 9 + lift, -36 + s * w)) d.set(x, 9 + lift, -36 + s * w, fence);
        }
        // The open side: awning, counter, tables.
        for (int x = -9; x <= 9; x++) for (int y = 0; y <= 5; y++) for (int z = -31; z <= -28; z++) d.set(x, y, z, Blocks.AIR);
        d.fill(-10, -1, -42, 10, -1, -28, Blocks.SPRUCE_PLANKS);
        for (int x = -9; x <= 9; x++) for (int z = -42; z <= -30; z++) if (Math.abs(z + 36) < 6) d.set(x, 0, z, Blocks.AIR);
        for (int x = -9; x <= 9; x++) for (int z = -41; z <= -29; z++) d.set(x, -1, z, (x + z & 1) == 0 ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE);
        for (int s = -1; s <= 1; s += 2) for (int z = -29; z >= -31; z -= 2) d.post(s * 10, z, 0, 6, pillar);
        for (int x = -10; x <= 10; x++) for (int k = 0; k < 4; k++) d.set(x, 7 - k, -28 + k, (x & 1) == 0 ? (k == 0 ? Blocks.RED_WOOL : Blocks.RED_WOOL) : Blocks.WHITE_WOOL);
        // The kitchen at the back.
        for (int x = -8; x <= 8; x++) {
            boolean stove = Math.abs(x) % 4 < 2;
            d.set(x, 0, -41, stove ? Blocks.SMOKER.defaultBlockState().setValue(SmokerBlock.FACING, Direction.SOUTH).setValue(SmokerBlock.LIT, (x & 1) == 0) : Blocks.POLISHED_ANDESITE.defaultBlockState());
            d.set(x, 3, -41, Blocks.POLISHED_ANDESITE_SLAB);
            if (x % 3 == 0) d.set(x, 2, -41, Blocks.IRON_BARS);
            if (!stove && x % 2 == 0) d.set(x, 1, -41, Blocks.CAULDRON);
            d.set(x, 0, -37, Math.abs(x) < 2 ? Blocks.AIR.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
            if (Math.abs(x) >= 2 && x % 3 == 0) d.set(x, 1, -37, x % 2 == 0 ? Blocks.CAKE : Blocks.POTTED_RED_TULIP);
        }
        for (int s = -1; s <= 1; s += 2) for (int z = -34; z <= -31; z += 3) for (int x = 4; x <= 7; x += 3) {
            d.set(s * x, 0, z, Blocks.DARK_OAK_FENCE);
            d.set(s * x, 1, z, Blocks.WHITE_CARPET);
            d.set(s * x - 1, 0, z, d.stair(Blocks.SPRUCE_STAIRS, Direction.WEST, false, StairsShape.STRAIGHT));
            d.set(s * x + 1, 0, z, d.stair(Blocks.SPRUCE_STAIRS, Direction.EAST, false, StairsShape.STRAIGHT));
        }
        for (int x = -6; x <= 6; x += 6) for (int z = -39; z <= -32; z += 5) { d.set(x, 7, z, Blocks.CHAIN); d.set(x, 6, z, Blocks.CHAIN); d.set(x, 5, z, lamp.defaultBlockState().setValue(LanternBlock.HANGING, true)); }
        // Mast and sail: a tablecloth with a fork and a knife.
        d.post(2, -36, 9, 32, Blocks.STRIPPED_SPRUCE_LOG);
        d.beam(-9, 28, -36, 13, -36, Blocks.STRIPPED_SPRUCE_LOG);
        d.beam(-8, 14, -36, 12, -36, Blocks.STRIPPED_SPRUCE_LOG);
        for (int x = -8; x <= 12; x++) for (int y = 15; y <= 27; y++) {
            int u = x - 2, v = y - 21;
            boolean fork = (Math.abs(u + 5) == 1 || u + 5 == 0) && v > 1 && v < 5 && (u + 5) % 2 != 2 && !(Math.abs(u + 5) == 1 && v == 1) || u == -5 && v >= -4 && v <= 1 || Math.abs(u + 5) <= 1 && v == 1;
            if (Math.abs(u + 5) == 0 && v > 1 && v < 5) fork = v < 3;
            boolean knife = u == 5 && v >= -4 && v < 5 || u == 6 && v >= 0 && v < 4;
            double e = Math.hypot(u, v);
            boolean dish = Math.abs(e - 3.2) < .6;
            d.set(x, y, -35, fork || knife || dish ? Blocks.BLACK_WOOL : (x + y & 7) == 0 ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL);
        }
        for (int i = 0; i < 9; i++) d.set(2 + i, 32 - i / 4, -36, i < 7 ? Blocks.RED_WOOL : Blocks.AIR);
        // The figurehead is a ladle.
        for (int i = 0; i < 6; i++) d.set(-26 - i / 2, 9 + i / 2, -36, Blocks.CUT_COPPER);
        d.ball(-29, 13, -36, 2.2, () -> Blocks.WAXED_COPPER_BLOCK.defaultBlockState(), true);
        // A chimney that always works.
        d.fill(12, 9, -38, 14, 16, -36, Blocks.BRICKS);
        d.set(13, 17, -37, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
    }

    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.POLISHED_BLACKSTONE);
        d.set(x, 1, z, Blocks.POLISHED_BLACKSTONE_WALL);
        d.set(x, 2, z, Blocks.POLISHED_BLACKSTONE);
        d.set(x, 3, z, Blocks.CAMPFIRE);
        for (Direction way : Direction.Plane.HORIZONTAL) d.set(x + way.getStepX(), 2, z + way.getStepZ(), Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, way).setValue(TrapDoorBlock.OPEN, true));
    }

    /** A striped pavilion for the tenderised meat. */
    @Override void shed(Dojo d) {
        for (int z = -13; z <= 13; z += 13) for (int x : new int[]{25, 33}) d.post(x, z, 0, 4, Blocks.STRIPPED_BIRCH_LOG);
        for (int z = -15; z <= 15; z++) for (int x = 24; x <= 34; x++) {
            int y = 5 + (5 - Math.abs(x - 29)) / 2;
            d.set(x, y, z, Math.floorMod(z, 6) < 3 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
            if ((x == 24 || x == 34) && Math.floorMod(z, 3) != 0) d.set(x, 4, z, Math.floorMod(z, 6) < 3 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }
        for (int z = -12; z <= 12; z++) if (z % 13 != 0) {
            d.set(33, 0, z, z % 4 == 0 ? Blocks.BARREL.defaultBlockState() : Blocks.DARK_OAK_PLANKS.defaultBlockState());
            if (z % 4 == 2) d.set(33, 1, z, Blocks.CAKE);
        }
        for (int z = -10; z <= 10; z += 5) { d.set(27, 6, z, Blocks.CHAIN); d.set(27, 5, z, lamp.defaultBlockState().setValue(LanternBlock.HANGING, true)); }
    }

    /** A giant knife and fork, and the menu between them. */
    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) {
            d.fill(s * 6, 0, 26, s * 6, 6, 26, Blocks.STRIPPED_DARK_OAK_LOG);
            d.set(s * 6, 7, 26, Blocks.GOLD_BLOCK);
        }
        for (int k = -2; k <= 2; k += 2) d.fill(-6 + k, 10, 26, -6 + k, 14, 26, Blocks.IRON_BLOCK);
        d.fill(-8, 9, 26, -4, 9, 26, Blocks.IRON_BLOCK);
        d.fill(-6, 8, 26, -6, 9, 26, Blocks.IRON_BLOCK);
        d.fill(6, 8, 26, 7, 14, 26, Blocks.IRON_BLOCK);
        d.set(7, 14, 26, Blocks.AIR);
        d.set(6, 15, 26, Blocks.IRON_BLOCK);
        for (int x = -5; x <= 5; x++) { d.set(x, 7, 26, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.X)); if (Math.abs(x) < 4) { d.set(x, 6, 26, Blocks.SPRUCE_PLANKS); d.set(x, 5, 26, Math.abs(x) == 3 ? Blocks.SPRUCE_PLANKS : Blocks.BLACK_CONCRETE); } }
    }

    @Override void decorate(Dojo d) {
        pot(d, 24, -33);
        garden(d);
        dock(d);
        int[][] crates = {{-22, 20}, {-21, 20}, {-22, 21}, {20, 22}, {21, 22}, {-29, -18}, {-28, -18}, {16, -26}};
        for (int[] c : crates) { d.set(c[0], 0, c[1], Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP)); if (d.r.nextBoolean()) d.set(c[0], 1, c[1], Blocks.BARREL); }
        for (int i = 0; i < 90; i++) {
            int x = -33 + d.r.nextInt(68), z = -28 + d.r.nextInt(56);
            if (Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.GRASS_BLOCK) && d.free(x, 0, z)) d.set(x, 0, z, (d.r.nextInt(5) == 0 ? Blocks.ALLIUM : d.r.nextInt(5) == 0 ? Blocks.AZURE_BLUET : Blocks.SHORT_GRASS).defaultBlockState());
        }
    }

    /** The soup of the day, for a hundred and twenty. */
    private static void pot(Dojo d, int cx, int cz) {
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            double q = Math.hypot(x, z);
            if (q > 6.2) continue;
            d.set(cx + x, 0, cz + z, q > 4.4 ? Blocks.AIR : d.r.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : Blocks.NETHERRACK);
            if (q < 4 && d.r.nextInt(3) == 0) d.set(cx + x, 1, cz + z, Blocks.CAMPFIRE);
            for (int y = 3; y <= 11; y++) {
                double r = y == 3 ? 4.6 : y > 10 ? 6.2 : 5.6;
                if (q > r) continue;
                boolean skin = y == 3 || q > r - 1.2;
                d.set(cx + x, y, cz + z, skin ? y == 11 ? Blocks.CUT_COPPER : y == 7 ? Blocks.EXPOSED_COPPER : Blocks.WAXED_COPPER_BLOCK : y < 9 ? Blocks.ORANGE_STAINED_GLASS : y == 9 ? (d.r.nextInt(6) == 0 ? Blocks.CARVED_PUMPKIN : d.r.nextInt(5) == 0 ? Blocks.MELON : Blocks.ORANGE_STAINED_GLASS) : Blocks.AIR);
                if (y == 8 && !skin && (x + z & 3) == 0) d.set(cx + x, y, cz + z, Blocks.GLOWSTONE);
            }
        }
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) d.post(cx + s * 4, cz + t * 4, 0, 3, Blocks.POLISHED_BLACKSTONE);
        // The spoon.
        d.line(new net.minecraft.world.phys.Vec3(cx, 9, cz), new net.minecraft.world.phys.Vec3(cx + 5, 21, cz - 2), .3, () -> Blocks.STRIPPED_OAK_WOOD.defaultBlockState());
    }

    private static void garden(Dojo d) {
        Block[] crop = {Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS, Blocks.WHEAT};
        for (int b = 0; b < 4; b++) for (int x = -31; x <= -24; x++) for (int z = -12 + b * 6; z <= -9 + b * 6; z++) {
            if (!Dojo.inside(x - 1, z)) continue;
            boolean edge = x == -31 || x == -24 || z == -12 + b * 6 || z == -9 + b * 6;
            d.set(x, 0, z, edge ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            if (!edge) { var c = crop[b].defaultBlockState(); d.set(x, 1, z, b == 2 ? c.setValue(BeetrootBlock.AGE, 3) : c.setValue(CropBlock.AGE, 7)); }
        }
    }

    /** Nets, lamps and a piece of sea that came along. */
    private static void dock(Dojo d) {
        for (int x = 23; x <= 33; x++) for (int z = 17; z <= 26; z++) {
            if (!Dojo.inside(x + 1, z + 1) || Math.hypot(x, z) < 24 || Math.pow((x - 28) / 5., 2) + Math.pow((z - 21) / 4.2, 2) > 1) continue;
            d.set(x, -1, z, Blocks.WATER);
            d.set(x, -2, z, Blocks.SAND);
            if (z == 21) d.set(x, 0, z, Blocks.SPRUCE_SLAB);
        }
        d.post(25, 21, 0, 2, Blocks.SPRUCE_FENCE);
        d.set(25, 3, 21, Blocks.LANTERN);
    }
}
