package fightingarts;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class CombatRestrictions {
    private CombatRestrictions() {}
    public static java.util.function.Predicate<Player> clientAttackMode=player->false;
    public static boolean active(Player player) {
        return player instanceof ServerPlayer serverPlayer
                ? StyleService.inAttackMode(serverPlayer) : player.level().isClientSide && clientAttackMode.test(player);
    }
    public static boolean blocksCombatActions(LivingEntity entity) {
        return SantoryuSkills.stunned(entity) || EnxadaSkills.restrained(entity) || MatterDomain.restricted(entity) || FloweryFountain.boxed(entity);
    }

    public static boolean movementRestrained(LivingEntity entity) {
        return EnxadaSkills.restrained(entity) || MatterDomain.heldTarget(entity);
    }

    @SubscribeEvent
    public static void mount(EntityMountEvent event) {
        // A prison of a boss still closes around a fighter. Nobody climbs into one.
        if (event.isMounting() && event.getEntityMounting() instanceof Player player && !Bodies.strikable(event.getEntityBeingMounted())
                && (active(player) || blocksCombatActions(player))) event.setCanceled(true);
    }

    @SubscribeEvent public static void attack(net.neoforged.neoforge.event.entity.player.AttackEntityEvent event) {
        if (blocksCombatActions(event.getEntity()) || event.getEntity() instanceof ServerPlayer player
                && (StyleDefense.disarmed(player) || StyleDefense.guarding(player) || SantoryuSkills.visionActive(player))) event.setCanceled(true);
    }
    @SubscribeEvent public static void damage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getSource().is(EnxadaSkills.PERIODIC_DAMAGE)) return;
        if (event.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker
                && (SantoryuSkills.stunned(attacker) || EnxadaSkills.restrained(attacker) || StyleDefense.disarmed(attacker)
                        || attacker instanceof ServerPlayer player && SantoryuSkills.visionActive(player))) event.setCanceled(true);
    }
    @SubscribeEvent public static void leftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (active(event.getEntity()) || blocksCombatActions(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent public static void breakBlock(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && (MatterDomain.restricted(p) || active(p) && !SantoryuSkills.cuttingBlock(p,event.getPos())
                && !HighwoodEffects.checking(event) && !EnxadaSoil.checking(p, event.getPos()) && !MatterTerrain.cutting(p, event.getPos()) && !SaqueCut.cutting(p, event.getPos()))) event.setCanceled(true);
    }
    @SubscribeEvent public static void useBlock(PlayerInteractEvent.RightClickBlock event) {
        if (blocksCombatActions(event.getEntity()) || active(event.getEntity())
                && !event.getLevel().getBlockState(event.getPos()).is(Bodies.USABLE)) event.setCanceled(true);
    }
    @SubscribeEvent public static void useItem(PlayerInteractEvent.RightClickItem event) {
        if (blocksCombatActions(event.getEntity()) || active(event.getEntity())) event.setCanceled(true);
    }
    @SubscribeEvent public static void useEntity(PlayerInteractEvent.EntityInteract event) {
        // Who comes back from a mission speaks to the master with the blades still in the hands.
        if (blocksCombatActions(event.getEntity()) || active(event.getEntity()) && !(event.getTarget() instanceof StyleMaster)) event.setCanceled(true);
    }
    @SubscribeEvent public static void useEntitySpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (blocksCombatActions(event.getEntity()) || active(event.getEntity()) && !(event.getTarget() instanceof StyleMaster)) event.setCanceled(true);
    }
}
