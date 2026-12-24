package fightingarts.client.fx;

import net.minecraft.world.phys.Vec3;
import fightingarts.client.fx.Pen.Sink;
import static fightingarts.client.fx.Pen.*;

/** Contact, guard, parry, dash and slide. Times are in ticks. */
public final class CombatFx {
    public static final double HIT = 11, GUARD = 14, PARRY = 18, DASH = 12, SKID = 26, LANDING = 26, COUNTER = 16;

    private CombatFx() {}

    /** A hit on flesh. The weight goes from 0 (a scratch) to 1 (the end of a combo). */
    public static void hit(Pen p, Vec3 at, Vec3 dir, double weight, double size, Ramp style, double t, long seed) {
        Vec3 d = dir.normalize(), x = side(d), y = x.cross(d);
        double big = (.55 + .75 * weight) * size, roll = chance(seed, 1) * Math.PI;
        Cell star = weight > .55 ? Cell.BURST_BIG : seed % 2 == 0 ? Cell.BURST_0 : Cell.BURST_1;
        double k = t / (weight > .55 ? 8 : 6.5);
        if (k < 1) {
            p.ink(style).seed(seed);
            p.board(star, frame(star, k), at, big * (.85 + .35 * k), roll);
        }
        // The cut itself, on top for the first ticks.
        if (t < 4.5) {
            p.ink(Ramp.WHITE, 1, ease((t - 2) / 2.5));
            p.board(Cell.CUT, (int) (seed & 1), at, big * (1.05 + .10 * t), roll + 1.1);
        }
        double ring = t / 6;
        if (ring < 1) {
            p.ink(weight > .55 ? Ramp.WHITE : style, 1, ease(ring) * .95).seed(seed + 5);
            p.ring(at.add(d.scale(.1)), x, y, big * (.35 + 1.05 * out(ring)), .15 * (1 - ring) + .03);
        }
        // Red slivers fly on through the target, sparks come back.
        p.ink(Ramp.FLESH);
        slivers(p, at.add(d.scale(.15)), d, .95, 6 + (int) (9 * weight), 1.5 + 1.9 * weight, t, 9 + 3 * weight, .09 + .05 * weight, seed);
        p.ink(style);
        p.sparks(at, d.scale(-1).add(0, .5, 0), 1.25, 5 + (int) (9 * weight), 1.0 + 1.1 * weight, t, 8, .022 + .012 * weight, seed + 9);
    }

    /** Small solid pieces that spin, fly and fall. */
    public static void slivers(Pen p, Vec3 o, Vec3 axis, double spread, int count, double speed, double t, double life, double size, long seed) {
        bits(p, Sink.LIGHT, Cell.SHARD, o, axis, spread, count, speed, t, life, size, .35, seed);
    }

    public static void bits(Pen p, int pass, Cell c, Vec3 o, Vec3 axis, double spread, int count, double speed, double t, double life,
                            double size, double weight, long seed) {
        double k = t / life;
        if (k < 0 || k >= 1) return;
        Vec3 n = axis.lengthSqr() < 1e-6 ? UP : axis.normalize(), x = side(n), y = n.cross(x);
        for (int i = 0; i < count; i++) {
            double own = k / (.6 + .4 * chance(seed, i + 500));
            if (own >= 1) continue;
            double a = Math.TAU * chance(seed, i * 3), s = spread * Math.sqrt(chance(seed, i * 3 + 1)), q = .4 + .8 * chance(seed, i * 3 + 2);
            Vec3 d = n.scale(Math.cos(s)).add(turn(x, y, a).scale(Math.sin(s)));
            Vec3 at = o.add(d.scale(speed * q * (1 - Math.exp(-2.6 * own)))).add(0, -weight * speed * own * own, 0);
            p.board(pass, c, (int) (i + t * (c.frames == 8 ? .8 : 0)) % c.frames, at, size * (.7 + .6 * chance(seed, i + 300)) * Math.min(1, (1 - own) * 2.6),
                    i * 1.7 + t * (.22 + .3 * chance(seed, i + 400)) * (i % 2 == 0 ? 1 : -1));
        }
    }

    /** The guard takes the blow: a clean blue ring, a golden one at another angle, and sparks that fall to the floor. */
    public static void guard(Pen p, Vec3 at, Vec3 dir, Ramp style, double t, long seed) {
        Vec3 d = dir.normalize(), x = side(d), y = x.cross(d);
        double k = t / 9;
        if (t < 4) {
            p.ink(Ramp.GUARD).seed(seed);
            p.board(Cell.BURST_0, frame(Cell.BURST_0, t / 5), at, .62, chance(seed, 2) * 3);
        }
        if (k < 1) {
            p.ink(Ramp.GUARD, 1, ease((k - .35) / .65) * .95).seed(seed);
            p.ring(at, x, y, .22 + 1.45 * out(k), .20 * (1 - k) + .03, -.10 * (1 - k));
            Vec3 lean = y.scale(.52).add(d.scale(.85)).normalize();
            p.ink(Ramp.PARRY, 1, ease((k - .25) / .75) * .98).seed(seed + 3);
            p.ring(at, x, lean, .15 + 1.15 * out(k * 1.1), .14 * (1 - k) + .02);
        }
        p.ink(Ramp.SPARK);
        p.sparks(at, d.scale(-1).add(0, .35, 0), 1.35, 24, 2.5, t, 13, .026, seed);
        p.ink(style);
        p.sparks(at, d, 1.1, 8, 1.4, t, 8, .02, seed + 40);
    }

    /** Perfect guard: a white star with a long flare, two wide golden rings, a storm of sparks. */
    public static void parry(Pen p, Vec3 at, Vec3 dir, Ramp style, double t, long seed) {
        Vec3 d = dir.normalize(), x = side(d), y = x.cross(d);
        if (t < 5) {
            double k = t / 5, w = 1 - k;
            p.ink(Ramp.PARRY, 1, in(k) * .8).seed(seed);
            Vec3 h = p.right.scale(.5 + 3.6 * out(k * 2));
            p.shaft(at.subtract(h), at.add(h), .10 * w + .01);
            Vec3 v = p.up.scale(.3 + 1.3 * out(k * 2));
            p.shaft(at.subtract(v), at.add(v), .07 * w + .01);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, k * .9), at, 1.25, .2);
        }
        double k = t / 12;
        if (k < 1) {
            p.ink(Ramp.PARRY, 1, ease((k - .3) / .7) * .98).seed(seed);
            p.ring(at, x, y, .3 + 2.5 * out(k), .26 * (1 - k) + .03, -.2 * (1 - k));
            p.ink(style, 1, ease((k - .2) / .8)).seed(seed + 4);
            p.ring(at, turn(x, d, .8), y, .2 + 1.9 * out(k * 1.15), .17 * (1 - k) + .02);
            p.ink(Ramp.WHITE, .9, ease(k * 1.4) * .95).seed(seed + 8);
            p.bubble(at, .3 + 1.25 * out(k * 1.6));
        }
        p.ink(Ramp.SPARK);
        p.sparks(at, UP, 2.6, 40, 3.6, t, 17, .032, seed);
        p.ink(Ramp.WHITE);
        p.sparks(at, d.scale(-1), 1.0, 12, 2.6, t, 9, .02, seed + 77);
    }

    /** First strike into the opening left by a parry. */
    public static void counter(Pen p, Vec3 at, Vec3 dir, Ramp style, double t, long seed) {
        hit(p, at, dir, 1, .9, style, t, seed);
        Vec3 d = dir.normalize(), x = side(d), y = x.cross(d);
        double k = t / 10;
        if (k < 1) {
            p.ink(Ramp.PARRY, 1, ease((k - .2) / .8)).seed(seed);
            for (int i = 0; i < 3; i++) {
                Vec3 o = at.add(d.scale(.5 * i + 1.6 * out(k) * (i + 1) * .5));
                p.ring(o, x, y, (.95 - .2 * i) * (.5 + .6 * out(k)), .15 * (1 - k) + .02, -.25);
            }
        }
    }

    /** Sidestep: two pale rings left behind, streaks of air, dust where the foot pushed. */
    public static void dash(Pen p, Vec3 from, Vec3 to, Vec3 dir, boolean air, Ramp style, double light, double t, long seed) {
        Vec3 d = dir.normalize(), x = side(d);
        Vec3 chest = from.add(0, 1, 0);
        double k = t / 9, l = Math.max(.1, to.subtract(from).dot(d));
        if (k < 1) {
            p.ink(style, 1, ease((k - .15) / .85) * .98).seed(seed);
            p.ring(chest, x, UP, .35 + .75 * out(k), .11 * (1 - k) + .02, .08);
            p.ink(Ramp.AIR, 1, ease(k) * .98).seed(seed + 3);
            p.ring(chest.add(d.scale(Math.min(l, 1.1))), x, UP, .25 + .55 * out(k), .09 * (1 - k) + .02, .08);
        }
        double fade = span(t, 3, 10);
        if (fade < 1) {
            for (int i = 0; i < 9; i++) {
                double a = Math.TAU * i / 9 + chance(seed, i), r = .32 + .42 * chance(seed, i + 20), begin = l * (.45 * fade + .25 * chance(seed, i + 40));
                Vec3 o = from.add(0, .98, 0).add(x.scale(Math.cos(a) * r)).add(0, Math.sin(a) * r * 1.25, 0);
                p.ink(i % 3 == 0 ? style : Ramp.AIR, .9, fade);
                p.streak(o.add(d.scale(begin)), o.add(d.scale(Math.max(begin + .1, l - .2 * chance(seed, i + 60)))), .028 * (1 - fade) + .006);
            }
        }
        if (!air) {
            p.ink(Ramp.DUSTY).place(light);
            p.dust(from.subtract(d.scale(.15)), .85, 7, .34, t / 12, seed);
            p.ink(Ramp.DUSTY, .8, t / 9).place(light).seed(seed);
            if (t < 9) p.front(from, 1.1);
        }
    }

    /** One step of a braking slide: hot scratch on the floor that cools down, smoke that swells and stays behind. */
    public static void skid(Pen p, Vec3 a, Vec3 b, double heat, Ramp style, double light, double t, long seed) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < 1e-5) return;
        Vec3 f = d.normalize(), x = side(f);
        double hot = 1 - span(t, 3, 11);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 o = x.scale(.13 * s).add(0, .022, 0), w = x.scale(.072);
            p.ink(hot > .02 ? Ramp.SPARK : Ramp.SOOT, hot > .02 ? heat : .75 * (1 - span(t, 14, SKID)), hot > .02 ? (1 - hot) * .5 : 0).seed(seed);
            Vec3 from = a.add(o).subtract(f.scale(.04)), to = b.add(o).add(f.scale(.04));
            p.scratch(from, to, w, hot > .02);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 3; i++) {
            double own = (t - i * .6) / (13 + 6 * chance(seed, i));
            if (own <= 0 || own >= 1) continue;
            Vec3 at = a.lerp(b, chance(seed, i + 5)).add(x.scale((chance(seed, i + 9) - .5) * (.4 + 1.1 * out(own)))).add(f.scale(-.25 * own));
            double size = (.20 + .30 * out(own)) * (.65 + .55 * heat);
            Cell c = i % 2 == 0 ? Cell.DUST_0 : Cell.PUFF_1;
            p.board(Sink.SMOKE, c, frame(c, own), at.add(0, size * .75 + .35 * own, 0), size, 0);
        }
        if (heat > .35) {
            p.ink(Ramp.SPARK);
            p.sparks(b.add(0, .05, 0), f.scale(-1).add(0, .55, 0), .7, 4, 1.1 * heat, t, 7, .016, seed);
        }
    }

    /** Air that rushes past the eyes of a fighter in first person. The middle of the view stays free. */
    public static void speed(Pen p, Ramp style, double force, double t, double life, long seed) {
        double k = t / life;
        if (k < 0 || k >= 1) return;
        Vec3 o = p.eye.add(p.look.scale(1.45));
        for (int i = 0; i < 26; i++) {
            double own = (k - .35 * chance(seed, i + 40)) / .65;
            if (own <= 0 || own >= 1) continue;
            double a = Math.TAU * (i + chance(seed, i)) / 26, r = .66 + .30 * chance(seed, i + 20) + .60 * own;
            // Wider than high, like the screen.
            Vec3 d = p.right.scale(Math.cos(a) * 1.45).add(p.up.scale(Math.sin(a) * .92));
            p.ink(i % 3 == 0 ? style : Ramp.AIR, force * (1 - own), 0);
            p.streak(o.add(d.scale(r)), o.add(d.scale(r + (.20 + .34 * chance(seed, i + 60)) * (.5 + own))), .007 + .010 * chance(seed, i + 80));
        }
    }

    /** Heavy landing. */
    public static void landing(Pen p, Vec3 at, double weight, Ramp style, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, 1.1 + 1.2 * weight, 8 + (int) (8 * weight), .36 + .22 * weight, t / 15, seed);
        p.ink(Ramp.DUSTY, 1, t / 11).place(light).seed(seed);
        if (t < 11) p.front(at, 1.5 + 1.5 * weight);
        if (weight > .4) {
            p.ink(Ramp.SOOT, 1, ease(span(t, 14, 30))).seed(seed);
            p.floor(Cell.CRACK_0, 0, at, 1.0 + .9 * weight, seed % 6);
            p.ink(Ramp.DUSTY).place(light);
            bits(p, Sink.SMOKE, Cell.ROCK, at.add(0, .1, 0), UP, .9, 6 + (int) (8 * weight), 1.5 + weight, t, 14, .07, .8, seed);
            }
    }
}
