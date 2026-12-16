package fightingarts;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

/** The active hazard lives in HighwoodEffects. Only ownership and the absolute
 * cleanup deadline survive a server restart. Never load a chunk to clean it. */
final class HighwoodTerrain extends SavedData {
    private static final Factory<HighwoodTerrain> FACTORY=new Factory<>(HighwoodTerrain::new,HighwoodTerrain::read);
    private static final String KEY="fightingarts_highwood_fields";
    private record Entry(boolean web,long end) {}
    private final Map<BlockPos,Entry> owned=new HashMap<>();

    static void add(ServerLevel level,BlockPos pos,boolean web,long end) {
        var data=level.getDataStorage().computeIfAbsent(FACTORY,KEY);
        data.owned.put(pos.immutable(),new Entry(web,end));
        data.setDirty();
    }
    static void forget(ServerLevel level,BlockPos pos) {
        var data=level.getDataStorage().get(FACTORY,KEY);
        if(data!=null && data.owned.remove(pos)!=null) data.setDirty();
    }
    static void expire(ServerLevel level,long now) {
        var data=level.getDataStorage().get(FACTORY,KEY);
        if(data==null || data.owned.isEmpty()) return;
        for(var pos:java.util.List.copyOf(data.owned.keySet())) {
            var entry=data.owned.get(pos);
            if(entry==null || !level.hasChunkAt(pos)) continue;
            var state=level.getBlockState(pos);
            if(entry.web?state.is(Blocks.COBWEB):state.is(BlockTags.FIRE)) {
                if(now<entry.end) continue;
                level.removeBlock(pos,false);
            }
            forget(level,pos);
        }
    }
    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider registries) {
        var list=new ListTag();
        owned.forEach((pos,entry)->{
            var item=new CompoundTag();
            item.putLong("pos",pos.asLong());
            item.putBoolean("web",entry.web);
            item.putLong("end",entry.end);
            list.add(item);
        });
        tag.put("fields",list);
        return tag;
    }
    private static HighwoodTerrain read(CompoundTag tag,HolderLookup.Provider registries) {
        var data=new HighwoodTerrain();
        for(var raw:tag.getList("fields",Tag.TAG_COMPOUND)) {
            var item=(CompoundTag)raw;
            data.owned.put(BlockPos.of(item.getLong("pos")),new Entry(item.getBoolean("web"),item.getLong("end")));
        }
        return data;
    }
}
