package fightingarts.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fightingarts.FightingArts;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * O grifo da tecla 7, o filhote da 2 desperta e a sombra do despertar. O desenho sai de tools/art/yoyo_mesh.py em partes presas umas
 * nas outras, e cada pose aqui diz so o quanto cada parte gira. Depois da batida da asa vem a ponta, depois as penas: uma atrasa da outra.
 */
final class YoyoGriffin {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SKIN = texture("yoyo_grifo"), GLOW = texture("yoyo_grifo_brilho");

    private record Face(Vector3f[] at, float[] u, float[] v, Vector3f normal) {}
    private record Part(String parent, Vector3f pivot, List<Face> faces) {}

    private static final Map<String, Part> PARTS = new LinkedHashMap<>();

    private YoyoGriffin() {}

    private static ResourceLocation texture(String name) { return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/entity/" + name + ".png"); }

    private static Vector3f vec(JsonArray a) { return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }

    private static void load() {
        if (!PARTS.isEmpty()) return;
        var id = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "styles/yoyo_grifo.json");
        try (var reader = new InputStreamReader(MC.getResourceManager().getResourceOrThrow(id).open(), StandardCharsets.UTF_8)) {
            JsonObject all = JsonParser.parseReader(reader).getAsJsonObject();
            float size = all.get("size").getAsFloat();
            for (var e : all.getAsJsonObject("parts").entrySet()) {
                var o = e.getValue().getAsJsonObject();
                var part = new Part(o.get("parent").isJsonNull() ? null : o.get("parent").getAsString(), vec(o.getAsJsonArray("pivot")), new ArrayList<>());
                for (var raw : o.getAsJsonArray("cubes")) cube(part, raw.getAsJsonObject(), size);
                PARTS.put(e.getKey(), part);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("yoyo griffin", e);
        }
    }

    /** Os eixos de cada face: por onde u cresce, por onde v desce, para onde ela olha. Iguais aos de yoyo_mesh.py. */
    private static void cube(Part part, JsonObject o, float size) {
        Vector3f a = vec(o.getAsJsonArray("from")), b = vec(o.getAsJsonArray("to"));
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
                at[i] = q.div(16);
                u[i] = (x + du * w) / size;
                v[i] = (y + dv * h) / size;
            }
            var n = new Vector3f();
            n.setComponent(axis[2], axis[3]);
            part.faces.add(new Face(at, u, v, n));
        }
    }

    // ---------------------------------------------------------------- poses, em graus: {levanta o nariz, vira, tomba}
    static final class Stance {
        final Map<String, float[]> turn = new HashMap<>();

        Stance set(String part, double x, double y, double z) {
            turn.put(part, new float[]{(float) x, (float) y, (float) z});
            return this;
        }

        /** O lado esquerdo e o direito no espelho. */
        Stance both(String part, double x, double y, double z) { return set(part + "_r", x, y, z).set(part + "_l", x, -y, -z); }

        Stance mix(Stance to, double k) {
            if (k <= 0) return this;
            if (k >= 1) return to;
            var out = new Stance();
            float w = (float) k;
            float[] zero = new float[3];
            for (String part : PARTS.keySet()) {
                float[] a = turn.getOrDefault(part, zero), b = to.turn.getOrDefault(part, zero);
                out.turn.put(part, new float[]{a[0] + (b[0] - a[0]) * w, a[1] + (b[1] - a[1]) * w, a[2] + (b[2] - a[2]) * w});
            }
            return out;
        }
    }

    private static double sin(double a) { return Math.sin(a); }

    private static double cos(double a) { return Math.cos(a); }

    /** Voando. w = batida da asa em radianos, power = 1 batendo, 0 planando, bank = curva, de -1 a 1. */
    static Stance fly(double w, double power, double bank) {
        load();
        double s = sin(w), calm = 1 - power;
        var d = new Stance().set("body", (-3 * cos(w) + 2) * power, 0, 0).set("neck", 30 + 3 * sin(w + .6), -12 * bank, 0).set("head", -26 - 3 * sin(w + .6), -16 * bank, 8 * bank)
                .set("tail1", -10 + 7 * sin(w * .5), 8 * sin(w * .5) + 14 * bank, 0).set("tail2", -8 + 9 * sin(w * .5 - .8), 10 * sin(w * .5 - .8) + 12 * bank, 0).set("tail3", 6 + 11 * sin(w * .5 - 1.6), 12 * sin(w * .5 - 1.6) + 10 * bank, 0);
        d.both("wing", 0, 6 - 8 * cos(w) * power, 10 + 36 * s * power + 6 * calm).both("wing_tip", 0, -10 + 8 * cos(w) * power, -12 + 34 * sin(w - 1) * power + 10 * calm);
        for (int i = 0; i < 6; i++) d.both("quill" + i, -6 * sin(w - 1.3) * power + 2 * calm * sin(w * .7 + i), -8 + i * (9 + 2 * s * power), 0);
        return d.both("arm", 38, 0, 4).both("talon", -84, 0, 0).both("thigh", -34, 0, -4).both("shin", -30, 0, 0);
    }

    /** Mergulho: asas para tras, garras na frente, bico aberto. */
    static Stance dive(double t) {
        load();
        var d = new Stance().set("neck", 8, 0, 0).set("head", -4, 0, 0).set("jaw", -24, 0, 0).set("tail1", -4, 4 * sin(t), 0).set("tail2", -4, 6 * sin(t - 1), 0).set("tail3", -4, 8 * sin(t - 2), 0);
        d.both("wing", 0, -58, 30 + 3 * sin(t * 3)).both("wing_tip", 0, -22, -20);
        for (int i = 0; i < 6; i++) d.both("quill" + i, 2 * sin(t * 4 + i), -14 + i * 5, 0);
        return d.both("arm", 62, 0, 6).both("talon", 14, 0, 0).both("thigh", -50, 0, -4).both("shin", -24, 0, 0);
    }

    /** Empinado, asas abertas, gritando. */
    static Stance rear(double t) {
        load();
        var d = new Stance().set("body", 34 + 2 * sin(t), 0, 0).set("neck", 20, 0, 0).set("head", -30 + 3 * sin(t * 1.6), 0, 0).set("jaw", -30 - 4 * sin(t * 5), 0, 0)
                .set("tail1", -20, 10 * sin(t), 0).set("tail2", -14, 12 * sin(t - .8), 0).set("tail3", -10, 14 * sin(t - 1.6), 0);
        d.both("wing", 0, 14, 44 + 6 * sin(t * 1.4)).both("wing_tip", 0, 0, 18 + 8 * sin(t * 1.4 - .9));
        for (int i = 0; i < 6; i++) d.both("quill" + i, 0, -10 + i * 13, 0);
        return d.both("arm", 40 + 8 * sin(t * 2), 0, 8).both("talon", -60, 0, 0).both("thigh", -30, 0, -6).both("shin", -6, 0, 0);
    }

    /** Correndo, asas meio fechadas: o filhote. */
    static Stance run(double w) {
        load();
        var d = new Stance().set("body", 5 * sin(w), 0, 0).set("neck", 34 - 6 * sin(w), 0, 0).set("head", -30 + 3 * sin(w), 0, 0).set("tail1", -18 + 6 * sin(w), 0, 0).set("tail2", -10 + 8 * sin(w - 1), 0, 0).set("tail3", 4 + 8 * sin(w - 2), 0, 0);
        d.both("wing", 0, -44, 44 + 16 * sin(w)).both("wing_tip", 0, -30, -20);
        for (int i = 0; i < 6; i++) d.both("quill" + i, 0, -14 + i * 4, 0);
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "_r" : "_l";
            double k = w + i * .9, h = k + Math.PI * .9;
            d.set("arm" + n, 44 * sin(k), 0, 0).set("talon" + n, -30 - 34 * cos(k), 0, 0).set("thigh" + n, 44 * sin(h), 0, 0).set("shin" + n, -26 * cos(h), 0, 0);
        }
        return d;
    }

    // ---------------------------------------------------------------- desenho

    private static void paint(VertexConsumer out, PoseStack.Pose base, Map<String, Matrix4f> where, int light, int color, boolean glow) {
        var at = new Vector3f();
        var n = new Vector3f();
        for (var e : PARTS.entrySet()) {
            if (glow && (e.getKey().startsWith("arm") || e.getKey().startsWith("thigh") || e.getKey().startsWith("shin") || e.getKey().startsWith("talon"))) continue;
            var m = where.get(e.getKey());
            for (var f : e.getValue().faces) {
                m.transformDirection(f.normal, n);
                for (int i = 0; i < 4; i++) {
                    m.transformPosition(f.at[i], at);
                    out.addVertex(base, at.x, at.y, at.z).setColor(color).setUv(f.u[i], f.v[i]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(base, n.x, n.y, n.z);
                }
            }
        }
    }

    private static Map<String, Matrix4f> world(Stance s) {
        var where = new HashMap<String, Matrix4f>();
        for (var e : PARTS.entrySet()) {
            var p = e.getValue();
            var r = s.turn.get(e.getKey());
            var m = p.parent == null ? new Matrix4f() : new Matrix4f(where.get(p.parent));
            if (r != null) {
                float x = p.pivot.x / 16, y = p.pivot.y / 16, z = p.pivot.z / 16;
                m.translate(x, y, z).rotateZYX((float) Math.toRadians(r[2]), (float) Math.toRadians(r[1]), (float) Math.toRadians(r[0])).translate(-x, -y, -z);
            }
            where.put(e.getKey(), m);
        }
        return where;
    }

    /**
     * Desenha com a origem onde o quadril de quem monta encosta. -z = frente.
     * @param there quanto dele esta aqui, de 0 a 1: chega e vai embora como vento
     * @param glow  quanto as penas brilham
     */
    static void draw(PoseStack pose, MultiBufferSource buffers, int light, Stance s, double there, double glow) {
        load();
        if (there <= .02) return;
        var where = world(s);
        var base = pose.last();
        if (there > .96) paint(buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), base, where, light, -1, false);
        else paint(buffers.getBuffer(RenderType.entityTranslucent(SKIN)), base, where, light, (int) (there * 255) << 24 | 0xffffff, false);
        int a = (int) (255 * Math.clamp(glow * there, 0, 1));
        if (a > 4) paint(buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW)), base, where, LightTexture.FULL_BRIGHT, a << 24 | 0xd8f2ff, true);
    }

    /** So vento: claro, sem peso, atravessado pela luz. */
    static void ghost(PoseStack pose, MultiBufferSource buffers, Stance s, double there, int color) {
        load();
        if (there <= .02) return;
        paint(buffers.getBuffer(RenderType.entityTranslucentEmissive(SKIN)), pose.last(), world(s), LightTexture.FULL_BRIGHT, (int) (Math.clamp(there, 0, 1) * 255) << 24 | color, false);
    }

    /** Where a part is in this stance, for what it wears. */
    static Matrix4f bone(Stance s, String part) { load(); return world(s).get(part); }

    /** The top of the head, in blocks. */
    static Vector3f crown() {
        load();
        float y = -99, z = 0, n = 0;
        for (var f : PARTS.get("head").faces) for (var v : f.at) y = Math.max(y, v.y);
        for (var f : PARTS.get("head").faces) for (var v : f.at) if (v.y > y - .1f) { z += v.z; n++; }
        return new Vector3f(0, y, z / n);
    }
}
