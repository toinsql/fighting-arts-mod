package fightingarts.preview.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.preview.AnimationPreview;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = {"bobView", "bobHurt"}, at = @At("HEAD"), cancellable = true)
    private void animationPreview$steadyView(PoseStack pose, float partialTick, CallbackInfo ci) {
        if (AnimationPreview.suppressViewBob()) ci.cancel();
    }

    @Redirect(method = "renderItemInHand", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/player/LocalPlayer;I)V"))
    private void animationPreview$render(ItemInHandRenderer renderer, float partialTick, PoseStack pose,
                                         MultiBufferSource.BufferSource buffers, LocalPlayer player, int light) {
        if (!AnimationPreview.renderHands(player, pose, buffers, light, partialTick)) {
            renderer.renderHandsWithItems(partialTick, pose, buffers, player, light);
        }
    }
}
