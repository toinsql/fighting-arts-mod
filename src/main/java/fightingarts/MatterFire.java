package fightingarts;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public final class MatterFire {
    private static final Map<ServerLevel, Map<BlockPos, UUID>> OWNERS = new WeakHashMap<>();

    private MatterFire() {}

    static void register(ServerLevel level, BlockPos pos, UUID owner) {
        OWNERS.computeIfAbsent(level, ignored -> new HashMap<>()).put(pos.immutable(), owner);
    }

    static void prune(ServerLevel level) {
        var fires = OWNERS.get(level);
        if (fires != null) fires.keySet().removeIf(pos -> level.hasChunkAt(pos) && !level.getBlockState(pos).is(BlockTags.FIRE));
    }

    public static boolean protects(Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel)) return false;
        var fires = OWNERS.get(level);
        return fires != null && entity.getUUID().equals(fires.get(pos));
    }
}
