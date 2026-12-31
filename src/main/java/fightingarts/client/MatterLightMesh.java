package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Unshaded material that writes depth before the clouds and distant weather. */
final class MatterLightMesh {
    // In the entity pass, full block light turns pale feathers into a single white surface.
    // Particle effects drawn after composition still use their original emissive values.
    private static int modelLight = LightTexture.FULL_BRIGHT;

    static void beginModel() {
        modelLight = ShaderFrame.active() ? LightTexture.pack(10, 15) : LightTexture.FULL_BRIGHT;
    }

    static void endModel() { modelLight = LightTexture.FULL_BRIGHT; }

    private MatterLightMesh() {}

    static VertexConsumer layer(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(RenderType.text(texture));
    }

    static void vertex(PoseStack pose, VertexConsumer out, Vec3 v, float u, float t, float opacity, int rgb) {
        int alpha = Math.round(opacity * 255);
        MatterCloudPass.vertex(pose, v, u, t, rgb, alpha);
        out.addVertex(pose.last(), (float)v.x, (float)v.y, (float)v.z)
                .setColor(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha)
                .setUv(u, t).setLight(modelLight);
    }

    static void quad(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float opacity, int rgb) {
        vertex(pose, out, a, 0, 1, opacity, rgb);
        vertex(pose, out, b, 1, 1, opacity, rgb);
        vertex(pose, out, c, 1, 0, opacity, rgb);
        vertex(pose, out, d, 0, 0, opacity, rgb);
    }

    static void box(PoseStack pose, VertexConsumer out, Vec3 low, Vec3 high, float opacity, int rgb) {
        box(pose, out, low, high, opacity, rgb, false);
    }

    static void reliefBox(PoseStack pose, VertexConsumer out, Vec3 low, Vec3 high) {
        box(pose, out, low, high, 1, 0xffffff, true);
    }

    private static void box(PoseStack pose, VertexConsumer out, Vec3 low, Vec3 high, float opacity, int rgb, boolean shaded) {
        Vec3 a = low, b = new Vec3(high.x, low.y, low.z), c = new Vec3(high.x, high.y, low.z), d = new Vec3(low.x, high.y, low.z);
        Vec3 e = new Vec3(low.x, low.y, high.z), f = new Vec3(high.x, low.y, high.z), g = high, h = new Vec3(low.x, high.y, high.z);
        quad(pose,out,b,a,d,c,opacity,shaded ? 0xfcfcfc : rgb);
        quad(pose,out,a,e,h,d,opacity,shaded ? 0xe7e7e7 : rgb);
        quad(pose,out,f,b,c,g,opacity,shaded ? 0xf0f0f0 : rgb);
        quad(pose,out,a,b,f,e,opacity,rgb);
        quad(pose,out,h,g,c,d,opacity,shaded ? 0xdadada : rgb);
        quad(pose,out,e,f,g,h,opacity,shaded ? 0xf5f5f5 : rgb);
    }
}
