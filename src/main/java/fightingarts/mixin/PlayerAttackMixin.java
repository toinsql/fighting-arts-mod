package fightingarts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import fightingarts.Bodies;
import fightingarts.StyleService;
import fightingarts.StyleDeathMessage;
import fightingarts.StyleWeaponEffects;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerAttackMixin {
    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getWeaponItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack fightingarts$resolveKit(ItemStack original, Entity target,
                                              @Share("styleWeapons") LocalRef<List<ItemStack>> kit) {
        if ((Object)this instanceof ServerPlayer player) {
            var weapons = StyleService.attackWeapons(player, target);
            if (!weapons.isEmpty()) {
                kit.set(weapons);
                return ItemStack.EMPTY;
            }
        }
        return original;
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/damagesource/DamageSources;playerAttack(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/damagesource/DamageSource;"))
    private DamageSource fightingarts$weaponSource(DamageSource original,
                                                   @Share("styleWeapons") LocalRef<List<ItemStack>> kit) {
        if (kit.get() == null) return original;
        ServerPlayer player = (ServerPlayer)(Object)this;
        var state = StyleService.current(player);
        DamageSource source = state == null ? original : StyleDeathMessage.source(original, state.style().id() + "_basic");
        return StyleWeaponEffects.source(source, kit.get());
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/player/Player;getEnchantedDamage(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/damagesource/DamageSource;)F"))
    private float fightingarts$weaponDamage(Player player, Entity target, float damage, DamageSource source,
                                            Operation<Float> original,
                                            @Share("styleWeapons") LocalRef<List<ItemStack>> kit) {
        return kit.get() == null ? original.call(player, target, damage, source)
                : StyleWeaponEffects.damage((ServerLevel)player.level(), kit.get(), target, source, damage);
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/player/Player;getKnockback(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)F"))
    private float fightingarts$weaponKnockback(Player player, Entity target, DamageSource source, Operation<Float> original,
                                               @Share("styleWeapons") LocalRef<List<ItemStack>> kit) {
        return kit.get() == null ? original.call(player, target, source)
                : StyleWeaponEffects.knockback((ServerLevel)player.level(), kit.get(), target, source);
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void fightingarts$weaponEffects(ServerLevel level, Entity target, DamageSource source, Operation<Void> original,
                                            @Share("styleWeapons") LocalRef<List<ItemStack>> kit) {
        if (kit.get() == null) original.call(level, target, source);
        else StyleWeaponEffects.postAttack(level, kit.get(), target, source);
    }

    /** The blow of a style already shows its damage as a number, so the dark hearts would only cover the target. */
    @WrapOperation(method = "attack", require = 0, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"))
    private int fightingarts$noHearts(ServerLevel level, net.minecraft.core.particles.ParticleOptions type, double x, double y, double z,
                                      int count, double dx, double dy, double dz, double speed, Operation<Integer> original,
                                      @Share("styleWeapons") LocalRef<List<ItemStack>> kit) {
        return kit.get() == null ? original.call(level, type, x, y, z, count, dx, dy, dz, speed) : 0;
    }

    /** The blow of a style has its own sounds. Here only the weapon that passes is missing, the hit comes with the feedback. */
    @WrapOperation(method = "attack", require = 0, at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
    private void fightingarts$ownSounds(net.minecraft.world.level.Level level, Player except, double x, double y, double z,
                                        net.minecraft.sounds.SoundEvent sound, net.minecraft.sounds.SoundSource source, float volume, float pitch,
                                        Operation<Void> original, @Share("styleWeapons") LocalRef<List<ItemStack>> kit) {
        if (kit.get() == null) original.call(level, except, x, y, z, sound, source, volume, pitch);
        else if (sound != net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_KNOCKBACK) StyleService.swingSound((ServerPlayer)(Object)this);
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D", ordinal = 0))
    private double fightingarts$useStyleSwordDamage(double vanillaDamage, Entity target) {
        return (Object)this instanceof ServerPlayer player
                ? StyleService.styleAttackDamage(player, target, vanillaDamage) : vanillaDamage;
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean fightingarts$confirmFallingHit(Entity target, DamageSource source, float damage,
                                                   Operation<Boolean> hurt,
                                                   @Share("styleWeapons") LocalRef<List<ItemStack>> kit,
                                                   @Share("fallingDash") LocalBooleanRef fallingDash,
                                                   @Share("fallingHitDamage") LocalFloatRef fallingHitDamage) {
        LivingEntity victim = kit.get() == null ? null : Bodies.living(target);
        float healthBefore = victim == null ? 0 : StyleWeaponEffects.healthWithAbsorption(victim);
        boolean damaged = hurt.call(target, source, damage);
        if (damaged && victim != null && (Object)this instanceof ServerPlayer player)
            StyleWeaponEffects.showDamage(player, victim, source, healthBefore, true, false);
        if (damaged && (Object)this instanceof ServerPlayer player && StyleService.confirmHit(player, target)) {
            fallingDash.set(true);
            fallingHitDamage.set(damage);
        }
        return damaged;
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void fightingarts$extendDashAfterAttack(Entity target, CallbackInfo ci,
                                                   @Share("fallingDash") LocalBooleanRef fallingDash,
                                                   @Share("fallingHitDamage") LocalFloatRef fallingHitDamage) {
        if (fallingDash.get() && (Object)this instanceof ServerPlayer player) {
            StyleService.finishFallingDash(player, target, fallingHitDamage.get());
        }
    }
}
