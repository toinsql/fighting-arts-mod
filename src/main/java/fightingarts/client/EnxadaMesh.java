package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

final class EnxadaMesh {
    static final Vec3 UP = new Vec3(0, 1, 0);

    private EnxadaMesh() {}

    static VertexConsumer layer(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(RenderType.entityTranslucentEmissive(texture, false));
    }

    static void quad(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float alpha, int color) {
        vertex(pose, out, a, 0, 1, alpha, color);
        vertex(pose, out, b, 1, 1, alpha, color);
        vertex(pose, out, c, 1, 0, alpha, color);
        vertex(pose, out, d, 0, 0, alpha, color);
    }

    static void vertex(PoseStack pose, VertexConsumer out, Vec3 point, float u, float v, float alpha, int color) {
        out.addVertex(pose.last(), (float)point.x, (float)point.y, (float)point.z)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, (int)(255 * Math.clamp(alpha, 0, 1)))
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(pose.last(), 0, 1, 0);
    }

    static void box(PoseStack pose, MultiBufferSource buffers, ResourceLocation sides, ResourceLocation front,
                    Vec3 from, Vec3 to, float alpha, int color) {
        var a = new Vec3(from.x, from.y, from.z);
        var b = new Vec3(to.x, from.y, from.z);
        var c = new Vec3(to.x, to.y, from.z);
        var d = new Vec3(from.x, to.y, from.z);
        var e = new Vec3(from.x, from.y, to.z);
        var f = new Vec3(to.x, from.y, to.z);
        var g = new Vec3(to.x, to.y, to.z);
        var h = new Vec3(from.x, to.y, to.z);
        var out = layer(buffers, sides);
        quad(pose, out, b, a, d, c, alpha, color);
        quad(pose, out, a, e, h, d, alpha, color);
        quad(pose, out, f, b, c, g, alpha, color);
        quad(pose, out, a, b, f, e, alpha, color);
        quad(pose, out, h, g, c, d, alpha, color);
        quad(pose, front.equals(sides) ? out : layer(buffers, front), e, f, g, h, alpha, color);
    }

    static void stem(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture,
                     Vec3 start, Vec3 end, double startRadius, double endRadius, float alpha, int color) {
        Vec3 forward = end.subtract(start).normalize();
        if (forward.lengthSqr() < .005) return;
        Vec3 side = forward.cross(Math.abs(forward.y) > .9 ? new Vec3(1, 0, 0) : UP).normalize();
        Vec3 up = forward.cross(side);
        var out = layer(buffers, texture);
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2;
            Vec3 a = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            Vec3 b = side.scale(-Math.sin(angle)).add(up.scale(Math.cos(angle)));
            quad(pose, out, start.add(a.scale(startRadius)), start.add(b.scale(startRadius)),
                    end.add(b.scale(endRadius)), end.add(a.scale(endRadius)), alpha, color);
        }
    }
}
