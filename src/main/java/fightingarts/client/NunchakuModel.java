package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.FightingArts;
import fightingarts.Nunchaku;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Clip;
import fightingarts.client.AnimationRenderer.Pose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * O nunchaku em 3D. O bastao da mao segue o osso right_item. O bastao solto tem a propria direcao, escrita quadro a quadro
 * em tools/art/nunchaku_poses.py (osso flail_item), e a corrente se curva entre os dois. O rastro nao e inventado: ele sai
 * das poses de instantes atras, por isso acompanha qualquer giro em primeira e em terceira pessoa.
 */
final class NunchakuModel {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/entity/nunchaku.png");
    private static final RenderType LAYER = RenderType.entityCutoutNoCull(SKIN), GLOW = RenderType.entityTranslucentEmissive(SKIN);
    /** Unidades do modelo (16 por bloco): quanto o bastao sobra atras da mao, quanto vai a frente, a corrente e o bastao solto. Iguais a tools/art/nunchaku_ver.py. */
    private static final float BACK = 2.6f, FRONT = 7.2f, CHAIN = 3.2f, STICK = 9.6f, THICK = .86f;
    private static final int SIDES = 8, TRAIL = 15;
    /** Distancia no tempo entre duas amostras do rastro, em segundos. */
    private static final double STEP = .0105;
    private static final int SOUL = 0x81e9cb, PEARL = 0xdfe4ff;

    private NunchakuModel() {}

    /** A arma esta na mao, ou guardada na cintura. */
    private static boolean drawn(AbstractClientPlayer p, StyleState s, double now) {
        String clip = EnxadaAnimationTiming.transition(s.phase(), s.mode());
        boolean drawn = !s.phase().equals("OFF");
        if (s.phase().equals("ACTIVE") || clip == null) return drawn;
        var time = Nunchaku.timing(clip);
        double t = (now - s.phaseStart()) / 20;
        if (time == null) return drawn;
        return time.sheath() >= 0 ? t < time.sheath() : time.draw() < 0 || t >= time.draw();
    }

    // ---------------------------------------------------------------- malha
    private static void v(VertexConsumer out, PoseStack.Pose at, Vector3f p, float u, float w, int color, int light, Vector3f n) {
        out.addVertex(at, p.x / 16, p.y / 16, p.z / 16).setColor(color).setUv(u / 64, w / 32).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, n.x, n.y, n.z);
    }

    /** Um bastao de oito lados de a ate b. A ponta b e a da corrente e leva o anel de metal. */
    private static void stick(VertexConsumer out, PoseStack.Pose at, Vector3f a, Vector3f b, float thick, int color, int light) {
        Vector3f d = new Vector3f(b).sub(a).normalize(), x = across(d), y = new Vector3f(d).cross(x);
        Vector3f[][] ring = new Vector3f[2][SIDES];
        Vector3f[] normal = new Vector3f[SIDES];
        for (int i = 0; i < SIDES; i++) {
            double w = (i + .5) * Math.TAU / SIDES;
            Vector3f n = new Vector3f(x).mul((float) Math.cos(w)).add(new Vector3f(y).mul((float) Math.sin(w)));
            ring[0][i] = new Vector3f(n).mul(thick * 1.10f).add(a);
            ring[1][i] = new Vector3f(n).mul(thick * .84f).add(b);
            normal[i] = n;
        }
        for (int i = 0; i < SIDES; i++) {
            int j = (i + 1) % SIDES;
            Vector3f n = new Vector3f(normal[i]).add(normal[j]).normalize();
            v(out, at, ring[0][i], 0, i, color, light, n);
            v(out, at, ring[1][i], 64, i, color, light, n);
            v(out, at, ring[1][j], 64, i + 1, color, light, n);
            v(out, at, ring[0][j], 0, i + 1, color, light, n);
        }
        for (int e = 0; e < 2; e++) for (int i = 0; i < SIDES / 2 - 1; i++) {
            Vector3f n = new Vector3f(d).mul(e == 0 ? -1 : 1);
            int[] four = {0, i * 2 + 1, i * 2 + 2, Math.min(SIDES - 1, i * 2 + 3)};
            for (int k : four) {
                double w = (k + .5) * Math.TAU / SIDES;
                v(out, at, ring[e][k], (e == 0 ? 3.9f : 11) + 3.4f * (float) Math.cos(w), 12 + 3.4f * (float) Math.sin(w), color, light, n);
            }
        }
    }

    private static Vector3f across(Vector3f d) {
        Vector3f s = new Vector3f(d).cross(0, 1, 0);
        return s.lengthSquared() < 1e-4 ? new Vector3f(1, 0, 0) : s.normalize();
    }

    private static void box(VertexConsumer out, PoseStack.Pose at, Vector3f o, Vector3f x, Vector3f y, Vector3f z, int color, int light) {
        Vector3f[] axis = {x, y, z};
        for (int a = 0; a < 3; a++) for (int s = -1; s <= 1; s += 2) {
            Vector3f n = new Vector3f(axis[a]).mul(s), u = axis[(a + 1) % 3], w = axis[(a + 2) % 3], unit = new Vector3f(n).normalize();
            float tx = 16 + 8 * a;
            v(out, at, new Vector3f(o).add(n).sub(u).sub(w), tx, 9, color, light, unit);
            v(out, at, new Vector3f(o).add(n).add(u).sub(w), tx + 5, 9, color, light, unit);
            v(out, at, new Vector3f(o).add(n).add(u).add(w), tx + 5, 14, color, light, unit);
            v(out, at, new Vector3f(o).add(n).sub(u).add(w), tx, 14, color, light, unit);
        }
    }

    /** Quatro elos de verdade, um atravessado no outro, numa curva que sai no rumo de um bastao e chega no rumo do outro. */
    private static void chain(VertexConsumer out, PoseStack.Pose at, Vector3f a, Vector3f leave, Vector3f b, Vector3f arrive, int color, int light) {
        Vector3f c1 = new Vector3f(leave).mul(CHAIN * .42f).add(a), c2 = new Vector3f(arrive).mul(-CHAIN * .42f).add(b);
        Vector3f last = curve(a, c1, c2, b, 0);
        for (int i = 0; i < 4; i++) {
            Vector3f next = curve(a, c1, c2, b, (i + 1) / 4f), d = new Vector3f(next).sub(last);
            float half = d.length() * .5f + .16f;
            if (d.lengthSquared() < 1e-6) d.set(0, 0, -1);
            d.normalize();
            Vector3f x = across(d), y = new Vector3f(d).cross(x), o = new Vector3f(last).add(next).mul(.5f);
            if (i % 2 == 1) { var t = x; x = y; y = t; }
            float wide = .46f, bar = .15f;
            for (int s = -1; s <= 1; s += 2) {
                box(out, at, new Vector3f(x).mul(s * wide).add(o), new Vector3f(x).mul(bar), new Vector3f(y).mul(bar), new Vector3f(d).mul(half), color, light);
                box(out, at, new Vector3f(d).mul(s * (half - bar)).add(o), new Vector3f(x).mul(wide), new Vector3f(y).mul(bar), new Vector3f(d).mul(bar), color, light);
            }
            last = next;
        }
    }

    private static Vector3f curve(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float t) {
        float u = 1 - t;
        return new Vector3f(a).mul(u * u * u).add(new Vector3f(b).mul(3 * u * u * t)).add(new Vector3f(c).mul(3 * u * t * t)).add(new Vector3f(d).mul(t * t * t));
    }

    /** Onde o bastao solto comeca, na ponta da corrente. */
    private static Vector3f root(Vector3f free) { return new Vector3f(free).mul(CHAIN * .86f).add(0, 0, -FRONT - CHAIN * .14f); }

    /**
     * A arma inteira no espaco do osso da mao.
     * @param free para onde o bastao solto aponta, nesse espaco @param soul quanto a arma brilha de alma, de 0 a 1
     */
    private static void weapon(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, Matrix4f hand, Vector3f free, float soul) {
        pose.pushPose();
        pose.mulPose(hand);
        var at = pose.last();
        Vector3f tip = new Vector3f(0, 0, -FRONT), start = root(free), end = new Vector3f(free).mul(STICK).add(start);
        var out = ItemRenderer.getFoilBufferDirect(buffers, LAYER, false, stack.hasFoil());
        stick(out, at, new Vector3f(0, 0, BACK), tip, THICK, -1, light);
        stick(out, at, end, start, THICK, -1, light);
        chain(out, at, tip, new Vector3f(0, 0, -1), start, free, -1, light);
        if (soul > 0) {
            var glow = buffers.getBuffer(GLOW);
            int tint = (int) (soul * 92) << 24 | SOUL;
            stick(glow, at, new Vector3f(0, 0, BACK + .25f), tip, THICK * 1.42f, tint, LightTexture.FULL_BRIGHT);
            stick(glow, at, new Vector3f(free).mul(.3f).add(end), start, THICK * 1.5f, tint, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    /** Guardado: os dois bastoes lado a lado e a corrente fazendo a volta. */
    private static void stowed(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, Matrix4f waist) {
        pose.pushPose();
        pose.mulPose(waist);
        var at = pose.last();
        var out = ItemRenderer.getFoilBufferDirect(buffers, LAYER, false, stack.hasFoil());
        Vector3f a = new Vector3f(0, 0, -BACK), b = new Vector3f(0, 1.95f, -BACK);
        stick(out, at, new Vector3f(0, 0, STICK - BACK), a, THICK, -1, light);
        stick(out, at, new Vector3f(0, 1.95f, STICK - BACK), b, THICK, -1, light);
        chain(out, at, a, new Vector3f(0, 0, -1), b, new Vector3f(0, 0, 1), -1, light);
        pose.popPose();
    }

    // ---------------------------------------------------------------- rastro
    /** O osso da mao e o bastao solto de um clipe num instante, no espaco do rig. */
    private record Sweep(Vector3f tip, Vector3f start, Vector3f end, Matrix4f hand, Vector3f free) {
        static Sweep of(Pose pose) {
            var hand = NunchakuAnimation.world(pose, "right_item");
            Vector3f free = NunchakuAnimation.free(pose), s = root(free);
            return new Sweep(hand.transformPosition(new Vector3f(0, 0, -FRONT)), hand.transformPosition(new Vector3f(s)), hand.transformPosition(new Vector3f(free).mul(STICK + .4f).add(s)), hand, free);
        }
    }

    /**
     * O rastro do bastao solto e dois vultos dele.
     * @param clip o clipe que toca e @param t o segundo dele @param hand o osso da mao como ele foi desenhado agora
     */
    private static void trail(PoseStack pose, MultiBufferSource buffers, int light, Clip clip, double t, boolean loop, Matrix4f hand, boolean awake) {
        var first = Sweep.of(loop ? clip.sample(t) : clip.sampleOnce(t));
        // Do rig para o lugar onde a mao foi desenhada: assim o rastro segue a mira e a primeira pessoa.
        var fix = new Matrix4f(hand).scale(1 / 16f).mul(new Matrix4f(first.hand).invert()).scale(16);
        var line = new Sweep[TRAIL];
        float length = 0;
        line[0] = first;
        for (int i = 1; i < TRAIL; i++) {
            double at = t - i * STEP;
            if (at < 0 && !loop) { line[i] = line[i - 1]; continue; }
            line[i] = Sweep.of(loop ? clip.sample(at < 0 ? at + clip.length() : at) : clip.sampleOnce(at));
            length += line[i].end.distance(line[i - 1].end);
        }
        // Devagar nao ha rastro. Ele aparece so quando a ponta corre.
        float strong = Math.clamp((length - 9) / 22, 0, 1);
        if (strong <= .02f) return;
        pose.pushPose();
        pose.mulPose(fix);
        var at = pose.last();
        var out = buffers.getBuffer(GLOW);
        for (int layer = 0; layer < 2; layer++) {
            int color = (int) (strong * (layer == 0 ? 190 : 120)) << 24 | (layer == 0 ? awake ? SOUL : PEARL : 0xffffff);
            float reach = layer == 0 ? 1 : .36f;
            for (int i = 1; i < TRAIL; i++) {
                float u0 = (i - 1f) / (TRAIL - 1) * 64, u1 = (float) i / (TRAIL - 1) * 64;
                Sweep a = line[i - 1], b = line[i];
                if (a == b) break;
                Vector3f n = new Vector3f(0, 1, 0);
                ribbon(out, at, a, u0, reach, color, n, true);
                ribbon(out, at, b, u1, reach, color, n, false);
            }
        }
        // Vultos: o proprio bastao, onde ele estava ha pouco.
        for (int i = 3; i <= 9; i += 3) {
            int color = (int) (strong * (i == 3 ? 120 : i == 6 ? 70 : 34)) << 24 | (awake ? SOUL : 0xc9a79a);
            if (line[i] != line[i - 1]) stick(out, at, line[i].end.mul(16, new Vector3f()).div(16), line[i].start, THICK * (1 - .04f * i), color, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    private static void ribbon(VertexConsumer out, PoseStack.Pose at, Sweep s, float u, float reach, int color, Vector3f n, boolean first) {
        Vector3f inner = new Vector3f(s.end).lerp(s.start, reach);
        if (first) { v(out, at, inner, u, 31.9f, color, LightTexture.FULL_BRIGHT, n); v(out, at, s.end, u, 16.1f, color, LightTexture.FULL_BRIGHT, n); }
        else { v(out, at, s.end, u, 16.1f, color, LightTexture.FULL_BRIGHT, n); v(out, at, inner, u, 31.9f, color, LightTexture.FULL_BRIGHT, n); }
    }

    // ---------------------------------------------------------------- quem chama
    private static Matrix4f bone(PlayerModel<?> m, float slim, Pose frame) {
        var pose = new PoseStack();
        m.rightArm.translateAndRotate(pose);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.translate(slim / 16, 0, 0);
        return new Matrix4f(pose.last().pose()).mul(NunchakuAnimation.inside(frame, "right_item", "right_arm"));
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.swords().size() != 1) return;
        ItemStack stack = s.swords().getFirst();
        double now = p.level().getGameTime() + (double) partial;
        boolean off = s.phase().equals("OFF");
        Pose frame = off ? NunchakuAnimation.rest() : NunchakuAnimation.drawn(p);
        if (frame == null) return;
        if (!drawn(p, s, now)) {
            var hip = new PoseStack();
            m.body.translateAndRotate(hip);
            hip.mulPose(Axis.ZP.rotationDegrees(180));
            hip.translate(0, -12 / 16f, 0);
            stowed(pose, buffers, light, stack, new Matrix4f(hip.last().pose()).mul(NunchakuAnimation.inside(frame, "waist", "torso")));
            return;
        }
        var hand = bone(m, SwordModel.slimHandOffset(p, false), frame);
        boolean awake = s.mode() == StyleMode.AWAKENED;
        weapon(pose, buffers, light, stack, hand, NunchakuAnimation.free(frame), soul(s, now));
        var play = NunchakuAnimation.playing(p, false);
        if (play != null) trail(pose, buffers, light, play.clip(), play.time(), play.loop(), hand, awake);
    }

    /** O brilho de alma nasce no estouro do despertar. */
    private static float soul(StyleState s, double now) {
        if (s.mode() != StyleMode.AWAKENED) return 0;
        if (s.phase().equals("ACTIVE")) return .8f + .2f * (float) Math.sin(now * .22);
        if (!s.phase().equals(fightingarts.StyleService.AWAKENING)) return 0;
        double t = (now - s.phaseStart()) / 20, hit = Nunchaku.timing("enter_mode_full").impact();
        return (float) (t < hit ? .75 * Nunchaku.ease((t - 1.6) / (hit - 1.6)) : 1);
    }

    /** A arma em primeira pessoa. A matriz diz onde esta o braco. */
    static void hands(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, Matrix4f right, float partial) {
        double now = p.level().getGameTime() + (double) partial;
        if (s.swords().size() != 1 || !drawn(p, s, now)) return;
        var hand = right.translate(SwordModel.slimHandOffset(p, false) / 16, 0, 0).mul(NunchakuAnimation.inside(frame, "right_item", "right_arm"));
        weapon(pose, buffers, light, s.swords().getFirst(), hand, NunchakuAnimation.free(frame), soul(s, now) * .7f);
        var play = NunchakuAnimation.playing(p, true);
        if (play != null) trail(pose, buffers, light, play.clip(), play.time(), play.loop(), hand, s.mode() == StyleMode.AWAKENED);
    }

    /** A arma de um clone, com a pose que ele esta fazendo. */
    static void ghost(PoseStack pose, MultiBufferSource buffers, int light, PlayerModel<?> m, boolean slim, Pose frame, Clip clip, double t, boolean loop, ItemStack stack) {
        var hand = bone(m, slim ? -.5f : 0, frame);
        weapon(pose, buffers, light, stack, hand, NunchakuAnimation.free(frame), .8f);
        trail(pose, buffers, light, clip, t, loop, hand, true);
    }

    /** A arma na mao de uma criatura. */
    static void mob(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity actor, net.minecraft.client.model.geom.ModelPart[] parts, Pose frame, ItemStack stack) {
        var at = new PoseStack();
        parts[2].translateAndRotate(at);
        at.mulPose(Axis.ZP.rotationDegrees(180));
        weapon(pose, buffers, light, stack, new Matrix4f(at.last().pose()).mul(NunchakuAnimation.inside(frame, "right_item", "right_arm")), NunchakuAnimation.free(frame), 0);
    }
}
