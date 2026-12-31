package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Saque;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Desenha a arma na mao, ou guardada no corpo, com ou sem bainha. O lugar de guardar vem de pendurar(...) no arquivo de poses. */
final class SaqueModel {
    private static final Minecraft MC = Minecraft.getInstance();

    /** Quanto a boca da bainha sai do punho que a segura, igual a MOUTH em tools/art/saque_poses.py. */
    private static final float MOUTH = 2.6f / 16;

    private SaqueModel() {}

    /** @param drawn a arma esta na mao, @param held quanto a bainha esta na outra mao, @param seen aparece em primeira pessoa, @param led quanto a bainha guia a lamina */
    private record Place(boolean drawn, double held, boolean seen, double led) {}

    private static Place place(AbstractClientPlayer p, StyleState s, float partial) {
        double now = p.level().getGameTime() + (double) partial, t = (now - s.phaseStart()) / 20;
        if (s.phase().equals("OFF")) return new Place(false, 0, false, 0);
        String clip = EnxadaAnimationTiming.transition(s.phase(), s.mode());
        if (s.phase().equals("ACTIVE")) {
            var move = SaqueAnimation.current(p, now);
            clip = move == null ? null : move.clip();
            if (move != null) t = (now - move.start()) / 20;
        }
        var place = placement(clip, t);
        // Comendo, a mao esquerda solta a bainha.
        var use = ConsumableClient.frame(p, partial);
        return use == null ? place : new Place(place.drawn, place.held * (1 - use.draw()), place.seen && use.draw() < .4f, place.led);
    }

    /** Sem golpe nenhum a espada esta na bainha, e a bainha na mao esquerda. */
    private static Place placement(String clip, double t) {
        var time = clip == null ? null : Saque.timing(clip);
        return time == null ? new Place(false, 1, true, 0) : new Place(time.drawn(t), time.held(t), time.seen(t), time.led(t));
    }

    static float size(ItemStack stack) {
        // Laminas compridas de outros mods sao maiores na mao. O normal de uma espada ali e .85.
        var scale = MC.getItemRenderer().getModel(stack, MC.level, null, 0).getTransforms().getTransform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale;
        return SwordModel.ITEM_SCALE * Mth.clamp(scale.x() / .85f, 1, 1.65f);
    }

    /** Desenha arma e bainha no espaco de um osso, com a ponta para -z. */
    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity p, ItemStack stack, boolean sword, boolean sheath, Vector3f origin) {
        var fit = ScabbardModel.of(stack);
        float size = size(stack);
        pose.pushPose();
        pose.scale(size, size, size);
        pose.mulPose(fit.toBone(origin));
        if (sheath) ScabbardModel.renderLacquered(pose, buffers, light, stack);
        if (sword) MC.getItemRenderer().renderStatic(p, stack, ItemDisplayContext.NONE, false, pose, buffers, p == null ? MC.level : p.level(), light,
                OverlayTexture.NO_OVERLAY, p == null ? 0 : p.getId());
        pose.popPose();
    }

    /** De um lugar para outro, girando pelo caminho mais curto. */
    private static Matrix4f between(Matrix4f a, Matrix4f b, double k) {
        if (k <= .001) return a;
        if (k >= .999) return b;
        var at = a.getTranslation(new Vector3f()).lerp(b.getTranslation(new Vector3f()), (float) k);
        var turn = a.getNormalizedRotation(new Quaternionf()).slerp(b.getNormalizedRotation(new Quaternionf()), (float) k);
        return new Matrix4f().translation(at).rotate(turn);
    }

    /** Poe a lamina na linha da bainha e so aproveita da mao quanto ela ja saiu. Assim a ponta entra em qualquer espada. */
    private static Matrix4f lead(Matrix4f hand, Matrix4f mouth, ItemStack stack, double led) {
        if (led <= .001) return hand;
        var fit = ScabbardModel.of(stack);
        // O cabo visto da boca da bainha fechada.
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
        return new Matrix4f(pose.last().pose()).mul(SaqueAnimation.inside(frame, left ? "left_item" : "right_item", left ? "left_arm" : "right_arm"));
    }

    private static void part(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity p, ItemStack stack, Matrix4f at, boolean sword, boolean sheath) {
        pose.pushPose();
        pose.mulPose(at);
        draw(pose, buffers, light, p, stack, sword, sheath, sheath ? ScabbardModel.of(stack).mouth() : ScabbardModel.of(stack).grip());
        pose.popPose();
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.swords().size() != 1) return;
        ItemStack stack = s.swords().getFirst();
        var place = place(p, s, partial);
        Pose frame = s.phase().equals("OFF") ? SaqueAnimation.rest() : SaqueAnimation.drawn(p);
        if (frame == null) return;
        var hip = new PoseStack();
        m.body.translateAndRotate(hip);
        hip.mulPose(Axis.ZP.rotationDegrees(180));
        hip.translate(0, -12 / 16f, 0);
        var mouth = new Matrix4f(hip.last().pose()).mul(SaqueAnimation.inside(frame, "waist", "torso"));
        if (place.held > 0) mouth = between(mouth, bone(m, p, frame, true).translate(0, 0, MOUTH), place.held);
        part(pose, buffers, light, p, stack, mouth, !place.drawn, true);
        if (place.drawn) part(pose, buffers, light, p, stack, lead(bone(m, p, frame, false), mouth, stack, place.led), true, false);
    }

    /** Arma e bainha em primeira pessoa. As matrizes dizem onde estao os bracos. */
    static void hands(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, Matrix4f right, Matrix4f left, float partial) {
        if (s.swords().size() != 1) return;
        ItemStack stack = s.swords().getFirst();
        var place = place(p, s, partial);
        Matrix4f mouth = null;
        if (place.seen && left != null) {
            mouth = left.translate(SwordModel.slimHandOffset(p, true) / 16, 0, 0).mul(SaqueAnimation.inside(frame, "left_item", "left_arm")).translate(0, 0, MOUTH);
            part(pose, buffers, light, p, stack, mouth, !place.drawn, true);
        }
        if (!place.drawn) return;
        var hand = right.translate(SwordModel.slimHandOffset(p, false) / 16, 0, 0).mul(SaqueAnimation.inside(frame, "right_item", "right_arm"));
        part(pose, buffers, light, p, stack, mouth == null ? hand : lead(hand, mouth, stack, place.led), true, false);
    }

    /** O mesmo para uma criatura. parts: corpo, cabeca, braco direito e braco esquerdo. */
    static void mob(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity actor, net.minecraft.client.model.geom.ModelPart[] parts,
                    Pose frame, ItemStack stack, fightingarts.MobFrame f, double now) {
        boolean hit = now >= f.contact();
        double age = (now - f.start()) / 20;
        double t = switch (f.action()) {
            case "iai" -> Math.max(0, age - .1);
            case "boca" -> Math.max(0, age - (12 - Saque.FANGS_AT) / 20.0);
            case "corte_rubro" -> hit ? (now - f.contact() + Saque.CUT_AT) / 20 : 0;
            default -> age;
        };
        var place = placement(now < f.end() ? MobPresentation.clip(f, hit) : null, t);
        var hip = new PoseStack();
        parts[0].translateAndRotate(hip);
        hip.mulPose(Axis.ZP.rotationDegrees(180));
        hip.translate(0, -12 / 16f, 0);
        var mouth = new Matrix4f(hip.last().pose()).mul(SaqueAnimation.inside(frame, "waist", "torso"));
        if (place.held > 0) mouth = between(mouth, mobHand(parts[3], frame, true).translate(0, 0, MOUTH), place.held);
        part(pose, buffers, light, actor, stack, mouth, !place.drawn, true);
        if (place.drawn) part(pose, buffers, light, actor, stack, lead(mobHand(parts[2], frame, false), mouth, stack, place.led), true, false);
    }

    private static Matrix4f mobHand(net.minecraft.client.model.geom.ModelPart arm, Pose frame, boolean left) {
        var at = new PoseStack();
        arm.translateAndRotate(at);
        at.mulPose(Axis.ZP.rotationDegrees(180));
        return new Matrix4f(at.last().pose()).mul(SaqueAnimation.inside(frame, left ? "left_item" : "right_item", left ? "left_arm" : "right_arm"));
    }
}
