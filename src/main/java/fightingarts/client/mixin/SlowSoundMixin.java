package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fightingarts.client.SlowView;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whoever crawls hears the world deeper and slower. The menu and the music stay as they are. */
@Mixin(SoundEngine.class)
abstract class SlowSoundMixin {
    @ModifyReturnValue(method = "calculatePitch", at = @At("RETURN"))
    private float fightingarts$deepen(float pitch, SoundInstance sound) {
        return sound.getSource() == SoundSource.MASTER || sound.getSource() == SoundSource.MUSIC || !SlowView.slowed() ? pitch : Math.max(.5f, pitch * .55f);
    }
}
