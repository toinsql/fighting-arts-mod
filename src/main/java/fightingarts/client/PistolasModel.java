package fightingarts.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.FightingArts;
import fightingarts.Pistolas;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Pose;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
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
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static fightingarts.Pistolas.*;
import static fightingarts.client.fx.Pen.ease;

/**
 * As duas pistolas. O desenho vem de tools/art/pistolas_gun.py em partes que se mexem sozinhas: no tiro o ferrolho volta e a
 * mandibula da cobra abre, na recarga o pente cai, na tecla 3 a mini uzi cresce em volta. Daqui sai tambem onde esta cada
 * cano no mundo, que e de onde os efeitos nascem.
 */
final class PistolasModel {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation[] SKIN = {texture("preta"), texture("marfim")};
    private static final ResourceLocation GLOW = texture("brilho");

    private record Face(Vector3f[] at, float[] u, float[] v, Vector3f normal) {}
    private record Part(Vector3f pivot, List<Face> faces) {}

    private static final Map<String, Part> PARTS = new LinkedHashMap<>();
    /** Quando cada arma de cada lutador atirou pela ultima vez: {direita, esquerda}. */
    private static final Map<Integer, double[]> SHOTS = new HashMap<>();
    /** Onde estava cada cano no ultimo quadro, e em que tick. */
    private static final Map<Integer, Barrel[]> BARRELS = new HashMap<>();

    /** @param at boca do cano, @param way para onde ela aponta, @param side a direita da arma, @param time quando foi desenhada */
    record Barrel(Vec3 at, Vec3 way, Vec3 side, double time) {}

    private PistolasModel() {}

    private static ResourceLocation texture(String name) { return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/entity/pistolas_" + name + ".png"); }

    static void forget() {
        SHOTS.clear();
        BARRELS.clear();
    }

    static void fired(Entity e, int hands, double now) {
        var s = SHOTS.computeIfAbsent(e.getId(), x -> new double[]{-99, -99});
        for (int i = 0; i < 2; i++) if ((hands & 1 << i) != 0) s[i] = now;
    }

    /** O cano daquela mao, ou null se ela nao foi desenhada agora ha pouco. */
    static Barrel barrel(Entity e, int hand, double now) {
        var b = BARRELS.get(e.getId());
        return b == null || b[hand] == null || Math.abs(now - b[hand].time) > 3 ? null : b[hand];
    }

    private static Vector3f vec(JsonArray a) { return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }

    private static void load() {
        if (!PARTS.isEmpty()) return;
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "styles/pistolas_gun.json");
        try (var reader = new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(reader).getAsJsonObject();
            float size = all.get("size").getAsFloat();
            var grip = vec(all.getAsJsonArray("grip"));
            for (var e : all.getAsJsonObject("parts").entrySet()) {
                var part = new Part(vec(e.getValue().getAsJsonObject().getAsJsonArray("pivot")), new ArrayList<>());
                for (var raw : e.getValue().getAsJsonObject().getAsJsonArray("cubes")) cube(part, raw.getAsJsonObject(), grip, size);
                PARTS.put(e.getKey(), part);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("pistolas gun", e);
        }
    }

    /** Os eixos de cada face: por onde u cresce, por onde v desce, para onde ela olha. Iguais aos de pistolas_gun.py. */
    private static void cube(Part part, JsonObject o, Vector3f grip, float size) {
        Vector3f a = vec(o.getAsJsonArray("from")), b = vec(o.getAsJsonArray("to"));
        float tilt = (float) Math.toRadians(o.get("tilt").getAsFloat());
        for (var f : o.getAsJsonObject("uv").entrySet()) {
            int[] axis = switch (f.getKey()) {
                case "north" -> new int[]{0, 1, 2, -1};
                case "south" -> new int[]{0, 1, 2, 1};
                case "west" -> new int[]{2, 1, 0, -1};
                case "east" -> new int[]{2, 1, 0, 1};
                case "down" -> new int[]{0, 2, 1, -1};
                default -> new int[]{0, 2, 1, 1};
            };
            var spot = f.getValue().getAsJsonArray();
            float x = spot.get(0).getAsFloat(), y = spot.get(1).getAsFloat(), w = spot.get(2).getAsFloat(), h = spot.get(3).getAsFloat();
            var at = new Vector3f[4];
            float[] u = new float[4], v = new float[4];
            for (int i = 0; i < 4; i++) {
                int du = i == 1 || i == 2 ? 1 : 0, dv = i > 1 ? 1 : 0;
                var q = new Vector3f();
                q.setComponent(axis[2], axis[3] > 0 ? b.get(axis[2]) : a.get(axis[2]));
                q.setComponent(axis[0], du == 0 ? a.get(axis[0]) : b.get(axis[0]));
                q.setComponent(axis[1], dv == 0 ? b.get(axis[1]) : a.get(axis[1]));
                if (tilt != 0) q.sub(grip).rotateX(tilt).add(grip);
                at[i] = q;
                u[i] = (x + du * w) / size;
                v[i] = (y + dv * h) / size;
            }
            var n = new Vector3f();
            n.setComponent(axis[2], axis[3]);
            if (tilt != 0) n.rotateX(tilt);
            part.faces.add(new Face(at, u, v, n));
        }
    }

    private static void part(PoseStack pose, VertexConsumer out, String name, int light, int color) {
        var last = pose.last();
        for (var f : PARTS.get(name).faces) for (int i = 0; i < 4; i++)
            out.addVertex(last, f.at[i].x / 16, f.at[i].y / 16, f.at[i].z / 16).setColor(color).setUv(f.u[i], f.v[i]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(last, f.normal.x, f.normal.y, f.normal.z);
    }

    /**
     * Como a arma esta neste instante.
     * @param kick quanto o ferrolho esta atras, @param jaw quanto a boca esta aberta, @param uzi quanto ela ja virou mini uzi
     * @param loaded o pente esta no lugar, @param eye cor do brilho dos olhos, com alfa
     */
    private record Look(double kick, double jaw, double uzi, boolean loaded, int eye) {
        static final Look STILL = new Look(0, 0, 0, true, 0x90ffc850);
    }

    private static Look look(Entity p, int hand, boolean awake, Pistolas.Status k, double now) {
        var shot = SHOTS.get(p.getId());
        double since = shot == null ? 99 : now - shot[hand], kick = since < 0 ? 0 : 1 - ease((since - .4) / 2.6), jaw = since < 0 ? 0 : 1 - ease((since - .8) / 4.5), uzi = 0;
        boolean loaded = true, fang = false;
        if (k != null) {
            double age = now - k.start();
            boolean mine = awake || hand == 0;
            if (k.action() == UZI && mine) uzi = Math.min(1, ease((age - 1) / 3.5) * 1.12);
            if (k.action() == COOL && mine) uzi = 1 - ease((age - (awake ? 7 : 9)) / 3);
            loaded = k.action() != RELOAD || age < 4 || age >= LOADED_AT - 2;
            fang = k.rounds()[2] > 0;
            if (k.action() == BROOD || k.action() == SHOT) jaw = Math.max(jaw, ease((age - 3) / 4) * (1 - ease((age - 22) / 6)) * .8);
        }
        int glow = fang ? 0xffe4ff9a : awake ? 0xffb8ff4a : 0x90ffc850;
        return new Look(kick, jaw, uzi, loaded, glow);
    }

    /** Uma pistola no espaco da mao: origem no meio do punho, cano para -z, y para cima. */
    private static void gun(PoseStack pose, MultiBufferSource buffers, int light, int hand, Look k) {
        load();
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN[hand]));
        part(pose, out, "frame", light, -1);
        if (k.loaded && k.uzi < .5) part(pose, out, "mag", light, -1);
        float back = (float) k.kick * 2.1f / 16;
        pose.pushPose();
        pose.translate(0, 0, back);
        part(pose, out, "slide", light, -1);
        part(pose, out, "eyes", light, -1);
        pose.popPose();
        pose.pushPose();
        turn(pose, "jaw", (float) (-k.jaw * .62));
        part(pose, out, "jaw", light, -1);
        pose.popPose();
        pose.pushPose();
        turn(pose, "hammer", (float) (-.5 + k.kick * 1.1));
        part(pose, out, "hammer", light, -1);
        pose.popPose();
        if (k.uzi > .02) {
            pose.pushPose();
            var at = PARTS.get("uzi").pivot;
            float s = (float) k.uzi;
            pose.translate(at.x / 16, at.y / 16, at.z / 16);
            pose.scale(s, s, .35f + .65f * s);
            pose.translate(-at.x / 16, -at.y / 16, -at.z / 16);
            part(pose, out, "uzi", light, -1);
            pose.popPose();
        }
        var shine = buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW));
        pose.pushPose();
        pose.translate(0, 0, back);
        pose.scale(1.006f, 1.006f, 1.006f);
        part(pose, shine, "slide", LightTexture.FULL_BRIGHT, k.eye);
        part(pose, shine, "eyes", LightTexture.FULL_BRIGHT, k.eye | 0xff000000);
        pose.popPose();
        if (k.uzi > .5) {
            pose.pushPose();
            pose.scale(1.004f, 1.004f, 1.004f);
            part(pose, shine, "uzi", LightTexture.FULL_BRIGHT, k.eye);
            pose.popPose();
        }
    }

    private static void turn(PoseStack pose, String name, float angle) {
        var at = PARTS.get(name).pivot;
        pose.translate(at.x / 16, at.y / 16, at.z / 16);
        pose.mulPose(Axis.XP.rotation(angle));
        pose.translate(-at.x / 16, -at.y / 16, -at.z / 16);
    }

    /** As armas estao na mao? Nas entradas e saidas quem diz e o relogio do clipe. */
    private static boolean drawn(StyleState s, double now) {
        if (s.phase().equals("OFF")) return false;
        String clip = s.phase().equals("ACTIVE") ? null : EnxadaAnimationTiming.transition(s.phase(), s.mode());
        var time = clip == null ? null : Pistolas.timing(clip);
        double t = (now - s.phaseStart()) / 20;
        return time == null || (time.sheath() >= 0 ? t < time.sheath() : time.draw() < 0 || t >= time.draw());
    }

    /** As duas voam enquanto a Boiuna sobe. */
    private static double tossed(Pistolas.Status k, double now) {
        if (k == null || k.action() != BOIUNA) return -1;
        double u = (now - k.start() - 6.6) / 16.2;
        return u > 0 && u < 1 ? u : -1;
    }

    private static Matrix4f bone(PlayerModel<?> m, AbstractClientPlayer p, Pose frame, boolean left) {
        var pose = new PoseStack();
        (left ? m.leftArm : m.rightArm).translateAndRotate(pose);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.translate(SwordModel.slimHandOffset(p, left) / 16, 0, 0);
        return new Matrix4f(pose.last().pose()).mul(PistolasAnimation.inside(frame, left ? "left_item" : "right_item", left ? "left_arm" : "right_arm"));
    }

    private static Vec3 world(Matrix4f at, float x, float y, float z, Vec3 eye) {
        var v = at.transformPosition(new Vector3f(x / 16, y / 16, z / 16));
        return eye.add(v.x, v.y, v.z);
    }

    private static void note(Entity e, int hand, Vec3 mouth, Vec3 back, Vec3 right, double now) {
        BARRELS.computeIfAbsent(e.getId(), x -> new Barrel[2])[hand] = new Barrel(mouth, mouth.subtract(back).normalize(), right.subtract(back).normalize(), now);
    }

    private static void note(Entity e, int hand, PoseStack pose, Look k, double now) {
        var at = pose.last().pose();
        Vec3 eye = MC.gameRenderer.getMainCamera().getPosition();
        note(e, hand, world(at, 0, 2.5f, k.uzi > .5 ? -16.5f : -10.4f, eye), world(at, 0, 2.5f, 0, eye), world(at, 1, 2.5f, 0, eye), now);
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.swords().size() != 1) return;
        load();
        double now = p.level().getGameTime() + (double) partial;
        var k = PistolasClient.state(p);
        boolean drawn = drawn(s, now), awake = s.mode() == StyleMode.AWAKENED;
        Pose frame = s.phase().equals("OFF") ? PistolasAnimation.rest() : PistolasAnimation.drawn(p);
        if (frame == null) return;
        var hip = new PoseStack();
        m.body.translateAndRotate(hip);
        hip.mulPose(Axis.ZP.rotationDegrees(180));
        hip.translate(0, -12 / 16f, 0);
        var waist = PistolasAnimation.inside(frame, "waist", "torso");
        double toss = drawn ? tossed(k, now) : -1;
        for (int hand = 0; hand < 2; hand++) {
            // O coldre da esquerda e o da direita no espelho.
            var at = hand == 0 ? waist : new Matrix4f().scaling(-1, 1, 1).mul(waist).scale(-1, 1, 1);
            pose.pushPose();
            pose.mulPose(new Matrix4f(hip.last().pose()).mul(at));
            part(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN[0])), "holster", light, -1);
            if (!drawn) gun(pose, buffers, light, hand, Look.STILL);
            pose.popPose();
            if (!drawn) continue;
            var look = look(p, hand, awake, k, now);
            pose.pushPose();
            if (toss >= 0) fly(pose, hand, toss);
            else pose.mulPose(bone(m, p, frame, hand == 1));
            gun(pose, buffers, light, hand, look);
            note(p, hand, pose, look, now);
            pose.popPose();
        }
    }

    private static void fly(PoseStack pose, int hand, double u) {
        int side = hand == 0 ? -1 : 1;
        pose.translate(side * (.48 - .28 * u), .1 - 2.9 * 4 * u * (1 - u) * .8 - .55, -.25);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.XP.rotationDegrees((float) (-90 - 1080 * u)));
        pose.mulPose(Axis.YP.rotationDegrees((float) (side * 40 * Math.sin(Math.PI * u))));
    }

    /** As duas em primeira pessoa. As matrizes dizem onde estao os bracos. */
    static void hands(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, Matrix4f right, Matrix4f left, float partial) {
        if (s.swords().size() != 1) return;
        load();
        double now = p.level().getGameTime() + (double) partial;
        if (!drawn(s, now)) return;
        var k = PistolasClient.state(p);
        double toss = tossed(k, now);
        var camera = MC.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition(), ahead = new Vec3(camera.getLookVector()), up = new Vec3(camera.getUpVector()), across = new Vec3(camera.getLeftVector()).scale(-1);
        // A mao e desenhada com uma lente de 70 graus, o mundo com a do jogador. Isto poe o clarao em cima do cano nas duas.
        double lens = Math.tan(Math.toRadians(MC.options.fov().get() / 2.0)) / Math.tan(Math.toRadians(35));
        for (int hand = 0; hand < 2; hand++) {
            var arm = hand == 0 ? right : left;
            if (arm == null) continue;
            var look = look(p, hand, s.mode() == StyleMode.AWAKENED, k, now);
            pose.pushPose();
            if (toss >= 0) {
                pose.translate((hand == 0 ? .42 : -.42) * (1 - .5 * toss), -.5 + 3.4 * 4 * toss * (1 - toss), -1.0);
                pose.mulPose(Axis.XP.rotationDegrees((float) (90 + 1080 * toss)));
            } else pose.mulPose(new Matrix4f(arm).translate(SwordModel.slimHandOffset(p, hand == 1) / 16, 0, 0).mul(PistolasAnimation.inside(frame, hand == 0 ? "right_item" : "left_item", hand == 0 ? "right_arm" : "left_arm")));
            gun(pose, buffers, light, hand, look);
            var at = pose.last().pose();
            Vec3[] spot = new Vec3[3];
            float[][] from = {{0, 2.5f, look.uzi > .5 ? -16.5f : -10.4f}, {0, 2.5f, 0}, {1, 2.5f, 0}};
            for (int i = 0; i < 3; i++) {
                var v = at.transformPosition(new Vector3f(from[i][0] / 16, from[i][1] / 16, from[i][2] / 16));
                // A pilha da mao ja vem virada para o mundo: so a lente muda.
                var w = new Vec3(v.x, v.y, v.z);
                spot[i] = eye.add(across.scale(w.dot(across) * lens)).add(up.scale(w.dot(up) * lens)).add(ahead.scale(w.dot(ahead)));
            }
            note(p, hand, spot[0], spot[1], spot[2], now);
            pose.popPose();
        }
    }

    /** As duas nas maos de uma criatura. */
    static void mob(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity actor, ModelPart[] parts, Pose frame, ItemStack stack) {
        load();
        double now = actor.level().getGameTime() + (double) MC.getTimer().getGameTimeDeltaPartialTick(false);
        for (int hand = 0; hand < 2; hand++) {
            pose.pushPose();
            parts[2 + hand].translateAndRotate(pose);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.mulPose(PistolasAnimation.inside(frame, hand == 0 ? "right_item" : "left_item", hand == 0 ? "right_arm" : "left_arm"));
            var look = look(actor, hand, false, null, now);
            gun(pose, buffers, light, hand, look);
            note(actor, hand, pose, look, now);
            pose.popPose();
        }
    }
}
