package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fightingarts.Boxe;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.FightingArts;
import fightingarts.MobFrame;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import static fightingarts.client.fx.Pen.ease;

/** As luvas vermelhas nos dois punhos, o couro que fica em brasa, as fitas brancas do pulso que chegam depois, e o lugar de cada punho no mundo. */
final class BoxeModel {
    private static final ResourceLocation LEATHER = id("boxe_gloves"), HOT = id("boxe_gloves_hot");
    private static final ModelPart RIGHT = bake(1), LEFT = bake(-1);
    /** Onde o pulso e o punho ficam no braco, em blocos a partir do ombro. */
    private static final float WRIST = 4.2f / 16, FIST = 8.6f / 16;

    private BoxeModel() {}

    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/entity/" + name + ".png"); }

    /** in = para que lado fica o corpo: +1 no braco direito. O espaco e o do braco: o ombro no zero e a mao para +y. */
    private static ModelPart bake(int in) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        boolean flip = in < 0;
        root.addOrReplaceChild("fist", CubeListBuilder.create().texOffs(0, 0).mirror(flip).addBox(-3, 5.2f, -3, 6, 6, 6, new CubeDeformation(.15f)), PartPose.offset(-in, 0, 0));
        root.addOrReplaceChild("thumb", CubeListBuilder.create().texOffs(24, 0).mirror(flip).addBox(-1, 0, -1, 2, 4, 2, new CubeDeformation(.2f)), PartPose.offsetAndRotation(-in + in * 2.9f, 5.8f, -2.2f, -.18f, 0, in * -.14f));
        root.addOrReplaceChild("cuff", CubeListBuilder.create().texOffs(0, 12).mirror(flip).addBox(-2.5f, 2.6f, -2.5f, 5, 3, 5, new CubeDeformation(.12f)), PartPose.offset(-in, 0, 0));
        return LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    /** Uma luva no espaco do braco. burn: 0 couro frio, 1 em brasa. */
    private static void glove(PoseStack pose, MultiBufferSource buffers, int light, boolean right, float slim, double burn, double now) {
        var part = right ? RIGHT : LEFT;
        pose.pushPose();
        pose.translate((right ? slim : -slim) / 16, 0, 0);
        part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(LEATHER)), burn > .2 ? LightTexture.pack(Math.max(LightTexture.block(light), (int) (4 + 8 * burn)), LightTexture.sky(light)) : light, OverlayTexture.NO_OVERLAY);
        if (burn > .02) {
            double beat = .86 + .14 * Math.sin(now * .45 + (right ? 0 : 1.7));
            part.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(HOT)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, (int) (255 * Math.clamp(burn * beat, 0, 1)) << 24 | 0xffffff);
        }
        pose.popPose();
    }

    private static float slim(AbstractClientPlayer p) { return p.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM ? .5f : 0; }

    /** As luvas ja estao calcadas? Nas cenas elas aparecem e somem no tempo de Boxe.TIMING. */
    static boolean worn(StyleState s, double now) {
        if (s.phase().equals("OFF")) return false;
        String clip = EnxadaAnimationTiming.transition(s.phase(), s.mode());
        var time = clip == null ? null : Boxe.timing(clip);
        if (time == null) return true;
        double t = (now - s.phaseStart()) / 20;
        if (time.sheath() >= 0) return t < time.sheath();
        return time.draw() < 0 || t >= time.draw();
    }

    /** Quanto o couro queima: cada brasa acesa esquenta um pouco, cinco acendem, e desperto fica sempre em chamas. */
    static double burn(AbstractClientPlayer p, StyleState s, double now) {
        if (s.phase().equals(StyleService.AWAKENING)) {
            double t = now - s.phaseStart();
            return .55 * ease((t - 22) / 6) + .45 * ease((t - Boxe.IMPACT + 2) / 4);
        }
        if (!s.phase().equals("ACTIVE")) return 0;
        double wet = p.isInWater() ? .35 : 1;
        if (s.mode() == StyleMode.AWAKENED) return wet;
        var k = BoxeClient.state(p);
        if (k == null) return 0;
        if (k.hot()) return wet;
        return k.embers() >= Boxe.EMBERS ? wet : .11 * k.embers() * wet;
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        double now = p.level().getGameTime() + (double) partial;
        if (!worn(s, now)) {
            hang(pose, buffers, light, m);
            return;
        }
        double burn = burn(p, s, now);
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var spot = new Vec3[2][2];
        ModelPart[] arms = {m.rightArm, m.leftArm};
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            arms[i].translateAndRotate(pose);
            glove(pose, buffers, light, i == 0, slim(p), burn, now);
            float x = (i == 0 ? -1 : 1) / 16f;
            for (int j = 0; j < 2; j++) {
                var at = pose.last().pose().transformPosition(new Vector3f(x, j == 0 ? WRIST : FIST, 0));
                spot[i][j] = eye.add(at.x, at.y, at.z);
            }
            pose.popPose();
        }
        BoxeVfx.step(p, now, spot);
        ribbons(pose, buffers, light, p, now, spot, eye);
    }

    /** Estilo guardado: o par fica pendurado pelo cadarco no lado do quadril. */
    private static void hang(PoseStack pose, MultiBufferSource buffers, int light, PlayerModel<?> m) {
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            m.body.translateAndRotate(pose);
            pose.translate(-5.2f / 16, 9.2f / 16, (i == 0 ? -1.9f : 1.9f) / 16);
            pose.mulPose(Axis.YP.rotationDegrees(i == 0 ? 90 : 78));
            pose.mulPose(Axis.XP.rotationDegrees(i == 0 ? 6 : 12));
            pose.scale(.56f, .56f, .56f);
            pose.translate((i == 0 ? 1 : -1) / 16f, -2.6f / 16, 0);
            glove(pose, buffers, light, i == 0, 0, 0, 0);
            pose.popPose();
        }
    }

    /** Em primeira pessoa. O espaco ja e o do braco solto. */
    static void hand(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, boolean right, double now) {
        if (worn(s, now)) glove(pose, buffers, light, right, slim(p), burn(p, s, now), now);
    }

    static void mob(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity actor, ModelPart[] parts, MobFrame f, double now) {
        double burn = f.action().equals("awaken") ? ease((now - f.start() - 20) / 18) : f.empowered() && !actor.isInWater() ? 1 : 0;
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            parts[2 + i].translateAndRotate(pose);
            glove(pose, buffers, light, i == 0, 0, burn, now);
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- as fitas do pulso
    private static final int KNOTS = 5;
    private static final double LINK = .105;

    /** Quatro fitas: duas em cada pulso. Cada no cai, perde velocidade e e puxado pelo anterior, entao a ponta sempre chega por ultimo. */
    private static final class Ribbons {
        final Vec3[][] at = new Vec3[4][KNOTS], was = new Vec3[4][KNOTS];
        double time;
    }

    private static final Map<Integer, Ribbons> RIBBONS = new HashMap<>();

    private static void ribbons(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, double now, Vec3[][] spot, Vec3 eye) {
        if (RIBBONS.size() > 64) RIBBONS.clear();
        var r = RIBBONS.computeIfAbsent(p.getId(), x -> new Ribbons());
        double dt = now - r.time;
        boolean fresh = r.at[0][0] == null || dt < 0 || dt > 6 || r.at[0][0].distanceToSqr(spot[0][0]) > 9;
        r.time = now;
        int steps = Math.clamp((int) Math.ceil(dt / .34), 1, 12);
        Vec3 body = p.getPosition(1).add(0, 1, 0);
        for (int i = 0; i < 4; i++) {
            Vec3[] hand = spot[i / 2];
            Vec3 along = hand[1].subtract(hand[0]).normalize(), out = along.cross(new Vec3(0, 1, 0));
            out = out.lengthSqr() < .01 ? new Vec3(1, 0, 0) : out.normalize();
            // Nascem no lado de tras do pulso, uma de cada lado.
            Vec3 root = hand[0].add(out.scale(i % 2 == 0 ? .10 : -.10)).add(0, .02, 0);
            for (int j = 0; j < KNOTS; j++) if (fresh) r.at[i][j] = r.was[i][j] = root.add(0, -LINK * j, 0);
            if (fresh || dt <= 0) continue;
            double h = dt / steps;
            Vec3 from = r.at[i][0];
            for (int n = 1; n <= steps; n++) {
                r.at[i][0] = from.lerp(root, (double) n / steps);
                for (int j = 1; j < KNOTS; j++) {
                    Vec3 v = r.at[i][j].subtract(r.was[i][j]).scale(Math.pow(.80, h)), drift = new Vec3(Math.sin(now * .21 + i * 2 + j), 0, Math.cos(now * .17 + i + j)).scale(.0022 * h);
                    r.was[i][j] = r.at[i][j];
                    r.at[i][j] = r.at[i][j].add(v).add(drift).add(0, -.030 * h * h, 0);
                }
                for (int j = 1; j < KNOTS; j++) {
                    Vec3 way = r.at[i][j].subtract(r.at[i][j - 1]);
                    double l = way.length();
                    if (l > 1e-4) r.at[i][j] = r.at[i][j - 1].add(way.scale(Math.min(l, LINK) / l));
                    // Nao entram no peito.
                    Vec3 in = r.at[i][j].subtract(body).multiply(1, 0, 1);
                    if (in.length() < .24 && Math.abs(r.at[i][j].y - body.y) < .5) r.at[i][j] = r.at[i][j].add(in.normalize().scale(.24 - in.length()));
                }
            }
        }
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(LEATHER));
        var flat = new PoseStack().last();
        for (int i = 0; i < 4; i++) for (int j = 1; j < KNOTS; j++) {
            Vec3 a = r.at[i][j - 1].subtract(eye), b = r.at[i][j].subtract(eye), d = b.subtract(a);
            Vec3 w = d.cross(a.add(b));
            if (d.lengthSqr() < 1e-7 || w.lengthSqr() < 1e-9) continue;
            w = w.normalize().scale(.034);
            float v0 = (20 + (j - 1) * 2.5f) / 32, v1 = (20 + j * 2.5f) / 32;
            corner(out, flat, a.subtract(w), 24 / 64f, v0, light);
            corner(out, flat, b.subtract(w), 24 / 64f, v1, light);
            corner(out, flat, b.add(w), 26 / 64f, v1, light);
            corner(out, flat, a.add(w), 26 / 64f, v0, light);
        }
    }

    private static void corner(com.mojang.blaze3d.vertex.VertexConsumer out, PoseStack.Pose pose, Vec3 at, float u, float v, int light) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
