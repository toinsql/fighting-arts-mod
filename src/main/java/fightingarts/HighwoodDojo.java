package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** One tree, and a house that it allows. */
final class HighwoodDojo extends Dojo.Theme {
    HighwoodDojo() {
        rim = Blocks.STRIPPED_SPRUCE_LOG; path = Blocks.PODZOL; pathWorn = Blocks.MOSS_BLOCK; base = Blocks.MOSSY_COBBLESTONE; baseWorn = Blocks.COBBLESTONE;
        pillar = Blocks.STRIPPED_SPRUCE_LOG; beam = Blocks.SPRUCE_PLANKS; mat = Blocks.MOSS_BLOCK; trim = Blocks.STRIPPED_OAK_WOOD;
        stairs = Blocks.SPRUCE_STAIRS; slab = Blocks.SPRUCE_SLAB; fence = Blocks.SPRUCE_FENCE; cloth = Blocks.MOSS_BLOCK;
    }

    /** The rings of a trunk that somebody cut long before. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        double ring = d + .5 * Math.sin(a * 3 + 1) + .35 * Math.sin(a * 7);
        if (d > 16.6) return Blocks.SPRUCE_WOOD.defaultBlockState();
        if (Math.abs(Math.sin(a * 2.5 + .4)) < .035 && d > 4) return Blocks.DARK_OAK_PLANKS.defaultBlockState();
        int k = Math.floorMod((int) Math.floor(ring), 3);
        return (r.nextInt(14) == 0 ? Blocks.MOSS_BLOCK : k == 0 ? Blocks.SPRUCE_PLANKS : k == 1 ? Blocks.STRIPPED_OAK_WOOD : Blocks.OAK_PLANKS).defaultBlockState();
    }

    private static BlockState leaf(Dojo d) { return (d.r.nextInt(5) == 0 ? Blocks.AZALEA_LEAVES : d.r.nextInt(3) == 0 ? Blocks.SPRUCE_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); }

    @Override void hall(Dojo d) {
        int cz = -37;
        // The trunk, hollow at the foot.
        for (int y = 0; y <= 27; y++) {
            double r = 5.4 + 3.2 * Math.exp(-y / 3.) - y * .07;
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
                double a = Math.atan2(z, x), q = Math.hypot(x, z) + .7 * Math.sin(a * 5 + y * .12);
                if (q > r || !Dojo.inside(x, cz + z)) continue;
                boolean room = y < 6 && q < 4.6 || y < 5 && Math.abs(x) < 3 && z > 0 && y < 5 - Math.abs(x) / 2;
                d.set(x, y, cz + z, room ? Blocks.AIR : q > r - 1.2 ? d.r.nextInt(9) == 0 && y < 14 ? Blocks.MOSS_BLOCK : Blocks.OAK_WOOD : Blocks.STRIPPED_OAK_WOOD);
            }
        }
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (Math.hypot(x, z) < 4.6) d.set(x, -1, cz + z, Blocks.SPRUCE_PLANKS);
        d.hang(0, 5, cz, lamp);
        d.set(-3, 0, cz - 1, Blocks.FLETCHING_TABLE); d.set(3, 0, cz - 1, Blocks.BARREL); d.set(3, 1, cz - 1, Blocks.TARGET); d.set(-2, 0, cz - 3, Blocks.CRAFTING_TABLE);
        // Roots that reach for the sand.
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * (.02 + .96 * i / 8.);
            Vec3 from = new Vec3(Math.cos(a) * 5, 4.5, cz + Math.sin(a) * 5), to = new Vec3(Math.cos(a) * (11 + i % 3 * 2), -1, cz + Math.sin(a) * (i == 4 ? 8 : 10 + i % 2 * 2));
            if (i == 4) continue;
            Vec3 bend = from.lerp(to, .5).add(0, 1, 0);
            d.line(from, bend, .7, () -> Blocks.OAK_WOOD.defaultBlockState());
            d.line(bend, to, .4, () -> Blocks.OAK_WOOD.defaultBlockState());
        }
        // Branches with clouds of leaves.
        for (int i = 0; i < 11; i++) {
            double a = i * 2.39996 + .4, l = 9 + i % 4 * 2.2, y = 18 + i % 5 * 2;
            Vec3 from = new Vec3(0, y - 2, cz), to = new Vec3(Math.clamp(Math.cos(a) * l * 1.3, -24, 24), y + 5, Math.clamp(cz + Math.sin(a) * l, -41, -24));
            d.line(from, to, .8, () -> Blocks.OAK_WOOD.defaultBlockState());
            d.ball(to.x, to.y + 1, to.z, 5.4 + i % 3, () -> leaf(d), true);
        }
        d.ball(0, 31, cz + 1, 9, () -> leaf(d), true);
        for (int i = 0; i < 26; i++) {
            int x = -18 + d.r.nextInt(37), z = -43 + d.r.nextInt(18);
            for (int y = 34; y > 12; y--) if (!d.free(x, y, z) && d.free(x, y - 1, z)) {
                int n = 2 + d.r.nextInt(6);
                if (i % 6 == 0) { d.set(x, y - 1, z, Blocks.CHAIN); d.hang(x, y - 2, z, lamp); }
                else for (int k = 1; k <= n && d.free(x, y - k, z); k++) d.set(x, y - k, z, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                break;
            }
        }
        // The watch: a ring of planks, and a stair of roots.
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) {
            double q = Math.hypot(x, z);
            if (q > 9.4 || q < 4.8 || !Dojo.inside(x, cz + z)) continue;
            if (d.free(x, 12, cz + z)) d.set(x, 12, cz + z, Blocks.SPRUCE_PLANKS);
            if (q > 8.6 && d.free(x, 13, cz + z)) d.set(x, 13, cz + z, Blocks.SPRUCE_FENCE);
        }
        for (int i = 0; i < 26; i++) { double a = 2.2 + i * .22; int x = (int) Math.round(Math.cos(a) * 7.2), z = (int) Math.round(Math.sin(a) * 7.2); if (Dojo.inside(x, cz + z)) { d.set(x, i / 2, cz + z, i % 2 == 0 ? Blocks.SPRUCE_SLAB.defaultBlockState() : Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)); if (i > 20) d.set(x, 13, cz + z, Blocks.AIR); } }
    }

    @Override void light(Dojo d, int x, int z) {
        int h = 2 + Math.floorMod(x * 3 + z, 3);
        d.post(x, z, 0, h, Blocks.OAK_LOG);
        d.set(x, h + 1, z, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        int s = x > 0 ? 1 : -1;
        d.set(x + s, h, z, Blocks.OAK_FENCE);
        d.hang(x + s, h - 1, z, lamp);
        for (Direction way : Direction.Plane.HORIZONTAL) if (d.r.nextBoolean() && d.free(x + way.getStepX(), 0, z + way.getStepZ())) d.set(x + way.getStepX(), 0, z + way.getStepZ(), d.r.nextBoolean() ? Blocks.MOSS_CARPET : Blocks.FERN);
    }

    /** A branch is roof enough. */
    @Override void shed(Dojo d) {
        for (int z = -13; z <= 13; z += 26) {
            d.line(new Vec3(33, 0, z), new Vec3(32, 7, z * .8), .5, () -> Blocks.OAK_WOOD.defaultBlockState());
            d.line(new Vec3(32, 7, z * .8), new Vec3(28, 9, z * .35), .3, () -> Blocks.OAK_WOOD.defaultBlockState());
            d.ball(30, 9.5, z * .72, 4.8, () -> leaf(d), true);
        }
        d.ball(29, 11, 0, 4.6, () -> leaf(d), true);
        for (int i = 0; i < 5; i++) { d.hang(28, 6, -10 + i * 5, lamp); for (int y = 7; y < 12 && d.free(28, y, -10 + i * 5); y++) d.set(28, y, -10 + i * 5, Blocks.CHAIN); }
        for (int z = -12; z <= 12; z += 3) { d.set(33, 0, z, Blocks.HAY_BLOCK); if (z % 2 == 0) { d.set(33, 1, z, Blocks.HAY_BLOCK); d.set(33, 2, z, Blocks.TARGET); } }
    }

    /** Two young trees that lean on each other. */
    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) {
            d.line(new Vec3(s * 7, 0, 26), new Vec3(s * 6, 6, 26), .5, () -> Blocks.OAK_WOOD.defaultBlockState());
            d.line(new Vec3(s * 6, 6, 26), new Vec3(0, 11, 26), .3, () -> Blocks.OAK_WOOD.defaultBlockState());
            d.ball(s * 6, 9, 26, 3.4, () -> leaf(d), true);
        }
        d.ball(0, 12, 26, 3.2, () -> leaf(d), true);
        for (int x = -4; x <= 4; x += 2) { int n = 2 + Math.abs(x) % 3; for (int k = 0; k < n; k++) if (d.free(x, 9 - k, 26)) d.set(x, 9 - k, 26, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)); }
    }

    @Override void decorate(Dojo d) {
        // Platforms and a bridge along the west.
        int[][] at = {{-28, -14, 7}, {-29, 2, 9}, {-26, 17, 6}};
        for (int i = 0; i < at.length; i++) {
            int x = at[i][0], z = at[i][1], y = at[i][2];
            d.line(new Vec3(x, 0, z), new Vec3(x, y + 14, z), .8, () -> Blocks.SPRUCE_WOOD.defaultBlockState());
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) if (Math.hypot(a, b) < 3.6 && d.free(x + a, y, z + b)) { d.set(x + a, y, z + b, Blocks.SPRUCE_PLANKS); if (Math.hypot(a, b) > 2.9) d.set(x + a, y + 1, z + b, Blocks.SPRUCE_FENCE); }
            for (int k = 0; k < 12; k++) { double r = 5 - k * .42 - (k % 3) * .9; int h = y + 5 + k; for (int a = -5; a <= 5; a++) for (int b = -5; b <= 5; b++) if (Math.hypot(a, b) < r + d.r.nextDouble() && d.free(x + a, h, z + b)) d.set(x + a, h, z + b, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)); }
            d.hang(x + 2, y + 4, z, lamp); d.set(x + 2, y + 5, z, Blocks.SPRUCE_PLANKS);
            for (int k = 0; k < y; k++) d.set(x + 2, k, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            if (i > 0) {
                int[] p = at[i - 1];
                int n = z - p[1] - 7;
                for (int k = 0; k <= n; k++) { double u = k / (double) n; int bx = (int) Math.round(p[0] + (x - p[0]) * u), by = (int) Math.round(p[2] + (y - p[2]) * u - 1.6 * Math.sin(Math.PI * u)), bz = p[1] + 4 + k; for (int s = -1; s <= 1; s++) d.set(bx + s, by, bz, Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)); }
                for (int s = -1; s <= 1; s++) { d.set(p[0] + s, p[2] + 1, p[1] + 3, Blocks.AIR); d.set(x + s, y + 1, z - 3, Blocks.AIR); }
            }
        }
        // Targets among the trunks.
        int[][] aim = {{-24, 3, -22}, {-31, 4, 10}, {24, 5, 20}, {22, 3, 23}, {-16, 6, -27}, {19, 4, -27}};
        for (int[] t : aim) { d.post(t[0], t[2], 0, t[1] - 1, Blocks.OAK_FENCE); d.set(t[0], t[1], t[2], Blocks.TARGET); }
        Block[] low = {Blocks.FERN, Blocks.FERN, Blocks.SHORT_GRASS, Blocks.LILY_OF_THE_VALLEY, Blocks.BROWN_MUSHROOM, Blocks.MOSS_CARPET, Blocks.SWEET_BERRY_BUSH};
        for (int i = 0; i < 220; i++) { int x = -33 + d.r.nextInt(68), z = -40 + d.r.nextInt(69); if (Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.GRASS_BLOCK) && d.free(x, 0, z)) d.set(x, 0, z, low[d.r.nextInt(low.length)]); }
    }
}
