package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Leaves, gold and six elements. Times are in ticks. */
public final class HighwoodFx {
    public static final int FIRE = 1, ICE = 2, WIND = 4, LIGHTNING = 8, BLAST = 16, WEB = 32;
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private HighwoodFx() {}

    public static Ramp ramp(int mask) {
        if ((mask & FIRE) != 0) return Ramp.FIRE;
        if ((mask & ICE) != 0) return Ramp.ICE;
        if ((mask & WIND) != 0) return Ramp.BREEZE;
        if ((mask & LIGHTNING) != 0) return Ramp.THUNDER;
        if ((mask & BLAST) != 0) return Ramp.BLAST;
        if ((mask & WEB) != 0) return Ramp.WEB;
        return Ramp.GOLD;
    }

    /** Arrow that lands. Every element in the mask adds its own scene. */
    public static void impact(Pen p, Vec3 o, int mask, double scale, double light, double t, double life, long seed) {
        double k = t / life;
        if (k < 0 || k >= 1) return;
        Ramp main = ramp(mask);
        if (t < 8) {
            p.ink(main).seed(seed);
            p.board(scale > 1.3 ? Cell.BURST_BIG : Cell.BURST_0, frame(Cell.BURST_0, t / 8), o.add(0, .25, 0), .75 * scale, seed);
            p.ink(main, 1, ease(t / 8) * .97).seed(seed);
            p.ring(o.add(0, .12, 0), X, Z, .25 + 1.25 * scale * out(t / 8), .22 * scale * (1 - t / 8) + .02, .15);
        }
        p.ink(Ramp.GOLD);
        p.sparks(o.add(0, .1, 0), UP, 1.4, 8, 1.7 * scale, t, 10, .022, seed);
        if (mask == 0) {
            leaves(p, o, .8 * scale, 6, light, t, 16, seed);
            p.ink(Ramp.DUSTY).place(light);
            p.dust(o, .5 * scale, 4, .24, t / 13, seed);
        }
        if ((mask & FIRE) != 0) fire(p, o, scale, light, t, life, seed);
        if ((mask & ICE) != 0) ice(p, o, scale, light, t, life, seed);
        if ((mask & WIND) != 0) wind(p, o, scale, light, t, life, seed);
        if ((mask & LIGHTNING) != 0) thunder(p, o, scale, t, seed);
        if ((mask & BLAST) != 0) blast(p, o, scale, light, t, life, seed);
        if ((mask & WEB) != 0) web(p, o, scale, t, life, seed);
    }

    static void leaves(Pen p, Vec3 o, double r, int n, double light, double t, double life, long seed) {
        p.ink(Ramp.LEAFY).place(Math.max(light, .5));
        CombatFx.bits(p, Sink.SMOKE, Cell.LEAF, o.add(0, .1, 0), UP, 1.2, n, 1.6 * r + .5, t, life, .11, .45, seed);
    }

    static void fire(Pen p, Vec3 o, double s, double light, double t, double life, long seed) {
        double live = Math.min(span(t, 0, 3), 1 - span(t, life * .62, life));
        for (int i = 0; i < 8; i++) {
            double a = i * 2.4 + seed, r = s * (i == 0 ? 0 : .25 + .55 * chance(seed, i)), h = s * (i == 0 ? 1.9 : .8 + .8 * chance(seed, i + 9)) * (.3 + .7 * live);
            p.ink(Ramp.FIRE, 1, .55 * (1 - live)).seed(i);
            p.standing(Sink.LIGHT, i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1, p.loop(Cell.FLAME_0, .6, i * 3), o.add(polar(a, r, -.03)), h * .85, h);
        }
        p.ink(Ramp.FIRE);
        for (int i = 0; i < 9; i++) {
            double c = (t * .05 + chance(seed, i)) % 1;
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, c), o.add(polar(i * 2.4 + c * 2, s * (.3 + .5 * c), c * 2.6 * s)), .08 * live, 0);
        }
        p.ink(Ramp.SOOT, .85).place(light);
        p.smoke(o.add(0, 1.1 * s, 0), .5 * s, 1.7 * s, 6, .42 * s, t / life, seed);
        p.ink(Ramp.FIRE, 1, k(t, life)).seed(seed);
        p.floor(Cell.CRACK_0, 0, o, 1.2 * s, seed % 6);
    }

    private static double k(double t, double life) {
        return ease(span(t, life * .5, life));
    }

    static void ice(Pen p, Vec3 o, double s, double light, double t, double life, long seed) {
        double up = out(t / 4), fade = k(t, life);
        for (int i = 0; i < 7; i++) {
            double a = i * Math.TAU / 6 + chance(seed, i) * .6, h = s * (i == 0 ? 2.1 : .75 + .75 * chance(seed, i + 9)) * up;
            Vec3 lean = i == 0 ? UP : polar(a, .55, 1), at = i == 0 ? o : o.add(polar(a, .42 * s, -.05));
            p.ink(Ramp.ICE, 1, fade).seed(seed + i);
            if (h > .05) p.crystal(at, lean, h, s * (i == 0 ? .34 : .20));
        }
        p.ink(Ramp.ICE, 1, Math.min(1, t / 14)).seed(seed);
        p.front(o, 2.0 * s);
        for (int i = 0; i < 10; i++) {
            double own = t / (life * (.6 + .4 * chance(seed, i)));
            if (own >= 1) continue;
            p.ink(Ramp.ICE, 1, own * .8);
            p.board(i % 2 == 0 ? Cell.SNOW : Cell.SHARD, i & 1, o.add(polar(i * 2.4 + own, s * (.4 + 1.1 * out(own)), .3 + s * 1.4 * Math.sin(own * 2.6))), .11, own * 3 + i);
        }
        p.ink(Ramp.STEAM, .7).place(light);
        p.dust(o, 1.3 * s, 7, .36 * s, t / 18, seed);
    }

    static void wind(Pen p, Vec3 o, double s, double light, double t, double life, long seed) {
        double fade = t / life;
        for (int i = 0; i < 6; i++) {
            double h = s * (.10 + i * .36 * (.4 + .6 * out(t / 8))), r = s * (.35 + .16 * i + .5 * fade);
            p.ink(i % 2 == 0 ? Ramp.BREEZE : Ramp.LEAFY, 1, ease(fade) * 1.02 + (i % 2) * .1).seed(seed + i);
            SantoryuFx.arc(p, o.add(0, h, 0), r, t * (.75 - .05 * i) + i * 1.9, 3.4, .24 * s, .06);
        }
        leaves(p, o, 1.4 * s, 12, light, t, 22, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(o, 1.2 * s, 7, .32, t / 15, seed);
    }

    static void thunder(Pen p, Vec3 o, double s, double t, long seed) {
        if (t < 9) {
            p.ink(Ramp.THUNDER, 1, span(t, 4, 9));
            p.bolt(o.add(1.2, 10, -.8), o, .16, seed, 1.0, 2);
            p.ink(Ramp.WHITE, 1, span(t, 2, 8));
            p.bolt(o.add(1.2, 10, -.8), o, .07, seed, 1.0, 0);
            p.ink(Ramp.THUNDER, 1, span(t, 4, 9));
            for (int i = 0; i < 5; i++) p.bolt(o.add(0, .2, 0), o.add(polar(i * 1.26 + seed, 1.5 * s, .15 + .5 * chance(seed, i))), .05, seed + i, .5, 1);
        }
        p.ink(Ramp.THUNDER, 1, ease(span(t, 6, 18))).seed(seed);
        if (t < 18) p.floor(Cell.CRACK_1, 0, o, 1.3 * s, seed % 6);
        p.ink(Ramp.THUNDER);
        p.sparks(o.add(0, .2, 0), UP, 1.5, 14, 2.5 * s, t, 12, .026, seed);
    }

    static void blast(Pen p, Vec3 o, double s, double light, double t, double life, long seed) {
        if (t < 9) {
            p.ink(Ramp.BLAST).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), o.add(0, .6 * s, 0), 1.8 * s, 0);
            p.ink(Ramp.WHITE, 1, ease(t / 9) * .97).seed(seed);
            p.bubble(o.add(0, .4, 0), .3 + 2.0 * s * out(t / 8));
        }
        // Fire that turns to soot inside the same cloud.
        for (int i = 0; i < 13; i++) {
            double own = Math.clamp(t / (15 + 9 * chance(seed, i)), 0, 1);
            if (own >= 1) continue;
            double a = i * 2.4, r = s * (.25 + 1.0 * chance(seed, i + 9)) * out(own);
            Cell c = switch (i & 3) { case 0 -> Cell.PUFF_0; case 1 -> Cell.PUFF_1; case 2 -> Cell.PUFF_2; default -> Cell.PUFF_3; };
            if (own < .30) p.ink(Ramp.FIRE).shade(.25 - own);
            else p.ink(own < .5 ? Ramp.BLAST : Ramp.SOOT).place(own < .5 ? .98 : light);
            p.board(own < .30 ? Sink.LIGHT : Sink.SMOKE, c, frame(c, own), o.add(polar(a, r, s * (.25 + 1.3 * chance(seed, i + 20) * out(own)))), s * (.42 + .40 * out(own)), 0);
        }
        p.ink(Ramp.FIRE);
        p.sparks(o.add(0, .3, 0), UP, 1.9, 26, 3.8 * s, t, 16, .036, seed);
        p.ink(Ramp.BARK).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, o.add(0, .2, 0), UP, 1.1, 14, 3.0 * s, t, 21, .10, 1, seed);
        p.ink(Ramp.BLAST, 1, k(t, life)).seed(seed);
        p.floor(Cell.CRACK_1, 0, o, 1.9 * s, seed % 6);
    }

    static void web(Pen p, Vec3 o, double s, double t, double life, long seed) {
        double open = out(t / 6), fade = k(t, life);
        Vec3 c = o.add(0, .75 * s * open, 0);
        for (int i = 0; i < 9; i++) {
            Vec3 e = o.add(polar(i * Math.TAU / 9, 1.5 * s * open, .04));
            p.ink(Ramp.WEB, 1, fade).seed(i);
            p.streak(e, c, .022);
            Vec3 n = o.add(polar((i + 1) * Math.TAU / 9, 1.5 * s * open, .04));
            for (int j = 1; j < 4; j++) p.streak(e.lerp(c, j / 4.0), n.lerp(c, j / 4.0).add(0, -.06, 0), .013);
        }
        p.ink(Ramp.WEB);
        p.sparks(c, UP, 2.6, 10, 1.2 * s, t, 12, .016, seed);
    }

    /** Ice and fire meet. */
    public static void steam(Pen p, Vec3 o, double light, double t, double life, long seed) {
        p.ink(Ramp.STEAM).place(Math.max(light, .6));
        p.smoke(o.add(0, -.3, 0), .8, 1.6, 9, .52, t / life, seed);
        p.ink(Ramp.ICE, 1, ease(t / 10) * .97).seed(seed);
        if (t < 10) p.ring(o, X, Z, .3 + 1.6 * out(t / 10), .26 * (1 - t / 10) + .02, .3);
    }

    /** Gust that lifts and carries. */
    public static void gust(Pen p, Vec3 a, Vec3 b, int mask, double light, double t, double life, long seed) {
        double k = t / life;
        Vec3 d = b.subtract(a).normalize();
        for (int i = 0; i < 4; i++) {
            p.ink(i % 2 == 0 ? Ramp.BREEZE : Ramp.LEAFY, 1, ease(k) * 1.02).seed(seed + i);
            SantoryuFx.arc(p, a.add(0, .25 + i * .7 * (.3 + k), 0), .7 + (3.2 + .7 * i) * out(k), t * .42 + i * 2.33, 2.9, .55, .12);
        }
        leaves(p, a, 2.6, 18, light, t, 26, seed);
        p.ink(Ramp.DUSTY, 1, Math.min(1, t / 14)).place(light).seed(seed);
        p.front(a, 4.2);
        Vec3 head = a.lerp(b, ease(k)).add(0, .35 + k, 0);
        if ((mask & LIGHTNING) != 0) {
            p.ink(Ramp.THUNDER, 1, k);
            p.bolt(a, head, .08, seed, .8, 2);
        }
        if ((mask & FIRE) != 0) for (int i = 0; i < 5; i++) {
            p.ink(Ramp.FIRE, 1, k * .8);
            p.standing(Sink.LIGHT, Cell.FLAME_0, p.loop(Cell.FLAME_0, .6, i * 3), head.add(polar(i * 2.4, k + .3, i * .2 - .3)), .7, .9);
        }
        if ((mask & ICE) != 0) for (int i = 0; i < 8; i++) {
            p.ink(Ramp.ICE, 1, k);
            p.board(Cell.SNOW, i & 1, head.add(polar(i * 2.4 + t * .1, 1.4 * k + .2, i * .2 - .4)), .14, t * .1);
        }
    }

    public static void arc(Pen p, Vec3 a, Vec3 b, double t, double life, long seed) {
        p.ink(Ramp.THUNDER, 1, t / life);
        p.bolt(a, b, .085, seed, .7, 2);
        p.ink(Ramp.WHITE, 1, t / life);
        p.bolt(a, b, .035, seed, .7, 0);
    }

    /** Wake of a flying arrow. */
    public static void flight(Pen p, Vec3 a, Vec3 b, int mask, double size, double t, double life, long seed) {
        double k = t / life;
        Vec3 d = b.subtract(a);
        double l = d.length();
        if (l < .02) return;
        d = d.normalize();
        Vec3 x = side(d), y = x.cross(d);
        Ramp r = ramp(mask);
        p.ink(r, 1, ease(k)).seed(seed);
        p.shaft(a, b, .10 * size * (1 - .6 * k));
        p.ink(Ramp.WHITE, 1, k);
        p.streak(a.lerp(b, .3), b, .035 * size);
        // Feathers of air that spiral off the shaft.
        for (int i = 0; i < 2; i++) {
            Rib[] ribs = new Rib[9];
            for (int j = 0; j < 9; j++) {
                double u = j / 8.0, w = seed * 1.3 + i * Math.PI + u * l * 1.5;
                Vec3 o = a.lerp(b, u), s = turn(x, y, w);
                ribs[j] = new Rib(o.add(s.scale((.07 + .16 * k) * size)), o.add(s.scale((.19 + .30 * k) * size)), 1, .15 + k);
            }
            p.ink(mask == 0 ? Ramp.LEAFY : r).seed(seed + i);
            p.wake(ribs);
        }
        if ((mask & FIRE) != 0 && seed % 2 == 0) {
            p.ink(Ramp.FIRE, 1, k);
            p.board(Cell.FLAME_1, p.loop(Cell.FLAME_1, .6, (int) seed), a.lerp(b, .5), .20 * size, 0);
        }
        if ((mask & ICE) != 0) {
            p.ink(Ramp.ICE, 1, k);
            p.board(Cell.SNOW, (int) (seed & 1), a.lerp(b, .6).add(0, -.2 * k, 0), .10 * size, t * .2);
        }
        if ((mask & LIGHTNING) != 0) {
            p.ink(Ramp.THUNDER, 1, k);
            p.bolt(a, b, .035 * size, seed, .35, 1);
        }
    }

    /** One arrow of the rain. */
    public static void rain(Pen p, Vec3 a, Vec3 b, int mask, double t, double life, long seed) {
        double k = t / life;
        Vec3 d = b.subtract(a);
        p.ink(ramp(mask), .95, ease(k));
        p.streak(a.subtract(d.scale(.8)).lerp(b, k), b, .055);
        p.ink(Ramp.WHITE, .9, k);
        p.streak(a.lerp(b, Math.max(k, .5)), b, .018);
    }

    /** Skill 7 while the bow is drawn: leaves, rings and gold drawn into the tip. */
    public static void charge(Pen p, Vec3 o, Vec3 axis, double u, boolean inside, double light) {
        Vec3 d = axis.normalize(), x = side(d), y = x.cross(d), core = o.add(d.scale(inside ? .75 : .15));
        double now = p.now, shrink = 1 - u * .55;
        for (int i = 0; i < 3; i++) {
            double r = (.55 + .42 * i) * shrink * (inside ? .8 : 1) + .05 * Math.sin(now * .3 + i);
            p.ink(i == 1 ? Ramp.LEAFY : Ramp.GOLD, 1, 1 - u).seed(i + (long) (now * .05));
            p.ring(core.add(d.scale(.35 * i)), turn(x, y, now * .05 * (i % 2 == 0 ? 1 : -1)), turn(y, x.scale(-1), now * .05 * (i % 2 == 0 ? 1 : -1)), r, .07 + .06 * u);
        }
        for (int i = 0; i < 22; i++) {
            double c = (now * .035 + chance(3, i)) % 1, a = i * 2.4 + now * .05 + c * 1.6, r = (1 - c) * (inside ? 1.7 : 2.6) + .10;
            Vec3 at = core.add(turn(x, y, a).scale(r)).subtract(d.scale((1 - c) * .5));
            if (i % 3 == 0) {
                p.ink(Ramp.LEAFY).place(Math.max(light, .6));
                p.board(Cell.LEAF, (int) (now * .5 + i) & 7, at, .09 * u * Math.sin(Math.PI * c), 0);
            } else {
                p.ink(Ramp.GOLD, u, .9 * Math.abs(c * 2 - 1));
                p.streak(core.add(turn(x, y, a - .18).scale(r + .5 * (1 - c))), at, .022);
            }
        }
        if (!inside) {
            p.ink(Ramp.GOLD, u).seed(2);
            p.board(Cell.TWINKLE, 2 + (int) (now * .4) % 2, core, .22 + .5 * u, now * .03);
            p.ink(Ramp.GOLD, 1, 1 - u).seed(9);
            p.floor(Cell.SEAL_COMPASS, 0, o.add(0, -1.45, 0), 1.9 * out(u * 1.5), now * .025);
        }
    }

    /** The supreme arrow, one stretch of its path. */
    public static void supreme(Pen p, Vec3 a, Vec3 b, int step, double light, double t, double life, long seed) {
        Vec3 d = b.subtract(a);
        double l = d.length(), k = t / life, burn = ease(span(k, .18, 1));
        if (l < .02) return;
        d = d.normalize();
        Vec3 x = side(d), y = x.cross(d), mid = a.lerp(b, .5);
        p.ink(Ramp.LEAFY, 1, burn).seed(7);
        p.beam(a, b, 1.05 * (1 - .55 * k));
        p.ink(Ramp.GOLD, 1, burn * .95).seed(3);
        p.beam(a, b, .55 * (1 - .5 * k));
        for (int i = 0; i < 3; i++) {
            double turn = step * .62 + i * Math.TAU / 3 + t * .12;
            Rib[] ribs = new Rib[7];
            for (int j = 0; j < 7; j++) {
                double u = j / 6.0, w = turn + u * .62, r = .75 + 1.5 * out(k);
                Vec3 o = a.lerp(b, u), s = turn(x, y, w);
                ribs[j] = new Rib(o.add(s.scale(r - .28)), o.add(s.scale(r + .22)), 1, burn);
            }
            p.ink(i == 0 ? Ramp.GOLD : Ramp.LEAFY).seed(i * 3);
            p.wake(ribs);
        }
        if (step % 4 == 0) {
            p.ink(step % 8 == 0 ? Ramp.GOLD : Ramp.BREEZE, 1, ease(k) * .98).seed(seed);
            p.ring(mid, x, y, .6 + 3.0 * out(k), .55 * (1 - k) + .03, -.6 * (1 - k));
        }
        leaves(p, mid, 1.3, 3, light, t, 24, seed);
        if (step == 0) {
            p.ink(Ramp.GOLD).seed(seed);
            if (t < 10) p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 10), a.add(d.scale(1.2)), 2.3, 0);
            p.ink(Ramp.DUSTY).place(light);
            p.dust(a.add(0, -1.4, 0), 2.2, 14, .55, t / 19, seed);
        }
    }

    /** Explosion on the trail of the supreme arrow. */
    public static void aftershock(Pen p, Vec3 o, double radius, int seed, double light, double t, double life) {
        double s = radius * (seed % 3 == 0 ? .42 : .30);
        if (t < 9) {
            p.ink(Ramp.GOLD).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), o, 1.25 * s, seed);
            p.ink(Ramp.GOLD, 1, ease(t / 9) * .97).seed(seed);
            p.bubble(o, .3 + 1.5 * s * out(t / 9));
        }
        for (int i = 0; i < 8; i++) {
            double own = Math.clamp(t / (13 + 9 * chance(seed, i)), 0, 1);
            if (own >= 1) continue;
            Cell c = switch (i & 3) { case 0 -> Cell.PUFF_0; case 1 -> Cell.PUFF_1; case 2 -> Cell.PUFF_2; default -> Cell.PUFF_3; };
            if (own < .25) p.ink(Ramp.GOLD);
            else p.ink(i % 2 == 0 ? Ramp.DUSTY : Ramp.MOSS).place(light);
            p.board(own < .25 ? Sink.LIGHT : Sink.SMOKE, c, frame(c, own), o.add(polar(i * 2.4 + seed, s * (.4 + .9 * out(own)), s * (chance(seed, i + 9) - .35) + own)), s * (.42 + .32 * out(own)), 0);
        }
        p.ink(Ramp.GOLD);
        p.sparks(o, UP, 2.7, 14, 2.6 * s, t, 14, .034, seed);
        leaves(p, o, s, 7, light, t, 22, seed);
    }

    /** Ice that falls before the storm of crystals. */
    public static void icefall(Pen p, Vec3 a, Vec3 b, double t, double life) {
        double k = t / life;
        Vec3 at = a.lerp(b, ease(span(k, .3, .83)));
        p.ink(Ramp.ICE, 1, ease(span(k, .78, 1))).seed(4);
        p.crystal(at.add(0, 3.0, 0), new Vec3(0, -1, 0), 3.0, .75);
        p.crystal(at.add(.6, 2.7, .1), new Vec3(.2, -1, 0), 1.7, .36);
        p.crystal(at.add(-.55, 2.8, -.2), new Vec3(-.2, -1, .1), 1.9, .36);
        p.ink(Ramp.ICE, 1, 1 - Math.min(1, k * 2)).seed(4);
        p.floor(Cell.SEAL_COMPASS, 0, b, 1.5, t * .05);
        p.ink(Ramp.ICE, .8, .4);
        for (int i = 0; i < 6; i++) p.streak(at.add(polar(i * 1.05, .7, 5)), at.add(polar(i * 1.05, .6, 3.2)), .04);
    }

    /** The bow awakens: circle of leaves at the feet. */
    public static void bloom(Pen p, Vec3 feet, double t, double strength, double light) {
        p.ink(Ramp.LEAFY, 1, 1 - strength).seed(2);
        p.floor(Cell.SEAL_COMPASS, 0, feet, 2.3, t * .03);
        for (int i = 0; i < 3; i++) {
            p.ink(i == 1 ? Ramp.GOLD : Ramp.LEAFY, 1, 1 - strength * .8).seed(i);
            SantoryuFx.arc(p, feet.add(0, .2 + i * .35, 0), 1.3 + .22 * i, t * .16 + i * 2.1, 3.2, .26, .08);
        }
        p.ink(Ramp.LEAFY).place(Math.max(light, .6));
        for (int i = 0; i < 16; i++) {
            double c = (t * .022 + i / 16.0) % 1;
            p.board(Sink.SMOKE, Cell.LEAF, (int) (t * .4 + i) & 7, feet.add(polar(i * 2.4 + t * .08, 1.5 - .5 * c, c * 3)), .11 * strength * Math.sin(Math.PI * c), 0);
        }
    }

    /** Skill 6. The eye of the forest opens over the archer and stays open while it watches. */
    public static void watch(Pen p, Vec3 feet, double t, double left, boolean inside, double light) {
        double open = out(t / 7), close = ease(left / 14), calm = ease((t - 16) / 14);
        p.ink(Ramp.GOLD, 1 - .45 * calm, 1 - close * open).seed(6);
        p.floor(Cell.SEAL_COMPASS, 0, feet, 1.75 * open, t * .025);
        p.ink(Ramp.LEAFY, 1 - .5 * calm, 1 - close * open + .1).seed(8);
        p.floor(Cell.SEAL_COMPASS, 0, feet.add(0, .01, 0), 1.05 * open, -t * .045);
        if (t < 20) {
            Vec3 eye = inside ? p.eye.add(p.look.scale(2.8)).add(p.up.scale(1.05)) : feet.add(0, 2.95, 0);
            double size = (inside ? .46 : .95) * out(t / 5) * (1 + .10 * Math.sin(t * .8));
            p.ink(Ramp.GOLD, 1, ease((t - 11) / 9)).seed(3);
            p.plane(Sink.LIGHT, Cell.SEAL_EYE, 0, eye, p.right.scale(size), p.up.scale(size * Math.min(1, .15 + t / 5)));
            p.ink(Ramp.LEAFY, 1, ease((t - 3) / 12)).seed(5);
            p.ring(eye, p.right, p.up, size * (.9 + 1.4 * out(t / 13)), .13 * (1 - t / 20));
            p.ink(Ramp.SPARK);
            p.sparks(eye, inside ? p.look : UP, 3, 18, inside ? 1.1 : 1.9, t, 15, .016, 41);
        }
        p.ink(Ramp.LEAFY).place(Math.max(light, .6));
        if (!inside || t < 24) for (int i = 0; i < 7; i++) {
            double c = (t * .024 + i / 7.0) % 1;
            p.board(Sink.SMOKE, Cell.LEAF, (int) (t * .4 + i) & 7, feet.add(polar(i * 2.4 + t * .07, 1.35 - .35 * c, c * 2.5)), .10 * close * open * Math.sin(Math.PI * c), 0);
        }
        if (!inside) {
            Vec3 eye = feet.add(0, 2.42 + .05 * Math.sin(t * .12), 0);
            p.ink(Ramp.GOLD, .9 * calm * close).seed(9);
            p.board(Cell.SEAL_EYE, 0, eye, .26, 0);
        }
    }
}
