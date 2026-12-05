package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fightingarts.client.MatterEyesMaterial;
import fightingarts.client.MatterClient;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
abstract class MatterPlayerSkinMixin {
    @Inject(method = "getRenderType", at = @At("RETURN"), cancellable = true)
    private void fightingarts$awakenedEyes(LivingEntity actor, boolean visible, boolean translucent, boolean outline,
                                           CallbackInfoReturnable<RenderType> result) {
        if (visible && !translucent && actor instanceof AbstractClientPlayer player)
            result.setReturnValue(MatterEyesMaterial.skin(player, result.getReturnValue()));
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void fightingarts$eyeEmitter(EntityModel<?> model, PoseStack pose, VertexConsumer vertices,
                                          int light, int overlay, int color, Operation<Void> original,
                                          @Local(argsOnly = true) LivingEntity actor,
                                          @Local(argsOnly = true, ordinal = 1) float partial) {
        if (actor instanceof AbstractClientPlayer player && model instanceof PlayerModel<?> playerModel)
            MatterClient.renderThirdPersonPose(player, playerModel, pose, partial);
        original.call(model, pose, vertices, light, overlay, color);
        if (actor instanceof AbstractClientPlayer player && model instanceof PlayerModel<?> playerModel)
            MatterEyesMaterial.capture(player, playerModel, pose, partial);
    }
}
