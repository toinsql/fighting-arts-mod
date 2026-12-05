package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.client.MatterPunchy;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "punchymoves.client.face.FaceLayer", remap = false)
abstract class MatterPunchyEyeMixin {
    @WrapOperation(method = "drawPlane", at = @At(value = "INVOKE",
            target = "Lpunchymoves/client/face/FaceLayer$Parts;glow()I"), require = 0)
    private static int fightingarts$forceEyeGlow(@Coerce Object parts, Operation<Integer> original) {
        int mask = original.call(parts);
        return MatterPunchy.eyeGlowActive() ? mask | 2 : mask;
    }

    @WrapOperation(method = "drawPlane", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/renderer/RenderType;entityTranslucentEmissive(Lnet/minecraft/resources/ResourceLocation;Z)Lnet/minecraft/client/renderer/RenderType;",
            remap = true), require = 0)
    private static RenderType fightingarts$unlitEyeMarks(ResourceLocation texture, boolean outline,
                                                        Operation<RenderType> original) {
        return MatterPunchy.eyeGlowActive() ? RenderType.eyes(texture) : original.call(texture, outline);
    }

    @WrapMethod(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",
            require = 0)
    private void fightingarts$eyes(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer actor,
                                   float swing, float amount, float partial, float age, float yaw, float pitch,
                                   Operation<Void> original) {
        var previous = MatterPunchy.beginEyes(actor, partial);
        try {
            original.call(pose, buffers, light, actor, swing, amount, partial, age, yaw, pitch);
        } finally {
            MatterPunchy.endEyes(previous);
        }
    }


    @Pseudo
    @Mixin(targets = "punchymoves.client.face.FaceLayer$Out", remap = false)
    static abstract class EyePieces {
        @WrapOperation(method = {"skinArea", "mark"}, at = @At(value = "INVOKE",
                target = "Lpunchymoves/client/face/FacePieces;add(ZZFFFFFFFFFI)V"), require = 0)
        private void fightingarts$whiteEye(@Coerce Object pieces, boolean textured, boolean glowing, float x0, float y0,
                                           float x1, float y1, float depth, float u0, float v0, float u1, float v1, int color,
                                           Operation<Void> original, @Local(argsOnly = true, ordinal = 0) int category) {
            // Expressions has already clipped these eye pieces against its animated eyelids.
            if (MatterPunchy.whiteEyePiece(category))
                original.call(pieces, false, true, x0, y0, x1, y1, depth, .5f, .5f, .5f, .5f, 0xffffff);
            else original.call(pieces, textured, glowing, x0, y0, x1, y1, depth, u0, v0, u1, v1, color);
        }
    }

}
