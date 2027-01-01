package fightingarts.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.client.AnimationRenderer.Pose;
import fightingarts.client.fx.Pen;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Formas chapadas do Flowery: cor lisa que nao liga para a luz do lugar e contorno preto em volta, como num jogo de pixels visto
 * em 3D. Flores, bambu, espinhos, folhas, planetas e o skate saem daqui. Toda peca e um solido convexo.
 */
final class Flora {
    /** As sete cores do No Branco, na ordem em que acendem. */
    static final int[] SEVEN = {0xffff4b5c, 0xffff9a3c, 0xffffe14d, 0xff5ce07a, 0xff4fe0e8, 0xff4a7bff, 0xffb56bff};
    /** As seis flores amigas: roxa, azul clara, laranja, verde, amarela e azul. */
    static final int[] FRIEND = {0xffa066e8, 0xff6fe3f2, 0xffff8f38, 0xff58d86a, 0xffffe24a, 0xff3f6bff};
    static final int INK = 0xff0b0b16, BLUE = 0xff2c62ff, DEEP = 0xff12246e, WHITE = 0xffffffff, GOLD = 0xffffc93a, LEAF = 0xff2fae58, VINE = 0xff1d6b46;
    private static final Minecraft MC = Minecraft.getInstance();
    private static PlayerModel<LivingEntity> wide, slim;

    private final PoseStack pose;
    private final VertexConsumer out;
    private final Vector3f[] at = new Vector3f[96];
    private final Vector3f middle = new Vector3f(), a = new Vector3f(), b = new Vector3f();
    /** Espessura do contorno em blocos. 0 = sem contorno. */
    private float line = .03f;
    private int alpha = 255, edge = INK;
    private boolean lit = true;

    private Flora(PoseStack pose, VertexConsumer out) {
        this.pose = pose;
        this.out = out;
        for (int i = 0; i < at.length; i++) at[i] = new Vector3f();
    }

    static RenderType type() { return RenderType.debugQuads(); }

    static Flora of(PaperStage.Board board) { return new Flora(board.pose(), board.buffers().getBuffer(type())); }

    static Flora of(PoseStack pose, VertexConsumer out) { return new Flora(pose, out); }

    PoseStack pose() { return pose; }

    Flora line(double blocks) { line = (float) blocks; return this; }

    /** A cor do contorno. */
    Flora edge(int color) { edge = color; return this; }

    /** 0 a 1. */
    Flora fade(double k) { alpha = (int) (255 * Math.clamp(k, 0, 1)); return this; }

    /** false = a cor sai igual em todas as faces. */
    Flora shaded(boolean on) { lit = on; return this; }

    // ---------------------------------------------------------------- solidos
    private void quad(int i, int j, int k, int l, int color, boolean outline) {
        at[j].sub(at[i], a);
        at[l].sub(at[i], b);
        if (a.lengthSquared() < 1e-9) at[k].sub(at[i], a);
        if (b.lengthSquared() < 1e-9) at[k].sub(at[i], b);
        a.cross(b).normalize();
        b.set(at[i]).add(at[k]).mul(.5f).sub(middle);
        if (a.dot(b) < 0) a.negate();
        // A camera esta no zero deste espaco.
        boolean back = a.dot(at[i]) > 0;
        if (back != outline) return;
        int c = outline ? edge : lit ? shade(color, .80 + .20 * a.y + .07 * a.x) : color;
        c = c & 0xffffff | (c >>> 24) * alpha / 255 << 24;
        for (int n : new int[]{i, j, k, l}) out.addVertex(at[n].x, at[n].y, at[n].z).setColor(c);
    }

    static int shade(int c, double k) {
        int out = c & 0xff000000;
        for (int s = 0; s < 24; s += 8) out |= (int) Math.clamp((c >>> s & 255) * k, 0, 255) << s;
        return out;
    }

    private void put(int i, double x, double y, double z) { pose.last().pose().transformPosition(at[i].set((float) x, (float) y, (float) z)); }

    private void center(double x, double y, double z) { pose.last().pose().transformPosition(middle.set((float) x, (float) y, (float) z)); }

    /** Tronco de cone em volta do y, de y0 (raio r0) a y1 (raio r1). */
    Flora prism(double r0, double r1, double y0, double y1, int sides, int color) {
        center(0, (y0 + y1) / 2, 0);
        for (int pass = line > 0 ? 0 : 1; pass < 2; pass++) {
            double m = pass == 0 ? line : 0;
            for (int i = 0; i < sides; i++) {
                double w = Math.TAU * i / sides, c = Math.cos(w), s = Math.sin(w);
                put(i * 2, c * (r0 + m), y0 - m, s * (r0 + m));
                put(i * 2 + 1, c * (r1 + m), y1 + m, s * (r1 + m));
            }
            put(94, 0, y0 - m, 0);
            put(95, 0, y1 + m, 0);
            for (int i = 0; i < sides; i++) {
                int j = (i + 1) % sides;
                quad(i * 2, j * 2, j * 2 + 1, i * 2 + 1, color, pass == 0);
                if (r0 > .001) quad(94, i * 2, j * 2, 94, color, pass == 0);
                if (r1 > .001) quad(95, i * 2 + 1, j * 2 + 1, 95, color, pass == 0);
            }
        }
        return this;
    }

    Flora box(double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        center((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
        for (int pass = line > 0 ? 0 : 1; pass < 2; pass++) {
            double m = pass == 0 ? line : 0;
            for (int i = 0; i < 8; i++) put(i, (i & 1) == 0 ? x0 - m : x1 + m, (i & 2) == 0 ? y0 - m : y1 + m, (i & 4) == 0 ? z0 - m : z1 + m);
            quad(0, 1, 3, 2, color, pass == 0);
            quad(4, 5, 7, 6, color, pass == 0);
            quad(0, 2, 6, 4, color, pass == 0);
            quad(1, 3, 7, 5, color, pass == 0);
            quad(2, 3, 7, 6, color, pass == 0);
            quad(0, 1, 5, 4, color, pass == 0);
        }
        return this;
    }

    /** Elipsoide. */
    Flora ball(double rx, double ry, double rz, int color) { return ball(rx, ry, rz, 8, 5, color); }

    Flora ball(double rx, double ry, double rz, int sides, int rings, int color) {
        center(0, 0, 0);
        for (int pass = line > 0 ? 0 : 1; pass < 2; pass++) {
            double m = pass == 0 ? line : 0;
            for (int j = 0; j <= rings; j++) for (int i = 0; i < sides; i++) {
                double v = Math.PI * j / rings, w = Math.TAU * i / sides;
                put(j * sides + i, Math.cos(w) * Math.sin(v) * (rx + m), Math.cos(v) * (ry + m), Math.sin(w) * Math.sin(v) * (rz + m));
            }
            for (int j = 0; j < rings; j++) for (int i = 0; i < sides; i++) {
                int n = (i + 1) % sides;
                quad(j * sides + i, j * sides + n, (j + 1) * sides + n, (j + 1) * sides + i, color, pass == 0);
            }
        }
        return this;
    }

    /** Uma folha fina em forma de losango, do zero ate (0, high, 0). Aparece dos dois lados. */
    Flora blade(double wide, double high, int color) {
        for (int pass = line > 0 ? 0 : 1; pass < 2; pass++) {
            double m = pass == 0 ? line : 0, z = pass == 0 ? .004 : 0;
            int c = pass == 0 ? edge : color;
            c = c & 0xffffff | (c >>> 24) * alpha / 255 << 24;
            // O contorno fica atras dos dois lados: desenha so quem esta mais longe da camera.
            put(0, 0, -m, 0);
            put(1, wide + m, high * .45, 0);
            put(2, 0, high + m * 1.6, 0);
            put(3, -wide - m, high * .45, 0);
            if (pass == 0) {
                at[1].sub(at[0], a);
                at[2].sub(at[0], b);
                a.cross(b).normalize();
                if (a.dot(at[0]) < 0) a.negate();
                for (int i = 0; i < 4; i++) at[i].add(a.x * (float) z * 2, a.y * (float) z * 2, a.z * (float) z * 2);
            }
            for (int i = 0; i < 4; i++) out.addVertex(at[i].x, at[i].y, at[i].z).setColor(c);
        }
        return this;
    }

    /** Anel chato no plano xz. */
    Flora ring(double r0, double r1, int sides, int color) {
        int c = color & 0xffffff | (color >>> 24) * alpha / 255 << 24;
        for (int i = 0; i < sides; i++) {
            double w = Math.TAU * i / sides, q = Math.TAU * (i + 1) / sides;
            put(0, Math.cos(w) * r0, 0, Math.sin(w) * r0);
            put(1, Math.cos(q) * r0, 0, Math.sin(q) * r0);
            put(2, Math.cos(q) * r1, 0, Math.sin(q) * r1);
            put(3, Math.cos(w) * r1, 0, Math.sin(w) * r1);
            for (int n = 0; n < 4; n++) out.addVertex(at[n].x, at[n].y, at[n].z).setColor(c);
        }
        return this;
    }

    // ---------------------------------------------------------------- pecas
    Flora turn(Axis axis, double degrees) { pose.mulPose(axis.rotationDegrees((float) degrees)); return this; }

    Flora go(double x, double y, double z) { pose.translate(x, y, z); return this; }

    Flora scale(double k) { pose.scale((float) Math.max(.001, k), (float) Math.max(.001, k), (float) Math.max(.001, k)); return this; }

    Flora push() { pose.pushPose(); return this; }

    Flora pop() { pose.popPose(); return this; }

    /** Uma flor de frente para -z: petalas redondas e miolo liso. Sem rosto. */
    Flora flower(double r, int petals, double spin, int color, int heart) {
        for (int i = 0; i < petals; i++) {
            push().turn(Axis.ZP, spin + 360.0 * i / petals).go(0, r * .62, 0).ball(r * .36, r * .44, r * .13, 6, 4, color).pop();
        }
        return push().go(0, 0, -r * .06).ball(r * .36, r * .36, r * .20, 7, 4, heart).pop();
    }

    /** Um bambu em pe: gomos com no, mais fino em cima, duas folhas na ponta. */
    Flora bamboo(double high, double r, int color, double lean) {
        push().turn(Axis.ZP, lean);
        int parts = Math.max(1, (int) Math.ceil(high / .62));
        double each = high / parts;
        for (int i = 0; i < parts; i++) {
            double w = r * (1 - .25 * i / parts);
            prism(w, w * .96, i * each, (i + 1) * each - .03, 6, color);
            if (i > 0) prism(w * 1.22, w * 1.22, i * each - .045, i * each + .03, 6, shade(color, .82));
        }
        for (int s = -1; s <= 1; s += 2) push().go(0, high - .1, 0).turn(Axis.ZP, s * 52).blade(.09, .55, color).pop();
        return pop();
    }

    /** Folha de vitoria-regia deitada: disco com um corte e borda virada para cima. */
    Flora pad(double r, int color) {
        prism(r, r * 1.04, -.05, .03, 14, color);
        float keep = line;
        line = 0;
        go(0, .035, 0).ring(r * .88, r * 1.02, 14, shade(color, 1.35));
        for (int i = 0; i < 7; i++) push().turn(Axis.YP, i * 360 / 7.0).turn(Axis.XP, 90).blade(.022, r * .84, shade(color, .7)).pop();
        line = keep;
        return push().go(r * .35, .06, 0).turn(Axis.XP, 90).flower(r * .26, 6, 0, 0xffffb3d6, WHITE).pop().go(0, -.035, 0);
    }

    // ---------------------------------------------------------------- texto
    /** Uma palavra de pe, de frente para a camera, com contorno preto. size = altura da letra em blocos. */
    static void word(PaperStage.Board b, Component text, Vec3 at, double roll, double size, int color) {
        if (size <= .01) return;
        var c = MC.gameRenderer.getMainCamera();
        b.at(at, c.getYRot() + 180);
        b.pose().mulPose(Axis.XP.rotationDegrees(c.getXRot()));
        b.pose().mulPose(Axis.ZP.rotationDegrees((float) roll));
        b.pose().mulPose(Axis.YP.rotationDegrees(180));
        float k = (float) size / 9;
        b.pose().scale(k, -k, k);
        MC.font.drawInBatch8xOutline(text.getVisualOrderText(), -MC.font.width(text) / 2f, -4, color, INK, b.pose().last().pose(), b.buffers(), LightTexture.FULL_BRIGHT);
        b.pop();
    }

    // ---------------------------------------------------------------- pessoas de uma cor so
    /** Recebe a malha de um modelo e so passa o lugar: tudo vira uma cor lisa. */
    record Flat(VertexConsumer out, int color, boolean shaded) implements VertexConsumer {
        Flat(VertexConsumer out, int color) { this(out, color, false); }

        @Override public VertexConsumer addVertex(float x, float y, float z) { out.addVertex(x, y, z).setColor(color); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { if (shaded) out.setColor(shade(color, .86 + .14 * y + .10 * Math.abs(x))); return this; }
    }

    private static PlayerModel<LivingEntity> model(boolean thin) {
        if (wide == null) {
            wide = new PlayerModel<>(MC.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel<>(MC.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
            for (var m : java.util.List.of(wide, slim)) {
                m.young = false;
                m.leftSleeve.visible = m.rightSleeve.visible = m.leftPants.visible = m.rightPants.visible = m.jacket.visible = m.hat.visible = false;
            }
        }
        return thin ? slim : wide;
    }

    /** A sombra de alguem numa pose: pes no zero, frente para -z. */
    static void shadow(PoseStack pose, VertexConsumer out, boolean thin, Pose frame, Map<String, JsonObject> rig, double scale, int color) {
        if (scale <= .01 || color >>> 24 < 6) return;
        pose.pushPose();
        pose.scale((float) scale, (float) scale, (float) scale);
        pose.scale(-1, -1, 1);
        pose.scale(.9375f, .9375f, .9375f);
        pose.translate(0, -1.501f, 0);
        var m = model(thin);
        AnimationRenderer.apply(m, frame, false, rig);
        m.renderToBuffer(pose, new Flat(out, color), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
    }

    static boolean thin(AbstractClientPlayer p) { return p != null && p.getSkin().model() == PlayerSkin.Model.SLIM; }

    /** Uma sombra no mundo, virada para way, inclinada com ela. */
    static void shadow(PaperStage.Board b, AbstractClientPlayer p, String clip, double t, Vec3 at, Vec3 way, double tip, double scale, int color) {
        b.at(at, Math.toDegrees(Math.atan2(-way.x, way.z)));
        b.pose().mulPose(Axis.XP.rotationDegrees((float) (Math.toDegrees(Math.asin(Math.clamp(way.y / Math.max(1e-6, way.length()), -1, 1))) + tip)));
        shadow(b.pose(), b.buffers().getBuffer(type()), thin(p), FloweryAnimation.raw(clip).sampleOnce(t), FloweryAnimation.RIG, scale, color);
        b.pop();
    }

    /** As sete cores correndo. */
    static int rainbow(double turn) {
        int i = (int) Math.floor(turn);
        return PaperStage.mix(SEVEN[Math.floorMod(i, 7)], SEVEN[Math.floorMod(i + 1, 7)], Pen.ease((turn - i - .3) / .7));
    }

    static int alpha(int color, double k) { return color & 0xffffff | (int) (255 * Math.clamp(k, 0, 1)) << 24; }
}
