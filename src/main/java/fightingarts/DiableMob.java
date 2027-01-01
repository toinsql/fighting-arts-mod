package fightingarts;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Diable.*;

/** Os mesmos desenhos quando quem chuta e uma criatura. O dano e o tempo ficam com FighterGoal. */
final class DiableMob {
    private DiableMob() {}

    private static int tone(Mob mob) {
        var goal = MobStyles.opponent(mob);
        return goal != null && goal.empowered ? FIRE : PLAIN;
    }

    /** O desenho que comeca junto com o golpe, antes de ele acertar. */
    static Fx start(Mob mob, MobTechnique move, long now) {
        int id = mob.getId(), tone = tone(mob), a = tone == PLAIN ? 0 : 1;
        return switch (move.slot()) {
            case MOUTON -> new Fx(Effect.DASH, id, now + 2, 14, tone, 0, mob.position(), mob.getLookAngle());
            case CONCASSE -> new Fx(Effect.FLIPS, id, now + move.windup(), 30, tone, 0, Vec3.ZERO, new Vec3(12, 0, 0));
            case HACHIS -> new Fx(Effect.HACHIS, id, now, HACHIS_END[a] + 8, tone, HACHIS_KICKS[a], Vec3.ZERO, new Vec3(HACHIS_REACH[0], 0, 0));
            default -> new Fx(Effect.PARTY, id, now, PARTY_END + 10, tone, 0, Vec3.ZERO, new Vec3(PARTY_RADIUS, 0, 0));
        };
    }

    static void impact(Mob mob, LivingEntity foe, MobTechnique move, boolean awake, Vec3 point, int combo, int pulse) {
        int tone = awake ? FIRE : PLAIN;
        Vec3 look = point.subtract(mob.getEyePosition()).normalize();
        switch (move.slot()) {
            case 0 -> {
                fx(mob, Effect.SWING, 10, tone, 1 + combo % 3, Vec3.ZERO, Vec3.ZERO);
                fx(mob, Effect.IMPACT, 12, tone, combo % 3 == 2 ? 1 : 0, point, look);
                sound(mob, SoundEvents.PLAYER_ATTACK_SWEEP, .6f, 1.2f);
            }
            case MOUTON -> {
                fx(mob, Effect.SWING, 12, tone, 4, Vec3.ZERO, Vec3.ZERO);
                fx(mob, Effect.IMPACT, 18, tone, 2, point, look);
                sound(mob, SoundEvents.MACE_SMASH_AIR, 1, .8f);
            }
            case CONCASSE -> {
                fx(mob, Effect.STOMP, 26, tone, 0, mob.position(), new Vec3(CONCASSE_RADIUS[0], 0, 0));
                sound(mob, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 1.1f);
            }
            case HACHIS -> {
                fx(mob, Effect.IMPACT, pulse == 4 ? 18 : 10, tone, pulse == 4 ? 2 : 0, point, look);
                sound(mob, SoundEvents.PLAYER_ATTACK_STRONG, .7f, 1.1f + .1f * pulse);
            }
            case LEAP -> {
                fx(mob, Effect.LANDING, 24, tone, 1, mob.position(), Vec3.ZERO);
                sound(mob, SoundEvents.MACE_SMASH_GROUND, .7f, 1.2f);
            }
            default -> {
                fx(mob, Effect.IMPACT, 14, tone, 1, point, look);
                sound(mob, SoundEvents.BREEZE_WHIRL, 1, .9f + .2f * pulse);
            }
        }
    }

    static void awaken(Mob mob, long age) {
        if (age == 8) fx(mob, Effect.FRICTION, IMPACT - 8, FIRE, 0, mob.position(), Vec3.ZERO);
        if (age >= 10 && age < IMPACT && age % 4 == 0) sound(mob, SoundEvents.GRINDSTONE_USE, .35f, .8f + age * .02f);
        if (age != IMPACT) return;
        fx(mob, Effect.AWAKEN, 50, FIRE, 0, mob.position(), new Vec3(8, 0, 0));
        sound(mob, SoundEvents.GENERIC_EXPLODE.value(), 1, .8f);
        sound(mob, SoundEvents.BLAZE_SHOOT, 1.2f, .5f);
    }

    private static void fx(Mob mob, Effect kind, int ticks, int tone, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntity(mob, new Fx(kind, mob.getId(), mob.level().getGameTime(), ticks, tone, n, from, to));
    }

    private static void sound(Mob mob, SoundEvent sound, float volume, float pitch) {
        mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), sound, SoundSource.HOSTILE, volume, Math.clamp(pitch, .5f, 2));
    }
}
