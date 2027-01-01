package fightingarts;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

final class MatterDomain {
    private static final ResourceKey<Level> ARENA = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "matter_domain"));
    private static final TicketType<ChunkPos> ROOM_TICKET = TicketType.create("fightingarts:matter_domain",
            java.util.Comparator.comparingLong(ChunkPos::toLong));
    private static final String RETURN = "fightingarts_matter_return";
    private static final int RADIUS = 40, OPEN_TICKS = 18, CLOSE_TICKS = 42, DURATION = 600;
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Session> MEMBERS = new HashMap<>();
    private static final Set<UUID> MOVING = new HashSet<>();
    private static int nextRoom;

    private MatterDomain() {}

    static boolean isArena(Level level) { return level.dimension().equals(ARENA); }
    static boolean restricted(LivingEntity entity) { return !entity.level().isClientSide && MEMBERS.containsKey(entity.getUUID()); }

    static boolean heldTarget(LivingEntity entity) {
        Session session = entity.level().isClientSide ? null : MEMBERS.get(entity.getUUID());
        return session != null && session.target.equals(entity.getUUID());
    }

    @SubscribeEvent
    static void preventTeleport(net.neoforged.neoforge.event.entity.EntityTeleportEvent.EnderEntity event) {
        if (heldTarget(event.getEntityLiving())) event.setCanceled(true);
    }

    @SubscribeEvent
    static void preventProjectile(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getEntity() instanceof net.minecraft.world.entity.projectile.Projectile projectile
                && projectile.getOwner() instanceof LivingEntity owner && heldTarget(owner)) event.setCanceled(true);
    }

    static boolean canOpen(ServerPlayer caster, LivingEntity target) {
        return target != null && target.isAlive() && !Bodies.unshaken(target) && !target.isPassenger() && !target.isVehicle()
                && !restricted(target) && !restricted(caster) && !isArena(caster.level())
                && caster.serverLevel().getServer().getLevel(ARENA) != null
                && (!(target instanceof ServerPlayer player) || caster.canHarmPlayer(player));
    }

    static void open(ServerPlayer caster, LivingEntity target) {
        ServerLevel arena = caster.serverLevel().getServer().getLevel(ARENA);
        if (arena == null) return;
        int room = nextRoom++;
        var session = new Session(caster.getUUID(), target.getUUID(), caster.serverLevel(), arena, caster.position(),
                new Vec3(8.5 + (room % 256) * 256, 1, 8.5 + (room / 256 % 256) * 256));
        var chunk = new ChunkPos(BlockPos.containing(session.room));
        arena.getChunkSource().addRegionTicket(ROOM_TICKET, chunk, 2, chunk);
        SESSIONS.put(session.caster, session);
        enroll(session, caster, 1);
        enroll(session, target, 2);
        face(caster, target);
        face(target, caster);
        collectObservers(session);
        CombatSounds.play(caster, caster.position(), CombatSounds.DOMAIN_OPEN, 3, 1);
    }

    private static void collectObservers(Session session) {
        for (ServerPlayer observer : List.copyOf(session.origin.players())) {
            if (!observer.isSpectator() && observer.isAlive() && !restricted(observer)
                    && observer.distanceToSqr(session.center) <= RADIUS * RADIUS) enroll(session, observer, 3);
        }
    }

    private static void enroll(Session session, LivingEntity entity, int role) {
        entity.stopRiding();
        entity.stopUsingItem();
        var member = new Member(entity, Location.capture(entity), role);
        session.members.put(entity.getUUID(), member);
        MEMBERS.put(entity.getUUID(), session);
        var saved = member.origin.write();
        saved.putBoolean("target", role == 2);
        entity.getPersistentData().put(RETURN, saved);
        if (entity instanceof ServerPlayer player) sendView(session, player, 1, player.level().getGameTime());
    }

    static boolean close(ServerPlayer player) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null) return false;
        if (s.closing < 0) {
            s.closing = s.origin.getGameTime() + CLOSE_TICKS;
            CombatSounds.play(player, player.position(), CombatSounds.DOMAIN_CLOSE, 3, 1);
            for (Member member : s.members.values())
                if (member.entity instanceof ServerPlayer participant) sendView(s, participant, 3, participant.level().getGameTime());
        }
        return true;
    }

    static void abort(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) finish(session);
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        for (Session s : List.copyOf(SESSIONS.values())) {
            long now = s.origin.getGameTime();
            Member caster = s.members.get(s.caster), target = s.members.get(s.target);
            if (caster == null || target == null || !caster.entity.isAlive() || !target.entity.isAlive()
                    || !(caster.entity instanceof ServerPlayer player) || !MatterSkills.matter(player)
                    || s.closing >= 0 && now >= s.closing) {
                finish(s);
                continue;
            }
            if (s.closing < 0 && now >= s.expires) close(player);
            if (s.closing < 0 && caster.inside && (s.expires - now) % 80 == 0) CombatSounds.play(player, player.position(), CombatSounds.DOMAIN_HUM, 2, 1);
            if (s.closing < 0 && now % 5 == 0) collectObservers(s);
            if (!caster.inside && !target.inside && s.closing < 0) {
                face(caster.entity, target.entity);
                face(target.entity, caster.entity);
            }
            for (Member member : List.copyOf(s.members.values())) {
                if (!member.entity.isAlive() || member.entity.isRemoved()) {
                    remove(s, member);
                    continue;
                }
                if (!member.inside && member.entity.level() != s.origin || member.inside && member.entity.level() != s.arena) {
                    if (member.role != 3) { finish(s); break; }
                    remove(s, member);
                    continue;
                }
                if (!member.inside && s.closing < 0 && now >= member.enterAt) enter(s, member);
                if (member.inside) hold(s, member);
            }
        }
    }

    private static void enter(Session s, Member member) {
        int i = s.observers++;
        Vec3 offset = switch (member.role) {
            case 1 -> new Vec3(0, 0, -5);
            case 2 -> Vec3.ZERO;
            default -> new Vec3(Math.cos(i * 2.4) * 9, 0, Math.sin(i * 2.4) * 9);
        };
        Vec3 landing = s.room.add(offset);
        Vec3 focus = member.role == 2 ? s.room.add(0, 0, -5) : s.room;
        float yaw = aimYaw(landing, focus);
        LivingEntity moved = move(member.entity, s.arena, landing, yaw, 0);
        if (moved == null) {
            if (member.role == 3) remove(s, member);
            else finish(s);
            return;
        }
        member.entity = moved;
        member.inside = true;
        if (moved instanceof ServerPlayer player && member.role == 1 && !player.isCreative()) {
            player.getAbilities().mayfly = true;
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
        for (Member current : s.members.values())
            if (current.inside && current.entity instanceof ServerPlayer player)
                sendView(s, player, 2, s.arena.getGameTime());
        sendItems(s);
    }

    private static void hold(Session s, Member member) {
        LivingEntity entity = member.entity;
        entity.fallDistance = 0;
        if (member.role == 2) {
            Member caster = s.members.get(s.caster);
            if (caster == null || !caster.inside) return;
            Vec3 eye = entity.getEyePosition();
            Vec3 focus = caster.entity.getEyePosition();
            float yaw = aimYaw(eye, focus);
            Vec3 direction = focus.subtract(eye);
            float pitch = (float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
            entity.setDeltaMovement(Vec3.ZERO);
            entity.setYRot(yaw);
            entity.setXRot(pitch);
            entity.setYHeadRot(yaw);
            if (entity instanceof ServerPlayer player) {
                if (player.position().distanceToSqr(s.room) > .006)
                    player.connection.teleport(s.room.x, s.room.y, s.room.z, yaw, pitch);
            } else {
                entity.setPos(s.room);
                if (entity instanceof net.minecraft.world.entity.Mob mob) mob.getNavigation().stop();
            }
        } else if (entity.position().subtract(s.room).lengthSqr() > RADIUS * RADIUS && entity instanceof ServerPlayer player) {
            Vec3 center = s.room.add(0, 0, -5);
            player.connection.teleport(center.x, center.y, center.z, aimYaw(center, s.room), 0);
        }
    }

    private static float aimYaw(Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        return (float)Math.toDegrees(Math.atan2(-delta.x, delta.z));
    }

    private static void face(LivingEntity member, LivingEntity focus) {
        Vec3 eyes = member.getEyePosition();
        Vec3 target = focus.getEyePosition();
        Vec3 direction = target.subtract(eyes);
        float yaw = aimYaw(eyes, target);
        float pitch = (float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance()));
        member.setYRot(yaw);
        member.setYHeadRot(yaw);
        member.setYBodyRot(yaw);
        member.setXRot(pitch);
        member.setDeltaMovement(Vec3.ZERO);
        if (member instanceof net.minecraft.world.entity.Mob mob) mob.getNavigation().stop();
    }

    static void choose(ServerPlayer player, int selection) {
        Session s = SESSIONS.get(player.getUUID());
        if (s == null || s.used || s.closing >= 0 || player.serverLevel() != s.arena) return;
        Member member = s.members.get(s.target);
        if (member == null || !member.inside || !member.entity.isAlive() || member.entity.level() != s.arena
                || player.distanceToSqr(member.entity) > 12 * 12) return;
        if (selection >= 0 && selection < MatterDomainEffects.INVENTORY_SLOTS && member.entity instanceof ServerPlayer victim) {
            var inventory = victim.getInventory();
            ItemStack original = inventory.getItem(selection);
            if (original.isEmpty() || !player.canHarmPlayer(victim)
                    || selection >= s.offered.size() || !ItemStack.matches(original, s.offered.get(selection))) {
                sendItems(s);
                return;
            }
            ItemStack remainder = original.copy();
            player.getInventory().add(remainder);
            if (original.getCount() == remainder.getCount()) return;
            inventory.setItem(selection, remainder);
            inventory.setChanged();
        } else if (selection >= MatterDomainEffects.INVENTORY_SLOTS) {
            var effects = MatterDomainEffects.harmful();
            int effect = selection - MatterDomainEffects.INVENTORY_SLOTS;
            if (effect >= effects.size()) return;
            s.effect = new MobEffectInstance(effects.get(effect), MatterDomainEffects.DURATION);
        } else return;
        s.used = true;
        sendItems(s);
        close(player);
    }

    private static void sendItems(Session s) {
        Member caster = s.members.get(s.caster);
        if (caster == null || !caster.inside
                || !(caster.entity instanceof ServerPlayer player)) return;
        Member subject = s.members.get(s.target);
        if (subject == null || !subject.inside) return;
        List<ItemStack> stacks = subject.entity instanceof ServerPlayer other
                ? java.util.stream.IntStream.range(0, MatterDomainEffects.INVENTORY_SLOTS).mapToObj(i -> other.getInventory().getItem(i).copy()).toList()
                : List.of();
        s.offered = stacks;
        PacketDistributor.sendToPlayer(player, new MatterNetwork.DomainItems(stacks, s.used));
    }

    private static void sendView(Session session, ServerPlayer player, int stage, long start) {
        var caster = session.members.get(session.caster);
        var target = session.members.get(session.target);
        var member = session.members.get(player.getUUID());
        if (caster == null || target == null || member == null) return;
        PacketDistributor.sendToPlayer(player, new MatterNetwork.DomainView(caster.entity.getId(), target.entity.getId(),
                member.role, start, stage));
    }

    private static void finish(Session session) {
        SESSIONS.remove(session.caster);
        for (Member member : List.copyOf(session.members.values())) remove(session, member);
        var chunk = new ChunkPos(BlockPos.containing(session.room));
        session.arena.getChunkSource().removeRegionTicket(ROOM_TICKET, chunk, 2, chunk);
    }

    private static void remove(Session s, Member member) {
        UUID id = member.entity.getUUID();
        s.members.remove(id);
        MEMBERS.remove(id, s);
        LivingEntity entity = member.entity;
        if (member.inside && entity.isAlive() && !entity.isRemoved()) {
            LivingEntity returned = move(entity, member.origin.level, member.origin.point, member.origin.yaw, member.origin.pitch);
            if (returned != null) {
                entity = returned;
                if (member.role == 2) {
                    if (s.effect != null) entity.addEffect(s.effect);
                    aftermath(entity);
                }
            }
        }
        if (!isArena(entity.level())) entity.getPersistentData().remove(RETURN);
        if (entity instanceof ServerPlayer player) {
            member.origin.restoreFlight(player);
            PacketDistributor.sendToPlayer(player, new MatterNetwork.DomainView(-1, -1, 0, player.level().getGameTime(), 0));
        }
    }

    private static LivingEntity move(LivingEntity entity, ServerLevel level, Vec3 point, float yaw, float pitch) {
        UUID id = entity.getUUID();
        MOVING.add(id);
        try {
            Entity result = entity.changeDimension(new DimensionTransition(level, point, Vec3.ZERO, yaw, pitch, DimensionTransition.PLACE_PORTAL_TICKET));
            return result instanceof LivingEntity living ? living : null;
        } finally {
            MOVING.remove(id);
        }
    }

    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.getPersistentData().contains(RETURN)) return;
        var tag = player.getPersistentData().getCompound(RETURN);
        recover(player, player.serverLevel().getServer(), tag);
    }

    @SubscribeEvent
    static void recoverMob(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isArena(level)
                || !(event.getEntity() instanceof LivingEntity living) || living instanceof ServerPlayer
                || MOVING.contains(living.getUUID()) || restricted(living) || !living.getPersistentData().contains(RETURN)) return;
        level.getServer().tell(new net.minecraft.server.TickTask(level.getServer().getTickCount(),
                () -> recover(living, level.getServer(), living.getPersistentData().getCompound(RETURN))));
    }

    private static void recover(LivingEntity entity, MinecraftServer server, CompoundTag tag) {
        ResourceLocation key = ResourceLocation.tryParse(tag.getString("dimension"));
        ServerLevel origin = key == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, key));
        if (origin == null) origin = server.overworld();
        var location = new Location(origin, new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")),
                tag.getFloat("yaw"), tag.getFloat("pitch"), tag.getBoolean("mayfly"), tag.getBoolean("flying"));
        boolean inside = isArena(entity.level());
        LivingEntity moved = inside ? move(entity, origin, location.point, location.yaw, location.pitch) : entity;
        if (moved == null) return;
        moved.getPersistentData().remove(RETURN);
        if (moved instanceof ServerPlayer player) location.restoreFlight(player);
        if (inside && tag.getBoolean("target")) aftermath(moved);
    }

    private static void aftermath(LivingEntity target) {
        SantoryuSkills.stunWithMomentum(target, 30);
        target.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, 100));
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        Session s = MEMBERS.get(event.getEntity().getUUID());
        if (s == null) return;
        Member member = s.members.get(event.getEntity().getUUID());
        if (member.role == 3) remove(s, member);
        else finish(s);
    }

    @SubscribeEvent
    static void stop(ServerStoppingEvent event) {
        for (Session session : List.copyOf(SESSIONS.values())) finish(session);
        nextRoom = 0;
    }

    @SubscribeEvent
    static void damage(LivingIncomingDamageEvent event) {
        if (restricted(event.getEntity()) || event.getSource().getEntity() instanceof LivingEntity attacker && restricted(attacker))
            event.setCanceled(true);
    }

    @SubscribeEvent
    static void healing(LivingHealEvent event) {
        if (restricted(event.getEntity())) event.setCanceled(true);
    }

    private static final class Session {
        final UUID caster, target;
        final ServerLevel origin, arena;
        final Vec3 center, room;
        final long expires;
        final Map<UUID, Member> members = new java.util.LinkedHashMap<>();
        long closing = -1;
        int observers;
        boolean used;
        List<ItemStack> offered = List.of();
        MobEffectInstance effect;

        Session(UUID caster, UUID target, ServerLevel origin, ServerLevel arena, Vec3 center, Vec3 room) {
            this.caster = caster; this.target = target; this.origin = origin; this.arena = arena;
            this.center = center; this.room = room;
            this.expires = origin.getGameTime() + DURATION;
        }
    }

    private static final class Member {
        LivingEntity entity;
        final Location origin;
        final int role;
        final long enterAt;
        boolean inside;

        Member(LivingEntity entity, Location origin, int role) {
            this.entity = entity; this.origin = origin; this.role = role;
            enterAt = origin.level.getGameTime() + OPEN_TICKS;
        }
    }

    private record Location(ServerLevel level, Vec3 point, float yaw, float pitch, boolean mayFly, boolean flying) {
        static Location capture(LivingEntity entity) {
            var abilities = entity instanceof ServerPlayer player ? player.getAbilities() : null;
            return new Location((ServerLevel)entity.level(), entity.position(), entity.getYRot(), entity.getXRot(),
                    abilities != null && abilities.mayfly, abilities != null && abilities.flying);
        }

        CompoundTag write() {
            var tag = new CompoundTag();
            tag.putString("dimension", level.dimension().location().toString());
            tag.putDouble("x", point.x); tag.putDouble("y", point.y); tag.putDouble("z", point.z);
            tag.putFloat("yaw", yaw); tag.putFloat("pitch", pitch);
            tag.putBoolean("mayfly", mayFly); tag.putBoolean("flying", flying);
            return tag;
        }

        void restoreFlight(ServerPlayer player) {
            if (player.isCreative() || player.isSpectator()) return;
            player.getAbilities().mayfly = mayFly;
            player.getAbilities().flying = flying;
            player.fallDistance = 0;
            player.onUpdateAbilities();
        }
    }
}
