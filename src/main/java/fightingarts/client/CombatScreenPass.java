package fightingarts.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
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
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

final class CombatScreenPass {
    private static TextureTarget copy;
    private static TextureTarget frozen;
    private static long frozenSequence = Long.MIN_VALUE;
    private static EffectInstance shader;
    private static boolean unavailable;

    private CombatScreenPass() {}

    /** Seconds that the frames of the silence last: the cut in black, the same turned to light, and the cut again. */
    static final double SILENCE = .24;
    private static long opened;
    private static int still = -1;

    /** Which of the three pictures of the silence is due. They change in the rhythm of drawn frames, not of the machine. */
    private static int still(Cue cue) {
        if (cue.kind() != Kind.SILENCE || frozenSequence != cue.sequence()) return 0;
        return Math.min(2, (int) ((System.nanoTime() - opened) * 1e-9 / (SILENCE / 3)));
    }

    static boolean holding(long sequence) {
        return frozen != null && frozenSequence == sequence;
    }

    static void render(Cue cue, float gain, boolean frame) {
        var mc = Minecraft.getInstance();
        var scene = mc.getMainRenderTarget();
        if (frame && holding(cue.sequence())) {
            int due = still(cue);
            if (due == still || due == 0) {
                blit(frozen, scene);
                scene.bindWrite(true);
                return;
            }
        }
        Palette palette = cue.kind() == Kind.SILENCE ? (still(cue) == 1 ? new Palette(0xfff2f4ff, 0xff2a0f63) : new Palette(0xff07041a, 0xffcdb8ff)) : cue.style()==fightingarts.StyleId.SONDA ? new Palette(0xff06151c, 0xffe6fff4) : cue.style()==fightingarts.StyleId.QUILHA ? new Palette(0xff170b0c, 0xffffe4ce) : cue.style()==fightingarts.StyleId.FAROL ? new Palette(0xff21140b, 0xfffff5d0) : cue.style()==fightingarts.StyleId.SEDA ? new Palette(0xff14060c, 0xfff9c0c1) : cue.style()==fightingarts.StyleId.NEVE ? new Palette(0xff141522, 0xfff5f7ff) : cue.style()==fightingarts.StyleId.VIELA ? new Palette(0xff14161f, 0xfff4f8fc) : cue.style()==fightingarts.StyleId.ESGRIMA ? new Palette(0xff0a0f24,0xffd9f3ff) : cue.style()==fightingarts.StyleId.HIGHWOOD ? new Palette(0xff061e19,0xffffd68a) : cue.style()==fightingarts.StyleId.KUNGFU
                ? new Palette(0xff061733,0xffadffff) : palette(cue.kind());
        boolean dither = GL11.glIsEnabled(GL11.GL_DITHER);
        if (frame && dither) GL11.glDisable(GL11.GL_DITHER);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        try {
            if (!unavailable) {
                try {
                    composite(mc, scene, cue, palette, gain, frame);
                    if (frame) freeze(cue, scene);
                    return;
                } catch (IOException | RuntimeException error) {
                    release();
                    unavailable = true;
                    LogUtils.getLogger().warn("Combat screen pass unavailable", error);
                }
            }
            if (frame) fallback(scene, palette);
        } finally {
            if (frame && dither) GL11.glEnable(GL11.GL_DITHER);
            scene.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    private static void composite(Minecraft mc, RenderTarget scene, Cue cue, Palette palette,
                                  float gain, boolean frame) throws IOException {
        if (shader == null) shader = new EffectInstance(mc.getResourceManager(), "fightingarts:combat_screen");
        if (copy == null || copy.width != scene.width || copy.height != scene.height) {
            if (copy != null) copy.destroyBuffers();
            copy = new TextureTarget(scene.width, scene.height, false, Minecraft.ON_OSX);
            copy.setFilterMode(GL11.GL_LINEAR);
        }
        // The later pictures of a series are drawn from the scene of the first one.
        if (!(frame && holding(cue.sequence()))) blit(scene, copy);
        scene.bindWrite(true);
        var camera = mc.gameRenderer.getMainCamera();
        Vec3 right = new Vec3(camera.getLeftVector()).scale(-1);
        Vec3 up = new Vec3(camera.getUpVector());
        Vec3 offset = cue.point().subtract(camera.getPosition());
        double depth = Math.max(1, offset.dot(new Vec3(camera.getLookVector())));
        float aspect = (float)scene.width / scene.height;
        shader.setSampler("DiffuseSampler", copy::getColorTextureId);
        shader.safeGetUniform("DarkColor").set(palette.component(palette.dark, 16), palette.component(palette.dark, 8), palette.component(palette.dark, 0));
        shader.safeGetUniform("LightColor").set(palette.component(palette.light, 16), palette.component(palette.light, 8), palette.component(palette.light, 0));
        shader.safeGetUniform("Center").set((float)Math.clamp(.5 + offset.dot(right) / (depth * 2 * aspect), .12, .88),
                (float)Math.clamp(.5 + offset.dot(up) / (depth * 2), .12, .88));
        shader.safeGetUniform("Direction").set((float)cue.direction().dot(right), (float)cue.direction().dot(up));
        shader.safeGetUniform("Style").set(switch (cue.kind()) {
            case VENDAVAL, VENDAVAL_HIT -> 2f;
            case ANGEL, ANGEL_HIT -> 1f;
            case SILENCE -> 3f + still(cue);
            case CROSS -> switch (cue.style()) {
                case SONDA -> 6f;
                case QUILHA -> 7f;
                case FAROL -> 8f;
                case SEDA -> 9f;
                case NEVE -> 10f;
                case VIELA, ATLAS -> 11f;
                default -> 0f;
            };
            default -> 0f;
        });
        shader.safeGetUniform("Mode").set(frame ? 1f : cue.kind() == Kind.DASH_START ? 2f : 0f);
        shader.safeGetUniform("Gain").set(gain);
        shader.safeGetUniform("Aspect").set(aspect);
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

    private static void freeze(Cue cue, RenderTarget scene) {
        if (frozen == null || frozen.width != scene.width || frozen.height != scene.height) {
            if (frozen != null) frozen.destroyBuffers();
            frozen = new TextureTarget(scene.width, scene.height, false, Minecraft.ON_OSX);
        }
        blit(scene, frozen);
        if (frozenSequence != cue.sequence()) opened = System.nanoTime();
        still = 0;
        frozenSequence = cue.sequence();
        still = still(cue);
    }

    private static void blit(RenderTarget from, RenderTarget to) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
    }

    private static void fallback(RenderTarget scene, Palette colors) {
        scene.bindWrite(true);
        var projection = RenderSystem.getProjectionMatrix();
        var sorting = RenderSystem.getVertexSorting();
        var model = RenderSystem.getModelViewStack();
        model.pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(new org.joml.Matrix4f(), sorting);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            triangle(mesh, colors.dark, -1, -1, 1, -1, 1, 1);
            triangle(mesh, colors.dark, -1, -1, 1, 1, -1, 1);
            triangle(mesh, colors.light, -1, -.62f, 1, .43f, -.12f, -.06f);
            triangle(mesh, colors.light, 1, .66f, -1, -.15f, .25f, .35f);
            triangle(mesh, colors.light, -.1f, -.8f, .05f, .27f, .15f, .15f);
            BufferUploader.drawWithShader(mesh.buildOrThrow());
        } finally {
            model.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
        }
    }

    private static void triangle(BufferBuilder mesh, int color, float x1, float y1, float x2, float y2, float x3, float y3) {
        mesh.addVertex(x1, y1, 0).setColor(color);
        mesh.addVertex(x2, y2, 0).setColor(color);
        mesh.addVertex(x3, y3, 0).setColor(color);
    }

    private static Palette palette(Kind kind) {
        return switch (kind) {
            case VENDAVAL, VENDAVAL_HIT, CHARGE, DRAGON -> new Palette(0xff091308, 0xffadff77);
            case CHOP, CHOP_FINISH -> new Palette(0xff170d09, 0xffffedce);
            default -> new Palette(0xff000000, 0xffffffff);
        };
    }

    static void reload() {
        release();
        unavailable = false;
    }

    static void release() {
        if (copy != null) copy.destroyBuffers();
        if (frozen != null) frozen.destroyBuffers();
        if (shader != null) shader.close();
        copy = frozen = null;
        frozenSequence = Long.MIN_VALUE;
        shader = null;
    }

    private record Palette(int dark, int light) {
        float component(int packed, int shift) { return ((packed >> shift) & 255) / 255f; }
    }
}
