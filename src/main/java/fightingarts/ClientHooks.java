package fightingarts;

import net.neoforged.bus.api.IEventBus;

/** Client-only bridge; implemented by the rendering source set. */
public final class ClientHooks {
    private ClientHooks() {}
    public static void install(IEventBus modBus, net.neoforged.fml.ModContainer container) {
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                net.neoforged.neoforge.client.gui.ConfigurationScreen::new);
        fightingarts.client.StyleClient.install(modBus);
    }
}
