package fightingarts;

import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/** A physical FIFO. Plan a release against copies, then replace the component once. */
public final class HighwoodQuiver extends Item {
    public HighwoodQuiver() {
        super(new Properties().stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
    }

    static List<ItemStack> contents(ItemStack bag) {
        return new ArrayList<>(bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).stream()
                .filter(s -> !s.isEmpty()).map(ItemStack::copy).toList());
    }

    static int count(ItemStack bag) {
        return contents(bag).stream().mapToInt(ItemStack::getCount).sum();
    }

    static boolean arrow(ItemStack s) {
        return s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW);
    }

    public static boolean refill(Player player,StyleWeaponSlot slot,ItemStack cursor) {
        if(slot.position()!=1 || !arrow(cursor) || !StyleWeapons.of(player).highwood()) return false;
        ItemStack bag=slot.getItem();
        int before=cursor.getCount();
        insert(bag,cursor);
        if(before!=cursor.getCount()) {
            slot.setChanged();
            if(player instanceof ServerPlayer server) {
                var state=HighwoodSkills.state(server);
                if(state.action==0) state.nocked=true;
                HighwoodSkills.sync(server);
            }
        }
        return true;
    }
    private static void insert(ItemStack bag,ItemStack cursor) {
        var stacks=contents(bag);
        for(var stack:stacks) {
            if(ItemStack.isSameItemSameComponents(stack,cursor))
                stack.grow(cursor.split(Math.min(cursor.getCount(),stack.getMaxStackSize()-stack.getCount())).getCount());
            if(cursor.isEmpty()) break;
        }
        if(!cursor.isEmpty() && stacks.size()<6) stacks.add(cursor.split(cursor.getCount()));
        bag.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(stacks));
    }

    @Override public boolean overrideOtherStackedOnMe(ItemStack bag, ItemStack cursor, Slot slot, ClickAction click,
                                                       Player player, SlotAccess carried) {
        if (click != ClickAction.SECONDARY || !slot.allowModification(player)
                || slot instanceof StyleWeaponSlot weapon && weapon.locked()) return false;
        var stacks = contents(bag);
        if (cursor.isEmpty()) {
            if (stacks.isEmpty() || !carried.set(stacks.removeFirst())) return false;
        } else {
            if (!arrow(cursor)) return false;
            insert(bag,cursor);
            slot.setChanged();
            return true;
        }
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(stacks));
        slot.setChanged();
        return true;
    }

    @Override public void appendHoverText(ItemStack item, TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("highwood.load",count(item)));
        for (var stack : contents(item)) text.add(Component.literal(stack.getCount()+" × ").append(stack.getHoverName()));
    }

    record Load(List<ItemStack> rounds, ItemContainerContents remaining, boolean free) {}
    static Load plan(ServerPlayer p, ItemStack bow, ItemStack bag, int count) {
        var stacks = contents(bag);
        List<ItemStack> rounds = new ArrayList<>();
        boolean free = false;
        for (int i=0;i<count;i++) {
            if (stacks.isEmpty() || !arrow(stacks.getFirst())) return null;
            var stack=stacks.getFirst();
            rounds.add(stack.copyWithCount(1));
            free = count==1 && (p.hasInfiniteMaterials() || ((ArrowItem)stack.getItem()).isInfinite(stack,bow,p)
                    || EnchantmentHelper.processAmmoUse(p.serverLevel(),bow,stack,1)==0);
            if (!free) stack.shrink(1);
            if (stack.isEmpty()) stacks.removeFirst();
        }
        return new Load(rounds,ItemContainerContents.fromItems(stacks),free);
    }
}
