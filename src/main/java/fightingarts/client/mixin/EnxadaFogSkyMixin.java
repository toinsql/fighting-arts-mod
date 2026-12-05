package fightingarts.client.mixin;

import fightingarts.client.EnxadaEffects;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class EnxadaFogSkyMixin {
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void fightingarts$hideSkyInFog(Matrix4f modelView, Matrix4f projection, float partial, Camera camera,
                                           boolean foggyDimension, Runnable setupFog, CallbackInfo callback) {
        // The world renderer has already cleared the background to the current fog color.
        if (fightingarts.client.MatterClient.blackSky() || EnxadaEffects.fogObscuresSky(camera.getPosition(), partial)) callback.cancel();
    }
}
