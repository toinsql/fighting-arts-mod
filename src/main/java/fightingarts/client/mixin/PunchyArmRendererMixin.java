package fightingarts.client.mixin;

import fightingarts.client.FirstPersonStyleRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Punchy is optional; suppress only its separate first-person render pass. */
@Pseudo
@Mixin(targets = "punchy.client.render.PunchyArmRenderer", remap = false)
abstract class PunchyArmRendererMixin {
    @Inject(method = "renderFirstPerson", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void fightingarts$hidePunchyHands(CallbackInfo ci) {
        float partialTick = net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        if (fightingarts.client.MatterClient.hands() || fightingarts.client.MatterClient.domainTargetView()
                || (fightingarts.client.EnxadaClient.mainHandOnly() || fightingarts.client.KungFuClient.equipped() || fightingarts.client.SondaClient.equipped() || fightingarts.client.QuilhaClient.equipped() || fightingarts.client.FarolClient.equipped() || fightingarts.client.SedaClient.equipped() || fightingarts.client.NeveClient.equipped() || fightingarts.client.AtlasClient.equipped() || fightingarts.client.VielaClient.equipped() || fightingarts.client.EsgrimaClient.equipped() || fightingarts.client.HighwoodClient.equipped())
                || FirstPersonStyleRenderer.ownsHands() && !FirstPersonStyleRenderer.loweringVanillaHand(partialTick)) ci.cancel();
    }
}
