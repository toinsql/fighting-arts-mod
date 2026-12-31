package fightingarts.client;

import fightingarts.StyleService;
import fightingarts.StyleState;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

final class AttackHotbar {
    static final int SLIDE_TICKS = 7;
    private static final int SLIDE_DISTANCE = 70;
    private static final Set<ResourceLocation> STATUS_LAYERS = Set.of(
            VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.ARMOR_LEVEL,
            VanillaGuiLayers.FOOD_LEVEL, VanillaGuiLayers.AIR_LEVEL, VanillaGuiLayers.VEHICLE_HEALTH,
            VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.JUMP_METER, VanillaGuiLayers.OVERLAY_MESSAGE);
    private static long attackRise = Long.MIN_VALUE;
    private static long vanillaRise = Long.MIN_VALUE;
    private static double sheathOffset;

    private AttackHotbar() {}

    static void stateChanged(StyleState previous, StyleState next) {
        switch (next.phase()) {
            case StyleService.SIMPLE_DRAWING -> attackRise = next.phaseStart() + SLIDE_TICKS;
            case "ACTIVE" -> {
                if (previous == null || (!StyleService.SIMPLE_DRAWING.equals(previous.phase())
                        && !"ACTIVE".equals(previous.phase()))) attackRise = next.phaseStart();
            }
            case "OFF" -> {
                if (previous != null && !"OFF".equals(previous.phase())) vanillaRise = next.phaseStart();
            }
            case "SHEATHING" -> {
                if (previous != null && !"SHEATHING".equals(previous.phase())) {
                    sheathOffset = offset(previous, next.phaseStart());
                }
            }
        }
    }

    static void reset() {
        vanillaRise = Long.MIN_VALUE;
        attackRise = Long.MIN_VALUE;
        sheathOffset = 0;
    }

    /** What other mods draw around the food goes wherever the food goes: saturation, the stamina of ParCool and the mana of Iron's Spells. */
    private static boolean ofFood(net.minecraft.resources.ResourceLocation layer) {
        return switch (layer.getNamespace()) {
            case "appleskin", "parcool" -> true;
            case "irons_spellbooks" -> layer.getPath().equals("mana_overlay");
            default -> false;
        };
    }

    static void render(RenderGuiLayerEvent.Pre event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.player.isSpectator()) return;
        double now = mc.level.getGameTime() + (double) event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (MatterClient.domainBlack(now) >= 1 || MatterClient.domainTargetView()) return;
        boolean hotbar = event.getName().equals(VanillaGuiLayers.HOTBAR);
        boolean itemName = event.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME);
        boolean statusLayer = STATUS_LAYERS.contains(event.getName()) || ofFood(event.getName());
        if (!hotbar && !itemName && !statusLayer) return;

        StyleState state = StyleClient.local();
        String phase = state == null ? "OFF" : state.phase();
        double offset = offset(state, now);
        boolean off = phase.equals("OFF");
        if (off && offset == 0) return;
        boolean vanillaHotbar = off || phase.equals("DRAWING")
                || (phase.equals(StyleService.SIMPLE_DRAWING) && now < attackRise);

        var graphics = event.getGuiGraphics();
        if (statusLayer || hotbar && vanillaHotbar || itemName && off) {
            double layerOffset = statusLayer && !vanillaHotbar ? offset - CombatHud.lift(state, now) : offset;
            if (layerOffset == 0) return;
            event.setCanceled(true);
            if (offset >= SLIDE_DISTANCE) return;
            graphics.pose().pushPose();
            graphics.pose().translate(0, layerOffset, 0);
            try {
                event.getLayer().render(graphics, event.getPartialTick());
            } finally {
                graphics.pose().popPose();
            }
            return;
        }
        event.setCanceled(true);
        if (!hotbar || offset >= SLIDE_DISTANCE || Minecraft.getInstance().options.hideGui) return;
        graphics.pose().pushPose();
        graphics.pose().translate(0, offset, 0);
        CombatHud.skills(graphics, state, now);
        graphics.pose().popPose();
    }

    private static double offset(StyleState state, double now) {
        if (state == null || state.phase().equals("OFF")) {
            return SLIDE_DISTANCE * (1 - ease((now - vanillaRise) / SLIDE_TICKS));
        }
        double phaseProgress = (now - state.phaseStart()) / SLIDE_TICKS;
        return switch (state.phase()) {
            case "DRAWING", "UPGRADING", StyleService.AWAKENING -> SLIDE_DISTANCE * ease(phaseProgress);
            case "SHEATHING" -> sheathOffset + (SLIDE_DISTANCE - sheathOffset) * ease(phaseProgress);
            case StyleService.SIMPLE_DRAWING -> now < attackRise
                    ? SLIDE_DISTANCE * ease(phaseProgress)
                    : SLIDE_DISTANCE * (1 - ease((now - attackRise) / SLIDE_TICKS));
            default -> SLIDE_DISTANCE * (1 - ease((now - attackRise) / SLIDE_TICKS));
        };
    }

    static boolean loweringVanillaHand(StyleState state, double now) {
        return state != null && (state.phase().equals(StyleService.SIMPLE_DRAWING) || state.phase().equals("DRAWING"))
                && now - state.phaseStart() < SLIDE_TICKS;
    }

    static double vanillaHandOffset(StyleState state, double now) {
        boolean vanilla = state == null || state.phase().equals("OFF") || loweringVanillaHand(state, now);
        return vanilla ? offset(state, now) / SLIDE_DISTANCE : 0;
    }

    static double ease(double progress) {
        double t = Math.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
