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
import org.lwjgl.opengl.GL11;

/** Depth-tested emitter mask and two half-resolution blur passes. */
final class WorldBloom {
    private TextureTarget mask, horizontal, vertical;
    private EffectInstance blur, composite;
    private boolean pending, unavailable;

    private final String compositeShader;
    private final float radius;

    WorldBloom(String compositeShader, float radius) {
        this.compositeShader = compositeShader;
        this.radius = radius;
    }

    boolean bindMask(RenderTarget scene) {
        if (unavailable) return false;
        if (mask == null || mask.width != scene.width || mask.height != scene.height) {
            try {
                resize(scene.width, scene.height);
            } catch (IOException | RuntimeException error) {
                reload();
                unavailable = true;
                LogUtils.getLogger().warn("World bloom could not initialize", error);
                return false;
            }
        }
        mask.clear(Minecraft.ON_OSX);
        mask.copyDepthFrom(scene);
        mask.bindWrite(true);
        pending = true;
        return true;
    }

    void composite(RenderTarget scene) {
        if (!pending) return;
        pending = false;
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        try {
            blur.safeGetUniform("Direction").set(radius / mask.width, 0);
            pass(blur, mask, horizontal);
            blur.safeGetUniform("Direction").set(0, radius / mask.height);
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

    boolean resumeMask(RenderTarget scene) {
        if (!pending) return bindMask(scene);
        mask.copyDepthFrom(scene);
        mask.bindWrite(true);
        return true;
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

    private void resize(int width, int height) throws IOException {
        var assets = Minecraft.getInstance().getResourceManager();
        if (blur == null) blur = new EffectInstance(assets, "fightingarts:matter_blur");
        if (composite == null) composite = new EffectInstance(assets, compositeShader);
        release();
        mask = target(width, height, true);
        horizontal = target(Math.max(1, width / 2), Math.max(1, height / 2), false);
        vertical = target(horizontal.width, horizontal.height, false);
    }

    private TextureTarget target(int width, int height, boolean depth) {
        var target = new TextureTarget(width, height, depth, Minecraft.ON_OSX);
        target.setClearColor(0, 0, 0, 0);
        target.setFilterMode(GL11.GL_LINEAR);
        return target;
    }

    void reload() {
        release();
        if (blur != null) blur.close();
        if (composite != null) composite.close();
        blur = composite = null;
        unavailable = false;
    }

    void release() {
        pending = false;
        if (mask != null) mask.destroyBuffers();
        if (horizontal != null) horizontal.destroyBuffers();
        if (vertical != null) vertical.destroyBuffers();
        mask = horizontal = vertical = null;
    }
}
