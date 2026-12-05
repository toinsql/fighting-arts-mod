package fightingarts.mixin;

import fightingarts.SantoryuSkills;
import fightingarts.CombatRestrictions;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.network.syncher.EntityDataAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Creeper.class)
abstract class StunnedCreeperMixin {
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_IS_IGNITED;
    @Shadow private int swell;
    @Shadow private int oldSwell;

    @Inject(method="tick",at=@At("HEAD"))
    private void fightingarts$resetFuse(CallbackInfo callback) {
        Creeper creeper=(Creeper)(Object)this;
        boolean held = CombatRestrictions.movementRestrained(creeper);
        if (held) creeper.getEntityData().set(DATA_IS_IGNITED, false);
        if (held || SantoryuSkills.stunned(creeper)) {
            swell=0;
            oldSwell=0;
            creeper.setSwellDir(-1);
        }
    }

    @Inject(method = {"ignite", "explodeCreeper"}, at = @At("HEAD"), cancellable = true)
    private void fightingarts$preventRestrainedExplosion(CallbackInfo callback) {
        if (CombatRestrictions.movementRestrained((Creeper)(Object)this)) callback.cancel();
    }

    @Inject(method="isIgnited",at=@At("HEAD"),cancellable=true)
    private void fightingarts$pauseIgnition(CallbackInfoReturnable<Boolean> callback) {
        var creeper = (Creeper)(Object)this;
        if (SantoryuSkills.stunned(creeper) || CombatRestrictions.movementRestrained(creeper)) callback.setReturnValue(false);
    }
}
