package fightingarts;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Development only: installs one of the tools/testing fixtures in a dev run, without editing the mod's entry point. */
@EventBusSubscriber(modid = FightingArts.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class QaFixture {
    static final String NAME = System.getProperty("fa.qa.fixture", "");

    private QaFixture() {}

    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        if (NAME.isEmpty()) return;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(QaFixture::frame);
        event.enqueueWork(() -> {
            try {
                var install = Class.forName("fightingarts." + NAME).getDeclaredMethod("install");
                install.setAccessible(true);
                install.invoke(null);
                System.out.println("[QA] fixture " + NAME + " installed");
            } catch (ReflectiveOperationException error) {
                throw new IllegalStateException("Cannot install fixture " + NAME, error);
            }
        });
    }

    private static long last, since, slowest;
    private static int frames;

    /** The software renderer is slow, and a fixture that counts ticks can fail for that alone. This tells both apart. */
    private static void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event) {
        long now = System.nanoTime();
        if (last != 0) slowest = Math.max(slowest, now - last);
        last = now;
        frames++;
        if (since == 0) since = now;
        if (now - since < 3_000_000_000L) return;
        var host = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer();
        System.out.printf(java.util.Locale.ROOT, "[QA] %.1f frames per second, slowest %d ms, server tick %.1f ms%n", frames * 1e9 / (now - since), slowest / 1_000_000,
                host == null ? 0 : host.getCurrentSmoothedTickTime());
        since = now;
        frames = 0;
        slowest = 0;
    }
}
