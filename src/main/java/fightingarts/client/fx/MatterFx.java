package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Pearl, ink and holy light. Times are in ticks. */
public final class MatterFx {
    private MatterFx() {}

    /** A cut of matter that flies: pearl with an ink rim and a second skin of light. */
    public static void blade(Pen p, Vec3 at, Vec3 ahead, Vec3 across, double half, double deep, double fade, long seed) {
        Vec3 d = ahead.normalize(), x = across.normalize(), n = d.cross(x);
        p.ink(Ramp.INK, 1, fade).seed(seed + 4);
        SantoryuFx.crescent(p, at.subtract(d.scale(.16)).add(n.scale(-.05)), d, x, half * 1.04, half * .30, deep * 1.25);
        p.ink(Ramp.PEARL, 1, fade).seed(seed);
        SantoryuFx.leaf(p, at, d, x, half, half * .30, deep * 1.3, .10 + .13 * half, fade);
        p.ink(Ramp.HOLY, 1, fade * 1.1).seed(seed + 2);
        SantoryuFx.crescent(p, at.add(d.scale(.05)), d, x, half * .9, half * .28, deep * .34);
        p.ink(Ramp.PEARL, 1, fade);
        for (int i = 0; i < 7; i++) {
            Vec3 o = at.add(x.scale((chance(seed, i) * 2 - 1) * half * .85)).subtract(d.scale(.4 + .5 * chance(seed, i + 7)));
            p.streak(o.subtract(d.scale(.9 + chance(seed, i + 14))), o, .028);
        }
    }

    /** Two cuts closing into a cross, with feathers shaken loose. */
    public static void cross(Pen p, Vec3 at, Vec3 front, double size, double t, double life, long seed) {
        Vec3 d = flat(front), x = side(d);
        double k = t / Math.min(life, 13);
        Vec3 o = at.add(d.scale(.5 * out(t / 4)));
        for (int i = 0; i < 2; i++) {
            Vec3 s = x.scale(i == 0 ? 1 : -1).add(UP).normalize();
            p.ink(Ramp.INK).seed(seed + i);
            p.slash(o.subtract(d.scale(size * .32)), s, d, size * .72, size * .5, -.25, Math.PI + .25, .46, k - i * .07 - .02, 0);
            p.ink(Ramp.PEARL).seed(seed + 3 + i);
            p.slash(o.subtract(d.scale(size * .3)), s, d, size * .74, size * .52, -.25, Math.PI + .25, .34, k - i * .07, 0);
            p.ink(Ramp.WHITE).seed(seed + 6 + i);
            p.slash(o.subtract(d.scale(size * .29)), s, d, size * .75, size * .53, -.2, Math.PI + .2, .07, (k - i * .07) * 1.12, 0);
        }
        if (t < 9) {
            p.ink(Ramp.HOLY).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), o, size * .42, 0);
        }
        feathers(p, o, size * .5, 12, t, 24, seed);
        p.ink(Ramp.HOLY);
        p.sparks(o, d, 1.3, 20, 3, t, 13, .026, seed);
    }

    public static void feathers(Pen p, Vec3 at, double r, int count, double t, double life, long seed) {
        for (int i = 0; i < count; i++) {
            double own = t / (life * (.65 + .35 * chance(seed, i)));
            if (own >= 1) continue;
            double a = i * 2.4 + own * 1.8;
            p.ink(i % 4 == 0 ? Ramp.HOLY : Ramp.PEARL, 1, span(own, .7, 1));
            p.board(Cell.FEATHER, (int) (t * .35 + i) & 7, at.add(polar(a, r * (.25 + out(own) * (.4 + .6 * chance(seed, i + 30))), .5 * Math.sin(own * 3) + .7 * out(own * 2) - 1.5 * own * own)), .16 + .08 * chance(seed, i + 60), Math.sin(t * .2 + i) * .7);
        }
    }

    /** Lightning of matter between two points, with the light it throws on the floor. */
    public static void lightning(Pen p, Vec3 from, Vec3 to, double width, int forks, double t, double life, long seed) {
        double burn = span(t, life * .35, life);
        double half = Math.clamp(width * .16, .018, .22);
        p.ink(Ramp.VOLT, 1, burn);
        p.bolt(from, to, half * 1.35, seed, .85, forks);
        p.ink(Ramp.HOLY, 1, burn * 1.15);
        p.bolt(from, to, half * .7, seed, .85, 0);
    }

    /** Where a bolt meets the ground. */
    public static void impact(Pen p, Vec3 at, double size, double light, double t, long seed) {
        if (t < 9) {
            p.ink(Ramp.VOLT).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), at.add(0, .45, 0), .7 + .55 * size, seed);
            p.ink(Ramp.HOLY, 1, ease(t / 9) * .97).seed(seed);
            p.ring(at.add(0, .1, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .3 + (1.1 + size) * out(t / 9), .24 * (1 - t / 9) + .02, .15);
        }
        p.ink(Ramp.VOLT, 1, ease(span(t, 5, 16))).seed(seed);
        if (t < 16) p.floor(seed % 2 == 0 ? Cell.CRACK_0 : Cell.CRACK_1, 0, at, .9 + .6 * size, seed % 6);
        p.ink(Ramp.HOLY);
        p.sparks(at.add(0, .2, 0), UP, 1.4, 9 + (int) (6 * size), 2.2, t, 12, .024, seed);
        p.ink(Ramp.SMOKE).place(light);
        p.smoke(at, .5 + .3 * size, .9, 4, .30, t / 17, seed);
    }

    /** Spark where a blade touches something. */
    public static void spark(Pen p, Vec3 at, double size, double t, double life, long seed) {
        double k = t / Math.max(6, life);
        if (k >= 1) return;
        p.ink(Ramp.HOLY).seed(seed);
        p.board(size > 1.2 ? Cell.BURST_BIG : Cell.BURST_1, frame(Cell.BURST_1, k), at, .45 * size + .25, seed);
        p.ink(Ramp.PEARL);
        p.sparks(at, UP, 2.4, 10, 1.4 * size, t, Math.max(6, life), .022, seed);
        p.ink(Ramp.VOLT, 1, k);
        for (int i = 0; i < 3; i++) p.bolt(at, at.add(turn(p.right, p.up, i * 2.1 + seed).scale(size * .8)), .03, seed + i, .4, 0);
    }

    /** White fire. */
    public static void fire(Pen p, Vec3 at, double size, double t, double life, long seed) {
        double live = Math.min(span(t, 0, 3), 1 - span(t, life * .6, life));
        for (int i = 0; i < 6; i++) {
            Vec3 o = at.add(polar(i * 2.4 + seed, .18 + .22 * (i % 3), 0));
            double h = size * (.55 + .5 * chance(seed, i)) * (.35 + .65 * live);
            p.ink(i % 3 == 0 ? Ramp.VOLT : Ramp.HOLY, 1, .6 * (1 - live)).seed(seed + i);
            p.standing(Sink.LIGHT, i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1, p.loop(Cell.FLAME_0, .6, i * 3), o, h * .85, h);
        }
    }

    /** Around the hand of matter that breaks out of the floor. */
    public static void hand(Pen p, Vec3 floor, double size, double light, double t, long seed) {
        p.ink(Ramp.PEARL, 1, ease(span(t, 12, 26))).seed(seed);
        p.floor(Cell.CRACK_1, 0, floor, size * 1.1, seed % 6);
        p.ink(Ramp.INK, .9, t / 13).seed(seed);
        if (t < 13) p.front(floor, size * 1.25);
        p.ink(Ramp.PEARL).place(Math.max(light, .6));
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, floor.add(0, .15, 0), UP, .9, 16, 2.6 * Math.sqrt(size), t, 20, .10, 1.0, seed);
        p.ink(Ramp.SMOKE).place(light);
        p.dust(floor, size * .8, 9, .40, t / 17, seed);
        p.ink(Ramp.HOLY, 1, ease(t / 10) * .97).seed(seed + 1);
        if (t < 10) p.ring(floor.add(0, .3 + size * .7 * out(t / 10), 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), size * (.35 + .35 * out(t / 10)), .2 * (1 - t / 10) + .02, .2);
        feathers(p, floor.add(0, size * .5, 0), size * .6, 7, t, 22, seed);
    }

    /** Skill 3: rings of pearl drawn by the two chains. */
    public static void spin(Pen p, Vec3 center, double angle, double reach, double alpha, double light, double t) {
        for (int i = 0; i < 2; i++) {
            double a = angle + i * Math.PI;
            p.ink(Ramp.PEARL, 1, 1 - alpha).seed(i + 2);
            SantoryuFx.arc(p, center.add(0, .05 * i, 0), 4.85 * reach, a, 2.7, .62 * reach, .03);
            p.ink(Ramp.INK, 1, 1 - alpha * .9).seed(i + 5);
            SantoryuFx.arc(p, center.add(0, -.12, 0), 4.4 * reach, a - .1, 2.1, .55 * reach, .03);
            p.ink(Ramp.HOLY, 1, 1 - alpha * .8).seed(i + 8);
            SantoryuFx.arc(p, center.add(0, .22, 0), 3.3 * reach, a - .5, 1.6, .28 * reach, .05);
            Vec3 tip = center.add(polar(a, 4.9 * reach, 0));
            p.ink(Ramp.HOLY);
            p.sparks(tip, polar(a - Math.PI / 2, 1, .2), .6, 6, 1.6, t % 7, 7, .022, (long) (t / 7) * 5 + i);
            p.ink(Ramp.DUSTY).place(light);
            p.dust(tip.add(0, -center.y + (center.y - .78), 0), .5, 2, .28, (t % 8) / 14, (long) (t / 8) + i);
        }
    }

    /** Tall cut that ploughs through the wall. */
    public static void groundCut(Pen p, Vec3 floor, Vec3 front, double size, double light, double t, double life, long seed) {
        Vec3 d = flat(front);
        double k = span(t, 0, life), h = size * .5;
        blade(p, floor.add(0, h, 0).add(d.scale(t * .25)), d, UP, h, .85, ease(k), seed);
        p.ink(Ramp.DUSTY).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, floor.add(0, .2, 0), UP.subtract(d.scale(.4)), .9, 12, 2.4, t, 17, .10, 1, seed);
        p.dust(floor, .9, 5, .36, t / 15, seed);
    }

    /** Opening of an awakened form: halos, pillars of light and feathers. */
    public static void ascend(Pen p, Vec3 feet, double size, boolean angel, double light, double t, double life, long seed) {
        double k = t / life, fade = ease(span(k, .45, 1));
        p.ink(Ramp.HOLY, 1, fade).seed(seed);
        p.floor(Cell.SEAL_EYE, 0, feet, Math.min(5, size * (.3 + .7 * out(k * 2.5))), t * .035);
        for (int i = 0; i < 3; i++) {
            double own = k * 1.5 - i * .16;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 1 ? Ramp.PEARL : Ramp.HOLY, 1, ease(own) * .97).seed(seed + i);
            p.ring(feet.add(0, .12 + i * .75, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .5 + size * 1.25 * out(own), .55 * (1 - own) + .04, .25);
        }
        for (int i = 0; i < 9; i++) {
            double a = i * Math.TAU / 9 + t * .02, r = size * (.35 + .5 * chance(seed, i)), h = (3 + 3 * chance(seed, i + 9)) * out(k * 3);
            Vec3 o = feet.add(polar(a, r, 0));
            p.ink(Ramp.HOLY, .8, fade).seed(seed + i);
            p.shaft(o, o.add(0, h, 0), .10 + .10 * chance(seed, i + 18));
        }
        if (t < 10) {
            p.ink(Ramp.HOLY).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 10), feet.add(0, 1.4, 0), size * .75, 0);
        }
        feathers(p, feet.add(0, 1.3, 0), size * 1.1, angel ? 26 : 18, t, life, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, size * .8, 14, .5, t / 20, seed);
    }

    /** Light that gathers in the body before the angel. */
    public static void gather(Pen p, Vec3 body, double power, double t) {
        if (power < .01) return;
        for (int i = 0; i < 26; i++) {
            double c = (t * .045 + chance(3, i)) % 1, a = i * 2.4 + t * .05, h = (chance(4, i) - .5) * 3.4;
            Vec3 o = body.add(polar(a, 3.1 * (1 - c) + .25, h * (1 - c)));
            Vec3 e = body.add(polar(a + .14, 3.1 * (1 - Math.min(1, c + .16)) + .2, h * (1 - Math.min(1, c + .16))));
            p.ink(i % 4 == 0 ? Ramp.VOLT : Ramp.HOLY, power, .9 * Math.abs(c * 2 - 1));
            p.streak(o, e, .030);
        }
        p.ink(Ramp.HOLY, power).seed(2);
        for (int i = 0; i < 2; i++) {
            Vec3 x = turn(new Vec3(1, 0, 0), new Vec3(0, 0, 1), t * .09 * (i == 0 ? 1 : -1)), y = turn(UP, side(x), .5 + i * .6);
            p.ring(body, x, y, 1.35 + .3 * i + .06 * Math.sin(t * .2), .07);
        }
    }

    /** The private mark of the teleport. */
    public static void mark(Pen p, Vec3 at, double strength, double t) {
        p.ink(Ramp.HOLY, strength).seed(3);
        p.floor(Cell.SEAL_EYE, 0, at, .82 + .05 * Math.sin(t * .15), t * .04);
        p.shaft(at, at.add(0, 1.0 + .15 * Math.sin(t * .19), 0), .05);
        for (int i = 0; i < 5; i++) {
            double c = (t * .025 + i * .2) % 1;
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, c), at.add(polar(i * 1.3 + t * .06, .62, c * 1.2)), .07, 0);
        }
    }

    /** Slow motes around the awakened form. */
    public static void motes(Pen p, Vec3 center, double t, long seed) {
        for (int i = 0; i < 7; i++) {
            double c = (t * .022 + i / 7.0) % 1;
            Vec3 o = center.add(polar(i * 2.4 + t * .04, .75 + .25 * chance(seed, i), c * 1.9 - .7));
            p.ink(i % 2 == 0 ? Ramp.HOLY : Ramp.PEARL, .9);
            if (i % 3 == 0) p.board(Cell.FEATHER, (int) (t * .3 + i) & 7, o, .10 * Math.sin(Math.PI * c), 0);
            else p.board(Cell.TWINKLE, frame(Cell.TWINKLE, c), o, .085, 0);
        }
    }

    /** Wake of a thrown blade. */
    public static void thrown(Pen p, Vec3 at, Vec3 travel, double t, int hand) {
        Vec3 d = travel.normalize(), s = p.facing(d, at);
        for (int i = 0; i < 2; i++) {
            Rib[] ribs = new Rib[9];
            for (int k = 0; k < 9; k++) {
                double u = k / 8.0, w = .30 * Math.sin(Math.PI * Math.clamp(u * .94 + .03, 0, 1));
                Vec3 o = at.subtract(d.scale(2.5 * (1 - u))).add(s.scale((i == 0 ? 1 : -1) * .16 * Math.sin(u * 5 + t * .9)));
                ribs[k] = new Rib(o.subtract(s.scale(i == 0 ? w : -w)), o, 1, .62 * (1 - u));
            }
            p.ink(i == 0 ? Ramp.PEARL : Ramp.HOLY).seed(hand * 7 + i);
            p.wake(ribs);
        }
    }

    /** Low mist of the domain. */
    public static void mist(Pen p, Vec3 center, double t) {
        for (int i = 0; i < 26; i++) {
            double a = i * 2.4 + t * .004, r = 4 + (i * 7 % 17);
            p.ink(i % 4 == 0 ? Ramp.PEARL : Ramp.INK, .75, .18).place(.5).seed(i);
            p.board(Sink.SMOKE, i % 2 == 0 ? Cell.DUST_0 : Cell.DUST_1, 3 + (int) (t * .03 + i) % 2, center.add(polar(a, r, .25 + .12 * Math.sin(t * .03 + i))), 1.1 + .5 * chance(8, i), 0);
        }
    }
}
