package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fightingarts.SlowField;
import fightingarts.client.SlowView;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Smoke and sparks crawl where the time does. */
@Mixin(ParticleEngine.class)
abstract class SlowParticleMixin {
    @Inject(method = "tickParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void fightingarts$crawl(Particle particle, CallbackInfo ci) {
        if (!SlowField.fields(true).isEmpty() && SlowView.rests() && SlowView.inside(particle.getPos())) ci.cancel();
    }

    @WrapOperation(method = "render(Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;Ljava/util/function/Predicate;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;F)V"), require = 0)
    private void fightingarts$smooth(Particle particle, VertexConsumer out, Camera camera, float partial, Operation<Void> original) {
        original.call(particle, out, camera, SlowField.fields(true).isEmpty() ? partial : SlowView.particle(particle.getPos(), partial));
    }
}
