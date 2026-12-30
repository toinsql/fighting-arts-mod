package fightingarts.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import fightingarts.CombatPresentationConfig;
import fightingarts.Esgrima;
import fightingarts.SlowField;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** How the crawling time looks and sounds: a stretched partial tick, a cold blue picture that drags, and dizzy eyes after the cut. */
public final class SlowView {
    private static final Minecraft MC = Minecraft.getInstance();
    private static TextureTarget copy, trail;
    private static EffectInstance shader;
    private static boolean unavailable, warm;
    private static float slow, blur;
    private static long last;

    private SlowView() {}

    /** Counts the ticks of the client while the game runs. */
    static void beat() {
        if (MC.level != null && !MC.isPaused()) SlowField.clientBeat++;
    }

    public static boolean slowed() {
        return MC.player != null && !SlowField.fields(true).isEmpty() && SlowField.slowed(MC.player);
    }

    private static float timer() { return MC.getTimer().getGameTimeDeltaPartialTick(false); }

    /** The partial tick with which a slowed entity is drawn. Everybody else keeps the given one. */
    public static float partial(Entity entity, float given) {
        if (entity == null || SlowField.fields(true).isEmpty() || !SlowField.slowed(entity)) return given;
        return (Math.floorMod(SlowField.clientBeat, SlowField.FACTOR) + timer()) / SlowField.FACTOR;
    }

    /** The other way round, for the clocks of the styles, which count the time of the world. */
    public static float real(Entity entity, float given) {
        return entity != null && !SlowField.fields(true).isEmpty() && SlowField.slowed(entity) ? timer() : given;
    }

    /** Particles have no owner. They crawl where they are. */
    public static boolean inside(Vec3 at) {
        for (var field : SlowField.fields(true).values())
            if (MC.level != null && field.level() == MC.level.dimension() && at.distanceToSqr(field.center()) < field.radius() * field.radius()) return true;
        return false;
    }

    public static boolean rests() { return Math.floorMod(SlowField.clientBeat, SlowField.FACTOR) != 0; }

    public static float particle(Vec3 at, float given) {
        return inside(at) ? (Math.floorMod(SlowField.clientBeat, SlowField.FACTOR) + timer()) / SlowField.FACTOR : given;
    }

    private static boolean shaders() {
        return !unavailable && CombatPresentationConfig.POST_PROCESSING.get() && CombatPresentationConfig.PROFILE.get() != CombatPresentationConfig.Profile.OFF;
    }

    private static void follow() {
        long now = System.nanoTime();
        float dt = Math.min(.1f, (now - last) / 1e9f);
        last = now;
        boolean alive = MC.player != null && MC.level != null && MC.player.isAlive();
        var dizzy = alive ? MC.player.getEffect(Esgrima.BLURRED) : null;
        float goal = alive && slowed() ? 1 : 0, haze = dizzy == null ? 0 : Math.min(1, dizzy.getDuration() / 50f);
        slow += Math.clamp(goal - slow, -dt * 5, dt * 2.6f);
        blur += Math.clamp(haze - blur, -dt * 2, dt * 6);
        if (MC.level == null) slow = blur = 0;
    }

    /** After the world and before the impact frame and the interface. */
    public static void renderScreen() {
        follow();
        float focus = MC.level == null || CombatPresentationConfig.PROFILE.get() != CombatPresentationConfig.Profile.STANDARD
                ? 0 : HighwoodClient.focus(timer());
        if (slow < .004f && blur < .004f && focus < .004f) {
            warm = false;
            return;
        }
        if (!shaders()) return;
        var scene = MC.getMainRenderTarget();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        try {
            if (shader == null) shader = new EffectInstance(MC.getResourceManager(), "fightingarts:slow_screen");
            copy = fit(copy, scene.width, scene.height);
            var old = trail;
            trail = fit(trail, scene.width, scene.height);
            if (old != trail) warm = false;
            blit(scene.frameBufferId, copy.frameBufferId, scene.width, scene.height);
            scene.bindWrite(true);
            shader.setSampler("DiffuseSampler", copy::getColorTextureId);
            shader.setSampler("TrailSampler", trail::getColorTextureId);
            shader.safeGetUniform("Focus").set(focus);
            shader.safeGetUniform("Slow").set(slow);
            shader.safeGetUniform("Blur").set(blur);
            shader.safeGetUniform("Drag").set(warm ? Math.max(.62f * slow, .55f * blur) : 0f);
            shader.safeGetUniform("Time").set((float) (System.nanoTime() / 1e9 % 1000));
            shader.safeGetUniform("Aspect").set((float) scene.width / scene.height);
            shader.apply();
            var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            quad.addVertex(-1, -1, 0);
            quad.addVertex(1, -1, 0);
            quad.addVertex(1, 1, 0);
            quad.addVertex(-1, 1, 0);
            BufferUploader.draw(quad.buildOrThrow());
            shader.clear();
            blit(scene.frameBufferId, trail.frameBufferId, scene.width, scene.height);
            warm = true;
        } catch (IOException | RuntimeException error) {
            release();
            unavailable = true;
            LogUtils.getLogger().warn("Slow screen pass unavailable", error);
        } finally {
            scene.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
        }
    }

    /** Without shaders a plain veil says the same. */
    static void veil(GuiGraphics g) {
        if (shaders() || slow < .004f && blur < .004f) return;
        int w = g.guiWidth(), h = g.guiHeight();
        RenderSystem.enableBlend();
        g.fill(0, 0, w, h, (int) (slow * 92) << 24 | 0x2f6fd0);
        g.fill(0, 0, w, h, (int) (blur * 110) << 24 | 0xaebfcc);
        g.fillGradient(0, 0, w, h / 3, (int) (slow * 120) << 24 | 0x0a1c48, 0x000a1c48);
        g.fillGradient(0, h - h / 3, w, h, 0x000a1c48, (int) (slow * 120) << 24 | 0x0a1c48);
    }

    private static TextureTarget fit(TextureTarget old, int w, int h) {
        if (old != null && old.width == w && old.height == h) return old;
        if (old != null) old.destroyBuffers();
        var made = new TextureTarget(w, h, false, Minecraft.ON_OSX);
        made.setFilterMode(GL11.GL_LINEAR);
        return made;
    }

    private static void blit(int from, int to, int w, int h) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to);
        GlStateManager._glBlitFrameBuffer(0, 0, w, h, 0, 0, w, h, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
    }

    static void reload() {
        release();
        unavailable = false;
    }

    private static void release() {
        if (copy != null) copy.destroyBuffers();
        if (trail != null) trail.destroyBuffers();
        if (shader != null) shader.close();
        copy = trail = null;
        shader = null;
        warm = false;
    }
}
