package fightingarts;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Places where the time crawls. Whoever is inside only lives through one tick out of {@link #FACTOR}, on the server and
 * on every client, so mobs, players, arrows and falls all slow down alike. Nothing is written on them and the pace of
 * the world never changes: once a field is gone, or somebody walks out of it, the next tick is an ordinary one.
 */
public final class SlowField {
    public static final int FACTOR = 6;

    public record Field(UUID owner, ResourceKey<Level> level, Vec3 center, double radius, long end) {}

    private static final Map<UUID, Field> SERVER = new ConcurrentHashMap<>(), CLIENT = new ConcurrentHashMap<>();
    /** Counted by the client itself, because the time of its level jumps when the server corrects it. */
    public static int clientBeat;

    private SlowField() {}

    public static Map<UUID, Field> fields(boolean client) { return client ? CLIENT : SERVER; }

    static void open(Field field) { SERVER.put(field.owner, field); }

    static boolean close(UUID owner) { return SERVER.remove(owner) != null; }

    /** Who keeps a silence of their own is free in every silence. Whoever rides with them is too. */
    private static boolean free(Map<UUID, Field> fields, Entity entity) {
        if (entity.isSpectator() || fields.containsKey(entity.getUUID())) return true;
        if (entity instanceof net.minecraft.world.entity.projectile.Projectile shot && shot.getOwner() != null && fields.containsKey(shot.getOwner().getUUID())) return true;
        if (!entity.isVehicle() && !entity.isPassenger()) return false;
        Entity root = entity.getRootVehicle();
        for (UUID owner : fields.keySet()) for (Entity rider : root.getIndirectPassengers()) if (rider.getUUID().equals(owner)) return true;
        return false;
    }

    public static boolean slowed(Entity entity) {
        var fields = fields(entity.level().isClientSide);
        if (fields.isEmpty()) return false;
        for (Field field : fields.values()) {
            if (field.level != entity.level().dimension() || entity.level().getGameTime() > field.end + 40) continue;
            Vec3 middle = entity.getBoundingBox().getCenter();
            if (middle.distanceToSqr(field.center) <= field.radius * field.radius) return !free(fields, entity);
        }
        return false;
    }

    /** Whether this tick does not exist for them. */
    public static boolean skips(Entity entity) {
        if (fields(entity.level().isClientSide).isEmpty()) return false;
        long beat = entity.level().isClientSide ? clientBeat : entity.level().getGameTime();
        return beat % FACTOR != 0 && slowed(entity);
    }
}
