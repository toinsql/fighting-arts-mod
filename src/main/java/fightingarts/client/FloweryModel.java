package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Pose;
import fightingarts.client.fx.Pen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Os brinquedos que aparecem na mao so durante o golpe, e o contorno de papel colorido de quem despertou. A mao e vazia no resto do tempo. */
final class FloweryModel {
    private FloweryModel() {}

    /**
     * Um brinquedo de papelao. Tempos em segundos do clipe: aparece em in, bate em hit, some em out.
     * @param high altura em blocos @param grip onde a mao segura, de 0 (pe) a 1 @param roll giro em volta do cabo, em graus
     */
    private record Toy(Paper art, double in, double hit, double out, float high, float grip, float roll) {
        static Toy of(String clip) {
            return switch (clip == null ? "" : clip) {
                case "hit1" -> new Toy(Paper.HAMMER, .0, .15, .42, 1.55f, .12f, 90);
                case "hit2" -> new Toy(Paper.BLADE, .0, .15, .46, 1.95f, .10f, 90);
                case "skill6" -> new Toy(Paper.SIGN_0, .10, .35, .62, .95f, .04f, 0);
                default -> null;
            };
        }
    }

    /** Desenha no espaco da mao: -z e para onde a ponta aponta. */
    private static void draw(PoseStack pose, MultiBufferSource buffers, Toy toy, double t, Matrix4f hand, float size, int light, boolean seen) {
        if (t < toy.in || t > toy.out + .12) return;
        double grow = PaperStage.pop((t - toy.in) / .09), fold = 1 - Pen.ease((t - toy.out) / .10);
        // Estica na corrida e espreme na batida.
        double hit = 1 - Math.min(1, Math.abs(t - toy.hit - .03) / .06), fly = Math.max(0, 1 - Math.abs(t - toy.hit + .05) / .05), high = toy.high * size * grow * (1 + .16 * fly - .24 * hit), wide = toy.high * toy.art.ratio() * size * grow * fold * (1 - .08 * fly + .20 * hit);
        if (high < .02 || wide < .01) return;
        pose.pushPose();
        pose.mulPose(hand);
        pose.mulPose(Axis.ZP.rotationDegrees(seen ? 0 : toy.roll));
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.translate(0, -toy.grip * high, 0);
        PaperStage.toy(pose, buffers, toy.art, (float) wide, (float) high, .075f * size, light);
        pose.popPose();
    }


    private static Matrix4f bone(PlayerModel<?> m, AbstractClientPlayer p, Pose frame, boolean left) {
        var pose = new PoseStack();
        (left ? m.leftArm : m.rightArm).translateAndRotate(pose);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.translate(SwordModel.slimHandOffset(p, left) / 16, 0, 0);
        return new Matrix4f(pose.last().pose()).mul(FloweryAnimation.inside(frame, left ? "left_item" : "right_item", left ? "left_arm" : "right_arm"));
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (!s.phase().equals("ACTIVE")) return;
        double now = p.level().getGameTime() + (double) partial;
        if (s.mode() == StyleMode.AWAKENED) outline(pose, buffers, p, m, now);
        var move = FloweryAnimation.current(p, now);
        var toy = move == null ? null : Toy.of(move.clip());
        Pose frame = FloweryAnimation.drawn(p);
        if (toy != null && frame != null) draw(pose, buffers, toy, (now - move.start()) / 20, bone(m, p, frame, false), 1, light, false);
    }

    static void hands(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, Matrix4f right, Matrix4f left, float partial) {
        if (!s.phase().equals("ACTIVE")) return;
        double now = p.level().getGameTime() + (double) partial;
        var move = FloweryAnimation.current(p, now);
        var toy = move == null ? null : Toy.of(move.clip());
        if (toy == null) return;
        draw(pose, buffers, toy, (now - move.start()) / 20, new Matrix4f(right).translate(SwordModel.slimHandOffset(p, false) / 16, 0, 0).mul(FloweryAnimation.inside(frame, "right_item", "right_arm")), toy.art == Paper.SIGN_0 ? .5f : .72f, light, true);
    }

    static void mob(PoseStack pose, MultiBufferSource buffers, int light, ModelPart[] parts, Pose frame, fightingarts.MobFrame f, double now) {
        var toy = now < f.end() ? Toy.of(MobPresentation.clip(f, now >= f.contact())) : null;
        if (toy == null) return;
        var at = new PoseStack();
        parts[2].translateAndRotate(at);
        at.mulPose(Axis.ZP.rotationDegrees(180));
        draw(pose, buffers, toy, (now - f.start()) / 20, new Matrix4f(at.last().pose()).mul(FloweryAnimation.inside(frame, "right_item", "right_arm")), 1, light, false);
    }

    /** O mesmo brinquedo na mao do duble, que e so ossos. */
    static void toy(PoseStack pose, MultiBufferSource buffers, String clip, double t, Pose frame, int light) {
        var toy = Toy.of(clip);
        if (toy == null) return;
        var hand = new Matrix4f(PaperFigure.bones(frame, FloweryAnimation.RIG).get("right_item"));
        float k = .9375f / 16;
        hand.setTranslation(hand.m30() * k, hand.m31() * k, hand.m32() * k * .3f);
        draw(pose, buffers, toy, t, hand, 1, light, false);
    }

    // ---------------------------------------------------------------- contorno do desperto
    private static final float[][] HULL = {{-4, -8, -4, 4, 0, 4}, {-4, 0, -2, 4, 12, 2}, {-3, -2, -2, 1, 10, 2}, {-1, -2, -2, 3, 10, 2}, {-2, 0, -2, 2, 12, 2}, {-2, 0, -2, 2, 12, 2}};
    private static final int[][] FACES = {{1, 0, 3, 2}, {4, 5, 6, 7}, {0, 4, 7, 3}, {5, 1, 2, 6}, {3, 7, 6, 2}, {0, 1, 5, 4}};
    private static final float[][] NORMALS = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

    /** So as faces de tras de um corpo um pouco maior: sobra uma borda fina, que troca entre as cores dos outros estilos. */
    private static void outline(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer p, PlayerModel<?> m, double now) {
        var cast = PaperCast.troupe(p.getId());
        double turn = now / 14;
        int i = (int) Math.floor(turn), a = cast.get(Math.floorMod(i, cast.size())).color(), b = cast.get(Math.floorMod(i + 1, cast.size())).color();
        int color = PaperStage.mix(a, b, Pen.ease((turn - i - .6) / .4));
        var out = buffers.getBuffer(PaperStage.type());
        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        float more = .95f, u = (Paper.WHITE.x + 4) / Paper.WIDTH, v = (Paper.WHITE.y + 4) / Paper.HEIGHT;
        for (int k = 0; k < parts.length; k++) {
            pose.pushPose();
            parts[k].translateAndRotate(pose);
            var last = pose.last();
            float[] h = HULL[k];
            float x0 = (h[0] - more) / 16, y0 = (h[1] - more) / 16, z0 = (h[2] - more) / 16, x1 = (h[3] + more) / 16, y1 = (h[4] + more) / 16, z1 = (h[5] + more) / 16;
            float[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
            for (int f = 0; f < 6; f++) {
                var n = last.pose().transformDirection(new Vector3f(NORMALS[f]));
                var at = last.pose().transformPosition(new Vector3f(c[FACES[f][0]]));
                // A camera esta no zero deste espaco.
                if (n.dot(at) <= 0) continue;
                for (int q : FACES[f]) out.addVertex(last, c[q][0], c[q][1], c[q][2]).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
            }
            pose.popPose();
        }
    }
}
