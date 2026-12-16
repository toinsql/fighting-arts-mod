package fightingarts.mixin;

import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightningBolt.class)
abstract class HighwoodLightning {
    @Inject(method="spawnFire",at=@At("HEAD"),cancellable=true)
    private void highwood$protectedFire(int count,CallbackInfo ci) {
        if(((LightningBolt)(Object)this).getTags().contains("highwood_bolt")) ci.cancel();
    }
}
