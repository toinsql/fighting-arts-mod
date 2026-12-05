package fightingarts.mixin;

import fightingarts.CombatRestrictions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class CombatSwimmingMixin {
    @ModifyVariable(method = "setSwimming", at = @At("HEAD"), argsOnly = true)
    private boolean fightingarts$disableSwimmingInCombat(boolean swimming) {
        return swimming && !((Entity) (Object) this instanceof Player player && CombatRestrictions.active(player));
    }

    @ModifyVariable(method = "setPose", at = @At("HEAD"), argsOnly = true)
    private Pose fightingarts$keepCombatPoseUpright(Pose pose) {
        return pose == Pose.SWIMMING && (Object)this instanceof Player player && CombatRestrictions.active(player)
                ? Pose.CROUCHING : pose;
    }

    @Inject(method = "getPose", at = @At("RETURN"), cancellable = true)
    private void fightingarts$ignoreSwimmingPoseFromSync(CallbackInfoReturnable<Pose> callback) {
        if (callback.getReturnValue() == Pose.SWIMMING)
            callback.setReturnValue(fightingarts$keepCombatPoseUpright(Pose.SWIMMING));
    }
}
