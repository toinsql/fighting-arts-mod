package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/** Articulated hands and shaped gauntlets. */
final class MatterModels {
    private static final int PEARL = 0xfffaff, SHADE = 0xc9bfd8, EDGE = 0xe0d7ec;

    private MatterModels() {}

    static void hand(PoseStack pose, MultiBufferSource buffers, double curl, int handedness, float alpha) {
        var out = EnxadaMesh.layer(buffers, MatterClient.texture("pearl"));
        pose.pushPose();
        pose.scale(handedness, 1, 1);
        box(pose, out, -.18,.02,-.14, .18,.48,.18, alpha);
        box(pose, out, -.31,.32,-.20, .31,.85,.21, alpha);
        box(pose, out, -.23,.48,.12, .27,.76,.24, alpha);
        for (int i = 0; i < 4; i++) {
            double length = switch (i) {
                case 0 -> .64;
                case 1 -> .74;
                case 2 -> .66;
                default -> .49;
            };
            double width = i == 3 ? .125 : .145;
            pose.pushPose();
            pose.translate(-.235 + i * .157, .78, .01);
            pose.mulPose(Axis.ZP.rotationDegrees(12 - i * 8));
            pose.mulPose(Axis.XP.rotationDegrees((float)(10 + curl * (35 + i * 7))));
            digit(pose, out, length, width, curl, alpha);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(-.26,.45,.08);
        pose.mulPose(Axis.ZP.rotationDegrees((float)(48 - curl * 20)));
        pose.mulPose(Axis.XP.rotationDegrees((float)(19 + curl * 36)));
        digit(pose, out, .5, .184, curl * .75, alpha);
        pose.popPose();
        pose.popPose();
    }

    private static void digit(PoseStack pose, VertexConsumer out, double length, double width, double curl, float alpha) {
        double base = length * .43, middle = length * .32;
        box(pose, out, -width / 2,0,-width * .56, width / 2,base + .026,width * .56, alpha);
        pose.translate(0,base,0);
        pose.mulPose(Axis.XP.rotationDegrees((float)(8 + curl * 41)));
        box(pose, out, -width * .44,0,-width * .49,width * .44,middle + .026,width * .49, alpha);
        pose.translate(0,middle,0);
        pose.mulPose(Axis.XP.rotationDegrees((float)(8 + curl * 24)));
        box(pose, out, -width * .37,0,-width * .40,width * .37,length - base - middle,width * .40, alpha);
    }

    static void gauntlet(PoseStack pose, MultiBufferSource buffers, double width) {
        var out = EnxadaMesh.layer(buffers, MatterClient.texture("pearl"));
        box(pose, out, -width,.43,-.134,width,.626,.135, .99f);
        box(pose, out, -width * .84,.614,-.113,width * .84,.666,.115, .96f);
        box(pose, out, -width * 1.07,.408,-.14,width * 1.07,.463,.14, .95f);
        box(pose, out, -width * .73,.489,-.156,width * .73,.581,-.132, .94f);
    }

    static void box(PoseStack pose, VertexConsumer out, double x, double y, double z,
                            double xx, double yy, double zz, float alpha) {
        var a = new Vec3(x,y,z);
        var b = new Vec3(xx,y,z);
        var c = new Vec3(xx,yy,z);
        var d = new Vec3(x,yy,z);
        var e = new Vec3(x,y,zz);
        var f = new Vec3(xx,y,zz);
        var g = new Vec3(xx,yy,zz);
        var h = new Vec3(x,yy,zz);
        EnxadaMesh.quad(pose,out,b,a,d,c,alpha,PEARL);
        EnxadaMesh.quad(pose,out,a,e,h,d,alpha,SHADE);
        EnxadaMesh.quad(pose,out,f,b,c,g,alpha,EDGE);
        EnxadaMesh.quad(pose,out,a,b,f,e,alpha,SHADE);
        EnxadaMesh.quad(pose,out,h,g,c,d,alpha,PEARL);
        EnxadaMesh.quad(pose,out,e,f,g,h,alpha,EDGE);
    }

}
