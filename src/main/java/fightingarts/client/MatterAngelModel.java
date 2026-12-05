package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/** Individual feather volumes, the angel's alabaster body and rings of sculpted eyes. */
final class MatterAngelModel {
    private static final Vec3 BACK = new Vec3(0, 0, 1);
    private static final int PEARL = 0xffffff, SLATE = 0xdedede, SILVER = 0xeeeeee, IRIS = 0x555555;
    private static final List<Feather> WING = createWing();

    private MatterAngelModel() {}

    private static List<Feather> createWing() {
        var result = new ArrayList<Feather>();
        for (int i = 0; i < 10; i++) {
            double t = i / 9.0;
            result.add(feather(new Vec3(.09 + t * .66, -.02 - .30 * t, -.004),
                    new Vec3(.21 + 1.09 * t, .63 - 1.30 * t, .11 + .27 * t),
                    .095 - .036 * t, .095 - .024 * t, .034, 0));
        }
        for (int i = 0; i < 8; i++) {
            double t = i / 7.0;
            result.add(feather(new Vec3(.06 + t * .69, -.03 - .29 * t, -.044),
                    new Vec3(.25 + .94 * t, .46 - .95 * t, .09 + .15 * t),
                    .093 - .035 * t, .081, .032, 1));
        }
        for (int i = 0; i < 7; i++) {
            double t = i / 6.0;
            result.add(feather(new Vec3(.035 + t * .64, -.04 - .25 * t, .01 + t * .09),
                    new Vec3(.25 + .68 * t, .25 - .62 * t, .20 + .16 * t),
                    .082 - .027 * t, .055, .022, 2));
        }
        return List.copyOf(result);
    }

    private static Feather feather(Vec3 root, Vec3 tip, double width, double camber, double depth, int layer) {
        Vec3 axis = tip.subtract(root).normalize();
        Vec3 side = axis.cross(BACK).normalize();
        Vec3 face = side.cross(axis).normalize();
        double[] station = {0, .17, .38, .63, .84, 1};
        double[] profile = {.26, .68, 1, .92, .62, .025};
        var tube = new Vec3[station.length][4];
        for (int i = 0; i < station.length; i++) {
            double t = station[i];
            double curve = Math.sin(Math.PI * t);
            Vec3 c = root.lerp(tip, t).add(face.scale(camber * curve)).add(side.scale(.044 * curve));
            tube[i][0] = c.add(side.scale(-width * profile[i]));
            tube[i][1] = c.add(face.scale(depth * profile[i]));
            tube[i][2] = c.add(side.scale(width * profile[i]));
            tube[i][3] = c.add(face.scale(-depth * profile[i]));
        }
        var panels = new ArrayList<Panel>();
        int[] tint = {SILVER, PEARL, SLATE, 0xf7f7f7};
        for (int i = 1; i < station.length; i++) {
            for (int faceIndex = 0; faceIndex < 4; faceIndex++) {
                int next = (faceIndex + 1) % 4;
                panels.add(new Panel(tube[i - 1][faceIndex], tube[i - 1][next], tube[i][next],
                        tube[i][faceIndex], (float)station[i - 1], (float)station[i], tint[faceIndex]));
            }
        }
        panels.add(new Panel(tube[0][0], tube[0][3], tube[0][2], tube[0][1], 0, .03f, SLATE));
        panels.add(new Panel(tube[5][0], tube[5][1], tube[5][2], tube[5][3], .98f, 1, PEARL));
        return new Feather(List.copyOf(panels), layer);
    }

    static void wing(PoseStack pose, MultiBufferSource buffers, int side, double size,
                     boolean angel, boolean detail, double clock) {
        pose.pushPose();
        pose.scale((float)(side * size), (float)size, (float)size);
        var material = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        for (int i = 0; i < WING.size(); i++) {
            Feather feather = WING.get(i);
            if (!detail && feather.layer != 0 && (i & 1) == 0) continue;
            for (Panel panel : feather.panels)
                panel.draw(pose, material, 1);
        }
        if (angel) {
            int count = detail ? 5 : 3;
            for (int i = 0; i < count; i++) {
                double t = i / (double)(count - 1);
                pose.pushPose();
                pose.translate(.28 + .61 * t, .13 - .45 * t, .167 + t * .205);
                pose.mulPose(Axis.YP.rotationDegrees((float)(-20 + 42 * t)));
                pose.mulPose(Axis.ZP.rotationDegrees((float)(-17 - 12 * t)));
                if (side < 0) pose.scale(-1, 1, 1);
                eye(pose, buffers, .094 + .014 * Math.sin(clock * .08 + i * 1.4));
                pose.popPose();
            }
        }
        pose.popPose();
    }

    static void guardian(PoseStack pose, MultiBufferSource buffers, PlayerModel<AbstractClientPlayer> model,
                         double time, boolean detail) {
        var armor = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        pose.pushPose();
        model.head.translateAndRotate(pose);
        MatterLightMesh.reliefBox(pose, armor, new Vec3(-.286,-.535,-.286), new Vec3(.286,.035,.286));
        pose.popPose();
        pose.pushPose();
        model.body.translateAndRotate(pose);
        MatterLightMesh.reliefBox(pose, armor, new Vec3(-.298,-.04,-.186), new Vec3(.298,.773,.186));
        pose.translate(0, -.27, .03);
        for (int i = 0; i < 3; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float)(time * (i == 1 ? -2.9 : 2.5) + i * 61)));
            pose.mulPose(Axis.XP.rotationDegrees(i * 53 - 47));
            orbit(pose, buffers, 1.03 + i * .18, time, i, detail);
            pose.popPose();
        }
        pose.translate(0, -.94 + .047 * Math.sin(time * .18), .03);
        pose.mulPose(Axis.YP.rotationDegrees((float)(6 * Math.sin(time * .062))));
        head(pose, buffers);
        pose.popPose();
        armor = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        for (var arm : List.of(model.leftArm, model.rightArm)) {
            pose.pushPose();
            arm.translateAndRotate(pose);
            double center = arm == model.leftArm ? .055 : -.055;
            MatterLightMesh.reliefBox(pose, armor, new Vec3(center-.17,-.18,-.166), new Vec3(center+.17,.664,.166));
            pose.popPose();
        }
        for (var leg : List.of(model.leftLeg, model.rightLeg)) {
            pose.pushPose();
            leg.translateAndRotate(pose);
            MatterLightMesh.reliefBox(pose, armor, new Vec3(-.158,-.032,-.163), new Vec3(.158,.776,.163));
            pose.popPose();
        }
    }

    private static void head(PoseStack pose, MultiBufferSource buffers) {
        var out = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        MatterLightMesh.reliefBox(pose, out, new Vec3(-.34,-.35,-.33), new Vec3(.34,.33,.33));
        for (int side : new int[]{-1, 1}) {
            double x = side * .142;
            MatterLightMesh.box(pose, out, new Vec3(x-.077,-.100,-.337), new Vec3(x+.077,-.029,-.329), 1, SLATE);
            MatterLightMesh.box(pose, out, new Vec3(x-.064,-.089,-.349), new Vec3(x+.064,-.040,-.337), 1, 0xffffff);
            MatterVisuals.emitEye(pose, new Vec3(x, -.0645, -.351), 1);
        }
    }

    private static void orbit(PoseStack pose, MultiBufferSource buffers, double radius, double time,
                              int ring, boolean detail) {
        var out = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        int sides = detail ? 40 : 24;
        for (int i = 0; i < sides; i++) {
            double a = i * (Math.TAU / sides), b = (i + 1) * (Math.TAU / sides);
            Vec3 p = new Vec3(Math.cos(a), 0, Math.sin(a)), q = new Vec3(Math.cos(b), 0, Math.sin(b));
            Vec3 outerA = p.scale(radius + .045), outerB = q.scale(radius + .045);
            Vec3 innerA = p.scale(radius - .038), innerB = q.scale(radius - .038);
            MatterLightMesh.quad(pose, out, outerA.add(0,-.025,0), outerB.add(0,-.025,0),
                    outerB.add(0,.025,0), outerA.add(0,.025,0), 1, SILVER);
            MatterLightMesh.quad(pose, out, outerA.add(0,-.025,0), innerA.add(0,-.025,0),
                    innerB.add(0,-.025,0), outerB.add(0,-.025,0), 1, PEARL);
            MatterLightMesh.quad(pose, out, outerB.add(0,.025,0), innerB.add(0,.025,0),
                    innerA.add(0,.025,0), outerA.add(0,.025,0), 1, SLATE);
            MatterLightMesh.quad(pose, out, innerB.add(0,-.025,0), innerA.add(0,-.025,0),
                    innerA.add(0,.025,0), innerB.add(0,.025,0), 1, SILVER);
        }
        int count = detail ? (ring == 1 ? 8 : 6) : 4;
        for (int i = 0; i < count; i++) {
            double a = i * Math.TAU / count + ring * .29;
            pose.pushPose();
            pose.translate(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            pose.mulPose(Axis.YP.rotationDegrees((float)(90 - Math.toDegrees(a))));
            eye(pose, buffers, (.104 + .014 * Math.cos(time * .15 + i)) * (ring == 1 ? 1.12 : 1));
            pose.popPose();
        }
    }

    static void eye(PoseStack pose, MultiBufferSource buffers, double r) {
        var material = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        lens(pose, material, r * 1.27, r * .77, .014, r * .40, SILVER, .98f);
        lens(pose, material, r * 1.13, r * .66, r * .23, r * .36, PEARL, 1);
        lens(pose, material, r * .53, r * .55, r * .57, r * .17, IRIS, 1);
        lens(pose, material, r * .34, r * .38, r * .735, r * .12, 0x16142a, 1);
        pose.pushPose();
        pose.translate(-r * .108, -r * .105, r * .80);
        lens(pose, material, r * .107, r * .12, .01, r * .055, PEARL, 1);
        pose.popPose();
    }

    private static void lens(PoseStack pose, VertexConsumer out, double rx, double ry, double z,
                             double swell, int color, float alpha) {
        for (int band = 0; band < 3; band++) {
            double t0 = band / 3.0, t1 = (band + 1) / 3.0;
            double z0 = z + swell * Math.sqrt(1 - t0 * t0), z1 = z + swell * Math.sqrt(1 - t1 * t1);
            for (int i = 0; i < 16; i++) {
                double a = i * Math.TAU / 16, b = (i + 1) * Math.TAU / 16;
                MatterLightMesh.quad(pose, out, new Vec3(Math.cos(a)*rx*t0,Math.sin(a)*ry*t0,z0),
                        new Vec3(Math.cos(a)*rx*t1,Math.sin(a)*ry*t1,z1),
                        new Vec3(Math.cos(b)*rx*t1,Math.sin(b)*ry*t1,z1),
                        new Vec3(Math.cos(b)*rx*t0,Math.sin(b)*ry*t0,z0), alpha, color);
            }
        }
    }

    private record Feather(List<Panel> panels, int layer) {}
    private record Panel(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float v, float next, int tint) {
        void draw(PoseStack pose, VertexConsumer out, float alpha) {
            MatterLightMesh.vertex(pose, out, a, 0, v, alpha, tint);
            MatterLightMesh.vertex(pose, out, b, 1, v, alpha, tint);
            MatterLightMesh.vertex(pose, out, c, 1, next, alpha, tint);
            MatterLightMesh.vertex(pose, out, d, 0, next, alpha, tint);
        }
    }
}
