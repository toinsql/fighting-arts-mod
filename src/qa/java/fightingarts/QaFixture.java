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
}
