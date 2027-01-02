package fightingarts;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.Vec3;

/** A golden garden. It is warm, it is kind, and behind it something dark goes up to the sky. */
final class FloweryDojo extends Dojo.Theme {
    FloweryDojo() {
        rim = Blocks.STRIPPED_CHERRY_LOG; path = Blocks.MOSSY_STONE_BRICKS; pathWorn = Blocks.MOSS_BLOCK; base = Blocks.STONE_BRICKS; baseWorn = Blocks.MOSSY_STONE_BRICKS;
        pillar = Blocks.QUARTZ_PILLAR; beam = Blocks.CHERRY_PLANKS; mat = Blocks.MOSS_BLOCK; trim = Blocks.YELLOW_TERRACOTTA; stairs = Blocks.CHERRY_STAIRS; slab = Blocks.CHERRY_SLAB; fence = Blocks.CHERRY_FENCE; cloth = Blocks.YELLOW_WOOL;
    }

    /** One flower, as wide as the fight. */
    @Override BlockState arena(RandomSource r, int x, int z, double d, double a) {
        if (d > 16.8) return Blocks.MOSS_BLOCK.defaultBlockState();
        double petal = 11.5 + 3.8 * Math.abs(Math.cos(a * 4));
        if (d < 3.6) return (d > 2.7 ? Blocks.BROWN_TERRACOTTA : r.nextInt(3) == 0 ? Blocks.ORANGE_TERRACOTTA : Blocks.BROWN_TERRACOTTA).defaultBlockState();
        if (d < petal) return (Math.abs(Math.cos(a * 4)) < .16 ? Blocks.ORANGE_TERRACOTTA : d > petal - 1 ? Blocks.ORANGE_CONCRETE : r.nextInt(8) == 0 ? Blocks.YELLOW_TERRACOTTA : Blocks.YELLOW_CONCRETE).defaultBlockState();
        return (r.nextInt(5) == 0 ? Blocks.GREEN_TERRACOTTA : Blocks.LIME_TERRACOTTA).defaultBlockState();
    }

    /** A glass house that the flower outgrew. */
    @Override void hall(Dojo d) {
        d.fill(-11, -1, -43, 11, -1, -29, Blocks.MOSS_BLOCK);
        for (int z = -43; z <= -29; z++) for (int x = -11; x <= 11; x++) for (int y = 0; y <= 12; y++) {
            double q = Math.hypot(x / 11.4, Math.max(0, y - 4) / 8.5);
            boolean shell = y <= 4 ? Math.abs(x) == 11 : q <= 1 && Math.hypot(Math.abs(x) + 1, 0) >= 0 && (Math.hypot((Math.abs(x) + 1) / 11.4, Math.max(0, y - 4) / 8.5) > 1 || Math.hypot(x / 11.4, (y - 3) / 8.5) > 1);
            boolean end = (z == -43 || z == -29) && (y <= 4 || q <= 1);
            if (!shell && !end) continue;
            if (z == -29 && Math.abs(x) < 6 && y < 9 - Math.abs(x) / 3) continue;
            boolean rib = z % 4 == 1 || z == -43 || Math.abs(x) % 4 == 3 && end || y == 4;
            if (y > 6 && d.r.nextInt(6) == 0) continue;
            d.set(x, y, z, rib ? Blocks.SMOOTH_QUARTZ : d.r.nextInt(7) == 0 ? Blocks.LIME_STAINED_GLASS : Blocks.GLASS);
        }
        flower(d);
        for (int s = -1; s <= 1; s += 2) for (int z = -41; z <= -32; z += 3) { d.fill(s * 9, 0, z, s * 9, 0, z + 1, Blocks.CHERRY_PLANKS); d.set(s * 9, 1, z, z % 2 == 0 ? Blocks.POTTED_DANDELION : Blocks.POTTED_PINK_TULIP); d.set(s * 9, 1, z + 1, Blocks.FLOWERING_AZALEA); }
    }

    /** It broke the roof, and it smiles. */
    private static void flower(Dojo d) {
        d.line(new Vec3(0, 0, -38), new Vec3(1, 9, -37), .8, () -> (d.r.nextInt(4) == 0 ? Blocks.MOSS_BLOCK : Blocks.GREEN_CONCRETE).defaultBlockState());
        d.line(new Vec3(1, 9, -37), new Vec3(0, 19, -37), .7, () -> Blocks.GREEN_CONCRETE.defaultBlockState());
        for (int s = -1; s <= 1; s += 2) { Vec3 m = new Vec3(s * 6, 12, -36); d.line(new Vec3(0, 8, -37), m, .8, () -> Blocks.LIME_CONCRETE.defaultBlockState()); d.line(m, new Vec3(s * 9, 10, -35), .4, () -> Blocks.LIME_CONCRETE.defaultBlockState()); }
        double cy = 27;
        for (int w = 0; w < 2; w++) { int back = w;
            d.wheel(0, cy, -35 - w, 11.6, (q, a) -> { double petal = 6.5 + 5 * Math.abs(Math.cos((a + back * Math.PI / 8) * 4)); return q < 4.9 ? 0 : q > petal ? -1 : q > petal - 1 ? 2 : 1; }, Blocks.YELLOW_TERRACOTTA, Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE); }
        d.ball(0, cy, -34, 4.4, () -> Blocks.YELLOW_TERRACOTTA.defaultBlockState(), true);
        // Two small lights and a line. It is enough.
        for (int s = -1; s <= 1; s += 2) { d.fill(s * 2, (int) cy, -30, s * 2, (int) cy + 1, -30, Blocks.BLACK_CONCRETE); d.fill(s * 2, (int) cy, -31, s * 2, (int) cy + 1, -31, Blocks.BLACK_CONCRETE); d.set(s * 3, (int) cy - 2, -31, Blocks.BLACK_CONCRETE); }
        for (int x = -2; x <= 2; x++) d.set(x, (int) cy - 3, -31, Blocks.BLACK_CONCRETE);
    }

    @Override void light(Dojo d, int x, int z) {
        d.set(x, 0, z, Blocks.MOSSY_STONE_BRICKS); d.post(x, z, 1, 2, Blocks.CHERRY_FENCE); d.set(x, 3, z, Blocks.OCHRE_FROGLIGHT);
        for (Direction way : Direction.Plane.HORIZONTAL) { d.set(x + way.getStepX(), 3, z + way.getStepZ(), Blocks.CHERRY_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, way).setValue(TrapDoorBlock.OPEN, true)); if (d.free(x + way.getStepX(), 0, z + way.getStepZ())) d.set(x + way.getStepX(), 0, z + way.getStepZ(), Blocks.MOSS_CARPET); }
        d.set(x, 4, z, Blocks.MOSS_CARPET);
    }

    /** A pergola. */
    @Override void shed(Dojo d) {
        for (int z = -14; z <= 14; z += 7) for (int x : new int[]{25, 33}) d.post(x, z, 0, 5, Blocks.STRIPPED_CHERRY_LOG);
        for (int x : new int[]{25, 33}) d.beam(x, 6, -16, x, 16, Blocks.STRIPPED_CHERRY_LOG);
        for (int z = -16; z <= 16; z += 2) d.beam(23, 7, z, 35, z, Blocks.STRIPPED_CHERRY_LOG);
        for (int z = -16; z <= 16; z++) for (int x = 23; x <= 35; x++) {
            if (d.r.nextInt(5) < 2) d.set(x, 8, z, (d.r.nextInt(3) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.CHERRY_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
            if (d.r.nextInt(16) == 0 && z % 2 == 0 && x != 30) for (int k = 1; k <= 1 + d.r.nextInt(3); k++) d.set(x, 7 - k, z, Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
        for (int z = -10; z <= 10; z += 5) d.hang(27, 6, z, lamp);
    }

    /** An arch of flowers. */
    @Override void gate(Dojo d) {
        for (double a = 0; a <= Math.PI; a += .035) for (int k = 0; k < 2; k++) {
            int x = (int) Math.round(Math.cos(a) * (6 + k)), y = (int) Math.round(Math.sin(a) * (10 + k));
            d.set(x, y, 26, k == 0 ? Blocks.STRIPPED_CHERRY_WOOD.defaultBlockState() : (d.r.nextInt(3) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.CHERRY_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
        d.wheel(0, 11, 25, 2.6, (q, a) -> q < 1.1 ? 0 : 1, Blocks.BROWN_TERRACOTTA, Blocks.YELLOW_CONCRETE);
    }

    @Override void decorate(Dojo d) {
        fountain(d, -27, -14);
        Block[] gold = {Blocks.DANDELION, Blocks.DANDELION, Blocks.DANDELION, Blocks.ORANGE_TULIP, Blocks.OXEYE_DAISY, Blocks.SHORT_GRASS};
        for (int x = -33; x <= 35; x++) for (int z = -45; z <= 29; z++) {
            if (!Dojo.inside(x, z) || !d.get(x, -1, z).is(Blocks.GRASS_BLOCK) || !d.free(x, 0, z)) continue;
            double near = Math.hypot(x + 27, z + 14);
            if (near < 9 && d.r.nextInt(9) > near - 3) { d.set(x, -1, z, Blocks.SCULK); continue; }
            if (d.r.nextInt(5) < 3) d.set(x, 0, z, gold[d.r.nextInt(gold.length)]);
        }
        // Tall ones, in groups.
        int[][] at = {{-28, 12}, {-24, 21}, {24, 21}, {30, 20}, {21, -28}, {29, -24}, {-20, -30}, {-30, 3}};
        for (int i = 0; i < at.length; i++) {
            int x = at[i][0], z = at[i][1], h = 4 + i * 5 % 5;
            for (int y = 0; y < h; y++) d.set(x, y, z, Blocks.GREEN_CONCRETE);
            d.set(x + 1, h / 2, z, Blocks.LIME_CONCRETE);
            d.wheel(x, h + 2, z + 1, 3.2, (q, a) -> q < 1.2 ? 0 : 1, Blocks.BROWN_TERRACOTTA, i % 3 == 0 ? Blocks.PINK_CONCRETE : i % 3 == 1 ? Blocks.YELLOW_CONCRETE : Blocks.LIGHT_BLUE_CONCRETE);
        }
    }

    /** What the flowers grow from. */
    private static void fountain(Dojo d, int cx, int cz) {
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            double q = Math.hypot(x, z);
            if (q > 5.2 || !Dojo.inside(cx + x, cz + z)) continue;
            d.set(cx + x, -1, cz + z, q > 3.6 ? Blocks.CHISELED_DEEPSLATE : Blocks.BLACK_CONCRETE);
            if (q > 4.1) d.set(cx + x, 0, cz + z, (x + z & 1) == 0 ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.DEEPSLATE_TILES);
            else if (q < 2.9) for (int y = 0; y < Dojo.HIGH; y++) { double w = 1.1 + 1.5 * Math.exp(-y / 3.) + Math.max(0, y - 26) * .1 + .5 * Math.sin(y * .7 + Math.atan2(z, x)); if (q < w) d.set(cx + x, y, cz + z, q > w - 1 ? d.r.nextInt(5) == 0 ? Blocks.BLUE_STAINED_GLASS : d.r.nextInt(3) == 0 ? Blocks.PURPLE_STAINED_GLASS : Blocks.BLACK_STAINED_GLASS : y % 7 == 3 ? Blocks.CRYING_OBSIDIAN : Blocks.BLACK_CONCRETE); }
        }
        for (int i = 0; i < 5; i++) { double a = i * 1.2566; d.line(new Vec3(cx + Math.cos(a) * 4, 0, cz + Math.sin(a) * 4), new Vec3(cx + Math.cos(a) * 3.3, 4 + i % 2 * 2, cz + Math.sin(a) * 3.3), .2, () -> Blocks.DEEPSLATE_TILES.defaultBlockState()); }
    }
}
