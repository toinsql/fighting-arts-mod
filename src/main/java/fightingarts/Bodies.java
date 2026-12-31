package fightingarts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * How the styles meet the great bosses of other mods. Only what a tag names is treated here, everybody else stays an
 * ordinary target. The tags are data, so this mod knows none of the others and works alone.
 */
public final class Bodies {
    /** Takes every blow, but nothing stuns, disarms, holds, carries or moves it. */
    public static final TagKey<EntityType<?>> UNSHAKEN = entities("unshaken");
    /** Not alive, yet part of a fight: crystals to break, orbs to strike back, prisons. */
    public static final TagKey<EntityType<?>> STRIKABLE = entities("strikable");
    /** Blocks that a fighter may use without leaving the attack mode. */
    public static final TagKey<Block> USABLE = TagKey.create(Registries.BLOCK, id("usable_in_combat"));

    /** The box of a many-part body that the last action met, on each side of the game. */
    private static final Map<LivingEntity, PartEntity<?>> SERVER = new WeakHashMap<>(), CLIENT = new WeakHashMap<>();

    private Bodies() {}

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, path); }

    private static TagKey<EntityType<?>> entities(String path) { return TagKey.create(Registries.ENTITY_TYPE, id(path)); }

    public static boolean unshaken(Entity entity) { return entity != null && entity.getType().is(UNSHAKEN); }

    static boolean strikable(Entity entity) {
        return entity != null && !(entity instanceof LivingEntity) && entity.isAlive() && entity.getType().is(STRIKABLE);
    }

    private static Map<LivingEntity, PartEntity<?>> met(LivingEntity body) { return body.level().isClientSide ? CLIENT : SERVER; }

    /** A body that is struck through its parts and not through its own box. */
    private static boolean parted(LivingEntity body) {
        return body.isMultipartEntity() && !body.isPickable() && unshaken(body);
    }

    private static PartEntity<?> part(LivingEntity body) {
        if (!parted(body)) return null;
        PartEntity<?> part = met(body).get(body);
        if (part != null && part.isPickable()) return part;
        PartEntity<?> nearest = null;
        for (PartEntity<?> each : body.getParts())
            if (each.isPickable() && (nearest == null || each.distanceToSqr(body) < nearest.distanceToSqr(body))) nearest = each;
        return nearest;
    }

    /** The living part of the target of a click. */
    public static LivingEntity living(Entity target) {
        if (target instanceof LivingEntity living) return living;
        if (!(target instanceof PartEntity<?> part) || !(part.getParent() instanceof LivingEntity body)) return null;
        if (parted(body)) met(body).put(body, part);
        return body;
    }

    /** Everybody whose body touches the area and passes the test. The part in the aim is tried first, then the nearest. */
    static List<LivingEntity> near(Player player, AABB area, Predicate<LivingEntity> test) {
        return near((LivingEntity)player,area,test);
    }

    static List<LivingEntity> near(LivingEntity player, AABB area, Predicate<LivingEntity> test) {
        return near(player, area, null, null, 0, test);
    }

    /** What an arrow meets on this stretch of its way: of a many-part body, the first box that the arrow itself crosses. */
    static List<LivingEntity> along(LivingEntity player, Vec3 from, Vec3 to, double radius, Predicate<LivingEntity> test) {
        return near(player, new AABB(from, to).inflate(radius), from, to, radius, test);
    }

    private static double reach(AABB box, Vec3 from, Vec3 to) {
        return box.contains(from) ? 0 : box.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
    }

    private static List<LivingEntity> near(LivingEntity player, AABB area, Vec3 from, Vec3 to, double radius, Predicate<LivingEntity> test) {
        List<LivingEntity> found = player.level().getEntitiesOfClass(LivingEntity.class, area, body -> !parted(body) && test.test(body));
        List<PartEntity<?>> parts = null;
        for (PartEntity<?> part : player.level().getPartEntities()) {
            if (!part.isPickable() || !part.getBoundingBox().intersects(area)
                    || !(part.getParent() instanceof LivingEntity body) || !parted(body)) continue;
            if (parts == null) parts = new ArrayList<>();
            parts.add(part);
        }
        if (parts == null) return found;
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(64)), center = area.getCenter();
        if (from != null) parts.sort(Comparator.comparingDouble((PartEntity<?> part) -> reach(part.getBoundingBox().inflate(radius), from, to))
                .thenComparingDouble(part -> part.getBoundingBox().distanceToSqr(center)));
        else parts.sort(Comparator.comparing((PartEntity<?> part) -> part.getBoundingBox().inflate(.1).clip(eye, end).isEmpty())
                .thenComparingDouble(part -> part.getBoundingBox().distanceToSqr(center)));
        for (PartEntity<?> part : parts) {
            LivingEntity body = (LivingEntity) part.getParent();
            if (found.contains(body)) continue;
            PartEntity<?> before = met(body).put(body, part);
            if (test.test(body)) found.add(body);
            else if (before != null) met(body).put(body, before);
            else met(body).remove(body);
        }
        return found;
    }

    static AABB box(LivingEntity body) {
        PartEntity<?> part = part(body);
        return part == null ? body.getBoundingBox() : part.getBoundingBox();
    }

    static Vec3 feet(LivingEntity body) {
        PartEntity<?> part = part(body);
        return part == null ? body.position() : part.getBoundingBox().getBottomCenter();
    }

    static double distanceToSqr(Player player, LivingEntity body) {
        PartEntity<?> part = part(body);
        return part == null ? player.distanceToSqr(body) : part.getBoundingBox().distanceToSqr(player.getEyePosition());
    }

    static boolean sees(Player player, LivingEntity body) {
        PartEntity<?> part = part(body);
        return part == null ? player.hasLineOfSight(body) : clear(player, player.getEyePosition(), part.getBoundingBox().getCenter());
    }

    static boolean hurt(LivingEntity body, DamageSource source, float amount) {
        PartEntity<?> part = part(body);
        return part == null ? body.hurt(source, amount) : part.hurt(source, amount);
    }

    private static boolean clear(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }

    /** A blow that also breaks what is not alive. @return whether it met something */
    static boolean smash(ServerPlayer player, AABB area, Predicate<AABB> touches, float damage, Set<UUID> done) {
        boolean met = false;
        for (Entity thing : player.level().getEntities(player, area, entity -> strikable(entity) && entity.isPickable()
                && !entity.hasPassenger(player) && (done == null || !done.contains(entity.getUUID())))) {
            if (!touches.test(thing.getBoundingBox()) || !clear(player, player.getEyePosition(), thing.getBoundingBox().getCenter())) continue;
            if (done != null) done.add(thing.getUUID());
            met |= thing.hurt(player.damageSources().playerAttack(player), damage);
        }
        return met;
    }

    /** The same along a line as thick as the weapon that travels it. */
    static boolean smash(ServerPlayer player, Vec3 from, Vec3 to, double radius, float damage, Set<UUID> done) {
        return smash(player, new AABB(from, to).inflate(radius),
                box -> box.inflate(radius).contains(from) || box.inflate(radius).clip(from, to).isPresent(), damage, done);
    }
}
