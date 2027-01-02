package fightingarts.client.mixin;

import fightingarts.client.FirstPersonStyleRenderer;
import fightingarts.client.EnxadaClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

@Mixin(targets = "net.neoforged.neoforge.client.ClientHooks")
abstract class FirstPersonHandMixin {
    @Inject(method = "renderSpecificFirstPersonHand(Lnet/minecraft/world/InteractionHand;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IFFFFLnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private static void fightingarts$renderBothHands(InteractionHand hand,PoseStack pose,MultiBufferSource buffers,int light,float partial,float pitch,float swing,float equip,ItemStack stack,CallbackInfoReturnable<Boolean> cir) {
        var event = new net.neoforged.neoforge.client.event.RenderHandEvent(hand,pose,buffers,light,
                fightingarts.client.SlowView.real(net.minecraft.client.Minecraft.getInstance().player,partial),pitch,swing,equip,stack);
        pose.pushPose();
        try {
            double recoil = fightingarts.client.CombatFeedbackClient.handRecoil();
            if (recoil > 0) pose.translate(0, -recoil * .45, recoil);
            if (fightingarts.client.SaqueAnimation.hand(event) || fightingarts.client.TeatroAnimation.hand(event) || fightingarts.client.FloweryAnimation.hand(event) || fightingarts.client.DiableAnimation.hand(event) || fightingarts.client.NunchakuAnimation.hand(event) || fightingarts.client.BoxeAnimation.hand(event) || fightingarts.client.PistolasAnimation.hand(event) || fightingarts.client.BastaoAnimation.hand(event) || fightingarts.client.YoyoAnimation.hand(event) || fightingarts.client.EsgrimaAnimation.hand(event) || fightingarts.client.HighwoodAnimation.hand(event) || fightingarts.client.KungFuAnimation.hand(event) || fightingarts.client.MatterClient.renderHand(event) || EnxadaClient.renderHand(event)) cir.setReturnValue(true);
            else FirstPersonStyleRenderer.render(event, cir);
        } finally {
            pose.popPose();
        }
    }
}
