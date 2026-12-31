package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Iris owns the intermediate targets. Draw custom materials once, with world depth, after composition. */
final class ShaderFrame {
    private static final MethodHandle ACTIVE = bind("isShaderPackInUse");
    private static final MethodHandle SHADOW = bind("isRenderingShadowPass");

    private ShaderFrame() {}

    private static MethodHandle bind(String name) {
        try {
            var api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            return MethodHandles.publicLookup().unreflect(api.getMethod(name)).bindTo(api.getMethod("getInstance").invoke(null));
        } catch (ReflectiveOperationException | LinkageError ignored) { return null; }
    }

    private static boolean ask(MethodHandle handle) {
        if (handle == null) return false;
        try { return (boolean) handle.invokeExact(); } catch (Throwable ignored) { return false; }
    }

    static boolean active() { return ask(ACTIVE); }
    static boolean shadow() { return ask(SHADOW); }

    static void draw(RenderLevelStageEvent event, Consumer<RenderLevelStageEvent> effect) {
        var stage = event.getStage();
        if (stage != RenderLevelStageEvent.Stage.AFTER_PARTICLES && stage != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        if (shadow()) return;
        if (!active()) {
            if (stage == RenderLevelStageEvent.Stage.AFTER_PARTICLES) effect.accept(event);
            return;
        }
        if (stage != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        var main = Minecraft.getInstance().getMainRenderTarget();
        main.bindWrite(true);
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix().set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.backupProjectionMatrix();
        try {
            RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
            effect.accept(event);
        } finally {
            RenderSystem.restoreProjectionMatrix();
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
            main.bindWrite(true);
        }
    }
}
