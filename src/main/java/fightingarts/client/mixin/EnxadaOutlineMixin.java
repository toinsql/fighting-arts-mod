package fightingarts.client.mixin;

import fightingarts.client.EnxadaEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class EnxadaOutlineMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void fightingarts$showEnxadaTarget(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        if (EnxadaEffects.occludedByFog(entity, partial)) callback.setReturnValue(false);
        else if (fightingarts.client.KungFuClient.outline(entity) || fightingarts.client.MatterClient.outlinedTarget(entity) || EnxadaEffects.outlineColor(entity) >= 0)
            callback.setReturnValue(true);
    }

    @Mixin(Entity.class)
    abstract static class Color {
        @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
        private void fightingarts$enxadaTargetColor(CallbackInfoReturnable<Integer> callback) {
            Entity entity = (Entity) (Object) this;
            int color = fightingarts.client.KungFuClient.outline(entity) ? 0x56efff : fightingarts.client.MatterClient.outlinedTarget(entity) ? 0xffffff : EnxadaEffects.outlineColor(entity);
            if (color >= 0) callback.setReturnValue(color);
        }
    }
}
