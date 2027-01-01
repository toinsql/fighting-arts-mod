package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import fightingarts.FightingArts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * Desenha papelao no mundo: recortes finos com frente pintada, verso cru e beirada. Sao pecas comuns do jogo, entao pegam a luz
 * do lugar, entram na frente e atras das coisas e funcionam com shaders. O brilho e as petalas continuam em FloweryFx.
 */
final class PaperStage {
    /** Um desenho com comeco e fim. t em ticks. */
    interface Act { void draw(Board b, double t); }

    /** O que fica ligado enquanto o estado dos jogadores pedir. */
    interface Painter { void paint(Board b); }

    private record Show(double start, double life, Act act) {}

    static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/fx/paper.png");
    private static final Minecraft MC = Minecraft.getInstance();
    private static final List<Show> SHOWS = new ArrayList<>();
    private static final List<Painter> PAINTERS = new ArrayList<>();
    private static final int MAX = 160;
    /** Espessura de um papelao comum, em blocos. */
    static final float THICK = .07f;
    private static ClientLevel level;

    private PaperStage() {}

    static void install() { NeoForge.EVENT_BUS.addListener(PaperStage::render); }

    static void add(Painter painter) { PAINTERS.add(painter); }

    static void play(double life, Act act) {
        if (MC.level == null) return;
        follow();
        if (SHOWS.size() >= MAX) SHOWS.removeFirst();
        SHOWS.add(new Show(MC.level.getGameTime(), life, act));
    }

    private static void follow() {
        if (level == MC.level) return;
        level = MC.level;
        SHOWS.clear();
    }

    static RenderType type() { return RenderType.entityCutoutNoCull(SHEET); }

    private static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        follow();
        if (level == null || MC.player == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = level.getGameTime() + (double) partial, shown = ImpactFrames.shown(now);
        SHOWS.removeIf(s -> shown - s.start >= s.life || s.start - now > 200);
        var buffers = MC.renderBuffers().bufferSource();
        var board = new Board(new PoseStack(), buffers, event.getCamera().getPosition(), now, partial);
        for (Painter painter : List.copyOf(PAINTERS)) try {
            painter.paint(board);
        } catch (RuntimeException error) {
            PAINTERS.remove(painter);
            LogUtils.getLogger().error("A cardboard drawing stopped after an error", error);
        }
        for (Show show : List.copyOf(SHOWS)) {
            if (shown < show.start) continue;
            try {
                show.act.draw(board, shown - show.start);
            } catch (RuntimeException error) {
                SHOWS.remove(show);
                LogUtils.getLogger().error("A cardboard effect stopped after an error", error);
            }
        }
        buffers.endBatch();
    }

    /** Luz do lugar, no formato do jogo. */
    static int light(Vec3 at) { return MC.level == null ? LightTexture.FULL_BRIGHT : LevelRenderer.getLightColor(MC.level, BlockPos.containing(at.x, at.y + .4, at.z)); }

    /** A folha em que se desenha num quadro. */
    record Board(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 eye, double now, float partial) {
        boolean far(Vec3 at, double reach) { return at.distanceToSqr(eye) > reach * reach; }

        /** Comeca num lugar do mundo, virado para yaw: depois disto -z e a frente, x a direita e y para cima. Feche com pop. */
        PoseStack at(Vec3 at, double yaw) {
            pose.pushPose();
            pose.translate(at.x - eye.x, at.y - eye.y, at.z - eye.z);
            pose.mulPose(Axis.YP.rotationDegrees((float) (180 - yaw)));
            return pose;
        }

        void pop() { pose.popPose(); }

        /** Um recorte em pe no chao, de frente para yaw. lean = quanto ele ja tombou para a frente, em graus. */
        void stand(Paper p, Vec3 foot, double yaw, double lean, double w, double h, int light, int color) {
            at(foot, yaw);
            pose.mulPose(Axis.XP.rotationDegrees((float) -lean));
            piece(pose, buffers, p, (float) w, (float) h, THICK * (float) Math.max(1, h / 2), light, color);
            pop();
        }

        /** Um recorte solto no ar, com o meio em at, que gira no proprio plano e em volta dele. */
        void loose(Paper p, Vec3 at, double yaw, double pitch, double roll, double w, double h, int light, int color) {
            at(at, yaw);
            pose.mulPose(Axis.XP.rotationDegrees((float) pitch));
            pose.mulPose(Axis.ZP.rotationDegrees((float) roll));
            pose.translate(0, -h / 2, 0);
            piece(pose, buffers, p, (float) w, (float) h, .035f, light, color);
            pop();
        }

        /** Um recorte que olha para a camera. */
        void face(Paper p, Vec3 at, double roll, double w, double h, int light, int color) {
            var c = MC.gameRenderer.getMainCamera();
            loose(p, at, c.getYRot() + 180, c.getXRot(), roll, w, h, light, color);
        }

        /** Uma etiqueta com letras do jogo, que olha para a camera. */
        void tag(Component text, Vec3 at, double roll, double size, int color) {
            // De perto ela encolhe, para nao tapar a luta.
            size *= Math.clamp(at.distanceTo(eye) / 6, .42, 1.25);
            if (size <= .01) return;
            var c = MC.gameRenderer.getMainCamera();
            float wide = MC.font.width(text);
            double h = size * 1.9, w = Math.max(h * 2.2, size * (wide + 12) / 9.0);
            at(at, c.getYRot() + 180);
            pose.mulPose(Axis.XP.rotationDegrees(c.getXRot()));
            pose.mulPose(Axis.ZP.rotationDegrees((float) roll));
            pose.pushPose();
            pose.translate(0, -h / 2, 0);
            piece(pose, buffers, Paper.TAG, (float) w, (float) h, .05f, LightTexture.FULL_BRIGHT, -1);
            pose.popPose();
            pose.translate(0, 0, -.05);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            float k = (float) size / 9;
            pose.scale(-k, -k, k);
            pose.scale(-1, 1, 1);
            MC.font.drawInBatch(text, -wide / 2, -4, color, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
            pop();
        }

        /** Uma corda fina que pendura uma peca. */
        void string(Vec3 from, Vec3 to, int light) {
            Vec3 way = to.subtract(from), side = way.cross(eye.subtract(from)).normalize().scale(.018);
            var out = buffers.getBuffer(type());
            var m = pose.last();
            float u = (Paper.WHITE.x + 4) / Paper.WIDTH, v = (Paper.WHITE.y + 4) / Paper.HEIGHT;
            for (Vec3 q : new Vec3[]{from.subtract(side), from.add(side), to.add(side), to.subtract(side)})
                out.addVertex(m, (float) (q.x - eye.x), (float) (q.y - eye.y), (float) (q.z - eye.z)).setColor(0xfff0e6c8).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, 0, 1, 0);
        }
    }

    /** O recorte em si, com o pe no zero, a frente para -z e a beirada feita de camadas. */
    static void piece(PoseStack pose, MultiBufferSource buffers, Paper p, float w, float h, float thick, int light, int color) {
        if (w <= .004 || h <= .004) return;
        var out = buffers.getBuffer(type());
        sheet(pose, out, p, w, h, thick / 2, .5f, light, mul(color, 0xffffffff), 1);
        for (int i = 0; i < 3; i++) sheet(pose, out, p, w, h, thick * (.25f - .25f * i), .5f, light, mul(color, i == 1 ? 0xff9a8468 : 0xfffff0d8), i == 2 ? 1 : -1);
        sheet(pose, out, p, w, h, -thick / 2, 0, light, color, -1);
    }

    /** O mesmo recorte pintado dos dois lados: os brinquedos da mao, que giram o tempo todo. */
    static void toy(PoseStack pose, MultiBufferSource buffers, Paper p, float w, float h, float thick, int light) {
        piece(pose, buffers, p, w, h, thick, light, -1);
        sheet(pose, buffers.getBuffer(type()), p, w, h, thick / 2 + .003f, 0, light, -1, 1);
    }

    private static void sheet(PoseStack pose, VertexConsumer out, Paper p, float w, float h, float z, float back, int light, int color, int way) {
        var m = pose.last();
        // Visto de frente (de -z) o lado direito do desenho fica em -x.
        float u0 = p.x / Paper.WIDTH + back, u1 = (p.x + p.w) / Paper.WIDTH + back, v0 = p.y / Paper.HEIGHT, v1 = (p.y + p.h) / Paper.HEIGHT, x = w / 2;
        vertex(out, m, x, 0, z, u0, v1, light, color, way);
        vertex(out, m, -x, 0, z, u1, v1, light, color, way);
        vertex(out, m, -x, h, z, u1, v0, light, color, way);
        vertex(out, m, x, h, z, u0, v0, light, color, way);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose m, float x, float y, float z, float u, float v, int light, int color, int way) {
        out.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, 0, .35f, .94f * way);
    }

    /** Uma caixa lisa no espaco de m. front e a cor das faces que olham para a frente, back a das outras. */
    static void box(PoseStack pose, VertexConsumer out, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int light, int front, int back) {
        float[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y1, z0}, {x0, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] faces = {{1, 0, 3, 2}, {4, 5, 6, 7}, {0, 4, 7, 3}, {5, 1, 2, 6}, {3, 7, 6, 2}, {0, 1, 5, 4}};
        float[][] n = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        float u = (Paper.WHITE.x + 4) / Paper.WIDTH, v = (Paper.WHITE.y + 4) / Paper.HEIGHT;
        var last = pose.last();
        var q = new org.joml.Vector3f();
        for (int i = 0; i < 6; i++) {
            m.transformDirection(q.set(n[i])).normalize();
            int color = q.z > .5 ? back : front;
            float nx = q.x, ny = q.y, nz = q.z;
            for (int k : faces[i]) {
                m.transformPosition(q.set(c[k]));
                out.addVertex(last, q.x, q.y, q.z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, nx, ny, nz);
            }
        }
    }

    static int mul(int a, int b) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) out |= (a >>> s & 255) * (b >>> s & 255) / 255 << s;
        return out;
    }

    static int mix(int a, int b, double k) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) out |= (int) Math.round((a >>> s & 255) * (1 - k) + (b >>> s & 255) * k) << s;
        return out;
    }

    /** Passa do ponto e volta. */
    static double pop(double t) {
        if (t <= 0) return 0;
        if (t >= 1) return 1;
        double u = t - 1;
        return 1 + 2.4 * u * u * u + 1.4 * u * u;
    }
}
