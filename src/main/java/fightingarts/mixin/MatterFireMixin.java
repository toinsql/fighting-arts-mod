package fightingarts.mixin;

import fightingarts.MatterFire;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BaseFireBlock.class)
abstract class MatterFireMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void fightingarts$skipOwnFlame(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (fightingarts.HighwoodEffects.flame(level,pos,entity) || MatterFire.protects(level, pos, entity)) ci.cancel();
    }
}
