package fightingarts.mixin;

import fightingarts.SlowField;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The connection drives the body of a player, so it is slowed here and not with the other entities. */
@Mixin(ServerPlayer.class)
abstract class SlowPlayerMixin {
    @Inject(method = "doTick", at = @At("HEAD"), cancellable = true)
    private void fightingarts$crawl(CallbackInfo ci) {
        if (SlowField.skips((ServerPlayer) (Object) this)) ci.cancel();
    }
}
