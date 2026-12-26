package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fightingarts.client.EsgrimaClient;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The bearer of a silence walks. */
@Mixin(LocalPlayer.class)
abstract class SlowSprintMixin {
    @ModifyReturnValue(method = "canStartSprinting", at = @At("RETURN"))
    private boolean fightingarts$onlySteps(boolean can) {
        return can && !EsgrimaClient.walksOnly();
    }
}
