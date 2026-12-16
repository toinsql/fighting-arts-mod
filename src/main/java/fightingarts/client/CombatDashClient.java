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
import net.neoforged.neoforge.client.event.RenderGuiEvent;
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
        NeoForge.EVENT_BUS.addListener(CombatDashClient::hud);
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

    private static void hud(RenderGuiEvent.Post event) {
        updateLevel();
        var style = StyleClient.local();
        if (level == null || style == null || !style.phase().equals("ACTIVE") || MC.options.hideGui
                || SkillHud.sightActive() || MatterClient.domain() != null) return;
        double now = level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double elapsed = now - start;
        double fill = Math.clamp(elapsed / CombatDash.COOLDOWN, 0, 1);
        boolean moving = now < stopped;
        boolean ready = fill >= 1;
        var gui = event.getGuiGraphics();
        var name = DASH.getTranslatedKeyMessage();
        int width = 20 + MC.font.width(name);
        int x = gui.guiWidth() / 2 + 98;
        int y = gui.guiHeight() - 22;
        if (KungFuClient.equipped() && style.mode().hasSkills() && x + width + 3 > gui.guiWidth() - 81) {
            x = gui.guiWidth() / 2 - 98 - width;
            if (x < 3) {
                x = 3;
                y -= 25;
            }
        } else if (x + width + 3 > gui.guiWidth()) {
            x = gui.guiWidth() / 2 + 89 - width;
            y -= 25;
        }
        int accent = moving ? 0xfff0ffff : ready ? 0xffc2f5ee : 0xff83a4b1;
        gui.fill(x + 1, y, x + width - 1, y + 17, 0xd52e4351);
        gui.fill(x, y + 1, x + width, y + 16, 0xe61b242e);
        gui.fill(x + 2, y + 2, x + width - 2, y + 13, 0xf01b2530);
        for (int arrow = 0; arrow < 2; arrow++) {
            for (int row = 0; row < 7; row++) {
                int pixel = x + 4 + arrow * 5 + 3 - Math.abs(row - 3);
                gui.fill(pixel, y + 3 + row, pixel + 2, y + 4 + row, accent);
            }
        }
        gui.drawString(MC.font, name, x + 16, y + 3, accent);
        gui.fill(x + 3, y + 13, x + width - 3, y + 15, 0xff374956);
        int charge = (int)Math.round((width - 6) * (moving ? 1 : fill));
        gui.fill(x + 3, y + 13, x + 3 + charge, y + 15, accent);
    }
}
