package fightingarts;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pushes that scrape over the ground: fast at first, then the feet find grip. The server decides who is pushed and
 * moves creatures. A player moves on the own client, with the same curve.
 */
public final class CombatSlide {
    /** A skill holds him in the air. An ordinary server throws out whoever floats for four seconds, so call it every tick. */
    static void aloft(ServerPlayer player) {
        ((fightingarts.client.mixin.FloatingAccessor) player.connection).fightingarts$floating(0);
    }

    /** Speed that is left when a body that was thrown touches the ground. */
    public static final double LANDING = .62;
    private static final double LEAST = .07;
    private static final int LONGEST_FLIGHT = 50;
    private static final Map<LivingEntity, Slide> SLIDES = new WeakHashMap<>();
    private static final Map<LivingEntity, Push> PENDING = new LinkedHashMap<>();

    private CombatSlide() {}

    private record Push(Vec3 direction, double speed, double lift) {}

    /** Share of the first speed after some ticks on the ground. */
    public static double grip(double age, int ticks) {
        return Math.pow(Math.clamp(1 - age / ticks, 0, 1), 1.6);
    }

    /** Light pushes stop sooner, so that they do not take the control for long. */
    public static int ticks(double speed) {
        return speed < .24 ? 6 : 11;
    }

    /**
     * Who is guarding still gives ground, and the attacker feels the clash too. After a parry only the attacker is
     * thrown back.
     */
    static void clash(LivingEntity defender, LivingEntity attacker, Vec3 towardAttack, float damage, boolean parry) {
        if (!parry) push(defender, towardAttack.scale(-1), Math.clamp(.25 + damage * .016, .28, .54), 0);
        if (attacker != null) push(attacker, towardAttack, parry ? .38 : .17, 0);
    }

    /** The blows of a combo keep the target in reach. The last one throws it. */
    static void blow(ServerPlayer player, LivingEntity target, boolean last, boolean counter) {
        Vec3 way = target.position().subtract(player.position()).multiply(1, 0, 1);
        if (way.lengthSqr() < 1e-4) way = Vec3.directionFromRotation(0, player.getYRot());
        if (counter) push(target, way, .56, .28);
        else if (last) push(target, way, .48, .25);
        else push(target, way, .16, 0);
    }

    static void push(LivingEntity entity, Vec3 direction, double speed, double lift) {
        double hold = entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        speed *= 1 - hold;
        if (entity.level().isClientSide || speed < LEAST || !movable(entity)) return;
        Push before = PENDING.get(entity);
        if (before == null || before.speed < speed)
            PENDING.put(entity, new Push(direction.multiply(1, 0, 1).normalize(), speed, lift * (1 - hold)));
    }

    /** A blow that only keeps its target in reach. Whoever gets one against a wall has not been thrown at it. */
    static boolean light(LivingEntity entity) {
        Slide slide = SLIDES.get(entity);
        return slide != null && slide.light;
    }

    /** Something else took over, like a wall. */
    static void stop(LivingEntity entity) {
        SLIDES.remove(entity);
        PENDING.remove(entity);
    }

    private static boolean movable(LivingEntity entity) {
        return entity.isAlive() && !Bodies.unshaken(entity) && !entity.isPassenger() && !entity.isInWater() && !entity.isInLava() && !entity.noPhysics
                && !SantoryuSkills.stunned(entity) && !(entity instanceof ServerPlayer player
                && (player.isSpectator() || player.getAbilities().flying || player.isFallFlying() || CombatDash.moving(player)));
    }

    /** Runs after the hits of the tick, because vanilla adds its own knockback once the damage went through. */
    @SubscribeEvent
    public static void begin(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        var pushes = Map.copyOf(PENDING);
        PENDING.clear();
        pushes.forEach((entity, push) -> {
            if (!movable(entity)) return;
            Vec3 before = entity.getDeltaMovement();
            // A knockback enchantment or a sprint still adds to the blow.
            double speed = push.speed + .3 * Math.max(0, before.horizontalDistance() - .45);
            Slide old = SLIDES.get(entity);
            if (old != null && old.speed() > speed) return;
            var slide = new Slide(push.direction, speed, push.lift);
            Vec3 motion = push.direction.scale(speed).add(0, push.lift > 0 ? push.lift : entity.onGround() ? 0 : Math.min(before.y, 0), 0);
            entity.setDeltaMovement(motion);
            entity.hasImpulse = true;
            if (entity instanceof Mob mob) mob.getNavigation().stop();
            if (!(entity instanceof ServerPlayer)) {
                SLIDES.put(entity, slide);
                entity.hurtMarked = true;
            } else entity.hurtMarked = false;
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new Start(entity.getId(), entity.level().getGameTime(),
                    push.direction.x, push.direction.z, (float) speed, (float) push.lift));
        });
    }

    @SubscribeEvent
    public static void move(EntityTickEvent.Pre event) {
        if (SLIDES.isEmpty() || !(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide) return;
        Slide slide = SLIDES.get(entity);
        if (slide == null) return;
        if (!movable(entity) || ++slide.life > LONGEST_FLIGHT) {
            SLIDES.remove(entity);
            return;
        }
        if (!slide.grounded) {
            if (slide.life < 3 || !entity.onGround()) return;
            slide.grounded = true;
            slide.speed *= LANDING;
            slide.ticks = ticks(slide.speed);
        }
        Vec3 motion = slide.direction.scale(slide.speed());
        entity.setDeltaMovement(motion.x, entity.getDeltaMovement().y, motion.z);
        if (++slide.age >= slide.ticks) SLIDES.remove(entity);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity entity)) return;
        SLIDES.remove(entity);
        PENDING.remove(entity);
    }

    private static final class Slide {
        final Vec3 direction;
        final boolean light;
        double speed;
        int ticks, age, life;
        boolean grounded;

        Slide(Vec3 direction, double speed, double lift) {
            this.direction = direction;
            this.speed = speed;
            this.ticks = CombatSlide.ticks(speed);
            this.light = speed < .24;
            this.grounded = lift <= 0;
        }

        double speed() {
            return speed * grip(age, ticks);
        }
    }

    /** @param lift 0 when the feet never leave the ground */
    public record Start(int entity, long tick, double x, double z, float speed, float lift) implements CustomPacketPayload {
        static final Type<Start> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "combat_slide"));
        static final StreamCodec<RegistryFriendlyByteBuf, Start> CODEC = StreamCodec.of((buf, start) -> {
            buf.writeVarInt(start.entity);
            buf.writeVarLong(start.tick);
            buf.writeDouble(start.x);
            buf.writeDouble(start.z);
            buf.writeFloat(start.speed);
            buf.writeFloat(start.lift);
        }, buf -> new Start(buf.readVarInt(), buf.readVarLong(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat()));

        public Vec3 direction() {
            return new Vec3(x, 0, z);
        }

        @Override
        public Type<Start> type() { return TYPE; }
    }
}
