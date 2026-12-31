package fightingarts.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Replays feathers and the angel shell with terrain depth when they intersect the cloud layer. */
final class MatterCloudPass {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int LIMIT = 65536;
    private static final float[] DATA = new float[LIMIT * 5];
    private static final int[] COLORS = new int[LIMIT];
    private static final Vector3f POINT = new Vector3f();
    private static final Matrix4f WORLD_VIEW = new Matrix4f();
    private static TextureTarget depth;
    private static int used;
    private static boolean recording, prepared;

    private MatterCloudPass() {}

    static void begin(AbstractClientPlayer player) {
        recording = !ShaderFrame.active() && MC.level != null && MC.options.getCloudsType() != CloudStatus.OFF
                && Math.abs(player.getY() + 1.3 - MC.level.effects().getCloudHeight()) < 6;
        if (recording) WORLD_VIEW.set(RenderSystem.getModelViewMatrix());
    }

    static void end() { recording = false; }

    static void vertex(PoseStack pose, Vec3 position, float u, float v, int rgb, int alpha) {
        if (!recording || used >= LIMIT) return;
        int cell = used * 5;
        pose.last().pose().transformPosition(POINT.set((float)position.x, (float)position.y, (float)position.z));
        DATA[cell] = POINT.x;
        DATA[cell + 1] = POINT.y;
        DATA[cell + 2] = POINT.z;
        DATA[cell + 3] = u;
        DATA[cell + 4] = v;
        COLORS[used++] = rgb | alpha << 24;
    }

    static void render(RenderLevelStageEvent event) {
        if (used == 0) return;
        if (ShaderFrame.active()) { used = 0; prepared = recording = false; return; }
        var main = MC.getMainRenderTarget();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && used > 0) {
            if (depth == null || depth.width != main.width || depth.height != main.height) {
                if (depth != null) depth.destroyBuffers();
                depth = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            }
            depth.copyDepthFrom(main);
            var particles = event.getLevelRenderer().getParticlesTarget();
            (particles == null ? main : particles).bindWrite(false);
            prepared = true;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        try {
            if (!prepared || used == 0) return;
            main.copyDepthFrom(depth);
            main.bindWrite(false);
            var view = RenderSystem.getModelViewStack();
            view.pushMatrix().set(WORLD_VIEW);
            RenderSystem.applyModelViewMatrix();
            try {
                var buffers = MC.renderBuffers().bufferSource();
                var material = RenderType.text(MatterClient.texture("white"));
                var out = buffers.getBuffer(material);
                for (int i = 0; i < used; i++) {
                    int cell = i * 5, argb = COLORS[i];
                    out.addVertex(DATA[cell], DATA[cell + 1], DATA[cell + 2]).setColor(argb)
                            .setUv(DATA[cell + 3], DATA[cell + 4]).setLight(LightTexture.FULL_BRIGHT);
                }
                buffers.endBatch(material);
            } finally {
                view.popMatrix();
                RenderSystem.applyModelViewMatrix();
            }
        } finally {
            used = 0;
            prepared = false;
        }
    }

    static void clear() {
        used = 0;
        prepared = false;
        recording = false;
        if (depth != null) {
            depth.destroyBuffers();
            depth = null;
        }
    }
}
