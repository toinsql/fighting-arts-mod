package fightingarts;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

final class FloodbornMobCheck {
    static void install() {
        MobDuelCheck.install();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            var client = Minecraft.getInstance();
            if (client.player == null || client.getSingleplayerServer() == null) return;
            client.options.pauseOnLostFocus = false;
            if (client.screen != null && client.screen.isPauseScreen() && MobDuelCheck.left != null) {
                System.out.println("FA-FLOODBORN resuming arena from " + client.screen.getClass().getName());
                client.setScreen(null);
            }
        });
    }
}
