package fightingarts.client.mixin;

import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;

@Mixin(ItemInHandRenderer.class)
public interface ItemInHandRendererAccessor {
    @Invoker("applyItemArmTransform")
    void fightingarts$placeVanillaItem(PoseStack pose, HumanoidArm arm, float equip);

    @Invoker("applyItemArmAttackTransform")
    void fightingarts$swingVanillaItem(PoseStack pose, HumanoidArm arm, float swing);

    @Invoker("renderPlayerArm")
    void fightingarts$renderEmptyArm(PoseStack pose, MultiBufferSource buffers, int light, float equip, float swing,
                                     HumanoidArm arm);

    @Accessor("oMainHandHeight")
    void fightingarts$setPreviousMainHandHeight(float height);

    @Accessor("oOffHandHeight")
    void fightingarts$setPreviousOffHandHeight(float height);
}
