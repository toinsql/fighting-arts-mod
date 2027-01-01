package fightingarts.client.mixin;

import fightingarts.client.FinalBlow;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The last enemy of a fight tips over in slow motion. */
@Mixin(LivingEntityRenderer.class)
abstract class FallingBodyMixin {
    @ModifyVariable(method = "setupRotations", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float fightingarts$fallSlowly(float partial, LivingEntity entity) {
        return entity.deathTime > 0 ? FinalBlow.falling(entity, partial) : partial;
    }
}
