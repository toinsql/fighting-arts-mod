package fightingarts;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * As obras da tecla 6: blocos de verdade, que dao para subir e para se esconder, e que voltam para o chao sozinhos. So entram
 * onde havia ar ou mato, nunca soltam item e o lugar delas fica salvo no mundo, entao um servidor que caiu tambem as desfaz.
 */
public final class BastaoWorks extends SavedData {
    private static final Factory<BastaoWorks> FACTORY = new Factory<>(BastaoWorks::new, BastaoWorks::read);
    private static final String KEY = "fightingarts_bastao_works";
    /** Quanto demora para voltar para o chao, em ticks. */
    private static final int SINK = 9;

    /** @param placed o que a obra pos, @param before o que havia antes, @param end quando ela acaba. Blocos da mesma obra tem o mesmo end e o mesmo work. */
    private record Brick(BlockState placed, BlockState before, long end, int work) {}

    private final Map<BlockPos, Brick> bricks = new HashMap<>();
    private int works;
    /** Quem estava em cima de uma obra que voltou para o chao desce sem se machucar ate este tick. */
    private static final Map<LivingEntity, Long> LOWERED = new java.util.WeakHashMap<>();

    private static BastaoWorks of(ServerLevel level) { return level.getDataStorage().computeIfAbsent(FACTORY, KEY); }

    private static BastaoWorks known(ServerLevel level) { return level.getDataStorage().get(FACTORY, KEY); }

    static boolean owns(ServerLevel level, BlockPos pos) {
        var data = known(level);
        return data != null && data.bricks.containsKey(pos);
    }

    static int count(ServerLevel level) {
        var data = known(level);
        return data == null ? 0 : data.bricks.size();
    }

    /** Acaba agora com todas as obras, para os testes e os videos. */
    static void dismiss(ServerLevel level) {
        var data = known(level);
        if (data != null) for (BlockPos pos : List.copyOf(data.bricks.keySet())) data.clear(level, pos, false);
    }

    /** Cabe um bloco aqui? So onde ja nao havia nada que alguem tenha posto. */
    static boolean free(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(p, pos)) return false;
        BlockState s = level.getBlockState(pos);
        return (s.isAir() || s.canBeReplaced()) && s.getFluidState().isEmpty() && !s.hasBlockEntity();
    }

    /** Poe os blocos no mundo. Quem ainda estiver dentro de um deles fica livre: aquele bloco nao entra. */
    static void build(ServerPlayer p, Map<BlockPos, BlockState> plan, long end) {
        ServerLevel level = p.serverLevel();
        var data = of(level);
        int work = ++data.works;
        plan.entrySet().stream().sorted(Map.Entry.comparingByKey((a, b) -> Integer.compare(a.getY(), b.getY()))).forEach(e -> {
            BlockPos pos = e.getKey().immutable();
            if (!free(p, pos) || data.bricks.containsKey(pos)) return;
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).deflate(.05), x -> x.isAlive() && !x.isSpectator()).isEmpty()) return;
            BlockState before = level.getBlockState(pos);
            if (!MatterTerrain.place(p, level, pos, e.getValue())) return;
            data.bricks.put(pos, new Brick(e.getValue(), before, end, work));
        });
        data.setDirty();
    }

    /** Tira um bloco da obra e devolve o que havia antes, sem soltar nada. */
    private boolean clear(ServerLevel level, BlockPos pos, boolean broken) {
        var brick = bricks.remove(pos);
        if (brick == null) return false;
        setDirty();
        BlockState now = level.getBlockState(pos);
        if (!now.is(brick.placed.getBlock())) return false;
        if (broken) level.levelEvent(2001, pos, Block.getId(now));
        BlockState back = brick.before.isAir() || brick.before.canSurvive(level, pos) ? brick.before : Blocks.AIR.defaultBlockState();
        level.setBlock(pos, back, Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        return true;
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 2 != 0) return;
        var data = known(level);
        if (data == null || data.bricks.isEmpty()) return;
        long now = level.getGameTime();
        var due = new HashMap<Integer, List<BlockPos>>();
        data.bricks.forEach((pos, brick) -> {
            if (now >= brick.end && level.hasChunkAt(pos)) due.computeIfAbsent(brick.work, x -> new ArrayList<>()).add(pos);
        });
        for (var cells : due.values()) {
            int low = cells.stream().mapToInt(BlockPos::getY).min().orElse(0), high = cells.stream().mapToInt(BlockPos::getY).max().orElse(0) - low + 1;
            var all = new AABB(cells.getFirst());
            for (BlockPos pos : cells) all = all.minmax(new AABB(pos));
            for (var e : level.getEntitiesOfClass(LivingEntity.class, all.inflate(.3, 0, .3).expandTowards(0, 2.5, 0))) LOWERED.put(e, now + 60);
            var gone = new ArrayList<BlockPos>();
            var states = new ArrayList<Integer>();
            for (BlockPos pos : cells) {
                int id = Block.getId(data.bricks.get(pos).placed);
                if (!data.clear(level, pos, false)) continue;
                gone.add(pos);
                states.add(id);
            }
            if (gone.isEmpty()) continue;
            BlockPos middle = gone.get(gone.size() / 2);
            PacketDistributor.sendToPlayersNear(level, null, middle.getX(), middle.getY(), middle.getZ(), 80,
                    new Bastao.Work(now, Math.max(SINK, high), true, high, gone, states.stream().mapToInt(Integer::intValue).toArray()));
            level.playSound(null, middle.getX(), low, middle.getZ(), CombatSounds.STONE_SINK.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void fell(LivingFallEvent event) {
        // O primeiro aviso pode ser so o ultimo passo no topo, entao ele vale ate o tempo acabar e nao uma vez so.
        Long until = LOWERED.get(event.getEntity());
        if (until == null) return;
        if (event.getEntity().level().getGameTime() <= until) event.setCanceled(true);
        else LOWERED.remove(event.getEntity());
    }

    /** Quebrar na mao funciona, mas nao da item. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void broken(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !owns(level, event.getPos())) return;
        event.setCanceled(true);
        known(level).clear(level, event.getPos().immutable(), true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void blown(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level) || known(level) == null) return;
        event.getAffectedBlocks().removeIf(pos -> owns(level, pos) && known(level).clear(level, pos.immutable(), true));
    }

    /** Um pistao levaria o bloco embora e ele ficaria no mundo para sempre. */
    @SubscribeEvent
    public static void pushed(PistonEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level) || known(level) == null) return;
        if (owns(level, event.getFaceOffsetPos())) { event.setCanceled(true); return; }
        var moved = event.getStructureHelper();
        if (moved == null || !moved.resolve()) return;
        for (BlockPos pos : moved.getToPush()) if (owns(level, pos)) { event.setCanceled(true); return; }
        for (BlockPos pos : moved.getToDestroy()) if (owns(level, pos)) { event.setCanceled(true); return; }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var list = new ListTag();
        bricks.forEach((pos, brick) -> {
            var item = new CompoundTag();
            item.putLong("pos", pos.asLong());
            item.put("placed", NbtUtils.writeBlockState(brick.placed));
            item.put("before", NbtUtils.writeBlockState(brick.before));
            item.putLong("end", brick.end);
            item.putInt("work", brick.work);
            list.add(item);
        });
        tag.put("bricks", list);
        tag.putInt("works", works);
        return tag;
    }

    private static BastaoWorks read(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new BastaoWorks();
        var blocks = registries.lookupOrThrow(Registries.BLOCK);
        for (var raw : tag.getList("bricks", Tag.TAG_COMPOUND)) {
            var item = (CompoundTag) raw;
            data.bricks.put(BlockPos.of(item.getLong("pos")), new Brick(NbtUtils.readBlockState(blocks, item.getCompound("placed")), NbtUtils.readBlockState(blocks, item.getCompound("before")), item.getLong("end"), item.getInt("work")));
        }
        data.works = tag.getInt("works");
        return data;
    }
}
