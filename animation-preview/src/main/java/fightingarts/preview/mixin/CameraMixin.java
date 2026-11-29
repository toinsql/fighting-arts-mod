package fightingarts.preview.mixin;

import fightingarts.preview.AnimationPreview;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "setup", at = @At("TAIL"))
    private void animationPreview$move(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo ci) {
        if (detached || !(entity instanceof LocalPlayer player)) return;
        var camera = (Camera) (Object) this;
        var offset = AnimationPreview.worldOffset(player, camera.getYRot(), partialTick);
        if (offset != null) {
            var position = camera.getPosition();
            setPosition(position.x + offset.x, position.y + offset.y, position.z + offset.z);
        }
    }
}
