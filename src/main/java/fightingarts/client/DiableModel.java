package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.MobFrame;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.Pen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import static fightingarts.Diable.*;
import static fightingarts.client.fx.Pen.ease;

/** A perna em brasa, as pernas a mais da rajada, e o lugar de cada pe no mundo, que os efeitos usam. */
final class DiableModel {
    /** Cor da perna em brasa da coxa ao pe: {vermelho escuro, laranja, amarelo quase branco}, e o mesmo em azul. */
    private static final int[][] HEAT = {{0x8a1405, 0xff5a12, 0xffe27a}, {0x1738c8, 0x3f8cff, 0xe4f8ff}};

    private DiableModel() {}

    /** Quanto a perna queima, de 0 a 1. A direita fica acesa enquanto ele esta desperto; a esquerda so nos golpes das duas. */
    static double burn(AbstractClientPlayer p, StyleState s, Status k, boolean right, double now) {
        if (s.phase().equals(StyleService.AWAKENING)) {
            double t = now - s.phaseStart();
            return right ? ease((t - 20) / 18) : 0;
        }
        if (s.mode() != StyleMode.AWAKENED || !s.phase().equals("ACTIVE") || p.isInWater()) return 0;
        if (right) return 1;
        if (k == null) return 0;
        double t = now - k.start();
        return switch (k.action()) {
            case PARTY, WHEEL, BURST -> Math.min(ease(t / 5), 1 - ease((t - TICKS[k.action() == BURST ? IFRIT : k.action()][1] + 10) / 8));
            case BASIC -> k.combo() == 3 ? 1 - ease((t - 9) / 5) : 0;
            case MOUTON -> ease((t - 5) / 2) * (1 - ease((t - 12) / 4));
            case IFRIT -> ease((t - 10) / 5);
            case LEAP -> k.combo() > 0 && k.combo() % 2 == 0 ? 1 - ease((t - 6) / 8) : 0;
            default -> 0;
        };
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.phase().equals("OFF")) return;
        double now = p.level().getGameTime() + (double) partial;
        var k = DiableClient.state(p);
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        ModelPart[] legs = {m.rightLeg, m.leftLeg};
        var spot = new Vec3[2][3];
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            legs[i].translateAndRotate(pose);
            for (int j = 0; j < 3; j++) {
                var at = pose.last().pose().transformPosition(new Vector3f(0, j * 5.6f / 16, 0));
                spot[i][j] = eye.add(at.x, at.y, at.z);
            }
            pose.popPose();
        }
        DiableVfx.step(p, now, spot);
        float more = p.getItemBySlot(EquipmentSlot.LEGS).isEmpty() && p.getItemBySlot(EquipmentSlot.FEET).isEmpty() ? .32f : 1.15f;
        int blue = DiableClient.tone(p, s, now) == AZURE ? 1 : 0;
        for (int i = 0; i < 2; i++) {
            double burn = burn(p, s, k, i == 0, now);
            if (burn > .01) glow(pose, buffers, legs[i], more, burn, blue, now, 1);
        }
        double hell = DiableClient.hell(p, now);
        if (hell > 0) {
            body(pose, buffers, new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm}, hell, blue, now);
            for (int i = 0; i < 2; i++) if (burn(p, s, k, i == 0, now) <= .01) glow(pose, buffers, legs[i], more, hell * .8, blue, now, .7);
        }
        if (k != null && k.action() == HACHIS && s.phase().equals("ACTIVE")) fan(pose, buffers, light, p.getSkin().texture(), new ModelPart[]{m.rightLeg, m.rightPants}, s.mode() == StyleMode.AWAKENED ? 1 : 0, blue, now - k.start(), now);
    }

    /** Quantas pernas inteiras cada desenho da barragem mostra, e quantas lancas de tinta no total. Sem e com fogo. */
    static final int[] LEGS = {3, 4}, SPEARS = {6, 8};
    /** Ticks que um desenho dura. No anime (episodio 359) o conjunto inteiro troca de lugar umas doze vezes por segundo. */
    static final double BEAT = 1.7;

    /** Uma das pernas da rajada neste instante: lado e altura de -1 a 1, quanto ja esticou e quanto ainda se ve. */
    record Kick(double across, double high, double reach, double seen) {}

    /** Poucas por vez e com espaco entre elas: todas estalam, somem e reaparecem juntas em outro lugar. A troca rapida faz parecer muitas. */
    static Kick kick(int i, int a, double t) {
        int count = SPEARS[a];
        double end = HACHIS_AT + HACHIS_STEP * HACHIS_KICKS[a], w = (t - HACHIS_AT + 1.5) / BEAT - .04 * (i % 3), turn = Math.floor(w), u = w - turn;
        if (w < 0 || HACHIS_AT - 1.5 + turn * BEAT > end) return null;
        long seed = (long) turn * 131 + i;
        // Cada uma tem a sua fatia em volta do corpo, e as fatias giram a cada troca. Assim duas nunca se encostam.
        double way = (i + .5 * (Pen.chance(seed, 1) - .5)) * Math.TAU / count + turn * 2.2, r = .68 + .32 * Pen.chance(seed, 2);
        return new Kick(r * Math.cos(way), r * Math.sin(way), ease((u + .12) / .36), 1 - ease((u - .72) / .28));
    }

    /** As lancas de tinta deste instante: {lado, altura, quanto esticou, quanto se ve, numero}. As de numero par menor que 2 x LEGS tem perna. */
    static double[][] kicks(int a, double t) {
        var all = new java.util.ArrayList<double[]>();
        for (int i = 0; i < SPEARS[a]; i++) {
            var k = kick(i, a, t);
            if (k != null && k.seen > .03) all.add(new double[]{k.across, k.high, k.reach, k.seen, i});
        }
        return all.toArray(new double[0][]);
    }

    /** A rajada vista de fora: pernas inteiras que trocam de lugar sem parar, vindas de todos os lados do corpo. */
    private static void fan(PoseStack pose, MultiBufferSource buffers, int light, net.minecraft.resources.ResourceLocation skin, ModelPart[] parts, int a, int blue, double t, double now) {
        var leg = parts[0];
        // Um pouco mais claras que o corpo, para o leque se ler ate no escuro.
        light = net.minecraft.client.renderer.LightTexture.pack(Math.max(13, net.minecraft.client.renderer.LightTexture.block(light)), net.minecraft.client.renderer.LightTexture.sky(light));
        float rx = leg.xRot, ry = leg.yRot, rz = leg.zRot, x = leg.x, y = leg.y, z = leg.z, tall = leg.yScale;
        for (int i = 0; i < LEGS[a]; i++) {
            var k = kick(i * 2, a, t);
            if (k == null || k.seen <= .03) continue;
            // Como no anime: cada perna nasce em volta do corpo, as de fora ate atras dele, e todas fecham no mesmo alvo.
            double far = Math.hypot(k.across, k.high), ax = 9 * k.across, ay = 6 - 9 * k.high, az = 3 + 3 * far - 4 * k.reach;
            var way = new Vector3f((float) (13 * k.across - ax), (float) (5 - 14 * k.high - ay), (float) (-34 - az)).normalize();
            leg.xRot = (float) -Math.acos(way.y);
            leg.yRot = (float) Math.atan2(-way.x, -way.z);
            leg.zRot = 0;
            leg.x = (float) ax;
            leg.y = (float) ay;
            leg.z = (float) az;
            leg.yScale = (float) (.60 + 1.75 * k.reach);
            leg.xScale = leg.zScale = 1.12f;
            var out = buffers.getBuffer(RenderType.entityTranslucent(skin));
            int color = (int) (255 * Math.min(1, k.seen * 1.1)) << 24 | 0xffffff;
            leg.render(pose, out, light, OverlayTexture.NO_OVERLAY, color);
            if (parts.length > 1) {
                parts[1].copyFrom(leg);
                parts[1].render(pose, out, light, OverlayTexture.NO_OVERLAY, color);
            }
            if (a == 1) glow(pose, buffers, leg, .32f, 1, blue, now + i * 3, k.seen);
        }
        leg.xRot = rx;
        leg.yRot = ry;
        leg.zRot = rz;
        leg.x = x;
        leg.y = y;
        leg.z = z;
        leg.yScale = tall;
        leg.xScale = leg.zScale = tall;
        if (parts.length > 1) parts[1].copyFrom(leg);
    }

    /** O mesmo brilho na perna que entra na tela em primeira pessoa. O espaco ja e o da perna solta, com o quadril no zero. */
    static void foot(PoseStack pose, MultiBufferSource buffers, double burn, int blue, double now, double alpha) { shell(pose, buffers, .32f, burn, blue, now, alpha, false); }

    static void mob(net.minecraft.world.entity.LivingEntity actor, PoseStack pose, MultiBufferSource buffers, int light, ModelPart[] parts, MobFrame f, double now) {
        if (f.action().equals("hachis")) {
            var skin = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(actor).getTextureLocation(actor);
            fan(pose, buffers, light, skin, new ModelPart[]{parts[4]}, f.empowered() ? 1 : 0, 0, now - f.start(), now);
        }
        if (actor.isAlive() && !actor.isInWater() && actor.getHealth() <= actor.getMaxHealth() * HELL_ON) {
            body(pose, buffers, new ModelPart[]{parts[1], parts[0], parts[2], parts[3]}, 1, 0, now);
            DiableVfx.burning(actor, now);
        }
        boolean rising = f.action().equals("awaken");
        if (!f.empowered() && !rising) return;
        double burn = rising ? ease((now - f.start() - 20) / 18) : 1;
        if (burn > .01) glow(pose, buffers, parts[4], .7f, burn, 0, now, 1);
    }

    private static void glow(PoseStack pose, MultiBufferSource buffers, ModelPart leg, float more, double burn, int blue, double now, double alpha) {
        pose.pushPose();
        leg.translateAndRotate(pose);
        shell(pose, buffers, more, burn, blue, now, alpha, true);
        pose.popPose();
    }

    /** Meia medida de cada parte do corpo: x0, y0, z0, x1, y1, z1. Cabeca, tronco, braco direito e braco esquerdo. */
    private static final float[][] BOXES = {{-4, -8, -4, 4, 0, 4}, {-4, 0, -2, 4, 12, 2}, {-3, -2, -2, 1, 10, 2}, {-1, -2, -2, 3, 10, 2}};

    /** Hell Memories: o fogo cobre o corpo inteiro. Quente embaixo e escuro em cima, para ele ainda se ler dentro das chamas. */
    private static void body(PoseStack pose, MultiBufferSource buffers, ModelPart[] parts, double k, int blue, double now) {
        var out = buffers.getBuffer(Flora.type());
        for (int i = 0; i < 4; i++) {
            if (!parts[i].visible) continue;
            pose.pushPose();
            parts[i].translateAndRotate(pose);
            var last = pose.last();
            float[] b = BOXES[i];
            float m = i == 0 ? .75f : .45f, x0 = (b[0] - m) / 16, y0 = (b[1] - m) / 16, z0 = (b[2] - m) / 16, x1 = (b[3] + m) / 16, y1 = (b[4] + m) / 16, z1 = (b[5] + m) / 16;
            float[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
            double beat = .5 + .5 * Math.sin(now * .5 + i * 2);
            int top = Flora.alpha(0xff000000 | HEAT[blue][0], (.20 + .10 * beat) * k), low = Flora.alpha(0xff000000 | HEAT[blue][1], (.42 + .14 * beat) * k);
            for (int f = 0; f < 6; f++) {
                var n = last.pose().transformDirection(new Vector3f(NORMALS[f]));
                if (n.dot(last.pose().transformPosition(new Vector3f(c[FACES[f][0]]))) > 0) continue;
                for (int q : FACES[f]) out.addVertex(last, c[q][0], c[q][1], c[q][2]).setColor(c[q][1] == y0 ? top : low);
            }
            pose.popPose();
        }
    }

    private static final int[][] FACES = {{1, 0, 3, 2}, {4, 5, 6, 7}, {0, 4, 7, 3}, {5, 1, 2, 6}, {3, 7, 6, 2}, {0, 1, 5, 4}};
    private static final float[][] NORMALS = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

    /** Casca fina em volta da perna, em quatro andares, mais clara e mais solida perto do pe. cull = so as faces viradas para a camera. */
    private static void shell(PoseStack pose, MultiBufferSource buffers, float more, double burn, int blue, double now, double alpha, boolean cull) {
        var out = buffers.getBuffer(Flora.type());
        var last = pose.last();
        float x0 = (-2 - more) / 16, x1 = (2 + more) / 16;
        double[] cut = {1.5, 4.5, 7.5, 10, 12 + more};
        for (int i = 0; i < 4; i++) {
            float y0 = (float) cut[i] / 16, y1 = (float) cut[i + 1] / 16;
            int c0 = heat(cut[i] / 12, burn, blue, now, alpha), c1 = heat(cut[i + 1] / 12, burn, blue, now, alpha);
            float[][] c = {{x0, y0, x0}, {x1, y0, x0}, {x1, y1, x0}, {x0, y1, x0}, {x0, y0, x1}, {x1, y0, x1}, {x1, y1, x1}, {x0, y1, x1}};
            for (int f = 0; f < (i == 3 ? 5 : 4); f++) {
                if (cull) {
                    var n = last.pose().transformDirection(new Vector3f(NORMALS[f]));
                    if (n.dot(last.pose().transformPosition(new Vector3f(c[FACES[f][0]]))) > 0) continue;
                }
                for (int q : FACES[f]) out.addVertex(last, c[q][0], c[q][1], c[q][2]).setColor(c[q][1] == y0 ? c0 : c1);
            }
        }
    }

    private static int heat(double u, double burn, int blue, double now, double alpha) {
        int[] c = HEAT[blue];
        // O calor sobe pela perna junto com burn e treme de leve.
        double h = Math.clamp(u * 1.05 - (1 - burn) * .8 + .05 * Math.sin(now * .55 + u * 7), 0, 1);
        int color = h < .55 ? PaperStage.mix(0xff000000 | c[0], 0xff000000 | c[1], h / .55) : PaperStage.mix(0xff000000 | c[1], 0xff000000 | c[2], (h - .55) / .45);
        return Flora.alpha(color, Math.clamp(h * 1.25, 0, .90) * burn * alpha);
    }
}
