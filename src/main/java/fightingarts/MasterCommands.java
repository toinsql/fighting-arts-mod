package fightingarts;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.Arrays;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /mestre: for worlds without generated places, and to help somebody along. */
final class MasterCommands {
    private MasterCommands() {}

    static void register(RegisterCommandsEvent event) {
        var style = Commands.argument("estilo", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(
                Arrays.stream(StyleId.values()).filter(Masters::exists).map(StyleId::id), b));
        event.getDispatcher().register(Commands.literal("mestre").requires(s -> s.hasPermission(2))
                .then(Commands.literal("dojo").then(Commands.argument("estilo", StringArgumentType.word()).suggests(style.getSuggestionsProvider())
                        .executes(c -> dojo(c, ground(c.getSource(), BlockPos.containing(c.getSource().getPosition()))))
                        .then(Commands.argument("onde", BlockPosArgument.blockPos()).executes(c -> dojo(c, BlockPosArgument.getBlockPos(c, "onde"))))))
                .then(Commands.literal("npc").then(Commands.argument("estilo", StringArgumentType.word()).suggests(style.getSuggestionsProvider()).executes(c -> {
                    StyleId id = style(c);
                    StyleMaster m = MasterContent.MASTER.get().create(c.getSource().getLevel());
                    if (id == null || m == null) return 0;
                    m.teach(id);
                    m.settle(c.getSource().getPosition(), c.getSource().getRotation().y, null);
                    c.getSource().getLevel().addFreshEntity(m);
                    return 1;
                })))
                .then(Commands.literal("achar").then(Commands.argument("estilo", StringArgumentType.word()).suggests(style.getSuggestionsProvider()).executes(c -> {
                    StyleId id = style(c);
                    BlockPos at = id == null ? null : DojoBook.nearest(c.getSource().getLevel(), id, BlockPos.containing(c.getSource().getPosition()));
                    if (at == null) { c.getSource().sendFailure(Component.translatable("message.fightingarts.master.nowhere")); return 0; }
                    c.getSource().sendSuccess(() -> Component.literal(at.toShortString()), false);
                    return 1;
                })))
                .then(each("liberar", (p, id) -> Mastery.set(p, id, true)))
                .then(each("zerar", (p, id) -> Mastery.set(p, id, false)))
                .then(Commands.literal("missao").then(Commands.argument("quem", EntityArgument.players()).then(Commands.argument("estilo", StringArgumentType.word()).suggests(style.getSuggestionsProvider())
                        .then(Commands.argument("missao", StringArgumentType.word()).suggests((c, b) -> {
                            StyleId id = style(c);
                            return SharedSuggestionProvider.suggest(id == null ? java.util.stream.Stream.empty() : Masters.missions(id).stream().map(Masters.Mission::id), b);
                        }).executes(c -> {
                            StyleId id = style(c);
                            String mission = StringArgumentType.getString(c, "missao");
                            if (id == null || Masters.mission(id, mission) == null) return 0;
                            for (ServerPlayer p : EntityArgument.getPlayers(c, "quem")) Mastery.skipTo(p, id, mission);
                            return 1;
                        }))))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> each(String name, java.util.function.BiConsumer<ServerPlayer, StyleId> act) {
        return Commands.literal(name).then(Commands.argument("quem", EntityArgument.players()).then(Commands.argument("estilo", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(StyleId.values()).filter(Masters::exists).map(StyleId::id), b)).executes(c -> {
                    StyleId id = style(c);
                    if (id == null) return 0;
                    for (ServerPlayer p : EntityArgument.getPlayers(c, "quem")) act.accept(p, id);
                    return 1;
                })));
    }

    private static StyleId style(CommandContext<CommandSourceStack> c) {
        StyleId id = Masters.style(StringArgumentType.getString(c, "estilo"));
        return id != null && Masters.exists(id) ? id : null;
    }

    private static BlockPos ground(CommandSourceStack s, BlockPos at) {
        return at.atY(s.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()));
    }

    private static int dojo(CommandContext<CommandSourceStack> c, BlockPos at) {
        StyleId id = style(c);
        if (id == null) return 0;
        Dojo.place(c.getSource().getLevel(), id, at);
        c.getSource().sendSuccess(() -> Component.translatable("message.fightingarts.master.placed", at.toShortString()), true);
        return 1;
    }
}
