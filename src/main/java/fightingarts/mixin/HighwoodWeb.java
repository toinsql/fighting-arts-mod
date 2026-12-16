package fightingarts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WebBlock.class)
abstract class HighwoodWeb {
    @Inject(method="entityInside",at=@At("HEAD"),cancellable=true)
    private void highwood$web(BlockState state,Level level,BlockPos pos,Entity entity,CallbackInfo ci) {
        if(fightingarts.HighwoodEffects.spare(level,pos,entity)) ci.cancel();
    }
}
