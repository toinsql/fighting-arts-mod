package fightingarts.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;

/** Depth-tested emitter mask and two half-resolution blur passes. */
final class MatterBloom {
    private static TextureTarget mask, horizontal, vertical;
    private static EffectInstance blur, composite;
    private static boolean pending, unavailable;

    private MatterBloom() {}

    static boolean bindMask(RenderTarget scene) {
        if (unavailable) return false;
        if (mask == null || mask.width != scene.width || mask.height != scene.height) {
            try {
                resize(scene.width, scene.height);
            } catch (IOException | RuntimeException error) {
                reload();
                unavailable = true;
                LogUtils.getLogger().warn("Matter bloom could not initialize", error);
                return false;
            }
        }
        mask.clear(Minecraft.ON_OSX);
        mask.copyDepthFrom(scene);
        mask.bindWrite(true);
        pending = true;
        return true;
    }

    static void composite(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        var client = Minecraft.getInstance();
        var scene = client.getMainRenderTarget();
        try {
            if (MatterEyesMaterial.hasEmitters())
                eyeMask(event, scene, client.renderBuffers().bufferSource());
        } finally {
            MatterEyesMaterial.clearEmitters();
        }
        if (!pending) return;
        pending = false;
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        try {
            blur.safeGetUniform("Direction").set(3f / mask.width, 0);
            pass(blur, mask, horizontal);
            blur.safeGetUniform("Direction").set(0, 1.5f / horizontal.height);
            pass(blur, horizontal, vertical);
            pass(composite, vertical, scene);
        } finally {
            scene.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    private static void eyeMask(RenderLevelStageEvent event, RenderTarget scene,
                                MultiBufferSource.BufferSource buffers) {
        // Expressions flushes its eyelids after LevelRenderer returns.
        if (pending) {
            mask.copyDepthFrom(scene);
            mask.bindWrite(true);
        } else if (!bindMask(scene)) {
            return;
        }
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix().mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        try {
            MatterEyesMaterial.drawEmitters(buffers);
            buffers.endBatch();
        } finally {
            scene.bindWrite(true);
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }

    private static void pass(EffectInstance shader, RenderTarget from, RenderTarget to) {
        shader.setSampler("DiffuseSampler", from::getColorTextureId);
        to.bindWrite(true);
        shader.apply();
        try {
            var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            quad.addVertex(-1, -1, 0);
            quad.addVertex(1, -1, 0);
            quad.addVertex(1, 1, 0);
            quad.addVertex(-1, 1, 0);
            BufferUploader.draw(quad.buildOrThrow());
        } finally {
            shader.clear();
        }
    }

    private static void resize(int width, int height) throws IOException {
        var assets = Minecraft.getInstance().getResourceManager();
        if (blur == null) blur = new EffectInstance(assets, "fightingarts:matter_blur");
        if (composite == null) composite = new EffectInstance(assets, "fightingarts:matter_composite");
        release();
        mask = target(width, height, true);
        horizontal = target(Math.max(1, width / 2), Math.max(1, height / 2), false);
        vertical = target(horizontal.width, horizontal.height, false);
    }

    private static TextureTarget target(int width, int height, boolean depth) {
        var target = new TextureTarget(width, height, depth, Minecraft.ON_OSX);
        target.setClearColor(0, 0, 0, 0);
        target.setFilterMode(GL11.GL_LINEAR);
        return target;
    }

    static void reload() {
        release();
        if (blur != null) blur.close();
        if (composite != null) composite.close();
        blur = composite = null;
        unavailable = false;
    }

    static void release() {
        pending = false;
        if (mask != null) mask.destroyBuffers();
        if (horizontal != null) horizontal.destroyBuffers();
        if (vertical != null) vertical.destroyBuffers();
        mask = horizontal = vertical = null;
    }
}
