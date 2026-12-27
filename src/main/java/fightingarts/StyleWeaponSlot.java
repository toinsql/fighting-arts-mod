package fightingarts;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class StyleWeaponSlot extends Slot {
    public static final int SPACING = 18;
    public static final int SURVIVAL_X = 77;
    public static final int SURVIVAL_Y = 44;
    public static final int CREATIVE_X = 125;
    public static final int CREATIVE_Y = 25;
    private final Player owner;
    private final int position;
    private final boolean extra;
    private boolean visible;

    public StyleWeaponSlot(Player owner, int position) {
        // The fourth position can receive the first sword. That sword belongs in slot zero.
        super(StyleWeapons.of(owner), position % StyleWeapons.SANTORYU_SLOTS,
                SURVIVAL_X + position * SPACING, SURVIVAL_Y);
        this.owner = owner;
        this.position = position;
        this.extra = position == StyleWeapons.SANTORYU_SLOTS;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        if (locked()) return false;
        StyleWeapons weapons = StyleWeapons.of(owner);
        if (stack.is(net.minecraft.world.item.Items.BOW)) return position == 0 && weapons.getItem(2).isEmpty()
                && (weapons.getItem(1).isEmpty() || weapons.getItem(1).is(Highwood.QUIVER.get()));
        if (stack.is(Highwood.QUIVER.get())) return position == 1 && weapons.getItem(2).isEmpty()
                && (weapons.getItem(0).isEmpty() || weapons.getItem(0).is(net.minecraft.world.item.Items.BOW));
        if (weapons.archery()) return false;
        if (Viela.weapon(weapons.getItem(0)) && position != 0) return false;
        if (Viela.weapon(stack)) return (position == 0 || extra && weapons.isEmpty()) && weapons.getItem(1).isEmpty() && weapons.getItem(2).isEmpty();
        if (weapons.neve() && position != 0) return false;
        if (Neve.weapon(stack)) return (position == 0 || extra && weapons.isEmpty()) && weapons.getItem(1).isEmpty() && weapons.getItem(2).isEmpty();
        if (weapons.quilha() && position != 0) return false;
        if (Quilha.weapon(stack)) return (position == 0 || extra && weapons.isEmpty()) && weapons.getItem(1).isEmpty() && weapons.getItem(2).isEmpty();
        var first = weapons.getItem(0);
        var second = weapons.getItem(1);
        if (stack.is(net.minecraft.world.item.Items.SHIELD))
            return position == 1 && weapons.getItem(2).isEmpty() && (StyleWeapons.straight(first) || Farol.weapon(first));
        if (second.is(net.minecraft.world.item.Items.SHIELD))
            return position == 0 && (Farol.weapon(stack) || StyleWeapons.straight(stack));
        if (Farol.weapon(stack)) return (position == 0 || extra) && second.isEmpty() && weapons.getItem(2).isEmpty();
        if (Farol.weapon(first) && position != 0) return false;
        if (position == 1 && Seda.weapon(first) && Seda.weapon(stack) && weapons.getItem(2).isEmpty()) return true;
        if (stack.is(Seda.WEAPON.get())) return (position == 0 || extra) && (second.isEmpty() || Seda.weapon(second)) && weapons.getItem(2).isEmpty();
        if (first.is(Seda.WEAPON.get()) && position != 0 || second.is(Seda.WEAPON.get()) && !(position == 0 && Seda.weapon(stack))) return false;
        if (weapons.sonda() && position != 0) return false;
        if (Sonda.weapon(stack)) return (position == 0 || extra && weapons.isEmpty()) && weapons.getItem(1).isEmpty() && weapons.getItem(2).isEmpty();
        if (weapons.kungFu() && position != 0) return false;
        if (stack.is(KungFu.SCROLL.get()))
            return (position == 0 || extra && weapons.isEmpty()) && weapons.getItem(1).isEmpty() && weapons.getItem(2).isEmpty();
        if (stack.is(MatterItems.BLADE.get())) {
            int slot = extra ? 0 : position;
            if (slot >= 2 || !weapons.getItem(2).isEmpty() || extra && !weapons.isEmpty()) return false;
            ItemStack other = weapons.getItem(1 - slot);
            return other.isEmpty() || other.is(MatterItems.BLADE.get());
        }
        if (weapons.hasMatterBlade()) return false;
        if (StyleWeapons.isHoe(stack))
            return (position == 0 || extra) && weapons.getItem(1).isEmpty() && weapons.getItem(2).isEmpty()
                    && (!extra || weapons.isEmpty());
        boolean sword = stack.is(ItemTags.SWORDS) || (position == 0 || extra) && Esgrima.blade(stack)
                && weapons.getItem(1).isEmpty() && weapons.getItem(2).isEmpty();
        return sword && (position == 0 || !weapons.hasHoe())
                && (!extra || weapons.isEmpty());
    }

    public boolean locked() {
        return CombatRestrictions.active(owner);
    }

    @Override
    public boolean mayPickup(Player player) {
        return !locked();
    }

    @Override
    public void setByPlayer(ItemStack stack, ItemStack previous) {
        if (!locked()) super.setByPlayer(stack, previous);
    }

    @Override
    public boolean isActive() {
        return visible && position < StyleWeapons.of(owner).visibleSlots();
    }

    @Override
    public ItemStack getItem() {
        return extra ? ItemStack.EMPTY : StyleWeapons.of(owner).getItem(getSlotIndex());
    }

    @Override
    public void set(ItemStack stack) {
        // Menu synchronization sends an empty stack for the fourth position.
        if (!extra || (!stack.isEmpty() && mayPlace(stack))) StyleWeapons.of(owner).setItem(getSlotIndex(), stack);
        setChanged();
    }

    @Override
    public ItemStack remove(int count) {
        return extra ? ItemStack.EMPTY : StyleWeapons.of(owner).removeItem(getSlotIndex(), count);
    }

    @Override
    public void setChanged() {
        StyleWeapons.of(owner).setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public int position() {
        return position;
    }
}
