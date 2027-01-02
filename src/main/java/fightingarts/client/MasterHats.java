package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.*;
import java.util.Map;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** What a master wears on the head and no skin can hold: a brim, a propeller, a bun, and one bird that refuses to leave. */
final class MasterHats {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "master_hats"), "main");
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/entity/master/hats.png");
    private final Map<StyleId, ModelPart> hats;
    private final ModelPart blades, bird;

    MasterHats(ModelPart root) {
        hats = Map.of(StyleId.PISTOLAS, root.getChild("rider"), StyleId.YOYO, root.getChild("tall"), StyleId.NUNCHAKU, root.getChild("bun"), StyleId.BASTAO, root.getChild("bird"));
        blades = root.getChild("tall").getChild("blades");
        bird = root.getChild("bird");
    }

    static LayerDefinition create() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var rider = root.addOrReplaceChild("rider", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7, -7.2f, -8, 14, 1, 16)
                .texOffs(0, 20).addBox(-4.5f, -11.2f, -4.5f, 9, 4, 9, new CubeDeformation(.12f)), PartPose.offsetAndRotation(0, 0, 0, -.07f, 0, .05f));
        for (int s = -1; s <= 1; s += 2) {
            rider.addOrReplaceChild("curl" + s, CubeListBuilder.create().texOffs(64, 0).addBox(-.5f, -2.5f, -7, 1, 3, 14), PartPose.offsetAndRotation(s * 7.2f, -6.6f, 0, 0, 0, s * .45f));
            rider.addOrReplaceChild("top" + s, CubeListBuilder.create().texOffs(40, 20).addBox(-1.6f, -1, -4, 3, 1, 8), PartPose.offsetAndRotation(s * 2.6f, -11.2f, 0, .06f, 0, s * .12f));
        }
        var tall = root.addOrReplaceChild("tall", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-6, -7.6f, -6, 12, 1, 12)
                .texOffs(0, 56).addBox(-4.5f, -14.6f, -4.5f, 9, 7, 9, new CubeDeformation(.1f))
                .texOffs(40, 56).addBox(-.5f, -17, -.5f, 1, 3, 1), PartPose.offsetAndRotation(0, 0, 0, -.06f, 0, -.09f));
        var blades = tall.addOrReplaceChild("blades", CubeListBuilder.create().texOffs(48, 64).addBox(-1, -.6f, -1, 2, 1, 2), PartPose.offset(0, -17, 0));
        for (int i = 0; i < 3; i++) blades.addOrReplaceChild("blade" + i, CubeListBuilder.create().texOffs(48, new int[]{56, 59, 68}[i]).addBox(.5f, -.3f, -1, 6, 1, 2, new CubeDeformation(0, -.25f, 0)),
                PartPose.offsetAndRotation(0, 0, 0, .3f, i * Mth.TWO_PI / 3, 0));
        var bun = root.addOrReplaceChild("bun", CubeListBuilder.create().texOffs(64, 40).addBox(-2.5f, -10.6f, 1.2f, 5, 5, 4, new CubeDeformation(.1f)), PartPose.ZERO);
        for (int s = -1; s <= 1; s += 2) bun.addOrReplaceChild("stick" + s, CubeListBuilder.create().texOffs(84, 40).addBox(-.5f, -6, -.5f, 1, 12, 1), PartPose.offsetAndRotation(0, -8.2f, 3.4f, .1f, 0, s * .95f));
        root.addOrReplaceChild("bird", CubeListBuilder.create()
                .texOffs(92, 40).addBox(-1.5f, -3, -2, 3, 3, 4)
                .texOffs(108, 40).addBox(-1, -4.6f, -3, 2, 2, 2, new CubeDeformation(.2f))
                .texOffs(118, 40).addBox(-.5f, -4, -4, 1, 1, 1, new CubeDeformation(-.1f))
                .texOffs(108, 46).addBox(-1, -2.6f, 2, 2, 1, 3), PartPose.offset(1, -8.2f, 0));
        return LayerDefinition.create(mesh, 128, 128);
    }

    void draw(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity e, StyleId style, ModelPart head, float age) {
        ModelPart hat = hats.get(style);
        // The one who kneels has lost it somewhere on the way.
        if (hat == null || e.isInvisible() || e instanceof StyleBoss b && (b.beast() || b.state() == StyleBoss.YIELDED && style != StyleId.NUNCHAKU)) return;
        blades.yRot = age * .35f;
        float hop = Math.max(0, Mth.sin(age * .11f) * 6 - 5);
        bird.y = -8.2f - hop * 1.6f;
        bird.yRot = Mth.floor(age / 41) * 2.1f % 1.6f - .8f;
        pose.pushPose();
        head.translateAndRotate(pose);
        hat.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), light, LivingEntityRenderer.getOverlayCoords(e, 0));
        pose.popPose();
    }
}
