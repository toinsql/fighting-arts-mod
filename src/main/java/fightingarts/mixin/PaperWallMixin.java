package fightingarts.mixin;

import fightingarts.PaperEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A parede de papelao nao segura quem a criou. */
@Mixin(Entity.class)
abstract class PaperWallMixin {
    @Inject(method = "canCollideWith", at = @At("HEAD"), cancellable = true)
    private void fightingarts$paper(Entity other, CallbackInfoReturnable<Boolean> cir) {
        if (PaperEntity.passes((Entity) (Object) this, other)) cir.setReturnValue(false);
    }
}
