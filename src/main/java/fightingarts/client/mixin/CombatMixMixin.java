package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import fightingarts.client.CombatMix;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The world steps back while an impact frame stands. Without this the frames only sound less alone, so nothing may break over it. */
@Mixin(SoundEngine.class)
abstract class CombatMixMixin {
    @ModifyExpressionValue(method = "play", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float fightingarts$begin(float volume, @Local(argsOnly = true) SoundInstance sound) {
        // Zero would end the sound, and it has to come back.
        return volume <= 0 ? volume : Math.max(.001f, volume * CombatMix.gain(sound));
    }

    @ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", require = 0, at = @At("RETURN"))
    private float fightingarts$follow(float volume, SoundInstance sound) {
        return volume <= 0 ? volume : Math.max(.001f, volume * CombatMix.gain(sound));
    }
}
