package fightingarts.client.mixin;

import fightingarts.client.StyleClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "punchymoves.client.camera.ShoulderCameraController", remap = false)
abstract class PunchyShoulderCameraMixin {
    @Inject(method = {"isActive", "hasCustomCamera"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void fightingarts$yieldToTransformation(CallbackInfoReturnable<Boolean> cir) {
        // Suspend the shoulder pose and FOV without changing Punchy's activation or preferences.
        if (StyleClient.isCinematic()) cir.setReturnValue(false);
    }
}
