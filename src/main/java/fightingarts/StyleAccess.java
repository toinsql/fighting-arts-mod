package fightingarts;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server session permissions. The local mirror only controls input and rendering. */
public final class StyleAccess {
    private static final Set<UUID> ADMINS = new HashSet<>();
    private static boolean localAdmin;

    private StyleAccess() {}

    public static void clientAdmin(boolean enabled) { localAdmin = enabled; }

    public static boolean admin(Player player) {
        return player.level().isClientSide ? localAdmin
                : ADMINS.contains(player.getUUID()) && player.hasPermissions(2);
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("fightingarts")
                .then(Commands.literal("admin").requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            var player = ctx.getSource().getPlayerOrException();
                            return set(player, !admin(player));
                        })
                        .then(Commands.literal("on").executes(ctx -> set(ctx.getSource().getPlayerOrException(), true)))
                        .then(Commands.literal("off").executes(ctx -> set(ctx.getSource().getPlayerOrException(), false)))));
    }

    private static int set(ServerPlayer player, boolean enabled) {
        if (enabled && !player.hasPermissions(2)) return 0;
        if (enabled) ADMINS.add(player.getUUID());
        else ADMINS.remove(player.getUUID());
        SantoryuSkills.refreshMeters(player);
        var state = StyleService.current(player);
        if (state != null) StyleNetwork.send(player, state);
        Mastery.sync(player);
        player.sendSystemMessage(Component.translatable(enabled ? "mastery.admin.on" : "mastery.admin.off"));
        return 1;
    }

    @SubscribeEvent public static void tick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (ADMINS.contains(p.getUUID()) && !p.hasPermissions(2)) set(p, false);
        if (p.isUsingItem() && blocked(p, p.getUseItem())) p.stopUsingItem();
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        ADMINS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent public static void stop(ServerStoppedEvent event) { ADMINS.clear(); }

    // Special blades also have the vanilla swords tag. Resolve those first.
    static StyleId weapon(ItemStack stack) {
        if (stack.isEmpty()) return null;
        if (stack.is(MatterItems.BLADE.get())) return StyleId.MATERIA;
        if (stack.is(KungFu.SCROLL.get())) return StyleId.KUNGFU;
        if (stack.is(Items.BOW) || stack.is(Highwood.QUIVER.get())) return StyleId.HIGHWOOD;
        if (StyleWeapons.isHoe(stack)) return StyleId.ENXADA;
        // Vanilla swords work alone for fencing and in a trio for Santoryu.
        if (stack.is(ItemTags.SWORDS) && !stack.is(Esgrima.BLADES)
                && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft"))
            return StyleId.SANTORYU;
        if (Esgrima.blade(stack)) return StyleId.ESGRIMA;
        return stack.is(ItemTags.SWORDS) ? StyleId.SANTORYU : null;
    }

    public static StyleId equipped(Player player) {
        var kit = StyleWeapons.of(player);
        if (kit.isEmpty()) return null;
        StyleId style = StyleService.equippedStyle(player);
        return StyleService.validKit(player, style) ? style : null;
    }

    static boolean blocked(Player player, ItemStack stack) {
        if (stack.isEmpty() || admin(player)) return false;
        var style = equipped(player);
        if (style == null) return false;
        if (style == StyleId.ESGRIMA && Esgrima.blade(stack)) return false;
        var other = weapon(stack);
        return other != null && other != style;
    }

    static boolean deny(Player player, ItemStack stack) {
        if (!blocked(player, stack)) return false;
        player.displayClientMessage(Component.translatable("mastery.weapon"), true);
        return true;
    }
}
