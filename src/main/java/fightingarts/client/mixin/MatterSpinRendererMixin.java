package fightingarts.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.client.MatterClient;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class MatterSpinRendererMixin {
    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void fightingarts$matterSpin(LivingEntity entity, PoseStack pose, float age, float yaw,
                                         float partial, float scale, CallbackInfo callback) {
        fightingarts.client.KungFuClient.rotation(entity, pose, yaw, partial);
        float spin = MatterClient.spin(entity, partial);
        if (spin != 0) pose.mulPose(Axis.YP.rotationDegrees(spin));
        MatterClient.grappleRotation(entity, pose, yaw, partial);
    }
}
