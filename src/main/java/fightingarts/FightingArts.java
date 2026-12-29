package fightingarts;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

@Mod(FightingArts.MOD_ID)
public final class FightingArts {
    public static final String MOD_ID = "fightingarts";

    public FightingArts(IEventBus modBus, net.neoforged.fml.ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, CombatPresentationConfig.SPEC);
        StyleNetwork.registerPayloads(modBus);
        StyleWeapons.register(modBus);
        SantoryuSkills.register(modBus);
        EnxadaNetwork.register(modBus);
        MatterItems.register(modBus);
        KungFu.register(modBus);
        Highwood.register(modBus);
        Esgrima.register(modBus);
        Viela.register(modBus);
        Atlas.register(modBus);
        NeoForge.EVENT_BUS.register(AtlasSkills.class);
        Neve.register(modBus);
        Seda.register(modBus);
        Farol.register(modBus);
        Quilha.register(modBus);
        CombatConsumables.register(modBus);
        NeoForge.EVENT_BUS.register(FloodbornGear.class);
        Sonda.register(modBus);
        MatterNetwork.register(modBus);
        NeoForge.EVENT_BUS.register(MatterSkills.class);
        NeoForge.EVENT_BUS.register(MatterChainRide.class);
        NeoForge.EVENT_BUS.register(MatterTerrain.class);
        NeoForge.EVENT_BUS.register(MatterDomain.class);
        NeoForge.EVENT_BUS.register(SantoryuSkills.class);
        NeoForge.EVENT_BUS.register(EnxadaSkills.class);
        NeoForge.EVENT_BUS.register(EnxadaSoil.class);
        NeoForge.EVENT_BUS.register(StyleService.class);
        NeoForge.EVENT_BUS.register(EsgrimaSkills.class);
        NeoForge.EVENT_BUS.register(CombatDash.class);
        NeoForge.EVENT_BUS.register(CombatSlide.class);
        NeoForge.EVENT_BUS.register(StyleDefense.class);
        NeoForge.EVENT_BUS.register(CombatRestrictions.class);
        NeoForge.EVENT_BUS.register(CombatConsumables.class);
        NeoForge.EVENT_BUS.register(StyleWeapons.class);
        if (FMLEnvironment.dist == Dist.CLIENT && !FMLEnvironment.production) NeoForge.EVENT_BUS.addListener(DebugCommands::register);
        if (FMLEnvironment.dist == Dist.CLIENT) ClientHooks.install(modBus, container);
    }
}
