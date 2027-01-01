package fightingarts;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Flowery.*;

/** O que muda quando quem planta e uma criatura: o mesmo branco antes da Jarona, e o mesmo tombo para quem for defendido nele. */
final class FloweryMob {
    private FloweryMob() {}

    static void impact(Mob mob, LivingEntity foe, MobTechnique move, boolean awake, Vec3 point, int combo) {
        Vec3 look = point.subtract(mob.getEyePosition()).normalize();
        switch (move.slot()) {
            case 0 -> {
                FloweryGarden.fx(mob, Effect.SWING, 10, awake, 1 + combo % 3, Vec3.ZERO, Vec3.ZERO);
                FloweryGarden.sound(mob, mob.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .6f, 1.2f);
            }
            case JARONA -> {
                // O azul do bambuzal dele tambem quebra.
                for (double d = 0; d < 1; d += .2) FloweryGarden.pass(mob, mob.position().lerp(foe.position(), d));
                FloweryGarden.fx(mob, Effect.CLASH, 26, awake, 0, point, look);
                FloweryGarden.sound(mob, mob.position(), SoundEvents.MACE_SMASH_AIR, 1, 1.1f);
            }
            case BAMBOO -> FloweryGarden.bamboo(mob, look, foe, awake, 1);
            case THORNS -> FloweryGarden.thorns(mob, look, foe, awake, 1);
            case LEAP -> {
                FloweryGarden.fx(mob, Effect.LANDING, 24, awake, 1, foe.position(), Vec3.ZERO);
                FloweryGarden.sound(mob, mob.position(), SoundEvents.MACE_SMASH_GROUND, .7f, 1.2f);
            }
            case FRIENDS -> FloweryGarden.friends(mob, look, foe, 1);
            default -> {}
        }
    }

    /** O golpe foi defendido. raised = quando a guarda subiu. Se foi no branco, a criatura cai. */
    static void refused(Mob mob, MobTechnique move, long began, long raised) {
        if (move.slot() != JARONA || raised < began + WHITE_AT[0]) return;
        Vec3 back = mob.getLookAngle().multiply(-1, 0, -1).normalize();
        FloweryGarden.fx(mob, Effect.FALL, 24, false, 0, mob.position().add(0, 1, 0), back.scale(-1));
        FloweryGarden.sound(mob, mob.position(), SoundEvents.SHIELD_BREAK, .8f, 1.1f);
        mob.setDeltaMovement(back.x * .5, .36, back.z * .5);
        mob.hasImpulse = true;
        if (!Bodies.unshaken(mob)) SantoryuSkills.stunWithMomentum(mob, 28);
    }

    static void awaken(Mob mob, long age) {
        if (age == 3) FloweryGarden.fx(mob, Effect.ORBIT, IMPACT - 3, true, 0, mob.position(), new Vec3(mob.getYRot(), 0, 0));
        if (age != IMPACT) return;
        FloweryGarden.fx(mob, Effect.AWAKEN, 44, true, 0, mob.position(), new Vec3(14, 0, 0));
        FloweryGarden.sound(mob, mob.position(), SoundEvents.TOTEM_USE, 1, .9f);
    }
}
