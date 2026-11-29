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
        else if (EnxadaEffects.outlineColor(entity) >= 0) callback.setReturnValue(true);
    }

    @Mixin(Entity.class)
    abstract static class Color {
        @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
        private void fightingarts$enxadaTargetColor(CallbackInfoReturnable<Integer> callback) {
            int color = EnxadaEffects.outlineColor((Entity) (Object) this);
            if (color >= 0) callback.setReturnValue(color);
        }
    }
}
