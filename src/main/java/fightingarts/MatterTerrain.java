package fightingarts;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

final class MatterTerrain {
    private static final int ANY_AGE = 2000, OWN_AGE = 15 * 60 * 20, MAX_HISTORY = 16384;
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "ores"));
    private static final TagKey<Block> STORAGE = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "storage_blocks"));
    private static final Map<ServerLevel, History> HISTORY = new WeakHashMap<>();
    private static ServerPlayer cutter;
    private static BlockPos cutting;

    private MatterTerrain() {}

    static boolean cutting(ServerPlayer player, BlockPos pos) {
        return player == cutter && pos.equals(cutting);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void breaking(BlockEvent.BreakEvent event) {
        if (HighwoodEffects.checking(event)) return;
        if (event.getLevel() instanceof ServerLevel level && !MatterDomain.isArena(level)
                && !(event.getPlayer() instanceof ServerPlayer player && EnxadaSoil.checking(player, event.getPos())))
            capture(level, event.getPos(), event.getState(), event.getPlayer().getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void explosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level) || MatterDomain.isArena(level)) return;
        UUID owner = event.getExplosion().getIndirectSourceEntity() instanceof ServerPlayer player ? player.getUUID() : null;
        for (BlockPos pos : event.getAffectedBlocks()) capture(level, pos, level.getBlockState(pos), owner);
    }

    private static void capture(ServerLevel level, BlockPos pos, BlockState state, UUID owner) {
        if (!recoverable(state)) return;
        History history = HISTORY.computeIfAbsent(level, ignored -> new History());
        remember(history.pending, pos.immutable(), new Broken(state, owner, level.getGameTime()));
    }

    private static boolean recoverable(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty() || state.is(ORES) || state.is(STORAGE)) return false;
        var key = state.getBlock().builtInRegistryHolder().key().location();
        String name = key.getPath();
        if (name.endsWith("_ore") || name.equals("ancient_debris") || name.endsWith("_shulker_box")
                || name.startsWith("raw_") || name.equals("netherite_block")) return false;
        // Vanilla block entities can contain items, loot tables or a command. A modded block
        // is reconstructed from the block state alone, with a freshly created block entity.
        return !state.hasBlockEntity() || !key.getNamespace().equals("minecraft");
    }

    private static void remember(Map<BlockPos, Broken> entries, BlockPos pos, Broken block) {
        entries.remove(pos);
        entries.put(pos, block);
        if (entries.size() > MAX_HISTORY) entries.remove(entries.keySet().iterator().next());
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        MatterFire.prune(level);
        History history = HISTORY.get(level);
        if (history == null) return;
        long now = level.getGameTime();
        history.pending.forEach((pos, block) -> {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).isAir()) remember(history.broken, pos, block);
        });
        history.pending.clear();
        history.broken.entrySet().removeIf(entry -> now - entry.getValue().tick > OWN_AGE);
    }

    static Plan plan(ServerPlayer player, Vec3 center, long commonStart, long commonEnd) {
        ServerLevel level = player.serverLevel();
        History history = HISTORY.get(level);
        long now = level.getGameTime();
        var candidates = new ArrayList<Map.Entry<BlockPos, Broken>>();
        if (history != null && player.mayBuild()) {
            history.broken.forEach((pos, block) -> {
                long age = now - block.tick;
                boolean ownCommon = player.getUUID().equals(block.owner)
                        && block.tick >= commonStart && block.tick <= commonEnd;
                if (pos.distToCenterSqr(center.x, center.y, center.z) <= MatterReconstruction.RADIUS * MatterReconstruction.RADIUS
                        && withinHistory(age, ownCommon)) candidates.add(Map.entry(pos, block));
            });
        }
        candidates.sort(Comparator.comparingInt(entry -> entry.getKey().getY()));
        return new Plan(center, List.copyOf(candidates));
    }

    static boolean withinHistory(long age, boolean ownCommon) {
        return age >= 0 && (age <= ANY_AGE || ownCommon && age <= OWN_AGE);
    }

    static List<MatterNetwork.PreviewBlock> preview(ServerPlayer player, Plan plan) {
        return plan.candidates.stream()
                .filter(entry -> canPlace(player, entry.getKey(), entry.getValue().state))
                .map(entry -> new MatterNetwork.PreviewBlock(entry.getKey(), entry.getValue().state))
                .limit(MatterNetwork.PREVIEW_BLOCKS)
                .toList();
    }

    static Rebuild route(ServerPlayer player, Plan plan) {
        var level = player.serverLevel();
        Vec3 origin = MatterReconstruction.ground(level, player.position(), .2, 2);
        var remaining = new LinkedHashMap<BlockPos, Broken>();
        for (var entry : plan.candidates) remaining.put(entry.getKey(), entry.getValue());
        var branches = new ArrayList<MatterNetwork.Branch>();
        var sectors = new HashMap<Integer, Junction>();
        var junctions = new HashMap<Cell, Junction>();
        var schedule = new HashMap<Integer, List<Map.Entry<BlockPos, Broken>>>();
        while (!remaining.isEmpty()) {
            BlockPos first = remaining.keySet().iterator().next();
            var group = new ArrayList<Map.Entry<BlockPos, Broken>>();
            var queue = new ArrayDeque<BlockPos>();
            group.add(Map.entry(first, remaining.remove(first)));
            queue.add(first);
            while (!queue.isEmpty()) {
                BlockPos pos = queue.removeFirst();
                for (Direction direction : Direction.values()) {
                    BlockPos neighbor = pos.relative(direction);
                    Broken next = remaining.remove(neighbor);
                    if (next == null) continue;
                    queue.add(neighbor);
                    group.add(Map.entry(neighbor, next));
                }
            }
            Vec3 destination = group.stream()
                    .map(entry -> Vec3.atBottomCenterOf(entry.getKey()))
                    .min(Comparator.comparingDouble(origin::distanceToSqr)).orElseThrow();
            Vec3 direction = destination.subtract(origin);
            Junction trunk = new Junction(origin, MatterReconstruction.DESCENT);
            if (direction.horizontalDistance() > 5) {
                int quadrant = Math.floorMod((int)Math.round(Math.atan2(direction.z, direction.x) * 4 / Math.PI), 8);
                Junction sector = sectors.computeIfAbsent(quadrant, key -> {
                    double angle = key * Math.PI / 4;
                    return connect(level, branches, new Junction(origin, MatterReconstruction.DESCENT),
                            origin.add(3.3 * Math.cos(angle), 0, 3.3 * Math.sin(angle)));
                });
                Cell cell = new Cell(quadrant, Math.floorDiv((int)Math.floor(destination.x), 4),
                        Math.floorDiv((int)Math.floor(destination.z), 4), (int)Math.floor(destination.y / 4));
                trunk = junctions.computeIfAbsent(cell, key -> {
                    Vec3 center = new Vec3(key.x * 4 + 2, key.y * 4 + 1.6, key.z * 4 + 2);
                    return connect(level, branches, sector, sector.point.lerp(center, .77));
                });
            }
            Junction tip = connect(level, branches, trunk, destination);
            int arrival = Math.clamp(tip.tick, MatterReconstruction.ARRIVAL, MatterReconstruction.RECOVERY - 1);
            schedule.computeIfAbsent(arrival, ignored -> new ArrayList<>()).addAll(group);
        }
        schedule.values().forEach(blocks -> blocks.sort(Comparator.comparingInt(entry -> entry.getKey().getY())));
        return new Rebuild(plan.center, schedule, List.copyOf(branches));
    }

    private static Junction connect(ServerLevel level, List<MatterNetwork.Branch> branches, Junction from, Vec3 end) {
        Vec3 start = from.point;
        int tick = from.tick;
        int parts = Math.max(1, (int)Math.ceil(end.subtract(start).horizontalDistance() / 1.55));
        Vec3 axis = end.subtract(start);
        Vec3 side = new Vec3(-axis.z, 0, axis.x).normalize();
        Vec3 previous = start;
        double travelled = 0;
        for (int i = 1; i <= parts; i++) {
            double f = i / (double)parts;
            Vec3 path = start.lerp(end, f).add(side.scale(.32 * Math.sin(i * .84) * Math.sin(f * Math.PI)));
            Vec3 next = MatterReconstruction.ground(level, path, 1.5, 5);
            double distance = next.distanceTo(previous);
            if (distance < .025) continue;
            int before = Math.min(MatterReconstruction.RECOVERY - 2, tick + (int)(travelled / MatterReconstruction.SPEED));
            travelled += distance;
            int after = Math.clamp(tick + (int)Math.ceil(travelled / MatterReconstruction.SPEED), before + 1,
                    MatterReconstruction.RECOVERY - 1);
            branches.add(new MatterNetwork.Branch(previous, next, before, after));
            previous = next;
        }
        return new Junction(previous, Math.min(MatterReconstruction.RECOVERY - 1, tick + (int)Math.ceil(travelled / MatterReconstruction.SPEED)));
    }

    static void rebuild(ServerPlayer player, Rebuild plan, int age) {
        var due = plan.schedule.remove(age);
        if (due == null) return;
        ServerLevel level = player.serverLevel();
        History history = HISTORY.get(level);
        if (history == null || !player.mayBuild()) return;
        List<BlockPos> restored = new ArrayList<>();
        for (var entry : due) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue().state;
            if (history.broken.get(pos) != entry.getValue() || !canPlace(player, pos, state)) continue;
            if (!place(player, level, pos, state)) continue;
            history.broken.remove(pos);
            restored.add(pos);
        }
        MatterNetwork.rebuilt(player, plan.center, level.getGameTime(), restored);
    }

    private static boolean canPlace(ServerPlayer player, BlockPos pos, BlockState state) {
        ServerLevel level = player.serverLevel();
        return level.hasChunkAt(pos) && level.mayInteract(player, pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.getBlockState(pos).isAir() && state.canSurvive(level, pos)
                && level.isUnobstructed(state, pos, CollisionContext.empty());
    }

    record Plan(Vec3 center, List<Map.Entry<BlockPos, Broken>> candidates) {}
    record Rebuild(Vec3 center, Map<Integer, List<Map.Entry<BlockPos, Broken>>> schedule, List<MatterNetwork.Branch> branches) {}
    private record Cell(int sector, int x, int z, int y) {}
    private record Junction(Vec3 point, int tick) {}

    static void ignite(ServerPlayer player, BlockPos position) {
        ServerLevel level = player.serverLevel();
        if (!level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK)
                || !player.mayBuild() || !level.hasChunkAt(position) || !level.mayInteract(player, position)
                || !level.getWorldBorder().isWithinBounds(position) || !level.getBlockState(position).isAir()
                || MatterDomain.isArena(level)) return;
        BlockState fire = net.minecraft.world.level.block.BaseFireBlock.getState(level, position);
        if (fire.canSurvive(level, position) && place(player, level, position, fire))
            MatterFire.register(level, position, player.getUUID());
    }

    static boolean place(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (level.captureBlockSnapshots || level.restoringBlockSnapshots) return false;
        var snapshot = net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos);
        level.captureBlockSnapshots = true;
        try {
            if (!level.setBlockAndUpdate(pos, state)) return false;
        } finally {
            level.captureBlockSnapshots = false;
            level.capturedBlockSnapshots.clear();
        }
        var check = new BlockEvent.EntityPlaceEvent(snapshot, level.getBlockState(pos.below()), player);
        if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(check).isCanceled()) {
            level.restoringBlockSnapshots = true;
            try {
                snapshot.restore(Block.UPDATE_CLIENTS);
            } finally {
                level.restoringBlockSnapshots = false;
            }
            return false;
        }
        state.onPlace(level, pos, snapshot.getState(), false);
        level.markAndNotifyBlock(pos, level.getChunkAt(pos), snapshot.getState(), state, Block.UPDATE_ALL, 512);
        return true;
    }

    static void cut(ServerPlayer player, List<BlockPos> positions, float hardness) {
        ServerLevel level = player.serverLevel();
        if (!player.mayBuild() || MatterDomain.isArena(level)) return;
        for (BlockPos pos : positions) {
            if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)) continue;
            BlockState state = level.getBlockState(pos);
            float resistance = state.getDestroySpeed(level, pos);
            if (state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                    || resistance < 0 || resistance > hardness) continue;
            cutter = player;
            cutting = pos;
            try {
                player.gameMode.destroyBlock(pos);
            } finally {
                cutter = null;
                cutting = null;
            }
        }
    }

    private record Broken(BlockState state, UUID owner, long tick) {}
    private static final class History {
        final Map<BlockPos, Broken> pending = new LinkedHashMap<>();
        final Map<BlockPos, Broken> broken = new LinkedHashMap<>();
    }
}
