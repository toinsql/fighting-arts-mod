package fightingarts.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import fightingarts.CombatPresentationConfig;
import fightingarts.FightingArts;
import fightingarts.client.fx.Pen;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Puts the drawings of {@link Pen} in the world: one material, four passes, and a second drawing of the same vertices
 * into a mask that becomes the glow. Runs after the level, so clouds and rain never cover an effect.
 */
public final class FxStage {
    /** A timed effect. The time runs from 0 in ticks. */
    public interface Act {
        void draw(Pen pen, double t);
    }

    private record Show(double start, double life, Vec3 at, Act act) {}

    private static final Minecraft MC = Minecraft.getInstance();
    private static final int PASSES = 4, REACH = 96, MAX_SHOWS = 420;
    private static final List<Show> SHOWS = new ArrayList<>();
    private static final List<Painter> PAINTERS = new ArrayList<>();
    private static final ResourceLocation SHAPES = texture("shapes"), NOISE = texture("noise"), RAMPS = texture("ramps");
    private static final ByteBufferBuilder[] MEMORY = new ByteBufferBuilder[PASSES];
    private static final BufferBuilder[] OPEN = new BufferBuilder[PASSES];
    private static final VertexBuffer[] MESH = new VertexBuffer[PASSES];
    private static final TextureTarget[] FIRST = new TextureTarget[3], SECOND = new TextureTarget[3];
    private static ShaderInstance ink, blur, bloom;
    private static TextureTarget mask;
    private static ClientLevel level;
    private static boolean broken;

    /** Draws what follows the state of the players instead of a timer. */
    interface Painter {
        void paint(Pen pen, float partial);
    }

    private FxStage() {}

    static void painter(Painter painter) { PAINTERS.add(painter); }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/fx/" + name + ".png");
    }

    static void install(IEventBus bus) {
        bus.addListener((RegisterShadersEvent event) -> {
            load(event, "fx", DefaultVertexFormat.NEW_ENTITY, s -> ink = s);
            load(event, "fx_blur", DefaultVertexFormat.POSITION, s -> blur = s);
            load(event, "fx_bloom", DefaultVertexFormat.POSITION, s -> bloom = s);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FxStage::render);
        PAINTERS.add(SkillEffects::paint);
        PAINTERS.add(EnxadaEffects::paint);
        PAINTERS.add(MatterVisuals::paint);
        PAINTERS.add(KungFuWater::paint);
        PAINTERS.add(HighwoodVfx::paint);
        PAINTERS.add(EsgrimaVfx::paint);
        PAINTERS.add(NunchakuVfx::paint);
        PAINTERS.add(BoxeVfx::paint);
        PAINTERS.add(PistolasVfx::paint);
        PAINTERS.add(BastaoVfx::paint);
        PAINTERS.add(YoyoVfx::paint);
        PAINTERS.add(DiableVfx::paint);
        PAINTERS.add(FloweryVfx::paint);
        PAINTERS.add(TeatroVfx::paint);
        PAINTERS.add(SaqueVfx::paint);
        PAINTERS.add(CombatContactWorld::paint);
        PAINTERS.add(WorldEffects::paint);
    }

    private static void load(RegisterShadersEvent event, String name, VertexFormat format, Consumer<ShaderInstance> done) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, name), format), done);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    /** Starts an effect now. */
    public static void play(Vec3 at, double life, Act act) {
        play(at, 0, life, act);
    }

    public static void play(Vec3 at, double delay, double life, Act act) {
        if (MC.level == null) return;
        follow();
        if (SHOWS.size() >= MAX_SHOWS) SHOWS.removeFirst();
        SHOWS.add(new Show(MC.level.getGameTime() + delay, life, at, act));
    }

    private static void follow() {
        if (level == MC.level) return;
        level = MC.level;
        SHOWS.clear();
    }

    static int running() {
        return SHOWS.size();
    }

    /** Brightness of a place, for smoke, earth and leaves. */
    public static double light(Vec3 at) {
        if (MC.level == null) return 1;
        var pos = BlockPos.containing(at.x, at.y + .3, at.z);
        double sky = MC.level.getBrightness(LightLayer.SKY, pos) / 15.0 * MC.level.getSkyDarken(1);
        double block = MC.level.getBrightness(LightLayer.BLOCK, pos) / 15.0;
        return .24 + .74 * Math.pow(Math.max(sky, block), .8);
    }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        follow();
        if (level == null || MC.player == null || ink == null || broken) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = level.getGameTime() + (double) partial;
        var camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        var pen = new Pen(FxStage::vertex, eye, new Vec3(camera.getLeftVector()).scale(-1), new Vec3(camera.getUpVector()),
                new Vec3(camera.getLookVector()), now);
        // Effects with a beginning and an end rest during an impact frame, so nobody misses them.
        double shown = Math.min(ImpactFrames.shown(now), FinalBlow.light(now));
        var late = shown == now ? pen : new Pen(FxStage::vertex, eye, pen.right, pen.up, pen.look, shown);
        SHOWS.removeIf(show -> shown - show.start >= show.life || show.start - now > 200);
        try {
            // One drawing that fails leaves the stage alone, the others go on.
            for (Painter painter : List.copyOf(PAINTERS)) {
                try {
                    painter.paint(pen, partial);
                } catch (RuntimeException error) {
                    PAINTERS.remove(painter);
                    LogUtils.getLogger().error("A combat drawing stopped after an error", error);
                }
            }
            for (Show show : List.copyOf(SHOWS)) {
                if (shown < show.start || show.at.distanceToSqr(eye) >= REACH * REACH) continue;
                try {
                    show.act.draw(late, shown - show.start);
                } catch (RuntimeException error) {
                    SHOWS.remove(show);
                    LogUtils.getLogger().error("A combat effect stopped after an error", error);
                }
            }
            boolean any = false;
            for (int i = 0; i < PASSES; i++) any |= OPEN[i] != null;
            if (any) flush(event, now);
        } catch (RuntimeException error) {
            broken = true;
            LogUtils.getLogger().error("Combat effects stopped after an error", error);
        } finally {
            for (int i = 0; i < PASSES; i++) OPEN[i] = null;
        }
    }

    private static void vertex(int pass, float x, float y, float z, int color, float u, float v, int mode, int seed, int gone,
                               int wide, float nx, float ny, float nz) {
        var out = OPEN[pass];
        if (out == null) {
            if (MEMORY[pass] == null) MEMORY[pass] = new ByteBufferBuilder(1 << 18);
            out = OPEN[pass] = new BufferBuilder(MEMORY[pass], VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
        }
        out.addVertex(x, y, z, color, u, v, mode | seed << 16, gone | wide << 16, nx, ny, nz);
    }

    private static void flush(RenderLevelStageEvent event, double now) {
        var main = MC.getMainRenderTarget();
        targets(main);
        boolean[] full = new boolean[PASSES];
        for (int i = 0; i < PASSES; i++) {
            MeshData data = OPEN[i] == null ? null : OPEN[i].build();
            if (data == null) continue;
            if (MESH[i] == null) MESH[i] = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            MESH[i].bind();
            MESH[i].upload(data);
            full[i] = true;
        }
        VertexBuffer.unbind();
        boolean glow = CombatPresentationConfig.POST_PROCESSING.get()
                && CombatPresentationConfig.PROFILE.get() != CombatPresentationConfig.Profile.OFF;
        mask.clear(Minecraft.ON_OSX);
        mask.copyDepthFrom(main);
        var view = new Matrix4f(event.getModelViewMatrix());
        var projection = new Matrix4f(event.getProjectionMatrix());
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        try {
            ink.safeGetUniform("Time").set((float) (now % 24000 / 20));
            main.bindWrite(true);
            passes(full, view, projection, mask.getDepthTextureId(), 0);
            if (glow) {
                mask.bindWrite(true);
                passes(full, view, projection, main.getDepthTextureId(), 1);
                shine(main);
            }
        } finally {
            RenderSystem.restoreProjectionMatrix();
            main.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    private static void passes(boolean[] full, Matrix4f view, Matrix4f projection, int depth, float masked) {
        ink.safeGetUniform("Mask").set(masked);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.setShaderTexture(0, SHAPES);
        RenderSystem.setShaderTexture(1, NOISE);
        RenderSystem.setShaderTexture(2, RAMPS);
        RenderSystem.setShaderTexture(3, depth);
        for (int i = 0; i < PASSES; i++) {
            if (!full[i]) continue;
            RenderSystem.depthMask(i == Pen.Sink.SOLID);
            MESH[i].bind();
            MESH[i].drawWithShader(view, projection, ink);
        }
        VertexBuffer.unbind();
    }

    private static void shine(RenderTarget main) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderTarget from = mask;
        for (int i = 0; i < 3; i++) {
            RenderSystem.setShaderTexture(0, from.getColorTextureId());
            blur.safeGetUniform("Dir").set(1.6f / FIRST[i].width, 0);
            cover(blur, FIRST[i]);
            RenderSystem.setShaderTexture(0, FIRST[i].getColorTextureId());
            blur.safeGetUniform("Dir").set(0, 1.6f / SECOND[i].height);
            cover(blur, SECOND[i]);
            from = SECOND[i];
        }
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        for (int i = 0; i < 3; i++) RenderSystem.setShaderTexture(i, SECOND[i].getColorTextureId());
        bloom.safeGetUniform("Strength").set(CombatPresentationConfig.PROFILE.get()
                == CombatPresentationConfig.Profile.REDUCED ? .5f : 1);
        cover(bloom, main);
    }

    private static void cover(ShaderInstance shader, RenderTarget to) {
        to.bindWrite(true);
        var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        quad.addVertex(-1, -1, 0);
        quad.addVertex(1, -1, 0);
        quad.addVertex(1, 1, 0);
        quad.addVertex(-1, 1, 0);
        RenderSystem.setShader(() -> shader);
        BufferUploader.drawWithShader(quad.buildOrThrow());
    }

    private static void targets(RenderTarget main) {
        if (mask != null && mask.width == main.width && mask.height == main.height) return;
        if (mask != null) {
            mask.destroyBuffers();
            for (int i = 0; i < 3; i++) {
                FIRST[i].destroyBuffers();
                SECOND[i].destroyBuffers();
            }
        }
        mask = target(main.width, main.height, true);
        for (int i = 0; i < 3; i++) {
            FIRST[i] = target(Math.max(1, main.width >> i + 1), Math.max(1, main.height >> i + 1), false);
            SECOND[i] = target(FIRST[i].width, FIRST[i].height, false);
        }
    }

    private static TextureTarget target(int width, int height, boolean depth) {
        var target = new TextureTarget(width, height, depth, Minecraft.ON_OSX);
        target.setClearColor(0, 0, 0, 0);
        target.setFilterMode(GL11.GL_LINEAR);
        return target;
    }
}
