package fightingarts;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Every dojo that was seen or placed in a level, so that a letter also finds those that no generator made. */
final class DojoBook extends SavedData {
    private static final Factory<DojoBook> FACTORY = new Factory<>(DojoBook::new, DojoBook::load, null);
    private final Map<BlockPos, StyleId> all = new HashMap<>();

    static DojoBook of(ServerLevel w) { return w.getDataStorage().computeIfAbsent(FACTORY, "fightingarts_dojos"); }

    void add(StyleId style, BlockPos at) { if (all.put(at.immutable(), style) != style) setDirty(); }
    void know(StyleMaster m) { add(m.style(), m.arena != null ? m.arena : BlockPos.containing(m.home == null ? m.position() : m.home)); }

    /** The nearest place of this style, known or not yet made. */
    static BlockPos nearest(ServerLevel w, StyleId style, BlockPos from) {
        BlockPos best = null;
        for (var e : of(w).all.entrySet()) if (e.getValue() == style && (best == null || e.getKey().distSqr(from) < best.distSqr(from))) best = e.getKey();
        var key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "dojo_" + style.id()));
        var holder = w.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(key);
        if (holder.isPresent()) {
            var found = w.getChunkSource().getGenerator().findNearestMapStructure(w, HolderSet.direct(holder.get()), from, 60, false);
            if (found != null && (best == null || flat(found.getFirst(), from) < flat(best, from))) best = found.getFirst();
        }
        return best;
    }

    private static double flat(BlockPos a, BlockPos b) { return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()); }

    private static DojoBook load(CompoundTag t, HolderLookup.Provider r) {
        DojoBook b = new DojoBook();
        for (StyleId style : StyleId.values()) for (Tag x : t.getList(style.id(), Tag.TAG_LONG)) b.all.put(BlockPos.of(((LongTag) x).getAsLong()), style);
        return b;
    }

    @Override public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        all.forEach((at, style) -> {
            var list = t.getList(style.id(), Tag.TAG_LONG);
            list.add(LongTag.valueOf(at.asLong()));
            t.put(style.id(), list);
        });
        return t;
    }
}
