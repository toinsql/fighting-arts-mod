package fightingarts.client.mixin;

import fightingarts.SlowField;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaves out the ticks that do not exist inside a silence. */
@Mixin(ClientLevel.class)
abstract class SlowLevelMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void fightingarts$crawl(Entity entity, CallbackInfo ci) {
        if (SlowField.skips(entity)) ci.cancel();
    }
}
