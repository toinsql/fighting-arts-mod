package fightingarts.client.fx;

import java.util.function.DoubleFunction;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the shapes of the combat effects. Every call uses the current ink: a colour ramp, an opacity, how far the
 * shape has dissolved, a seed and the light of the place.
 */
public final class Pen {
    /** Receives finished vertices. The passes are drawn in this order. */
    public interface Sink {
        int SOLID = 0, GROUND = 1, SMOKE = 2, LIGHT = 3;

        void vertex(int pass, float x, float y, float z, int color, float u, float v, int mode, int seed, int gone, int wide,
                    float nx, float ny, float nz);
    }

    static final int SPRITE = 0, WAKE = 1, RING = 2, STREAK = 3, BOLT = 4, BEAM = 5, WATER = 6, BUBBLE = 7, FRONT = 8,
            SOLID = 9, CRYSTAL = 10, SHAFT = 11, FLOOR = 12, WALL = 13, RIFT = 14;
    public static final Vec3 UP = new Vec3(0, 1, 0);

    private final Sink sink;
    public final Vec3 eye, right, up, look;
    /** Ticks, with the partial tick. */
    public final double now;
    private int ramp, seed;
    private double alpha = 1, gone, glare = 1, shift;

    public Pen(Sink sink, Vec3 eye, Vec3 right, Vec3 up, Vec3 look, double now) {
        this.sink = sink;
        this.eye = eye;
        this.right = right;
        this.up = up;
        this.look = look;
        this.now = now;
    }

    // ---- ink ----
    public Pen ink(Ramp r) {
        return ink(r, 1, 0);
    }

    public Pen ink(Ramp r, double alpha) {
        return ink(r, alpha, 0);
    }

    public Pen ink(Ramp r, double alpha, double gone) {
        ramp = r.ordinal();
        this.alpha = alpha;
        this.gone = gone;
        shift = 0;
        glare = 1;
        return this;
    }

    public Pen seed(long s) {
        seed = (int) Math.floorMod(s * 7919 + 13, 997L);
        return this;
    }

    /** Turns the ink into matter that takes the light of the place, 0 to 1. A new ink shines again. */
    public Pen place(double light) {
        glare = Math.clamp(light, .08, .98);
        return this;
    }

    public Pen shade(double by) {
        shift = by;
        return this;
    }

    // ---- easing, shared by the effects ----
    public static double out(double t) {
        t = Math.clamp(t, 0, 1);
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    public static double in(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t;
    }

    public static double ease(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static double span(double t, double from, double to) {
        return Math.clamp((t - from) / (to - from), 0, 1);
    }

    public static double chance(long seed, int i) {
        long h = (seed * 0x9E3779B97F4A7C15L) ^ (i * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    public static Vec3 polar(double angle, double r, double y) {
        return new Vec3(Math.cos(angle) * r, y, Math.sin(angle) * r);
    }

    /** Horizontal vector to the right of a heading. */
    public float partial() {
        return (float) (now - Math.floor(now));
    }

    public static Vec3 side(Vec3 ahead) {
        Vec3 s = ahead.cross(UP);
        return s.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : s.normalize();
    }

    public static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    public static Vec3 turn(Vec3 x, Vec3 y, double a) {
        return x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
    }

    // ---- vertices ----
    private void v(int pass, int mode, Vec3 p, double u, double w, double a, double g, double wide, Vec3 n) {
        int c = (int) (Math.clamp(a * alpha, 0, 1) * 255) << 24 | ramp << 16 | (int) (Math.clamp(glare, 0, 1) * 255) << 8
                | (int) (Math.clamp(.5 + shift * .5, 0, 1) * 255);
        sink.vertex(pass, (float) (p.x - eye.x), (float) (p.y - eye.y), (float) (p.z - eye.z), c, (float) u, (float) w, mode, seed,
                (int) (Math.clamp(gone + g, 0, 1.2) * 1000), (int) Math.clamp(wide * 64, 0, 32000), (float) n.x, (float) n.y, (float) n.z);
    }

    // ---- drawings of the atlas ----
    private void picture(int pass, Cell c, int frame, Vec3 at, Vec3 x, Vec3 y) {
        int mode = pass == Sink.GROUND ? FLOOR : SPRITE;
        if (alpha <= .004 || gone >= 1) return;
        int f = Math.clamp(frame, 0, c.frames - 1);
        double u = (c.x + f * c.size) / Cell.WIDTH, w = c.y / Cell.HEIGHT, s = c.size / Cell.WIDTH, t = c.size / Cell.HEIGHT;
        v(pass, mode, at.subtract(x).subtract(y), u, w + t, 1, 0, 0, UP);
        v(pass, mode, at.add(x).subtract(y), u + s, w + t, 1, 0, 0, UP);
        v(pass, mode, at.add(x).add(y), u + s, w, 1, 0, 0, UP);
        v(pass, mode, at.subtract(x).add(y), u, w, 1, 0, 0, UP);
    }

    /** Faces the camera. The size is the half height in blocks. */
    public void board(Cell c, int frame, Vec3 at, double size, double roll) {
        board(Sink.LIGHT, c, frame, at, size, roll);
    }

    public void board(int pass, Cell c, int frame, Vec3 at, double size, double roll) {
        double k = Math.cos(roll) * size, s = Math.sin(roll) * size;
        picture(pass, c, frame, at, right.scale(k).add(up.scale(s)), up.scale(k).subtract(right.scale(s)));
    }

    /** Stands on its lower edge and turns with the camera around the vertical. */
    public void standing(int pass, Cell c, int frame, Vec3 foot, double wide, double high) {
        picture(pass, c, frame, foot.add(0, high * .5, 0), flat(right).scale(wide * .5), UP.scale(high * .5));
    }

    public void plane(int pass, Cell c, int frame, Vec3 at, Vec3 x, Vec3 y) {
        picture(pass, c, frame, at, x, y);
    }

    /** Lies on the floor. */
    public void floor(Cell c, int frame, Vec3 at, double size, double yaw) {
        Vec3 x = polar(yaw, size, 0);
        picture(Sink.GROUND, c, frame, at.add(0, .02 + .004 * (seed % 7), 0), x, new Vec3(-x.z, 0, x.x));
    }

    // ---- strips ----
    /** One rib of a strip: the hollow side, the edge, opacity and how far it has dissolved. */
    public record Rib(Vec3 inner, Vec3 outer, double alpha, double gone) {
        public Rib(Vec3 inner, Vec3 outer) {
            this(inner, outer, 1, 0);
        }
    }

    private void strip(int pass, int mode, Rib[] ribs, double from) {
        if (alpha <= .004) return;
        double u = from;
        for (int i = 1; i < ribs.length; i++) {
            Rib a = ribs[i - 1], b = ribs[i];
            if (a == null || b == null) continue;
            double step = a.outer.distanceTo(b.outer), wa = a.inner.distanceTo(a.outer), wb = b.inner.distanceTo(b.outer);
            v(pass, mode, a.inner, u, 0, a.alpha, a.gone, wa, UP);
            v(pass, mode, b.inner, u + step, 0, b.alpha, b.gone, wb, UP);
            v(pass, mode, b.outer, u + step, 1, b.alpha, b.gone, wb, UP);
            v(pass, mode, a.outer, u, 1, a.alpha, a.gone, wa, UP);
            u += step;
        }
    }

    /** Wake of a blade along ribs that go from the oldest to the newest. */
    public void wake(Rib... ribs) {
        strip(Sink.LIGHT, WAKE, ribs, 0);
    }

    /**
     * A cut that travels on an arc. x and y span its plane, the blade goes from angle a to angle b.
     *
     * @param t    progress of the cut, 0 to 1: the blade runs in the first third, the wake burns away in the rest
     * @param deep how far the wake reaches into the arc, as a share of the radius
     */
    public void slash(Vec3 o, Vec3 x, Vec3 y, double r, double a, double b, double deep, double t) {
        slash(o, x, y, r, r, a, b, deep, t, 0);
    }

    public void slash(Vec3 o, Vec3 x, Vec3 y, double rx, double ry, double a, double b, double deep, double t, double lift) {
        if (t < 0 || t >= 1) return;
        double head = out(t / .34), tail = ease((t - .10) / .78) * .92;
        if (head - tail < .01) return;
        Vec3 n = x.cross(y);
        int k = Math.max(8, (int) (Math.abs(b - a) * Math.max(rx, ry) * 3));
        k = Math.min(k, 44);
        Rib[] ribs = new Rib[k + 1];
        for (int i = 0; i <= k; i++) {
            double u = tail + (head - tail) * i / k, w = a + (b - a) * u, s = (double) i / k;
            Vec3 d = x.scale(Math.cos(w) * rx).add(y.scale(Math.sin(w) * ry));
            // Thin where the blade enters, full in the middle, a point at the leading end.
            double full = Math.pow(Math.sin(Math.PI * Math.clamp(u * .92 + .04, 0, 1)), .55) * Math.min(1, (1 - s) * 7 + .16) * Math.min(1, s * 3.2 + .05);
            Vec3 bow = n.scale(lift * Math.sin(Math.PI * u));
            Vec3 edge = o.add(d).add(bow);
            ribs[i] = new Rib(o.add(d.scale(1 - deep * full * (1 - .35 * t))).add(bow.scale(.4)), edge, 1, ease((t - .30) / .70) * (1.05 - .45 * s) + .25 * (1 - s) * t);
        }
        wake(ribs);
    }

    /** Flat ring in the plane of x and y. */
    public void ring(Vec3 o, Vec3 x, Vec3 y, double r, double w) {
        ring(o, x, y, r, w, 0);
    }

    /** Flat mark on the floor between two points. */
    public void scratch(Vec3 a, Vec3 b, Vec3 w, boolean hot) {
        double l = a.distanceTo(b);
        int mode = hot ? SHAFT : SOLID;
        v(Sink.GROUND, mode, a.subtract(w), 0, 0, 1, 0, w.length() * 2, UP);
        v(Sink.GROUND, mode, b.subtract(w), l, 0, 1, 0, w.length() * 2, UP);
        v(Sink.GROUND, mode, b.add(w), l, 1, 1, 0, w.length() * 2, UP);
        v(Sink.GROUND, mode, a.add(w), 0, 1, 1, 0, w.length() * 2, UP);
    }

    /** With a slope, the inner side of the ring is pulled along the axis, which makes a cone. */
    public void ring(Vec3 o, Vec3 x, Vec3 y, double r, double w, double slope) {
        if (r <= .01 || w <= .004) return;
        int k = Math.clamp((int) (r * 24), 36, 96);
        Vec3 n = x.cross(y).scale(slope);
        Rib[] ribs = new Rib[k + 1];
        for (int i = 0; i <= k; i++) {
            Vec3 d = turn(x, y, Math.TAU * i / k);
            ribs[i] = new Rib(o.add(d.scale(Math.max(0, r - w))).add(n), o.add(d.scale(r)));
        }
        strip(Sink.LIGHT, RING, ribs, 0);
    }

    /** Flying spark with a hot head. */
    public void streak(Vec3 tail, Vec3 head, double half) {
        band(STREAK, tail, head, half, half, 0, 1);
    }

    /** Ray of light from a to b. */
    public void shaft(Vec3 a, Vec3 b, double half) {
        band(SHAFT, a, b, half, half, 0, a.distanceTo(b));
    }

    public void beam(Vec3 a, Vec3 b, double half) {
        band(BEAM, a, b, half, half, 0, a.distanceTo(b));
    }

    private void band(int mode, Vec3 a, Vec3 b, double ha, double hb, double u0, double u1) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1e-6 || alpha <= .004) return;
        d = d.normalize();
        Vec3 sa = facing(d, a).scale(ha), sb = facing(d, b).scale(hb);
        if (sa.dot(sb) < 0) sb = sb.scale(-1);
        v(Sink.LIGHT, mode, a.subtract(sa), u0, 0, 1, 0, ha * 2, UP);
        v(Sink.LIGHT, mode, b.subtract(sb), u1, 0, 1, 0, hb * 2, UP);
        v(Sink.LIGHT, mode, b.add(sb), u1, 1, 1, 0, hb * 2, UP);
        v(Sink.LIGHT, mode, a.add(sa), u0, 1, 1, 0, ha * 2, UP);
    }

    public Vec3 facing(Vec3 direction, Vec3 at) {
        Vec3 s = direction.cross(eye.subtract(at));
        return s.lengthSqr() < 1e-8 ? right : s.normalize();
    }

    /**
     * A wound in the air between two points: black inside, burning at the edge. across spans its plane together with the
     * way from a to b, half is half of its width in the middle and teeth goes from a smooth lens (0) to a jaw (1).
     */
    public void rift(Vec3 a, Vec3 b, Vec3 across, double half, double teeth) {
        double l = a.distanceTo(b);
        if (l < .05 || half < .004 || alpha <= .004 || gone >= 1) return;
        Vec3 s = across.normalize().scale(half), form = new Vec3(Math.sqrt(Math.min(1, half / l)), teeth, 0);
        v(Sink.LIGHT, RIFT, a.subtract(s), 0, 0, 1, 0, l, form);
        v(Sink.LIGHT, RIFT, b.subtract(s), 1, 0, 1, 0, l, form);
        v(Sink.LIGHT, RIFT, b.add(s), 1, 1, 1, 0, l, form);
        v(Sink.LIGHT, RIFT, a.add(s), 0, 1, 1, 0, l, form);
    }

    /** The same, turned to whoever looks. */
    public void rift(Vec3 a, Vec3 b, double half, double teeth) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() > 1e-6) rift(a, b, facing(d.normalize(), a.lerp(b, .5)), half, teeth);
    }

    /** Lightning between two points, redrawn every other tick. */
    public void bolt(Vec3 a, Vec3 b, double half, long seed, double wild, int forks) {
        Vec3 d = b.subtract(a);
        double l = d.length();
        if (l < .05) return;
        long s = seed * 31 + (long) Math.floor(now * .5);
        Vec3 x = facing(d.normalize(), a), y = x.cross(d.normalize());
        int n = Math.clamp((int) (l * 1.7), 3, 16);
        Vec3 last = a;
        double u = 0;
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n, k = i == n ? 0 : wild * Math.min(1, l * .22);
            Vec3 p = a.lerp(b, t).add(x.scale((chance(s, i) - .5) * 2 * k)).add(y.scale((chance(s, i + 50) - .5) * 2 * k));
            band(BOLT, last, p, half, half, u, u + l / n);
            u += l / n;
            if (forks > 0 && i < n && chance(s, i + 90) < .34 + .1 * forks) {
                Vec3 e = p.add(d.normalize().scale(l * (.10 + .10 * chance(s, i + 120)))).add(x.scale((chance(s, i + 150) - .5) * l * .5)).add(y.scale((chance(s, i + 170) - .5) * l * .4));
                bolt(p, e, half * .52, s + i * 977L, wild * .7, forks - 1);
            }
            last = p;
        }
    }

    // ---- volumes ----
    /** Round body along a path. The radius is asked for at every step of the path. */
    public void tube(int pass, int mode, DoubleFunction<Vec3> path, DoubleUnaryOperator radius, int steps, int sides, double flow) {
        if (alpha <= .004) return;
        Vec3 p = path.apply(0), t = path.apply(1.0 / steps).subtract(p);
        if (t.lengthSqr() < 1e-9) return;
        t = t.normalize();
        Vec3 s = side(t);
        Vec3[] last = null, lastN = null;
        double u = flow, lastR = 0;
        for (int i = 0; i <= steps; i++) {
            double k = (double) i / steps, r = radius.applyAsDouble(k);
            Vec3 next = path.apply(Math.min(1, k + 1.0 / steps));
            if (i < steps && next.distanceToSqr(p) > 1e-9) t = next.subtract(p).normalize();
            Vec3 n = t.cross(s);
            if (n.lengthSqr() < 1e-6) n = UP;
            n = n.normalize();
            s = n.cross(t).normalize();
            Vec3[] ring = new Vec3[sides], normal = new Vec3[sides];
            for (int j = 0; j < sides; j++) {
                normal[j] = turn(s, n, Math.TAU * j / sides);
                ring[j] = p.add(normal[j].scale(r));
            }
            double step = last == null ? 0 : p.distanceTo(path.apply(Math.max(0, k - 1.0 / steps)));
            if (last != null) for (int j = 0; j < sides; j++) {
                int q = (j + 1) % sides;
                double w0 = (double) j / sides, w1 = (j + 1.0) / sides, around = Math.TAU * Math.max(r, lastR);
                v(pass, mode, last[j], u, w0, 1, 0, around, lastN[j]);
                v(pass, mode, last[q], u, w1, 1, 0, around, lastN[q]);
                v(pass, mode, ring[q], u + step, w1, 1, 0, around, normal[q]);
                v(pass, mode, ring[j], u + step, w0, 1, 0, around, normal[j]);
            }
            u += step;
            last = ring;
            lastN = normal;
            lastR = r;
            p = next;
        }
    }

    /** Living water. */
    public void water(DoubleFunction<Vec3> path, DoubleUnaryOperator radius, int steps) {
        tube(Sink.SMOKE, WATER, path, radius, steps, 7, 0);
    }

    /** Root, vine or branch with bark. */
    public void root(DoubleFunction<Vec3> path, DoubleUnaryOperator radius, int steps) {
        tube(Sink.SOLID, SOLID, path, radius, steps, 5, 0);
    }

    /** Spike from a to b. */
    public void spike(Vec3 a, Vec3 b, double half) {
        tube(Sink.SOLID, SOLID, k -> a.lerp(b, k), k -> half * (1 - k), 1, 4, 0);
    }

    /** Six sided crystal that stands on o along the axis. */
    public void crystal(Vec3 o, Vec3 axis, double high, double r) {
        Vec3 a = axis.normalize(), x = side(a), y = a.cross(x);
        Vec3 peak = o.add(a.scale(high));
        for (int i = 0; i < 6; i++) {
            Vec3 d = turn(x, y, i * Math.PI / 3), e = turn(x, y, (i + 1) * Math.PI / 3), n = d.add(e).normalize();
            Vec3 p = o.add(d.scale(r * .72)), q = o.add(e.scale(r * .72)), s = o.add(d.scale(r)).add(a.scale(high * .68)), t = o.add(e.scale(r)).add(a.scale(high * .68));
            face(CRYSTAL, p, q, t, s, n);
            face(CRYSTAL, s, t, peak, peak, n.add(a.scale(.8)).normalize());
        }
    }

    /** One flat face with bark, scale or crystal on it. */
    public void face(int mode, Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 n) {
        double w = a.distanceTo(b), h = Math.max(b.distanceTo(c), a.distanceTo(d));
        v(Sink.SOLID, mode, a, 0, 0, 1, 0, w, n);
        v(Sink.SOLID, mode, b, 0, mode == CRYSTAL ? w : 1, 1, 0, w, n);
        v(Sink.SOLID, mode, c, h, mode == CRYSTAL ? w : 1, 1, 0, w, n);
        v(Sink.SOLID, mode, d, h, 0, 1, 0, w, n);
    }

    public void slab(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 n) {
        face(SOLID, a, b, c, d, n);
    }

    /** Box around o with half axes x, y, z. */
    public void box(Vec3 o, Vec3 x, Vec3 y, Vec3 z) {
        Vec3 nx = x.normalize(), ny = y.normalize(), nz = z.normalize();
        slab(o.add(y).subtract(x).subtract(z), o.add(y).add(x).subtract(z), o.add(y).add(x).add(z), o.add(y).subtract(x).add(z), ny);
        slab(o.subtract(y).subtract(x).subtract(z), o.subtract(y).add(x).subtract(z), o.subtract(y).add(x).add(z), o.subtract(y).subtract(x).add(z), ny.scale(-1));
        slab(o.add(x).subtract(y).subtract(z), o.add(x).subtract(y).add(z), o.add(x).add(y).add(z), o.add(x).add(y).subtract(z), nx);
        slab(o.subtract(x).subtract(y).subtract(z), o.subtract(x).subtract(y).add(z), o.subtract(x).add(y).add(z), o.subtract(x).add(y).subtract(z), nx.scale(-1));
        slab(o.add(z).subtract(y).subtract(x), o.add(z).subtract(y).add(x), o.add(z).add(y).add(x), o.add(z).add(y).subtract(x), nz);
        slab(o.subtract(z).subtract(y).subtract(x), o.subtract(z).subtract(y).add(x), o.subtract(z).add(y).add(x), o.subtract(z).add(y).subtract(x), nz.scale(-1));
    }

    /** Bubble of pressure. */
    public void bubble(Vec3 c, double r) {
        if (r < .02 || alpha <= .004) return;
        int n = r > 2.5 ? 28 : 20, m = n / 2;
        for (int i = 0; i < m; i++) for (int j = 0; j < n; j++) for (int q = 0; q < 4; q++) {
            int a = i + (q > 1 ? 1 : 0), b = j + (q == 1 || q == 2 ? 1 : 0);
            double p = Math.PI * a / m, t = Math.TAU * b / n;
            Vec3 d = new Vec3(Math.sin(p) * Math.cos(t), Math.cos(p), Math.sin(p) * Math.sin(t));
            v(Sink.LIGHT, BUBBLE, c.add(d.scale(r)), (double) b / n, (double) a / m, 1, 0, 0, d);
        }
    }

    /** Wall of a sphere, from the top down to a little under the middle. The lines on it are as wide at any size. */
    public void wall(Vec3 c, double r) {
        if (r < .02 || alpha <= .004) return;
        int n = 44, m = 16;
        double low = Math.PI * .62;
        for (int i = 0; i < m; i++) for (int j = 0; j < n; j++) for (int q = 0; q < 4; q++) {
            int a = i + (q > 1 ? 1 : 0), b = j + (q == 1 || q == 2 ? 1 : 0);
            double w = low * a / m, t = Math.TAU * b / n;
            Vec3 d = new Vec3(Math.sin(w) * Math.cos(t), Math.cos(w), Math.sin(w) * Math.sin(t));
            v(Sink.LIGHT, WALL, c.add(d.scale(r)), (double) b / n, w / Math.PI, 1, 0, r, d);
        }
    }

    /** A front that runs over the floor. The ink's gone is its progress. */
    public void front(Vec3 at, double r) {
        Vec3 o = at.add(0, .05, 0);
        v(Sink.GROUND, FRONT, o.add(-r, 0, -r), -1, -1, 1, 0, r, UP);
        v(Sink.GROUND, FRONT, o.add(r, 0, -r), 1, -1, 1, 0, r, UP);
        v(Sink.GROUND, FRONT, o.add(r, 0, r), 1, 1, 1, 0, r, UP);
        v(Sink.GROUND, FRONT, o.add(-r, 0, r), -1, 1, 1, 0, r, UP);
    }

    /** Several puffs or flames over the life of one drawing. */
    public static int frame(Cell c, double t) {
        return Math.clamp((int) (t * c.frames), 0, c.frames - 1);
    }

    public int loop(Cell c, double perTick, int offset) {
        return Math.floorMod((int) (now * perTick) + offset, c.frames);
    }

    /** The bits that fly out of a clash: white first, then the colour, falling at the end. */
    public void sparks(Vec3 o, Vec3 axis, double spread, int count, double speed, double t, double life, double half, long seed) {
        double k = t / life;
        if (k < 0 || k >= 1) return;
        Vec3 n = axis.lengthSqr() < 1e-6 ? UP : axis.normalize(), x = side(n), y = n.cross(x);
        for (int i = 0; i < count; i++) {
            double a = Math.TAU * chance(seed, i * 3), c = spread * Math.sqrt(chance(seed, i * 3 + 1)), q = .45 + .75 * chance(seed, i * 3 + 2);
            double own = k / (.55 + .45 * chance(seed, i + 700));
            if (own >= 1) continue;
            Vec3 d = n.scale(Math.cos(c)).add(turn(x, y, a).scale(Math.sin(c)));
            double far = speed * q * (1 - Math.exp(-3.2 * own)) , before = speed * q * (1 - Math.exp(-3.2 * Math.max(0, own - .10 - .06 * (1 - own))));
            double fall = own * own * speed * .22;
            streak(o.add(d.scale(before)).add(0, -fall * .82, 0), o.add(d.scale(far)).add(0, -fall, 0), half * (1.1 - own * .8));
        }
    }

    /** Dust that rolls away from a point of the floor. */
    public void dust(Vec3 at, double r, int count, double size, double t, long seed) {
        if (t < 0 || t >= 1) return;
        for (int i = 0; i < count; i++) {
            double a = i * 2.39996 + chance(seed, i) * .9, q = .55 + .45 * chance(seed, i + 40), own = Math.clamp(t * (1.05 + .35 * chance(seed, i + 80)), 0, 1);
            if (own >= 1) continue;
            Cell c = i % 2 == 0 ? Cell.DUST_0 : Cell.DUST_1;
            double s = size * q * (.55 + .65 * out(own));
            board(Sink.SMOKE, c, frame(c, own), at.add(polar(a, r * q * out(own), s * .70 + r * .10 * own)), s, 0);
        }
    }

    /** Smoke that swells and climbs. */
    public void smoke(Vec3 at, double r, double climb, int count, double size, double t, long seed) {
        if (t < 0 || t >= 1) return;
        for (int i = 0; i < count; i++) {
            double a = i * 2.39996 + chance(seed, i) * .9, q = .5 + .5 * chance(seed, i + 40), own = Math.clamp(t * 1.25 - .22 * chance(seed, i + 80), 0, 1);
            if (own <= 0 || own >= 1) continue;
            Cell c = switch (i & 3) { case 0 -> Cell.PUFF_0; case 1 -> Cell.PUFF_1; case 2 -> Cell.PUFF_2; default -> Cell.PUFF_3; };
            board(Sink.SMOKE, c, frame(c, own), at.add(polar(a, r * q * out(own), climb * own * q + size * .3)), size * q * (.6 + .7 * out(own)), chance(seed, i + 120) - .5);
        }
    }
}
