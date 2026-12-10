package fightingarts;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Shared eligibility. Each action still decides its shape, range and contact timing. */
final class CombatTargets {
    private CombatTargets() {}

    static boolean valid(Player attacker, LivingEntity target) {
        return target != attacker && target.isAlive() && target.isAttackable() && !target.isSpectator()
                && !attacker.isAlliedTo(target) && (!(target instanceof Player other) || attacker.canHarmPlayer(other));
    }

    static boolean direct(ServerPlayer attacker, Entity target) {
        return target instanceof LivingEntity living && valid(attacker, living)
                && attacker.canInteractWithEntity(living.getBoundingBox(), 1.0) && attacker.hasLineOfSight(living);
    }
}
