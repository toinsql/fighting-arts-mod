package fightingarts;

import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * O corte da skill 7 no mundo. Ele abre em leque dos olhos ate SaqueConfig.far(), apaga uma folha de blocos, procura o que ficou
 * solto dos dois lados e derruba. Tudo e espalhado pelos ticks: cinco blocos de avanco por tick no corte, um tempo curto por
 * tick na busca do que se soltou e um punhado de blocos por tick no entulho.
 */
public final class SaqueCut {
    /** O que o corte nao atravessa, alem do que nao quebra. */
    private static final TagKey<Block> UNCUTTABLE = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "uncuttable"));
    /** Quanto a frente do corte anda por tick. */
    public static final int SPEED = 5;
    private static final double NEAR = 2.2;
    private static final int MOST = 7000, VISITS = 90000, PIECES = 14, RUBBLE_PER_TICK = 170;
    private static final long NANOS = 7_000_000;
    private static final List<SaqueCut> RUNNING = new ArrayList<>();
    private static final List<Falling> FALLING = new ArrayList<>();
    private static ServerPlayer checkingPlayer;
    private static BlockPos checkingPosition;
    private static int nextPiece;

    private final ServerLevel level;
    private final ServerPlayer player;
    final Vec3 eye, a, b, n;
    final double far;
    private final int click;
    private final Fan world;
    private final List<Hull> hulls = new ArrayList<>();
    private int age;
    private Search search;

    private record Hull(SaqueShips.Ship ship, Fan fan) {}

    static boolean cutting(ServerPlayer p, BlockPos pos) { return p == checkingPlayer && pos.equals(checkingPosition); }

    static Vec3 normal(Vec3 a, Vec3 b) {
        Vec3 n = a.cross(b);
        n = n.lengthSqr() < 1e-9 ? new Vec3(0, 1, 0) : n.normalize();
        return n.y < 0 || Math.abs(n.y) < 1e-6 && n.x < 0 ? n.scale(-1) : n;
    }

    private SaqueCut(ServerPlayer p, Vec3 eye, Vec3 a, Vec3 b, double far, int click) {
        level = p.serverLevel();
        player = p;
        this.eye = eye;
        this.a = a;
        this.b = b;
        this.far = far;
        this.click = click;
        n = normal(a, b);
        world = new Fan(level, eye, a, b, far, false);
        Vec3 left = eye.add(a.scale(far)), right = eye.add(b.scale(far)), front = eye.add(a.add(b).normalize().scale(far));
        for (var ship : SaqueShips.touching(level, new AABB(eye, left).minmax(new AABB(eye, right)).minmax(new AABB(eye, front)))) {
            Vec3 from = ship.in().apply(eye);
            var fan = new Fan(level, from, ship.in().apply(eye.add(a)).subtract(from), ship.in().apply(eye.add(b)).subtract(from), far, true);
            fan.at.keySet().removeIf((long at) -> !SaqueShips.owns(level, ship, BlockPos.of(at)));
            if (!fan.at.isEmpty()) hulls.add(new Hull(ship, fan));
        }
    }

    /** @param click ticks ate a espada fechar. E nessa hora que as pecas soltas caem. */
    static SaqueCut begin(ServerPlayer p, Vec3 eye, Vec3 a, Vec3 b, int click) {
        var cut = new SaqueCut(p, eye, a, b, SaqueConfig.far(), click);
        if (SaqueConfig.cuts() && p.mayBuild() && !MatterDomain.isArena(cut.level)) RUNNING.add(cut);
        else {
            cut.world.at.clear();
            cut.hulls.clear();
        }
        return cut;
    }

    /** Lugares em que ele entrou em alguma coisa, para o cliente desenhar a queimadura e as faiscas. */
    Vec3[] scars() {
        var all = new ArrayList<Vec3>();
        int every = Math.max(1, world.at.size() / 90), i = 0;
        for (long at : world.at.keySet()) if (i++ % every == 0) all.add(BlockPos.of(at).getCenter());
        for (var hull : hulls) {
            int step = Math.max(1, hull.fan.at.size() / 40), j = 0;
            for (long at : hull.fan.at.keySet()) if (j++ % step == 0) all.add(hull.ship.out().apply(BlockPos.of(at).getCenter()));
        }
        return all.toArray(Vec3[]::new);
    }

    /** Se este corpo esta no caminho entre duas distancias. */
    boolean meets(AABB body, double from, double to) {
        Vec3 c = body.getCenter().subtract(eye);
        double thick = .35 + (Math.abs(n.x) * body.getXsize() + Math.abs(n.y) * body.getYsize() + Math.abs(n.z) * body.getZsize()) / 2;
        if (Math.abs(c.dot(n)) > thick) return false;
        Vec3 flat = c.subtract(n.scale(c.dot(n)));
        double way = flat.length(), wide = Math.max(body.getXsize(), body.getZsize()) / 2 + .3;
        if (way < from - wide || way > to + wide) return false;
        if (way < wide + .5) return true;
        // Dentro do leque, ou perto da borda dele.
        Vec3 middle = a.add(b).normalize();
        double half = Math.acos(Mth.clamp(a.normalize().dot(b.normalize()), -1, 1)) / 2;
        double off = Math.acos(Mth.clamp(flat.scale(1 / way).dot(middle), -1, 1));
        return off <= half + Math.asin(Math.min(1, wide / way));
    }

    // ================================================================ a folha de blocos

    /** Todo bloco que o plano toca, dentro do leque, com o tick em que a frente chega nele. */
    private static final class Fan {
        final Long2IntLinkedOpenHashMap at = new Long2IntLinkedOpenHashMap();

        Fan(ServerLevel level, Vec3 eye, Vec3 a, Vec3 b, double far, boolean ship) {
            Vec3 x = a.normalize(), y = b.normalize(), n = normal(x, y);
            double open = Math.acos(Mth.clamp(x.dot(y), -1, 1)), half = (Math.abs(n.x) + Math.abs(n.y) + Math.abs(n.z)) / 2;
            int rays = Mth.clamp((int) Math.ceil(open * far / .42), 8, 160), depth = SaqueConfig.depth();
            var pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i <= rays; i++) {
                double k = (double) i / rays, s0 = Math.sin((1 - k) * open), s1 = Math.sin(k * open);
                Vec3 d = x.scale(s0).add(y.scale(s1)).normalize();
                int solid = 0;
                long last = Long.MIN_VALUE;
                for (double s = NEAR; s <= far; s += .42) {
                    Vec3 p = eye.add(d.scale(s));
                    pos.set(p.x, p.y, p.z);
                    if (level.isOutsideBuildHeight(pos)) break;
                    if (!level.hasChunkAt(pos)) {
                        // O terreno de um navio so existe em volta dele, e o corte comeca de fora.
                        if (ship) continue;
                        break;
                    }
                    if (pos.asLong() != last) {
                        last = pos.asLong();
                        BlockState state = level.getBlockState(pos);
                        if (!ship && stops(level, pos, state)) break;
                        solid = state.isAir() || !state.blocksMotion() || state.is(BlockTags.LEAVES) ? Math.max(0, solid - 1) : solid + 1;
                        if (solid > depth) break;
                    }
                    int tick = (int) (s / SPEED), cx = pos.getX(), cy = pos.getY(), cz = pos.getZ();
                    for (int j = -1; j < 6; j++) {
                        if (j < 0) pos.set(cx, cy, cz);
                        else {
                            Direction side = Direction.from3DDataValue(j);
                            pos.set(cx + side.getStepX(), cy + side.getStepY(), cz + side.getStepZ());
                        }
                        long key = pos.asLong();
                        if (at.containsKey(key)) continue;
                        double off = n.x * (pos.getX() + .5 - eye.x) + n.y * (pos.getY() + .5 - eye.y) + n.z * (pos.getZ() + .5 - eye.z);
                        if (Math.abs(off) > half + 1e-6 || !level.hasChunkAt(pos)) continue;
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir() || state.getBlock() instanceof LiquidBlock || stops(level, pos, state) || ship && !SaqueShips.mendable(state)) continue;
                        if (at.size() < MOST) at.put(key, tick);
                    }
                    pos.set(cx, cy, cz);
                }
            }
        }

        LongArrayList due(int tick) {
            var out = new LongArrayList();
            for (var e : at.long2IntEntrySet()) if (e.getIntValue() == tick) out.add(e.getLongKey());
            return out;
        }
    }

    private static boolean stops(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && !(state.getBlock() instanceof LiquidBlock)
                && (state.getDestroySpeed(level, pos) < 0 || state.getBlock().getExplosionResistance() >= 1200 || state.is(UNCUTTABLE));
    }

    /** Se o jogador podia quebrar este bloco com a mao, aos olhos do jogo e dos mods de protecao. */
    private boolean allowed(BlockPos pos, BlockState state) {
        if (player.isRemoved() || !player.mayBuild() || !level.mayInteract(player, pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        checkingPlayer = player;
        checkingPosition = pos;
        try {
            return !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled();
        } finally {
            checkingPlayer = null;
            checkingPosition = null;
        }
    }

    private boolean erase(BlockPos pos, int flags) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || !allowed(pos, state)) return false;
        // Um bau cortado derrama o que tinha dentro.
        if (state.hasBlockEntity()) return level.destroyBlock(pos, true, player);
        return level.setBlock(pos, state.getFluidState().createLegacyBlock(), flags);
    }

    // ================================================================ o tempo

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        RUNNING.removeIf(cut -> cut.level.getServer() != event.getServer() || cut.step());
        if (FALLING.isEmpty()) return;
        FALLING.removeIf(piece -> piece.level.getServer() != event.getServer() || piece.step());
    }

    /** Ninguem perde uma casa porque o servidor fechou no meio da queda. */
    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        RUNNING.clear();
        for (var piece : FALLING) piece.settle(Integer.MAX_VALUE);
        FALLING.clear();
    }

    static boolean busy() { return !RUNNING.isEmpty() || !FALLING.isEmpty(); }

    private boolean step() {
        int tick = age++;
        int last = (int) (far / SPEED) + 1;
        if (tick <= last) {
            world.due(tick).forEach((long at) -> {
                if (!erase(BlockPos.of(at), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS)) world.at.remove(at);
            });
            for (var hull : hulls) {
                if (tick == 0) keepWhole(hull);
                var due = new ArrayList<BlockPos>();
                hull.fan.due(tick).forEach((long at) -> due.add(BlockPos.of(at)));
                for (BlockPos pos : SaqueShips.warn(player, due)) if (SaqueShips.mendable(level.getBlockState(pos))) erase(pos, Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
            return false;
        }
        if (search == null) search = new Search();
        long until = System.nanoTime() + NANOS;
        return search.run(until);
    }

    // ================================================================ o que ficou solto

    private static final int[][] AROUND = new int[26][];
    static {
        int i = 0;
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) if (x != 0 || y != 0 || z != 0) AROUND[i++] = new int[]{x, y, z};
    }

    private static boolean loose(BlockState s) { return s.isAir() || s.getBlock() instanceof LiquidBlock; }

    /** Procura, a partir de cada bloco encostado no corte, se ele ainda esta preso em alguma coisa grande. */
    private final class Search {
        final Iterator<Long> seeds;
        final LongOpenHashSet held = new LongOpenHashSet();
        LongOpenHashSet body;
        LongArrayFIFOQueue open;
        int visits, found;

        Search() {
            var near = new LongOpenHashSet();
            world.at.keySet().forEach((long at) -> {
                for (Direction side : Direction.values()) {
                    long next = BlockPos.offset(at, side);
                    if (!world.at.containsKey(next)) near.add(next);
                }
            });
            seeds = new ArrayList<>(near).iterator();
        }

        /** @return se acabou */
        boolean run(long until) {
            int largest = SaqueConfig.piece();
            if (largest <= 0) return true;
            var pos = new BlockPos.MutableBlockPos();
            while (true) {
                if (body == null) {
                    if (!seeds.hasNext() || visits > VISITS || found >= PIECES) return true;
                    long seed = seeds.next();
                    if (held.contains(seed) || loose(level.getBlockState(pos.set(seed)))) continue;
                    body = new LongOpenHashSet();
                    open = new LongArrayFIFOQueue();
                    body.add(seed);
                    open.enqueue(seed);
                }
                boolean stuck = false;
                while (!open.isEmpty() && !stuck) {
                    if ((++visits & 31) == 0 && System.nanoTime() > until) return false;
                    long at = open.dequeueLong();
                    int x = BlockPos.getX(at), y = BlockPos.getY(at), z = BlockPos.getZ(at);
                    for (int[] step : AROUND) {
                        pos.set(x + step[0], y + step[1], z + step[2]);
                        long next = pos.asLong();
                        if (body.contains(next)) continue;
                        if (held.contains(next) || !level.hasChunkAt(pos)) { stuck = true; break; }
                        BlockState state = level.getBlockState(pos);
                        if (loose(state)) continue;
                        if (body.size() >= largest || stops(level, pos, state)) { stuck = true; break; }
                        body.add(next);
                        open.enqueue(next);
                    }
                }
                if (stuck) held.addAll(body);
                else if (drop(body)) found++;
                body = null;
            }
        }
    }

    /** Tira o pedaco do mundo e manda ele cair. */
    private boolean drop(LongOpenHashSet body) {
        var blocks = new ArrayList<BlockPos>(body.size());
        var states = new ArrayList<BlockState>(body.size());
        boolean solid = false;
        for (long at : body) {
            BlockPos pos = BlockPos.of(at);
            BlockState state = level.getBlockState(pos);
            if (!allowed(pos, state)) return false;
            blocks.add(pos);
            states.add(state);
            solid |= state.blocksMotion();
        }
        if (!solid || blocks.size() < 3) {
            for (BlockPos pos : blocks) level.destroyBlock(pos, true, player);
            return false;
        }
        for (int i = blocks.size() - 1; i >= 0; i--) if (states.get(i).hasBlockEntity()) {
            level.destroyBlock(blocks.get(i), true, player);
            blocks.remove(i);
            states.remove(i);
        }
        if (blocks.isEmpty()) return false;
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        Vec3 sum = Vec3.ZERO;
        for (BlockPos p : blocks) {
            x0 = Math.min(x0, p.getX()); y0 = Math.min(y0, p.getY()); z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX()); y1 = Math.max(y1, p.getY()); z1 = Math.max(z1, p.getZ());
            sum = sum.add(p.getX() + .5, p.getY() + .5, p.getZ() + .5);
        }
        BlockPos origin = new BlockPos((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
        if (x1 - x0 > 250 || y1 - y0 > 250 || z1 - z0 > 250) return false;
        // Sem avisar os vizinhos: a peca inteira sai de uma vez e nada nela pode se soltar antes.
        for (BlockPos p : blocks) level.setBlock(p, level.getBlockState(p).getFluidState().createLegacyBlock(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        var fall = plan(blocks, sum.scale(1.0 / blocks.size()), new AABB(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1));
        int[] at = new int[blocks.size()], ids = new int[blocks.size()];
        for (int i = 0; i < at.length; i++) {
            BlockPos p = blocks.get(i).subtract(origin);
            at[i] = Saque.Piece.pack(p.getX(), p.getY(), p.getZ());
            ids[i] = Block.getId(states.get(i));
        }
        var packet = new Saque.Piece(++nextPiece, origin, at, ids, fall);
        PacketDistributor.sendToPlayersNear(level, null, origin.getX(), origin.getY(), origin.getZ(), 160, packet);
        FALLING.add(new Falling(level, player, blocks, states, fall));
        return true;
    }

    private SaqueFall plan(List<BlockPos> blocks, Vec3 middle, AABB box) {
        var random = level.random;
        boolean above = middle.subtract(eye).dot(n) >= 0;
        double steep = Math.sqrt(Math.max(0, 1 - n.y * n.y)), wide = Math.max(1, Math.min(box.getXsize(), box.getZsize())), high = box.getYsize();
        Vec3 away = a.add(b).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : away.normalize();
        Vec3 down = steep < .02 ? Vec3.ZERO : new Vec3(n.x, 0, n.z).normalize().scale(above ? steep * 1.5 : 0);
        Vec3 way = down.add(away.scale(above ? .6 : .25)).add((random.nextDouble() - .5) * .3, 0, (random.nextDouble() - .5) * .3).normalize();
        double far = above ? Math.min(8, .9 + steep * 3.2 + wide * .32) : .6;
        // O que e alto e fino tomba inteiro. O que e largo e baixo so inclina.
        double turn = above ? Mth.clamp(high / wide * .55 * (.85 + random.nextDouble() * .3), .30, 1.45) : .15 + random.nextDouble() * .2;
        Vec3 pivot = new Vec3(middle.x, box.minY, middle.z).add(way.scale(Math.min(wide * .30, 2.5)));
        Vec3 lift = n.scale(above ? .45 : -.05);
        int free = Math.max(6, click - age + 1);
        double drop = 0;
        Vec3 slide = way.scale(far);
        for (int tries = 0; tries < 5; tries++) {
            drop = gap(blocks, new SaqueFall(0, pivot, lift, slide, 1, 1, 0, turn));
            if (drop > -.2) break;
            // Tombaria para dentro do chao: tomba menos.
            turn *= .6;
            slide = slide.scale(.7);
        }
        int land = Mth.clamp((int) Math.round(Math.sqrt(2 * Math.max(.6, drop) / .05)), 11, 52);
        return new SaqueFall(level.getGameTime(), pivot, lift, slide, free, land, drop, turn);
    }

    /** Quanto o pedaco, ja tombado, ainda pode descer ate encostar em alguma coisa. */
    private double gap(List<BlockPos> blocks, SaqueFall fall) {
        var lowest = new HashMap<Long, Double>();
        int every = Math.max(1, blocks.size() / 900);
        for (int i = 0; i < blocks.size(); i += every) {
            Vec3 p = fall.move(blocks.get(i).getCenter(), 9);
            lowest.merge(ChunkPos.asLong(Mth.floor(p.x), Mth.floor(p.z)), p.y - .5, Math::min);
        }
        double least = 48;
        var pos = new BlockPos.MutableBlockPos();
        for (var e : lowest.entrySet()) {
            int x = ChunkPos.getX(e.getKey()), z = ChunkPos.getZ(e.getKey()), top = Mth.floor(e.getValue());
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            int y = top;
            while (y > top - least - 1 && y > level.getMinBuildHeight() && !level.getBlockState(pos.set(x, y, z)).blocksMotion()) y--;
            least = Math.min(least, e.getValue() - (y + 1));
        }
        return least;
    }

    // ================================================================ a queda e o entulho

    private static final class Falling {
        final ServerLevel level;
        final ServerPlayer player;
        final List<BlockPos> blocks;
        final List<BlockState> states;
        final SaqueFall fall;
        private ArrayDeque<Integer> left;
        private boolean landed;
        private int spilled;

        Falling(ServerLevel level, ServerPlayer player, List<BlockPos> blocks, List<BlockState> states, SaqueFall fall) {
            this.level = level;
            this.player = player;
            this.blocks = blocks;
            this.states = states;
            this.fall = fall;
        }

        private Vec3 last(int i) { return fall.move(blocks.get(i).getCenter(), fall.end()); }

        boolean step() {
            long t = level.getGameTime() - fall.start();
            if (t < fall.end()) {
                if (t == fall.free()) level.playSound(null, BlockPos.containing(fall.pivot()), SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 3, .5f);
                return false;
            }
            if (!landed) land();
            return settle(RUBBLE_PER_TICK);
        }

        private void land() {
            landed = true;
            // De baixo para cima, para o monte crescer do chao.
            left = new ArrayDeque<>(java.util.stream.IntStream.range(0, blocks.size()).boxed().sorted(Comparator.comparingDouble(i -> last(i).y)).toList());
            AABB box = null;
            for (int i = 0; i < blocks.size(); i += Math.max(1, blocks.size() / 300)) {
                Vec3 p = last(i);
                var one = new AABB(p, p).inflate(.8);
                box = box == null ? one : box.minmax(one);
            }
            Vec3 at = box.getCenter();
            double wide = Math.max(box.getXsize(), box.getZsize()) / 2, weight = Math.min(1, blocks.size() / 260.0);
            level.playSound(null, at.x, box.minY, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f + (float) weight * 2.2f, .75f - (float) weight * .25f);
            level.playSound(null, at.x, box.minY, at.z, SoundEvents.DEEPSLATE_TILES_BREAK, SoundSource.BLOCKS, 2 + (float) weight * 2, .5f);
            if (player.isRemoved() || player.level() != level) return;
            PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 128, new Saque.Fx(Saque.Effect.RUBBLE, player.getId(), level.getGameTime(), 34, true, (int) (weight * 100),
                    new Vec3(at.x, box.minY, at.z), new Vec3(wide, 0, 0)));
            SaqueSkills.crush(player, box, .8 + 3.2 * weight);
        }

        /** @return se acabou */
        boolean settle(int count) {
            if (left == null) land();
            var pos = new BlockPos.MutableBlockPos();
            for (; count > 0 && !left.isEmpty(); count--) {
                int i = left.poll();
                BlockState state = states.get(i);
                if (state.is(BlockTags.LEAVES) || !state.blocksMotion()) {
                    spill(state, last(i), .12);
                    continue;
                }
                Vec3 p = last(i).add((level.random.nextDouble() - .5) * .9, 0, (level.random.nextDouble() - .5) * .9);
                pos.set(p.x, p.y, p.z);
                if (!level.hasChunkAt(pos)) continue;
                int up = 0;
                while (!free(pos) && up++ < 14) pos.move(0, 1, 0);
                while (pos.getY() > level.getMinBuildHeight() + 1 && free(pos.move(0, -1, 0))) { }
                pos.move(0, 1, 0);
                if (!free(pos) || !put(pos.immutable(), state)) spill(state, p, 1);
            }
            return left.isEmpty();
        }

        private boolean free(BlockPos pos) {
            BlockState there = level.getBlockState(pos);
            return there.isAir() || there.canBeReplaced() && !there.hasBlockEntity();
        }

        private boolean put(BlockPos pos, BlockState state) {
            if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED))
                state = state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, false);
            if (player.isRemoved() || player.level() != level) return level.setBlock(pos, state, Block.UPDATE_ALL);
            return level.mayInteract(player, pos) && level.getWorldBorder().isWithinBounds(pos) && MatterTerrain.place(player, level, pos, state);
        }

        /** O que nao coube no monte vira item, sem encher o chao deles. */
        private void spill(BlockState state, Vec3 at, double chance) {
            if (level.random.nextDouble() >= chance || spilled > 96) return;
            var item = new net.minecraft.world.item.ItemStack(state.getBlock());
            if (item.isEmpty()) return;
            spilled++;
            var drop = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y + .3, at.z, item);
            drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
        }
    }

    // ================================================================ navios

    /**
     * Um navio partido em dois deixa de ser um navio, e metade dele nao poderia ser consertada. Entao o corte deixa inteiros os
     * poucos blocos que ainda ligam os lados.
     */
    private void keepWhole(Hull hull) {
        var cut = hull.fan.at;
        var group = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
        group.defaultReturnValue(-1);
        var roots = new ArrayList<Integer>();
        var pos = new BlockPos.MutableBlockPos();
        int budget = 60000;
        var seeds = new LongOpenHashSet();
        cut.keySet().forEach((long at) -> { for (Direction side : Direction.values()) seeds.add(BlockPos.offset(at, side)); });
        for (long seed : seeds) {
            if (cut.containsKey(seed) || group.containsKey(seed) || !level.hasChunkAt(pos.set(seed)) || loose(level.getBlockState(pos))) continue;
            int id = roots.size();
            roots.add(id);
            var open = new LongArrayFIFOQueue();
            open.enqueue(seed);
            group.put(seed, id);
            while (!open.isEmpty() && budget-- > 0) {
                long at = open.dequeueLong();
                for (Direction side : Direction.values()) {
                    long next = BlockPos.offset(at, side);
                    if (cut.containsKey(next) || group.containsKey(next) || !level.hasChunkAt(pos.set(next)) || loose(level.getBlockState(pos))) continue;
                    group.put(next, id);
                    open.enqueue(next);
                }
            }
            // Grande demais para contar: melhor nao arriscar o navio.
            if (budget <= 0) {
                cut.clear();
                return;
            }
        }
        // Um caminho de blocos cortados entre dois lados volta a ser navio: a busca anda pelo corte ate achar o outro lado.
        while (true) {
            int first = -1;
            boolean split = false;
            for (int id = 0; id < roots.size(); id++) {
                int root = root(roots, id);
                if (first < 0) first = root;
                split |= root != first;
            }
            if (!split || !bridge(cut, group, roots, first)) return;
        }
    }

    private static int root(List<Integer> roots, int id) {
        while (roots.get(id) != id) id = roots.get(id);
        return id;
    }

    private static boolean bridge(Long2IntLinkedOpenHashMap cut, it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap group, List<Integer> roots, int from) {
        var before = new it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap();
        var open = new LongArrayFIFOQueue();
        for (long at : cut.keySet()) for (Direction side : Direction.values()) {
            int id = group.get(BlockPos.offset(at, side));
            if (id < 0 || root(roots, id) != from || before.containsKey(at)) continue;
            before.put(at, at);
            open.enqueue(at);
        }
        while (!open.isEmpty()) {
            long at = open.dequeueLong();
            for (Direction side : Direction.values()) {
                long next = BlockPos.offset(at, side);
                int id = group.get(next);
                if (id >= 0 && root(roots, id) != from) {
                    roots.set(root(roots, id), from);
                    for (long back = at; ; back = before.get(back)) {
                        cut.remove(back);
                        group.put(back, from);
                        if (before.get(back) == back) return true;
                    }
                }
                if (cut.containsKey(next) && !before.containsKey(next)) {
                    before.put(next, at);
                    open.enqueue(next);
                }
            }
        }
        // Nao ha caminho pelo corte. Os dois lados ja se seguravam por outro lugar, ou ja estavam soltos antes.
        for (int id = 0; id < roots.size(); id++) if (root(roots, id) != from) {
            roots.set(root(roots, id), from);
            return true;
        }
        return false;
    }

    /** Para os testes: o servidor sabe quais blocos este corte vai tirar. */
    static Map<BlockPos, Integer> sheet(ServerPlayer p, Vec3 eye, Vec3 a, Vec3 b) {
        var out = new HashMap<BlockPos, Integer>();
        new Fan(p.serverLevel(), eye, a, b, SaqueConfig.far(), false).at.forEach((Long at, Integer tick) -> out.put(BlockPos.of(at), tick));
        return out;
    }

    static UUID owner(ServerPlayer p) { return p.getUUID(); }
}
