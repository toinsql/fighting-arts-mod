package fightingarts;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Development-only commands for quickly preparing a local combat session. */
final class DebugCommands {
    private DebugCommands() {}

    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("fightingarts")
                .then(Commands.literal("debug").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("reset").executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            SantoryuSkills.debugReset(player);
                            EnxadaSkills.debugReset(player);
                            MatterSkills.debugReset(player);
                            KungFuSkills.reset(player);
                            HighwoodSkills.reset(player);
                            EsgrimaSkills.reset(player);
                            NunchakuSkills.reset(player);
                            BoxeSkills.reset(player);
                            PistolasSkills.reset(player);
                            BastaoSkills.reset(player);
                            YoyoSkills.reset(player);
                            DiableSkills.reset(player);
                            FlowerySkills.reset(player);
                            TeatroSkills.reset(player);
                            SaqueSkills.reset(player);
                            player.sendSystemMessage(Component.literal("Fighting Arts: energia restaurada e recargas limpas."));
                            return 1;
                        }))
                        .then(Commands.literal("awakening").executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            SantoryuSkills.debugFillAwakening(player);
                            player.sendSystemMessage(Component.literal("Fighting Arts: barra de despertar preenchida."));
                            return 1;
                        }))));
    }
}
