package fightingarts.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fightingarts.MatterNetwork;
import fightingarts.MatterReconstruction;
import fightingarts.MatterAnimationTiming;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.EffectInstance;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class MatterRebuildEffects {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Direction[] FACES = Direction.values();
    private static final Map<BlockPos, Paint> PAINT = new HashMap<>();
    private static final Map<Integer, Flow> FLOWS = new HashMap<>();
    private static MatterNetwork.RebuildPreview preview;
    private static TextureTarget previewMask;
    private static EffectInstance outline;
    private static final Map<BlockPos, List<PaintVertex>> PREVIEW_MODELS = new HashMap<>();

    private MatterRebuildEffects() {}

    static void receive(MatterNetwork.Rebuilt cue) {
        for (BlockPos pos : cue.positions()) PAINT.put(pos, new Paint(cue.start()));
    }

    static void preview(MatterNetwork.RebuildPreview area) {
        clearPreview();
        preview = area;
    }

    static void clearPreview() {
        preview = null;
        PREVIEW_MODELS.clear();
    }

    static void clear() {
        PAINT.clear();
        FLOWS.clear();
        clearPreview();
        if (previewMask != null) {
            previewMask.destroyBuffers();
            previewMask = null;
        }
    }

    static void reload() {
        if (outline != null) outline.close();
        outline = null;
    }

    static void flow(MatterNetwork.Effect cue) {
        if (cue.visual() == MatterNetwork.Visual.REBUILD_CANCEL) FLOWS.remove(cue.owner());
        else FLOWS.put(cue.owner(), new Flow(cue));
    }

    static void branches(MatterNetwork.RebuildFlow cue) {
        var flow = FLOWS.get(cue.owner());
        if (flow != null && flow.start == cue.start()) flow.branches.addAll(cue.branches());
    }

    static double age(int owner, double now) {
        var flow = FLOWS.get(owner);
        return flow == null ? Double.NEGATIVE_INFINITY : now - flow.start;
    }

    static void render(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Frustum frustum,
                       RenderTarget particles, double tick) {
        if (MatterClient.rebuildPreview()) drawPreview(pose, buffers, frustum, particles);
        FLOWS.values().removeIf(flow -> tick - flow.start > flow.duration);
        for (var flow : FLOWS.values()) {
            double age = tick - flow.start;
            if (age >= 0 && flow.origin.distanceToSqr(camera) < 80 * 80) flow.draw(pose, buffers, camera, age);
        }
        var it = PAINT.entrySet().iterator();
        VertexConsumer out = null;
        while (it.hasNext()) {
            var entry = it.next();
            double age = tick - entry.getValue().start;
            if (age >= 104) {
                it.remove();
                continue;
            }
            BlockPos pos = entry.getKey();
            if (age < 0 || pos.distToCenterSqr(camera.x, camera.y, camera.z) > 72 * 72
                    || frustum != null && !frustum.isVisible(new AABB(pos))) continue;
            BlockState state = MC.level.getBlockState(pos);
            if (state.isAir()) continue;
            var paint = entry.getValue();
            if (paint.state != state) {
                paint.state = state;
                paint.vertices = vertices(pos, state);
            }
            if (out == null) out = buffers.getBuffer(BlockSilhouette.PAINT);
            double height = pos.getY() + 1.01 * AttackHotbar.ease(age / 7);
            int opacity = (int)Math.round(255 * (1 - AttackHotbar.ease((age - 62) / 42)));
            for (int quad = 0; quad < paint.vertices.size(); quad += 4)
                paintFace(pose, out, paint.vertices, quad, height, opacity);
        }
    }

    private static void drawPreview(PoseStack pose, MultiBufferSource.BufferSource buffers, Frustum frustum,
                                    RenderTarget particles) {
        Vec3 center = MatterReconstruction.center(MC.player);
        var area = preview;
        if (area != null && !area.blocks().isEmpty() && area.center().distanceToSqr(center) < 4) {
            drawContour(pose, buffers, frustum, area, particles);
        }
        VertexConsumer out = buffers.getBuffer(RenderType.lines());
        double radius = MatterReconstruction.RADIUS;
        for (int latitude = -2; latitude <= 2; latitude++) {
            double y = latitude * radius / 3;
            orbit(pose, out, center.add(0, y, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                    Math.sqrt(radius * radius - y * y), latitude == 0 ? .66f : .22f);
        }
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI / 3;
            orbit(pose, out, center, new Vec3(Math.cos(angle), 0, Math.sin(angle)), new Vec3(0, 1, 0), radius, .28f);
        }
        LevelRenderer.renderLineBox(pose, out, new AABB(center.add(-.13, -.13, -.13), center.add(.13, .13, .13)),
                1, 1, 1, .91f);
    }

    private static void drawContour(PoseStack pose, MultiBufferSource.BufferSource buffers, Frustum frustum,
                                    MatterNetwork.RebuildPreview area, RenderTarget particles) {
        var scene = MC.getMainRenderTarget();
        var target = particles == null ? scene : particles;
        if (outline == null) {
            try {
                outline = new EffectInstance(MC.getResourceManager(), "fightingarts:matter_rebuild_outline");
            } catch (java.io.IOException error) {
                throw new java.io.UncheckedIOException(error);
            }
        }
        buffers.endBatch();
        if (previewMask == null || previewMask.width != scene.width || previewMask.height != scene.height) {
            if (previewMask != null) previewMask.destroyBuffers();
            previewMask = new TextureTarget(scene.width, scene.height, true, Minecraft.ON_OSX);
            previewMask.setClearColor(0, 0, 0, 0);
        }
        previewMask.clear(Minecraft.ON_OSX);
        previewMask.copyDepthFrom(scene);
        previewMask.bindWrite(true);
        try {
            var mask = buffers.getBuffer(BlockSilhouette.BLOCKS);
            for (var block : area.blocks()) {
                BlockPos pos = block.position();
                if (frustum != null && !frustum.isVisible(new AABB(pos).inflate(.15))) continue;
                var model = PREVIEW_MODELS.computeIfAbsent(pos, point -> vertices(point, block.state()));
                for (var vertex : model) paintVertex(pose, mask, vertex, 255);
            }
            buffers.endBatch(BlockSilhouette.BLOCKS);
            target.bindWrite(true);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            outline.setSampler("DiffuseSampler", previewMask::getColorTextureId);
            outline.apply();
            var quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            quad.addVertex(-1, -1, 0);
            quad.addVertex(1, -1, 0);
            quad.addVertex(1, 1, 0);
            quad.addVertex(-1, 1, 0);
            BufferUploader.draw(quad.buildOrThrow());
        } finally {
            outline.clear();
            target.bindWrite(true);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }
    }

    private static void orbit(PoseStack pose, VertexConsumer out, Vec3 center, Vec3 x, Vec3 y,
                              double radius, float alpha) {
        Vec3 previous = center.add(x.scale(radius));
        for (int i = 1; i <= 56; i++) {
            double angle = Math.TAU * i / 56;
            Vec3 next = center.add(x.scale(radius * Math.cos(angle))).add(y.scale(radius * Math.sin(angle)));
            Vec3 direction = next.subtract(previous).normalize();
            lineVertex(pose, out, previous, direction, alpha);
            lineVertex(pose, out, next, direction, alpha);
            previous = next;
        }
    }

    private static void lineVertex(PoseStack pose, VertexConsumer out, Vec3 p, Vec3 direction, float alpha) {
        out.addVertex(pose.last(), (float)p.x, (float)p.y, (float)p.z)
                .setColor(231, 241, 255, Math.round(alpha * 255))
                .setNormal(pose.last(), (float)direction.x, (float)direction.y, (float)direction.z);
    }

    private static void paintFace(PoseStack pose, VertexConsumer out, List<PaintVertex> vertices,
                                  int start, double height, int opacity) {
        int inside = 0;
        for (int i = 0; i < 4; i++) if (vertices.get(start + i).point.y <= height) inside++;
        if (inside == 0) return;
        if (inside == 4) {
            for (int i = 0; i < 4; i++) paintVertex(pose, out, vertices.get(start + i), opacity);
            return;
        }
        // Clip the model and its UV together. Opaque grass blades emerge without filling the holes in their sprite.
        var clipped = new ArrayList<PaintVertex>(5);
        PaintVertex previous = vertices.get(start + 3);
        for (int i = 0; i < 4; i++) {
            PaintVertex current = vertices.get(start + i);
            boolean before = previous.point.y <= height, after = current.point.y <= height;
            if (before != after) {
                double step = (height - previous.point.y) / (current.point.y - previous.point.y);
                clipped.add(new PaintVertex(previous.point.lerp(current.point, step),
                        net.minecraft.util.Mth.lerp((float)step, previous.u, current.u),
                        net.minecraft.util.Mth.lerp((float)step, previous.v, current.v)));
            }
            if (after) clipped.add(current);
            previous = current;
        }
        for (int i = 1; i + 1 < clipped.size(); i++) {
            paintVertex(pose, out, clipped.getFirst(), opacity);
            paintVertex(pose, out, clipped.get(i), opacity);
            var last = clipped.get(i + 1);
            paintVertex(pose, out, last, opacity);
            paintVertex(pose, out, last, opacity);
        }
    }

    private static void paintVertex(PoseStack pose, VertexConsumer out, PaintVertex vertex, int opacity) {
        Vec3 point = vertex.point;
        out.addVertex(pose.last(), (float)point.x, (float)point.y, (float)point.z)
                .setUv(vertex.u, vertex.v).setColor(255, 255, 255, opacity);
    }

    private static List<PaintVertex> vertices(BlockPos pos, BlockState state) {
        var model = MC.getBlockRenderer().getBlockModel(state);
        var result = new ArrayList<PaintVertex>(24);
        Vec3 at = Vec3.atLowerCornerOf(pos).add(state.getOffset(MC.level, pos));
        var data = model.getModelData(MC.level, pos, state, MC.level.getModelData(pos));
        long seed = state.getSeed(pos);
        var random = RandomSource.create(seed);
        for (var direction : FACES) {
            if (!Block.shouldRenderFace(state, MC.level, pos, direction, pos.relative(direction))) continue;
            random.setSeed(seed);
            append(result, model.getQuads(state, direction, random, data, null), at);
        }
        random.setSeed(seed);
        append(result, model.getQuads(state, null, random, data, null), at);
        return result;
    }

    private static void append(List<PaintVertex> out, List<net.minecraft.client.renderer.block.model.BakedQuad> quads, Vec3 at) {
        for (var quad : quads) {
            int[] packed = quad.getVertices();
            int stride = packed.length / 4;
            var direction = quad.getDirection();
            Vec3 offset = at.add(direction.getStepX() * .003,
                    direction.getStepY() * .003, direction.getStepZ() * .003);
            for (int vertex = 0; vertex < 4; vertex++) {
                int start = vertex * stride;
                Vec3 vertexPosition = offset.add(Float.intBitsToFloat(packed[start]), Float.intBitsToFloat(packed[start + 1]),
                        Float.intBitsToFloat(packed[start + 2]));
                out.add(new PaintVertex(vertexPosition, Float.intBitsToFloat(packed[start + 4]), Float.intBitsToFloat(packed[start + 5])));
            }
        }
    }

    private static final class Flow {
        final Vec3 origin;
        final long start;
        final int duration;
        final List<MatterNetwork.Branch> branches = new ArrayList<>();

        Flow(MatterNetwork.Effect cue) {
            origin = cue.point();
            start = cue.start();
            duration = cue.duration();
        }

        void draw(PoseStack pose, MultiBufferSource buffers, Vec3 viewer, double age) {
            if (age < MatterReconstruction.DESCENT) return;
            var out = EnxadaMesh.layer(buffers, MatterClient.texture("white"));
            for (var branch : branches) {
                if (age < branch.start() || age > branch.end() + 24 || branch.to().distanceToSqr(viewer) > 72 * 72)
                    continue;
                double progress = Math.clamp((age - branch.start()) / Math.max(1, branch.end() - branch.start()), 0, 1);
                float alpha = (float)(1 - MatterAnimationTiming.ease((age - branch.end() - 8) / 16));
                Vec3 from = branch.from().add(0, .066, 0);
                Vec3 to = from.lerp(branch.to().add(0, .066, 0), progress);
                Vec3 direction = to.subtract(from);
                if (direction.lengthSqr() < .001) continue;
                Vec3 left = new Vec3(-direction.z, 0, direction.x).normalize().scale(.075 + .035 * alpha);
                if (left.lengthSqr() < .0001) left = new Vec3(.085, 0, 0);
                EnxadaMesh.quad(pose, out, from.subtract(left), from.add(left), to.add(left.scale(.60)),
                        to.subtract(left.scale(.44)), alpha, 0xffffff);
                Vec3 rim = left.scale(1.7);
                EnxadaMesh.quad(pose, out, from.subtract(rim), from.add(rim), to.add(rim), to.subtract(rim), alpha * .31f, 0xf1edff);
                Vec3 upper = new Vec3(0, .071, 0);
                EnxadaMesh.quad(pose, out, from, to, to.add(upper), from.add(upper), alpha * .8f, 0xffffff);
            }
        }
    }

    private record PaintVertex(Vec3 point, float u, float v) {}

    private abstract static class BlockSilhouette extends RenderType {
        static final RenderType BLOCKS = createLayer("matter_rebuild_mask", false);
        static final RenderType PAINT = createLayer("matter_rebuild_paint", true);

        private static RenderType createLayer(String name, boolean translucent) {
            return create(name, DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS, 4096, false, translucent, CompositeState.builder()
                            .setShaderState(new ShaderStateShard(BlindSight::silhouetteShader))
                            .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS, false, false))
                            .setTransparencyState(translucent ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_WRITE)
                            .createCompositeState(false));
        }

        private BlockSilhouette(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                                boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
            super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
        }
    }

    private static final class Paint {
        final long start;
        BlockState state;
        List<PaintVertex> vertices = List.of();

        Paint(long start) { this.start = start; }
    }
}
