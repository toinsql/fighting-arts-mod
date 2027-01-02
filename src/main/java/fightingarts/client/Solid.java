package fightingarts.client;

import fightingarts.client.fx.Pen;
import java.util.function.DoubleFunction;
import net.minecraft.world.phys.Vec3;

/** Bodies with a surface, made of flat pieces. Ink and light are set before. */
final class Solid {
    private Solid() {}

    static void ball(Pen p, Vec3 o, double r, int rows, int cols) { ball(p, o, new Vec3(r, 0, 0), new Vec3(0, r, 0), new Vec3(0, 0, r), rows, cols); }

    static void ball(Pen p, Vec3 o, Vec3 x, Vec3 y, Vec3 z, int rows, int cols) {
        for (int i = 0; i < rows; i++) for (int k = 0; k < cols; k++) {
            Vec3 a = on(x, y, z, i, k, rows, cols), b = on(x, y, z, i, k + 1, rows, cols), c = on(x, y, z, i + 1, k + 1, rows, cols), d = on(x, y, z, i + 1, k, rows, cols);
            p.slab(o.add(a), o.add(b), o.add(c), o.add(d), a.add(b).add(c).add(d).normalize());
        }
    }

    private static Vec3 on(Vec3 x, Vec3 y, Vec3 z, int i, int k, int rows, int cols) {
        double v = Math.PI * i / rows, u = Math.TAU * k / cols;
        return y.scale(Math.cos(v)).add(x.scale(Math.sin(v) * Math.cos(u))).add(z.scale(Math.sin(v) * Math.sin(u)));
    }

    /** x and y are as long as its radius. */
    static void disc(Pen p, Vec3 o, Vec3 x, Vec3 y, int n) {
        Vec3 up = x.cross(y).normalize();
        for (int i = 0; i < n; i += 2) {
            double a = i * Math.TAU / n, s = Math.TAU / n;
            p.slab(o, o.add(round(x, y, a)), o.add(round(x, y, a + s)), o.add(round(x, y, a + s * 2)), up);
        }
    }

    static Vec3 round(Vec3 x, Vec3 y, double a) { return x.scale(Math.cos(a)).add(y.scale(Math.sin(a))); }

    /** A band that closes. x and y are unit vectors. */
    static void hoop(Pen p, Vec3 o, Vec3 x, Vec3 y, double r, double wide, double thick, int n) {
        Vec3 z = x.cross(y).normalize();
        for (int i = 0; i < n; i++) {
            double a = (i + .5) * Math.TAU / n;
            Vec3 out = round(x, y, a), along = round(x, y, a + Math.PI / 2);
            p.box(o.add(out.scale(r)), along.scale(r * Math.tan(Math.PI / n) * 1.04), out.scale(thick), z.scale(wide));
        }
    }

    /** A leaf: thin at both ends. across is half as wide as the widest place. */
    static void leaf(Pen p, DoubleFunction<Vec3> spine, Vec3 across, int n, double blunt) {
        for (int i = 0; i < n; i++) {
            double u = i / (double) n, v = (i + 1.) / n;
            Vec3 a = spine.apply(u), b = spine.apply(v), x = across.scale(wide(u, blunt)), y = across.scale(wide(v, blunt));
            Vec3 m = b.subtract(a).cross(across);
            if (m.lengthSqr() < 1e-9) continue;
            p.slab(a.add(x), a.subtract(x), b.subtract(y), b.add(y), m.normalize());
        }
    }

    private static double wide(double u, double blunt) { return Math.pow(Math.sin(Math.PI * Math.min(1, .06 + u * .94)), blunt); }
}
