package fightingarts;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Flowery.*;

/** O que muda quando quem finge e uma criatura: as mesmas petalas, o mesmo duble e a mesma parede, com aviso antes de cada golpe. */
final class FloweryMob {
    private FloweryMob() {}

    private static Vec3 flat(Mob mob, Vec3 to) {
        Vec3 way = to.subtract(mob.position()).multiply(1, 0, 1);
        return way.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, mob.getYRot()) : way.normalize();
    }

    /** O golpe de um mob ja deu o dano dele. Mentira deixa petala, verdade cobra. @return quanto o golpe de verdade vale a mais, em vezes */
    static double toll(Mob mob, LivingEntity foe, MobTechnique move, int combo, int pulse) {
        boolean honest = move.slot() == KICK || move.slot() == LEAP || move.slot() == 0 && combo == 2 || move.slot() == CAST && pulse >= StyleCameo.TROUPE - 1;
        if (!honest) return 0;
        return PaperProps.petals(mob, foe) * .22;
    }

    /** Depois que o golpe entrou. */
    static void landed(Mob mob, LivingEntity foe, MobTechnique move, int combo, int pulse) {
        boolean honest = move.slot() == KICK || move.slot() == LEAP || move.slot() == 0 && combo == 2 || move.slot() == CAST && pulse >= StyleCameo.TROUPE - 1;
        if (honest) PaperProps.collect(mob, foe);
        else PaperProps.plant(mob, foe, 1);
    }

    static void impact(Mob mob, LivingEntity foe, MobTechnique move, boolean awake, Vec3 point, int combo, int pulse) {
        Vec3 look = point.subtract(mob.getEyePosition()).normalize();
        switch (move.slot()) {
            case 0 -> {
                PaperProps.fx(mob, Effect.SWING, 10, awake, 1 + combo % 3, Vec3.ZERO, Vec3.ZERO);
                PaperProps.sound(mob, mob.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .6f, 1.2f);
            }
            case KICK -> {
                PaperProps.pierce(mob, mob.position(), look);
                PaperProps.fx(mob, Effect.KICK, 24, awake, 1, point, look);
                PaperProps.sound(mob, mob.position(), SoundEvents.MACE_SMASH_AIR, 1, 1.1f);
            }
            case DOUBLE -> {
                Vec3 at = mob.position();
                PaperProps.fx(mob, Effect.VANISH, 18, awake, 0, at, new Vec3(mob.getYRot(), 0, 0));
                PaperProps.spawnDouble(mob, at, mob.getYRot(), awake);
                Vec3 back = flat(mob, foe.position()).scale(-.8);
                mob.setDeltaMovement(back.x, .28, back.z);
                mob.hasImpulse = true;
                PaperProps.sound(mob, at, SoundEvents.ENDER_EYE_DEATH, .8f, 1.5f);
                PaperProps.board(mob, at, 1, 1);
            }
            case WALL -> PaperProps.build(mob, flat(mob, foe.position()), awake);
            case LEAP -> {
                PaperProps.fx(mob, Effect.LANDING, 24, awake, 1, foe.position(), Vec3.ZERO);
                PaperProps.sound(mob, mob.position(), SoundEvents.MACE_SMASH_GROUND, .7f, 1.2f);
            }
            case CAST -> {
                PaperProps.fx(mob, Effect.CAMEO, CAST_RUN + 14, true, (int) (mob.level().getGameTime() / 200) * 8 + pulse % 7, point, new Vec3(mob.getYRot(), 0, 0));
                PaperProps.sound(mob, point, SoundEvents.BOOK_PAGE_TURN, 1.1f, .9f + pulse * .08f);
            }
            default -> {}
        }
    }

    static void awaken(Mob mob, long age) {
        if (age == 3) PaperProps.fx(mob, Effect.TROUPE, IMPACT - 3, true, mob.getId() * 31, mob.position(), new Vec3(mob.getYRot(), 0, 0));
        if (age != IMPACT) return;
        PaperProps.fx(mob, Effect.AWAKEN, 44, true, mob.getId() * 31, mob.position(), new Vec3(14, 0, 0));
        PaperProps.sound(mob, mob.position(), SoundEvents.TOTEM_USE, 1, .8f);
    }
}
