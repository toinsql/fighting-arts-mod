package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.MobFrame;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.Pen;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;
import static fightingarts.Flowery.*;

/** O corpo que vira cor lisa (azul agachado, branco no instante certo, colorido voando), o contorno do desperto e o skate. */
final class FloweryModel {
    private FloweryModel() {}

    /** A cor lisa que cobre o corpo agora, ou 0. */
    static int flat(AbstractClientPlayer p, double now) {
        var s = AnimationRenderer.STATES.get(p.getUUID());
        if (s == null || s.style() != StyleId.FLOWERY) return 0;
        if (s.phase().equals(StyleService.AWAKENING)) {
            double t = now - s.phaseStart(), hit = timing("enter_mode_full").impact() * 20;
            // So resta a sombra dele, e ela volta em sete cores.
            return t < 33 ? 0 : t < hit ? 0xff050509 : t < hit + 26 ? Flora.alpha(Flora.rainbow((t - hit) / 3), 1 - Pen.ease((t - hit - 14) / 12)) : 0;
        }
        var k = FloweryClient.state(p);
        if (k == null || !s.phase().equals("ACTIVE")) return 0;
        double t = now - k.start();
        return switch (k.action()) {
            case JARONA -> {
                int[] white = k.white();
                if (t < 1.5 && k.combo() == 0) yield 0;
                if (k.has(PRESSED)) yield t < white[1] ? Flora.WHITE : Flora.SEVEN[Math.floorMod(k.lit() - 1, 7)];
                yield t >= white[0] && t < white[1] + .6 ? Flora.WHITE : k.has(CHARGED) ? Flora.rainbow(now / 2) : Flora.BLUE;
            }
            case SKID -> Flora.alpha(Flora.BLUE, k.combo() > 0 ? 1 - Pen.ease(t / 6) : 0);
            case LAST -> t < 8 ? 0 : t < OFF_AT - 1 ? 0xff050509 : Flora.WHITE;
            case RETURN -> Flora.alpha(t < 10 ? 0xff050509 : Flora.rainbow(now / 3), 1 - Pen.ease((t - 12) / 8));
            case DIVE -> Flora.alpha(Flora.BLUE, Pen.ease(t / 3));
            case DIVE_LAND -> Flora.alpha(Flora.BLUE, 1 - Pen.ease(t / 5));
            case BASIC -> k.combo() == 3 && t > 3 && t < 9 ? Flora.alpha(Flora.BLUE, 1 - Pen.ease((t - 6) / 3)) : 0;
            default -> k.has(CHARGED) && t < 12 ? Flora.alpha(Flora.rainbow(now / 2), .85 * (1 - Pen.ease((t - 7) / 5))) : 0;
        };
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.phase().equals("OFF")) return;
        double now = p.level().getGameTime() + (double) partial;
        int flat = flat(p, now);
        boolean dark = FloweryDark.open(p) && s.phase().equals("ACTIVE");
        float more = .65f;
        for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) if (!p.getItemBySlot(slot).isEmpty()) more = 1.2f;
        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        boolean bright = flat >>> 24 > 200;
        if (flat != 0) hull(pose, buffers, parts, more, flat, false);
        // O contorno: fino e da cor da vez no desperto, branco em volta da sombra preta.
        if (bright && (flat & 0xffffff) < 0x101010) hull(pose, buffers, parts, more + .55f, Flora.WHITE, true);
        else if (dark && !bright) {
            // A Forma da Fonte: o corpo e a noite, com a borda trocando de cor como a dela.
            if (flat == 0) hull(pose, buffers, parts, more, 0xff0a0a16, false);
            hull(pose, buffers, parts, more + .75f, Flora.rainbow(now / 9), true);
        } else if (bright) hull(pose, buffers, parts, more + .5f, Flora.INK, true);
        else if (s.phase().equals("ACTIVE") && s.mode() == StyleMode.AWAKENED) hull(pose, buffers, parts, .7f, Flora.rainbow(now / 14), true);
        if (dark) regalia(pose, buffers, m, p, now, partial);
        skate(pose, buffers, p, now);
    }

    /** O que so o chefe final tem: uma roda de petalas atras da cabeca, uma capa de petalas e uma flor dourada no peito. */
    private static void regalia(PoseStack pose, MultiBufferSource buffers, PlayerModel<?> m, AbstractClientPlayer p, double now, float partial) {
        var f = Flora.of(pose, buffers.getBuffer(Flora.type()));
        pose.pushPose();
        m.head.translateAndRotate(pose);
        pose.scale(1, -1, -1);
        f.line(.022).go(0, .30, -.42);
        for (int i = 0; i < 14; i++) f.push().turn(Axis.ZP, i * 360 / 14.0 + now * 1.4).go(0, .36, 0).blade(.085, i % 2 == 0 ? .46 : .30, i % 2 == 0 ? Flora.SEVEN[i / 2] : Flora.GOLD).pop();
        for (int i = 0; i < 20; i++) f.push().turn(Axis.ZP, i * 18 - now * .8).go(0, .33, 0).box(-.056, -.02, -.02, .056, .02, .02, Flora.GOLD).pop();
        pose.popPose();
        pose.pushPose();
        m.body.translateAndRotate(pose);
        pose.scale(1, -1, -1);
        // A capa abre para tras quando ele corre e balanca parada.
        double speed = Math.min(1, Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 3.2), drop = Math.clamp((p.yo - p.getY()) * 2, -.3, .8);
        for (int row = 0; row < 2; row++) for (int i = 0; i < 5 + row; i++) {
            double x = (i - (4 + row) / 2.0) / 2.5, swing = 9 + 46 * speed + 60 * drop + (4 + 7 * speed) * Math.sin(now * (.13 + .3 * speed) + i * 1.1 + row);
            f.push().go(x * .25, -.02, -.19 - .03 * row).turn(Axis.XP, swing - row * 7).turn(Axis.ZP, 180 + x * (row == 0 ? 15 : 20)).blade(.135, row == 0 ? 1.02 : .84, row == 0 ? Flora.SEVEN[(i * 2 + 4) % 7] : 0xff14142a).pop();
        }
        f.push().go(0, -.22, .22).turn(Axis.YP, 180).line(.015).flower(.14, 6, now * 1.5, Flora.GOLD, Flora.WHITE).pop();
        pose.popPose();
    }

    static void mob(PoseStack pose, MultiBufferSource buffers, ModelPart[] parts, MobFrame f, double now) {
        if (!f.action().equals("jarona")) return;
        double t = now - f.start(), wait = f.contact() - f.start();
        if (t < 1.5 || t > wait + 4) return;
        int color = t >= WHITE_AT[0] && t < wait - 1 ? Flora.WHITE : Flora.alpha(Flora.BLUE, 1 - Pen.ease((t - wait) / 4));
        hull(pose, buffers, parts, .9f, color, false);
        if (color >>> 24 > 200) hull(pose, buffers, parts, 1.4f, Flora.INK, true);
    }

    // ---------------------------------------------------------------- casca
    private static final float[][] HULL = {{-4, -8, -4, 4, 0, 4}, {-4, 0, -2, 4, 12, 2}, {-3, -2, -2, 1, 10, 2}, {-1, -2, -2, 3, 10, 2}, {-2, 0, -2, 2, 12, 2}, {-2, 0, -2, 2, 12, 2}};
    private static final int[][] FACES = {{1, 0, 3, 2}, {4, 5, 6, 7}, {0, 4, 7, 3}, {5, 1, 2, 6}, {3, 7, 6, 2}, {0, 1, 5, 4}};
    private static final float[][] NORMALS = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

    /** Um corpo de caixas um pouco maior que o dele. back = so as faces de tras, que viram uma borda. */
    private static void hull(PoseStack pose, MultiBufferSource buffers, ModelPart[] parts, float more, int color, boolean back) {
        var out = buffers.getBuffer(Flora.type());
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
                if (n.dot(at) > 0 != back) continue;
                for (int q : FACES[f]) out.addVertex(last, c[q][0], c[q][1], c[q][2]).setColor(color);
            }
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- skate
    /** No espaco do modelo: y para baixo, o pe em 24/16. */
    private static void skate(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer p, double now) {
        double[] ride = FloweryAnimation.board(p, now);
        if (ride == null) return;
        double grow = PaperStage.pop(ride[0] / 4), air = ride[1];
        pose.pushPose();
        pose.translate(0, 24 / 16.0, 0);
        pose.scale(1, -1, -1);
        if (air >= 0) {
            // A manobra: o skate da uma volta em torno dele mesmo enquanto o pe sobe.
            double k = Pen.ease((air - 2) / 9);
            pose.translate(0, .10 + .16 * Math.sin(Math.PI * Math.min(1, air / 12)), 0);
            pose.mulPose(Axis.ZP.rotationDegrees((float) (360 * k)));
            pose.mulPose(Axis.XP.rotationDegrees((float) (-16 * Math.sin(Math.PI * Math.min(1, air / 8)))));
        } else pose.mulPose(Axis.ZP.rotationDegrees((float) (3 * Math.sin(now * .35))));
        pose.scale((float) grow, (float) grow, (float) grow);
        board(Flora.of(pose, buffers.getBuffer(Flora.type())).line(.022), now);
        pose.popPose();
    }

    /** O skate com a prancha em cima do zero, comprido em z. */
    static void board(Flora f, double now) {
        f.box(-.17, .07, -.46, .17, .12, .46, 0xff2c62ff);
        for (int s = -1; s <= 1; s += 2) {
            f.push().go(0, .095, s * .46).turn(Axis.XP, s * 24).box(-.165, -.02, s < 0 ? -.17 : 0, .165, .03, s < 0 ? 0 : .17, Flora.SEVEN[2]).pop();
            for (int x = -1; x <= 1; x += 2) f.push().go(x * .12, .035, s * .32).turn(Axis.ZP, 90).turn(Axis.YP, now * 40).prism(.05, .05, -.03, .03, 6, Flora.WHITE).pop();
        }
        f.push().go(0, .125, 0).turn(Axis.XP, 90).line(0).flower(.13, 6, 0, Flora.GOLD, Flora.WHITE).pop();
    }
}
