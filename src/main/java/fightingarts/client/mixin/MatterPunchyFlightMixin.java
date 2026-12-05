package fightingarts.client.mixin;

import fightingarts.client.MatterPunchy;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "punchymoves.client.animation.CreativeFlightState", remap = false)
abstract class MatterPunchyFlightMixin {
    @Inject(method = "isFlying", at = @At("HEAD"), cancellable = true, require = 0)
    private static void fightingarts$mageFlight(AbstractClientPlayer player, CallbackInfoReturnable<Boolean> result) {
        if (MatterPunchy.usesFlight(player)) result.setReturnValue(true);
    }
}
