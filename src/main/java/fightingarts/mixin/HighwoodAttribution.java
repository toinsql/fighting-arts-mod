package fightingarts.mixin;

import fightingarts.HighwoodEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Keep vanilla damage types and mitigation for delayed effects. */
@Mixin(LivingEntity.class)
abstract class HighwoodAttribution {
    @ModifyVariable(method="hurt", at=@At("HEAD"), argsOnly=true)
    private DamageSource highwood$owner(DamageSource source) {
        return HighwoodEffects.attribute((LivingEntity)(Object)this,source);
    }
}
