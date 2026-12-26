package fightingarts.client.mixin;

import fightingarts.client.SlowView;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Spreads one tick of a slowed entity over all the frames until its next one. */
@Mixin(LevelRenderer.class)
abstract class SlowEntityViewMixin {
    @ModifyVariable(method = "renderEntity", at = @At("HEAD"), argsOnly = true)
    private float fightingarts$smooth(float partial, Entity entity) {
        return SlowView.partial(entity, partial);
    }
}
