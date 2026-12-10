package fightingarts.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

final class MatterBloom {
    private static final WorldBloom BLOOM = new WorldBloom("fightingarts:matter_composite", 3f);

    private MatterBloom() {}

    static boolean bindMask(RenderTarget scene) {
        return BLOOM.bindMask(scene);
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
        BLOOM.composite(scene);
    }

    private static void eyeMask(RenderLevelStageEvent event, RenderTarget scene,
                                MultiBufferSource.BufferSource buffers) {
        // Expressions flushes its eyelids after LevelRenderer returns.
        if (!BLOOM.resumeMask(scene)) return;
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

    static void reload() {
        BLOOM.reload();
    }

    static void release() {
        BLOOM.release();
    }
}
