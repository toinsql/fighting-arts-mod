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
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, MobStyles.SPEC);
        NeoForge.EVENT_BUS.register(MobStyles.class);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, CombatPresentationConfig.SPEC);
        StyleNetwork.registerPayloads(modBus);
        CombatSounds.register(modBus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, Mastery.SPEC, "fightingarts-masters.toml");
        Mastery.register(modBus);
        MasterNetwork.register(modBus);
        MasterContent.register(modBus);
        NeoForge.EVENT_BUS.register(Masters.class);
        NeoForge.EVENT_BUS.register(Mastery.class);
        NeoForge.EVENT_BUS.register(MasterTalk.class);
        NeoForge.EVENT_BUS.register(MasterTrial.class);
        NeoForge.EVENT_BUS.register(MasterDemo.class);
        NeoForge.EVENT_BUS.addListener(MasterCommands::register);
        StyleWeapons.register(modBus);
        SantoryuSkills.register(modBus);
        EnxadaNetwork.register(modBus);
        MatterItems.register(modBus);
        KungFu.register(modBus);
        Highwood.register(modBus);
        Esgrima.register(modBus);
        Nunchaku.register(modBus);
        Boxe.register(modBus);
        Pistolas.register(modBus);
        Bastao.register(modBus);
        Yoyo.register(modBus);
        Diable.register(modBus);
        Flowery.register(modBus);
        Teatro.register(modBus);
        Saque.register(modBus);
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
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, SaqueConfig.SPEC, "fightingarts-saque.toml");
        NeoForge.EVENT_BUS.register(BastaoSkills.class);
        NeoForge.EVENT_BUS.register(BastaoWorks.class);
        NeoForge.EVENT_BUS.register(SaqueSkills.class);
        NeoForge.EVENT_BUS.register(SaqueCut.class);
        NeoForge.EVENT_BUS.register(TeatroSkills.class);
        NeoForge.EVENT_BUS.register(PaperProps.class);
        NeoForge.EVENT_BUS.register(FlowerySkills.class);
        NeoForge.EVENT_BUS.register(DiableSkills.class);
        NeoForge.EVENT_BUS.register(BoxeSkills.class);
        NeoForge.EVENT_BUS.register(YoyoSkills.class);
        NeoForge.EVENT_BUS.register(FloweryGarden.class);
        NeoForge.EVENT_BUS.register(FloweryFountain.class);
        NeoForge.EVENT_BUS.register(CombatDash.class);
        NeoForge.EVENT_BUS.register(CombatSlide.class);
        NeoForge.EVENT_BUS.register(CombatFinish.class);
        NeoForge.EVENT_BUS.register(StyleDefense.class);
        NeoForge.EVENT_BUS.register(CombatRestrictions.class);
        NeoForge.EVENT_BUS.register(CombatConsumables.class);
        NeoForge.EVENT_BUS.register(StyleWeapons.class);
        if (FMLEnvironment.dist == Dist.CLIENT && !FMLEnvironment.production) NeoForge.EVENT_BUS.addListener(DebugCommands::register);
        if (FMLEnvironment.dist == Dist.CLIENT) ClientHooks.install(modBus, container);
    }
}
