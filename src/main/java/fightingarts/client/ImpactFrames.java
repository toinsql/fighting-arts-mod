package fightingarts.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.logging.LogUtils;
import fightingarts.CombatFeedback.Cue;
import fightingarts.CombatFeedback.Kind;
import fightingarts.StyleId;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * The impact frames: the scene stops, a handful of drawings in ink and paper follow each other, and only then the struck
 * one flies. All drawings of a series come from one still of the scene and from the shapes of the bodies in it, so the
 * world itself is not drawn while they last.
 */
final class ImpactFrames {
    private static final Minecraft MC = Minecraft.getInstance();

    /** The numbers are the plates of impact_frame.fsh. */
    enum Plate {
        SCENE(0), WHITE(1), BLACK(2), BODIES(3), RAYS(4), STREAKS(5), BURST(6), NEGATIVE(7), CROWN(8), TONES(9), SKETCH(10),
        FLARE(11), STAR(12), CUT(13), GLASS(14);

        final int number;

        Plate(int number) { this.number = number; }

        /** The colours of the game are still there. */
        boolean colour() { return this == SCENE || this == FLARE; }
    }

    private record Step(Plate plate, double seconds) {}

    enum Size { LIGHT, MEDIUM, HEAVY }

    /** The sound has the same times as the drawings: tools/art/sons/quadros.py cuts it where they turn black. */
    record Series(Size size, String sound, List<Step> steps, boolean calm) {
        double length() {
            double sum = 0;
            for (Step step : steps) sum += step.seconds;
            return sum;
        }

        int at(double seconds) {
            for (int i = 0; i < steps.size(); i++) if ((seconds -= steps.get(i).seconds) < 0) return i;
            return steps.size() - 1;
        }
    }

    private static Series series(Size size, String sound, Object... plan) {
        var steps = new java.util.ArrayList<Step>();
        for (int i = 0; i < plan.length; i += 2) steps.add(new Step((Plate) plan[i], (Integer) plan[i + 1] / 1000.0));
        return new Series(size, sound, List.copyOf(steps), false);
    }

    private static final Series[] HEAVY = {
            series(Size.HEAVY, "heavy_a", Plate.SCENE, 45, Plate.WHITE, 35, Plate.BODIES, 45, Plate.BLACK, 45, Plate.RAYS, 60, Plate.BLACK, 45,
                    Plate.BURST, 65, Plate.SKETCH, 35, Plate.NEGATIVE, 65, Plate.FLARE, 45),
            series(Size.HEAVY, "heavy_b", Plate.SCENE, 45, Plate.BODIES, 60, Plate.BLACK, 50, Plate.CROWN, 60, Plate.BLACK, 50, Plate.STREAKS, 55,
                    Plate.WHITE, 40, Plate.NEGATIVE, 70, Plate.FLARE, 45)};
    private static final Series[] MEDIUM = {
            series(Size.MEDIUM, "medium_a", Plate.BODIES, 40, Plate.BLACK, 25, Plate.BURST, 50, Plate.NEGATIVE, 55, Plate.FLARE, 35),
            series(Size.MEDIUM, "medium_b", Plate.RAYS, 50, Plate.BLACK, 25, Plate.STREAKS, 45, Plate.CROWN, 50, Plate.FLARE, 35),
            series(Size.MEDIUM, "medium_c", Plate.TONES, 40, Plate.BLACK, 25, Plate.RAYS, 50, Plate.BURST, 50, Plate.FLARE, 35)};
    private static final Series[] LIGHT = {
            series(Size.LIGHT, "light_a", Plate.NEGATIVE, 35, Plate.BLACK, 20, Plate.CROWN, 45),
            series(Size.LIGHT, "light_b", Plate.BODIES, 35, Plate.BLACK, 20, Plate.RAYS, 45)};
    /** The cut through the world: a glint on the blade first. */
    private static final Series CUT = series(Size.HEAVY, "cut", Plate.SCENE, 40, Plate.STAR, 50, Plate.BODIES, 45, Plate.BLACK, 45, Plate.BURST, 65,
            Plate.WHITE, 35, Plate.CROWN, 60, Plate.BLACK, 35, Plate.NEGATIVE, 65, Plate.FLARE, 45);
    /** The end of a silence, for everybody who was in it. */
    private static final Series SILENCE = series(Size.HEAVY, "silence", Plate.SCENE, 35, Plate.WHITE, 30, Plate.CUT, 60, Plate.BLACK, 40, Plate.BODIES, 50,
            Plate.BLACK, 40, Plate.GLASS, 65, Plate.WHITE, 30, Plate.NEGATIVE, 65, Plate.FLARE, 40);
    /** One still picture for eyes that cannot take the flashes. */
    private static final Series CALM = new Series(Size.LIGHT, "", List.of(new Step(Plate.RAYS, .12)), true);
    /** Without shaders there is only one drawing. */
    private static final Series PLAIN = new Series(Size.LIGHT, "", List.of(new Step(Plate.BURST, .05)), false);

    private static TextureTarget still, shapes, shown;
    private static EffectInstance shader;
    private static boolean unavailable, hand;
    private static long sequence = Long.MIN_VALUE, bodiesOf = Long.MIN_VALUE;
    private static int step = -1;

    private ImpactFrames() {}

    /** How strong a blow is. Right after another series it is weaker. */
    static Size size(Cue cue, boolean own, double sinceLast) {
        if (cue.kind() == Kind.SILENCE) return Size.HEAVY;
        Size size = cue.kind().confirmedFrame() || !own ? Size.LIGHT : cue.value() >= 1 || switch (cue.kind()) {
            case ANGEL, CHOP_FINISH, DRAGON -> true;
            case VENDAVAL -> cue.style() == StyleId.HIGHWOOD;
            default -> false;
        } ? Size.HEAVY : Size.MEDIUM;
        if (sinceLast >= 0 && sinceLast < .30) return Size.LIGHT;
        return sinceLast >= 0 && sinceLast < 1.2 && size == Size.HEAVY ? Size.MEDIUM : size;
    }

    /** Which drawings a blow gets. */
    static Series choose(Cue cue, Size size) {
        if (unavailable) return PLAIN;
        if (fightingarts.CombatPresentationConfig.CALM_FRAMES.get() || MC.options.hideLightningFlash().get()) return CALM;
        return drawn(cue, size);
    }

    /** The series of a blow when nothing holds the flashes back. Its sound also belongs to the still picture. */
    static Series drawn(Cue cue, Size size) {
        if (cue.kind() == Kind.SILENCE) return SILENCE;
        if (size == Size.HEAVY && cue.style() == StyleId.SAQUE) return CUT;
        Series[] all = size == Size.HEAVY ? HEAVY : size == Size.MEDIUM ? MEDIUM : LIGHT;
        return all[(int) Math.floorMod(cue.sequence(), all.length)];
    }

    // ---------------------------------------------------------------- drawing

    static RenderTarget picture() { return shown; }

    static boolean holding(long of) { return shown != null && sequence == of; }

    /** What is on the screen now, for the tests. Empty without a series. */
    static String plate(Series series) {
        return series == null || step < 0 ? "" : String.format("%02d_%s", step, series.steps.get(step).plate.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** The interface would only cover a drawing that has no colours. */
    static boolean covers(Series series) {
        return step >= 0 && !series.calm && !series.steps.get(step).plate.colour();
    }

    /** Draws the bodies near the blow in flat colours: red for the one who strikes, green for the others. */
    static void bodies(RenderLevelStageEvent event, Cue cue) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || MC.level == null || unavailable || bodiesOf == cue.sequence()) return;
        var main = MC.getMainRenderTarget();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        shapes = fit(shapes, main, true);
        shapes.clear(Minecraft.ON_OSX);
        shapes.copyDepthFrom(main);
        shapes.bindWrite(true);
        var model = RenderSystem.getModelViewStack();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(event.getProjectionMatrix()), VertexSorting.DISTANCE_TO_ORIGIN);
        model.pushMatrix().identity().mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        // The same body was drawn before, so it lies exactly on its own depth.
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-2, -4);
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        try {
            for (Entity entity : MC.level.entitiesForRendering()) {
                if (!(entity instanceof LivingEntity body) || body instanceof ArmorStand || body.isSpectator() || body.isInvisible()
                        || body == camera.getEntity() && !camera.isDetached()) continue;
                boolean actor = body.getUUID().equals(cue.actor());
                if (!actor && body.distanceToSqr(cue.point()) > 18 * 18 && body.distanceToSqr(eye) > 14 * 14
                        || !event.getFrustum().isVisible(body.getBoundingBoxForCulling().inflate(1.5))) continue;
                Vec3 moved = shift(body, partial);
                var pose = new PoseStack();
                pose.translate(moved.x, moved.y, moved.z);
                try {
                    BlindSight.drawBodyMasks(pose, eye, SlowView.partial(body, partial), List.of(body), who -> actor ? 0xffff0000 : 0xff00ff00);
                } catch (RuntimeException error) {
                    LogUtils.getLogger().debug("No shape for {}", body, error);
                }
            }
            bodiesOf = cue.sequence();
        } finally {
            RenderSystem.polygonOffset(0, 0);
            RenderSystem.disablePolygonOffset();
            model.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            main.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    /** Puts the drawing that is due on the screen. Every drawing gets at least one picture, however slow the machine. */
    static void render(Cue cue, Series series, double seconds) {
        var scene = MC.getMainRenderTarget();
        boolean first = !holding(cue.sequence());
        int due = first ? 0 : Math.min(step + 1, series.at(seconds));
        if (!first && due == step) {
            blit(shown, scene);
            scene.bindWrite(true);
            return;
        }
        boolean dither = GL11.glIsEnabled(GL11.GL_DITHER);
        if (dither) GL11.glDisable(GL11.GL_DITHER);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        try {
            if (first) {
                still = fit(still, scene, true);
                blit(scene, still);
                // The world is already gone from this depth. What is left are the hands of the first person view.
                hand = MC.options.getCameraType().isFirstPerson();
                if (hand) still.copyDepthFrom(scene);
                shown = fit(shown, scene, false);
                sequence = cue.sequence();
                if (bodiesOf != sequence && shapes != null) shapes.clear(Minecraft.ON_OSX);
            }
            step = due;
            scene.bindWrite(true);
            if (unavailable) plain(scene);
            else {
                try {
                    draw(cue, series, series.steps.get(due).plate, scene);
                } catch (IOException | RuntimeException error) {
                    if (shader != null) shader.close();
                    shader = null;
                    unavailable = true;
                    LogUtils.getLogger().warn("Impact frames unavailable", error);
                    plain(scene);
                }
            }
            blit(scene, shown);
        } finally {
            if (dither) GL11.glEnable(GL11.GL_DITHER);
            scene.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    private static void draw(Cue cue, Series series, Plate plate, RenderTarget scene) throws IOException {
        if (shader == null) shader = new EffectInstance(MC.getResourceManager(), "fightingarts:impact_frame");
        shapes = shapes == null ? fit(null, scene, true) : shapes;
        var seen = CombatScreenPass.place(cue, (float) scene.width / scene.height);
        paint(plate, scene, still, shapes, hand, seen, CombatHud.accent(cue.style()), Math.floorMod(cue.sequence() * 7 + step * 3L, 997), switch (cue.style()) {
            case KUNGFU -> 0f;
            case ENXADA -> .5f;
            case MATERIA, HIGHWOOD -> .75f;
            default -> 1f;
        }, series.calm);
    }

    private static void paint(Plate plate, RenderTarget onto, RenderTarget scene, RenderTarget bodies, boolean hands, CombatScreenPass.Place seen,
                              int tint, long seed, float blade, boolean calm) {
        shader.setSampler("DiffuseSampler", scene::getColorTextureId);
        shader.setSampler("BodySampler", bodies::getColorTextureId);
        shader.setSampler("HandSampler", scene::getDepthTextureId);
        shader.safeGetUniform("Center").set((float) seen.x(), (float) seen.y());
        shader.safeGetUniform("Direction").set((float) seen.dx(), (float) seen.dy());
        shader.safeGetUniform("Tint").set((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f);
        shader.safeGetUniform("Plate").set((float) plate.number);
        shader.safeGetUniform("Seed").set((float) seed);
        shader.safeGetUniform("Blade").set(blade);
        shader.safeGetUniform("Hand").set(hands ? 1f : 0f);
        // The camera of the game stands far behind the player, and a drawing of tiny people says nothing.
        double near = calm ? 0 : switch (plate) {
            case BODIES -> .45;
            case RAYS -> .7;
            case CROWN -> .6;
            case STREAKS -> .25;
            case NEGATIVE -> .9;
            default -> 0;
        };
        shader.safeGetUniform("Zoom").set((float) (1 + near * (hands ? .25 : 1)));
        shader.safeGetUniform("Aspect").set((float) onto.width / onto.height);
        shader.safeGetUniform("Gain").set(calm ? .45f : 1f);
        onto.bindWrite(true);
        shader.apply();
        try {
            CombatScreenPass.quad();
        } finally {
            shader.clear();
        }
    }

    /** Drivers finish a shader when it draws for the first time. Better now than in the middle of the first blow. */
    private static void rehearse() {
        var main = MC.getMainRenderTarget();
        TextureTarget scene = fit(null, main, true), bodies = fit(null, main, true), onto = fit(null, main, true);
        boolean dither = GL11.glIsEnabled(GL11.GL_DITHER);
        if (dither) GL11.glDisable(GL11.GL_DITHER);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        try {
            for (Plate plate : new Plate[]{Plate.SCENE, Plate.WHITE, Plate.NEGATIVE})
                paint(plate, onto, scene, bodies, true, new CombatScreenPass.Place(.5, .5, 1, 0), 0xffffff, 1, 1, false);
        } finally {
            for (var target : new TextureTarget[]{scene, bodies, onto}) target.destroyBuffers();
            if (dither) GL11.glEnable(GL11.GL_DITHER);
            main.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
        }
    }

    private static void plain(RenderTarget scene) {
        scene.bindWrite(true);
        var projection = RenderSystem.getProjectionMatrix();
        var sorting = RenderSystem.getVertexSorting();
        var model = RenderSystem.getModelViewStack();
        model.pushMatrix().identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(), sorting);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {
            var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            triangle(mesh, 0xff000000, -1, -1, 1, -1, 1, 1);
            triangle(mesh, 0xff000000, -1, -1, 1, 1, -1, 1);
            triangle(mesh, 0xffffffff, -1, -.62f, 1, .43f, -.12f, -.06f);
            triangle(mesh, 0xffffffff, 1, .66f, -1, -.15f, .25f, .35f);
            triangle(mesh, 0xffffffff, -.1f, -.8f, .05f, .27f, .15f, .15f);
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

    private static TextureTarget fit(TextureTarget old, RenderTarget main, boolean depth) {
        if (old != null && old.width == main.width && old.height == main.height && (!depth || old.isStencilEnabled() == main.isStencilEnabled())) return old;
        if (old != null) old.destroyBuffers();
        var made = new TextureTarget(main.width, main.height, depth, Minecraft.ON_OSX);
        if (depth && main.isStencilEnabled()) made.enableStencil();
        made.setClearColor(0, 0, 0, 0);
        made.clear(Minecraft.ON_OSX);
        return made;
    }

    private static void blit(RenderTarget from, RenderTarget to) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
    }

    static void reload() {
        release();
        if (shader != null) shader.close();
        shader = null;
        unavailable = false;
        try {
            shader = new EffectInstance(MC.getResourceManager(), "fightingarts:impact_frame");
            rehearse();
        } catch (IOException | RuntimeException error) {
            unavailable = true;
            LogUtils.getLogger().warn("Impact frames unavailable", error);
        }
    }

    static void release() {
        for (var target : new TextureTarget[]{still, shapes, shown}) if (target != null) target.destroyBuffers();
        still = shapes = shown = null;
        sequence = bodiesOf = Long.MIN_VALUE;
        step = -1;
        HELD.clear();
    }

    // ---------------------------------------------------------------- the clock and the bodies

    private static double from = Double.NEGATIVE_INFINITY, held;

    /** The picture stops now for this many ticks. */
    static void stop(double now, double ticks) {
        from = now;
        held = ticks;
    }

    /** The time that poses and effects show: it rests during the frames and catches up right after. */
    static double shown(double now) {
        double elapsed = now - from;
        if (elapsed < 0 || elapsed >= held * 1.5) return now;
        return from + Math.max(0, (elapsed - held) * 3);
    }

    private record Held(Vec3 at, double from, double until) {}
    private static final Map<Integer, Held> HELD = new HashMap<>();
    private static final double FLY = 3.5;

    /** The struck ones stay where they were hit. The server has already thrown them. */
    static void pin(Cue cue, double now, double ticks) {
        HELD.values().removeIf(old -> now > old.until + FLY);
        if (MC.level == null) return;
        float partial = MC.getTimer().getGameTimeDeltaPartialTick(false);
        for (var body : MC.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(cue.point(), 18, 14, 18)))
            if (body != MC.player && !body.getUUID().equals(cue.actor())) HELD.put(body.getId(), new Held(body.getPosition(partial), now, now + ticks));
    }

    /** How far from its true place a body is drawn. */
    static Vec3 shift(Entity body, float partial) {
        if (HELD.isEmpty() || MC.level == null) return Vec3.ZERO;
        var held = HELD.get(body.getId());
        if (held == null) return Vec3.ZERO;
        double t = Math.max(0, (MC.level.getGameTime() + MC.getTimer().getGameTimeDeltaPartialTick(false) - held.until) / FLY);
        Vec3 back = held.at.subtract(body.getPosition(partial));
        if (t >= 1 || back.lengthSqr() > 12 * 12) {
            HELD.remove(body.getId());
            return Vec3.ZERO;
        }
        return back.scale((1 - t) * (1 - t));
    }
}
