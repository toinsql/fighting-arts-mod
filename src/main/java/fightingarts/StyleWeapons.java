package fightingarts;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.function.Supplier;

public final class StyleWeapons extends SimpleContainer implements INBTSerializable<CompoundTag> {
    public static final int SANTORYU_SLOTS = 3;
    public static final int EMPTY_SLOTS = 4;
    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, FightingArts.MOD_ID);
    private static final Supplier<AttachmentType<StyleWeapons>> WEAPONS = TYPES.register("style_weapons",
            () -> AttachmentType.serializable(StyleWeapons::new).copyOnDeath().build());

    private StyleWeapons() {
        super(SANTORYU_SLOTS);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    public static StyleWeapons of(Player player) {
        return player.getData(WEAPONS);
    }

    public List<ItemStack> swords() {
        return getItems().stream().filter(stack -> stack.is(ItemTags.SWORDS)).map(ItemStack::copy).toList();
    }

    public boolean hasMatterBlade() {
        return getItem(0).is(MatterItems.BLADE.get()) || getItem(1).is(MatterItems.BLADE.get());
    }

    public boolean hasMatterPair() {
        return getItem(0).is(MatterItems.BLADE.get()) && getItem(1).is(MatterItems.BLADE.get()) && getItem(2).isEmpty();
    }

    public List<ItemStack> matterBlades() {
        return getItems().subList(0, 2).stream().map(ItemStack::copy).toList();
    }

    public boolean archery() {
        return getItem(0).is(net.minecraft.world.item.Items.BOW) || getItem(1).is(Highwood.QUIVER.get());
    }

    public boolean highwood() {
        return getItem(0).is(net.minecraft.world.item.Items.BOW) && getItem(1).is(Highwood.QUIVER.get()) && getItem(2).isEmpty();
    }

    public boolean kungFu() {
        return getItem(0).is(KungFu.SCROLL.get()) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** One long and light sword alone is a fencer. Three swords stay Santoryu. */
    public boolean fencing() {
        return Esgrima.blade(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** One katana or sabre alone never leaves its sheath for long. Three of them stay Santoryu. */
    public boolean saque() {
        return Saque.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** A arma do estilo sozinha no primeiro encaixe. */
    public boolean teatro() {
        return Teatro.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** A arma do estilo sozinha no primeiro encaixe. */
    public boolean flowery() {
        return Flowery.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** A arma do estilo sozinha no primeiro encaixe. */
    public boolean diable() {
        return Diable.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** A arma do estilo sozinha no primeiro encaixe. */
    public boolean nunchaku() {
        return Nunchaku.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** A arma do estilo sozinha no primeiro encaixe. */
    public boolean boxe() {
        return Boxe.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** A arma do estilo sozinha no primeiro encaixe. */
    public boolean pistolas() {
        return Pistolas.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** A arma do estilo sozinha no primeiro encaixe. */
    public boolean bastao() {
        return Bastao.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    /** A arma do estilo sozinha no primeiro encaixe. */
    public boolean yoyo() {
        return Yoyo.weapon(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    public boolean hasHoe() {
        return isHoe(getItem(0)) && getItem(1).isEmpty() && getItem(2).isEmpty();
    }

    public static boolean isHoe(ItemStack stack) {
        return stack.is(ItemTags.HOES);
    }

    public int visibleSlots() {
        return isEmpty() ? EMPTY_SLOTS : teatro() || flowery() || diable() || nunchaku() || boxe() || pistolas() || bastao() || yoyo() || hasHoe() || kungFu() ? 1 : archery() || hasMatterBlade() ? 2 : SANTORYU_SLOTS;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        return ContainerHelper.saveAllItems(new CompoundTag(), getItems(), registries);
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
        getItems().clear();
        ContainerHelper.loadAllItems(tag, getItems(), registries);
    }

    @SubscribeEvent
    public static void dropOnDeath(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        for (ItemStack stack : of(player).removeAllItems()) {
            if (!EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack));
            }
        }
    }
}
