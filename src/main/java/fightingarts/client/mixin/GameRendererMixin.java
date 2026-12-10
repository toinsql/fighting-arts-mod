package fightingarts.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.client.StyleClient;
import fightingarts.client.CombatFeedbackClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true)
    private void fightingarts$updateSceneCamera(DeltaTracker timer, CallbackInfo ci) {
        if (CombatFeedbackClient.beginWorldRender()) {
            ci.cancel();
            return;
        }
        StyleClient.updateRenderCamera(timer.getGameTimeDeltaPartialTick(false));
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V", shift = At.Shift.AFTER))
    private void fightingarts$composeCombatScreen(DeltaTracker timer, boolean tick, CallbackInfo ci) {
        CombatFeedbackClient.renderScreen();
    }

    @Inject(method = {"bobView", "bobHurt"}, at = @At("HEAD"), cancellable = true)
    private void fightingarts$lockCameraMotion(PoseStack pose, float partialTick, CallbackInfo ci) {
        if (StyleClient.isCinematic()) ci.cancel();
    }
}
