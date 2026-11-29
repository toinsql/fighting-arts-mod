package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.client.EnxadaClient;
import fightingarts.client.EnxadaEffects;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
abstract class EnxadaGuardPoseMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("TAIL"))
    private void fightingarts$grabSpin(AbstractClientPlayer player, PoseStack pose, float age, float yaw, float partial,
                                      float scale, CallbackInfo callback) {
        double spin = EnxadaClient.grabSpin(player, partial);
        if (spin > 0 && spin < 360) pose.mulPose(Axis.YP.rotationDegrees((float)-spin));
    }

    @ModifyExpressionValue(method = "setModelProperties", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;isCrouching()Z"))
    private boolean fightingarts$slidePose(boolean crouching, AbstractClientPlayer player) {
        return crouching || EnxadaEffects.sliding(player);
    }

    @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
    private static void fightingarts$enxadaGuard(AbstractClientPlayer player, InteractionHand hand,
                                                CallbackInfoReturnable<HumanoidModel.ArmPose> callback) {
        if (hand == InteractionHand.MAIN_HAND && EnxadaClient.guardPose(player))
            callback.setReturnValue(HumanoidModel.ArmPose.BLOCK);
    }
}
