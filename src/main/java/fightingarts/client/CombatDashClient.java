package fightingarts.client;

import fightingarts.CombatDash;
import fightingarts.CombatFeedback;
import fightingarts.StyleNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

final class CombatDashClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final KeyMapping DASH = new KeyMapping("key.fightingarts.dash", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "Fighting Arts");
    private static ClientLevel level;
    private static long start = Long.MIN_VALUE / 2;
    private static long stopped = Long.MIN_VALUE / 2;

    private CombatDashClient() {}

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent event) -> event.register(DASH));
        NeoForge.EVENT_BUS.addListener(CombatDashClient::movement);
    }

    static void keys() {
        updateLevel();
        while (DASH.consumeClick()) {
            var style = StyleClient.local();
            if (MC.screen != null || style == null || !style.phase().equals("ACTIVE")
                    || DefenseClient.localGuarding() || SkillHud.aiming() || MatterClient.domain() != null) continue;
            int forward = axis(MC.options.keyUp, MC.options.keyDown);
            int left = axis(MC.options.keyLeft, MC.options.keyRight);
            StyleNetwork.requestDash(forward, left);
        }
    }

    private static int axis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1 : 0) - (negative.isDown() ? 1 : 0);
    }

    static void cue(CombatFeedback.Cue cue) {
        updateLevel();
        if (cue.kind() == CombatFeedback.Kind.DASH_START) {
            start = cue.tick();
            stopped = start + CombatDash.DURATION;
        } else if (cue.kind() == CombatFeedback.Kind.DASH_END) stopped = Math.min(stopped, cue.tick());
    }

    private static void updateLevel() {
        if (MC.level != level) {
            level = MC.level;
            start = stopped = Long.MIN_VALUE / 2;
        }
    }

    private static void movement(MovementInputUpdateEvent event) {
        updateLevel();
        if (level == null || event.getEntity() != MC.player || level.getGameTime() >= stopped) return;
        var input = event.getInput();
        input.forwardImpulse = 0;
        input.leftImpulse = 0;
        input.jumping = false;
        var player = event.getEntity();
        player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
    }

    static CombatHud.Tool tool(double now) {
        updateLevel();
        double fill = Math.clamp((now - start) / CombatDash.COOLDOWN, 0, 1);
        boolean ready = fill >= 1 || now < stopped;
        return new CombatHud.Tool((g, x, y, size) -> CombatHud.arrows(g, x, y, size), CombatHud.label(DASH.getTranslatedKeyMessage(), 24),
                fill, ready, -1);
    }
}
