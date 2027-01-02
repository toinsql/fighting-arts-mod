package fightingarts.client;

import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Boxe: a fist, a forge, and the bird that does not stay down. */
final class BoxeLook extends MasterLook {
    BoxeLook() { super(Cell.SEAL_BLADES, Ramp.FIRE, Ramp.GOLD, Ramp.BLAST); }

    private static Ramp heat(int i) { return i % 4 == 0 ? Ramp.SPARK : i % 4 == 2 ? Ramp.CRIMSON : Ramp.FIRE; }

    private static void tongue(Pen p, Vec3 at, double size, double t, int i) {
        Cell c = i % 2 == 0 ? Cell.FLAME_1 : Cell.FLAME_0;
        p.standing(Pen.Sink.LIGHT, c, p.loop(c, .6, i * 5), at, size * .8, size * 1.7);
    }

    /** A glove of fire with nobody in it. */
    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize(), s = side(d), u = s.cross(d);
        if (kind == 1) { orb(p, at, size, t, seed); return; }
        double r = size * 1.15;
        p.ink(Ramp.BLAST).place(.98).seed(seed);
        p.box(at, s.scale(r * .62), u.scale(r * .6), d.scale(r * .66));
        p.box(at.add(s.scale(r * .6 * (seed % 2 == 0 ? 1 : -1))).add(u.scale(r * .1)), s.scale(r * .26), u.scale(r * .3), d.scale(r * .4));
        p.ink(Ramp.GOLD).place(.95);
        p.box(at.subtract(d.scale(r * .86)), s.scale(r * .5), u.scale(r * .5), d.scale(r * .22));
        for (int i = 0; i < 4; i++) {
            Vec3 off = turn(s, u, i * 1.57 + t * .7).scale(r * .5);
            p.ink(heat(i)).seed(seed + i);
            p.streak(at.add(off).subtract(d.scale(2.1 + 4 * r)), at.add(off), r * .45);
        }
        p.ink(Ramp.WHITE, .9);
        p.ring(at.add(d.scale(r * .8)), s, u, r * (1 + .15 * Math.sin(t)), .06, -.6);
    }

    private static void orb(Pen p, Vec3 at, double r, double t, long seed) {
        BoxeFx.ball(p, at, r * 1.15, 0, t, seed);
        for (int i = 0; i < 3; i++) { Vec3 a = polar(t * .3 + i * 2.1, 1, .5 * Math.sin(t * .2 + i)).normalize(), b = side(a); p.ink(i == 0 ? Ramp.SPARK : Ramp.FIRE, .9).seed(seed + i); p.ring(at, a, b.cross(a).normalize(), r * (1.5 + .2 * i), .09); }
    }

    @Override void trail(Pen p, int kind, List<Vec3> path, double size, double gone, double t, long seed) {
        Vec3 at = path.getLast();
        for (int i = 0; i < path.size(); i++) {
            double u = (i + 1.) / path.size(), old = 1 - u;
            p.ink(heat(i), u * (1 - gone), ease(old)).seed(seed + i);
            tongue(p, path.get(i).add(0, .8 * old - size * .5, 0), size * (1.5 - .8 * old), t, i);
        }
        if (gone <= 0) orb(p, at, size, t, seed);
        else { p.ink(Ramp.FIRE, 1, gone).seed(seed); p.bubble(at, size * (1 + 2.5 * out(gone))); }
    }

    @Override void prop(Pen p, int kind, Vec3 at, double r, double t, double warn, double stay, double light, long seed) {
        if (t < warn) {
            p.ink(Ramp.FIRE, span(t, 0, 4)).seed(seed);
            p.floor(Cell.CRACK_1, 0, at, r * (.4 + .5 * t / warn), seed % 6);
            for (int i = 0; i < 5; i++) { p.ink(heat(i), t / warn); tongue(p, at.add(polar(i * 1.26 + t * .05, r * .55, 0)), .25 + .35 * t / warn, t, i); }
            return;
        }
        double k = t - warn, gone = ease(k / (stay + 8));
        p.ink(Ramp.FIRE, 1, gone).seed(seed);
        p.shaft(at, at.add(0, 9 * out(k / 4), 0), r * .62 * (1 - .6 * gone));
        p.ink(Ramp.WHITE, 1, ease(k / (stay + 2))).seed(seed + 1);
        p.shaft(at, at.add(0, 9.5 * out(k / 4), 0), r * .26 * (1 - gone));
        BoxeFx.helix(p, at, UP, 7, r * .9, r * .5, 1.6, seed - t * .4, gone * .9, out(k / 5), .35, gone);
        for (int i = 0; i < 16; i++) { double a = i * 2.39996, h = ((k * .07 + chance(seed, i)) % 1); p.ink(heat(i), 1 - h, ease(Math.max(gone, h))).seed(seed + i); tongue(p, at.add(polar(a + k * .1, r * (.9 - .4 * h), 5 * h)), .9 * (1.2 - h), t, i); }
        p.ink(Ramp.SPARK);
        p.sparks(at.add(0, .3, 0), UP, 1.2, 16, 4, k, 16, .035, seed);
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        if (kind == 1) { bird(p, from, to, half, light, t, life, seed); return; }
        if (kind == 2) {
            BoxeFx.rebirth(p, from, new Vec3(0, 0, 1), half, false, light, t, life, seed);
            BoxeFx.fence(p, from, half * out(t / 16), 60, 3.4, t / life, t * .02, seed);
            return;
        }
        // The crack runs, and what is under the ring comes up through it.
        Vec3 d = to.subtract(from), dir = flat(d), s = side(dir);
        double far = d.horizontalDistance(), run = out(t / 5), k = t / life;
        p.ink(Ramp.FIRE, 1, ease(k)).seed(seed);
        p.rift(from.add(0, .08, 0), from.add(dir.scale(far * run)).add(0, .08, 0), s, half * .7 * (1 - .4 * k), .4);
        int n = (int) Math.clamp(far * 1.6, 6, 34);
        for (int i = 0; i < n; i++) {
            double u = (i + .5) / n, own = k * 1.35 - .35 * u;
            if (own <= 0 || own >= 1) continue;
            p.ink(heat(i), 1, ease(own)).seed(seed + i);
            tongue(p, from.add(dir.scale(far * u)).add(s.scale((chance(seed, i) - .5) * half * 1.3)), .8 + 1.9 * Math.sin(Math.PI * own), t, i);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i * 4 < far; i++) p.dust(from.add(dir.scale(i * 4 + 1)), .9, 3, .5, (t - i) / 20, seed + i);
    }

    /** It gathers height over the far side, folds its wings, and lands at tick 26. */
    private static void bird(Pen p, Vec3 from, Vec3 to, double r, double light, double t, double life, long seed) {
        Vec3 top = from.lerp(to, .55).add(0, 13, 0), at, go;
        java.util.function.DoubleFunction<Vec3> path = w -> {
            if (w < 15) { double k = ease(w / 15); Vec3 side = side(flat(to.subtract(from))).scale(5 * Math.sin(Math.PI * k)); return from.lerp(top, k).add(side).add(0, 2 * Math.sin(Math.PI * k), 0); }
            double k = Math.clamp((w - 15) / 11, 0, 1);
            return top.lerp(to.add(0, .8, 0), k * k);
        };
        if (t < 27) {
            at = path.apply(t); go = path.apply(t + .7).subtract(path.apply(t - .7));
            boolean dive = t > 16;
            Vec3 ahead = go.lengthSqr() < 1e-4 ? new Vec3(0, -1, 0) : go.normalize(), up = dive ? flat(to.subtract(from)).scale(-1) : UP;
            double size = r * .95 * out(t / 6);
            BoxeFx.phoenix(p, at, ahead, up, size, dive ? .7 : .9 * Math.sin(t * .9), dive ? .4 : 1, .25 * (1 - span(t, 0, 5)), seed);
            for (int i = 0; i < 30; i++) {
                double when = t - i * .4;
                if (when < 0) break;
                p.ink(heat(i), 1, ease(i / 30.)).seed(seed + i);
                tongue(p, path.apply(when).add(polar(i * 2.4, .25 * r * chance(seed, i), 0)), 1.5 - i * .035, t, i);
            }
            return;
        }
        BoxeFx.crash(p, to, r, light, t - 26, life - 24, seed);
    }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        BoxeFx.dash(p, from, to, flat(to.subtract(from)), true, false, light, t, 24, seed);
        beam(p, 0, from, to, half * .7, t, 24, light, seed);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        if (r > 4) BoxeFx.crash(p, at, r, light, t, 42, seed);
        else { BoxeFx.boom(p, at.add(0, .7, 0), r, true, light, t, 34, seed); p.ink(Ramp.FIRE, 1, ease((t - 14) / 26)).seed(seed); p.floor(Cell.CRACK_0, 0, at, r, seed); }
    }

    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        BoxeFx.patch(p, at, r, light, t, life, seed);
        p.ink(Ramp.CRIMSON, Math.min(span(t, 0, 4), 1 - span(t, life - 8, life)) * .8);
        p.ring(at.add(0, .06, 0), X, Z, r, .07);
    }

    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        double k = t / life;
        int n = (int) Math.clamp((out * out - in * in) * .9, 8, 80);
        for (int i = 0; i < n; i++) {
            double own = k * 1.2 - .2 * chance(seed, i);
            if (own <= 0 || own >= 1) continue;
            p.ink(heat(i), 1, ease(own)).seed(seed + i);
            tongue(p, at.add(polar(i * 2.39996, Math.sqrt(in * in + (out * out - in * in) * (i + .5) / n), 0)), .7 + 1.5 * Math.sin(Math.PI * own), t, i);
        }
        p.ink(Ramp.FIRE, 1, k).seed(seed);
        p.ring(at.add(0, .1, 0), X, Z, (in + out) / 2, (out - in) * .5, .25);
    }

    @Override void wave(Pen p, Vec3 mid, Vec3 d, Vec3 s, double half, double t, double fade, long seed) {
        super.wave(p, mid, d, s, half, t, fade, seed);
        for (int i = 0; i < 10; i++) { p.ink(heat(i), .9, fade); tongue(p, mid.add(s.scale((chance(seed, i) * 2 - 1) * half)).subtract(d.scale(.3 + 1.3 * chance(seed, i + 9))).add(0, -.5, 0), .5 + .5 * chance(seed, i + 20), t, i); }
    }

    /** A coal from the forge. */
    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        if (t < 5) {
            Vec3 from = at.add(5 * (chance(seed, 1) - .5), 15, 5 * (chance(seed, 2) - .5)), o = from.lerp(at, Math.min(1, t / 4));
            p.ink(Ramp.FIRE).seed(seed);
            p.streak(o.add(from.subtract(at).normalize().scale(5)), o, .55);
            p.ink(Ramp.WHITE);
            p.board(Cell.GLOW, 0, o, 1.1, 0);
        }
        if (t > 3) { BoxeFx.boom(p, at.add(0, .5, 0), size, true, light, t - 3, 20, seed); band(p, at, 0, size, t - 3, 20, light, seed); }
    }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        if (weak) { BoxeFx.fence(p, feet, 1.2, 10, .5, .5, now * .02, boss.getId()); return; }
        Vec3 f = Vec3.directionFromRotation(0, boss.yBodyRot);
        double h = boss.getBbHeight();
        // The bird stands behind him and moves as he breathes.
        BoxeFx.phoenix(p, feet.subtract(f.scale(1.2)).add(0, h * .78 + .12 * Math.sin(now * .1), 0), f.add(0, .5, 0).normalize(), UP, h * 1.02, .25 + .3 * Math.sin(now * .12), .96, .12, boss.getId());
        BoxeFx.fence(p, feet, boss.getBbWidth() * 1.5, 18, 1.1, .25 + .1 * Math.sin(now * .2), now * .03, boss.getId());
    }

    @Override int spirits() { return -1; }
}
