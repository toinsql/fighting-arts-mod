package fightingarts;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MatterItems {
    public static net.minecraft.world.item.ItemStack blade() { return BLADE.get().getDefaultInstance(); }
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FightingArts.MOD_ID);
    private static final SimpleTier MATTER = new SimpleTier(Tiers.IRON.getIncorrectBlocksForDrops(), 1000,
            Tiers.IRON.getSpeed(), Tiers.IRON.getAttackDamageBonus(), Tiers.IRON.getEnchantmentValue(),
            Tiers.IRON::getRepairIngredient);
    static final DeferredItem<SwordItem> BLADE = ITEMS.register("matter_blade", () -> new SwordItem(
            MATTER, new Item.Properties().attributes(SwordItem.createAttributes(MATTER, 5, -2.7f))));

    private MatterItems() {}

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.COMBAT) event.accept(BLADE);
        });
    }
}
