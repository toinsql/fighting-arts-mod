package fightingarts.mixin;

import fightingarts.SantoryuSkills;
import fightingarts.CombatRestrictions;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class StunnedMovementMixin {
    @Inject(method="startUsingItem",at=@At("HEAD"),cancellable=true)
    private void fightingarts$preventCharge(net.minecraft.world.InteractionHand hand,CallbackInfo callback) {
        var entity = (LivingEntity)(Object)this;
        if (SantoryuSkills.stunned(entity) || CombatRestrictions.movementRestrained(entity)) callback.cancel();
    }
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void fightingarts$preventJump(CallbackInfo callback) {
        var entity = (LivingEntity)(Object)this;
        if (SantoryuSkills.stunned(entity) || CombatRestrictions.movementRestrained(entity)) callback.cancel();
    }

    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3 fightingarts$stun(Vec3 input) {
        LivingEntity entity = (LivingEntity)(Object)this;
        if (!SantoryuSkills.stunned(entity)) return input;
        if (SantoryuSkills.anchoredStun(entity)) entity.setDeltaMovement(0, entity.getDeltaMovement().y, 0);
        return Vec3.ZERO;
    }
}
