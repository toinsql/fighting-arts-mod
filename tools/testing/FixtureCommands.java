package fightingarts;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Sets up fixture state without adding commands or hooks to the production mod. */
final class FixtureCommands {
    private FixtureCommands() {}

    static void install() {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                event.getDispatcher().register(Commands.literal("fightingarts")
                        .then(Commands.literal("debug").requires(source -> source.hasPermission(2))
                                .then(Commands.literal("reset").executes(context -> {
                                    reset(context.getSource().getPlayerOrException());
                                    return 1;
                                }))
                                .then(Commands.literal("awakening").executes(context -> {
                                    charge(context.getSource().getPlayerOrException());
                                    return 1;
                                })))));
    }

    static void prepareAfterClearingKit(Consumer<ServerPlayer> setup) {
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, new Consumer<PlayerTickEvent.Post>() {
            private boolean cleared;
            private boolean prepared;

            @Override
            public void accept(PlayerTickEvent.Post event) {
                if (!(event.getEntity() instanceof ServerPlayer player) || prepared) return;
                if (!cleared) {
                    StyleWeapons.of(player).clearContent();
                    cleared = true;
                    return;
                }
                if (StyleService.current(player) == null) {
                    setup.accept(player);
                    prepared = true;
                }
            }
        });
    }

    private static void charge(ServerPlayer player) {
        try {
            Object combat = combat(SantoryuSkills.class, player);
            field(combat.getClass(), "awakeningHits").setInt(combat, SantoryuSkills.AWAKENING_REQUIRED_HITS);
            syncSantoryu(player, combat);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("FA-FIXTURE FAIL awakening setup", e);
        }
    }

    static void reset(ServerPlayer player) {
        try {
            Object combat = combat(SantoryuSkills.class, player);
            clear(combat, "ready");
            long[] charges = clear(combat, "guardReady");
            player.getPersistentData().putLongArray("fightingarts_guard_charges", charges);
            field(combat.getClass(), "energy").setInt(combat, SantoryuSkills.MAX_ENERGY);

            Object enxada = combat(EnxadaSkills.class, player);
            clear(enxada, "ready");
            clear(enxada, "crowReady");
            EnxadaSkills.sync(player);

            var matterStates = (Map<?, ?>) field(MatterSkills.class, "STATES").get(null);
            Object matter = matterStates.get(player.getUUID());
            player.getPersistentData().remove("fightingarts_matter_ready");
            if (matter != null) {
                clear(matter, "ready");
                field(matter.getClass(), "nextHookArm").setInt(matter, 1);
                MatterSkills.sync(player);
            }
            syncSantoryu(player, combat);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("FA-FIXTURE FAIL reset setup", e);
        }
    }

    private static long[] clear(Object owner, String name) throws ReflectiveOperationException {
        var deadlines = (long[]) field(owner.getClass(), name).get(owner);
        Arrays.fill(deadlines, 0);
        return deadlines;
    }

    private static Object combat(Class<?> owner, ServerPlayer player) throws ReflectiveOperationException {
        return method(owner, "combat", ServerPlayer.class).invoke(null, player);
    }

    private static void syncSantoryu(ServerPlayer player, Object combat) throws ReflectiveOperationException {
        method(SantoryuSkills.class, "sync", ServerPlayer.class, combat.getClass()).invoke(null, player, combat);
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Method method(Class<?> owner, String name, Class<?>... types) throws NoSuchMethodException {
        Method method = owner.getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method;
    }
}
