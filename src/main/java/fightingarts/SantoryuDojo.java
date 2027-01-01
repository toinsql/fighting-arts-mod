package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Three swords of giants stand in the earth, the cherry trees are in bloom, and three tides turn in the floor. */
final class SantoryuDojo extends Dojo.Theme {
    SantoryuDojo() {
        pathWorn = Blocks.MOSSY_STONE_BRICKS;
        pillar = Blocks.STRIPPED_MANGROVE_LOG;
        beam = Blocks.DARK_OAK_PLANKS;
        wall = Blocks.CALCITE;
        trim = Blocks.DARK_OAK_PLANKS;
        cloth = Blocks.GREEN_WOOL;
    }

    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.6) return Blocks.POLISHED_DIORITE.defaultBlockState();
        if (d < 2.3) return Blocks.GREEN_TERRACOTTA.defaultBlockState();
        // Three arms of a wave that turns around the middle, each thin at its end.
        double turn = ((a + d * .145) / Math.TAU * 3 % 1 + 1) % 1;
        double wide = .47 * Math.pow(1 - d / 17.5, .55);
        if (turn < wide) return turn < .075 || turn > wide - .06 ? Blocks.WHITE_TERRACOTTA.defaultBlockState()
                : r.nextInt(6) == 0 ? Blocks.CYAN_TERRACOTTA.defaultBlockState() : Blocks.GREEN_TERRACOTTA.defaultBlockState();
        return (r.nextInt(9) == 0 ? Blocks.SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
    }

    @Override void decorate(Dojo d) {
        sword(d, 0, -45, 34, 0, Blocks.GREEN_WOOL, Blocks.GREEN_TERRACOTTA);
        sword(d, -20, -38, 27, -5, Blocks.WHITE_WOOL, Blocks.LIGHT_GRAY_WOOL);
        sword(d, 20, -38, 27, 5, Blocks.RED_WOOL, Blocks.BLACK_WOOL);
        garden(d);
        tree(d, -27, -19, 9, 1);
        tree(d, 26, -26, 8, -1);
        tree(d, 25, 22, 7, 1);
        tree(d, -18, 25, 8, -1);
        // Blades of those who came before, stuck in the grass along the way.
        int[][] graves = {{-9, 24}, {9, 24}, {-11, 21}, {12, 22}, {-24, 20}, {20, 19}, {-29, -28}, {30, -20}};
        for (int[] g : graves) grave(d, g[0], g[1]);
        for (int z = 22; z <= 28; z += 6) for (int s = -1; s <= 1; s += 2) if (z != 28) d.stoneLamp(s * 6, z);
        for (int s = -1; s <= 1; s += 2) {
            d.post(s * 9, -27, 0, 8, Blocks.STRIPPED_DARK_OAK_LOG);
            for (int y = 3; y <= 7; y++) d.set(s * 9 + s, y, -27, y == 5 ? Blocks.WHITE_WOOL : Blocks.GREEN_WOOL);
            d.set(s * 9 + s, 8, -27, Blocks.DARK_OAK_PLANKS);
        }
    }

    /** Point down, hilt to the sky. lean moves the hilt to the side. */
    private static void sword(Dojo d, int x, int z, int high, int lean, Block wrap, Block band) {
        int guard = high * 2 / 3;
        for (int y = -3; y <= high; y++) {
            double t = y / (double) high;
            int cx = (int) Math.round(x + lean * Math.max(0, t));
            if (y < guard) {
                for (int k = -1; k <= 1; k++) {
                    // One side is the edge: bright and thin. The other is the back.
                    BlockState s = k == -1 ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : k == 0 ? ((y + x & 3) == 0 ? Blocks.CALCITE : Blocks.POLISHED_DIORITE).defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
                    d.set(cx + k, y, z, s);
                }
            } else if (y == guard) {
                for (int a = -3; a <= 3; a++) for (int b = -2; b <= 2; b++) if (Math.abs(a) + Math.abs(b) < 5) d.set(cx + a, y, z + b, Math.abs(a) + Math.abs(b) < 3 ? Blocks.GOLD_BLOCK : Blocks.CUT_COPPER);
            } else {
                boolean cross = (y - guard) % 3 == 0;
                for (int a = 0; a <= 1; a++) for (int b = 0; b <= 1; b++) d.set(cx + a, y, z + b, y == high ? Blocks.GOLD_BLOCK : cross == ((a + b & 1) == 0) ? band : wrap);
            }
        }
        for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) if (Dojo.inside(x + a, z + b) && Math.abs(a) + Math.abs(b) < 5 && d.free(x + a, 0, z + b) && (a * 7 + b * 5 & 3) == 0)
            d.set(x + a, 0, z + b, Math.abs(a) + Math.abs(b) < 3 ? Blocks.MOSSY_COBBLESTONE : Blocks.MOSSY_COBBLESTONE_SLAB);
    }

    private static void grave(Dojo d, int x, int z) {
        d.set(x, -1, z, Blocks.COARSE_DIRT);
        d.set(x, 0, z, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING, Direction.DOWN));
        d.set(x, 1, z, Blocks.DARK_OAK_FENCE);
    }

    /** Water, lilies and a bridge west of the sand. */
    private static void garden(Dojo d) {
        for (int x = -33; x <= -23; x++) for (int z = -11; z <= 13; z++) {
            double e = Math.pow((x + 28) / 4.6, 2) + Math.pow((z - 1) / 11.5, 2) + .12 * Math.sin(x * 1.7 + z);
            if (e > 1.25 || !Dojo.inside(x - 1, z)) continue;
            if (e > 1) { d.set(x, -1, z, (x + z & 1) == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE); continue; }
            d.set(x, -1, z, Blocks.WATER);
            d.set(x, -2, z, e < .55 ? Blocks.WATER : Blocks.GRAVEL);
            d.set(x, -3, z, (x * 3 + z & 7) == 0 ? Blocks.SEA_LANTERN : Blocks.DARK_PRISMARINE);
            if ((x * 5 + z * 3 & 15) == 0 && Math.abs(z - 1) > 2) d.set(x, 0, z, Blocks.LILY_PAD);
        }
        for (int x = -33; x <= -23; x++) {
            int y = Math.abs(x + 28) < 3 ? 1 : 0;
            for (int z = 0; z <= 2; z++) d.set(x, y, z, y == 1 || Math.abs(x + 28) > 3 ? Blocks.MANGROVE_SLAB.defaultBlockState() : Blocks.MANGROVE_PLANKS.defaultBlockState());
            if (Math.abs(x + 28) == 3) for (int z = -1; z <= 3; z += 4) { d.set(x, 0, z, Blocks.MANGROVE_FENCE); d.set(x, 1, z, Blocks.MANGROVE_FENCE); d.set(x, 2, z, Blocks.LANTERN); }
        }
        for (int i = 0; i < 90; i++) {
            int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(72);
            if (!Dojo.inside(x, z) || !d.get(x, -1, z).is(Blocks.GRASS_BLOCK) || !d.free(x, 0, z)) continue;
            d.set(x, 0, z, d.r.nextInt(3) == 0 ? Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 2 + d.r.nextInt(3)) : Blocks.SHORT_GRASS.defaultBlockState());
        }
    }

    private static void tree(Dojo d, int x, int z, int high, int lean) {
        Vec3 foot = new Vec3(x, -1, z), crown = new Vec3(x + lean * 3, high, z + lean);
        var wood = Blocks.CHERRY_WOOD.defaultBlockState();
        d.line(foot, new Vec3(x + lean, high * .5, z), .9, () -> wood);
        d.line(new Vec3(x + lean, high * .5, z), crown, .4, () -> wood);
        Vec3 fork = new Vec3(x + lean, high * .55, z);
        Vec3[] ends = {crown, new Vec3(x - lean * 4, high * .85, z + 2), new Vec3(x + lean * 2, high * .9, z - 4), new Vec3(x, high * .8, z + 5)};
        for (Vec3 e : ends) {
            d.line(fork, e, .2, () -> wood);
            for (int k = 0; k < 3; k++) d.ball(e.x + d.r.nextInt(5) - 2, e.y + 1 + d.r.nextInt(2), e.z + d.r.nextInt(5) - 2, 2.6 + d.r.nextDouble() * 1.1,
                    () -> Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), true);
        }
        for (int i = 0; i < 26; i++) {
            int a = x + d.r.nextInt(13) - 6, b = z + d.r.nextInt(13) - 6;
            if (d.free(a, 0, b) && d.get(a, -1, b).is(Blocks.GRASS_BLOCK)) d.set(a, 0, b, Blocks.PINK_PETALS.defaultBlockState().setValue(PinkPetalsBlock.AMOUNT, 1 + d.r.nextInt(4)));
        }
    }
}
