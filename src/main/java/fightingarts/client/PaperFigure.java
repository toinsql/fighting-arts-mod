package fightingarts.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.client.AnimationRenderer.Pose;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** Uma pessoa de papelao: a skin dela na pose de um clipe, achatada, colada numa chapa com borda creme e verso cru. */
final class PaperFigure {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final float SIZE = .9375f / 16;
    private static final int CREAM = 0xfffaf4e4, CARD = 0xffb98c5a;
    private static final float[][] BOXES = {{-4, 24, -4, 4, 32, 4}, {-4, 12, -2, 4, 24, 2}, {4, 12, -2, 8, 24, 2}, {-8, 12, -2, -4, 24, 2}, {0, 0, -2, 4, 12, 2}, {-4, 0, -2, 0, 12, 2}};
    private static final String[] NAMES = {"head", "torso", "right_arm", "left_arm", "right_leg", "left_leg"};
    private static PlayerModel<LivingEntity> wide, slim;

    /** Para que lado o papel e fino. */
    enum Flat { FRONT, SIDE, NONE }

    private PaperFigure() {}

    /** O que desenhar. tint multiplica a skin, item vai na mao direita (vazio = nada). */
    record Look(PlayerSkin skin, Pose pose, Map<String, JsonObject> rig, int tint, ItemStack item, Flat flat, float scale, boolean outline) {
        static Look of(AbstractClientPlayer p, Pose pose, Map<String, JsonObject> rig) { return of(p.getSkin(), pose, rig); }

        static Look of(PlayerSkin skin, Pose pose, Map<String, JsonObject> rig) { return new Look(skin, pose, rig, -1, ItemStack.EMPTY, Flat.FRONT, 1, true); }

        Look tint(int color) { return new Look(skin, pose, rig, color, item, flat, scale, outline); }

        Look item(ItemStack stack) { return new Look(skin, pose, rig, tint, stack, flat, scale, outline); }

        Look flat(Flat way) { return new Look(skin, pose, rig, tint, item, way, scale, outline); }

        Look scale(double s) { return new Look(skin, pose, rig, tint, item, flat, (float) s, outline); }

        Look bare() { return new Look(skin, pose, rig, tint, item, flat, scale, false); }
    }

    private static PlayerModel<LivingEntity> model(boolean thin) {
        if (wide == null) {
            wide = new PlayerModel<>(MC.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel<>(MC.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
            wide.young = slim.young = false;
        }
        return thin ? slim : wide;
    }

    /** Desenha com os pes no zero e a frente para -z. */
    static void draw(PoseStack pose, MultiBufferSource buffers, Look look, int light) {
        float thin = look.flat == Flat.NONE ? 1 : .16f, s = look.scale;
        if (s <= .01f) return;
        pose.pushPose();
        pose.scale(s, s, s);
        if (look.outline && look.flat != Flat.NONE) plate(pose, buffers, look, light, thin);
        pose.scale(look.flat == Flat.SIDE ? thin : 1, 1, look.flat == Flat.FRONT ? thin : 1);
        pose.scale(-1, -1, 1);
        pose.scale(.9375f, .9375f, .9375f);
        pose.translate(0, -1.501f, 0);
        var m = model(look.skin.model() == PlayerSkin.Model.SLIM);
        AnimationRenderer.apply(m, look.pose, false, look.rig);
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
        m.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(look.skin.texture())), light, OverlayTexture.NO_OVERLAY, look.tint);
        if (!look.item.isEmpty()) {
            pose.pushPose();
            m.translateToHand(HumanoidArm.RIGHT, pose);
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(1 / 16f, .125f, -.625f);
            MC.getItemRenderer().renderStatic(look.item, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, light, OverlayTexture.NO_OVERLAY, pose, buffers, MC.level, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    static Map<String, Matrix4f> bones(Pose p, Map<String, JsonObject> rig) {
        var worlds = new HashMap<String, Matrix4f>();
        for (String bone : rig.keySet()) AnimationRenderer.world(bone, p, worlds, rig);
        return worlds;
    }

    /** A chapa atras da figura: a mesma silhueta um pouco maior. */
    private static void plate(PoseStack pose, MultiBufferSource buffers, Look look, int light, float thin) {
        var bones = bones(look.pose, look.rig);
        pose.pushPose();
        if (look.flat == Flat.SIDE) pose.scale(thin * .5f * SIZE, SIZE, SIZE);
        else {
            pose.translate(0, 0, .05);
            pose.scale(SIZE, SIZE, thin * .5f * SIZE);
        }
        var out = buffers.getBuffer(PaperStage.type());
        float more = .85f;
        for (int i = 0; i < NAMES.length; i++) {
            var m = bones.get(NAMES[i]);
            if (m == null) continue;
            float[] b = BOXES[i], o = AnimationRenderer.Clip.vec(look.rig.get(NAMES[i]).get("origin"));
            PaperStage.box(pose, out, m, b[0] - o[0] - more, b[1] - o[1] - more, b[2] - o[2] - more, b[3] - o[0] + more, b[4] - o[1] + more, b[5] - o[2] + more, light, CREAM, CARD);
        }
        pose.popPose();
    }
}
