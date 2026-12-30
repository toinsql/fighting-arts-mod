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

    /** How far the mouth of a held sheath stands out of the fist, as in tools/art/esgrima_anim.py. */
    private static final float MOUTH = 2.6f / 16;

    private EsgrimaModel() {}

    /** @param drawn the blade is out, @param held how much the sheath is in the other hand, @param seen and the eyes meet it, @param led how much the sheath leads the blade, @param worn the sheath is with the fighter */
    private record Place(boolean drawn, double held, boolean seen, double led, boolean worn) {}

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
        return placement(clip,t,drawn,worn);
    }

    private static Place placement(String clip, double t, boolean drawn, boolean worn) {
        var time = clip == null ? null : Esgrima.timing(clip);
        if (time == null) return new Place(drawn, 0, false, 0, worn);
        if (time.sheath() >= 0) drawn = t < time.sheath() || time.draw() >= 0 && t >= time.draw();
        else if (time.draw() >= 0) drawn = t >= time.draw();
        // Without its sheath the blade has nowhere to go.
        if (!worn) drawn = true;
        return new Place(drawn, worn ? time.held(t) : 0, worn && time.seen(t), worn ? time.led(t) : 0, worn);
    }

    static float size(ItemStack stack) {
        // Long blades of other mods are bigger in the hand. The usual scale of a sword there is .85.
        var scale = MC.getItemRenderer().getModel(stack, MC.level, null, 0).getTransforms().getTransform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale;
        return SwordModel.ITEM_SCALE * Mth.clamp(scale.x() / .85f, 1, 1.65f);
    }

    /** Draws sword and sheath in the frame of a bone whose blade runs along -z. */
    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, net.minecraft.world.entity.LivingEntity p, ItemStack stack, boolean sword, boolean sheath, Vector3f origin, float ahead) {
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

    /** From one place to another, the turn along the shortest way. */
    private static Matrix4f between(Matrix4f a, Matrix4f b, double k) {
        if (k <= .001) return a;
        if (k >= .999) return b;
        var at = a.getTranslation(new Vector3f()).lerp(b.getTranslation(new Vector3f()), (float) k);
        var turn = a.getNormalizedRotation(new Quaternionf()).slerp(b.getNormalizedRotation(new Quaternionf()), (float) k);
        return new Matrix4f().translation(at).rotate(turn);
    }

    /**
     * Lays the blade on the line of the sheath and keeps only how far the hand has pulled it out. So the tip meets the
     * mouth and the steel goes in, whatever the length of the sword and wherever the arm of the pose ends.
     */
    private static Matrix4f lead(Matrix4f hand, Matrix4f mouth, ItemStack stack, double led) {
        if (led <= .001) return hand;
        var fit = ScabbardModel.of(stack);
        // The grip seen from the mouth of a shut sheath.
        var grip = fit.toBone(fit.mouth()).transformPosition(new Vector3f(fit.grip())).mul(size(stack));
        var held = new Matrix4f(mouth).invert().transformPosition(hand.getTranslation(new Vector3f()));
        float out = Math.max(0, held.z - grip.z);
        return between(hand, new Matrix4f(mouth).translate(grip.x, grip.y, grip.z + out), led);
    }

    private static Matrix4f bone(PlayerModel<?> m, AbstractClientPlayer p, Pose frame, boolean left) {
        var pose = new PoseStack();
        (left ? m.leftArm : m.rightArm).translateAndRotate(pose);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.translate(SwordModel.slimHandOffset(p, left) / 16, 0, 0);
        return new Matrix4f(pose.last().pose()).mul(EsgrimaAnimation.inside(frame, left ? "left_item" : "right_item", left ? "left_arm" : "right_arm"));
    }

    private static void part(PoseStack pose, MultiBufferSource buffers, int light, net.minecraft.world.entity.LivingEntity p, ItemStack stack, Matrix4f at, boolean sword, boolean sheath) {
        pose.pushPose();
        pose.mulPose(at);
        draw(pose, buffers, light, p, stack, sword, sheath, sheath ? ScabbardModel.of(stack).mouth() : ScabbardModel.of(stack).grip(), 0);
        pose.popPose();
    }

    static void mob(PoseStack pose, MultiBufferSource buffers, int light, net.minecraft.world.entity.LivingEntity actor,
                    net.minecraft.client.model.geom.ModelPart[] parts, Pose frame, ItemStack stack, fightingarts.MobFrame f, double now) {
        String clip = now < f.end() ? MobPresentation.clip(f,now>=f.contact()) : null;
        var place = placement(clip,(now-f.start())/20,true,f.left()==null);
        var hip = new PoseStack();
        parts[0].translateAndRotate(hip);
        hip.mulPose(Axis.ZP.rotationDegrees(180));
        hip.translate(0,-12/16f,0);
        var sheath = new Matrix4f(hip.last().pose()).mul(EsgrimaAnimation.inside(frame,"waist","torso"));
        if (place.worn) {
            if (place.held > 0) {
                var off = new PoseStack();
                parts[3].translateAndRotate(off);
                off.mulPose(Axis.ZP.rotationDegrees(180));
                var left = new Matrix4f(off.last().pose()).mul(EsgrimaAnimation.inside(frame,"left_item","left_arm"));
                sheath = between(sheath,left.translate(0,0,MOUTH),place.held);
            }
            part(pose,buffers,light,actor,stack,sheath,!place.drawn,true);
        }
        if (!place.drawn) return;
        var grip = new PoseStack();
        parts[2].translateAndRotate(grip);
        grip.mulPose(Axis.ZP.rotationDegrees(180));
        var hand = new Matrix4f(grip.last().pose()).mul(EsgrimaAnimation.inside(frame,"right_item","right_arm"));
        part(pose,buffers,light,actor,stack,place.worn ? lead(hand,sheath,stack,place.led) : hand,true,false);
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.swords().size() != 1) return;
        ItemStack stack = s.swords().getFirst();
        var place = place(p, s, p.level().getGameTime() + (double) partial);
        Pose frame = s.phase().equals("OFF") ? EsgrimaAnimation.rest() : EsgrimaAnimation.drawn(p);
        if (frame == null) return;
        Matrix4f mouth = null;
        if (place.worn) {
            var hip = new PoseStack();
            m.body.translateAndRotate(hip);
            hip.mulPose(Axis.ZP.rotationDegrees(180));
            hip.translate(0, -12 / 16f, 0);
            mouth = new Matrix4f(hip.last().pose()).mul(EsgrimaAnimation.inside(frame, "waist", "torso"));
            if (place.held > 0) mouth = between(mouth, bone(m, p, frame, true).translate(0, 0, MOUTH), place.held);
            part(pose, buffers, light, p, stack, mouth, !place.drawn, true);
        }
        if (!place.drawn) return;
        var hand = bone(m, p, frame, false);
        part(pose, buffers, light, p, stack, mouth == null ? hand : lead(hand, mouth, stack, place.led), true, false);
    }

    /** Blade and sheath before the eyes. The matrices say where the arms are. */
    static void hands(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, Matrix4f right, Matrix4f left, float partial) {
        if (s.swords().size() != 1) return;
        ItemStack stack = s.swords().getFirst();
        var place = place(p, s, p.level().getGameTime() + (double) partial);
        Matrix4f mouth = null;
        if (place.seen && left != null) {
            mouth = left.translate(SwordModel.slimHandOffset(p, true) / 16, 0, 0).mul(EsgrimaAnimation.inside(frame, "left_item", "left_arm")).translate(0, 0, MOUTH);
            part(pose, buffers, light, p, stack, mouth, !place.drawn, true);
        }
        if (!place.drawn) return;
        var hand = right.translate(SwordModel.slimHandOffset(p, false) / 16, 0, 0).mul(EsgrimaAnimation.inside(frame, "right_item", "right_arm"));
        part(pose, buffers, light, p, stack, mouth == null ? hand : lead(hand, mouth, stack, place.led), true, false);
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
