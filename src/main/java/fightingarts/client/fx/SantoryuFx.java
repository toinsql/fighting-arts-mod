package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Green wind, violet moon and the red heron. Times are in ticks. */
public final class SantoryuFx {
    public static final double FANG = 18, WAVE_TAIL = 5, MOON = 20, WHIRL = 24, FINISH = 26, FIRE = 46, STEP = 17, LEAP = 18,
            STRIKE = 11, ROAR = 16, BITE = 24;

    private SantoryuFx() {}

    /** Skill 1. Three fangs race along the charge and close on its end. */
    public static void fang(Pen p, Vec3 from, Vec3 to, boolean awakened, double light, double t, long seed) {
        Vec3 d = to.subtract(from);
        double l = d.length();
        if (l < .05) return;
        d = d.normalize();
        Vec3 x = side(d), y = x.cross(d), a = from.add(0, 1.05, 0), b = to.add(0, 1.05, 0);
        double run = out(t / 3.5), burn = span(t, 3, 14);
        if (burn < 1) for (int i = 0; i < 3; i++) {
            p.ink(i == 1 ? Ramp.LIME : awakened ? Ramp.STORM : Ramp.WIND).seed(seed + i);
            int n = Math.max(8, (int) (l * 3));
            Rib[] ribs = new Rib[n + 1];
            for (int k = 0; k <= n; k++) {
                double u = run * k / n, w = i * Math.TAU / 3 + u * (2.2 + l * .32) + .5;
                double r = .30 + .34 * Math.sin(Math.PI * u), wide = .44 * Math.pow(Math.sin(Math.PI * Math.clamp(u, .02, .98)), .6) * (1 - .4 * burn);
                Vec3 o = a.lerp(b, u), s = turn(x, y, w);
                ribs[k] = new Rib(o.add(s.scale(r - wide * .2)), o.add(s.scale(r + wide)), 1, burn * (1.12 - .5 * u));
            }
            p.wake(ribs);
        }
        // Torn air at the start, then the bite.
        if (t < 9) {
            double k = t / 9;
            p.ink(Ramp.AIR, 1, ease(k) * .97).seed(seed);
            p.ring(a.add(d.scale(.3)), x, y, .4 + 1.3 * out(k), .15 * (1 - k) + .02, .12);
            p.ink(Ramp.WIND, 1, ease(k) * .97).seed(seed + 2);
            p.ring(a.lerp(b, .45), x, y, .35 + .8 * out(k), .12 * (1 - k) + .02, .12);
        }
        double bite = (t - 2) / 11;
        if (bite > 0 && bite < 1) {
            for (int i = 0; i < 3; i++) {
                double w = new double[]{.72, -.72, Math.PI / 2 + .1}[i], own = bite - i * .05;
                Vec3 s = turn(x, y, w);
                p.ink(i == 2 ? Ramp.LIME : awakened ? Ramp.STORM : Ramp.WIND).seed(seed + 7 + i);
                p.slash(b.subtract(d.scale(.9)), s, d, 1.75, 1.75, -.55, Math.PI + .55, .36, own, 0);
            }
            p.ink(Ramp.WHITE, 1, ease(bite * 1.5) * .95);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, bite), b, 1.0 + .3 * bite, .4);
        }
        p.ink(Ramp.LIME);
        p.sparks(b, d, .9, awakened ? 22 : 14, 3.2, t - 2, 12, .025, seed);
        if (awakened) for (int i = 0; i < 3 && t < 9; i++) {
            p.ink(Ramp.STORM, 1, span(t, 4, 9));
            p.bolt(a.lerp(b, i * .3), a.lerp(b, .4 + i * .3).add(x.scale(chance(seed, i) - .5)), .055, seed + i, .55, 1);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i <= (int) (l / 1.4); i++) p.dust(from.add(d.scale(i * 1.4)), .55, 3, .28, (t - i * .5) / 13, seed + i * 7);
    }

    /** The awakened wave of the charge while it flies: three crossed crescents and the wind they drag. */
    public static void wave(Pen p, Vec3 at, Vec3 dir, double fade, double t, long seed) {
        Vec3 d = dir.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 3; i++) {
            double w = i == 2 ? .05 : i == 0 ? .74 : -.74;
            Vec3 s = turn(x, y, w);
            p.ink(i == 0 ? Ramp.WIND : i == 1 ? Ramp.LIME : Ramp.STORM, 1, fade).seed(seed + i);
            leaf(p, at.add(y.scale(i == 2 ? .3 : -.1)), d, s, 1.65, .62, .95, i == 2 ? .14 : .22, fade);
        }
        p.ink(Ramp.WIND, .9, .25 + .75 * fade);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.TAU / 8 + t * .35;
            Vec3 o = at.add(turn(x, y, a).scale(.7 + .6 * chance(seed, i))).subtract(d.scale(.5 + chance(seed, i + 9)));
            p.streak(o.subtract(d.scale(1.6)), o, .035);
        }
    }

    /** Blade of air that flies forward, thick in the middle. */
    public static void crescent(Pen p, Vec3 at, Vec3 ahead, Vec3 across, double half, double bow, double deep) {
        int n = 22;
        Rib[] ribs = new Rib[n + 1];
        for (int i = 0; i <= n; i++) {
            double u = i * 2.0 / n - 1, c = 1 - u * u;
            Vec3 edge = at.add(across.scale(u * half)).add(ahead.scale(bow * (c - .5) * 1.6));
            ribs[i] = new Rib(edge.subtract(ahead.scale(deep * Math.pow(c, .8) + .02)), edge, 1, .10 * (1 - c));
        }
        p.wake(ribs);
    }

    /**
     * A blade of air with a body: two leaves share the edge and open behind it, and a thin shaft draws the edge itself.
     * A flat crescent is a hairline to the eyes that threw it, since it flies straight away from them.
     */
    public static void leaf(Pen p, Vec3 at, Vec3 ahead, Vec3 across, double half, double bow, double deep, double open, double fade) {
        Vec3 n = ahead.cross(across);
        for (int i = -1; i <= 1; i += 2) {
            Rib[] ribs = new Rib[23];
            for (int k = 0; k < ribs.length; k++) {
                double u = k / 11.0 - 1, c = 1 - u * u;
                Vec3 edge = at.add(across.scale(u * half)).add(ahead.scale(bow * (c - .5) * 1.6));
                ribs[k] = new Rib(edge.subtract(ahead.scale(deep * c + .02)).add(n.scale(i * open * c)), edge, 1, .10 * (1 - c));
            }
            p.wake(ribs);
        }
        Vec3 last = null;
        for (int i = 0; i <= 14; i++) {
            double u = i / 7.0 - 1, c = 1 - u * u;
            Vec3 edge = at.add(across.scale(u * half)).add(ahead.scale(bow * (c - .5) * 1.6));
            if (last != null) p.shaft(last, edge, (.012 + .030 * Math.sqrt(half) * c) * (1 - Math.min(1, fade)));
            last = edge;
        }
    }

    /** Skill 2. A wide half moon of violet ink. */
    public static void moon(Pen p, Vec3 feet, Vec3 heading, double reach, boolean echo, double light, double t, long seed) {
        Vec3 d = flat(heading), x = side(d);
        Vec3 o = feet.add(0, 1.0, 0);
        Vec3 lean = d.add(0, echo ? .16 : -.05, 0).normalize();
        double k = t / 13;
        p.ink(Ramp.MOON).seed(seed);
        p.slash(o, x.scale(-1), lean, reach, reach, -.12, Math.PI + .12, .52, k, .12);
        p.ink(Ramp.INK).seed(seed + 3);
        p.slash(o.add(0, -.07, 0), x.scale(-1), lean, reach * .93, reach * .93, -.05, Math.PI + .05, .30, k - .03, .10);
        p.ink(Ramp.WHITE).seed(seed + 5);
        p.slash(o.add(0, .05, 0), x.scale(-1), lean, reach * 1.03, reach * 1.03, 0, Math.PI, .07, k * 1.12, .12);
        // The moon opens for a moment behind the cut.
        double m = t / 12;
        if (m < 1) {
            // Whoever draws the blade sees it far ahead and high, never in front of the target.
            boolean own = p.eye.distanceToSqr(feet.add(0, 1.62, 0)) < .8;
            Vec3 c = o.add(d.scale(own ? reach + 3.2 : reach * .30)).add(0, own ? 3.3 : 1.55, 0);
            p.ink(Ramp.MOON, .95, ease((m - .35) / .65)).seed(seed);
            p.board(Cell.MOON, 0, c, .30 + .55 * out(m * 1.6), 0);
            p.ink(Ramp.MOON, 1, ease(m)).seed(seed + 1);
            p.ring(c, p.right, p.up, .4 + .85 * out(m), .10 * (1 - m) + .02);
        }
        p.ink(Ramp.MOON);
        for (int i = 0; i < 16; i++) {
            double own = t / (9 + 9 * chance(seed, i));
            if (own >= 1) continue;
            double a = Math.PI * (chance(seed, i + 30)), r = reach * (.55 + .5 * chance(seed, i + 60));
            Vec3 at = feet.add(x.scale(Math.cos(a) * r)).add(d.scale(Math.sin(a) * r)).add(0, .1 + own * (1 + 1.2 * chance(seed, i + 90)), 0);
            p.board(i % 3 == 0 ? Cell.TWINKLE : Cell.SHARD, i % 3 == 0 ? frame(Cell.TWINKLE, own) : i & 3, at, .12 * (1 - own * .6), i + t * .2);
        }
        p.ink(Ramp.SMOKE, .9).place(light * .5);
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * (i + .5) / 7;
            p.dust(feet.add(x.scale(Math.cos(a) * reach * .85)).add(d.scale(Math.sin(a) * reach * .85)), .3, 2, .26, (t - 1.5) / 13, seed + i);
        }
    }

    /** Skill 3 while the blades spin: walls of wind that climb and tighten. */
    public static void whirl(Pen p, Vec3 feet, boolean awakened, boolean inside, double light, double t, double total) {
        double grow = ease(t / 9), end = span(t, total - 3, total), spin = t * (.62 + .30 * grow);
        for (int i = 0; i < 7; i++) {
            // From inside, the walls at the height of the eyes would hide the aim.
            if (inside && i > 2 && i < 6) continue;
            double h = .10 + i * .34, r = (.75 + .16 * i + .18 * Math.sin(t * .4 + i)) * (.45 + .75 * grow) * (1 - .35 * end);
            double a = spin * (i % 2 == 0 ? 1 : .82) + i * 1.9;
            p.ink(i % 3 == 1 ? Ramp.LIME : awakened && i % 3 == 2 ? Ramp.STORM : Ramp.WIND, 1, 1 - grow + .10 * (i % 2) + end).seed(i * 11);
            arc(p, feet.add(0, h, 0), r, a, 2.5, .30 + .12 * grow, .10);
            if (i % 2 == 0) arc(p, feet.add(0, h + .1, 0), r * 1.22, a + Math.PI, 1.7, .18, .05);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 9; i++) {
            double c = (t * .06 + i / 9.0) % 1, a = -spin * .7 + i * Math.TAU / 9;
            p.board(Sink.SMOKE, Cell.DUST_0, frame(Cell.DUST_0, c), feet.add(polar(a, 1.5 - .5 * c, .22 + c * .5)), (.22 + .22 * c) * grow, 0);
        }
        p.ink(Ramp.LEAFY).place(light);
        for (int i = 0; i < 12; i++) {
            double c = (t * .035 + i * .083) % 1, a = spin * .9 + i * 2.4;
            p.board(Cell.LEAF, (int) (t * .7) + i & 7, feet.add(polar(a, 1.0 + .8 * chance(9, i), c * 2.7)), .09 * grow, 0);
        }
        p.ink(Ramp.WIND, 1, 1 - .8 * grow + end).seed(4);
        p.floor(Cell.SEAL_BLADES, 0, feet, 1.75 * grow, spin * .8);
        if (awakened) for (int i = 0; i < 3; i++) if (chance((long) t, i) > .45) {
            p.ink(Ramp.STORM);
            p.bolt(feet.add(polar(spin + i * 2, .9, .2)), feet.add(polar(spin + i * 2 + .8, 1.5, 2.3)), .05, (long) t + i, .5, 1);
        }
    }

    /** Arc of wind around a vertical axis. The leading end is at the given angle. */
    public static void arc(Pen p, Vec3 c, double r, double head, double length, double wide, double slope) {
        int n = 20;
        Rib[] ribs = new Rib[n + 1];
        for (int i = 0; i <= n; i++) {
            double u = (double) i / n, a = head - length * (1 - u), w = wide * Math.pow(Math.sin(Math.PI * Math.clamp(u, .03, .97)), .7);
            Vec3 d = polar(a, 1, 0);
            Vec3 o = c.add(d.scale(r * (.90 + .10 * u))).add(0, slope * Math.sin(a * 2), 0);
            ribs[i] = new Rib(o.subtract(d.scale(w * .55)).add(0, -w * .6, 0), o.add(d.scale(w * .25)).add(0, w * .6, 0), 1, .55 * (1 - u));
        }
        p.wake(ribs);
    }

    /** Skill 3, the blow: three cuts taller than a man, a wall of air and green fire behind it. */
    public static void finish(Pen p, Vec3 from, Vec3 to, boolean awakened, double light, double t, long seed) {
        Vec3 d = flat(to.subtract(from)), x = side(d);
        double l = from.distanceTo(to), k = t / 15;
        Vec3 a = from.add(0, 1.15, 0), b = to.add(0, 1.25, 0);
        if (k < 1) for (int i = 0; i < 3; i++) {
            Vec3 s = turn(x, UP, new double[]{.95, -.95, .06}[i]);
            Ramp r = i == 2 ? Ramp.LIME : awakened ? Ramp.STORM : Ramp.WIND;
            p.ink(r).seed(seed + i);
            p.slash(b.subtract(d.scale(1.6)), s, d, 3.3, 3.0, -.35, Math.PI + .35, .42, k - i * .045, 0);
            // The long trail of each blade through the whole dash.
            double burn = span(t, 2, 15);
            int n = Math.max(6, (int) (l * 2.4));
            Rib[] ribs = new Rib[n + 1];
            for (int q = 0; q <= n; q++) {
                double u = out(t / 2.5) * q / n, w = .75 * Math.pow(Math.sin(Math.PI * Math.clamp(u, .03, .97)), .5);
                Vec3 o = a.lerp(b, u).add(s.scale((i - 1) * .12 + .5 * Math.sin(u * 3 + i)));
                ribs[q] = new Rib(o.subtract(s.scale(w * .5)), o.add(s.scale(w * .5)), 1, burn * (1.15 - .5 * u));
            }
            p.wake(ribs);
        }
        for (int i = 0; i < 4; i++) {
            double own = (t - i * 1.1) / 10;
            if (own <= 0 || own >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WIND : Ramp.AIR, 1, ease(own) * .97).seed(seed + 20 + i);
            p.ring(a.lerp(b, i / 3.0), x, UP, .7 + (2.6 - .3 * i) * out(own), .24 * (1 - own) + .03, .16 * (1 - own));
        }
        if (t < 9) {
            p.ink(Ramp.LIME).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), b, 2.0, .3);
        }
        p.ink(Ramp.WIND);
        p.sparks(b, d.add(0, .3, 0), 1.2, 40, 5.0, t, 17, .036, seed);
        if (awakened) for (int i = 0; i < 5 && t < 12; i++) {
            p.ink(Ramp.STORM, 1, span(t, 6, 12));
            p.bolt(a.lerp(b, i / 5.0), a.lerp(b, (i + 1) / 5.0).add(x.scale(2.4 * (chance(seed, i) - .5))).add(0, chance(seed, i + 8) * 1.4 - .4, 0), .075, seed + i, .8, 2);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i <= (int) (l / 1.6); i++) p.dust(from.add(d.scale(i * 1.6)), 1.1, 4, .42, (t - i * .35) / 18, seed + i * 5);
        p.ink(Ramp.DUSTY).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, to.add(0, .2, 0), UP.add(d.scale(.6)), 1.0, 18, 3.2, t, 20, .10, .9, seed);
        if (t < FINISH) {
            p.ink(Ramp.WIND, 1, ease(span(t, 12, FINISH))).seed(seed);
            p.floor(Cell.CRACK_1, 0, to, 2.4, 1);
        }
    }

    /** Green fire that stays on the path of the third skill. */
    public static void fire(Pen p, Iterable<Vec3> spots, double t, long seed) {
        int i = 0;
        for (Vec3 at : spots) {
            i++;
            double own = t - (i % 4) * 1.2, live = Math.min(span(own, 0, 4), 1 - span(own, 32, 41));
            if (live <= 0) continue;
            double h = (1.05 + .55 * chance(seed, i)) * (.3 + .7 * live);
            p.ink(i % 3 == 0 ? Ramp.LIME : Ramp.WIND, 1, .35 * (1 - live)).seed(i);
            p.standing(Sink.LIGHT, i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1, p.loop(Cell.FLAME_0, .55, i * 3), at.add(0, -.04, 0), h * .92, h);
            if (i % 2 == 0) {
                double c = (own * .045 + chance(seed, i + 50)) % 1;
                p.board(Cell.TWINKLE, frame(Cell.TWINKLE, c), at.add((chance(seed, i + 70) - .5) * .8, .3 + c * 1.7, (chance(seed, i + 90) - .5) * .8), .10 * live, 0);
            }
            if (i % 4 == 0) {
                double c = (own * .03 + chance(seed, i + 20)) % 1;
                p.ink(Ramp.SOOT, .55 * live);
                p.board(Sink.SMOKE, Cell.PUFF_2, frame(Cell.PUFF_2, c), at.add(0, .8 + c * 1.5, 0), .30 + .25 * c, 0);
            }
        }
    }

    /** Skill 4: the heron takes off. */
    public static void leap(Pen p, Vec3 at, double light, double t, long seed) {
        double k = t / 10;
        if (k < 1) {
            p.ink(Ramp.DRAGON, 1, ease(k) * .97).seed(seed);
            p.ring(at.add(0, .1 + .9 * out(k), 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .4 + 1.0 * out(k), .24 * (1 - k) + .02, .3);
            p.ink(Ramp.AIR, 1, ease(k) * .97).seed(seed + 1);
            p.ring(at.add(0, .1 + 1.9 * out(k), 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .3 + .6 * out(k), .16 * (1 - k) + .02, .3);
            for (int i = 0; i < 9; i++) {
                Vec3 o = at.add(polar(i * Math.TAU / 9, .45 + .2 * chance(seed, i), .1));
                p.ink(i % 2 == 0 ? Ramp.DRAGON : Ramp.AIR, 1, ease(k));
                p.streak(o.add(0, 1.4 * out(k), 0), o.add(0, 1.0 + 2.6 * out(k), 0), .035 * (1 - k) + .008);
            }
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, 1.35, 11, .40, t / 16, seed);
        p.ink(Ramp.DUSTY, 1, t / 10).place(light).seed(seed);
        if (t < 10) p.front(at, 1.9);
        p.ink(Ramp.DRAGON).place(Math.max(light, .75));
        for (int i = 0; i < 10; i++) {
            double own = t / (12 + 6 * chance(seed, i));
            if (own < 1) p.board(Cell.FEATHER, (int) (t * .5) + i & 7, at.add(polar(i * 2.4, .4 + .9 * out(own), .4 + 2.3 * out(own) - 1.2 * own * own)), .13, 0);
        }
    }

    /** Where the leap will land. */
    public static void landingMark(Pen p, Vec3 at) {
        p.ink(Ramp.DRAGON).seed(3);
        p.floor(Cell.SEAL_BLADES, 0, at, 1.05 + .06 * Math.sin(p.now * .3), p.now * .08);
        p.shaft(at, at.add(0, 1.5, 0), .06);
    }

    /** Skill 5, one stretch of the run: wind torn in strips and sparks of storm. */
    public static void step(Pen p, Vec3 from, Vec3 to, double light, double t, long seed) {
        Vec3 d = to.subtract(from);
        double l = d.length();
        if (l < .02) return;
        d = d.normalize();
        Vec3 x = side(d);
        double burn = Math.pow(t / STEP, 1.5);
        if (burn < 1) {
            // Two strands wind around the path. The angle comes from the place, so one stretch continues the other.
            double turnA = from.dot(d) * 1.25, turnB = turnA + l * 1.25;
            int n = Math.max(6, (int) (l * 7));
            for (int i = 0; i < 2; i++) {
                p.ink(i == 0 ? Ramp.STORM : Ramp.WIND).seed(seed + i * 5);
                Rib[] ribs = new Rib[n + 1];
                for (int k = 0; k <= n; k++) {
                    double u = (double) k / n, w = turnA + (turnB - turnA) * u + i * Math.PI, r = .62 + .10 * burn;
                    Vec3 o = from.lerp(to, u).add(0, 1.0, 0), s = x.scale(Math.cos(w)).add(0, Math.sin(w) * 1.15, 0);
                    ribs[k] = new Rib(o.add(s.scale(r - .26 * (1 - .5 * burn))), o.add(s.scale(r)), 1, burn * 1.02 + .05);
                }
                p.wake(ribs);
            }
            for (int i = 0; i < 3; i++) {
                double h = .35 + .6 * i, s = .30 * Math.sin(i * 2.1 + 1);
                Vec3 a = from.add(x.scale(s)).add(0, h, 0), b = to.add(x.scale(s)).add(0, h, 0);
                p.ink(i == 1 ? Ramp.LIME : Ramp.AIR, .9, burn);
                p.streak(a, b, .020 * (1 - burn) + .006);
            }
        }
        if (t < 7) {
            p.ink(Ramp.STORM, 1, span(t, 3, 7));
            Vec3 a = from.add(x.scale(.8 * (chance(seed, 1) - .5))).add(0, .25 + 1.4 * chance(seed, 2), 0);
            p.bolt(a, to.add(x.scale(.8 * (chance(seed, 3) - .5))).add(0, .25 + 1.4 * chance(seed, 4), 0), .05, seed, .45, 1);
        }
        if (seed % 3 == 0 && t < 8) {
            p.ink(Ramp.AIR, 1, ease(t / 8) * .97).seed(seed);
            p.ring(to.add(0, .95, 0), x, UP, .45 + .6 * out(t / 8), .11 * (1 - t / 8) + .02, .12);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(from, .5, 3, .26, t / 12, seed);
    }

    /** Pull of the awakened third skill: air drawn towards the fighter. */
    public static void pull(Pen p, Vec3 feet, Vec3 heading, double t) {
        Vec3 d = flat(heading), x = side(d);
        for (int i = 0; i < 26; i++) {
            double c = (t * .075 + chance(5, i)) % 1, far = 9 * (1 - c), s = (chance(6, i) - .5) * 5.5 * (1 - c);
            Vec3 head = feet.add(d.scale(far + .8)).add(x.scale(s)).add(0, .3 + 1.6 * chance(7, i) * (.4 + .6 * (1 - c)), 0);
            Vec3 tail = head.add(d.scale(1.2)).add(x.scale(s * .16));
            p.ink(i % 3 == 0 ? Ramp.LIME : i % 3 == 1 ? Ramp.STORM : Ramp.AIR, 1, .15 + .85 * Math.abs(c * 2 - 1));
            p.streak(tail, head, .035);
        }
    }

    /** Lightning of the awakened third skill. */
    public static void strike(Pen p, Vec3 from, Vec3 to, double t, long seed) {
        if (t < 6) {
            p.ink(Ramp.STORM, 1, span(t, 3, 6));
            p.bolt(from, to, .13, seed, .9, 2);
            p.ink(Ramp.LIME, .9, span(t, 2, 6));
            p.bolt(from, to, .06, seed + 5, 1.2, 1);
        }
        if (t < 8) {
            p.ink(Ramp.STORM).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 8), to, 1.1, 1);
        }
        p.ink(Ramp.STORM);
        p.sparks(to, UP, 1.5, 16, 2.6, t, 11, .028, seed);
    }

    /** Thunder cloud over a marked target. */
    public static void cloud(Pen p, Vec3 at, double t, double life) {
        double show = Math.min(span(t, 0, 4), 1 - span(t, life - 5, life));
        if (show <= 0) return;
        for (int i = 0; i < 9; i++) {
            Vec3 o = at.add(polar(i * 2.4 + t * .02, .75 * Math.sqrt(i / 9.0) * 1.5, .16 * Math.sin(i * 3 + t * .1)));
            p.ink(i % 3 == 0 ? Ramp.STORM : Ramp.SOOT, 1, (1 - show) * .9).place(.75).seed(i);
            p.board(Sink.SMOKE, i % 2 == 0 ? Cell.PUFF_1 : Cell.PUFF_3, 3 + (int) (t * .1 + i) % 2, o, .52 + .15 * chance(4, i), 0);
        }
        if ((int) (t * .5) % 3 == 0) {
            p.ink(Ramp.STORM, show);
            p.bolt(at.add(-.7, 0, .1), at.add(.7, -.1, -.1), .04, (long) t, .5, 1);
        }
    }

    /** The blow of the third skill as the fighter sees it: three cuts that cross the whole view. */
    public static void finishInside(Pen p, double t) {
        double k = t / 16;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            double w = new double[]{-.50, .50, -.03}[i], head = out((t - i * .7) / 3.0), tail = .30 * ease(span(t, 7, 16));
            if (t < i * .7) continue;
            Vec3 s = turn(p.right, p.up, w), n = turn(p.right, p.up, w + Math.PI / 2);
            Vec3 o = p.eye.add(p.look.scale(1.25)).add(p.up.scale(-.03 + .02 * i));
            p.ink(i == 2 ? Ramp.LIME : Ramp.WIND, 1, ease(span(t, 4, 16)) * 1.05).seed(i * 31 + 5);
            int m = 34;
            Rib[] ribs = new Rib[m + 1];
            for (int q = 0; q <= m; q++) {
                double u = tail + (head - tail) * q / m, c = Math.sin(Math.PI * Math.clamp(u, .01, .99));
                Vec3 at = o.add(s.scale((u - .5) * 3.5)).add(n.scale(.34 * (c - .75) + .012 * t * (i - 1)));
                // Points at both ends, and the wake is wider than its white edge.
                double wide = .17 * Math.pow(c, 1.25) * (1 - .45 * k);
                ribs[q] = new Rib(at.subtract(n.scale(wide)), at.add(n.scale(wide * .3)), 1, .30 * (1 - (double) q / m));
            }
            p.wake(ribs);
        }
        p.ink(Ramp.WIND);
        for (int i = 0; i < 22; i++) {
            double own = t / (7 + 8 * chance(3, i)), a = i * 2.4, r = .25 + 1.5 * out(own) * (.4 + .6 * chance(4, i));
            if (own >= 1) continue;
            Vec3 d = turn(p.right, p.up, a), at = p.eye.add(p.look.scale(1.25)).add(d.scale(r));
            p.ink(i % 3 == 0 ? Ramp.LIME : Ramp.WIND, 1, own * .8);
            p.streak(at.subtract(d.scale(.16 * (1 - own))), at, .010);
        }
    }

    /** The dragon leaves the swords. */
    public static void roar(Pen p, Vec3 at, Vec3 heading, double t, long seed) {
        Vec3 d = heading.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 4; i++) {
            double own = (t - i * 1.6) / 9;
            if (own <= 0 || own >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.STORM : Ramp.WIND, 1, ease(own) * .97).seed(seed + i);
            p.ring(at.add(d.scale(1.2 + i * .7 + out(own))), x, y, .4 + (1.9 - .25 * i) * out(own), .24 * (1 - own) + .02, .3 * (1 - own));
        }
        p.ink(Ramp.WIND);
        p.sparks(at.add(d.scale(1)), d, .7, 30, 4.6, t, 14, .03, seed);
        if (t < 8) {
            p.ink(Ramp.STORM, 1, span(t, 3, 8));
            for (int i = 0; i < 3; i++) p.bolt(at.add(d.scale(.8)), at.add(d.scale(2.6)).add(turn(x, y, seed + i * 2.1).scale(1.4)), .05, seed + i, .7, 1);
        }
    }

    /** The jaws close: a white flash, walls of air, broken floor and what is left of the storm. */
    public static void bite(Pen p, Vec3 at, Vec3 heading, double light, double t, long seed) {
        burst(p, at, heading, light, t, seed);
        Vec3 d = heading.lengthSqr() < .01 ? new Vec3(0, 0, 1) : heading.normalize(), x = side(d);
        for (int i = 0; i < 2; i++) {
            Vec3 lean = turn(x, UP, i == 0 ? .8 : -.8);
            p.ink(i == 0 ? Ramp.STORM : Ramp.LIME).seed(seed + 40 + i);
            p.slash(at.subtract(d.scale(1.2)), lean, d, 2.9, 2.6, -.2, Math.PI + .2, .45, (t - i) / 13, 0);
        }
        if (t < 11) {
            p.ink(Ramp.STORM, 1, span(t, 5, 11));
            for (int i = 0; i < 6; i++) {
                double a = i * Math.TAU / 6 + chance(seed, i);
                p.bolt(at, at.add(polar(a, 2.2 + chance(seed, i + 9), -.6 + 2.2 * chance(seed, i + 19))), .075, seed + i, .8, 2);
            }
        }
        p.ink(Ramp.SOOT, .9).place(light);
        p.smoke(at, 1.6, 1.8, 14, .85, (t - 2) / 22, seed + 3);
    }

    /** End of a flying wave. */
    public static void burst(Pen p, Vec3 at, Vec3 heading, double light, double t, long seed) {
        Vec3 d = heading.lengthSqr() < .01 ? new Vec3(0, 0, 1) : heading.normalize(), x = side(d), y = x.cross(d);
        if (t < 9) {
            p.ink(Ramp.WIND).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), at, 1.7, chance(seed, 1) * 3);
        }
        for (int i = 0; i < 3; i++) {
            double own = (t - i * 1.2) / 11;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 1 ? Ramp.AIR : Ramp.WIND, 1, ease(own) * .97).seed(seed + i * 3);
            p.ring(at.subtract(d.scale(.2)), x, y, .4 + (2.7 - .5 * i) * out(own), .26 * (1 - own) + .02, -.25 * (1 - own));
        }
        p.ink(Ramp.LIME);
        p.sparks(at, d.scale(-1).add(0, .5, 0), 1.4, 28, 3.8, t, 15, .032, seed);
        p.ink(Ramp.DUSTY).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, at, UP.subtract(d.scale(.8)), 1.0, 14, 2.6, t, 19, .09, .9, seed);
        p.dust(at.add(0, -.6, 0), 1.5, 9, .48, (t - 1) / 18, seed);
    }

    /** A small discharge where the dragon goes through someone. */
    public static void spark(Pen p, Vec3 at, double t, long seed) {
        p.ink(Ramp.STORM, 1, span(t, 3, 8));
        for (int i = 0; i < 3; i++) p.bolt(at, at.add(polar(seed + i * 2.2, .9, -.5 + chance(seed, i))), .04, seed + i, .8, 1);
        p.sparks(at, UP, 1.6, 12, 2.0, t, 8, .024, seed);
    }

    /** Wind, embers and lightning around the body of the dragon, along points from the head to the tail. */
    public static void dragonWind(Pen p, java.util.List<Vec3> body, double fade) {
        int n = body.size();
        if (n < 3) return;
        for (int s = 0; s < 3; s++) {
            Rib[] ribs = new Rib[n];
            for (int i = 0; i < n; i++) {
                double u = i / (n - 1.0), a = p.now * .42 - i * .62 + s * Math.TAU / 3;
                Vec3 d = body.get(Math.max(0, i - 1)).subtract(body.get(Math.min(n - 1, i + 1))).normalize(), x = side(d), y = x.cross(d);
                Vec3 r = turn(x, y, a);
                double far = .62 + .30 * Math.sin(Math.PI * u), wide = .42 * Math.pow(Math.sin(Math.PI * Math.clamp(u, .04, .96)), .6);
                Vec3 o = body.get(i).add(0, .12, 0).add(r.scale(far));
                ribs[n - 1 - i] = new Rib(o.subtract(r.scale(wide * .4)).subtract(d.scale(wide * .5)), o.add(r.scale(wide)), 1, .75 * u * u + fade);
            }
            p.ink(s == 0 ? Ramp.LIME : s == 1 ? Ramp.WIND : Ramp.STORM).seed(s * 17 + 2);
            p.wake(ribs);
        }
        Vec3 head = body.get(0), d = head.subtract(body.get(2)).normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 2; i++) {
            double c = (p.now * .16 + i * .5) % 1;
            p.ink(Ramp.AIR, .9, ease(c) + fade).seed(i + 3);
            p.ring(head.add(d.scale(.5 - 1.6 * c)), x, y, .35 + 1.05 * out(c), .16 * (1 - c) + .02, .8);
        }
        for (int i = 0; i < n; i += 2) {
            double c = (p.now * .11 + chance(8, i)) % 1;
            Vec3 at = body.get(i).add(turn(x, y, i * 2.3 + p.now * .1).scale(.7 + .6 * c)).add(0, .5 * c, 0);
            p.ink(i % 4 == 0 ? Ramp.LIME : Ramp.WIND, 1, c * .7 + fade);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, c), at, .13, 0);
            if (chance((long) (p.now * .5), i) > .62 && i + 3 < n) {
                p.ink(Ramp.STORM, 1, fade);
                p.bolt(body.get(i).add(x.scale(.5)), body.get(i + 3).add(y.scale(.7)), .04, i + (long) p.now, .7, 1);
            }
        }
    }
}
