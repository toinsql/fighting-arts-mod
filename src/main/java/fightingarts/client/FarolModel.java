package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.Farol;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Desenha a arma na mao, ou guardada no corpo, com ou sem bainha. O lugar de guardar vem de pendurar(...) no arquivo de poses. */
final class FarolModel {
    private static final Minecraft MC = Minecraft.getInstance();

    /** true: a arma tem bainha, que fica na cintura e recebe a lamina. Serve para espadas. O mesmo valor tem que estar em BAINHA no arquivo de poses. */
    static final boolean SHEATH = false;
    /** Ajuste de arte • tamanho da arma na mao (1 = espada do jogo). */
    private static final float BIG = 1.0f;
    /** Ajuste de arte • onde a mao segura. 0 = no cabo medido no desenho, .2 = um pouco mais perto da ponta, -.1 = mais perto do pomo. */
    private static final float GRIP = 0;

    /** Quanto a boca da bainha sai do punho que a segura, igual a MOUTH em tools/art/esgrima_anim.py. */
    private static final float MOUTH = 2.6f / 16;

    private FarolModel() {}

    /** @param drawn a arma esta na mao, @param held quanto a bainha esta na outra mao, @param seen aparece em primeira pessoa, @param led quanto a bainha guia a lamina, @param worn existe bainha */
    private record Place(boolean drawn, double held, boolean seen, double led, boolean worn) {}

    private static Place place(AbstractClientPlayer p, StyleState s, double now) {
        boolean worn = SHEATH;
        String clip = EnxadaAnimationTiming.transition(s.phase(), s.mode());
        double t = (now - s.phaseStart()) / 20;
        boolean drawn = !s.phase().equals("OFF");
        if (s.phase().equals("ACTIVE")) {
            var move = FarolAnimation.current(p, now);
            clip = move == null ? null : move.clip();
            if (move != null) t = (now - move.start()) / 20;
        }
        var time = clip == null ? null : Farol.timing(clip);
        if (time == null) return new Place(drawn, 0, false, 0, worn);
        if (time.sheath() >= 0) drawn = t < time.sheath() || time.draw() >= 0 && t >= time.draw();
        else if (time.draw() >= 0) drawn = t >= time.draw();
        return new Place(drawn, worn ? time.held(t) : 0, worn && time.seen(t), worn ? time.led(t) : 0, worn);
    }

    static float size(ItemStack stack) {
        // Laminas compridas de outros mods sao maiores na mao. O normal de uma espada ali e .85.
        var scale = MC.getItemRenderer().getModel(stack, MC.level, null, 0).getTransforms().getTransform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).scale;
        return BIG * SwordModel.ITEM_SCALE * Mth.clamp(scale.x() / .85f, 1, 1.65f);
    }

    /** Desenha arma e bainha no espaco de um osso, com a ponta para -z. */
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
        return new Matrix4f(pose.last().pose()).mul(FarolAnimation.inside(frame, left ? "left_item" : "right_item", left ? "left_arm" : "right_arm"));
    }

    private static Vector3f grip(ItemStack stack) {
        var fit = ScabbardModel.of(stack);
        return new Vector3f(fit.axis()).mul(GRIP).add(fit.grip());
    }

    private static void part(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, ItemStack stack, Matrix4f at, boolean sword, boolean sheath) {
        pose.pushPose();
        pose.mulPose(at);
        draw(pose, buffers, light, p, stack, sword, sheath, sheath ? ScabbardModel.of(stack).mouth() : grip(stack), 0);
        pose.popPose();
    }

    private static void secondary(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, ItemStack stack, Matrix4f hand) {
        pose.pushPose();
        pose.mulPose(hand);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        MC.getItemRenderer().renderStatic(p, stack, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, true, pose,
                buffers, p.level(), light, OverlayTexture.NO_OVERLAY, p.getId());
        pose.popPose();
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.swords().size() != 2) return;
        ItemStack stack = s.swords().getFirst();
        var place = place(p, s, p.level().getGameTime() + (double) partial);
        Pose frame = s.phase().equals("OFF") ? FarolAnimation.rest() : FarolAnimation.drawn(p);
        if (frame == null) return;
        Matrix4f mouth = null;
        if (place.worn || !place.drawn) {
            var hip = new PoseStack();
            m.body.translateAndRotate(hip);
            hip.mulPose(Axis.ZP.rotationDegrees(180));
            hip.translate(0, -12 / 16f, 0);
            mouth = new Matrix4f(hip.last().pose()).mul(FarolAnimation.inside(frame, "waist", "torso"));
            if (place.held > 0) mouth = between(mouth, bone(m, p, frame, true).translate(0, 0, MOUTH), place.held);
            part(pose, buffers, light, p, stack, mouth, !place.drawn, place.worn);
        }
        if (!place.drawn) return;
        var consumable = ConsumableClient.frame(p, partial);
        if (consumable == null || consumable.draw() <= .4f)
            secondary(pose, buffers, light, p, s.swords().get(1), bone(m, p, frame, true));
        var hand = bone(m, p, frame, false);
        part(pose, buffers, light, p, stack, mouth == null || !place.worn ? hand : lead(hand, mouth, stack, place.led), true, false);
    }

    /** Arma e bainha em primeira pessoa. As matrizes dizem onde estao os bracos. */
    static void hands(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, Matrix4f right, Matrix4f left, float partial) {
        if (s.swords().size() != 2) return;
        ItemStack stack = s.swords().getFirst();
        var place = place(p, s, p.level().getGameTime() + (double) partial);
        Matrix4f mouth = null;
        if (place.seen && left != null) {
            mouth = left.translate(SwordModel.slimHandOffset(p, true) / 16, 0, 0).mul(FarolAnimation.inside(frame, "left_item", "left_arm")).translate(0, 0, MOUTH);
            part(pose, buffers, light, p, stack, mouth, !place.drawn, true);
        }
        if (!place.drawn) return;
        if (left != null) secondary(pose, buffers, light, p, s.swords().get(1), new Matrix4f(left).mul(FarolAnimation.inside(frame, "left_item", "left_arm")));
        var hand = right.translate(SwordModel.slimHandOffset(p, false) / 16, 0, 0).mul(FarolAnimation.inside(frame, "right_item", "right_arm"));
        part(pose, buffers, light, p, stack, mouth == null || !place.worn ? hand : lead(hand, mouth, stack, place.led), true, false);
    }
}
