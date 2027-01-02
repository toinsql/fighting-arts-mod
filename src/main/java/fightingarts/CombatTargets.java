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
                && !FloweryFountain.ally(attacker, target) && !attacker.isAlliedTo(target) && !(target instanceof PaperEntity paper && paper.owner() == attacker) && !(target instanceof GhostEntity ghost && ghost.owner() == attacker) && (!(target instanceof Player other) || attacker.canHarmPlayer(other));
    }

    static boolean direct(ServerPlayer attacker, Entity target) {
        if (Bodies.strikable(target)) return attacker.canInteractWithEntity(target.getBoundingBox(), 1.0);
        LivingEntity living = Bodies.living(target);
        return living != null && valid(attacker, living)
                && attacker.canInteractWithEntity(Bodies.box(living), 1.0) && Bodies.sees(attacker, living);
    }
}
