package fightingarts.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.moonfazer.arsenal.client.BackSlotClientEvents", remap = false)
abstract class ArsenalBackSlot {
    @Inject(method = {"onClientTick","onScreenRender","onMousePressed"}, at = @At("HEAD"), cancellable = true, remap = false)
    private static void fightingarts$prioritizeStyleSlots(CallbackInfo ci) { ci.cancel(); }
}
