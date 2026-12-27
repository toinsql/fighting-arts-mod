package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.function.DoubleFunction;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Thin steel, five lines of a stave and the cold of the soul. Times are in ticks. */
public final class EsgrimaFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private EsgrimaFx() {}

    private static Ramp air(boolean awake) { return awake ? Ramp.ICE : Ramp.PEARL; }

    private static Ramp ink(boolean awake) { return awake ? Ramp.FOAM : Ramp.THUNDER; }

    // ---------------------------------------------------------------- the motif: five lines and their notes
    /** Five lines along a path. The cut that made them runs ahead and they fray from the old end. */
    private static void stave(Pen p, DoubleFunction<Vec3> path, Vec3 across, double wide, double from, double to, double gone, Ramp ramp, double half) {
        if (to - from < .01) return;
        int n = 14;
        for (int i = 0; i < 5; i++) {
            Vec3 shift = across.scale((i - 2) * wide / 4);
            p.ink(ramp, .9 - .25 * Math.abs(i - 2) / 2, gone).shade(-.12).seed(i * 13);
            Vec3 last = null;
            for (int k = 0; k <= n; k++) {
                double u = from + (to - from) * k / n;
                Vec3 at = path.apply(u).add(shift.scale(.25 + .75 * Math.sin(Math.PI * Math.min(1, u * .9 + .08))));
                if (last != null) p.shaft(last, at, half * (.4 + .6 * k / n));
                last = at;
            }
        }
    }

    /** The circle of the stave. Its lines are already bright, so the ink is held back. */
    private static void seal(Pen p, Ramp ramp, double alpha, double gone, Vec3 at, double size, double yaw, long seed) {
        p.ink(ramp, alpha, gone).place(.97).shade(-.24).seed(seed);
        p.floor(Cell.SEAL_STAVE, 0, at, size, yaw);
    }

    private static void note(Pen p, Ramp ramp, int kind, Vec3 at, double size, double roll, double gone) {
        p.ink(ramp, 1, gone);
        p.board(Cell.NOTE, kind & 3, at, size, roll);
    }

    // ---------------------------------------------------------------- blows
    /** A thrust: one needle of light and two small rings where the air gives way. */
    public static void thrust(Pen p, Vec3 hand, Vec3 look, double reach, double strength, boolean awake, boolean own, double t, double life, long seed) {
        Vec3 d = look.normalize(), x = side(d), y = x.cross(d);
        double k = t / life;
        if (k >= 1) return;
        double head = out(t / 2.2), tail = ease((t - 1.6) / (life - 1.6));
        Vec3 a = hand.add(d.scale(reach * tail)), b = hand.add(d.scale(reach * head));
        p.ink(Ramp.WHITE, 1, tail * .8).seed(seed);
        p.streak(a, b, .055 * strength * (1 - .7 * k));
        p.ink(ink(awake), .9, tail).seed(seed + 1);
        for (int i = 0; i < 3; i++) {
            Vec3 off = turn(x, y, i * Math.TAU / 3 + seed).scale(.09 * strength + .10 * k);
            p.streak(a.add(off), b.add(off.scale(.2)).subtract(d.scale(.3)), .026 * strength * (1 - k));
        }
        for (int i = 0; i < 2; i++) {
            double own2 = (t - .8 - i) / 6;
            if (own2 <= 0 || own2 >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : air(awake), 1, ease(own2) * .95).seed(seed + i);
            p.ring(hand.add(d.scale(reach * (.55 + .32 * i))), x, y, strength * (.10 + (.34 - .10 * i) * out(own2)), .10 * strength * (1 - own2) + .012, -.22 * (1 - own2));
        }
        if (t < 5) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 5), b, (own ? .22 : .32) * strength, seed);
        }
        p.ink(Ramp.SPARK);
        p.sparks(b, d, .5, 5, .9 * strength, t - 1, 7, .014, seed);
    }

    /** The wide cut of the combo. */
    public static void sweep(Pen p, Vec3 o, Vec3 look, boolean awake, double t, double life, long seed) {
        Vec3 d = flat(look), x = side(d), tilt = UP.scale(.20).add(x.scale(-.98)).normalize();
        double k = t / life;
        p.ink(ink(awake)).seed(seed);
        p.slash(o, tilt, d, 1.7, 2.45, -.20, Math.PI + .1, .34, k, .10);
        p.ink(Ramp.WHITE).seed(seed + 3);
        p.slash(o.add(0, .03, 0), tilt, d, 1.74, 2.50, -.05, Math.PI, .12, k * 1.12, .10);
        if (t > 1) for (int i = 0; i < 3; i++) {
            double w = .7 + i * .8, own = (t - 1 - i * .7) / (life - 2);
            if (own > 0 && own < 1) note(p, air(awake), i, o.add(tilt.scale(Math.cos(w) * 1.8)).add(d.scale(Math.sin(w) * 2.4)).add(0, .15 + .5 * out(own), 0), .11, .2 * Math.sin(seed + i), ease(own));
        }
    }

    /** The guard meets the sheath: a glint, and the air of the whole place answers. */
    public static void click(Pen p, Vec3 hip, Vec3 feet, double strength, boolean awake, double t, double life, long seed) {
        double k = t / life;
        if (t < 6) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 6), hip, .42 * strength, .4);
        }
        for (int i = 0; i < 2; i++) {
            double own = (t - i * 1.5) / (life - 2);
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : air(awake), .9, ease(own)).seed(seed + i);
            p.ring(hip, X, Z, strength * (.3 + (2.4 - .7 * i) * out(own)), .06 * (1 - own) + .015);
        }
        p.ink(air(awake), .8, k).seed(seed);
        p.front(feet, 2.2 * strength);
    }

    // ---------------------------------------------------------------- skill 2: the circle
    /** The circle writes itself in the air, waits for the point and shakes. */
    public static void circle(Pen p, Vec3 o, Vec3 look, boolean awake, double t, double life, long seed) {
        Vec3 d = look.normalize(), x = side(d), y = x.cross(d);
        double grow = out(t / 7), r = (awake ? 1.75 : 1.4) * (.55 + .45 * grow), turn = t * .10, pull = in(span(t, 7, 11));
        Vec3 at = o.add(d.scale(.25 * pull));
        r *= 1 - .22 * pull;
        p.ink(awake ? Ramp.ICE : Ramp.THUNDER, Math.min(1, grow * 1.2), 1 - Math.min(1, t / 6)).shade(-.22).seed(seed);
        p.plane(Sink.LIGHT, Cell.SEAL_STAVE, 0, at, turn(x, y, turn).scale(r), turn(x, y, turn + Math.PI / 2).scale(r));
        p.ink(ink(awake), 1, 0).seed(seed + 1);
        p.ring(at, x, y, r * 1.04, .035 + .05 * pull);
        p.ink(air(awake), .95, .15).seed(seed + 2);
        p.ring(at, x, y, r * (1.5 - .45 * grow), .09 * (1 - grow) + .02, .3);
        // Everything around is drawn to the middle.
        for (int i = 0; i < 16; i++) {
            double q = (t * .16 + chance(seed, i)) % 1, w = i * 2.39996;
            Vec3 way = turn(x, y, w);
            p.ink(i % 3 == 0 ? Ramp.WHITE : air(awake), Math.min(1, t / 3) * (1 - q));
            p.streak(at.add(way.scale(r * (1.7 - 1.5 * q))), at.add(way.scale(r * (1.5 - 1.5 * q))), .022);
        }
        for (int i = 0; i < 4; i++) {
            double w = turn * 2.2 + i * Math.PI / 2;
            p.ink(Ramp.WHITE, grow);
            p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .7, i * 2), at.add(turn(x, y, w).scale(r * 1.04)), .20, w);
        }
        if (awake) for (int i = 0; i < 8; i++) {
            Vec3 w = turn(x, y, i * Math.PI / 4 - turn * .6);
            p.ink(Ramp.ICE).place(.95).seed(seed + i);
            p.crystal(at.add(w.scale(r * 1.02)), w.add(d.scale(.2)), .42 * grow * (i % 2 == 0 ? 1 : .6), .07);
        }
    }

    /** The point goes through: the circle breaks and a drill of air runs to the end of the line. */
    public static void pierce(Pen p, Vec3 from, Vec3 to, boolean awake, boolean own, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .3) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d), hub = from.add(d.scale(Math.min(1.9, far * .5)));
        double k = t / life, burn = ease((t - 3) / (life - 3)), head = out(t / 3.4), size = awake ? 1.35 : 1;
        Vec3 start = own ? from.add(d.scale(.9)) : from;
        // Heart of the thrust
        p.ink(awake ? Ramp.ICE : Ramp.THUNDER, 1, burn).seed(seed);
        p.beam(start, from.add(d.scale(far * head)), .42 * size * (1 - .55 * k));
        p.ink(Ramp.WHITE, 1, burn * .9).seed(seed + 1);
        p.beam(start, from.add(d.scale(far * head)), .17 * size * (1 - .4 * k));
        // Threads that wind around it
        for (int i = 0; i < 3; i++) {
            int n = Math.clamp((int) (far * 2.6), 12, 44);
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n * head, w = u * far * .85 + i * Math.TAU / 3 - t * .5, r = size * (.34 + .75 * u * (1 - .3 * u)) * (.8 + .5 * out(k));
                Vec3 o = from.add(d.scale(far * u)), s = turn(x, y, w);
                ribs[j] = new Rib(o.add(s.scale(r * .72)), o.add(s.scale(r)), Math.min(1, u * 6), burn + .25 * (1 - u));
            }
            p.ink(i == 0 ? Ramp.WHITE : ink(awake)).seed(seed + i * 7);
            p.wake(ribs);
        }
        for (int i = 0; i < (int) (far / 2.6); i++) {
            double own2 = (t - .6 - i * .45) / 9;
            if (own2 <= 0 || own2 >= 1) continue;
            Vec3 o = from.add(d.scale(2.2 + i * 2.6));
            p.ink(i % 2 == 0 ? Ramp.WHITE : air(awake), 1, ease(own2)).seed(seed + i);
            p.ring(o, x, y, size * (.35 + (1.35 + .06 * i) * out(own2)), .26 * (1 - own2) + .02, -.55 * (1 - own2));
        }
        // Pieces of the circle
        for (int i = 0; i < 26; i++) {
            double w = i * 2.39996, q = .5 + .5 * chance(seed, i), age = t / (10 + 6 * chance(seed, i + 60));
            if (age >= 1) continue;
            Vec3 at = hub.add(turn(x, y, w).scale(size * (1.25 + 1.6 * q * out(age)))).add(d.scale(1.6 * q * out(age))).add(0, -.9 * age * age, 0);
            p.ink(i % 4 == 0 ? Ramp.WHITE : air(awake), 1, ease((age - .5) * 2));
            p.board(Cell.SHARD, i + (int) (t * .6), at, .10 + .10 * q, w + t * .3);
        }
        for (int i = 0; i < 5; i++) {
            double age = (t - i * .8) / 13;
            if (age > 0 && age < 1) note(p, air(awake), i, hub.add(turn(x, y, i * 1.26 + .4).scale(size * (1.1 + 1.2 * out(age)))).add(0, .5 * age, 0), .17, .3 * Math.sin(i * 2 + t * .2), ease((age - .4) / .6));
        }
        if (t < 8) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 8), to.subtract(d.scale(.3)), 1.25 * size, seed);
        }
        p.ink(Ramp.SPARK);
        p.sparks(to.subtract(d.scale(.2)), d.scale(-1), 1.2, 22, 3.6, t - 1, 12, .026, seed);
        p.ink(Ramp.STEAM).place(light);
        for (int i = 0; i < 4; i++) p.smoke(from.add(d.scale(far * (.2 + .25 * i))), .7 * size, .5, 4, .42, (t - 1.5 - i * .5) / 15, seed + i);
        if (awake) for (int i = 0; i < 12; i++) {
            double u = (i + .5) / 12, age = (t - 1 - u * 3) / 13;
            if (age <= 0 || age >= 1) continue;
            Vec3 s = turn(x, y, i * 2.4);
            p.ink(Ramp.ICE, 1, ease((age - .55) / .45)).place(.9).seed(seed + i);
            p.crystal(from.add(d.scale(far * u)).add(s.scale(.25)), s.add(d.scale(.8)), .85 * out(age * 4), .11);
        }
    }

    // ---------------------------------------------------------------- skill 3: the cut that flies
    /** A crescent that crosses the field and leaves its smoke behind. */
    public static void wave(Pen p, Vec3 from, Vec3 to, boolean cold, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .2) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d);
        double go = Math.min(1, t * 1.7 / far), end = far / 1.7, fade = ease((t - end) / 5), wide = cold ? 1.9 : 2.2;
        Vec3 o = from.add(way.scale(go));
        // Tilted like the arm that drew it.
        double tilt = .22 * (chance(seed, 1) < .5 ? -1 : 1);
        Vec3 s = x.scale(Math.cos(tilt)).add(y.scale(Math.sin(tilt)));
        double grow = .45 + .55 * out(t / 3);
        if (fade < 1) for (int layer = 0; layer < 3; layer++) {
            int n = 18;
            Rib[] ribs = new Rib[n + 1];
            double back = layer * .32;
            for (int i = 0; i <= n; i++) {
                double u = (double) i / n * 2 - 1, bow = (1 - u * u), deep = (layer == 2 ? .22 : .85 + .35 * layer) * (.12 + bow);
                Vec3 edge = o.add(s.scale(u * wide * grow)).add(d.scale(.95 * bow * grow - .55 - back));
                ribs[i] = new Rib(edge.subtract(d.scale(deep)), edge, 1, fade + .18 * layer * (1 - bow));
            }
            p.ink(layer == 2 ? Ramp.WHITE : layer == 0 ? ink(cold) : air(cold), layer == 1 ? .8 : 1).seed(seed + layer);
            p.wake(ribs);
        }
        // Air torn open along the way, and smoke that stays.
        int puffs = Math.min(9, (int) (far / 1.7) + 1);
        for (int i = 0; i < puffs; i++) {
            double born = i * 1.0, age = (t - born) / 17;
            if (age <= 0 || age >= 1 || i * 1.7 > far) continue;
            Vec3 at = from.add(d.scale(i * 1.7 + .3));
            p.ink(cold ? Ramp.STEAM : Ramp.SMOKE).place(cold ? Math.max(.6, light) : light);
            for (int j = -1; j <= 1; j++) {
                double q = chance(seed + i, j + 5);
                Cell c = (i + j & 1) == 0 ? Cell.PUFF_1 : Cell.PUFF_2;
                p.board(Sink.SMOKE, c, frame(c, age), at.add(s.scale(j * wide * (.42 + .2 * q))).add(0, -.25 + .55 * age * q, 0), (.42 + .34 * q) * (.6 + .7 * out(age)), q * 3);
            }
        }
        double lines = Math.max(0, Math.min(1, go));
        stave(p, u -> from.add(way.scale(u)).add(0, .12 * Math.sin(u * 9 + seed), 0), s, wide * 1.3, Math.max(0, lines - .55 - .4 * ease((t - end) / 6)), lines, .15 + .85 * ease((t - end * .5) / (life + 4)), air(cold), .016);
        if (cold) for (int i = 0; i < 9; i++) {
            double u = (i + .5) / 9, age = (t - u * end) / 15;
            if (age <= 0 || age >= 1) continue;
            Vec3 at = from.add(way.scale(u)).add(s.scale((chance(seed, i + 9) - .5) * wide * 1.4)).add(0, -.55, 0);
            p.ink(Ramp.ICE, 1, ease((age - .6) / .4)).place(.92).seed(seed + i);
            p.crystal(at, UP.add(d.scale(.5)), .75 * out(age * 5), .10);
            p.ink(Ramp.WHITE, 1 - age);
            p.board(Cell.SNOW, i, at.add(0, .5 + .5 * age, 0), .05, 0);
        }
        if (t > end && t < end + 7) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, (t - end) / 7), to, .9, seed);
            p.ink(Ramp.SPARK);
            p.sparks(to, d.scale(-1), 1.2, 14, 2.6, t - end, 9, .022, seed);
        }
        if (t < 6) {
            p.ink(Ramp.DUSTY).place(light);
            p.dust(from.add(0, -1.1, 0), 1.2, 8, .34, t / 14, seed);
        }
    }

    // ---------------------------------------------------------------- skill 4: the leap
    public static void launch(Pen p, Vec3 feet, Vec3 push, boolean awake, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.5, 12, .42, t / 16, seed);
        p.ink(Ramp.DUSTY, 1, t / 11).place(light).seed(seed);
        if (t < 11) p.front(feet, 2.0);
        double k = t / 13;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : air(awake), 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .15 + (.8 + 1.1 * i) * out(k), 0), X, Z, (.85 - .2 * i) * (.4 + .6 * out(k)), .15 * (1 - k) + .02, .35);
        }
        // A coat that turns once around the body.
        stave(p, u -> feet.add(polar(u * 5.4 + seed, .75 * (1 - .4 * u), .2 + 3.0 * u)), UP, .42, ease((t - 3) / 10), out(t / 6), ease(k), air(awake), .017);
        for (int i = 0; i < 3; i++) note(p, air(awake), i, feet.add(polar(i * 2.1 + seed, .9 + .3 * k, .5 + 1.4 * out(k) + .3 * i)), .14, .3 * Math.sin(t * .3 + i), ease(k));
    }

    public static void landing(Pen p, Vec3 feet, boolean hard, boolean awake, double light, double t, long seed) {
        double size = hard ? 1.7 : 1;
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.5 * size, hard ? 16 : 9, .40, t / 17, seed);
        if (t < 12) {
            p.ink(hard ? air(awake) : Ramp.DUSTY, 1, t / 12).seed(seed);
            if (!hard) p.place(light);
            p.front(feet, 2.0 * size);
        }
        if (!hard) return;
        p.ink(awake ? Ramp.ICE : Ramp.PEARL, 1, ease((t - 8) / 15)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet, 1.9, seed);
        if (t < 9) {
            p.ink(Ramp.WHITE, 1, ease(t / 9)).seed(seed + 2);
            p.shaft(feet, feet.add(0, 4.5, 0), .16 * (1 - t / 9));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), feet.add(0, .35, 0), 1.3, seed);
        }
        for (int i = 0; i < 8; i++) {
            double k = t / 10;
            if (k >= 1) break;
            Vec3 d = polar(i * Math.PI / 4 + seed, 1, 0);
            p.ink(i % 2 == 0 ? Ramp.WHITE : ink(awake), 1, ease(k)).seed(seed + i);
            p.streak(feet.add(d.scale(.5 + 1.5 * out(k))).add(0, .15, 0), feet.add(d.scale(.8 + 3.0 * out(k))).add(0, .3 + .5 * k, 0), .05 * (1 - k));
        }
        p.ink(Ramp.SPARK);
        p.sparks(feet.add(0, .2, 0), UP, 1.4, 18, 2.6, t, 12, .024, seed);
        if (awake) spikes(p, feet, 1.9, 9, .8, t, 24, seed);
    }

    /** Falls head first with the point ahead. */
    public static void dive(Pen p, Vec3 tip, Vec3 fall, boolean awake, double now, long seed) {
        Vec3 d = fall.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 3; i++) {
            double k = (now * .16 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : air(awake), 1, k * .8).seed(seed + i);
            p.ring(tip.subtract(d.scale(.2 + 2.6 * k)), x, y, .15 + .75 * k, .16 * (1 - k) + .02, -.5);
        }
        p.ink(ink(awake), 1, .1).seed(seed);
        p.beam(tip.subtract(d.scale(4)), tip.add(d.scale(.3)), .22);
    }

    // ---------------------------------------------------------------- skill 5: the walk through them
    /** The road of the step: a stave that hangs in the air with its notes. */
    public static void dash(Pen p, Vec3 from, Vec3 to, boolean awake, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .4) return;
        Vec3 d = way.scale(1 / far), x = side(d);
        double k = t / life;
        DoubleFunction<Vec3> path = u -> from.add(way.scale(u)).add(0, 1.05 + .16 * Math.sin(u * 7 + seed), 0).add(x.scale(.20 * Math.sin(u * 5)));
        stave(p, path, UP, .85, ease((t - 5) / (life - 5)), 1, ease((k - .45) / .55), air(awake), .022);
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
        p.beam(from.add(0, 1.05, 0), to.add(0, 1.05, 0), .24 * (1 - k) + .01);
        for (int i = 0; i < Math.min(9, (int) far); i++) {
            double u = (i + .6) / Math.min(9, Math.max(1, (int) far));
            if (u > 1) break;
            note(p, i % 3 == 0 ? Ramp.WHITE : ink(awake), i, path.apply(u).add(0, (i % 5 - 2) * .2 + .3 * k, 0), .17, .2 * Math.sin(i + t * .2), ease((k - .3 - .4 * u) / .3));
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(from, 1.0, 7, .34, t / 14, seed);
        p.dust(to, .8, 5, .28, (t - 1) / 14, seed + 1);
    }

    // ---------------------------------------------------------------- marks on the enemies
    /** Cuts that were made and not yet felt walk around the body as notes. */
    public static void notes(Pen p, Vec3 feet, double wide, double high, int count, boolean still, boolean awake, double age, double life, long seed) {
        double show = Math.min(1, age / 4), away = ease((age - life + 8) / 8);
        double r = wide * .5 + .34, turn = p.now * (still ? .012 : .055) + seed;
        for (int i = 0; i < count; i++) {
            double w = turn + i * Math.TAU / Math.max(3, count), bob = .10 * Math.sin(p.now * (still ? .03 : .16) + i * 1.7);
            double pop = i == count - 1 ? 1 + .9 * (1 - out(age / 6)) : 1;
            note(p, i == count - 1 ? Ramp.WHITE : ink(awake), i, feet.add(polar(w, r, high * .74 + bob)), .17 * show * pop, .15 * Math.sin(w * 2), away);
        }
        if (!still) return;
        // The cuts are already there, thin as hair, waiting to open.
        for (int i = 0; i < count; i++) {
            Vec3 mid = feet.add(0, high * (.35 + .4 * chance(seed, i)), 0), a = turn(p.right, p.up, chance(seed, i + 8) * Math.PI).scale(wide * .55 + .28);
            p.ink(Ramp.BLOOD, .9, away);
            p.shaft(mid.subtract(a).subtract(p.look.scale(wide * .55)), mid.add(a).subtract(p.look.scale(wide * .55)), .018);
        }
    }

    /** Eyes that close: notes that sink in circles over the head. */
    public static void sleep(Pen p, Vec3 head, double age, double life) {
        for (int i = 0; i < 3; i++) {
            double k = (age * .03 + i / 3.0) % 1;
            note(p, Ramp.PEARL, i, head.add(polar(k * 5 + i, .3 + .2 * k, .35 + .8 * k)), .10 + .06 * k, .4 * Math.sin(k * 6), Math.max(ease((k - .6) / .4), ease((age - life + 8) / 8)));
        }
    }

    /** All the cuts open at once. */
    public static void slit(Pen p, Vec3 o, double size, int count, boolean blood, boolean awake, double t, double life, long seed) {
        double k = t / life;
        for (int i = 0; i < count; i++) {
            double own = (t - i * .35) / 7;
            if (own <= 0 || own >= 1) continue;
            double w = chance(seed, i) * Math.PI + (i % 2) * 1.3;
            Vec3 a = turn(p.right, p.up, w), off = turn(p.right, p.up, w + Math.PI / 2).scale((chance(seed, i + 20) - .5) * size * .8);
            double l = size * (1.1 + .5 * chance(seed, i + 40)), head = out(own * 3), tail = ease((own - .35) / .65);
            Vec3 from = o.add(off).add(a.scale(l * (2 * tail - 1))), to = o.add(off).add(a.scale(l * (2 * head - 1)));
            p.ink(i % 3 == 1 ? Ramp.WHITE : ink(awake), 1, tail * .6).seed(seed + i);
            p.beam(from, to, .075 * (1 - .6 * own));
        }
        if (t < 8) {
            p.ink(blood ? Ramp.FLESH : Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_0, frame(Cell.BURST_0, t / 8), o, size * .7, seed);
        }
        if (blood) {
            p.ink(Ramp.BLOOD);
            CombatFx.bits(p, Sink.SMOKE, Cell.DROP, o, UP, 1.7, 22, 2.6, t, 15, .075, .95, seed);
            p.ink(Ramp.BLOOD, 1, ease(k)).place(.8).seed(seed);
            p.board(Sink.SMOKE, Cell.SPLAT, (int) (seed & 1), o, size * (.5 + .5 * out(k)), seed);
        } else {
            p.ink(air(awake));
            p.sparks(o, UP, 1.8, 14, 2.4, t, 10, .022, seed);
        }
        for (int i = 0; i < Math.min(5, count); i++) {
            double own = t / 12;
            if (own < 1) note(p, i % 2 == 0 ? Ramp.WHITE : ink(awake), i, o.add(turn(p.right, p.up, i * 1.26 + seed).scale(size * (.4 + 1.1 * out(own)))), .15, own * 2 * (i % 2 == 0 ? 1 : -1), ease(own));
        }
    }

    // ---------------------------------------------------------------- skill 6: the lullaby
    public static void lull(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        double k = t / life, far = r * out(k);
        for (int i = 0; i < 3; i++) {
            double own = r * out((t - i * 1.6) / life);
            if (own < .2) continue;
            p.ink(i == 1 ? Ramp.THUNDER : Ramp.PEARL, .9, ease((k - .35) / .65)).seed(seed + i);
            p.ring(feet.add(0, .5 + .32 * i + .15 * Math.sin(t * .4 + i), 0), X, Z, own, .16 * (1 - k) + .03);
        }
        seal(p, Ramp.THUNDER, .8, ease((k - .3) / .7), feet, .6 + far * .55, t * .03, seed);
        for (int i = 0; i < 20; i++) {
            double w = i * 2.39996 + seed, q = .35 + .65 * chance(seed, i);
            note(p, i % 4 == 0 ? Ramp.WHITE : i % 2 == 0 ? Ramp.PEARL : Ramp.THUNDER, i, feet.add(polar(w + t * .03, far * q, .7 + 1.5 * chance(seed, i + 30) + .22 * Math.sin(t * .3 + i))), .19, .3 * Math.sin(t * .25 + i), ease((k - .4) / .6));
        }
    }

    // ---------------------------------------------------------------- the cold of the soul
    private static void spikes(Pen p, Vec3 feet, double r, int count, double high, double t, double life, long seed) {
        for (int i = 0; i < count; i++) {
            double w = i * 2.39996 + seed, q = .35 + .65 * Math.sqrt((i + .5) / count), age = (t - q * 3) / (life - 3);
            if (age <= 0 || age >= 1) continue;
            Vec3 d = polar(w, 1, 0);
            p.ink(Ramp.ICE, 1, ease((age - .62) / .38)).place(.92).seed(seed + i);
            p.crystal(feet.add(d.scale(r * q)).add(0, -.1, 0), UP.add(d.scale(.55)), high * (.5 + .6 * chance(seed, i)) * out(age * 6), .09 + .05 * chance(seed, i + 7));
        }
    }

    public static void frost(Pen p, Vec3 feet, double r, boolean grand, double light, double t, double life, long seed) {
        double k = t / life;
        p.ink(Ramp.ICE, grand ? 1 : .7, .1 + .9 * ease((k - .4) / .6)).seed(seed);
        p.floor(Cell.CRACK_1, 0, feet, grand ? 4.2 * out(t / 4) : r * .55, seed);
        p.ink(Ramp.FOAM, 1, k).seed(seed);
        p.front(feet, r * (grand ? .6 : 1));
        for (int i = 0; i < (grand ? 46 : 8); i++) {
            double own = (t * (.6 + .5 * chance(seed, i)) + 20 * chance(seed, i + 90)) / 20 % 1;
            p.ink(Ramp.WHITE, (1 - own) * (1 - ease((k - .6) / .4)));
            p.board(Cell.SNOW, i, feet.add(polar(i * 2.4 + own, r * (grand ? .55 : .9) * Math.sqrt(chance(seed, i + 40)), .1 + 2.2 * own * (grand ? 1.6 : 1))), .06, i);
        }
        if (!grand) return;
        spikes(p, feet, 3.6, 26, 1.7, t, life, seed);
        for (int i = 0; i < 3; i++) {
            double own = (t - i * 2) / 16;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : Ramp.ICE, 1, ease(own)).seed(seed + i);
            p.ring(feet.add(0, .5 + .5 * i, 0), X, Z, r * .55 * out(own), .8 * (1 - own) + .03, .25);
        }
        p.ink(Ramp.STEAM).place(Math.max(.6, light));
        p.dust(feet, 4.6, 26, .9, t / 30, seed);
        if (t < 12) {
            p.ink(Ramp.WHITE, 1, ease(t / 12)).seed(seed);
            p.shaft(feet, feet.add(0, 14, 0), .5 * (1 - t / 12));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 12), feet.add(0, 1.1, 0), 2.6, .3);
        }
    }

    /** The soul steps out of the body, looks at it from above and dives back. The time is in seconds of the scene. */
    public static void soul(Pen p, Vec3 feet, double t, double back, long seed) {
        double rise = ease((t - 1.15) / .75), fall = in(span(t, back - .22, back));
        double h = .9 + 2.5 * rise * (1 - fall), sway = .22 * Math.sin(t * 2.6) * rise * (1 - fall);
        if (t < 1.15 || t > back) return;
        Vec3 heart = feet.add(sway, h, .1 * Math.cos(t * 2.1));
        double a = Math.min(1, (t - 1.15) * 3);
        // Coat and tail of mist
        for (int i = 0; i < 4; i++) {
            int lane = i;
            p.ink(i % 2 == 0 ? Ramp.ICE : Ramp.FOAM, .85 * a, .12).seed(seed + i);
            p.water(u -> heart.add(0, -.15, 0).lerp(feet.add(0, .9, 0), u).add(polar(lane * Math.PI / 2 + u * 3 + t * 2.2, .30 * Math.sin(Math.PI * Math.min(1, u * 1.2)) + .06, 0)),
                    u -> .11 * (1 - u) + .015, 12);
        }
        // Head with a tall hat of cold fire
        p.ink(Ramp.WHITE, a).seed(seed);
        p.board(Cell.GLOW, 0, heart.add(0, .25, 0), .62, 0);
        p.ink(Ramp.ICE, a, .05).seed(seed);
        p.bubble(heart.add(0, .25, 0), .30);
        p.ink(Ramp.FOAM, a);
        p.board(Cell.FLAME_0, p.loop(Cell.FLAME_0, .45, 0), heart.add(0, .66, 0), .42, 0);
        // Two dark eyes that face the camera
        Vec3 face = heart.add(0, .27, 0).subtract(p.look.scale(.31));
        for (int i = -1; i <= 1; i += 2) {
            p.ink(Ramp.INK, a).place(.9);
            p.board(Sink.SMOKE, Cell.DROP, 0, face.add(p.right.scale(.11 * i)), .075, Math.PI);
        }
        for (int i = 0; i < 10; i++) {
            double k = (t * .5 + i * .1) % 1;
            note(p, i % 3 == 0 ? Ramp.WHITE : Ramp.ICE, i, heart.add(polar(i * 2.4 + t, .7 + .5 * k, -.4 + 1.3 * k)), .13, .3 * Math.sin(t * 3 + i), Math.max(1 - a, ease((k - .55) / .45)));
        }
    }

    /** The cold that follows an awakened fencer. */
    public static void aura(Pen p, Vec3 feet, double light, long seed) {
        for (int i = 0; i < 5; i++) {
            double k = (p.now * .022 + i * .2) % 1, w = i * 2.4 + Math.floor(p.now * .022 + i * .2) * 1.7;
            p.ink(Ramp.STEAM, .55 * Math.sin(Math.PI * k), .2 * k).place(Math.max(.5, light)).seed(seed + i);
            p.board(Sink.SMOKE, Cell.DUST_0, frame(Cell.DUST_0, k), feet.add(polar(w, .45 + .35 * k, .16)), .24 + .12 * k, 0);
        }
        for (int i = 0; i < 4; i++) {
            double k = (p.now * .017 + i * .25) % 1;
            p.ink(Ramp.WHITE, Math.sin(Math.PI * k));
            p.board(Cell.SNOW, i, feet.add(polar(i * 1.9 + p.now * .02, .62, .2 + 1.6 * k)), .035, k * 3);
        }
    }

    // ---------------------------------------------------------------- the sheath
    public static void trail(Pen p, Vec3 at, Vec3 along, boolean awake, double now, long seed) {
        Vec3 d = along.normalize(), x = side(d), y = x.cross(d);
        p.ink(air(awake), 1, .1).seed(seed);
        p.beam(at.subtract(d.scale(3.2)), at.add(d.scale(.5)), .20);
        for (int i = 0; i < 2; i++) {
            double k = (now * .22 + i * .5) % 1;
            p.ink(i == 0 ? Ramp.WHITE : ink(awake), 1, k).seed(seed + i);
            p.ring(at.subtract(d.scale(2 * k)), x, y, .15 + .5 * k, .11 * (1 - k) + .015, -.3);
        }
    }

    public static void stick(Pen p, Vec3 at, boolean awake, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, 1.0, 9, .32, t / 15, seed);
        p.ink(awake ? Ramp.ICE : Ramp.DUSTY, 1, ease((t - 9) / 11)).seed(seed);
        if (!awake) p.place(light);
        p.floor(Cell.CRACK_0, 0, at, .75, seed);
        if (t < 7) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 7), at.add(0, .7, 0), .4, 0);
        }
        if (awake) spikes(p, at, 1.1, 7, .55, t, 20, seed);
    }

    /** Only its owner sees where it calls. */
    public static void beacon(Pen p, Vec3 at, double far, boolean awake) {
        double a = Math.clamp((far - 2.5) / 4, 0, 1);
        if (a <= 0) return;
        p.ink(air(awake), .75 * a, .15).seed(5);
        p.shaft(at.add(0, 1.1, 0), at.add(0, 2.4 + Math.min(3, far * .12), 0), .03 + far * .0014);
        p.ink(Ramp.WHITE, a);
        p.board(Cell.NOTE, 0, at.add(0, 1.55 + .1 * Math.sin(p.now * .15), 0), .16 + far * .006, 0);
        seal(p, ink(awake), .8 * a, 0, at, .8, p.now * .02, 5);
    }

    public static void caught(Pen p, Vec3 feet, boolean awake, double t, double life, long seed) {
        double k = t / life;
        if (k >= 1) return;
        stave(p, u -> feet.add(polar(u * 6 + seed, .8 - .3 * u, .1 + 2.1 * u)), UP, .34, ease((t - 4) / 11), out(t / 5), ease(k), air(awake), .017);
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
        p.ring(feet.add(0, .1 + .9 * out(k), 0), X, Z, .5 + .7 * out(k), .12 * (1 - k) + .02, .2);
        for (int i = 0; i < 5; i++) note(p, i % 2 == 0 ? Ramp.WHITE : ink(awake), i, feet.add(polar(i * 1.26, .75 + .5 * out(k), .6 + 1.3 * out(k))), .14, .3 * Math.sin(i + t * .3), ease(k));
    }

    /** The first bow: petals, one glint. */
    public static void reverence(Pen p, Vec3 feet, Vec3 blade, double t, double life, long seed) {
        if (t < 8) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), blade, .3, .3);
        }
        double k = t / life;
        p.ink(Ramp.PEARL, 1, ease(k)).seed(seed);
        p.ring(feet.add(0, .08, 0), X, Z, .4 + 1.7 * out(k), .10 * (1 - k) + .02);
        stave(p, u -> feet.add(polar(u * 4.6 + seed, .95, .5 + 1.1 * u)), UP, .36, ease((t - 5) / 10), out(t / 7), ease(k), Ramp.PEARL, .015);
        for (int i = 0; i < 5; i++) note(p, i % 2 == 0 ? Ramp.WHITE : Ramp.THUNDER, i, feet.add(polar(i * 1.26 + .4, .9, .7 + 1.1 * out(k))), .12, .2 * Math.sin(i + t * .3), ease(k));
    }

    // ---------------------------------------------------------------- skill 5: what the giant leaves in the air
    /** @param n the first and the second blow sweep half a circle, the third one nails a line */
    public static void reap(Pen p, Vec3 feet, Vec3 ahead, int n, double reach, double line, double light, double t, long seed) {
        Vec3 d = flat(ahead), x = side(d);
        if (n < 2) {
            double a = n == 0 ? Math.PI * 1.02 : -.02 * Math.PI, b = n == 0 ? -.02 * Math.PI : Math.PI * 1.02;
            Vec3 o = feet.add(0, 1.3, 0), tilt = UP.scale(n == 0 ? .10 : -.04);
            p.ink(Ramp.FOAM).seed(seed);
            p.slash(o, x.add(tilt), d, reach, a, b, .30, t / 13);
            p.ink(Ramp.THUNDER).seed(seed + 1);
            p.slash(o.add(0, .35, 0), x.add(tilt), d, reach * .86, a, b, .22, (t - .8) / 13);
            p.ink(Ramp.ICE).seed(seed + 2);
            p.slash(o.add(0, -.5, 0), x.add(tilt), d, reach * .70, a, b, .16, (t - 1.4) / 13);
            for (int i = 0; i < 9; i++) {
                double u = (i + .5) / 9, w = a + (b - a) * u, own = t - 2 - u * 2.5;
                Vec3 at = feet.add(turn(x, d, w).scale(reach * (.72 + .22 * chance(seed, i))));
                p.ink(i % 2 == 0 ? Ramp.STEAM : Ramp.SMOKE).place(light).seed(seed + i);
                p.dust(at, 1.0, 3, .55, own / 17, seed + i);
                if (own > 0 && own < 14) {
                    p.ink(Ramp.THUNDER, 1, ease(own / 14)).seed(seed + i * 3);
                    Vec3 way = turn(x, d, w + (n == 0 ? -1 : 1) * Math.PI / 2);
                    p.scratch(at.subtract(way.scale(.9)).add(0, .03, 0), at.add(way.scale(.9)).add(0, .03, 0), turn(x, d, w).scale(.07), true);
                }
            }
            p.ink(Ramp.FOAM);
            p.sparks(feet.add(d.scale(reach * .5)).add(0, 1.2, 0), d.add(0, .5, 0), 1.3, 22, 4.5, t, 16, .035, seed);
            return;
        }
        Vec3 hit = feet.add(d.scale(4));
        p.ink(Ramp.FOAM, 1, ease((t - 2) / 7)).seed(seed);
        p.beam(feet.add(0, 1.0, 0).add(d.scale(1.5)), feet.add(0, .7, 0).add(d.scale(1.5 + (line - 1.5) * out(t / 3))), 1.1 * (1 - t / 22));
        p.ink(Ramp.ICE, 1, t / 20).seed(seed);
        p.front(hit, 6.5);
        p.ink(Ramp.FOAM, 1, ease(t / 14)).seed(seed + 2);
        p.ring(hit.add(0, .3, 0), X, Z, 6 * out(t / 10), .8 * (1 - t / 22) + .05, .3);
        p.ink(Ramp.THUNDER, 1, ease((t - 10) / 12)).place(.95).seed(seed + 3);
        p.floor(Cell.CRACK_0, 0, hit, 3.4, Math.atan2(d.z, d.x));
        // Blades of ice break out along the line, tall ones in the middle and small ones beside them.
        for (int i = 0; i < 22; i++) {
            double far = 2 + (line - 2) * (i + .5) / 22, own = t - far * .28;
            if (own <= 0) continue;
            double up = out(own / 3) * (1 - ease((t - 14) / 8)), off = (chance(seed, i) - .5) * 2.2;
            Vec3 at = feet.add(d.scale(far)).add(x.scale(off)).add(0, -.15, 0);
            Vec3 lean = UP.add(d.scale(.35 * (chance(seed, i + 50) - .2))).add(x.scale(off * .28));
            double high = (i % 3 == 0 ? 3.1 : 1.7) * (.7 + .5 * chance(seed, i + 80)) * up;
            if (high < .05) continue;
            p.ink(i % 4 == 1 ? Ramp.THUNDER : Ramp.ICE, 1, ease((t - 15) / 7)).seed(seed + i);
            p.crystal(at, lean, high, .16 + .16 * chance(seed, i + 110));
            if (own < 12 && i % 2 == 0) {
                p.ink(Ramp.STEAM).place(light).seed(seed + i);
                p.dust(at, .9, 2, .5, own / 14, seed + i);
            }
        }
        p.ink(Ramp.FOAM);
        p.sparks(hit.add(0, .6, 0), UP, 1.2, 30, 5.5, t, 18, .04, seed);
    }

    // ---------------------------------------------------------------- skill 7: the time that stands still
    /** The silence spreads. */
    public static void hush(Pen p, Vec3 center, double radius, double t, double life, long seed) {
        double k = t / life, r = radius * out(t / 12);
        p.ink(Ramp.HOLY, 1, ease(k)).seed(seed);
        p.bubble(center, r * 1.01);
        Vec3 floor = center.add(0, -.9, 0);
        for (int i = 0; i < 4; i++) {
            double own = radius * out((t - i * 1.8) / 13);
            if (own < .3) continue;
            p.ink(i % 2 == 0 ? Ramp.ICE : Ramp.THUNDER, 1, ease((k - .3) / .7)).seed(seed + i);
            p.ring(floor.add(0, .2 + .5 * i, 0), X, Z, own, .5 * (1 - k) + .03);
        }
        seal(p, Ramp.ICE, .75, ease((k - .5) / .5), floor.add(0, .05, 0), Math.max(.2, r * .5), -t * .05, seed);
    }

    /** What is inside hangs in the air. Seen from outside the border is a thin glass. */
    public static void silence(Pen p, Vec3 center, double radius, double age, double left, double light, long seed) {
        double a = Math.min(1, age / 14) * Math.min(1, left / 8);
        if (a <= 0) return;
        // The ball itself: violet staves that turn on a wall. It grows out of the bearer and stands still.
        double open = radius * out(age / 12);
        boolean inside = p.eye.distanceTo(center) < open;
        p.ink(Ramp.THUNDER, (inside ? .72 : 1) * a, left < 10 ? .12 * (1 - left / 10) : 0).seed(seed);
        p.wall(center, open);
        Vec3 floor = center.add(0, -.93, 0);
        double brim = Math.sqrt(Math.max(0, open * open - .93 * .93));
        seal(p, Ramp.THUNDER, .55 * a, .08, floor, radius * .5, p.now * .003, seed);
        // The hand of the clock on the floor shows what is left.
        double clock = -Math.PI / 2 + Math.TAU * Math.clamp(left / 200, 0, 1);
        p.ink(Ramp.HOLY, .8 * a).seed(seed + 2);
        p.scratch(floor.add(0, .03, 0), floor.add(polar(clock, brim * .82, .03)), polar(clock + Math.PI / 2, .07, 0), true);
        p.ink(Ramp.THUNDER, a, .10).seed(seed + 1);
        p.ring(floor.add(0, .10, 0), X, Z, brim, .34);
        p.ink(Ramp.HOLY, .9 * a, .35).seed(seed + 5);
        p.ring(floor.add(0, .14, 0), X, Z, brim - .5, .10);
        // Sparks climb the wall where it stands on the floor.
        for (int i = 0; i < 26; i++) {
            double k = (p.now * (.010 + .006 * chance(seed, i + 300)) + chance(seed, i + 320)) % 1, w = i * Math.TAU / 26 + .1 * chance(seed, i + 340);
            double h = 2.6 * k, r = Math.sqrt(Math.max(.1, open * open - (h - .9) * (h - .9)));
            Vec3 at = center.add(polar(w, r, h - .9));
            p.ink(i % 3 == 0 ? Ramp.HOLY : Ramp.THUNDER, a * Math.sin(Math.PI * k));
            p.streak(at.add(0, -.35, 0), at, .03);
        }
        // Notes, dust and drops that forgot how to fall
        for (int i = 0; i < 44; i++) {
            double w = i * 2.39996, q = radius * .94 * Math.sqrt(chance(seed, i)), h = -.6 + 3.6 * chance(seed, i + 100);
            Vec3 at = center.add(polar(w + p.now * .0012, q, h + .05 * Math.sin(p.now * .02 + i)));
            if (i % 4 == 0) note(p, i % 8 == 0 ? Ramp.HOLY : Ramp.THUNDER, i / 4, at, .13, .3 * Math.sin(i + p.now * .012), 1 - a);
            else {
                p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.FOAM, .8 * a);
                p.board(i % 3 == 0 ? Cell.SNOW : Cell.DROP, i, at, .05 + .03 * chance(seed, i + 7), i);
            }
        }
    }

    /** The click: the glass breaks from the middle to the border. */
    public static void shatter(Pen p, Vec3 center, double radius, double t, double life, long seed) {
        double k = t / life;
        if (t < 12) {
            p.ink(Ramp.THUNDER, 1 - .5 * t / 12, ease(t / 12)).seed(seed);
            p.wall(center, radius * (1 + .05 * out(t / 12)));
        }
        for (int i = 0; i < 90; i++) {
            double own = t / (16 + 14 * chance(seed, i));
            if (own >= 1) continue;
            double w = i * 2.39996, v = Math.acos(1 - 1.35 * (i + .5) / 90);
            Vec3 d = new Vec3(Math.sin(v) * Math.cos(w), Math.cos(v), Math.sin(v) * Math.sin(w));
            Vec3 at = center.add(d.scale(radius * (.94 + .22 * out(own)))).add(0, -4.5 * own * own, 0);
            p.ink(i % 3 == 0 ? Ramp.HOLY : Ramp.THUNDER, 1, ease((own - .55) / .45));
            p.board(Cell.SHARD, i + (int) (t * .5), at, .34 + .22 * chance(seed, i + 9), w + t * .22);
        }
        Vec3 floor = center.add(0, -.9, 0);
        for (int i = 0; i < 3; i++) {
            double own = (t - i * 1.5) / 14;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 1 ? Ramp.ICE : Ramp.THUNDER, 1, ease(own)).seed(seed + i);
            p.ring(floor.add(0, .2 + .5 * i, 0), X, Z, radius * 1.15 * out(own), .9 * (1 - own) + .03, .2);
        }
        // One long cut across the whole place
        for (int i = 0; i < 5; i++) {
            double own = (t - i * .5) / 9;
            if (own <= 0 || own >= 1) continue;
            Vec3 d = polar(i * .63 + seed, 1, 0);
            double head = out(own * 2.5), tail = ease((own - .3) / .7);
            Vec3 o = center.add(0, -.3 + .35 * i, 0);
            p.ink(i % 2 == 0 ? Ramp.THUNDER : Ramp.ICE, .85, tail * .7).seed(seed + i);
            p.beam(o.add(d.scale(radius * (2 * tail - 1))), o.add(d.scale(radius * (2 * head - 1))), .06 * (1 - own));
        }
    }

    /** Steps that freeze the water for a moment. */
    public static void ripples(Pen p, Vec3 feet, double now, long seed) {
        for (int i = 0; i < 3; i++) {
            double k = (now * .12 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : Ramp.ICE, 1, k).seed(seed + i);
            p.ring(feet.add(0, .04, 0), X, Z, .2 + 1.1 * k, .14 * (1 - k) + .02);
        }
        p.ink(Ramp.ICE, .8, .25).seed((long) (now / 3));
        p.floor(Cell.CRACK_1, 0, feet, .7, now * .5);
    }

    /** Wind behind feet that finally may run. */
    public static void rush(Pen p, Vec3 feet, Vec3 way, double now, long seed) {
        Vec3 d = flat(way), x = side(d);
        for (int i = 0; i < 5; i++) {
            double k = (now * .11 + i * .2) % 1;
            Vec3 at = feet.add(x.scale(.55 * Math.sin(i * 2.3))).add(0, .3 + .32 * i, 0).subtract(d.scale(.3 + 2.2 * k));
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.ICE, .8 * Math.sin(Math.PI * k));
            p.streak(at.subtract(d.scale(1.1)), at, .025);
        }
    }
}
