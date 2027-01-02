package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.client.EnxadaClient;
import fightingarts.client.FirstPersonStyleRenderer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemInHandRenderer.class)
abstract class VanillaHandSlideMixin {
    @ModifyExpressionValue(method = "renderHandsWithItems", at = @At(value = "FIELD", target =
            "Lnet/minecraft/client/renderer/ItemInHandRenderer$HandRenderSelection;renderMainHand:Z"))
    private boolean fightingarts$keepStyleHands(boolean vanillaMainHand, float partialTick) {
        return vanillaMainHand || FirstPersonStyleRenderer.usesStyleHands(partialTick) || (EnxadaClient.mainHandOnly() || fightingarts.client.KungFuClient.equipped() || fightingarts.client.SaqueClient.equipped() || fightingarts.client.TeatroClient.equipped() || fightingarts.client.FloweryClient.equipped() || fightingarts.client.DiableClient.equipped() || fightingarts.client.NunchakuClient.equipped() || fightingarts.client.BoxeClient.equipped() || fightingarts.client.PistolasClient.equipped() || fightingarts.client.BastaoClient.equipped() || fightingarts.client.YoyoClient.equipped() || fightingarts.client.EsgrimaClient.equipped() || fightingarts.client.HighwoodClient.equipped())
                || fightingarts.client.MatterClient.hands();
    }

    @ModifyExpressionValue(method = "renderHandsWithItems", at = @At(value = "FIELD", target =
            "Lnet/minecraft/client/renderer/ItemInHandRenderer$HandRenderSelection;renderOffHand:Z"))
    private boolean fightingarts$enxadaHandOnly(boolean vanillaOffHand) {
        return vanillaOffHand && !fightingarts.client.MatterClient.hands() && !(EnxadaClient.mainHandOnly() || fightingarts.client.KungFuClient.equipped() || fightingarts.client.SaqueClient.equipped() || fightingarts.client.TeatroClient.equipped() || fightingarts.client.FloweryClient.equipped() || fightingarts.client.DiableClient.equipped() || fightingarts.client.NunchakuClient.equipped() || fightingarts.client.BoxeClient.equipped() || fightingarts.client.PistolasClient.equipped() || fightingarts.client.BastaoClient.equipped() || fightingarts.client.YoyoClient.equipped() || fightingarts.client.EsgrimaClient.equipped() || fightingarts.client.HighwoodClient.equipped());
    }

    @WrapMethod(method = "renderHandsWithItems")
    private void fightingarts$slide(float partialTick, PoseStack pose, MultiBufferSource.BufferSource buffers,
                                    LocalPlayer player, int light, Operation<Void> original) {
        double offset = FirstPersonStyleRenderer.vanillaHandOffset(partialTick);
        if (offset == 0 || (EnxadaClient.mainHandOnly() || fightingarts.client.KungFuClient.equipped() || fightingarts.client.SaqueClient.equipped() || fightingarts.client.TeatroClient.equipped() || fightingarts.client.FloweryClient.equipped() || fightingarts.client.DiableClient.equipped() || fightingarts.client.NunchakuClient.equipped() || fightingarts.client.BoxeClient.equipped() || fightingarts.client.PistolasClient.equipped() || fightingarts.client.BastaoClient.equipped() || fightingarts.client.YoyoClient.equipped() || fightingarts.client.EsgrimaClient.equipped() || fightingarts.client.HighwoodClient.equipped()) || fightingarts.client.MatterClient.hands()) {
            original.call(fightingarts.client.SlowView.partial(player, partialTick), pose, buffers, player, light);
            return;
        }
        pose.pushPose();
        pose.translate(0, -1.25 * offset, 0);
        try {
            original.call(fightingarts.client.SlowView.partial(player, partialTick), pose, buffers, player, light);
        } finally {
            pose.popPose();
        }
    }
}
