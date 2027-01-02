package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.Bastao;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.FightingArts;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Pose;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static fightingarts.Bastao.*;
import static fightingarts.client.fx.Pen.ease;

/**
 * O bastao. Fechado ele cabe na mao, e cinco gomos saem um de dentro do outro ate ele ficar maior que o lutador. O
 * comprimento, o lugar onde a mao segura e o giro dentro da mao vem da trilha de cada clipe (Bastao.Timing.staff). Os aneis
 * da Crosta sao blocos de verdade espetados nele. Daqui sai tambem por onde as duas pontas passaram, que e o rastro.
 */
final class BastaoModel {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SKIN = texture("bastao"), GLOW = texture("bastao_brilho");
    static final double SHUT = 8.5, OPEN = 32;
    private static final int FACES = 8;
    private static final float[] COS = new float[FACES + 1], SIN = new float[FACES + 1];
    static {
        for (int i = 0; i <= FACES; i++) {
            double a = Math.TAU * (i + .5) / FACES;
            COS[i] = (float) (Math.cos(a) / Math.cos(Math.PI / FACES));
            SIN[i] = (float) (Math.sin(a) / Math.cos(Math.PI / FACES));
        }
    }

    /** Uma lembranca de onde o bastao estava. */
    record Line(double time, Vec3 front, Vec3 back) {}

    /** O que a mao mostrou por ultimo, para a troca de clipe nao pular. */
    private static final class Grip {
        String clip = "";
        double switched = -99, time = -99;
        double[] now = {SHUT, 0, 0}, from = now;
    }

    private static final Map<Integer, Deque<Line>> TRAILS = new HashMap<>();
    private static final Map<Integer, Grip> GRIPS = new HashMap<>(), EYES = new HashMap<>();

    private BastaoModel() {}

    private static ResourceLocation texture(String name) { return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/entity/" + name + ".png"); }

    static void forget() {
        TRAILS.clear();
        GRIPS.clear();
        EYES.clear();
    }

    static Map<Integer, Deque<Line>> trails() { return TRAILS; }

    /** O bastao daquele lutador como foi desenhado agora ha pouco, ou null. */
    static Line line(Entity e, double now) {
        var t = TRAILS.get(e.getId());
        return t == null || t.isEmpty() || Math.abs(now - t.getLast().time) > 3 ? null : t.getLast();
    }

    // ---------------------------------------------------------------- a malha

    /** Um gomo de oito lados, de z0 a z1. row = qual faixa do desenho, mid = que z fica no meio dela. */
    private static void tube(PoseStack.Pose at, VertexConsumer out, double z0, double z1, double half, int row, double mid, int light, int color) {
        if (z1 - z0 < .01) return;
        float a = (float) (z0 / 16), b = (float) (z1 / 16), r = (float) (half / 16), u0 = (float) ((64 + (z0 - mid) * 2) / 128), u1 = (float) ((64 + (z1 - mid) * 2) / 128);
        // Um gomo maior que o desenho estica ele.
        if (u0 < 0 || u1 > 1) { u0 = 0; u1 = 1; }
        for (int i = 0; i < FACES; i++) {
            float v0 = (row * 8 + i) / 64f, v1 = (row * 8 + i + 1) / 64f, nx = (float) Math.cos(Math.TAU * (i + 1) / FACES), ny = (float) Math.sin(Math.TAU * (i + 1) / FACES);
            spot(at, out, COS[i] * r, SIN[i] * r, a, u0, v0, nx, ny, 0, light, color);
            spot(at, out, COS[i + 1] * r, SIN[i + 1] * r, a, u0, v1, nx, ny, 0, light, color);
            spot(at, out, COS[i + 1] * r, SIN[i + 1] * r, b, u1, v1, nx, ny, 0, light, color);
            spot(at, out, COS[i] * r, SIN[i] * r, b, u1, v0, nx, ny, 0, light, color);
        }
    }

    /** A tampa de um gomo. */
    private static void lid(PoseStack.Pose at, VertexConsumer out, double z, double half, int way, int light, int color) {
        float r = (float) (half / 16), d = (float) (z / 16);
        for (int i = 0; i < FACES; i += 2) {
            int j = i + 1, k = (i + 2) % FACES;
            float[][] p = {{0, 0}, {COS[i], SIN[i]}, {COS[j], SIN[j]}, {COS[k], SIN[k]}};
            for (float[] q : p) spot(at, out, q[0] * r, q[1] * r, d, (4 + q[0] * 3.6f) / 128, (36 + q[1] * 3.6f) / 64, 0, 0, way, light, color);
        }
    }

    private static void spot(PoseStack.Pose at, VertexConsumer out, float x, float y, float z, float u, float v, float nx, float ny, float nz, int light, int color) {
        out.addVertex(at, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, nx, ny, nz);
    }

    private static void mesh(PoseStack.Pose at, VertexConsumer out, double length, double grow, int light, int color) {
        double half = length / 2, cap = 1.9, sleeve = Math.min(3.5, half - .6), reach = Math.max(0, half - cap - sleeve), step = reach * .52;
        tube(at, out, -sleeve, sleeve, 1.15 + grow, 0, 0, light, color);
        for (int way = -1; way <= 1; way += 2) {
            lid(at, out, way * sleeve, 1.15 + grow, way, light, color);
            double a = way * sleeve, b = way * (sleeve + step), c = way * (half - cap), d = way * half;
            tube(at, out, Math.min(a, b), Math.max(a, b), .92 + grow, 1, b - way * 28, light, color);
            lid(at, out, b, .92 + grow, way, light, color);
            tube(at, out, Math.min(b, c), Math.max(b, c), .72 + grow, 2, c - way * 28, light, color);
            tube(at, out, Math.min(c, d), Math.max(c, d), 1.3 + grow, 3, (c + d) / 2, light, color);
            lid(at, out, c, 1.3 + grow, -way, light, color);
            lid(at, out, d, 1.3 + grow, way, light, color);
        }
    }

    /** O bastao no espaco da mao: origem no punho, a ponta da frente para -z. length e grip em dezesseis avos de bloco. */
    static void staff(PoseStack pose, MultiBufferSource buffers, int light, double length, double grip, int glow) { staff(pose, buffers, light, length, grip, glow, .012); }

    /** skin = quanto a camada que brilha fica por fora. O gigante precisa de mais, senao as duas brigam de perto. */
    static void staff(PoseStack pose, MultiBufferSource buffers, int light, double length, double grip, int glow, double skin) {
        pose.pushPose();
        pose.translate(0, 0, -grip / 16);
        mesh(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), length, 0, light, -1);
        mesh(pose.last(), buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), length, skin, LightTexture.FULL_BRIGHT, glow);
        pose.popPose();
    }

    static int glow(boolean awake) { return awake ? 0xffffffff : 0xb0c8f0e8; }

    /** Os aneis da Crosta: blocos daquele chao espetados perto das pontas. */
    private static void rings(PoseStack pose, MultiBufferSource buffers, int light, int layers, BlockState block, double length, double grip, double born, double fat) {
        if (layers <= 0 || length < 20) return;
        double[] spot = {-grip - length / 2 + 4.4, -grip + length / 2 - 4.4, -grip - length / 2 + 9.4};
        for (int i = 0; i < Math.min(3, layers); i++) {
            double size = fat * (i == 0 ? 5.6 : i == 1 ? 5.0 : 4.4) * (i == layers - 1 ? born : 1);
            pose.pushPose();
            pose.translate(0, 0, spot[i] / 16);
            pose.mulPose(Axis.ZP.rotationDegrees(20 + i * 37));
            pose.mulPose(Axis.XP.rotationDegrees(i == 1 ? -7 : 6));
            pose.scale((float) (size / 16), (float) (size / 16), (float) (size * .74 / 16));
            pose.translate(-.5, -.5, -.5);
            MC.getBlockRenderer().renderSingleBlock(block, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- na mao

    /** Onde esta a trilha agora: {comprimento, punho, giro}, ou null quando o bastao nao esta na mao. */
    private static double[] held(AbstractClientPlayer p, StyleState s, double now, boolean fp) {
        if (s.phase().equals("OFF")) return null;
        boolean active = s.phase().equals("ACTIVE");
        var move = active ? BastaoAnimation.current(p, now) : null;
        String clip = active ? move == null ? null : move.clip() : EnxadaAnimationTiming.transition(s.phase(), s.mode());
        double t = (now - (move != null ? move.start() : s.phaseStart())) / 20;
        if (active && DefenseClient.pose(p, s) != null) clip = null;
        var time = clip == null ? null : Bastao.timing(clip);
        if (time != null && !active && (time.sheath() >= 0 ? t >= time.sheath() : time.draw() >= 0 && t < time.draw())) return null;
        var k = BastaoClient.state(p);
        if (active && k != null) {
            double age = now - k.start();
            if (k.thrown() || k.action() == SKIP && age >= SKIP_AT || k.action() == COLUMN && age >= DRIVE_AT && age < SHRINK_TO) return null;
        }
        double[] want = time == null ? null : time.staff(clip.equals("glide") || clip.equals("await") ? t % time.length() : t, fp);
        if (want == null) want = new double[]{OPEN, fp ? 4 : 8, 0};
        var g = (fp ? EYES : GRIPS).computeIfAbsent(p.getId(), x -> new Grip());
        String name = clip == null ? "" : clip + (move != null ? move.start() : s.phaseStart());
        if (!name.equals(g.clip) || now < g.time) {
            g.from = now - g.time > 3 || now < g.time ? want : g.now;
            g.clip = name;
            g.switched = now;
        }
        g.time = now;
        double k1 = ease((now - g.switched) / 2.5), turn = Math.IEEEremainder(want[2] - g.from[2], 360);
        g.now = k1 >= 1 ? want : new double[]{g.from[0] + (want[0] - g.from[0]) * k1, g.from[1] + (want[1] - g.from[1]) * k1, want[2] - turn * (1 - k1)};
        return g.now;
    }

    static void note(int key, Vec3 front, Vec3 back, double now) {
        var t = TRAILS.computeIfAbsent(key, x -> new ArrayDeque<>());
        if (!t.isEmpty() && now < t.getLast().time) t.clear();
        if (!t.isEmpty() && now - t.getLast().time < .12) t.removeLast();
        t.addLast(new Line(now, front, back));
        while (t.size() > 48 || now - t.getFirst().time > 6) t.removeFirst();
    }

    private static Vec3 world(Matrix4f at, double z, Vec3 eye) {
        var v = at.transformPosition(new Vector3f(0, 0, (float) (z / 16)));
        return eye.add(v.x, v.y, v.z);
    }

    private static Matrix4f bone(PlayerModel<?> m, AbstractClientPlayer p, Pose frame) {
        var pose = new PoseStack();
        m.rightArm.translateAndRotate(pose);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.translate(SwordModel.slimHandOffset(p, false) / 16, 0, 0);
        return new Matrix4f(pose.last().pose()).mul(BastaoAnimation.inside(frame, "right_item", "right_arm"));
    }

    private static void crust(PoseStack pose, MultiBufferSource buffers, int light, Entity p, double[] h, double now, double fat) {
        var k = BastaoClient.state(p);
        if (k == null || k.layers() == 0) return;
        rings(pose, buffers, light, k.layers(), Block.stateById(k.earth()), h[0], h[1], BastaoStage.taken(p, now), fat);
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.swords().size() != 1) return;
        double now = p.level().getGameTime() + (double) partial;
        Pose frame = s.phase().equals("OFF") ? BastaoAnimation.rest() : BastaoAnimation.drawn(p);
        if (frame == null) return;
        boolean awake = s.mode() == StyleMode.AWAKENED, active = s.phase().equals("ACTIVE");
        double[] h = held(p, s, now, false);
        if (h == null) {
            if (active) return;
            var hip = new PoseStack();
            m.body.translateAndRotate(hip);
            hip.mulPose(Axis.ZP.rotationDegrees(180));
            hip.translate(0, -12 / 16f, 0);
            pose.pushPose();
            pose.mulPose(new Matrix4f(hip.last().pose()).mul(BastaoAnimation.inside(frame, "waist", "torso")));
            staff(pose, buffers, light, SHUT, 0, glow(awake));
            pose.popPose();
            return;
        }
        pose.pushPose();
        pose.mulPose(bone(m, p, frame));
        pose.mulPose(Axis.XP.rotationDegrees((float) h[2]));
        staff(pose, buffers, light, h[0], h[1], glow(awake));
        if (active) crust(pose, buffers, light, p, h, now, 1);
        var at = pose.last().pose();
        Vec3 eye = MC.gameRenderer.getMainCamera().getPosition();
        note(p.getId(), world(at, -h[1] - h[0] / 2, eye), world(at, -h[1] + h[0] / 2, eye), now);
        pose.popPose();
    }

    /** O bastao em primeira pessoa. A matriz diz onde esta o braco. */
    static void hands(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, Matrix4f right, Matrix4f left, float partial) {
        if (s.swords().size() != 1) return;
        double now = p.level().getGameTime() + (double) partial;
        double[] h = held(p, s, now, true);
        if (h == null) return;
        pose.pushPose();
        pose.mulPose(new Matrix4f(right).translate(SwordModel.slimHandOffset(p, false) / 16, 0, 0).mul(BastaoAnimation.inside(frame, "right_item", "right_arm")));
        pose.mulPose(Axis.XP.rotationDegrees((float) h[2]));
        staff(pose, buffers, light, h[0], h[1], glow(s.mode() == StyleMode.AWAKENED));
        if (s.phase().equals("ACTIVE")) crust(pose, buffers, light, p, h, now, .74);
        var camera = MC.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition(), ahead = new Vec3(camera.getLookVector()), up = new Vec3(camera.getUpVector()), across = new Vec3(camera.getLeftVector()).scale(-1);
        // A mao e desenhada com uma lente de 70 graus, o mundo com a do jogador. Isto poe o rastro em cima da ponta nas duas.
        double lens = Math.tan(Math.toRadians(MC.options.fov().get() / 2.0)) / Math.tan(Math.toRadians(35));
        var at = pose.last().pose();
        Vec3[] tip = new Vec3[2];
        for (int i = 0; i < 2; i++) {
            var v = at.transformPosition(new Vector3f(0, 0, (float) ((-h[1] + (i == 0 ? -1 : 1) * h[0] / 2) / 16)));
            var w = new Vec3(v.x, v.y, v.z);
            tip[i] = eye.add(across.scale(w.dot(across) * lens)).add(up.scale(w.dot(up) * lens)).add(ahead.scale(w.dot(ahead)));
        }
        note(p.getId(), tip[0], tip[1], now);
        pose.popPose();
    }

    /** O bastao na mao de uma criatura. */
    static void mob(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity actor, ModelPart[] parts, Pose frame, ItemStack stack) {
        double now = actor.level().getGameTime() + (double) MC.getTimer().getGameTimeDeltaPartialTick(false);
        pose.pushPose();
        parts[2].translateAndRotate(pose);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(BastaoAnimation.inside(frame, "right_item", "right_arm"));
        staff(pose, buffers, light, OPEN + 6, 10, glow(false));
        var at = pose.last().pose();
        Vec3 eye = MC.gameRenderer.getMainCamera().getPosition();
        note(actor.getId(), world(at, -10 - 19, eye), world(at, 9, eye), now);
        pose.popPose();
    }
}
