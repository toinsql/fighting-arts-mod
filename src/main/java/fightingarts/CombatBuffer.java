package fightingarts;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

final class CombatBuffer {
    static final int WINDOW = 3;
    private static final Map<ServerPlayer, Pending> QUEUE = new WeakHashMap<>();

    private CombatBuffer() {}

    static void offer(ServerPlayer player, StyleId style, Entity target, long readyAt) {
        long now = player.level().getGameTime();
        if (readyAt <= now || readyAt - now > WINDOW || QUEUE.containsKey(player)) return;
        QUEUE.put(player, new Pending(player.serverLevel(), style, target == null ? null : target.getUUID(), now + WINDOW));
    }

    static void clear(ServerPlayer player) {
        QUEUE.remove(player);
    }

    static void tick(ServerPlayer player) {
        Pending pending = QUEUE.get(player);
        if (pending == null) return;
        long now = player.level().getGameTime();
        if (now > pending.expires || player.level() != pending.level || !StyleService.canAct(player, pending.style)
                || StyleDefense.guarding(player) || StyleDefense.disarmed(player)
                || player.containerMenu != player.inventoryMenu) {
            clear(player);
            return;
        }
        if (StyleService.basicReadyAt(player, pending.style, now) > now) return;
        clear(player);
        Entity target = pending.target == null ? null : pending.level.getEntity(pending.target);
        if (pending.style == StyleId.SANTORYU && CombatTargets.direct(player, target)) player.attack(target);
        else StyleService.attack(player, false);
    }

    private record Pending(ServerLevel level, StyleId style, UUID target, long expires) {}
}
