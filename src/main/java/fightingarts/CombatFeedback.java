package fightingarts;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Short-lived presentation cues. Damage and skill timing remain in the originating action. */
public final class CombatFeedback {
    private static long sequence;

    static void mob(net.minecraft.world.entity.Mob actor, StyleId style, Kind kind, Vec3 point, Vec3 direction) {
        var level = actor.level();
        PacketDistributor.sendToPlayersTrackingEntity(actor, new Cue(++sequence,level.dimension(),
                level.getGameTime(),actor.getUUID(),null,style,kind,point,direction,0,0,false,null));
    }

    private CombatFeedback() {}

    public enum Kind {
        CONTACT, HEAVY, PERIODIC, BLOCK, PARRY, COUNTER,
        ANGEL, VENDAVAL, CHOP, CHOP_FINISH, CHARGE, DRAGON, CROSS, DASH_START, DASH_END,
        ANGEL_HIT, VENDAVAL_HIT, SILENCE,
        /** A thrown body meets a wall. The direction points out of the wall and the value is its speed. */ WALL,
        /** The last enemy of a fight falls. Only the one who struck hears of it. */ FINISH;

        public boolean frame() {
            return switch (this) {
                case ANGEL, VENDAVAL, CHOP, CHOP_FINISH, CHARGE, DRAGON, CROSS, ANGEL_HIT, VENDAVAL_HIT, SILENCE -> true;
                default -> false;
            };
        }

        public boolean confirmedFrame() {
            return this == ANGEL_HIT || this == VENDAVAL_HIT;
        }
    }

    static void frame(ServerPlayer player, Kind kind, Vec3 point, Vec3 direction) {
        emit(player, null, kind, point, direction, 0);
    }

    /** The frame of the greatest blow of a style, with the long series of drawings. */
    static void signature(ServerPlayer player, Kind kind, Vec3 point, Vec3 direction) {
        emit(player, null, kind, point, direction, 1);
    }

    /** The same frame for everybody it happens to. */
    static void share(ServerPlayer player, java.util.Collection<ServerPlayer> viewers, Kind kind, Vec3 point, Vec3 direction) {
        StyleState style = StyleService.current(player);
        if (style == null) return;
        Cue cue = new Cue(++sequence, player.level().dimension(), player.level().getGameTime(), player.getUUID(), null, style.style(), kind,
                point, direction, 0, player.level().getGameTime(), false, null);
        for (ServerPlayer viewer : viewers) if (!(viewer instanceof FakePlayer)) PacketDistributor.sendToPlayer(viewer, cue);
    }

    static void confirmedFrame(ServerPlayer player, LivingEntity target, Kind kind, Vec3 origin, Vec3 direction,
                               float healthBefore) {
        if (target == player || !kind.confirmedFrame() || (kind != Kind.ANGEL_HIT && !(target instanceof ServerPlayer))
                || healthBefore <= StyleWeaponEffects.healthWithAbsorption(target)) return;
        var contact = hitGeometry(Bodies.box(target), origin, direction);
        emit(player, target, kind, contact.point, contact.direction, 0);
    }

    static void damage(ServerPlayer player, LivingEntity target, DamageSource source, float amount,
                       boolean basic, boolean ambient) {
        StyleState style = StyleService.current(player);
        if (style == null || target == player) return;
        Mastery.struck(player, target, source, basic, ambient);
        boolean periodic = ambient || source.is(EnxadaSkills.PERIODIC_DAMAGE)
                || source.is(net.minecraft.world.damagesource.DamageTypes.ON_FIRE);
        boolean counter = basic && !periodic && !EnxadaSkills.fogAttackOnly(player) && StyleDefense.consumeOpening(player, target);
        int lastCombo = style.style() == StyleId.ENXADA || style.style() == StyleId.KUNGFU ? 2 : 3;
        boolean heavy = basic ? style.combo() == lastCombo : amount >= 8;
        Kind kind = periodic ? Kind.PERIODIC : counter ? Kind.COUNTER : heavy ? Kind.HEAVY : Kind.CONTACT;
        if (!periodic) CombatFinish.struck(player, target);
        if (basic && !periodic) CombatSlide.blow(player, target, style.combo() == lastCombo, counter);
        Vec3 sourcePoint = source.sourcePositionRaw();
        Vec3 origin = sourcePoint == null ? player.getEyePosition() : sourcePoint;
        Vec3 aim = sourcePoint == null ? player.getLookAngle() : Vec3.ZERO;
        var contact = hitGeometry(Bodies.box(target), origin, aim);
        emit(player, target, kind, contact.point, contact.direction, amount,
                basic ? style.comboStart() : player.level().getGameTime(), periodic ? null : contact.volume);
    }

    static HitGeometry hitGeometry(AABB bounds, Vec3 origin, Vec3 aim) {
        Vec3 center = bounds.getCenter();
        double span = new Vec3(bounds.getXsize(), bounds.getYsize(), bounds.getZsize()).length() + 1;
        double height = Mth.clamp(origin.y, bounds.minY + bounds.getYsize() * .30, bounds.minY + bounds.getYsize() * .65);
        Vec3 body = new Vec3(center.x, height, center.z);
        Vec3 direction = aim.normalize();
        boolean inside = bounds.contains(origin);
        Vec3 aimStart = inside ? origin.subtract(direction.scale(span)) : origin;
        var aimed = bounds.clip(aimStart, origin.add(direction.scale(origin.distanceTo(center) + span)));
        Vec3 point;
        if (aimed.isPresent()) {
            point = aimed.get();
        } else {
            direction = body.subtract(origin).normalize();
            if (direction.lengthSqr() < .01) direction = aim.lengthSqr() < .01 ? new Vec3(0, 0, 1) : aim.normalize();
            Vec3 entryRay = inside ? body.subtract(direction.scale(span)) : origin;
            point = bounds.clip(entryRay, body).orElse(body);
        }
        Vec3 rear = bounds.clip(point.add(direction.scale(span)), point).orElse(point);
        return new HitGeometry(point, direction, new HitVolume(rear,
                (float)Math.max(bounds.getXsize(), bounds.getZsize()), (float)bounds.getYsize()));
    }

    static void emit(ServerPlayer player, LivingEntity target, Kind kind, Vec3 point, Vec3 direction, float value) {
        emit(player, target, kind, point, direction, value, player.level().getGameTime(), null);
    }

    private static void emit(ServerPlayer player, LivingEntity target, Kind kind, Vec3 point, Vec3 direction,
                             float value, long beat, HitVolume volume) {
        StyleState style = StyleService.current(player);
        if (style == null) return;
        var level = player.serverLevel();
        Cue cue = new Cue(++sequence, level.dimension(), level.getGameTime(), player.getUUID(),
                target == null ? null : target.getUUID(), style.style(), kind, point, direction, value, beat,
                target instanceof ServerPlayer, volume);
        if (!kind.confirmedFrame() && !(player instanceof FakePlayer)) PacketDistributor.sendToPlayer(player, cue);
        if (kind == Kind.FINISH) return;
        if (target instanceof ServerPlayer victim && victim != player && !(victim instanceof FakePlayer))
            PacketDistributor.sendToPlayer(victim, cue);
        if (kind == Kind.PERIODIC || (kind.frame() && !kind.confirmedFrame())) return;
        int radius = kind == Kind.ANGEL_HIT ? MatterNetwork.EFFECT_RADIUS : 32;
        for (ServerPlayer viewer : level.players()) {
            if (viewer != player && viewer != target && viewer.distanceToSqr(point) <= radius * radius
                    && !MatterDomain.restricted(viewer) && !MatterDomain.restricted(player)
                    && EnxadaSkills.canSeeCombatContact(viewer, player, point)
                    && (!kind.confirmedFrame() || level.clip(new ClipContext(viewer.getEyePosition(), point,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer)).getType() == HitResult.Type.MISS))
                PacketDistributor.sendToPlayer(viewer, cue);
        }
    }

    record HitGeometry(Vec3 point, Vec3 direction, HitVolume volume) {}

    public record HitVolume(Vec3 rear, float width, float height) {}

    public record Cue(long sequence, ResourceKey<Level> dimension, long tick, UUID actor, UUID target,
                      StyleId style, Kind kind, Vec3 point, Vec3 direction, float value, long beat,
                      boolean pvp, HitVolume volume) implements CustomPacketPayload {
        static final Type<Cue> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "combat_feedback"));
        static final StreamCodec<RegistryFriendlyByteBuf, Cue> CODEC = StreamCodec.of((buf, cue) -> {
            buf.writeVarLong(cue.sequence);
            buf.writeResourceKey(cue.dimension);
            buf.writeVarLong(cue.tick);
            buf.writeUUID(cue.actor);
            buf.writeNullable(cue.target, (b, id) -> b.writeUUID(id));
            buf.writeEnum(cue.style);
            buf.writeEnum(cue.kind);
            writePoint(buf, cue.point);
            writePoint(buf, cue.direction);
            buf.writeFloat(cue.value);
            buf.writeVarLong(cue.beat);
            buf.writeBoolean(cue.pvp);
            buf.writeNullable(cue.volume, (b, volume) -> {
                writePoint(b, volume.rear);
                b.writeFloat(volume.width);
                b.writeFloat(volume.height);
            });
        }, buf -> new Cue(buf.readVarLong(), buf.readResourceKey(net.minecraft.core.registries.Registries.DIMENSION),
                buf.readVarLong(), buf.readUUID(), buf.readNullable(RegistryFriendlyByteBuf::readUUID),
                buf.readEnum(StyleId.class), buf.readEnum(Kind.class), readPoint(buf), readPoint(buf), buf.readFloat(),
                buf.readVarLong(), buf.readBoolean(), buf.readNullable(b -> new HitVolume(readPoint(b), b.readFloat(), b.readFloat()))));

        private static void writePoint(FriendlyByteBuf buf, Vec3 vec) {
            buf.writeDouble(vec.x);
            buf.writeDouble(vec.y);
            buf.writeDouble(vec.z);
        }

        private static Vec3 readPoint(FriendlyByteBuf buf) {
            return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        }

        @Override
        public Type<Cue> type() { return TYPE; }
    }
}
