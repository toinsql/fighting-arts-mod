package fightingarts;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Keeps the attack identity with its damage source, including delayed impacts. */
public final class StyleDeathMessage {
    private StyleDeathMessage() {}
    public static DamageSource source(DamageSource original, String attack) {
        if (!(original.getEntity() instanceof ServerPlayer)) return original;
        final class Named extends DamageSource implements Attack {
            Named() { super(original.typeHolder(), original.getDirectEntity(), original.getEntity(), original.sourcePositionRaw()); }
            @Override public String attack() { return attack; }
            @Override public ItemStack getWeaponItem() { return original.getWeaponItem(); }
            @Override public Component getLocalizedDeathMessage(LivingEntity victim) {
                if (!(victim instanceof ServerPlayer)) return original.getLocalizedDeathMessage(victim);
                return Component.translatable("death.attack.fightingarts." + attack, victim.getDisplayName(), getEntity().getDisplayName());
            }
        }
        return new Named();
    }

    /** A source that knows which technique it belongs to. */
    interface Attack { String attack(); }

    /** For example santoryu_3, or null. */
    static String attack(DamageSource source) { return source instanceof Attack named ? named.attack() : null; }
}
