package fightingarts.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import fightingarts.CombatFeedback.Cue;
import fightingarts.CombatFeedback.Kind;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** What bends the picture around a blow or a dash while the scene goes on. The drawings of a blow are in {@link ImpactFrames}. */
final class CombatScreenPass {
    private static TextureTarget copy;
    private static EffectInstance shader;
    private static boolean unavailable;

    private CombatScreenPass() {}

    static void render(Cue cue, float gain) {
        if (unavailable) return;
        var mc = Minecraft.getInstance();
        var scene = mc.getMainRenderTarget();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        try {
            composite(mc, scene, cue, gain);
        } catch (IOException | RuntimeException error) {
            release();
            unavailable = true;
            LogUtils.getLogger().warn("Combat screen pass unavailable", error);
        } finally {
            scene.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    /** Where a blow is on the screen, from 0 to 1, and which way it goes there. */
    record Place(double x, double y, double dx, double dy) {}

    static Place place(Cue cue, float aspect) {
        var mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 right = new Vec3(camera.getLeftVector()).scale(-1);
        Vec3 up = new Vec3(camera.getUpVector());
        Vec3 offset = cue.point().subtract(camera.getPosition());
        double depth = Math.max(1, offset.dot(new Vec3(camera.getLookVector())));
        double half = Math.tan(Math.toRadians(mc.options.fov().get()) / 2);
        return new Place(Math.clamp(.5 + offset.dot(right) / (depth * 2 * half * aspect), .12, .88),
                Math.clamp(.5 + offset.dot(up) / (depth * 2 * half), .12, .88), cue.direction().dot(right), cue.direction().dot(up));
    }

    private static void composite(Minecraft mc, RenderTarget scene, Cue cue, float gain) throws IOException {
        if (shader == null) shader = new EffectInstance(mc.getResourceManager(), "fightingarts:combat_screen");
        if (copy == null || copy.width != scene.width || copy.height != scene.height) {
            if (copy != null) copy.destroyBuffers();
            copy = new TextureTarget(scene.width, scene.height, false, Minecraft.ON_OSX);
            copy.setFilterMode(GL11.GL_LINEAR);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, scene.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, scene.width, scene.height, 0, 0, copy.width, copy.height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        scene.bindWrite(true);
        float aspect = (float)scene.width / scene.height;
        var seen = place(cue, aspect);
        shader.setSampler("DiffuseSampler", copy::getColorTextureId);
        shader.safeGetUniform("Center").set((float)seen.x, (float)seen.y);
        shader.safeGetUniform("Direction").set((float)seen.dx, (float)seen.dy);
        shader.safeGetUniform("Mode").set(cue.kind() == Kind.DASH_START ? 2f : 0f);
        shader.safeGetUniform("Gain").set(gain);
        shader.safeGetUniform("Aspect").set(aspect);
        shader.apply();
        try {
            quad();
        } finally {
            shader.clear();
        }
    }

    static void quad() {
        var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad.addVertex(-1, -1, 0);
        quad.addVertex(1, -1, 0);
        quad.addVertex(1, 1, 0);
        quad.addVertex(-1, 1, 0);
        BufferUploader.draw(quad.buildOrThrow());
    }

    static void reload() {
        release();
        unavailable = false;
    }

    static void release() {
        if (copy != null) copy.destroyBuffers();
        if (shader != null) shader.close();
        copy = null;
        shader = null;
    }
}
