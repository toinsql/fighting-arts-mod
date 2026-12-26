package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Esgrima;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Puts the blade in the hand or in its sheath, and the sheath at the hip, in the other hand or in the ground. */
final class EsgrimaModel {
    private static final Minecraft MC = Minecraft.getInstance();

    private EsgrimaModel() {}

    /** @param drawn the blade is out, @param held the other hand has the sheath, @param seen and the eyes meet it, @param worn the sheath is with the fighter */
    private record Place(boolean drawn, boolean held, boolean seen, boolean worn) {}

    private static Place place(AbstractClientPlayer p, StyleState s, double now) {
        var status = EsgrimaClient.state(p);
        boolean worn = status == null || status.sheath() == Esgrima.Sheath.WORN;
        String clip = EnxadaAnimationTiming.transition(s.phase(), s.mode());
        double t = (now - s.phaseStart()) / 20;
        boolean drawn = !s.phase().equals("OFF");
        if (s.phase().equals("ACTIVE")) {
            var move = EsgrimaAnimation.current(p, now);
            clip = move == null ? null : move.clip();
            if (move != null) t = (now - move.start()) / 20;
        }
        var time = clip == null ? null : Esgrima.timing(clip);
        if (time == null) return new Place(drawn, false, false, worn);
        if (time.sheath() >= 0) drawn = t < time.sheath() || time.draw() >= 0 && t >= time.draw();
        else if (time.draw() >= 0) drawn = t >= time.draw();
        // Without its sheath the blade has nowhere to go.
        if (!worn) drawn = true;
        return new Place(drawn, worn && t >= time.handFrom() && t < time.handTo(), worn && t >= time.seeFrom() && t < time.seeTo(), worn);
    }

    static float size(ItemStack stack) {
        // Long blades of other mods are bigger in the hand. The usual scale of a sword there is .85.
        var scale = MC.getItemRenderer().getModel(stack, MC.level, null, 0).getTransforms().getTransform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale;
        return SwordModel.ITEM_SCALE * Mth.clamp(scale.x() / .85f, 1, 1.65f);
    }

    /** Draws sword and sheath in the frame of a bone whose blade runs along -z. */
    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, ItemStack stack, boolean sword, boolean sheath, Vector3f origin, float ahead) {
        var fit = ScabbardModel.of(stack);
        float size = size(stack);
        pose.pushPose();
        pose.translate(0, 0, -ahead);
        pose.scale(size, size, size);
        pose.mulPose(fit.toBone(origin));
        if (sheath) ScabbardModel.render(pose, buffers, light, stack);
        if (sword) MC.getItemRenderer().renderStatic(p, stack, ItemDisplayContext.NONE, false, pose, buffers, p == null ? MC.level : p.level(), light,
                OverlayTexture.NO_OVERLAY, p == null ? 0 : p.getId());
        pose.popPose();
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.swords().size() != 1) return;
        ItemStack stack = s.swords().getFirst();
        double now = p.level().getGameTime() + (double) partial;
        var place = place(p, s, now);
        var fit = ScabbardModel.of(stack);
        Pose frame = s.phase().equals("OFF") ? EsgrimaAnimation.rest() : EsgrimaAnimation.drawn(p);
        if (frame == null) return;
        if (place.drawn) {
            pose.pushPose();
            m.rightArm.translateAndRotate(pose);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.translate(SwordModel.slimHandOffset(p, false) / 16, 0, 0);
            pose.mulPose(EsgrimaAnimation.inside(frame, "right_item", "right_arm"));
            draw(pose, buffers, light, p, stack, true, false, fit.grip(), 0);
            pose.popPose();
        }
        if (!place.worn) return;
        pose.pushPose();
        if (place.held) {
            m.leftArm.translateAndRotate(pose);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.translate(SwordModel.slimHandOffset(p, true) / 16, 0, 0);
            pose.mulPose(EsgrimaAnimation.inside(frame, "left_item", "left_arm"));
            draw(pose, buffers, light, p, stack, !place.drawn, true, fit.mouth(), -1f / 16);
        } else {
            m.body.translateAndRotate(pose);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.translate(0, -12 / 16f, 0);
            pose.mulPose(EsgrimaAnimation.inside(frame, "waist", "torso"));
            draw(pose, buffers, light, p, stack, !place.drawn, true, fit.mouth(), 0);
        }
        pose.popPose();
    }

    /** Called with the arm of the eyes on the stack. */
    static void hand(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, boolean right, float partial) {
        if (s.swords().size() != 1) return;
        ItemStack stack = s.swords().getFirst();
        var place = place(p, s, p.level().getGameTime() + (double) partial);
        var fit = ScabbardModel.of(stack);
        pose.pushPose();
        pose.translate(SwordModel.slimHandOffset(p, !right) / 16, 0, 0);
        if (right && place.drawn) {
            pose.mulPose(EsgrimaAnimation.inside(frame, "right_item", "right_arm"));
            draw(pose, buffers, light, p, stack, true, false, fit.grip(), 0);
        }
        if (!right && place.seen) {
            pose.mulPose(EsgrimaAnimation.inside(frame, "left_item", "left_arm"));
            draw(pose, buffers, light, p, stack, !place.drawn, true, fit.mouth(), -1f / 16);
        }
        pose.popPose();
    }

    /** The sheath away from its owner. The point is where its tip is and the way is where the tip goes. */
    static void away(PoseStack pose, MultiBufferSource buffers, ItemStack stack, Vec3 at, Vec3 way, double deep, double roll) {
        var fit = ScabbardModel.of(stack);
        float size = size(stack);
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        var turn = new Quaternionf().rotationTo(new Vector3f(0, 0, -1), new Vector3f((float) way.x, (float) way.y, (float) way.z));
        pose.mulPose(turn);
        pose.mulPose(Axis.ZP.rotation((float) roll));
        int light = LevelRenderer.getLightColor(MC.level, BlockPos.containing(at.x, at.y + .4, at.z));
        // The mouth lies one length of the blade behind the tip.
        draw(pose, buffers, light, null, stack, false, true, fit.mouth(), (float) (deep - fit.length() * size));
        pose.popPose();
    }
}
