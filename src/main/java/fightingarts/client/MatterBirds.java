package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.MatterNetwork;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

final class MatterBirds {
    private static final int FLOCK_SIZE = 11;
    private static final int WHITE = 0xffffff;

    private MatterBirds() {}

    static void entry(PoseStack pose, MultiBufferSource buffers, MatterNetwork.Effect effect, double age, Vec3 eye) {
        var out = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        double heading = Math.atan2(effect.end().z, effect.end().x);
        for (int i = 0; i < FLOCK_SIZE; i++) {
            double time = age - i % 5 * .85;
            double leave = 34 + i % 4 * 3.1;
            float alpha = (float)(AttackHotbar.ease(time / 5) * (1 - AttackHotbar.ease((time - 68) / 39)));
            Vec3 current = flight(time, leave, heading, i);
            Vec3 world = effect.point().add(current);
            Vec3 forward = flight(time + .15, leave, heading, i)
                    .subtract(flight(time - .15, leave, heading, i)).normalize();
            double departure = AttackHotbar.ease((time - leave) / 24);
            flyingBird(pose, out, world, forward, eye, i, time, departure, alpha, false);
        }
    }

    static void luminous(PoseStack pose, MultiBufferSource buffers, Vec3 center, Vec3 eye,
                         int owner, double age, double duration) {
        float visible = (float)(AttackHotbar.ease(age / 7) * AttackHotbar.ease((duration - age) / 17));
        if (visible <= .012f) return;
        var out = MatterLightMesh.layer(buffers, MatterClient.texture("white"));
        for (int i = 0; i < FLOCK_SIZE; i++) {
            double rate = .092 + i % 4 * .009;
            double angle = owner * .17 + i * Math.TAU / FLOCK_SIZE + age * rate;
            double radius = 1.9 + i % 5 * .37 + .18 * Math.sin(i + age * .061);
            double rise = age * .062 + i * 1.18;
            Vec3 world = center.add(radius * Math.cos(angle), .72 + i % 5 * .43 + .30 * Math.sin(rise),
                    radius * Math.sin(angle));
            Vec3 forward = new Vec3(-Math.sin(angle), .20 * Math.cos(rise), Math.cos(angle)).normalize();
            flyingBird(pose, out, world, forward, eye, i, age, 0, visible, true);
        }
    }

    private static void flyingBird(PoseStack pose, VertexConsumer out, Vec3 world, Vec3 forward, Vec3 eye,
                                   int index, double time, double departure, float alpha, boolean white) {
        alpha *= (float)AttackHotbar.ease((world.distanceTo(eye) - 1.55) / 1.05);
        if (alpha <= .012f) return;
        float scale = .67f + .088f * (index % 4);
        double cycle = time * (.69 + .036 * (index % 5)) + index * 1.27;
        float flap = (float)((.79 - .48 * departure) * Math.sin(cycle));
        pose.pushPose();
        pose.translate(world.x, world.y, world.z);
        pose.mulPose(Axis.YP.rotation((float)Math.atan2(forward.x, forward.z)));
        pose.mulPose(Axis.XP.rotation((float)-Math.asin(Math.clamp(forward.y, -1, 1))));
        pose.mulPose(Axis.ZP.rotation((float)(-.28 * (1 - departure) + .09 * Math.sin(cycle * .35))));
        pose.scale(scale, scale, scale);
        bird(pose, out, flap, alpha, index % 3, white);
        pose.popPose();
    }

    private static Vec3 flight(double time, double leave, double heading, int index) {
        double orbit = .106 + index % 3 * .009;
        double outwardTime = Math.max(0, time - leave);
        double angle = heading + index * Math.TAU / FLOCK_SIZE
                + orbit * (Math.min(time, leave) + 13 * (1 - Math.exp(-outwardTime / 13)));
        double distance = 1.26 + index % 4 * .36 + .82 * AttackHotbar.ease(time / 22)
                + (.18 + index % 3 * .035) * (outwardTime + 8 * Math.expm1(-outwardTime / 8));
        double height = .48 + index % 5 * .27 + 1.42 * AttackHotbar.ease(time / 29)
                + outwardTime * .065 + .15 * Math.sin(time * .13 + index);
        return new Vec3(distance * Math.cos(angle), height, distance * Math.sin(angle));
    }

    private static void bird(PoseStack pose, VertexConsumer out, float flap, float alpha, int tint, boolean white) {
        int body = white ? WHITE : switch (tint) { case 0 -> 0xd8d8de; case 1 -> 0xb6bdc6; default -> 0xe8e6df; };
        int wing = white ? WHITE : switch (tint) { case 0 -> 0xa4a9b5; case 1 -> 0x7e8b9b; default -> 0xc3beb4; };
        box(pose, out, -.087, -.065, -.22, .087, .073, .17, alpha, body);
        box(pose, out, -.070, -.080, .005, .070, -.043, .18, alpha, white ? WHITE : 0xe7e7e7);
        box(pose, out, -.065, -.026, .135, .065, .103, .265, alpha, body);
        box(pose, out, -.026, -.004, .261, .026, .034, .324, alpha, white ? WHITE : 0xb59b7d);
        if (!white) box(pose, out, -.069, .037, .214, .069, .062, .241, alpha, 0x373b43);
        box(pose, out, -.105, -.036, -.339, .105, .003, -.18, alpha, wing);
        for (int side : new int[]{-1, 1}) {
            pose.pushPose();
            pose.translate(side * .066, .028, .025);
            if (side < 0) pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.mulPose(Axis.ZP.rotation(flap));
            float back = -side;
            double innerLow = Math.min(-.165 * side, .085 * side), innerHigh = Math.max(-.165 * side, .085 * side);
            box(pose, out, 0, -.023, innerLow, .222, .037, innerHigh, alpha, body);
            pose.translate(.214, 0, 0);
            pose.mulPose(Axis.ZP.rotation(-.28f - .42f * flap));
            pose.mulPose(Axis.YP.rotation(.22f * side));
            for (int feather = 0; feather < 4; feather++) {
                double length = .252 - feather * .049;
                double z = (.049 - feather * .045) * side;
                box(pose, out, 0, -.014, Math.min(z, z + .047 * back),
                        length, .013, Math.max(z, z + .047 * back), alpha, wing);
            }
            pose.popPose();
        }
    }

    private static void box(PoseStack pose, VertexConsumer out, double x, double y, double z,
                            double x2, double y2, double z2, float alpha, int rgb) {
        MatterLightMesh.box(pose, out, new Vec3(x, y, z), new Vec3(x2, y2, z2), alpha, rgb);
    }
}
