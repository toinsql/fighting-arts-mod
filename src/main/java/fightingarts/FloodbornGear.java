package fightingarts;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class FloodbornGear {
    static boolean matches(ItemStack stack, String family) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return switch (id.getNamespace()) {
            case "arsenal", "simplyswords", "simplymore" -> id.getPath().endsWith(family)
                    && !id.getPath().endsWith("_great" + family);
            default -> false;
        };
    }

    static ItemStack sample(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    // The Arsenal attachment survives updates. Empty it only if the player has room.
    @SubscribeEvent
    public static void recover(PlayerEvent.PlayerLoggedInEvent event) {
        recover(event.getEntity());
    }

    static void recover(Player p) {
        int slot = p.getInventory().getFreeSlot();
        if (slot < 0 || !net.neoforged.fml.ModList.get().isLoaded("arsenal")) return;
        try {
            Class<?> back = Class.forName("com.moonfazer.arsenal.backslot.BackSlot");
            ItemStack item = (ItemStack) back.getMethod("get", Player.class).invoke(null, p);
            if (!item.isEmpty()) {
                back.getMethod("set", Player.class, ItemStack.class).invoke(null, p, ItemStack.EMPTY);
                p.getInventory().setItem(slot, item);
                p.inventoryMenu.broadcastChanges();
            }
        } catch (ReflectiveOperationException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Arsenal Back Slot migration unavailable", e);
        }
    }
}
