package fightingarts.client.mixin;

import fightingarts.client.AwakeningAtmosphere;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
abstract class AwakeningLightmapMixin {
    @Shadow private boolean updateLightTexture;
    @Unique private double fightingarts$darkness;

    @Inject(method = "updateLightTexture", at = @At("HEAD"))
    private void fightingarts$sampleLocalDarkness(float partialTick, CallbackInfo callback) {
        double darkness = AwakeningAtmosphere.lightDarkness(partialTick);
        if (darkness != fightingarts$darkness) updateLightTexture = true;
        fightingarts$darkness = darkness;
    }

    @ModifyArg(method = "updateLightTexture", index = 2, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/NativeImage;setPixelRGBA(III)V"))
    private int fightingarts$darkenWorldLighting(int color) {
        return AwakeningAtmosphere.darkenLight(color, fightingarts$darkness);
    }
}
