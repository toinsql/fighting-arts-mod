package fightingarts.client;

import fightingarts.MatterNetwork;
import fightingarts.StyleId;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/** Delegates flight and the eye mesh to the installed Punchy packs and renderers. */
public final class MatterPunchy {
    private static final ResourceLocation FLIGHT_PACK = ResourceLocation.fromNamespaceAndPath(
            "punchy_moves", "animations/creator/player-general.animation.json");
    private static final ThreadLocal<Float> EYE_LIGHT = new ThreadLocal<>();

    private MatterPunchy() {}

    static boolean flightAvailable() {
        return ModList.get().isLoaded("punchy_moves")
                && Minecraft.getInstance().getResourceManager().getResource(FLIGHT_PACK).isPresent();
    }

    public static boolean usesFlight(AbstractClientPlayer player) {
        var style = AnimationRenderer.STATES.get(player.getUUID());
        var state = MatterClient.status(player.getUUID());
        if (style == null || style.style() != StyleId.MATERIA || state == null) return false;
        if (!style.phase().equals("ACTIVE")) return false;
        if (state.has(MatterNetwork.ANGEL_PREPARING)) return player.level().getGameTime() - state.angelStart() >= 16;
        return state.has(MatterNetwork.FLYING);
    }

    public static Float beginEyes(AbstractClientPlayer player, float partial) {
        var previous = EYE_LIGHT.get();
        EYE_LIGHT.set(eyeLight(player, partial));
        return previous;
    }

    public static void endEyes(Float previous) {
        if (previous == null) EYE_LIGHT.remove();
        else EYE_LIGHT.set(previous);
    }

    static float eyeLight(AbstractClientPlayer player, float partial) {
        var status = MatterClient.status(player.getUUID());
        if (status != null && status.has(MatterNetwork.ANGEL)) return 0;
        return (float)MatterCinematic.eyeLight(player, partial);
    }

    public static boolean whiteEyePiece(int category) {
        return (category & 3) != 0 && eyeGlowActive();
    }

    public static boolean eyeGlowActive() {
        var power = EYE_LIGHT.get();
        return power != null && power > .14f;
    }
}
