package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** A temple of rings. Whoever drew it did not need the ground. */
final class MateriaDojo extends Dojo.Theme {
    MateriaDojo() {
        rim = Blocks.QUARTZ_PILLAR; path = Blocks.SMOOTH_QUARTZ; pathWorn = Blocks.QUARTZ_BRICKS; base = Blocks.QUARTZ_BRICKS; baseWorn = Blocks.CALCITE; ground = Blocks.CALCITE;
        pillar = Blocks.QUARTZ_PILLAR; beam = Blocks.SMOOTH_QUARTZ; wall = Blocks.QUARTZ_BRICKS; mat = Blocks.SMOOTH_QUARTZ; trim = Blocks.GOLD_BLOCK;
        stairs = Blocks.QUARTZ_STAIRS; slab = Blocks.QUARTZ_SLAB; fence = Blocks.IRON_BARS; cloth = Blocks.YELLOW_WOOL; lamp = Blocks.SEA_LANTERN;
    }

    /** A net of gold over white, and an eye where it begins. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.8) return Blocks.GOLD_BLOCK.defaultBlockState();
        if (d < 1.6) return Blocks.BLACK_CONCRETE.defaultBlockState();
        if (d < 2.9) return Blocks.GOLD_BLOCK.defaultBlockState();
        double lid = Math.abs(z) - 4.6 * (1 - Math.pow(x / 9.5, 2));
        if (Math.abs(x) < 9.5 && lid < 0) return (lid > -1 ? Blocks.BLACKSTONE : Blocks.WHITE_CONCRETE).defaultBlockState();
        if (Math.floorMod(x + 2, 5) == 0 || Math.floorMod(z + 2, 5) == 0) return Blocks.YELLOW_TERRACOTTA.defaultBlockState();
        return (r.nextInt(9) == 0 ? Blocks.CALCITE : Math.floorMod(Math.floorDiv(x + 2, 5) + Math.floorDiv(z + 2, 5), 2) == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_DIORITE).defaultBlockState();
    }

    @Override void hall(Dojo d) {
        // Steps without a building, and above them the thing that is worshipped.
        for (int k = 0; k < 5; k++) d.fill(-14 + k * 2, k, -43 + k / 2, 14 - k * 2, k, -29 - k, k == 4 ? Blocks.SMOOTH_QUARTZ : Blocks.QUARTZ_BRICKS);
        for (int k = 0; k < 5; k++) for (int x = -3; x <= 3; x++) d.set(x, k, -28 - k, d.stair(stairs, Direction.NORTH, false, StairsShape.STRAIGHT));
        ring(d, 0, 22, -38, 14.5, 1.3, 0, 0, Blocks.GOLD_BLOCK, Blocks.CUT_COPPER);
        ring(d, 0, 22, -38, 11.5, 1, .9, .3, Blocks.QUARTZ_BLOCK, Blocks.GOLD_BLOCK);
        ring(d, 0, 22, -38, 8.6, .9, -.8, .5, Blocks.GOLD_BLOCK, Blocks.SMOOTH_QUARTZ);
        // The eye.
        for (int x = -6; x <= 6; x++) for (int y = -6; y <= 6; y++) for (int z = -6; z <= 6; z++) {
            double q = Math.sqrt(x * x + y * y + z * z);
            if (q > 4.9 || q < 3.6) continue;
            double f = Math.hypot(x, y);
            d.set(x, 22 + y, -38 + z, z > 0 && f < 1.5 ? Blocks.BLACK_CONCRETE : z > 0 && f < 2.9 ? Blocks.SHROOMLIGHT : z > 0 && f < 3.4 ? Blocks.GOLD_BLOCK : d.r.nextInt(14) == 0 ? Blocks.PINK_TERRACOTTA : Blocks.WHITE_CONCRETE);
        }
        // Chains keep it here. They look new.
        for (int s = -1; s <= 1; s += 2) for (int t = 0; t < 2; t++) {
            int bx = s * (12 - t * 3), bz = t == 0 ? -33 : -42;
            for (int y = 2; y < 16; y++) { int x = (int) Math.round(bx + (s * 4 - bx) * (y - 2) / 15.), z = (int) Math.round(bz + (-38 - bz) * (y - 2) / 15.); d.set(x, y, z, Blocks.CHAIN); d.set(x, y + 1, z, Blocks.CHAIN); }
            d.fill(bx - 1, 1, bz - 1, bx + 1, 2, bz + 1, Blocks.POLISHED_BLACKSTONE);
        }
    }

    private static void ring(Dojo d, double cx, double cy, double cz, double r, double half, double tilt, double turn, Block a, Block b) {
        int n = (int) (r * 26);
        for (int i = 0; i < n; i++) {
            double w = i * Math.TAU / n, x = Math.cos(w) * r, y = Math.sin(w) * r, z = y * Math.sin(tilt), yy = y * Math.cos(tilt);
            double xx = x * Math.cos(turn) - z * Math.sin(turn), zz = x * Math.sin(turn) + z * Math.cos(turn);
            boolean eye = i % (n / 12) < 9;
            for (int k = -1; k <= 1; k++) {
                int px = (int) Math.round(cx + xx * (1 + k * half * .5 / r)), py = (int) Math.round(cy + yy * (1 + k * half * .5 / r)), pz = (int) Math.round(cz + zz);
                if (py < 1 || py >= Dojo.HIGH || !Dojo.inside(px, pz) && pz < -40) continue;
                d.set(px, py, pz, eye ? k == 0 ? Blocks.BLACK_CONCRETE : Blocks.WHITE_CONCRETE : (i / 5) % 7 == 0 ? b : a);
            }
        }
    }

    /** An obelisk with a cube that does not touch it. */
    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.CHISELED_QUARTZ_BLOCK); d.set(x, 1, z, Blocks.QUARTZ_PILLAR); d.set(x, 2, z, Blocks.QUARTZ_PILLAR); d.set(x, 3, z, Blocks.GOLD_BLOCK);
        d.set(x, 5, z, Blocks.SEA_LANTERN);
    }

    @Override void shed(Dojo d) {
        for (int z = -14; z <= 14; z += 7) for (int x : new int[]{25, 33}) { d.post(x, z, 0, 5, Blocks.QUARTZ_PILLAR); d.set(x, 5, z, Blocks.CHISELED_QUARTZ_BLOCK); }
        d.fill(24, 6, -15, 34, 6, 15, Blocks.SMOOTH_QUARTZ); d.fill(26, 6, -13, 32, 6, 13, Blocks.AIR);
        // The roof hangs above its own walls.
        d.fill(25, 9, -14, 33, 9, 14, Blocks.QUARTZ_BRICKS); d.fill(27, 10, -12, 31, 10, 12, Blocks.SMOOTH_QUARTZ);
        for (int z = -12; z <= 12; z += 6) d.set(29, 8, z, Blocks.SEA_LANTERN);
        for (int z = -15; z <= 15; z++) { d.set(24, 9, z, Blocks.GOLD_BLOCK); d.set(34, 9, z, Blocks.GOLD_BLOCK); }
    }

    /** A ring to walk through. */
    @Override void gate(Dojo d) {
        d.wheel(0, 6, 26, 9.5, (q, a) -> q < 7.3 ? -1 : q < 8 || q > 8.9 ? 0 : Math.cos(a * 12) > .55 ? 1 : 2, Blocks.GOLD_BLOCK, Blocks.BLACK_CONCRETE, Blocks.WHITE_CONCRETE);
        for (int s = -1; s <= 1; s += 2) d.fill(s * 7 - 1, 0, 25, s * 7 + 1, 1, 27, Blocks.CHISELED_QUARTZ_BLOCK);
        for (int x = -4; x <= 4; x++) for (int y = -4; y < 0; y++) d.set(x, y < -1 ? y : -1, 26, y == -1 ? path : base);
    }

    @Override void decorate(Dojo d) {
        int[][] at = {{-28, -20, 17}, {-31, -4, 22}, {-28, 14, 15}, {-22, 24, 10}, {24, 23, 14}, {31, 20, 9}, {24, -27, 18}, {31, -24, 12}};
        for (int i = 0; i < at.length; i++) obelisk(d, at[i][0], at[i][1], at[i][2], i % 3 == 0);
        // Cubes, in the order in which they were thought of.
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * (.55 + .95 * i / 15.);
            int s = 1 + i % 3, x = (int) Math.round(Math.cos(a) * 27), z = (int) Math.round(Math.sin(a) * 24), y = 8 + i * 7 % 17;
            if (!Dojo.inside(x + 3, z + 3) || !Dojo.inside(x - 1, z - 1)) continue;
            for (int q = 0; q < s; q++) for (int w = 0; w < s; w++) for (int e = 0; e < s; e++) if (d.free(x + q, y + w, z + e)) d.set(x + q, y + w, z + e, s == 1 ? Blocks.GOLD_BLOCK : i % 4 == 0 ? Blocks.BLACK_CONCRETE : Blocks.SMOOTH_QUARTZ);
        }
        for (int i = 0; i < 70; i++) { int x = -33 + d.r.nextInt(68), z = -28 + d.r.nextInt(56); if (Math.hypot(x, z) > 20 && Dojo.inside(x, z) && d.get(x, -1, z).is(Blocks.CALCITE) && d.free(x, 0, z)) d.set(x, 0, z, d.r.nextInt(3) == 0 ? Blocks.AMETHYST_CLUSTER : d.r.nextBoolean() ? Blocks.QUARTZ_SLAB : Blocks.WHITE_CARPET); }
    }

    private static void obelisk(Dojo d, int x, int z, int h, boolean broken) {
        for (int y = 0; y < h; y++) {
            int w = y < 2 ? 2 : y < h - 4 ? 1 : 0;
            // Somewhere in the middle there is nothing, and it stands all the same.
            if (broken && y > h / 2 && y < h / 2 + 4) continue;
            for (int a = -w; a <= w; a++) for (int b = -w; b <= w; b++) if (Dojo.inside(x + a, z + b)) d.set(x + a, y, z + b, y == h - 1 || y == 2 ? Blocks.GOLD_BLOCK : w == 1 && (a == 0 || b == 0) && y % 6 == 4 ? Blocks.BLACK_CONCRETE : Blocks.SMOOTH_QUARTZ);
        }
        d.set(x, h, z, Blocks.END_ROD);
    }
}
