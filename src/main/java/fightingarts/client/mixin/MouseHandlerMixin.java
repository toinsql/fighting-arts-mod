package fightingarts.client.mixin;

import fightingarts.client.StyleClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.util.SmoothDouble;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Shadow @Final private SmoothDouble smoothTurnX;
    @Shadow @Final private SmoothDouble smoothTurnY;
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    @org.spongepowered.asm.mixin.injection.ModifyArgs(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"),require=0)
    private void highwood$aim(org.spongepowered.asm.mixin.injection.invoke.arg.Args args) {
        if(fightingarts.client.SlowView.slowed()) {
            args.set(0,(double)args.get(0)*.3);
            args.set(1,(double)args.get(1)*.3);
        }
        double slow = fightingarts.client.SaqueClient.turning();
        if (slow < 1) {
            args.set(0,(double)args.get(0)*slow);
            args.set(1,(double)args.get(1)*slow);
        }
        if(fightingarts.client.HighwoodClient.preparing()) {
            args.set(0,(double)args.get(0)*.42);
            args.set(1,(double)args.get(1)*.42);
        }
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void fightingarts$lockTurn(double frameTime, CallbackInfo ci) {
        if (fightingarts.client.SaqueClient.drawing()) {
            fightingarts.client.SaqueClient.brush(accumulatedDX, accumulatedDY);
            smoothTurnX.reset();
            smoothTurnY.reset();
            ci.cancel();
            return;
        }
        if (StyleClient.isCinematic() || fightingarts.client.SkillHud.aimLocked()) {
            smoothTurnX.reset();
            smoothTurnY.reset();
            ci.cancel();
        }
    }
}
