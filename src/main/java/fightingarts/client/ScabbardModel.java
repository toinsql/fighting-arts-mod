package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fightingarts.Esgrima;
import fightingarts.FightingArts;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A sheath for any sword, from this mod or another. The drawing of the sword tells where the blade begins, how it bends
 * and how wide it is, and its guard and grip give the colours, so every blade gets the sheath that it fits in.
 */
final class ScabbardModel {
    private static final RenderType LAYER = RenderType.entityCutoutNoCull(
            ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/item/scabbard.png"));
    private static final int BINS = 28;
    private static final float WALL = .017f;
    /** Heights in the model of the cane, from tools/art/esgrima_art.py: end of the crook, middle of the grip, end of the guard. */
    private static final float CROOK = -3.3f, HOLD = 1, GUARD = 4.7f;
    private static final Fit NONE = new Fit(new Vector3f(1, 1, 0).normalize(), new Vector3f(-1, 1, 0).normalize(), new Vector3f(0, 0, 1),
            new Vector3f(-.31f, -.31f, 0), new Vector3f(-.15f, -.15f, 0), .92f, List.of(), List.of());
    private static final Map<BakedModel, Fit> FITS = new WeakHashMap<>();
    private static final Map<BakedModel, Fit> CANES = new WeakHashMap<>();

    private ScabbardModel() {}

    /** One face of the sheath in item space, with its place in the texture. */
    private record Face(Vector3f[] at, Vector3f normal, float u0, float v0, float u1, float v1, int color) {}

    /**
     * What is known about a sword in item space, where the drawing goes from -.5 to .5.
     *
     * @param axis from the grip to the tip, @param edge across it in the drawing, @param flat out of the drawing
     * @param grip the middle of the handle and @param mouth where the blade leaves the guard
     */
    record Fit(Vector3f axis, Vector3f edge, Vector3f flat, Vector3f grip, Vector3f mouth, float length, List<Face> faces, List<Face> lacquered) {
        /** Puts the point on the origin, with the blade along -z and its edge along y. */
        Matrix4f toBone(Vector3f origin) {
            // Rows are the axes of the bone seen from the item.
            Vector3f z = new Vector3f(axis).negate(), y = new Vector3f(edge), x = new Vector3f(y).cross(z);
            return new Matrix4f(x.x, y.x, z.x, 0, x.y, y.y, z.y, 0, x.z, y.z, z.z, 0, 0, 0, 0, 1)
                    .translate(-origin.x, -origin.y, -origin.z);
        }
    }

    static Fit of(ItemStack stack) {
        var mc = Minecraft.getInstance();
        BakedModel model = mc.getItemRenderer().getModel(stack, mc.level, null, 0);
        boolean cane = stack.is(Esgrima.CANE_SWORD.get());
        return (cane ? CANES : FITS).computeIfAbsent(model, key -> {
            try {
                return measure(stack, key, cane);
            } catch (RuntimeException error) {
                // A model of another mod may do anything when it is asked for its faces.
                com.mojang.logging.LogUtils.getLogger().warn("No sheath for {}", stack.getItem(), error);
                return NONE;
            }
        });
    }

    static void clear() {
        FITS.clear();
        CANES.clear();
    }

    /** Draws the sheath where the sword would stand, in the space of the item. */
    static void render(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack) {
        faces(pose, buffers, light, of(stack).faces);
    }

    /** The same sheath in crimson lacquer with black fittings, whatever the sword is made of. */
    static void renderLacquered(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack) {
        faces(pose, buffers, light, of(stack).lacquered);
    }

    private static void faces(PoseStack pose, MultiBufferSource buffers, int light, List<Face> faces) {
        if (faces.isEmpty()) return;
        var out = buffers.getBuffer(LAYER);
        for (Face f : faces) face(pose, out, light, f);
    }

    private static void face(PoseStack pose, VertexConsumer out, int light, Face f) {
        for (int i = 0; i < 4; i++) {
            Vector3f p = f.at[i];
            out.addVertex(pose.last(), p.x, p.y, p.z).setColor(0xff000000 | f.color)
                    .setUv(i == 0 || i == 3 ? f.u0 : f.u1, i < 2 ? f.v0 : f.v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose.last(), f.normal.x, f.normal.y, f.normal.z);
        }
    }

    // ---------------------------------------------------------------- measuring

    private record Dot(float x, float y, float z, int color) {}

    private static Fit measure(ItemStack stack, BakedModel outer, boolean cane) {
        var model = outer.applyTransform(ItemDisplayContext.NONE, new PoseStack(), false);
        var dots = new ArrayList<Dot>();
        if (!model.isCustomRenderer()) for (var pass : model.getRenderPasses(stack, false)) {
            var random = RandomSource.create(42);
            for (int side = 0; side <= 6; side++) {
                random.setSeed(42);
                for (BakedQuad quad : pass.getQuads(null, side == 6 ? null : Direction.from3DDataValue(side), random, ModelData.EMPTY, null))
                    sample(quad, dots);
            }
        }
        if (dots.size() < 12) return NONE;
        double mx = 0, my = 0, xx = 0, yy = 0, xy = 0;
        for (Dot d : dots) { mx += d.x; my += d.y; }
        mx /= dots.size();
        my /= dots.size();
        for (Dot d : dots) {
            double x = d.x - mx, y = d.y - my;
            xx += x * x;
            yy += y * y;
            xy += x * y;
        }
        double turn = .5 * Math.atan2(2 * xy, xx - yy);
        float ax = (float) Math.cos(turn), ay = (float) Math.sin(turn);
        if (ax + ay < 0) { ax = -ax; ay = -ay; }
        float from = Float.MAX_VALUE, to = -Float.MAX_VALUE;
        for (Dot d : dots) {
            float t = d.x * ax + d.y * ay;
            from = Math.min(from, t);
            to = Math.max(to, t);
        }
        float span = to - from;
        if (span < .3f) return NONE;
        float[] lo = new float[BINS], hi = new float[BINS], near = new float[BINS], far = new float[BINS];
        double[][] tint = new double[BINS][4];
        java.util.Arrays.fill(lo, Float.MAX_VALUE);
        java.util.Arrays.fill(hi, -Float.MAX_VALUE);
        java.util.Arrays.fill(near, Float.MAX_VALUE);
        java.util.Arrays.fill(far, -Float.MAX_VALUE);
        for (Dot d : dots) {
            int k = Math.clamp((int) ((d.x * ax + d.y * ay - from) / span * BINS), 0, BINS - 1);
            float s = d.y * ax - d.x * ay;
            lo[k] = Math.min(lo[k], s);
            hi[k] = Math.max(hi[k], s);
            near[k] = Math.min(near[k], d.z);
            far[k] = Math.max(far[k], d.z);
            tint[k][0] += d.color >> 16 & 255;
            tint[k][1] += d.color >> 8 & 255;
            tint[k][2] += d.color & 255;
            tint[k][3]++;
        }
        for (int i = 0; i < BINS; i++) if (tint[i][3] == 0) {
            int j = i == 0 ? 1 : i - 1;
            lo[i] = lo[j] == Float.MAX_VALUE ? 0 : lo[j];
            hi[i] = hi[j] == -Float.MAX_VALUE ? 0 : hi[j];
            near[i] = near[j] == Float.MAX_VALUE ? -.03f : near[j];
            far[i] = far[j] == -Float.MAX_VALUE ? .03f : far[j];
        }
        // The guard is the widest place of the lower half. The blade begins where it has become slim again.
        int guard = (int) (BINS * .12);
        for (int i = guard; i < BINS / 2; i++) if (hi[i] - lo[i] > hi[guard] - lo[guard]) guard = i;
        float[] widths = new float[(int) (BINS * .9) - (int) (BINS * .55)];
        for (int i = 0; i < widths.length; i++) widths[i] = hi[i + (int) (BINS * .55)] - lo[i + (int) (BINS * .55)];
        java.util.Arrays.sort(widths);
        float blade = widths[widths.length / 2];
        int start = (int) (BINS * .30);
        if (hi[guard] - lo[guard] > blade * 1.35f) {
            start = guard;
            while (start < BINS * .6 && hi[start] - lo[start] > blade * 1.25f) start++;
        } else guard = start - 1;
        // The crook of the cane would pass for a guard. Its real one is known: this many bins above the end of the crook.
        if (cane) guard = (start = Math.round((GUARD - CROOK) / 16 / step(span))) - 1;
        float[] middle = new float[BINS], half = new float[BINS];
        for (int i = start; i < BINS; i++) {
            int n = 0;
            for (int j = Math.max(start, i - 2); j <= Math.min(BINS - 1, i + 2); j++, n++) {
                middle[i] += (lo[j] + hi[j]) / 2;
                half[i] = Math.max(half[i], (hi[j] - lo[j]) / 2);
            }
            middle[i] /= n;
        }
        float thick = 0, deep = 0;
        for (int i = start; i < BINS; i++) {
            thick = Math.max(thick, (far[i] - near[i]) / 2);
            deep += (far[i] + near[i]) / 2;
        }
        deep /= BINS - start;
        thick = Math.clamp(thick, .02f, .12f);
        var axis = new Vector3f(ax, ay, 0);
        var edge = new Vector3f(-ay, ax, 0);
        float step = span / BINS, mouthAt = from + start * step, gripAt = cane ? from + (HOLD - CROOK) / 16 : from + (guard > 2 ? guard * .5f : start * .45f) * step;
        float handle = 0;
        int count = 0;
        for (int i = 0; i < Math.max(1, guard - 1); i++, count++) handle += (lo[i] + hi[i]) / 2;
        handle = cane ? 0 : handle / Math.max(1, count);
        var grip = point(axis, edge, gripAt, handle, deep);
        var mouth = point(axis, edge, mouthAt, middle[start], deep);
        int metal = average(tint, Math.max(0, guard - 1), guard + 1), leather = average(tint, 0, Math.max(2, guard - 1));
        var faces = new ArrayList<Face>();
        build(faces, axis, edge, mouthAt, step, start, middle, half, thick, deep, cane ? CANE : -1, cane ? 0xffffff : dark(leather), cane ? 0xf3cf7a : shine(metal), blade, cane);
        var red = new ArrayList<Face>();
        build(red, axis, edge, mouthAt, step, start, middle, half, thick, deep, LACQUER, 0xb8142a, 0x51464e, blade, false);
        return new Fit(axis, edge, new Vector3f(0, 0, 1), grip, mouth, to - mouthAt, List.copyOf(faces), List.copyOf(red));
    }

    private static float step(float span) { return span / BINS; }

    private static Vector3f point(Vector3f axis, Vector3f edge, float t, float s, float z) {
        return new Vector3f(axis).mul(t).add(new Vector3f(edge).mul(s)).add(0, 0, z);
    }

    private static int average(double[][] tint, int from, int to) {
        double r = 0, g = 0, b = 0, n = 0;
        for (int i = from; i < Math.min(to, BINS); i++) {
            r += tint[i][0];
            g += tint[i][1];
            b += tint[i][2];
            n += tint[i][3];
        }
        return n == 0 ? 0x807060 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    /** Takes a dot of the drawing for about every pixel that can be seen. */
    private static void sample(BakedQuad quad, List<Dot> out) {
        int[] data = quad.getVertices();
        int size = data.length / 4;
        float[][] v = new float[4][5];
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 3; k++) v[i][k] = Float.intBitsToFloat(data[i * size + k]) - .5f;
            v[i][3] = Float.intBitsToFloat(data[i * size + 4]);
            v[i][4] = Float.intBitsToFloat(data[i * size + 5]);
        }
        TextureAtlasSprite sprite = quad.getSprite();
        int w = sprite.contents().width(), h = sprite.contents().height();
        float du = sprite.getU1() - sprite.getU0(), dv = sprite.getV1() - sprite.getV0();
        double wide = Math.max(gap(v[0], v[1]), gap(v[2], v[3])), high = Math.max(gap(v[1], v[2]), gap(v[3], v[0]));
        // 32 dots to a block are enough for every texture.
        int nx = Math.clamp((int) Math.round(wide * 32), 1, 48), ny = Math.clamp((int) Math.round(high * 32), 1, 48);
        for (int i = 0; i < nx; i++) for (int j = 0; j < ny; j++) {
            float a = (i + .5f) / nx, b = (j + .5f) / ny;
            float[] p = new float[5];
            for (int k = 0; k < 5; k++) p[k] = (v[0][k] * (1 - a) + v[1][k] * a) * (1 - b) + (v[3][k] * (1 - a) + v[2][k] * a) * b;
            int x = Math.clamp((int) ((p[3] - sprite.getU0()) / du * w), 0, w - 1), y = Math.clamp((int) ((p[4] - sprite.getV0()) / dv * h), 0, h - 1);
            int abgr = sprite.getPixelRGBA(0, x, y);
            if ((abgr >>> 24) < 100) continue;
            out.add(new Dot(p[0], p[1], p[2], (abgr & 255) << 16 | abgr & 0xff00 | abgr >> 16 & 255));
        }
    }

    private static double gap(float[] a, float[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    // ---------------------------------------------------------------- building

    private static final int LACQUER = 0, HIDE = 1, METAL = 2, CANE = 3;

    private record Ring(float t, float s, float half, float thick) {}

    private static void build(List<Face> out, Vector3f axis, Vector3f edge, float mouth, float step, int start, float[] middle, float[] half,
                              float thick, float deep, int stuff, int body, int bright, float blade, boolean cane) {
        int n = BINS - start;
        // Curved and slim blades get lacquer, straight ones leather.
        float bend = 0;
        for (int i = 0; i < n; i++) {
            float straight = middle[start] + (middle[BINS - 1] - middle[start]) * i / Math.max(1, n - 1);
            bend = Math.max(bend, Math.abs(middle[start + i] - straight));
        }
        if (stuff < 0) stuff = bend > .02f && blade < .16f ? LACQUER : HIDE;
        var rings = new ArrayList<Ring>();
        for (int i = 0; i <= n; i += 2) {
            int k = Math.min(start + i, BINS - 1);
            float taper = cane ? 1 - .16f * i / n : i > n - 3 ? .80f : 1;
            float h = cane ? .045f : Math.min(half[k] + WALL, .22f) * taper;
            rings.add(new Ring(mouth + i * step, cane ? middle[start] + (middle[BINS - 1] - middle[start]) * i / n : middle[k], h, cane ? h : (thick + WALL) * (i > n - 3 ? .85f : 1)));
        }
        if (n % 2 == 1) rings.add(new Ring(mouth + n * step, middle[BINS - 1], (cane ? .038f : (half[BINS - 1] + WALL) * .72f), cane ? .038f : (thick + WALL) * .8f));
        tube(out, axis, edge, deep, rings, stuff, body, 1);
        float w = Math.min(half[start] + WALL, .22f);
        // Collar, band and chape stand a little proud of the body.
        band(out, axis, edge, deep, rings, mouth - .006f, mouth + .055f, METAL, bright, cane ? .012f : .014f);
        band(out, axis, edge, deep, rings, mouth + .15f, mouth + (cane ? .165f : .185f), METAL, bright, .009f);
        float end = mouth + n * step;
        band(out, axis, edge, deep, rings, end - (cane ? .07f : .11f), end + .012f, METAL, bright, .010f);
        if (cane) return;
        // The ring for the belt sits on the back of the collar.
        var knob = List.of(new Ring(mouth + .155f, at(rings, mouth + .16f).s + w + .018f, .016f, .02f), new Ring(mouth + .18f, at(rings, mouth + .16f).s + w + .018f, .016f, .02f));
        tube(out, axis, edge, deep, knob, METAL, bright, 1);
        if (n * step > .62f) band(out, axis, edge, deep, rings, mouth + n * step * .56f, mouth + n * step * .56f + .03f, METAL, bright, .008f);
    }

    private static Ring at(List<Ring> rings, float t) {
        for (int i = 1; i < rings.size(); i++) {
            Ring a = rings.get(i - 1), b = rings.get(i);
            if (t > b.t && i < rings.size() - 1) continue;
            float f = Math.clamp((t - a.t) / (b.t - a.t), 0, 1);
            return new Ring(t, a.s + (b.s - a.s) * f, a.half + (b.half - a.half) * f, a.thick + (b.thick - a.thick) * f);
        }
        return rings.getFirst();
    }

    private static void band(List<Face> out, Vector3f axis, Vector3f edge, float deep, List<Ring> rings, float from, float to, int stuff, int color, float proud) {
        var list = new ArrayList<Ring>();
        for (float t : new float[]{from, to}) {
            Ring r = at(rings, t);
            list.add(new Ring(t, r.s, r.half + proud, r.thick + proud));
        }
        tube(out, axis, edge, deep, list, stuff, color, 1);
    }

    /** Eight sided body along the rings, closed at both ends. */
    private static void tube(List<Face> out, Vector3f axis, Vector3f edge, float deep, List<Ring> rings, int stuff, int color, float bright) {
        float v0 = stuff * .25f + .002f, v1 = stuff * .25f + .248f;
        float[][] shape = {{1, .45f}, {.55f, 1}, {-.55f, 1}, {-1, .45f}, {-1, -.45f}, {-.55f, -1}, {.55f, -1}, {1, -.45f}};
        float along = 0;
        for (int i = 0; i + 1 < rings.size(); i++) {
            Ring a = rings.get(i), b = rings.get(i + 1);
            float u0 = along % 1, u1 = Math.min(1, u0 + (b.t - a.t));
            along += b.t - a.t;
            for (int k = 0; k < 8; k++) {
                float[] p = shape[k], q = shape[(k + 1) % 8];
                var n = new Vector3f(edge).mul((p[0] + q[0]) / 2).add(0, 0, (p[1] + q[1]) / 2).normalize();
                float w0 = v0 + (v1 - v0) * k / 8, w1 = v0 + (v1 - v0) * (k + 1) / 8;
                out.add(new Face(new Vector3f[]{corner(axis, edge, deep, a, p), corner(axis, edge, deep, b, p), corner(axis, edge, deep, b, q), corner(axis, edge, deep, a, q)},
                        n, u0, w0, u1, w1, shade(color, bright * (k == 1 ? 1.12f : k == 0 || k == 2 ? 1.02f : k == 5 ? .80f : .90f))));
            }
        }
        for (int end = 0; end < 2; end++) {
            Ring r = end == 0 ? rings.getFirst() : rings.getLast();
            var n = new Vector3f(axis).mul(end == 0 ? -1 : 1);
            int tone = shade(color, end == 0 && stuff == METAL ? .22f : .72f);
            for (int k = 0; k < 6; k += 2) out.add(new Face(new Vector3f[]{corner(axis, edge, deep, r, shape[0]), corner(axis, edge, deep, r, shape[k + 1]),
                    corner(axis, edge, deep, r, shape[k + 2]), corner(axis, edge, deep, r, shape[(k + 3) % 8])}, n, 0, v0, .1f, v1, tone));
        }
    }

    private static Vector3f corner(Vector3f axis, Vector3f edge, float deep, Ring r, float[] p) {
        return point(axis, edge, r.t, r.s + p[0] * r.half, deep + p[1] * r.thick);
    }

    private static int dark(int color) {
        float[] c = java.awt.Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
        return java.awt.Color.HSBtoRGB(c[0], Math.min(.62f, c[1] * .9f + .05f), Math.clamp(c[2] * .9f, .30f, .52f)) & 0xffffff;
    }

    private static int shine(int color) {
        float[] c = java.awt.Color.RGBtoHSB(color >> 16 & 255, color >> 8 & 255, color & 255, null);
        return java.awt.Color.HSBtoRGB(c[0], c[1] * .75f, Math.clamp(c[2] * 1.45f, .62f, .95f)) & 0xffffff;
    }

    private static int shade(int color, float by) {
        return Math.min(255, (int) ((color >> 16 & 255) * by)) << 16 | Math.min(255, (int) ((color >> 8 & 255) * by)) << 8 | Math.min(255, (int) ((color & 255) * by));
    }
}
