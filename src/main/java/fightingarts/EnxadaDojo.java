package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.Vec3;

/** A farm at the end of the road: a red barn, a mill, wheat up to the knees, and the one who watches over it. */
final class EnxadaDojo extends Dojo.Theme {
    EnxadaDojo() {
        rim = Blocks.STRIPPED_OAK_LOG;
        path = Blocks.PACKED_MUD;
        pathWorn = Blocks.COARSE_DIRT;
        base = Blocks.MUD_BRICKS;
        baseWorn = Blocks.PACKED_MUD;
        pillar = Blocks.STRIPPED_SPRUCE_LOG;
        beam = Blocks.SPRUCE_PLANKS;
        wall = Blocks.RED_TERRACOTTA;
        mat = Blocks.HAY_BLOCK;
        stairs = Blocks.DARK_OAK_STAIRS;
        slab = Blocks.DARK_OAK_SLAB;
        roof = Blocks.DARK_OAK_PLANKS;
        ridge = Blocks.DARK_OAK_LOG;
        trim = Blocks.OAK_PLANKS;
        steps = Blocks.MUD_BRICK_STAIRS;
        fence = Blocks.OAK_FENCE;
        cloth = Blocks.BROWN_WOOL;
    }

    /** Ploughed in rings, with the four paths of the seasons. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.8) return Blocks.MUD_BRICKS.defaultBlockState();
        if (d < 2.4) return Blocks.ROOTED_DIRT.defaultBlockState();
        if (Math.min(Math.abs(x), Math.abs(z)) <= (d > 15 ? 0 : 1) || d > 8 && d < 9.2) return (r.nextInt(5) == 0 ? Blocks.DIRT_PATH : Blocks.PACKED_MUD) == Blocks.DIRT_PATH
                ? Blocks.BROWN_TERRACOTTA.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
        boolean row = ((int) Math.floor(d) & 1) == 0;
        return (row ? r.nextInt(7) == 0 ? Blocks.PODZOL : Blocks.COARSE_DIRT : r.nextInt(8) == 0 ? Blocks.BROWN_CONCRETE_POWDER : Blocks.ROOTED_DIRT) == Blocks.BROWN_CONCRETE_POWDER
                ? Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState() : (row ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT).defaultBlockState();
    }

    /** The barn: wide doors, a loft full of hay, and the broken roof of every barn. */
    @Override void hall(Dojo d) {
        int z1 = -43, z2 = -29;
        d.fill(-12, -1, z1, 12, -1, z2, Blocks.SPRUCE_PLANKS);
        d.fill(-11, -1, z1 + 1, 11, -1, z2 - 1, Blocks.COARSE_DIRT);
        int[] width = {12, 12, 12, 12, 12, 12, 12, 12, 11, 10, 9, 8, 6, 4, 2};
        for (int z : new int[]{z1, z2}) for (int y = 0; y < width.length; y++) for (int x = -width[y] + (y > 7 ? 1 : 0); x <= width[y] - (y > 7 ? 1 : 0); x++) {
            boolean frame = Math.abs(x) == 12 || y == 7 || Math.abs(x) == 6 && y < 7;
            d.set(x, y, z, frame ? Blocks.BIRCH_PLANKS : Blocks.MANGROVE_PLANKS);
        }
        for (int s = -1; s <= 1; s += 2) for (int z = z1; z <= z2; z++) for (int y = 0; y <= 7; y++)
            d.set(s * 12, y, z, y == 7 || z == z1 || z == z2 || (z - z1) % 7 == 0 ? Blocks.BIRCH_PLANKS : y >= 3 && y <= 4 && (z - z1) % 7 > 2 && (z - z1) % 7 < 5 ? Blocks.GLASS_PANE : Blocks.MANGROVE_PLANKS);
        // The doors stand open.
        d.fill(-5, 0, z2, 5, 5, z2, Blocks.AIR);
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k <= 4; k++) for (int y = 0; y <= 5; y++)
            d.set(s * 6, y, z2 + 1 + k, y == 0 || y == 5 || k == 0 || k == 4 || (k == y - (s > 0 ? 0 : 0) || k == 5 - y) ? Blocks.BIRCH_PLANKS : Blocks.MANGROVE_PLANKS);
        // A cross window under the gable.
        for (int x = -1; x <= 1; x++) for (int y = 9; y <= 11; y++) d.set(x, y, z2, x == 0 || y == 10 ? Blocks.BIRCH_PLANKS : Blocks.YELLOW_STAINED_GLASS);
        // The roof breaks twice: steep, then flat.
        for (int z = z1 - 1; z <= z2 + 1; z++) {
            for (int s = -1; s <= 1; s += 2) {
                Direction to = s < 0 ? Direction.EAST : Direction.WEST;
                int[][] line = {{13, 7}, {12, 8}, {11, 9}, {10, 10}, {9, 11}, {8, 12}};
                for (int[] l : line) { d.set(s * l[0], l[1], z, d.stair(stairs, to, false, StairsShape.STRAIGHT)); if (l[0] < 13) d.set(s * (l[0] - 1), l[1], z, z == z1 - 1 || z == z2 + 1 ? Blocks.BIRCH_PLANKS : roof); }
                for (int x = 7; x >= 1; x -= 2) {
                    int y = 13 + (7 - x) / 2;
                    d.set(s * x, y, z, slab.defaultBlockState());
                    d.set(s * (x - 1), y, z, slab.defaultBlockState().setValue(SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
                    d.set(s * x, y - 1, z, roof);
                }
            }
            d.set(0, 17, z, slab.defaultBlockState());
        }
        // The loft.
        d.fill(-11, 7, z1 + 1, 11, 7, -38, Blocks.SPRUCE_PLANKS);
        for (int i = 0; i < 50; i++) { int x = d.r.nextInt(21) - 10, z = z1 + 1 + d.r.nextInt(5); if (d.free(x, 8, z)) d.set(x, 8, z, hay(d, x + z)); else if (Math.abs(x) < 8 && d.free(x, 9, z)) d.set(x, 9, z, hay(d, x)); }
        for (int s = -1; s <= 1; s += 2) {
            d.post(s * 6, -37, 0, 6, pillar);
            for (int z = -41; z <= -32; z += 3) { d.fill(s * 11, 0, z, s * 8, 0, z, fence); d.set(s * 10, 0, z + 1, hay(d, z)); d.set(s * 9, 0, z + 1, Blocks.COMPOSTER); }
            d.set(s * 7, 0, -41, Blocks.BARREL);
        }
        for (int y = 0; y <= 6; y++) d.set(0, y, -38, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        d.post(0, -39, 0, 6, pillar);
        d.set(0, 7, -38, Blocks.AIR);
        for (int x = -8; x <= 8; x += 8) for (int z = -34; z >= -40; z -= 6) if (d.free(x, 6, z)) { d.set(x, 6, z, lamp.defaultBlockState().setValue(LanternBlock.HANGING, true)); if (d.free(x, 7, z)) { for (int y = 7; y < 12; y++) if (d.free(x, y, z)) d.set(x, y, z, Blocks.CHAIN); } }
    }

    private static BlockState hay(Dojo d, int k) {
        return Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.values()[Math.floorMod(k, 3)]);
    }

    /** A crooked post with a lantern. */
    @Override void light(Dojo d, int x, int z) {
        d.post(x, z, 0, 3, Blocks.STRIPPED_OAK_LOG);
        int s = x > 0 ? -1 : 1;
        d.set(x + s, 3, z, Blocks.OAK_FENCE);
        d.set(x + s, 2, z, lamp.defaultBlockState().setValue(LanternBlock.HANGING, true));
        d.set(x, 4, z, Blocks.SPRUCE_SLAB);
        d.set(x - s, 0, z, hay(d, x + z));
    }

    /** Only a lean-to of old boards. */
    @Override void shed(Dojo d) {
        for (int z = -13; z <= 13; z += 13) { d.post(33, z, 0, 6, pillar); d.post(25, z, 0, 4, pillar); }
        for (int x = 24; x <= 34; x++) for (int z = -15; z <= 15; z++) {
            int half = x - 24;
            d.set(x, 5 + half / 4, z, half % 4 < 2 ? (d.r.nextInt(9) == 0 ? Blocks.OAK_SLAB : Blocks.SPRUCE_SLAB).defaultBlockState()
                    : Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
        }
        for (int z = -12; z <= 12; z++) if (z % 13 != 0) for (int y = 0; y < 5; y++) d.set(33, y, z, y < 2 && Math.floorMod(z, 5) != 0 ? hay(d, 2) : Math.floorMod(z, 5) == 0 ? pillar.defaultBlockState() : Blocks.AIR.defaultBlockState());
        for (int z = -10; z <= 10; z += 5) { d.set(26, 4, z + (z == 0 ? 1 : 0), lamp.defaultBlockState().setValue(LanternBlock.HANGING, true)); }
    }

    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) {
            d.post(s * 5, 26, 0, 8, Blocks.STRIPPED_OAK_LOG);
            d.ball(s * 8, 0, 26, 1.7, () -> hay(d, d.r.nextInt(3)), true);
            d.set(s * 5, 9, 26, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, Direction.SOUTH));
            d.set(s * 3, 6, 26, lamp.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        d.beam(-7, 7, 26, 7, 26, Blocks.STRIPPED_OAK_LOG);
        for (int x = -3; x <= 3; x++) d.set(x, 8, 26, Blocks.OAK_PLANKS);
        d.set(0, 9, 26, hay(d, 1));
    }

    @Override void decorate(Dojo d) {
        fields(d);
        mill(d, -25, -33);
        watcher(d, 24, -33);
        silo(d, 15, -41);
        pond(d);
        // Bales, carts and pumpkins where somebody left them.
        int[][] bales = {{-22, 18}, {-20, 20}, {22, 20}, {24, 18}, {-15, -25}, {16, -25}, {-30, 20}, {12, 25}};
        for (int[] b : bales) { d.ball(b[0], 0, b[1], 1.45, () -> hay(d, 0), true); }
        for (int i = 0; i < 26; i++) {
            int x = -31 + d.r.nextInt(64), z = -43 + d.r.nextInt(70);
            if (Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.GRASS_BLOCK) && d.free(x, 0, z)) d.set(x, 0, z, d.r.nextInt(3) == 0 ? Blocks.MELON : Blocks.PUMPKIN);
        }
        for (int i = 0; i < 120; i++) {
            int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(72);
            if (Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.GRASS_BLOCK) && d.free(x, 0, z))
                d.set(x, 0, z, (d.r.nextInt(5) == 0 ? Blocks.DANDELION : d.r.nextInt(4) == 0 ? Blocks.OXEYE_DAISY : Blocks.SHORT_GRASS).defaultBlockState());
        }
    }

    /** Ripe wheat around everything that is not a path. */
    private static void fields(Dojo d) {
        int[][] plots = {{-32, -24, -15, 15}, {6, 20, 20, 28}, {-20, -6, 20, 28}, {-20, -7, -28, -24}, {7, 20, -28, -24}};
        for (int[] p : plots) for (int x = p[0]; x <= p[1]; x++) for (int z = p[2]; z <= p[3]; z++) {
            if (!Dojo.inside(x - 1, z) || !Dojo.inside(x + 1, z) || !Dojo.inside(x, z + 1) || x * x + z * z < 23.5 * 23.5 || !d.free(x, 0, z) || !d.get(x, -1, z).is(Blocks.GRASS_BLOCK)) continue;
            if (Math.floorMod(x, 9) == 4) { d.set(x, -1, z, Math.floorMod(z, 6) == 2 ? Blocks.WATER : Blocks.DIRT_PATH); continue; }
            d.set(x, -1, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            d.set(x, 0, z, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, d.r.nextInt(6) == 0 ? 6 : 7));
        }
    }

    private static void mill(Dojo d, int cx, int cz) {
        for (int y = 0; y <= 20; y++) {
            double r = 4.3 - y * .1;
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
                double q = Math.sqrt(x * x + z * z);
                if (q > r || q < r - 1.3) continue;
                boolean window = (y % 6 == 3 || y % 6 == 4) && (x == 0 || z == 0);
                d.set(cx + x, y, cz + z, window ? Blocks.YELLOW_STAINED_GLASS : y < 4 ? (d.r.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE) : y % 6 == 0 ? Blocks.STRIPPED_OAK_LOG : Blocks.WHITE_TERRACOTTA);
            }
        }
        d.fill(cx, 0, cz + 4, cx, 2, cz + 4, Blocks.AIR);
        for (int i = 0; i < 6; i++) d.ball(cx, 21 + i, cz, 4.6 - i * .85, () -> Blocks.DARK_OAK_PLANKS.defaultBlockState(), false);
        for (int y = 2; y < 20; y += 6) d.set(cx, y, cz, Blocks.LANTERN);
        // The sails, a little turned, as if the wind had only just stopped.
        int z = cz + 6;
        d.beam(cx, 17, cz + 3, cx, z, Blocks.STRIPPED_SPRUCE_LOG);
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + .42;
            Vec3 w = new Vec3(Math.cos(a), Math.sin(a), 0), s = new Vec3(-Math.sin(a), Math.cos(a), 0);
            for (double u = 0; u <= 12; u += .4) {
                Vec3 at = new Vec3(cx, 17, 0).add(w.scale(u));
                put(d, at, z, Blocks.STRIPPED_SPRUCE_LOG);
                if (u > 3) for (double v = .9; v <= 3; v += .7) put(d, at.add(s.scale(v)), z, v > 2.6 || (int) (u * 2.5) % 8 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.WHITE_WOOL);
            }
        }
    }

    private static void put(Dojo d, Vec3 at, int z, Block b) {
        int y = (int) Math.round(at.y);
        if (y > 0 && d.free((int) Math.round(at.x), y, z)) d.set((int) Math.round(at.x), y, z, b);
    }

    /** The giant scarecrow. In the daylight it is only straw. */
    private static void watcher(Dojo d, int cx, int cz) {
        d.post(cx, cz, 0, 13, Blocks.SPRUCE_LOG);
        d.fill(cx - 2, 7, cz - 1, cx + 2, 12, cz + 1, Blocks.BROWN_WOOL);
        d.fill(cx - 2, 7, cz + 1, cx + 2, 7, cz + 1, Blocks.RED_WOOL);
        d.set(cx, 9, cz + 1, Blocks.RED_WOOL);
        d.set(cx, 11, cz + 1, hay(d, 1));
        for (int x = -2; x <= 2; x++) for (int y = 4 + Math.abs(x * 3 + cx) % 3; y < 7; y++) for (int z = -1; z <= 1; z++) if ((x + z & 1) == 0) d.set(cx + x, y, cz + z, Blocks.BROWN_WOOL);
        d.beam(cx - 9, 11, cz, cx + 9, cz, Blocks.SPRUCE_LOG);
        for (int s = -1; s <= 1; s += 2) {
            for (int x = 3; x <= 7; x++) { d.set(cx + s * x, 10, cz, Blocks.BROWN_WOOL); d.set(cx + s * x, 12, cz, Blocks.BROWN_WOOL); if (x % 2 == 1) d.set(cx + s * x, 9, cz, Blocks.BROWN_WOOL); }
            for (int y = 10; y <= 12; y++) d.set(cx + s * 9, y, cz + 1, hay(d, y));
            d.set(cx + s * 10, 11, cz, hay(d, 0));
        }
        d.fill(cx - 2, 13, cz - 2, cx + 2, 17, cz + 2, Blocks.STRIPPED_BIRCH_WOOD);
        for (int s = -1; s <= 1; s += 2) { d.set(cx + s, 16, cz + 2, Blocks.BLACK_CONCRETE); d.set(cx + s, 15, cz + 2, Blocks.BLACK_CONCRETE); d.set(cx + s * 2, 14, cz + 2, Blocks.BLACK_TERRACOTTA); }
        d.set(cx, 14, cz + 2, Blocks.BLACK_TERRACOTTA);
        d.fill(cx - 5, 18, cz - 5, cx + 5, 18, cz + 5, Blocks.DARK_OAK_PLANKS);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) if (x * x + z * z > 27) d.set(cx + x, 18, cz + z, Blocks.AIR);
        d.fill(cx - 2, 19, cz - 2, cx + 2, 19, cz + 2, Blocks.RED_WOOL);
        d.fill(cx - 2, 20, cz - 2, cx + 2, 21, cz + 2, Blocks.DARK_OAK_PLANKS);
        d.fill(cx - 1, 22, cz - 1, cx + 1, 23, cz + 1, Blocks.DARK_OAK_PLANKS);
        d.fill(cx, 24, cz - 1, cx, 25, cz, Blocks.DARK_OAK_PLANKS);
    }

    private static void silo(Dojo d, int cx, int cz) {
        for (int y = 0; y <= 15; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            int q = x * x + z * z;
            if (q > 5 || q < 4 && y < 15) continue;
            d.set(cx + x, y, cz + z, y % 5 == 4 ? Blocks.CUT_COPPER : Blocks.LIGHT_GRAY_CONCRETE);
        }
        d.ball(cx, 16, cz, 2.6, () -> Blocks.OXIDIZED_CUT_COPPER.defaultBlockState(), true);
    }

    private static void pond(Dojo d) {
        for (int x = 23; x <= 33; x++) for (int z = 17; z <= 25; z++) {
            double e = Math.pow((x - 27.5) / 3.7, 2) + Math.pow((z - 20.5) / 3, 2);
            if (e > 1.35 || !Dojo.inside(x + 1, z + 1) || x * x + z * z < 23 * 23) continue;
            d.set(x, 0, z, Blocks.AIR);
            d.set(x, -1, z, e > 1 ? Blocks.COARSE_DIRT : Blocks.WATER);
            if (e > 1 && d.r.nextInt(3) == 0) for (int y = 0; y < 1 + d.r.nextInt(3); y++) d.set(x, y, z, Blocks.SUGAR_CANE);
        }
    }
}
