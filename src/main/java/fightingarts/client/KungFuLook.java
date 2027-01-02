package fightingarts.client;

import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** The Three Dragons: everything is water, and some of it has teeth. */
final class KungFuLook extends MasterLook {
    KungFuLook() { super(Cell.SEAL_TIDE, Ramp.WATER, Ramp.FOAM, Ramp.JADE); }

    @Override void trail(Pen p, int kind, List<Vec3> path, double size, double gone, double t, long seed) {
        if (kind != 1 || path.size() < 3) { super.trail(p, kind, path, size, gone, t, seed); return; }
        int n = path.size() - 1;
        KungFuFx.dragon(p, u -> {
            double q = Math.clamp(u, 0, 1) * n;
            int i = Math.min(n - 1, (int) q);
            return path.get(i).lerp(path.get(i + 1), q - i).add(0, .25 * Math.sin(u * 9 - t * .35) * (1 - u), 0);
        }, size * .8, gone, 1, seed);
        if (gone <= 0) { p.ink(Ramp.PARRY); p.board(Cell.GLOW, 0, path.getLast(), size * 1.6, 0); }
    }

    /** A dragon swims along the lane, half in the floor. */
    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 d = to.subtract(from);
        double k = t / life, head = out(k * 1.5) * 1.15, tail = Math.max(0, head - .42);
        KungFuFx.dragon(p, u -> from.add(d.scale(tail + (head - tail) * u)).add(0, .5 + 1.3 * Math.sin((tail + (head - tail) * u) * 15), 0), half * .62, span(k, .75, 1), light, seed);
        for (int i = 0; i < 12; i++) {
            double u = (i + .5) / 12;
            if (u > head) continue;
            p.ink(Ramp.FOAM, 1 - k).seed(seed + i);
            p.sparks(from.add(d.scale(u)).add(0, .2, 0), UP, .8, 4, .3, t - u * 6, 14, .07, seed + i);
        }
    }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        KungFuFx.surge(p, from.add(0, .9, 0), to.add(0, .9, 0), half * 1.3, t, 24, seed);
        super.crossing(p, from, to, half, light, t, seed);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        KungFuFx.splash(p, at, r, light, t, seed);
        if (r > 3) MasterFx.crash(p, at, r, ink, light, t, seed);
    }

    @Override void wall(Pen p, Vec3 at, Vec3 d, Vec3 s, double wide, double where, double gap, double up, double gone, double t, double light, long seed) {
        double high = (gap > 0 ? 4.4 : .9) * up;
        int n = Math.max(6, (int) (wide * 1.1));
        for (int i = -n; i < n; i++) {
            double a = i * wide / n, b = (i + 1) * wide / n;
            if (gap > 0) { if (a < where - gap && b > where - gap) b = where - gap; if (a < where + gap && b > where + gap) a = where + gap; if (a >= where - gap - 1e-6 && b <= where + gap + 1e-6) continue; }
            double ha = high * (.86 + .14 * Math.sin(a * 1.1 + t * .3)), hb = high * (.86 + .14 * Math.sin(b * 1.1 + t * .3));
            // Back, curl and the foam on top.
            for (int k = 0; k < 4; k++) {
                double u = k / 4., v = (k + 1) / 4.;
                Vec3 lean0 = d.scale(-1.5 * (1 - u) * (1 - u) + .9 * u * u), lean1 = d.scale(-1.5 * (1 - v) * (1 - v) + .9 * v * v);
                p.ink(k == 3 ? Ramp.FOAM : Ramp.WATER, 1, gone).place(Math.max(.7, light)).seed(seed + i);
                p.slab(at.add(s.scale(a)).add(lean0).add(0, ha * u, 0), at.add(s.scale(b)).add(lean0).add(0, hb * u, 0), at.add(s.scale(b)).add(lean1).add(0, hb * v, 0), at.add(s.scale(a)).add(lean1).add(0, ha * v, 0), d);
            }
            if (i % 2 == 0) { p.ink(Ramp.FOAM, 1, gone).seed(seed + i); p.board(Cell.SPLASH_0, p.loop(Cell.SPLASH_0, .5, i), at.add(s.scale(a)).add(d.scale(1)).add(0, ha, 0), .7, i); }
        }
        if (gap > 0) { p.ink(Ramp.LIME, 1, gone); for (int i = -1; i <= 1; i += 2) p.streak(at.add(s.scale(where + i * gap)), at.add(s.scale(where + i * gap)).add(0, high, 0), .1); }
    }

    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        if (kind == 0) { KungFuFx.pool(p, at.add(0, 1, 0), at, r, t, life, seed); return; }
        double a = Math.min(span(t, 0, 8), 1 - span(t, life - 10, life));
        for (int i = 0; i < 5; i++) {
            double w = i * Math.TAU / 5 - t * .09;
            p.ink(i % 2 == 0 ? Ramp.WATER : Ramp.FOAM, a).seed(seed + i);
            for (int k = 0; k < 14; k++) {
                double q = .4 + k * 1.05, v = w - k * .22;
                p.streak(at.add(polar(v, q, .12)), at.add(polar(v - .22, q + 1.05, .12)), .22 * (1 - k / 16.));
            }
        }
        p.ink(Ramp.WATER, a);
        p.water(u -> at.add(polar(u * 19 - t * .3, .6 + 2.4 * u, 4.5 * u)), u -> .34 * a, 40);
        p.ink(Ramp.CRIMSON, a);
        p.ring(at.add(0, .08, 0), X, Z, r, .1);
    }

    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        int n = (int) Math.clamp((in + out) * 1.4, 6, 34);
        for (int i = 0; i < n; i++) KungFuFx.splash(p, at.add(polar(i * Math.TAU / n, (in + out) / 2, 0)), (out - in) * .28, light, t, seed + i);
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        KungFuFx.drop(p, at.add(0, 13, 0), at, t, 8, seed);
        if (t > 3) KungFuFx.splash(p, at, size, light, t - 3, seed);
    }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        if (weak) return;
        // One of them never leaves.
        KungFuFx.dragon(p, u -> feet.add(polar(now * .09 - 5 + u * 5, 1.5 + .35 * Math.sin(u * 7), .4 + boss.getBbHeight() * (.15 + .9 * u))), .24, 0, 1, boss.getId());
    }

    @Override int spirits() { return 0x7fe6ff; }
}
