package fightingarts;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Holds lifted blocks until their falling entities return and persists outstanding restores. */
final class EnxadaSoil extends SavedData {
    private static final Factory<EnxadaSoil> FACTORY = new Factory<>(EnxadaSoil::new, EnxadaSoil::read);
    private static ServerPlayer checkingPlayer;
    private static BlockPos checkingPosition;
    private final Map<BlockPos, Lifted> lifted = new HashMap<>();

    static boolean checking(ServerPlayer player, BlockPos pos) {
        return player == checkingPlayer && pos.equals(checkingPosition);
    }

    static boolean lift(ServerPlayer player, BlockPos pos, BlockState state) {
        var level = player.serverLevel();
        var data = level.getDataStorage().computeIfAbsent(FACTORY, "fightingarts_enxada_soil");
        if (data.lifted.containsKey(pos)) return true;
        if (!player.mayBuild() || !level.mayInteract(player, pos) || state.hasBlockEntity()
                || state.getDestroySpeed(level, pos) < 0 || !state.getFluidState().isEmpty()
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        var check = new BlockEvent.BreakEvent(level, pos, state, player);
        checkingPlayer = player;
        checkingPosition = pos;
        try {
            if (NeoForge.EVENT_BUS.post(check).isCanceled()) return false;
        } finally {
            checkingPlayer = null;
            checkingPosition = null;
        }
        if (!level.getBlockState(pos).equals(state)) return false;
        FallingBlockEntity block = FallingBlockEntity.fall(level, pos, state);
        block.disableDrop();
        block.dropItem = false;
        Vec3 from = block.position();
        // FallingBlockEntity uses 0.04 gravity and 0.98 drag.
        block.setDeltaMovement(LeapTrajectory.solve(from, from, .04, 5).velocity());
        block.hurtMarked = true;
        data.lifted.put(pos.immutable(), new Lifted(state, block.getUUID(), level.getGameTime() + 100));
        data.setDirty();
        return true;
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var data = level.getDataStorage().get(FACTORY, "fightingarts_enxada_soil");
        if (data == null || data.lifted.isEmpty()) return;
        var iterator = data.lifted.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            BlockPos pos = entry.getKey();
            Lifted lift = entry.getValue();
            if (!level.hasChunkAt(pos)) continue;
            var entity = level.getEntity(lift.flight);
            if (entity != null && !entity.isRemoved() && !entity.onGround() && level.getGameTime() < lift.until) continue;
            if (entity != null) entity.discard();
            var current = level.getBlockState(pos);
            if (current.isAir()) level.setBlockAndUpdate(pos, lift.state);
            else if (!current.equals(lift.state)) {
                ItemStack stack = new ItemStack(lift.state.getBlock());
                if (!stack.isEmpty()) Block.popResource(level, pos, stack);
            }
            iterator.remove();
            data.setDirty();
        }
    }

    private static EnxadaSoil read(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new EnxadaSoil();
        var blocks = registries.lookupOrThrow(Registries.BLOCK);
        for (Tag raw : tag.getList("lifted", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag)raw;
            if (!entry.hasUUID("flight")) continue;
            data.lifted.put(BlockPos.of(entry.getLong("position")),
                    new Lifted(NbtUtils.readBlockState(blocks, entry.getCompound("state")),
                            entry.getUUID("flight"), entry.getLong("until")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var list = new ListTag();
        lifted.forEach((pos, lift) -> {
            var entry = new CompoundTag();
            entry.putLong("position", pos.asLong());
            entry.put("state", NbtUtils.writeBlockState(lift.state));
            entry.putUUID("flight", lift.flight);
            entry.putLong("until", lift.until);
            list.add(entry);
        });
        tag.put("lifted", list);
        return tag;
    }

    private record Lifted(BlockState state, UUID flight, long until) {}
}
