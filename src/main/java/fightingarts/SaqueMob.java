package fightingarts;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Saque.*;

/** O que muda quando quem saca e uma criatura: os mesmos teleportes e desenhos, com aviso antes. Uma criatura nunca corta o mundo. */
final class SaqueMob {
    private SaqueMob() {}

    private static void send(Mob mob, Effect kind, int ticks, boolean awake, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntity(mob, new Fx(kind, mob.getId(), mob.level().getGameTime(), ticks, awake, n, from, to));
    }

    private static void sound(Mob mob, SoundEvent sound, float volume, float pitch) {
        mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    private static Vec3 flat(Mob mob, Vec3 to) {
        Vec3 way = to.subtract(mob.position()).multiply(1, 0, 1);
        return way.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, mob.getYRot()) : way.normalize();
    }

    /** Um lugar em pe perto deste, ou null se ele cairia, se afogaria ou atravessaria uma parede. */
    private static Vec3 footing(Mob mob, Vec3 at) {
        var level = mob.level();
        if (!level.hasChunkAt(BlockPos.containing(at)) || !level.getWorldBorder().isWithinBounds(at.x, at.z)) return null;
        Vec3 chest = mob.position().add(0, mob.getBbHeight() * .7, 0), over = at.add(0, mob.getBbHeight() * .7, 0);
        if (level.clip(new ClipContext(chest, over, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)).getType() != HitResult.Type.MISS) return null;
        var floor = level.clip(new ClipContext(over, at.add(0, -4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, mob));
        if (floor.getType() == HitResult.Type.MISS || !level.getFluidState(floor.getBlockPos()).isEmpty()) return null;
        Vec3 foot = new Vec3(at.x, floor.getLocation().y, at.z);
        return level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(foot).deflate(1e-3)) ? foot : null;
    }

    private static boolean blink(Mob mob, Vec3 to, boolean awake) {
        if (to == null) return false;
        Vec3 from = mob.position();
        mob.getNavigation().stop();
        mob.teleportTo(to.x, to.y, to.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance = 0;
        send(mob, Effect.BLINK, 14, awake, 1, from, to);
        sound(mob, SoundEvents.BREEZE_SHOOT, .55f, 1.6f);
        return true;
    }

    /** @param left ticks ate o golpe */
    static void prepare(Mob mob, LivingEntity foe, MobTechnique move, Vec3 aim, long left, int pulse) {
        if (move.id().equals("pisada") && pulse == 0) {
            if (left == 7) {
                Vec3 up = mob.position().add(0, 5, 0);
                if (mob.level().noCollision(mob, mob.getBoundingBox().expandTowards(0, 5, 0))) blink(mob, up, false);
            } else if (left < 7) mob.setDeltaMovement(Vec3.ZERO);
            mob.fallDistance = 0;
        }
        if (move.id().equals("corte_rubro") && left > 0 && left < 26 && !mob.onGround()) mob.setDeltaMovement(0, .04, 0);
        if (move.id().equals("corte_rubro") && left == 26) mob.setDeltaMovement(0, .32, 0);
    }

    /** Chega onde o golpe vai ser. A mira foi travada no comeco, entao quem saiu do lugar escapa. */
    static void arrive(Mob mob, LivingEntity foe, MobTechnique move, Vec3 aim, int pulse, long now) {
        Vec3 way = flat(mob, aim), mark = new Vec3(aim.x, Math.min(foe.getY(), aim.y), aim.z);
        double gap = 1.2 + foe.getBbWidth() / 2;
        switch (move.id()) {
            case "iai" -> blink(mob, footing(mob, mark.subtract(way.scale(gap))), false);
            case "viagem" -> {
                double turn = now * 2.4 + mob.getId();
                blink(mob, footing(mob, mark.add(Math.cos(turn) * (gap + .5), 0, Math.sin(turn) * (gap + .5))), false);
            }
            case "ziguezague" -> {
                if (pulse != 0) return;
                Vec3 from = mob.position(), to = footing(mob, mark.add(way.scale(3)));
                if (to == null) to = footing(mob, mark.subtract(way.scale(gap)));
                if (to == null) return;
                send(mob, Effect.ZIGZAG, ZIG_CLICK - ZIG_FROM, true, 0, from, to);
                mob.teleportTo(to.x, to.y, to.z);
                mob.setDeltaMovement(Vec3.ZERO);
            }
            case "pisada" -> {
                Vec3 to = footing(mob, mark.subtract(way.scale(gap * .6)));
                if (to == null) to = footing(mob, mob.position().add(0, .1, 0));
                if (to != null && !mob.onGround()) blink(mob, to, false);
                mob.fallDistance = 0;
            }
            default -> {}
        }
    }

    /** O golpe acabou. */
    static void leave(Mob mob, LivingEntity foe, MobTechnique move, long now) {
        if (move.id().equals("recuo")) {
            Vec3 back = flat(mob, foe.position()).scale(-1);
            for (double far = 6; far >= 2; far -= 2) if (blink(mob, footing(mob, mob.position().add(back.scale(far))), false)) break;
        }
        mob.fallDistance = 0;
        if (move.slot() == 0) return;
        send(mob, Effect.CLICK, 12, false, 1, mob.position(), Vec3.ZERO);
        sound(mob, SoundEvents.IRON_TRAPDOOR_CLOSE, .5f, 1.9f);
        sound(mob, SoundEvents.AMETHYST_BLOCK_HIT, .8f, 1.5f);
    }

    static Fx jaws(Mob mob, LivingEntity foe, long now) {
        var floor = mob.level().clip(new ClipContext(foe.position().add(0, .3, 0), foe.position().add(0, -6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, foe));
        // Os dentes comecam a sair antes do primeiro golpe: da tempo de sair de cima.
        return new Fx(Effect.FANGS, mob.getId(), now + 12 - FANGS_AT, BITE_AT + 30, true, 0, floor.getLocation(), new Vec3(3, 0, 0));
    }

    static void draw(Mob mob, LivingEntity foe, MobTechnique move, boolean awake, Vec3 point, long now, int pulse) {
        Vec3 feet = mob.position(), look = point.subtract(mob.getEyePosition()).normalize(), chest = new Vec3(0, mob.getBbHeight() * .55, 0);
        switch (move.id()) {
            case "basic" -> {
                var goal = MobStyles.opponent(mob);
                send(mob, Effect.SWING, 9, awake, goal == null ? 1 : 1 + goal.strike % 3, feet, look);
                sound(mob, SoundEvents.PLAYER_ATTACK_SWEEP, .6f, 1.3f);
            }
            case "iai" -> {
                send(mob, Effect.RIFT, RUSH_CLICK - RUSH_AT, awake, 1, feet.add(chest).subtract(look.scale(2.5)), point.add(look.scale(1.4)));
                sound(mob, SoundEvents.PLAYER_ATTACK_CRIT, 1, .8f);
            }
            case "recuo" -> send(mob, Effect.SWING, 10, awake, 5, feet, look);
            case "pisada" -> {
                send(mob, Effect.SLAM, 30, awake, awake ? 2 : 0, feet, new Vec3(STOMP_WIDE[0], 0, 0));
                sound(mob, SoundEvents.MACE_SMASH_GROUND, 1, 1);
            }
            case "viagem" -> send(mob, Effect.PASS, 8, awake, pulse, point, look);
            case "ziguezague" -> { if (pulse > 0) send(mob, Effect.STRUCK, 14, true, 5, point, look); }
            case "boca" -> sound(mob, SoundEvents.EVOKER_FANGS_ATTACK, 1.2f, pulse == 0 ? .8f : .5f);
            case "corte_rubro" -> {
                Vec3 eye = mob.getEyePosition();
                var yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
                var pitch = (float) -Math.toDegrees(Math.asin(Math.clamp(look.y, -1, 1)));
                Vec3[] fan = fan(pitch, yaw, -.8, -.2, .8, .2);
                PacketDistributor.sendToPlayersTrackingEntity(mob, new Slice(mob.getId(), now, eye, fan[0], fan[1], 20, new Vec3[]{point}));
                sound(mob, SoundEvents.TRIDENT_THUNDER.value(), 1.4f, .6f);
            }
            default -> {}
        }
    }

    static void awaken(Mob mob, long age) {
        if (age == 8) send(mob, Effect.GATHER, IMPACT - 8, true, 1, mob.position(), new Vec3(6, 0, 0));
        if (age != IMPACT) return;
        send(mob, Effect.AWAKEN, 44, true, 0, mob.position(), new Vec3(14, 0, 0));
        sound(mob, SoundEvents.TRIDENT_THUNDER.value(), 1.1f, .6f);
    }
}
