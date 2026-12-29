package fightingarts.client.mixin;

import fightingarts.StyleNetwork;
import fightingarts.client.StyleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class MinecraftAttackMixin {
    @org.spongepowered.asm.mixin.Shadow private int missTime;

    @Inject(method="startAttack",at=@At("HEAD"),cancellable=true)
    private void fightingarts$blockClick(CallbackInfoReturnable<Boolean> callback) {
        if(fightingarts.client.SkillHud.sightActive()){callback.setReturnValue(false);return;}
        Minecraft mc=(Minecraft)(Object)this;
        if (fightingarts.client.HighwoodClient.equipped()) {
            callback.setReturnValue(false);
            return;
        }
        if (fightingarts.client.AtlasClient.waitForRelease()) {
            callback.setReturnValue(false);
            return;
        }
        if (fightingarts.client.KungFuClient.equipped() || fightingarts.client.SondaClient.equipped() || fightingarts.client.QuilhaClient.equipped() || fightingarts.client.FarolClient.equipped() || fightingarts.client.SedaClient.equipped() || fightingarts.client.NeveClient.equipped() || fightingarts.client.AtlasClient.equipped() || fightingarts.client.VielaClient.equipped() || fightingarts.client.EsgrimaClient.equipped()) {
            StyleNetwork.requestAttack(false);
            callback.setReturnValue(false);
            return;
        }
        if (fightingarts.client.MatterClient.interceptAttack()) {
            callback.setReturnValue(false);
            return;
        }
        if (fightingarts.client.EnxadaClient.interceptAttack()) {
            if (fightingarts.client.EnxadaClient.canAttack()) StyleNetwork.requestAttack(false);
            callback.setReturnValue(false);
            return;
        }
        if (!StyleClient.attackMode() || !(mc.hitResult instanceof BlockHitResult hit)) return;
        var hidden = fightingarts.client.PlantAim.behind(mc, hit);
        if (hidden != null) {
            mc.hitResult = hidden;
            mc.crosshairPickEntity = hidden.getEntity();
            return;
        }
        // During a leap, consume an empty swing before vanilla's miss delay can swallow it.
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK
                && (fightingarts.client.SkillHud.local() == null || fightingarts.client.SkillHud.local().skill() != 4)) return;
        StyleNetwork.requestAttack(false);
        callback.setReturnValue(false);
    }

    @Inject(method="continueAttack",at=@At("HEAD"),cancellable=true)
    private void fightingarts$holdToMine(boolean held,CallbackInfo callback) {
        if (!held) missTime = 0;
        Minecraft mc=(Minecraft)(Object)this;
        if (!StyleClient.attackMode()) return;
        mc.gameMode.stopDestroyBlock();
        callback.cancel();
    }
}
