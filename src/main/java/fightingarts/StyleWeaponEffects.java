package fightingarts;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentTarget;

/** Routes combat enchantments through the weapon slots that actually produced the hit. */
public final class StyleWeaponEffects {
    private StyleWeaponEffects() {}

    public static DamageSource source(DamageSource original, List<ItemStack> weapons) {
        ItemStack weapon = weapons.isEmpty() ? ItemStack.EMPTY : weapons.getFirst();
        final class Armed extends DamageSource implements StyleDeathMessage.Attack {
            Armed() { super(original.typeHolder(), original.getDirectEntity(), original.getEntity(), original.sourcePositionRaw()); }
            @Override public String attack() { return StyleDeathMessage.attack(original); }
            @Override public ItemStack getWeaponItem() { return weapon; }
            @Override public net.minecraft.network.chat.Component getLocalizedDeathMessage(LivingEntity victim) {
                return original.getLocalizedDeathMessage(victim);
            }
        }
        return new Armed();
    }

    public static float damage(ServerLevel level, List<ItemStack> weapons, Entity target, DamageSource source, float base) {
        float damage = base;
        for (ItemStack weapon : weapons) damage = EnchantmentHelper.modifyDamage(level, weapon, target, source, damage);
        return damage;
    }

    public static float knockback(ServerLevel level, List<ItemStack> weapons, Entity target, DamageSource source) {
        float force = 0;
        for (ItemStack weapon : weapons) force = EnchantmentHelper.modifyKnockback(level, weapon, target, source, force);
        return force;
    }

    public static void postAttack(ServerLevel level, List<ItemStack> weapons, Entity target, DamageSource source) {
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source,
                weapons.isEmpty() ? null : weapons.getFirst());
        if (!(source.getEntity() instanceof LivingEntity attacker)) return;
        for (int i = 1; i < weapons.size(); i++) {
            ItemStack weapon = weapons.get(i);
            var inUse = new EnchantedItemInUse(weapon, EquipmentSlot.MAINHAND, attacker);
            for (var entry : weapon.getEnchantments().entrySet()) {
                var enchantment = entry.getKey().value();
                if (enchantment.matchingSlot(EquipmentSlot.MAINHAND))
                    enchantment.doPostAttack(level, entry.getIntValue(), inUse, EnchantmentTarget.ATTACKER, target, source);
            }
        }
    }

    public static float healthWithAbsorption(LivingEntity target) {
        return target.getHealth() + target.getAbsorptionAmount();
    }

    public static void showDamage(ServerPlayer player, LivingEntity target, DamageSource source, float healthBefore,
                                  boolean basic, boolean ambient) {
        float amount = healthBefore - healthWithAbsorption(target);
        if (amount > 0) {
            StyleNetwork.sendDamageNumber(player, Bodies.box(target).getCenter(), amount);
            CombatFeedback.damage(player, target, source, amount, basic, ambient);
        }
    }

    static boolean hurt(ServerPlayer player, LivingEntity target, DamageSource original, float base, List<ItemStack> weapons) {
        return hurt(player, target, original, base, weapons, false, false);
    }

    static boolean hurt(ServerPlayer player, LivingEntity target, DamageSource original, float base, List<ItemStack> weapons,
                        boolean basic, boolean ambient) {
        float healthBefore = healthWithAbsorption(target);
        DamageSource source = weapons.isEmpty() ? original : source(original, weapons);
        ServerLevel level = player.serverLevel();
        if (!Bodies.hurt(target, source, damage(level, weapons, target, source, base))) return false;
        showDamage(player, target, source, healthBefore, basic, ambient);
        if (weapons.isEmpty()) return true;
        if (!source.is(DamageTypeTags.NO_KNOCKBACK)) {
            float force = knockback(level, weapons, target, source);
            if (force > 0) {
                double yaw = Math.toRadians(player.getYRot());
                target.knockback(force * .5, Math.sin(yaw), -Math.cos(yaw));
            }
        }
        postAttack(level, weapons, target, source);
        return true;
    }
}
