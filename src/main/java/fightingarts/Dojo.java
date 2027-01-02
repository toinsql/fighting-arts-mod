package fightingarts;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * The place of a master. The ground plan is the same for every style: an arena that holds a giant, a yard with dummies, a hall,
 * a garden and a gate. What it is made of and what stands around it belongs to the {@link Theme}.
 * The middle of the arena is 0, 0, 0 and feet stand at height 0.
 */
public final class Dojo {
    static final int ARENA = 18, EAST = 36, WEST = -34, NORTH = -46, SOUTH = 30, HIGH = 40, DEEP = 26, STEPS = 14;

    /** The look of one style. */
    abstract static class Theme {
        /** Floor of the arena, its second colour, its rim, the yard around it, the wall below. */
        abstract BlockState arena(RandomSource r, int x, int z, double d, double angle);
        Block rim = Blocks.STRIPPED_SPRUCE_LOG, path = Blocks.STONE_BRICKS, pathWorn = Blocks.CRACKED_STONE_BRICKS, base = Blocks.STONE_BRICKS,
                baseWorn = Blocks.MOSSY_STONE_BRICKS, ground = Blocks.GRASS_BLOCK, pillar = Blocks.STRIPPED_DARK_OAK_LOG, beam = Blocks.DARK_OAK_PLANKS,
                wall = Blocks.WHITE_TERRACOTTA, mat = Blocks.BAMBOO_MOSAIC, stairs = Blocks.DEEPSLATE_TILE_STAIRS, slab = Blocks.DEEPSLATE_TILE_SLAB,
                roof = Blocks.DEEPSLATE_TILES, ridge = Blocks.POLISHED_DEEPSLATE, trim = Blocks.SPRUCE_PLANKS, steps = Blocks.STONE_BRICK_STAIRS,
                fence = Blocks.DARK_OAK_FENCE, lamp = Blocks.LANTERN, cloth = Blocks.GREEN_WOOL;
        abstract void decorate(Dojo d);
        /** What stands behind the master. A style with a house of its own builds it here. */
        void hall(Dojo d) { d.hall(); }
        /** One of the twelve lights around the sand. */
        void light(Dojo d, int x, int z) { d.stoneLamp(x, z); }
        /** What keeps the rain from the dummies. */
        void shed(Dojo d) { d.shed(); }
        void gate(Dojo d) { d.torii(0, 26, Blocks.STRIPPED_MANGROVE_LOG, Blocks.MANGROVE_PLANKS, Blocks.DEEPSLATE_TILE_SLAB); }
    }

    final RandomSource r;
    final Theme theme;
    private final Map<Long, BlockState> blocks = new HashMap<>();
    /** Where the master waits, looking south over the sand. */
    static final BlockPos MASTER = new BlockPos(0, 0, -21);
    final List<BlockPos> dummies = new ArrayList<>();

    private static final Map<StyleId, Theme> THEMES = new EnumMap<>(StyleId.class);
    static {
        THEMES.put(StyleId.SANTORYU, new SantoryuDojo());
        THEMES.put(StyleId.ENXADA, new EnxadaDojo());
        THEMES.put(StyleId.DIABLE, new DiableDojo());
        THEMES.put(StyleId.KUNGFU, new KungFuDojo());
        THEMES.put(StyleId.HIGHWOOD, new HighwoodDojo());
        THEMES.put(StyleId.ESGRIMA, new EsgrimaDojo());
        THEMES.put(StyleId.SAQUE, new SaqueDojo());
        THEMES.put(StyleId.TEATRO, new TeatroDojo());
        THEMES.put(StyleId.MATERIA, new MateriaDojo());
        THEMES.put(StyleId.FLOWERY, new FloweryDojo());
        THEMES.put(StyleId.BOXE, new BoxeDojo());
        THEMES.put(StyleId.PISTOLAS, new PistolasDojo());
        THEMES.put(StyleId.NUNCHAKU, new NunchakuDojo());
        THEMES.put(StyleId.BASTAO, new BastaoDojo());
        THEMES.put(StyleId.YOYO, new YoyoDojo());
    }

    static boolean exists(StyleId style) { return THEMES.containsKey(style); }

    private Dojo(StyleId style, long seed) {
        r = RandomSource.create(seed);
        theme = THEMES.getOrDefault(style, THEMES.get(StyleId.SANTORYU));
        plateau();
        arena();
        theme.hall(this);
        seat();
        yard();
        theme.shed(this);
        theme.gate(this);
        theme.decorate(this);
        lights();
        connect();
    }

    static Dojo of(StyleId style, long seed) { return new Dojo(style, seed); }

    // ------------------------------------------------------------------ the tools

    private static long key(int x, int y, int z) { return BlockPos.asLong(x, y, z); }
    void set(int x, int y, int z, BlockState s) { blocks.put(key(x, y, z), s); }
    void set(int x, int y, int z, Block b) { set(x, y, z, b.defaultBlockState()); }
    BlockState get(int x, int y, int z) { return blocks.getOrDefault(key(x, y, z), Blocks.AIR.defaultBlockState()); }
    boolean free(int x, int y, int z) { return get(x, y, z).isAir(); }

    void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, b);
    }

    void post(int x, int z, int from, int to, Block log) {
        for (int y = from; y <= to; y++) set(x, y, z, log);
    }

    void beam(int x1, int y, int z1, int x2, int z2, Block log) {
        Direction.Axis axis = x1 != x2 ? Direction.Axis.X : Direction.Axis.Z;
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
            BlockState s = log.defaultBlockState();
            set(x, y, z, s.hasProperty(RotatedPillarBlock.AXIS) ? s.setValue(RotatedPillarBlock.AXIS, axis) : s);
        }
    }

    void ball(double cx, double cy, double cz, double radius, java.util.function.Supplier<BlockState> with, boolean keep) {
        for (int x = (int) Math.floor(cx - radius); x <= cx + radius; x++) for (int y = (int) Math.floor(cy - radius); y <= cy + radius; y++)
            for (int z = (int) Math.floor(cz - radius); z <= cz + radius; z++) {
                double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) * 1.5 + (z - cz) * (z - cz));
                if (d <= radius - r.nextDouble() * .5 && (!keep || free(x, y, z))) set(x, y, z, with.get());
            }
    }

    /** A thick line, for trunks and blades. */
    void line(Vec3 a, Vec3 b, double half, java.util.function.Supplier<BlockState> with) {
        int n = (int) Math.ceil(a.distanceTo(b) * 2);
        for (int i = 0; i <= n; i++) {
            Vec3 p = a.lerp(b, i / (double) n);
            for (int x = (int) Math.round(p.x - half); x <= Math.round(p.x + half); x++) for (int z = (int) Math.round(p.z - half); z <= Math.round(p.z + half); z++)
                for (int y = (int) Math.round(p.y - half * .5); y <= Math.round(p.y + half * .5); y++) set(x, y, z, with.get());
        }
    }

    void hang(int x, int y, int z, Block l) { set(x, y, z, l.defaultBlockState().setValue(LanternBlock.HANGING, true)); }

    /** A wheel that stands upright and looks south: what it is made of depends on how far from the middle and where. */
    void wheel(double cx, double cy, int z, double radius, java.util.function.DoubleBinaryOperator pick, Block... of) {
        for (int x = (int) Math.floor(cx - radius); x <= cx + radius; x++) for (int y = (int) Math.floor(cy - radius); y <= cy + radius; y++) {
            double d = Math.hypot(x - cx, y - cy);
            if (d > radius) continue;
            int i = (int) pick.applyAsDouble(d, Math.atan2(y - cy, x - cx));
            if (i >= 0) set(x, y, z, of[i]);
        }
    }

    BlockState stair(Block b, Direction facing, boolean top, StairsShape shape) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM).setValue(StairBlock.SHAPE, shape);
    }

    /** A hip roof with lifted corners. half sizes include the eaves. flat is where it stops. */
    void roof(int cx, int y, int cz, int hx, int hz, int rows) {
        for (int i = 0; i < rows; i++) {
            int x = hx - i, z = hz - i, h = y + i;
            if (x < 0 || z < 0) break;
            for (int k = -x + 1; k < x; k++) {
                set(cx + k, h, cz - z, stair(theme.stairs, Direction.SOUTH, false, StairsShape.STRAIGHT));
                set(cx + k, h, cz + z, stair(theme.stairs, Direction.NORTH, false, StairsShape.STRAIGHT));
            }
            for (int k = -z + 1; k < z; k++) {
                set(cx - x, h, cz + k, stair(theme.stairs, Direction.EAST, false, StairsShape.STRAIGHT));
                set(cx + x, h, cz + k, stair(theme.stairs, Direction.WEST, false, StairsShape.STRAIGHT));
            }
            set(cx - x, h, cz - z, stair(theme.stairs, Direction.SOUTH, false, StairsShape.OUTER_LEFT));
            set(cx + x, h, cz - z, stair(theme.stairs, Direction.WEST, false, StairsShape.OUTER_LEFT));
            set(cx + x, h, cz + z, stair(theme.stairs, Direction.NORTH, false, StairsShape.OUTER_LEFT));
            set(cx - x, h, cz + z, stair(theme.stairs, Direction.EAST, false, StairsShape.OUTER_LEFT));
            if (i > 0 && x > 0 && z > 0) for (int a = -x; a <= x; a++) for (int b = -z; b <= z; b++)
                if (Math.abs(a) < x && Math.abs(b) < z && (Math.abs(a) >= x - 1 || Math.abs(b) >= z - 1) && free(cx + a, h, cz + b)) set(cx + a, h, cz + b, theme.beam);
        }
        // The corners of the eaves rise like blades.
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) {
            set(cx + sx * hx, y, cz + sz * hz, theme.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE));
            set(cx + sx * (hx + 1), y + 1, cz + sz * (hz + 1), theme.slab.defaultBlockState());
            set(cx + sx * hx, y + 1, cz + sz * hz, theme.slab.defaultBlockState());
            set(cx + sx * hx, y - 1, cz + sz * hz, theme.lamp.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    void torii(int x, int z, Block log, Block plank, Block slab) {
        for (int s = -1; s <= 1; s += 2) {
            fill(x + s * 5, 0, z, x + s * 5, 9, z, log);
            fill(x + s * 5 - 1, 0, z - 1, x + s * 5 + 1, 0, z + 1, Blocks.POLISHED_DEEPSLATE);
        }
        beam(x - 6, 7, z, x + 6, z, log);
        beam(x - 7, 10, z, x + 7, z, log);
        for (int k = -8; k <= 8; k++) {
            int lift = Math.abs(k) >= 7 ? 1 : 0;
            set(x + k, 11 + lift, z, plank);
            for (int d = -1; d <= 1; d++) set(x + k, (d == 0 ? 12 : 11) + lift, z + d, slab.defaultBlockState());
        }
        fill(x, 8, z, x, 9, z, plank);
    }

    void stoneLamp(int x, int z) {
        set(x, 0, z, Blocks.POLISHED_ANDESITE);
        set(x, 1, z, Blocks.ANDESITE_WALL);
        set(x, 2, z, Blocks.CHISELED_STONE_BRICKS);
        set(x, 3, z, theme.lamp);
        set(x, 2, z, Blocks.POLISHED_ANDESITE);
        set(x, 4, z, Blocks.STONE_BRICK_SLAB);
    }

    // ------------------------------------------------------------------ the plan that all share

    static boolean inside(int x, int z) {
        if (x < WEST || x > EAST || z < NORTH || z > SOUTH) return false;
        int cx = Math.max(0, Math.max(x - (EAST - 9), WEST + 9 - x)), cz = Math.max(0, Math.max(z - (SOUTH - 9), NORTH + 9 - z));
        return cx + cz <= 11;
    }

    private void plateau() {
        for (int x = WEST; x <= EAST; x++) for (int z = NORTH; z <= SOUTH; z++) {
            if (!inside(x, z)) continue;
            boolean edge = !inside(x + 1, z) || !inside(x - 1, z) || !inside(x, z + 1) || !inside(x, z - 1);
            double d = Math.sqrt(x * x + z * z);
            Block top = edge ? theme.base : d < ARENA + 4.2 || Math.abs(x) <= 3 && z > 0 || Math.abs(x) <= 4 && z < 0
                    ? r.nextInt(5) == 0 ? theme.pathWorn : theme.path : theme.ground;
            set(x, -1, z, top);
            set(x, -2, z, r.nextInt(4) == 0 ? theme.baseWorn : theme.base);
            set(x, -3, z, theme.base);
            if (edge && Math.abs(x) > 3) {
                set(x, 0, z, (x + z & 7) == 0 ? theme.base : theme.fence);
                if ((x + z & 7) == 0) { set(x, 1, z, theme.fence); }
            }
        }
    }

    private void arena() {
        for (int x = -ARENA - 2; x <= ARENA + 2; x++) for (int z = -ARENA - 2; z <= ARENA + 2; z++) {
            double d = Math.sqrt(x * x + z * z);
            if (d > ARENA + 1.5) continue;
            if (d > ARENA + .4) {
                double a = Math.atan2(z, x);
                Direction.Axis axis = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? Direction.Axis.Z : Direction.Axis.X;
                set(x, -1, z, theme.rim.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
            } else set(x, -1, z, theme.arena(r, x, z, d, Math.atan2(z, x)));
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.TAU * (i + .5) / 12;
            int x = (int) Math.round(Math.cos(a) * (ARENA + 3)), z = (int) Math.round(Math.sin(a) * (ARENA + 3));
            theme.light(this, x, z);
        }
    }

    /** Two storeys behind the master, open to the arena. */
    private void hall() {
        int z1 = -42, z2 = -29;
        fill(-13, -1, z1, 13, 0, z2, theme.base);
        fill(-12, 0, z1 + 1, 12, 0, z2 - 1, theme.mat);
        for (int x = -4; x <= 4; x++) set(x, 0, z2 + 1, stair(theme.steps, Direction.NORTH, false, StairsShape.STRAIGHT));
        for (int x : new int[]{-12, -6, 6, 12}) for (int z : new int[]{z1 + 1, -36, z2 - 1}) if (z != -36 || Math.abs(x) == 12) post(x, z, 1, 6, theme.pillar);
        // Three walls, with light coming through paper windows.
        for (int x = -11; x <= 11; x++) for (int y = 1; y <= 5; y++) set(x, y, z1 + 1, Math.abs(x) % 6 == 0 ? theme.pillar : y == 1 ? theme.trim : y < 5 && Math.abs(x) % 6 != 1 && Math.abs(x) % 6 != 5
                ? Blocks.WHITE_STAINED_GLASS : theme.wall);
        for (int s = -1; s <= 1; s += 2) for (int z = z1 + 2; z <= z2 - 2; z++) for (int y = 1; y <= 5; y++)
            if (z != -36) set(s * 12, y, z, y == 1 ? theme.trim : y < 5 && Math.abs(z) % 3 != 0 ? Blocks.WHITE_STAINED_GLASS : theme.wall);
        for (int z : new int[]{z1 + 1, -36, z2 - 1}) beam(-13, 6, z, 13, z, theme.pillar);
        for (int x : new int[]{-12, -6, 6, 12}) beam(x, 6, z1, x, z2, theme.pillar);
        fill(-12, 7, z1 + 1, 12, 7, z2 - 1, theme.beam);
        roof(0, 7, -36, 16, 10, 5);
        fill(-10, 11, -41, 10, 11, -31, theme.beam);
        // The upper storey is small and bright.
        for (int x = -7; x <= 7; x++) for (int z = -39; z <= -33; z++) if (Math.abs(x) == 7 || z == -39 || z == -33) {
            boolean corner = Math.abs(x) == 7 && (z == -39 || z == -33) || z != -39 + 3 && Math.abs(x) % 4 == 3 && (z == -39 || z == -33);
            for (int y = 12; y <= 15; y++) set(x, y, z, corner ? theme.pillar : y == 12 || y == 15 ? theme.trim : Blocks.WHITE_STAINED_GLASS);
        }
        fill(-6, 13, -38, 6, 13, -34, Blocks.AIR);
        for (int x = -5; x <= 5; x += 5) set(x, 13, -36, Blocks.SHROOMLIGHT);
        fill(-7, 16, -39, 7, 16, -33, theme.beam);
        roof(0, 16, -36, 11, 7, 8);
        beam(-5, 24, -36, 5, -36, theme.ridge);
        set(-6, 24, -36, stair(theme.stairs, Direction.EAST, false, StairsShape.STRAIGHT));
        set(6, 24, -36, stair(theme.stairs, Direction.WEST, false, StairsShape.STRAIGHT));
        set(-5, 25, -36, theme.slab.defaultBlockState());
        set(5, 25, -36, theme.slab.defaultBlockState());
        for (int x = -9; x <= 9; x += 6) set(x, 5, -35, theme.lamp.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int x = -9; x <= 9; x += 6) set(x, 6, -35, theme.pillar);
        for (int s = -1; s <= 1; s += 2) { set(s * 4, 1, z1 + 2, Blocks.BOOKSHELF); set(s * 5, 1, z1 + 2, Blocks.BARREL); set(s * 9, 1, z1 + 2, Blocks.FLOWERING_AZALEA); }
    }

    /** The place from which the master sees the sand. */
    private void seat() {
        fill(-2, -1, -22, 2, -1, -20, theme.cloth);
        for (int s = -1; s <= 1; s += 2) { post(s * 4, -22, 0, 3, theme.pillar); set(s * 4, 4, -22, theme.lamp); }
    }

    private static final int YARD_W = 25, YARD_E = 33, YARD_N = -13, YARD_S = 13;

    /** Five dummies in a row, east of the sand. */
    private void yard() {
        fill(YARD_W, -1, YARD_N, YARD_E, -1, YARD_S, theme.mat);
        for (int i = 0; i < 5; i++) {
            int z = -10 + i * 5;
            dummies.add(new BlockPos(30, 0, z));
            fill(29, -1, z - 1, 31, -1, z + 1, theme.trim);
        }
    }

    private void shed() {
        int x1 = YARD_W, x2 = YARD_E, z1 = YARD_N, z2 = YARD_S;
        for (int z = z1; z <= z2; z += 13) for (int x : new int[]{x1, x2}) post(x, z, 0, 5, theme.pillar);
        for (int x : new int[]{x1, x2}) beam(x, 5, z1 - 1, x, z2 + 1, theme.pillar);
        for (int z = z1; z <= z2; z += 13) beam(x1, 5, z, x2, z, theme.pillar);
        for (int i = 0; i < 5; i++) for (int z = z1 - 2; z <= z2 + 2; z++) {
            set(x1 - 1 + i, 6 + i, z, stair(theme.stairs, Direction.EAST, false, StairsShape.STRAIGHT));
            set(x2 + 1 - i, 6 + i, z, stair(theme.stairs, Direction.WEST, false, StairsShape.STRAIGHT));
        }
        for (int z = z1 - 2; z <= z2 + 2; z++) set(29, 11, z, theme.slab.defaultBlockState());
        for (int z = z1 - 2; z <= z2 + 2; z++) set(29, 10, z, theme.roof);
        for (int i = 0; i < 5; i++) {
            int z = -10 + i * 5;
            set(27, 4, z, theme.lamp.defaultBlockState().setValue(LanternBlock.HANGING, true));
            set(27, 5, z, theme.pillar);
        }
        for (int z = z1 + 1; z < z2; z++) if (z % 13 != 0) set(x2, 0, z, z % 4 == 0 ? Blocks.BARREL : theme.fence);
        for (int z = -12; z <= 12; z++) if (Math.abs(z) > 2 && Math.abs(z) < 12 && z % 3 != 0) set(x2, 1, z, Blocks.AIR);
    }

    private void lights() {
        // Nobody should lose a fight to the night.
        for (int x = WEST + 4; x <= EAST - 4; x += 6) for (int z = NORTH + 4; z <= SOUTH - 4; z += 6)
            if (inside(x, z) && free(x, 5, z)) set(x, 5, z, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11));
    }

    /** Nobody tells a block of a generated place who its neighbours are. */
    private void connect() {
        for (var e : List.copyOf(blocks.entrySet())) {
            BlockState s = e.getValue();
            BlockPos p = BlockPos.of(e.getKey());
            if (s.getBlock() instanceof FenceBlock || s.getBlock() instanceof IronBarsBlock) {
                for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), meets(p.relative(d), s.getBlock()));
                e.setValue(s);
                blocks.put(p.asLong(), s);
            }
        }
    }

    private boolean meets(BlockPos p, Block me) {
        BlockState s = get(p.getX(), p.getY(), p.getZ());
        return s.getBlock().getClass() == me.getClass() || !s.isAir() && s.canOcclude() && s.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    // ------------------------------------------------------------------ into the world

    void write(LevelAccessor w, BlockPos o, BoundingBox box) {
        var p = new BlockPos.MutableBlockPos();
        int x1 = Math.max(o.getX() + WEST - 2, box.minX()), x2 = Math.min(o.getX() + EAST + 2, box.maxX()),
                z1 = Math.max(o.getZ() + NORTH - 2, box.minZ()), z2 = Math.min(o.getZ() + SOUTH + 2 + DEEP, box.maxZ());
        int flags = w instanceof WorldGenLevel && !(w instanceof net.minecraft.server.level.ServerLevel) ? 2 : 2 | 16;
        for (int wx = x1; wx <= x2; wx++) for (int wz = z1; wz <= z2; wz++) {
            int x = wx - o.getX(), z = wz - o.getZ();
            if (inside(x, z)) {
                for (int y = HIGH; y >= 0; y--) {
                    p.set(wx, o.getY() + y, wz);
                    if (!w.getBlockState(p).isAir() && !blocks.containsKey(key(x, y, z))) w.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
                }
                down(w, p, wx, o.getY() - 4, wz, theme.base.defaultBlockState(), flags);
            } else if (z > SOUTH && Math.abs(x) <= 3) {
                // Steps from the gate to wherever the ground is.
                int k = z - SOUTH - 1, y = o.getY() - 1 - k;
                if (k < STEPS && !met(w, p, wx, wz, o, k)) {
                    for (int a = 1; a <= 5; a++) { p.set(wx, y + a, wz); w.setBlock(p, Blocks.AIR.defaultBlockState(), flags); }
                    p.set(wx, y, wz);
                    w.setBlock(p, stair(theme.steps, Direction.NORTH, false, StairsShape.STRAIGHT), flags);
                    down(w, p, wx, y - 1, wz, theme.base.defaultBlockState(), flags);
                } else if (k < 7) for (int a = 0; a < 5; a++) {
                    // A slope before the gate gets a level way through.
                    p.set(wx, o.getY() + a, wz);
                    if (w.getBlockState(p).blocksMotion()) w.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
                }
            }
        }
        for (var e : blocks.entrySet()) {
            BlockPos at = BlockPos.of(e.getKey()).offset(o);
            if (box.isInside(at)) w.setBlock(at, e.getValue(), flags);
        }
    }

    /** Whether the ground came up to the steps here or nearer to the gate. Then there is nothing more to build. */
    private boolean met(LevelAccessor w, BlockPos.MutableBlockPos p, int x, int z, BlockPos o, int k) {
        for (int j = k; j >= 0; j--) {
            p.set(x, o.getY() - 1 - j, z - (k - j));
            BlockState s = w.getBlockState(p);
            if (s.blocksMotion() && !s.is(theme.steps)) return true;
        }
        return false;
    }

    private static void down(LevelAccessor w, BlockPos.MutableBlockPos p, int x, int y, int z, BlockState with, int flags) {
        for (int i = 0; i < DEEP && y - i > w.getMinBuildHeight(); i++) {
            p.set(x, y - i, z);
            BlockState s = w.getBlockState(p);
            if (s.blocksMotion() && !s.is(net.minecraft.tags.BlockTags.LEAVES) && !s.is(net.minecraft.tags.BlockTags.LOGS)) return;
            w.setBlock(p, with, flags);
        }
    }

    /** A tree of the next chunk may grow over the fence after the dojo was made. Cuts it once. False while a chunk is missing. */
    static boolean sweep(net.minecraft.server.level.ServerLevel w, BlockPos o) {
        if (!w.hasChunksAt(o.offset(WEST - 16, 0, NORTH - 16), o.offset(EAST + 16, 0, SOUTH + 16))) return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = WEST; x <= EAST; x++) for (int z = NORTH; z <= SOUTH; z++) if (inside(x, z)) for (int y = 0; y < HIGH; y++) {
            p.set(o.getX() + x, o.getY() + y, o.getZ() + z);
            BlockState s = w.getBlockState(p);
            boolean wild = s.hasProperty(net.minecraft.world.level.block.LeavesBlock.PERSISTENT) && !s.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT);
            boolean trunk = x * x + z * z < 17 * 17 && (s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM) || s.is(Blocks.VINE) || s.is(Blocks.COCOA));
            // Boulders and the like: over the sand a dojo has nothing that stops a step.
            boolean solid = y < 6 && x * x + z * z < 17 * 17 && !s.getCollisionShape(w, p).isEmpty();
            if (wild || trunk || solid) w.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        return true;
    }

    /** People and dummies. box limits it to one chunk while the world is made. */
    void inhabit(net.minecraft.world.level.ServerLevelAccessor w, StyleId style, BlockPos o, BoundingBox box) {
        BlockPos at = o.offset(MASTER);
        if (box.isInside(at)) {
            StyleMaster m = MasterContent.MASTER.get().create(w.getLevel());
            if (m != null) {
                m.teach(style);
                m.settle(Vec3.atBottomCenterOf(at), 0, o);
                w.addFreshEntity(m);
            }
        }
        for (BlockPos d : dummies) {
            at = o.offset(d);
            if (!box.isInside(at)) continue;
            TrainingDummy t = MasterContent.DUMMY.get().create(w.getLevel());
            if (t == null) continue;
            t.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 90, 0);
            t.setYBodyRot(90);
            t.setYHeadRot(90);
            t.belongs();
            w.addFreshEntity(t);
        }
    }

    static BoundingBox box(BlockPos o) {
        return new BoundingBox(o.getX() + WEST - 2, o.getY() - 1, o.getZ() + NORTH - 2, o.getX() + EAST + 2, o.getY() + HIGH, o.getZ() + SOUTH + 2 + DEEP);
    }

    /** Builds one at once. */
    static void place(net.minecraft.server.level.ServerLevel w, StyleId style, BlockPos o) {
        Dojo d = of(style, w.getSeed() ^ o.asLong());
        BoundingBox all = box(o);
        all = new BoundingBox(all.minX(), w.getMinBuildHeight(), all.minZ(), all.maxX(), w.getMaxBuildHeight(), all.maxZ());
        for (int x = all.minX() >> 4; x <= all.maxX() >> 4; x++) for (int z = all.minZ() >> 4; z <= all.maxZ() >> 4; z++) w.getChunk(x, z);
        d.write(w, o, all);
        d.inhabit(w, style, o, all);
        DojoBook.of(w).add(style, o);
    }
}
