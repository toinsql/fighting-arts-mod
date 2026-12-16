package fightingarts.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractArrow.class)
public interface HighwoodArrowAccess {
    @Invoker("doPostHurtEffects") void highwood$effect(LivingEntity target);
    @Invoker("onHitBlock") void highwood$land(BlockHitResult hit);
}
