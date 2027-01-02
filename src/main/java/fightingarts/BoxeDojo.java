package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** A boxing hall inside an old foundry. The bell is real, and so is the heat. */
final class BoxeDojo extends Dojo.Theme {
    BoxeDojo() {
        rim = Blocks.STRIPPED_DARK_OAK_LOG; path = Blocks.BRICKS; pathWorn = Blocks.GRANITE; base = Blocks.POLISHED_GRANITE; baseWorn = Blocks.BRICKS; ground = Blocks.COARSE_DIRT;
        pillar = Blocks.STRIPPED_SPRUCE_LOG; beam = Blocks.DARK_OAK_PLANKS; wall = Blocks.BRICKS; mat = Blocks.SPRUCE_PLANKS; stairs = Blocks.DARK_OAK_STAIRS; slab = Blocks.DARK_OAK_SLAB; roof = Blocks.DARK_OAK_PLANKS;
        trim = Blocks.RED_TERRACOTTA; steps = Blocks.BRICK_STAIRS; fence = Blocks.DARK_OAK_FENCE; cloth = Blocks.RED_WOOL;
    }

    /** A canvas that was sewn up more than once, a bird in the middle of it, one red and one blue corner. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        int q = Math.max(Math.abs(x), Math.abs(z));
        if (q > 12) return (d > 16.6 ? Blocks.STRIPPED_DARK_OAK_WOOD : (x + z & 3) == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS).defaultBlockState();
        if (q == 12) return Blocks.RED_CONCRETE.defaultBlockState();
        if (q == 11) return Blocks.WHITE_CONCRETE.defaultBlockState();
        if (Math.abs(x) > 7 && Math.abs(z) > 7 && Math.abs(x) + Math.abs(z) > 17) return (x * z > 0 ? Blocks.RED_TERRACOTTA : Blocks.BLUE_TERRACOTTA).defaultBlockState();
        // Wings, tail and a small head that looks at the gate.
        double w = Math.abs(x), wing = -1.2 - .55 * w + .075 * w * w;
        boolean bird = w < 8.5 && z > wing - .5 && z < wing + 3.2 - .28 * w || w < 1.2 && z > -4 && z < 5 || z < 0 && z > -7 && Math.abs(w - 1.3 + z * .28) < .7;
        if (bird) return (w < 1.2 ? Blocks.YELLOW_TERRACOTTA : w < 5 ? Blocks.ORANGE_TERRACOTTA : Blocks.RED_TERRACOTTA).defaultBlockState();
        return (r.nextInt(14) == 0 ? Blocks.MUSHROOM_STEM : r.nextInt(40) == 0 ? Blocks.PINK_TERRACOTTA : Blocks.WHITE_TERRACOTTA).defaultBlockState();
    }

    @Override void hall(Dojo d) {
        d.fill(-17, -1, -43, 17, -1, -29, Blocks.DARK_OAK_PLANKS);
        // Brick, arched windows, and a saw roof like every factory has.
        for (int x = -17; x <= 17; x++) for (int y = 0; y <= 11; y++) {
            boolean post = Math.abs(x) % 6 == 5, glass = !post && y > 2 && y < 9 && !(y == 8 && (Math.abs(x) % 6 == 4 || Math.abs(x) % 6 == 0));
            d.set(x, y, -43, post ? Blocks.POLISHED_GRANITE : glass ? Blocks.ORANGE_STAINED_GLASS : Blocks.BRICKS);
            if (y > 7) d.set(x, y, -29, y == 8 || y == 11 ? Blocks.POLISHED_GRANITE : Blocks.BRICKS);
        }
        for (int s = -1; s <= 1; s += 2) for (int z = -42; z <= -29; z++) for (int y = 0; y <= 11; y++) d.set(s * 17, y, z, Math.abs(z) % 5 == 0 ? Blocks.POLISHED_GRANITE : y > 2 && y < 9 ? Blocks.ORANGE_STAINED_GLASS : Blocks.BRICKS);
        for (int x : new int[]{-16, -10, 10, 16}) d.fill(x, 0, -29, x, 8, -29, Blocks.POLISHED_GRANITE);
        for (int i = 0; i < 4; i++) for (int k = 0; k < 9; k++) for (int z = -43; z <= -29; z++) {
            int x = -18 + i * 9 + k;
            if (x > 17) continue;
            d.set(x, 12 + k / 2, z, k == 8 ? Blocks.ORANGE_STAINED_GLASS : k % 2 == 0 ? Blocks.DARK_OAK_SLAB : Blocks.DARK_OAK_PLANKS);
            if (k == 8) for (int y = 12; y < 16; y++) d.set(x, y, z, Math.abs(z) % 4 == 1 ? Blocks.POLISHED_GRANITE : Blocks.ORANGE_STAINED_GLASS);
            if (z == -43 || z == -29) for (int y = 12; y < 12 + k / 2; y++) d.set(x, y, z, Blocks.BRICKS);
        }
        // Heavy bags.
        for (int x = -12; x <= 12; x += 6) if (x != 0) for (int z : new int[]{-33, -38}) { d.set(x, 7, z, Blocks.CHAIN); d.set(x, 6, z, Blocks.CHAIN); d.set(x, 5, z, Blocks.CHAIN); for (int y = 2; y <= 4; y++) d.set(x, y, z, y == 3 && x % 4 == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL); }
        for (int x = -16; x <= 16; x++) for (int z : new int[]{-33, -38}) d.set(x, 8, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        // The furnace at the end of the room that never went out.
        for (int x = -4; x <= 4; x++) for (int y = 0; y <= 7; y++) {
            double q = Math.hypot(x, y - 1.5);
            d.set(x, y, -42, q < 2.6 ? Blocks.MAGMA_BLOCK : q < 3.6 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.BRICKS);
            if (x % 2 == 0 && q < 2.6 && y == 0) d.set(x, 0, -41, Blocks.SHROOMLIGHT);
        }
        d.fill(-2, 8, -43, 2, 20, -41, Blocks.BRICKS);
        d.fill(-1, 20, -42, 1, 20, -42, Blocks.MAGMA_BLOCK);
        d.set(0, 21, -42, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
        for (int s = -1; s <= 1; s += 2) {
            d.fill(s * 7, 0, -41, s * 9, 0, -41, Blocks.ANVIL); d.set(s * 8, 0, -41, Blocks.BLAST_FURNACE);
            for (int z = -40; z <= -31; z += 3) { d.set(s * 15, 0, z, Blocks.SPRUCE_SLAB); d.set(s * 15, 0, z + 1, Blocks.SPRUCE_SLAB); d.set(s * 16, 3, z, Blocks.GOLD_BLOCK); }
            for (int z = -40; z <= -31; z += 9) d.hang(s * 9, 7, z, lamp);
        }
        // A glove for a giant, on the roof, so that nobody asks for the way.
        for (int i = 0; i < 2; i++) d.fill(-3, 16 + i, -34, 3, 16 + i, -30, i == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.GOLD_BLOCK);
        puff(d, 0, 19.5, -33, 3.4, 2.6, 3.2, Blocks.WHITE_CONCRETE);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (Math.hypot(x, z) < 4.1) d.set(x, 21, -33 + z, Blocks.YELLOW_CONCRETE);
        puff(d, 0, 27, -33, 6.2, 5.6, 4.6, Blocks.RED_CONCRETE);
        // The fingers fold over the palm, and the thumb lies across them.
        puff(d, 0, 29, -29.5, 5.6, 3.2, 2.6, Blocks.RED_CONCRETE);
        for (int x = -5; x <= 5; x++) for (int z = -30; z <= -26; z++) if (d.get(x, 26, z).is(Blocks.RED_CONCRETE) && !d.get(x, 26, z + 1).is(Blocks.RED_CONCRETE)) d.set(x, 26, z, Blocks.RED_TERRACOTTA);
        puff(d, -5.4, 25, -30, 2.2, 3.4, 2.4, Blocks.RED_TERRACOTTA);
        puff(d, -2.6, 26.4, -27.4, 3.4, 1.7, 1.8, Blocks.RED_TERRACOTTA);
        // The bell hangs where he can reach it.
        d.beam(-4, 7, -28, 4, -28, Blocks.STRIPPED_DARK_OAK_LOG);
        d.set(0, 6, -28, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));
        for (int s = -1; s <= 1; s += 2) d.post(s * 4, -28, 0, 7, Blocks.STRIPPED_DARK_OAK_LOG);
    }

    /** A box that somebody blew up: round at the corners, flat where it is wide. */
    private static void puff(Dojo d, double cx, double cy, double cz, double rx, double ry, double rz, Block b) {
        for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++) for (int z = (int) Math.floor(cz - rz); z <= cz + rz; z++)
            if (Math.pow(Math.abs(x - cx) / rx, 3.2) + Math.pow(Math.abs(y - cy) / ry, 3.2) + Math.pow(Math.abs(z - cz) / rz, 3.2) <= 1) d.set(x, y, z, b);
    }

    /** A corner post with three ropes that end in the air. */
    @Override void light(Dojo d, int x, int z) {
        Block c = x * z > 0 ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE;
        for (int y = 0; y <= 3; y++) d.set(x, y, z, y == 3 ? Blocks.POLISHED_GRANITE : y % 2 == 0 ? c : Blocks.WHITE_CONCRETE);
        d.set(x, 4, z, lamp);
        Direction way = Math.abs(x) > Math.abs(z) ? Direction.SOUTH : Direction.EAST;
        for (int k = -2; k <= 2; k++) if (k != 0) for (int y = 1; y <= 2; y++) { int px = x + way.getStepX() * k, pz = z + way.getStepZ() * k; if (d.free(px, y, pz)) d.set(px, y, pz, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, way.getAxis())); }
    }

    @Override void gate(Dojo d) {
        for (int s = -1; s <= 1; s += 2) {
            d.fill(s * 6 - 1, 0, 25, s * 6 + 1, 8, 27, Blocks.BRICKS);
            d.fill(s * 6, 2, 27, s * 6, 6, 27, Blocks.ORANGE_STAINED_GLASS);
            d.set(s * 6, 9, 26, Blocks.CAMPFIRE);
            d.ball(s * 6, 12, 26, 2.3, () -> Blocks.RED_CONCRETE.defaultBlockState(), true);
        }
        d.beam(-5, 7, 26, 5, 26, Blocks.STRIPPED_DARK_OAK_LOG);
        d.beam(-5, 9, 26, 5, 26, Blocks.STRIPPED_DARK_OAK_LOG);
        for (int x = -5; x <= 5; x++) d.set(x, 8, 26, x % 2 == 0 ? Blocks.SHROOMLIGHT : Blocks.RED_CONCRETE);
        d.set(0, 6, 26, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));
    }

    @Override void decorate(Dojo d) {
        // Seats for those who only came to watch.
        for (int k = 0; k < 5; k++) for (int z = -13; z <= 13; z++) {
            int x = -25 - k;
            if (!Dojo.inside(x - 2, z)) continue;
            for (int y = 0; y < k; y++) d.set(x, y, z, Blocks.BRICKS);
            d.set(x, k, z, Math.abs(z) < 2 ? Blocks.POLISHED_GRANITE.defaultBlockState() : d.stair(Blocks.SPRUCE_STAIRS, Direction.WEST, false, StairsShape.STRAIGHT));
        }
        for (int s = -1; s <= 1; s += 2) { d.fill(-29, 0, s * 14, -29, 9, s * 14, Blocks.STRIPPED_SPRUCE_LOG); d.fill(-27, 9, s * 14, -29, 9, s * 14, Blocks.STRIPPED_SPRUCE_LOG); d.hang(-27, 8, s * 14, lamp); }
        bird(d, 24, -24);
        // Tyres and barrels.
        int[][] at = {{-24, 20}, {-27, 18}, {-21, 23}, {22, 22}, {26, 19}, {-25, -19}, {-28, -21}};
        for (int i = 0; i < at.length; i++) for (int y = 0; y < 1 + i % 3; y++) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if ((a != 0 || b != 0) && Dojo.inside(at[i][0] + a, at[i][1] + b)) d.set(at[i][0] + a, y, at[i][1] + b, (a + b + y & 1) == 0 ? Blocks.BLACK_CONCRETE : Blocks.BLACK_TERRACOTTA);
        for (int i = 0; i < 90; i++) {
            int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(73);
            if (Dojo.inside(x, z) && d.get(x, -1, z).is(ground) && d.free(x, 0, z)) d.set(x, 0, z, d.r.nextInt(3) == 0 ? Blocks.DEAD_BUSH : d.r.nextInt(4) == 0 ? Blocks.ORANGE_TULIP : Blocks.SHORT_GRASS);
        }
        for (int i = 0; i < 20; i++) { int x = -33 + d.r.nextInt(68), z = -44 + d.r.nextInt(73); if (Dojo.inside(x, z) && d.get(x, -1, z).is(ground) && (d.get(x, 0, z).is(Blocks.SHORT_GRASS) || d.get(x, 0, z).is(Blocks.ORANGE_TULIP))) d.set(x, -1, z, Blocks.GRASS_BLOCK); }
    }

    /** It was cast here. It has fallen over nine times and always stood again in the morning. */
    private static void bird(Dojo d, int x, int z) {
        d.fill(x - 2, 0, z - 2, x + 2, 1, z + 2, Blocks.POLISHED_BLACKSTONE_BRICKS);
        d.fill(x - 1, 2, z - 1, x + 1, 2, z + 1, Blocks.MAGMA_BLOCK);
        d.line(new Vec3(x, 3, z), new Vec3(x, 9, z), 1, () -> (d.r.nextInt(3) == 0 ? Blocks.GOLD_BLOCK : Blocks.ORANGE_CONCRETE).defaultBlockState());
        d.line(new Vec3(x, 9, z), new Vec3(x, 13, z + 1), .4, () -> Blocks.YELLOW_CONCRETE.defaultBlockState());
        d.set(x, 13, z + 2, Blocks.GOLD_BLOCK); d.set(x, 14, z + 1, Blocks.SHROOMLIGHT);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 7; i++) {
            double w = i / 6.;
            Vec3 a = new Vec3(x + s * (1 + 6 * w), 8 + 5.5 * Math.sin(w * 1.7), z - .5);
            int q = i;
            d.line(a, a.add(s * .7, -2.5 - 2.5 * (1 - Math.abs(w - .5)), -.6), .3, () -> (q % 2 == 0 ? Blocks.ORANGE_CONCRETE : q > 4 ? Blocks.YELLOW_CONCRETE : Blocks.RED_CONCRETE).defaultBlockState());
        }
    }
}
