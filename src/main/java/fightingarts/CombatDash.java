package fightingarts;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class CombatDash {
    // The measures of the dodge step of Zenith, which gives way to this one when both mods are installed.
    public static final int COOLDOWN = 17;
    /** How long the dash holds back every other action. */
    public static final int DURATION = 4;
    /** How long the blows of a boss pass through. */
    public static final int SAFE = 9;
    public static final double GROUND_SPEED = 1.02, AIR_SPEED = .8, HOP = .16;
    private static final float HUNGER = .25f;
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();

    private CombatDash() {}

    static boolean moving(ServerPlayer player) {
        State state = STATES.get(player);
        return state != null && state.move != null && state.move.level == player.level();
    }

    /** Ticks for which the blows of a boss still pass through. */
    static long safe(ServerPlayer player) {
        State state = STATES.get(player);
        return state == null ? 0 : Math.max(0, state.safeUntil - player.level().getGameTime());
    }

    static void request(ServerPlayer player, int forward, int left) {
        if (Math.abs(forward) > 1 || Math.abs(left) > 1 || !eligible(player)) return;
        var level = player.serverLevel();
        long now = level.getGameTime();
        State state = STATES.computeIfAbsent(player, ignored -> new State());
        if (state.move != null || now < state.ready || player.getFoodData().getFoodLevel() <= 0) return;
        if (forward == 0 && left == 0) forward = -1;
        Vec3 heading = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 lateral = new Vec3(heading.z, 0, -heading.x);
        Vec3 direction = heading.scale(forward).add(lateral.scale(left)).normalize();

        CombatBuffer.clear(player);
        state.ready = now + COOLDOWN;
        state.safeUntil = now + SAFE;
        state.move = new Move(level, direction, now + DURATION);
        player.causeFoodExhaustion(HUNGER);
        // The client of the player takes the impulse from this cue, so that walls, slopes and moving decks count.
        CombatFeedback.emit(player, null, CombatFeedback.Kind.DASH_START, player.position(), direction, player.onGround() ? 0 : 1);
    }

    private static boolean eligible(ServerPlayer player) {
        StyleState style = StyleService.current(player);
        long now = player.level().getGameTime();
        return style != null && StyleService.canActIgnoringDash(player, style.style())
                && !StyleService.isDashLocked(style.phase(), style.combo(), now - style.comboStart())
                && !StyleService.specialMovement(player) && !StyleDefense.guarding(player) && !StyleDefense.disarmed(player)
                && !CombatConsumables.using(player) && !player.isUsingItem()
                && !SantoryuSkills.busy(player) && !SantoryuSkills.visionActive(player) && !EnxadaSkills.busy(player) && !KungFuSkills.busy(player) && !SaqueSkills.busy(player) && !TeatroSkills.busy(player) && !FlowerySkills.busy(player) && !DiableSkills.busy(player) && !NunchakuSkills.busy(player) && !BoxeSkills.busy(player) && !PistolasSkills.busy(player) && !BastaoSkills.busy(player) && !YoyoSkills.busy(player) && !EsgrimaSkills.busy(player) && !EsgrimaSkills.walksOnly(player) && !HighwoodSkills.busy(player)
                && !MatterSkills.busy(player) && !MatterSkills.bladesAway(player) && !MatterChainRide.riding(player)
                && !player.getAbilities().flying && !player.isFallFlying() && !player.onClimbable()
                && player.containerMenu == player.inventoryMenu;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        // The connection restores its pre-tick position after PlayerTickEvent.Post.
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) tick(player);
    }

    private static void tick(ServerPlayer player) {
        State state = STATES.get(player);
        if (state == null) return;
        Move move = state.move;
        if (move == null) return;
        if (move.level != player.level() || !eligible(player) || player.level().getGameTime() >= move.end) end(player, state);
    }

    private static void end(ServerPlayer player, State state) {
        Move move = state.move;
        state.move = null;
        if (move.level == player.level())
            CombatFeedback.emit(player, null, CombatFeedback.Kind.DASH_END, player.position(), move.direction, 0);
    }

    /** Like the step of Zenith, only against bosses: a dash never makes a player safe from other players. */
    @SubscribeEvent
    public static void dodged(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Bodies.unshaken(event.getSource().getEntity())) return;
        State state = STATES.get(player);
        if (state != null && player.level().getGameTime() <= state.safeUntil) {
            event.setCanceled(true);
            Mastery.defended(player, "dodge", event.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity foe ? foe : null);
        }
    }

    @SubscribeEvent
    public static void damaged(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getEntity() instanceof ServerPlayer player)) return;
        State state = STATES.get(player);
        if (state != null && state.move != null) end(player, state);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) STATES.remove(player);
    }

    private static final class State {
        long ready;
        long safeUntil = Long.MIN_VALUE;
        Move move;
    }

    private static final class Move {
        final ServerLevel level;
        final Vec3 direction;
        final long end;

        Move(ServerLevel level, Vec3 direction, long end) {
            this.level = level;
            this.direction = direction;
            this.end = end;
        }
    }
}
