package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Sink;
import java.util.function.DoubleFunction;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Tide and air. Water is a body with foam on it, never a glow. Times are in ticks. */
public final class KungFuFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private KungFuFx() {}

    /** One blow of the barrage. In the awakened form it drags water, otherwise air. */
    public static void blow(Pen p, Vec3 at, Vec3 dir, boolean water, double strength, double t, double life, long seed) {
        Vec3 d = dir.normalize(), x = side(d), y = x.cross(d);
        double k = t / life;
        if (k >= 1) return;
        Vec3 o = at.add(d.scale(.35 + 1.1 * out(k) * strength));
        p.ink(water ? Ramp.FOAM : Ramp.AIR, 1, ease(k) * .97).seed(seed);
        p.ring(o, x, y, strength * (.18 + .85 * out(k)), (.22 * (1 - k) + .02) * strength, -.35 * (1 - k));
        for (int i = 0; i < 3; i++) {
            double w = seed * 1.7 + i * Math.TAU / 3;
            p.ink(water ? i == 0 ? Ramp.FOAM : Ramp.WATER : Ramp.AIR).seed(seed + i);
            p.slash(at.add(d.scale(.1)), turn(x, y, w), d, .62 * strength, 1.75 * strength, -.3, 1.75, .40, k * 1.05 - i * .05, .1);
        }
        if (t < 6) {
            p.ink(water ? Ramp.WATER : Ramp.WHITE).seed(seed);
            p.board(seed % 2 == 0 ? Cell.BURST_0 : Cell.BURST_1, frame(Cell.BURST_0, t / 6), at.add(d.scale(1.5 * strength)), .55 * strength, seed);
        }
        p.ink(water ? Ramp.FOAM : Ramp.AIR);
        if (water) drops(p, at.add(d.scale(1.2)), d, .9, 7, 1.7 * strength, t, 11, .055, seed);
        else p.sparks(at.add(d.scale(.6)), d, .7, 9, 1.8 * strength, t, 8, .018, seed);
    }

    public static void drops(Pen p, Vec3 o, Vec3 axis, double spread, int count, double speed, double t, double life, double size, long seed) {
        CombatFx.bits(p, Sink.SMOKE, Cell.DROP, o, axis, spread, count, speed, t, life, size, .95, seed);
    }

    /** Skill 2 of the fists: a palm of iron pushes a wall of air. */
    public static void palm(Pen p, Vec3 at, Vec3 dir, boolean water, boolean own, double light, double t, double life, long seed) {
        // The fighter looks through the rings, so in first person they are thinner and open sooner.
        double slim = own ? .5 : 1, far = own ? 1.1 : 0;
        Vec3 d = dir.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 4; i++) {
            double k = (t - i * 1.1) / 9;
            if (k <= 0 || k >= 1) continue;
            p.ink(i % 2 == 0 ? water ? Ramp.FOAM : Ramp.WHITE : water ? Ramp.WATER : Ramp.AIR, 1, ease(k) * .97).seed(seed + i);
            p.ring(at.add(d.scale(.4 + far + i * .75 + 1.2 * out(k))), x, y, .35 + (1.75 - .22 * i) * out(k), (.34 * (1 - k) + .03) * slim, -.40 * (1 - k) * slim);
        }
        if (t < 9) {
            p.ink(water ? Ramp.WATER : Ramp.GOLD).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), at.add(d.scale(.5 + far)), own ? .85 : 1.35, seed);
        }
        blow(p, at.add(d.scale(far)), d, water, own ? .9 : 1.7, t, life, seed);
        p.ink(Ramp.SPARK);
        p.sparks(at.add(d.scale(.5)), d, .8, 22, 4.0, t, 12, .028, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at.add(0, -1.1, 0), 1.3, 9, .40, t / 16, seed);
    }

    /** Skill 3 of the kicks: the heel falls like a breaker. */
    public static void heel(Pen p, Vec3 at, Vec3 dir, double light, double t, double life, long seed) {
        Vec3 d = flat(dir), x = side(d);
        double k = t / 13;
        for (int i = -1; i <= 1; i++) {
            p.ink(i == 0 ? Ramp.FOAM : Ramp.WATER).seed(seed + i);
            p.slash(at.add(x.scale(.24 * i)).subtract(d.scale(.3)), UP, d, 2.1 - .2 * Math.abs(i), 2.3 - .2 * Math.abs(i), -.55, 1.9, i == 0 ? .34 : .5, k - Math.abs(i) * .05, .15 * i);
        }
        Vec3 floor = at.add(d.scale(1.7)).add(0, -1.0, 0);
        splash(p, floor, 1.25, light, t - 2, seed);
        if (t > 1 && t < 10) {
            p.ink(Ramp.WATER).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, (t - 1) / 9), floor.add(0, .8, 0), 1.2, .3);
        }
    }

    /** A crown of water that jumps from the floor. */
    public static void splash(Pen p, Vec3 floor, double size, double light, double t, long seed) {
        if (t < 0) return;
        double k = t / 13;
        if (k < 1) {
            int n = Math.max(5, (int) (size * 6));
            for (int i = 0; i < n; i++) {
                double a = i * Math.TAU / n + chance(seed, i) * .5, own = Math.min(.99, k * (.9 + .2 * chance(seed, i + 9)));
                p.ink(i % 2 == 0 ? Ramp.WATER : Ramp.FOAM).seed(seed + i);
                Vec3 o = floor.add(polar(a, size * (.35 + .55 * out(k)), 0));
                p.standing(Sink.SMOKE, i % 2 == 0 ? Cell.SPLASH_0 : Cell.SPLASH_1, frame(Cell.SPLASH_0, own), o, size * 1.0, size * (1.15 + .4 * chance(seed, i + 20)));
            }
            p.ink(Ramp.FOAM, 1, k).seed(seed);
            p.front(floor, size * 2.0);
        }
        drops(p, floor.add(0, .3, 0), UP, 1.0, 12 + (int) (8 * size), 2.0 * Math.sqrt(size), t, 18, .07, seed);
    }

    /** Impact on the floor or a wall: broken stone, dust and a pale ring. */
    public static void crash(Pen p, Vec3 at, Vec3 normal, boolean water, double size, double light, double t, long seed) {
        Vec3 n = normal.normalize(), x = Math.abs(n.y) > .9 ? X : side(n), y = Math.abs(n.y) > .9 ? Z : x.cross(n);
        p.ink(water ? Ramp.WATER : Ramp.SOOT, 1, ease(span(t, 16, 34))).seed(seed);
        Vec3 o = at.add(n.scale(.03));
        p.plane(Sink.GROUND, Cell.CRACK_1, 0, o, x.scale(size * 1.35), y.scale(size * 1.35));
        if (t < 11) {
            p.ink(water ? Ramp.FOAM : Ramp.AIR, 1, ease(t / 11) * .97).seed(seed);
            p.ring(at.add(n.scale(.15 + .6 * out(t / 11))), x, y, size * (.4 + 1.2 * out(t / 11)), size * .32 * (1 - t / 11) + .03, .3);
        }
        p.ink(Ramp.DUSTY).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, at.add(n.scale(.15)), n.add(0, .5, 0), 1.0, 20, 3.0 * size, t, 22, .115, 1, seed);
        for (int i = 0; i < 11; i++) {
            double own = Math.clamp(t / (17 + 6 * chance(seed, i)), 0, 1), a = i * 2.4, q = size * (.5 + .7 * chance(seed, i + 20)) * out(own);
            if (own >= 1) continue;
            Cell c = i % 3 == 0 ? Cell.PUFF_0 : i % 3 == 1 ? Cell.PUFF_2 : Cell.DUST_1;
            p.board(Sink.SMOKE, c, frame(c, own), at.add(turn(x, y, a).scale(q)).add(n.scale(.25 + .8 * out(own) * chance(seed, i + 40))).add(0, .4 * own, 0), size * (.30 + .28 * out(own)), 0);
        }
        if (water) drops(p, at.add(n.scale(.2)), n, 1.1, 16, 2.4 * size, t, 18, .07, seed + 3);
    }

    /** Somersault: the air stays behind as two rings and a curl of foam. */
    public static void jump(Pen p, Vec3 at, double light, double t, long seed) {
        for (int i = 0; i < 2; i++) {
            double own = (t - i * 2) / 10;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 0 ? Ramp.FOAM : Ramp.AIR, 1, ease(own) * .97).seed(seed + i);
            p.ring(at.add(0, .15 + (.7 + i) * out(own), 0), X, Z, .4 + 1.15 * out(own), .26 * (1 - own) + .02, .35);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, 1.25, 10, .38, t / 16, seed);
        drops(p, at.add(0, .2, 0), UP, .7, 9, 2.2, t, 15, .05, seed);
    }

    /** The awakening tide that runs over the floor. */
    public static void tide(Pen p, Vec3 at, double light, double t, long seed) {
        for (int i = 0; i < 3; i++) {
            double own = (t - i * 2.5) / 17, r = .6 + 8.5 * out(own);
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 1 ? Ramp.FOAM : Ramp.WATER, 1, .30 + .70 * ease(own)).seed(seed + i);
            p.ring(at.add(0, .25 + .55 * (1 - own), 0), X, Z, r, .9 * (1 - own) + .1, -.5 * (1 - own));
            if (i == 0) for (int j = 0; j < 22; j++) {
                p.ink(j % 2 == 0 ? Ramp.WATER : Ramp.FOAM).seed(j);
                p.standing(Sink.SMOKE, j % 2 == 0 ? Cell.SPLASH_0 : Cell.SPLASH_1, frame(Cell.SPLASH_0, Math.min(.99, own * 1.1)), at.add(polar(j * Math.TAU / 22, r, 0)), 1.7, 1.9 * (1.1 - own));
            }
        }
        p.ink(Ramp.FOAM, 1, ease(span(t, 12, 30))).seed(seed);
        p.floor(Cell.SEAL_TIDE, 0, at, 3.2 * out(t / 9), t * .03);
        crash(p, at, UP, true, 1.5, light, t, seed);
    }

    /** Held down after the throw. */
    public static void pin(Pen p, Vec3 feet, double t, double life) {
        double fade = ease(span(t, life - 6, life));
        for (int i = 0; i < 3; i++) {
            double h = .14 + i * .16 + .07 * Math.sin(t * .4 + i), r = .9 - .4 * ease(span(t, life * .7, life));
            p.ink(i == 1 ? Ramp.FOAM : Ramp.WATER, 1, fade).seed(i);
            int j = i;
            p.water(u -> feet.add(polar(u * Math.TAU + t * .14 * (j % 2 == 0 ? 1 : -1), r, h + .05 * Math.sin(u * 12 + t * .3))), u -> .075, 26);
        }
    }

    /** Skill 5 of the kicks: a globe of water closes around the head. */
    public static void drown(Pen p, Vec3 from, Vec3 head, double t, double life, boolean own, long seed) {
        double fade = Math.max(1 - out(t / 9), ease(span(t, life - 10, life)));
        if (t < 15) {
            double travel = out(t / 9);
            p.ink(Ramp.WATER, 1, ease(span(t, 9, 15)));
            p.water(u -> from.lerp(head, u * travel).add(0, Math.sin(u * Math.PI) * 1.5, 0), u -> .15 * Math.sin(Math.PI * Math.min(1, u + .08)), 18);
        }
        if (t < 6) return;
        p.ink(Ramp.FOAM, own ? .25 : .9, .25 + .75 * fade).seed(seed);
        p.bubble(head, .52 + .03 * Math.sin(t * .3));
        for (int i = 0; i < 2; i++) {
            double a = t * .22 + i * Math.PI;
            p.ink(i == 0 ? Ramp.WATER : Ramp.FOAM, own ? .3 : 1, fade).seed(seed + i);
            p.water(u -> head.add(polar(a + u * 5.4, .44, .34 * Math.sin(u * 6 + a))), u -> .085 * Math.sin(Math.PI * u), 16);
        }
        for (int i = 0; i < 6; i++) {
            double c = (t * .05 + i / 6.0) % 1;
            p.ink(Ramp.FOAM, own ? .4 : 1);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, c), head.add(polar(i * 2.4 + t * .08, .35, c * .9 - .35)), .06, 0);
        }
    }

    /** Skill 5 of the fists: the pool of the dragon. */
    public static void pool(Pen p, Vec3 from, Vec3 at, double radius, double t, double life, long seed) {
        if (t < 9) {
            double go = out(t / 8);
            p.ink(Ramp.WATER, 1, span(t, 6, 9));
            p.water(u -> from.lerp(at, u * go).add(0, Math.sin(u * Math.PI) * 1.5, 0), u -> .17 * Math.sin(Math.PI * Math.min(1, u + .08)), 16);
        }
        double r = radius * out(t / 10), fade = ease(span(t, life * .93, life));
        if (r < .1) return;
        for (int i = 0; i < 3; i++) {
            double c = (t / 26 + i / 3.0) % 1;
            p.ink(Ramp.WATER, i == 0 ? .95 : .7, Math.max(c, fade)).shade(i == 0 ? -.05 : -.24).seed(seed + i);
            p.front(at.add(0, .01 * i, 0), r);
        }
        // Deep water with a clear sign in it, not a lamp under the feet.
        p.ink(Ramp.WATER, .92, fade).shade(-.20).seed(seed);
        p.floor(Cell.SEAL_TIDE, 0, at, r * .82, t * .025);
        p.ink(Ramp.WATER, 1, fade).seed(seed + 5);
        p.water(u -> at.add(polar(u * Math.TAU - t * .05, r, .05 + .05 * Math.sin(u * 22 + t * .3))), u -> .10, 44);
        for (int i = 0; i < 7; i++) {
            double c = (t * .03 + chance(seed, i)) % 1;
            p.ink(Ramp.FOAM);
            p.standing(Sink.SMOKE, i % 2 == 0 ? Cell.SPLASH_0 : Cell.SPLASH_1, frame(Cell.SPLASH_0, c), at.add(polar(i * 2.4 + (int) (t * .03 + chance(seed, i)), r * (.25 + .65 * chance(seed, i + 9)), 0)), .75, .7);
        }
    }

    /** Skill 3 of the fists: a comet of water. */
    public static void surge(Pen p, Vec3 from, Vec3 to, double size, double t, double life, long seed) {
        double fade = t / life;
        Vec3 d = to.subtract(from).normalize(), x = side(d), y = x.cross(d);
        p.ink(Ramp.WATER, 1, ease(fade)).seed(seed);
        p.water(u -> from.lerp(to, u), u -> size * (.25 + .75 * Math.sin(Math.PI * Math.min(1, .15 + u * .72))) * (1 - .6 * fade), 9);
        for (int i = 0; i < 2; i++) {
            double a = seed + i * Math.PI;
            p.ink(Ramp.FOAM, 1, ease(fade)).seed(seed + i);
            p.water(u -> from.lerp(to, u).add(turn(x, y, a + u * 6.5).scale(size * 1.35)), u -> size * .24 * Math.sin(Math.PI * u), 14);
        }
        p.ink(Ramp.FOAM, 1, ease(fade) * .97).seed(seed + 3);
        p.ring(to, x, y, size * (1.1 + 1.2 * fade), size * .35 * (1 - fade) + .02, -.4);
        drops(p, from.lerp(to, .5), d.scale(-1), 1.1, 6, 1.3, t, 9, .05, seed);
    }

    /** One drop of the rain of fists. */
    public static void drop(Pen p, Vec3 from, Vec3 to, double t, double life, long seed) {
        double k = t / life;
        Vec3 d = to.subtract(from);
        p.ink(Ramp.WATER, 1, ease(k)).seed(seed);
        p.water(u -> from.add(d.scale(u)), u -> .10 * Math.sin(Math.PI * Math.min(1, .1 + u * .8)) * (1 - .5 * k), 7);
        p.ink(Ramp.FOAM, 1, k);
        p.streak(from, to, .05);
        p.ink(Ramp.FOAM).seed(seed);
        p.board(Cell.BURST_0, frame(Cell.BURST_0, k), to, .42, seed);
    }

    /** A shot of water that breaks on something. */
    public static void burst(Pen p, Vec3 at, Vec3 dir, double light, double t, long seed) {
        Vec3 d = dir.lengthSqr() < .01 ? Z : dir.normalize(), x = side(d), y = x.cross(d);
        if (t < 8) {
            p.ink(Ramp.WATER).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 8), at, 1.05, seed);
        }
        for (int i = 0; i < 2; i++) {
            double own = (t - i * 1.5) / 9;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 0 ? Ramp.FOAM : Ramp.WATER, 1, ease(own) * .97).seed(seed + i);
            p.ring(at, x, y, .3 + (1.5 - .4 * i) * out(own), .28 * (1 - own) + .02, -.5 * (1 - own));
        }
        drops(p, at, d.scale(-1).add(0, .6, 0), 1.2, 18, 2.6, t, 18, .075, seed);
        p.ink(Ramp.STEAM, .8).place(light);
        p.smoke(at, .6, .6, 5, .34, (t - 2) / 14, seed);
    }

    /** Three springs that open on the floor and feed the awakening. */
    public static void spring(Pen p, Vec3 floor, double open, double gone, double now) {
        p.ink(Ramp.WATER, .9, 1 - open + gone).seed(4);
        p.floor(Cell.SEAL_TIDE, 0, floor, 2.7 * open, now * .03);
        for (int i = 0; i < 3; i++) {
            Vec3 o = floor.add(polar(i * Math.TAU / 3, 1.65, .02));
            double c = (now / 17 + i / 3.0) % 1;
            p.ink(Ramp.WATER, 1, Math.max(c, gone)).seed(i);
            p.front(o, .95 * open);
            p.ink(i % 2 == 0 ? Ramp.WATER : Ramp.FOAM, 1, gone).seed(i + 3);
            p.standing(Sink.SMOKE, i % 2 == 0 ? Cell.SPLASH_0 : Cell.SPLASH_1, frame(Cell.SPLASH_0, (now * .07 + i * .4) % 1), o, 1.1 * open, 1.2 * open);
        }
    }

    /** Skill 6 of the fists: the drops wait on a turning ring in front of the fighter. */
    public static void gather(Pen p, Vec3 hub, Vec3 look, Vec3[] drops, double now) {
        Vec3 x = side(look), y = x.cross(look);
        p.ink(Ramp.WATER, 1, .1).seed(2);
        p.water(u -> hub.add(turn(x, y, u * Math.TAU + now * .2)), u -> .035 + .02 * Math.sin(u * 31 + now * .5), 40);
        p.ink(Ramp.FOAM, 1, .35).seed(5);
        p.ring(hub, x, y, 1.12 + .03 * Math.sin(now * .6), .07);
        for (int i = 0; i < drops.length; i++) {
            Vec3 o = drops[i];
            p.ink(Ramp.WATER).seed(i);
            p.water(u -> o.add(look.scale((u - .5) * .30)), u -> .085 * Math.sin(Math.PI * Math.clamp(u, .06, .94)), 6);
            if (i % 2 == 0) {
                p.ink(Ramp.FOAM);
                p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .4, i * 3), o.add(y.scale(.06)), .08, 0);
            }
        }
    }

    /** The three streams that live around the awakened fighter. */
    public static void aura(Pen p, Vec3 feet, double size, double emerge, double detach, double now, boolean near) {
        for (int i = 0; i < 3; i++) {
            double phi = i * Math.TAU / 3 + now * .056;
            Vec3 root = feet.add(polar(i * Math.TAU / 3, 1.65, .03));
            DoubleFunction<Vec3> path = u -> {
                double v = u * emerge;
                Vec3 orbit = feet.add(polar(phi + v * 4.7 + .13 * Math.sin(v * 9 + phi), size * (.72 + .30 * Math.sin(v * 6 + phi)), .91 + size * (v * 1.5 - .77 + .22 * Math.sin(phi + v * 7))));
                return root.lerp(orbit, detach + (1 - detach) * v);
            };
            p.ink(i == 1 ? Ramp.FOAM : Ramp.WATER).seed(i * 5);
            p.water(path, u -> .115 * size * Math.max(.05, emerge) * Math.pow(Math.sin(Math.PI * Math.clamp(u, .02, .98)), .6), 26);
            if (!near) continue;
            for (int j = 0; j < 3; j++) {
                double c = (now * .018 + j / 3.0 + i * .1) % 1;
                p.ink(Ramp.FOAM);
                p.board(Sink.SMOKE, Cell.DROP, j, path.apply(c).add(polar(phi + c * 7, .20 * size, .14 * Math.sin(c * 20))), .05 * Math.sin(Math.PI * c) * size, 0);
            }
        }
    }

    /** Water that follows the fist or the foot. Points go from the oldest to the newest. */
    public static void follow(Pen p, Vec3[] tip, Vec3[] root, double[] age, boolean water, double life) {
        if (tip.length < 2) return;
        Pen.Rib[] ribs = new Pen.Rib[tip.length];
        for (int i = 0; i < tip.length; i++) {
            double u = (double) i / (tip.length - 1);
            ribs[i] = new Pen.Rib(tip[i].lerp(root[i], .30 * Math.sin(Math.PI * Math.min(1, u * .8 + .1))), tip[i], 1, ease(age[i] / life) * 1.05);
        }
        p.ink(water ? Ramp.WATER : Ramp.AIR).seed(3);
        p.wake(ribs);
        if (water) {
            for (int i = 0; i < ribs.length; i++) ribs[i] = new Pen.Rib(tip[i].lerp(root[i], .07), tip[i].lerp(root[i], -.05), 1, ribs[i].gone());
            p.ink(Ramp.FOAM).seed(6);
            p.wake(ribs);
        }
    }

    // ---- dragon ----
    /** A dragon made of tide: scaled back, pale belly, fins of foam. */
    public static void dragon(Pen p, DoubleFunction<Vec3> path, double r, double gone, double light, long seed) {
        if (r < .02 || gone >= 1) return;
        p.ink(Ramp.WATER, 1, gone).seed(seed);
        p.tube(Sink.SOLID, Pen.WATER, path, u -> r * (.08 + .92 * Math.sqrt(u)) * (1 + .05 * Math.sin(u * 44 - p.now * .4)), 40, 9, 0);
        Vec3 last = path.apply(0);
        int n = 26;
        for (int i = 1; i <= n; i++) {
            double u = (double) i / n, q = r * (.08 + .92 * Math.sqrt(u));
            Vec3 o = path.apply(u), f = o.subtract(last);
            if (f.lengthSqr() < 1e-7) continue;
            f = f.normalize();
            Vec3 x = side(f), y = x.cross(f);
            // Crest and side fins.
            p.ink(Ramp.FOAM, 1, gone).seed(seed + i);
            p.slab(o.add(y.scale(q * .8)).subtract(f.scale(q * .7)), o.add(y.scale(q * .8)).add(f.scale(q * .7)), o.add(y.scale(q * 2.0)).subtract(f.scale(q * .9)), o.add(y.scale(q * 1.9)).subtract(f.scale(q * 1.1)), x);
            if (i % 3 == 0) for (int s = -1; s <= 1; s += 2) {
                Vec3 b = o.add(x.scale(s * q * .8));
                p.ink(Ramp.WATER, 1, gone).seed(seed + i + s);
                p.slab(b.add(f.scale(q * .5)), b.subtract(f.scale(q * .6)), b.add(x.scale(s * q * 1.3)).subtract(f.scale(q * 1.8)), b.add(x.scale(s * q * 1.25)).subtract(f.scale(q * 1.6)), y);
            }
            last = o;
        }
        Vec3 end = path.apply(1), f = end.subtract(path.apply(.96)).normalize(), x = side(f), y = x.cross(f);
        if (f.lengthSqr() < .5) return;
        head(p, end, f.scale(r * 1.3), y.scale(r * 1.3), x.scale(r * 1.3), gone, seed);
    }

    private static void part(Pen p, Vec3 o, Vec3 x, Vec3 y, Vec3 z, double a, double b, double c, double l, double h, double w) {
        p.box(o.add(x.scale(a)).add(y.scale(b)).add(z.scale(c)), x.scale(l * .5), y.scale(h * .5), z.scale(w * .5));
    }

    static void head(Pen p, Vec3 o, Vec3 x, Vec3 y, Vec3 z, double gone, long seed) {
        double open = .22 + .30 * (1 + Math.sin(p.now * .54));
        p.ink(Ramp.WATER, 1, gone).seed(seed);
        part(p, o, x, y, z, .18, .18, 0, 2.2, 1.9, 2.3);
        part(p, o, x, y, z, 1.85, .05, 0, 1.75, .92, 1.75);
        p.ink(Ramp.FOAM, 1, gone).seed(seed);
        part(p, o, x, y, z, 2.6, .33, 0, .5, .62, 1.85);
        part(p, o, x, y, z, 1.6, -.68 - open, 0, 2.1, .40, 1.6);
        for (int s = -1; s <= 1; s += 2) {
            p.ink(Ramp.GOLD, 1, gone).seed(seed);
            part(p, o, x, y, z, 1.08, .40, s * 1.17, .62, .36, .22);
            part(p, o, x, y, z, -.54, 1.5, s * .75, .42, .8, .36);
            part(p, o, x, y, z, -1.2, 1.88, s * .75, 1.6, .32, .32);
            part(p, o, x, y, z, -1.9, 2.25, s * .75, .28, .7, .28);
            part(p, o, x, y, z, -1.0, 2.25, s * .75, .24, .58, .28);
            p.ink(Ramp.WHITE, 1, gone);
            part(p, o, x, y, z, 2.2, -.62, s * .70, .24, .5, .22);
            part(p, o, x, y, z, 1.65, -.52, s * .70, .2, .3, .2);
            p.ink(Ramp.FOAM, 1, gone).seed(seed + s);
            part(p, o, x, y, z, .57, .85, s * 1.15, 1.7, .3, .5);
            for (int k = 0; k < 3; k++) p.slab(o.add(x.scale(-.3)).add(y.scale(.7 - k * .55)).add(z.scale(s * 1.1)), o.add(x.scale(-.3)).add(y.scale(.3 - k * .55)).add(z.scale(s * 1.1)),
                    o.add(x.scale(-2.0 + k * .3)).add(y.scale(.5 - k * .7)).add(z.scale(s * (1.7 + .2 * Math.sin(p.now * .3 + k)))), o.add(x.scale(-2.1 + k * .3)).add(y.scale(.9 - k * .7)).add(z.scale(s * (1.7 + .2 * Math.sin(p.now * .3 + k)))), z.normalize());
            int q = s;
            p.ink(Ramp.GOLD, 1, gone);
            p.root(u -> o.add(x.scale(2.5 - 4.4 * u)).add(y.scale(.1 + .7 * Math.sin(6.28 * u + p.now * .18) * u)).add(z.scale(q * (.88 + 1.6 * Math.sin(2.4 * u)))), u -> x.length() * .10 * (1.05 - u), 12);
        }
    }

    /** The throw: the two bodies roll through the air inside of a wheel of wind. */
    public static void tumble(Pen p, Vec3 middle, Vec3 ahead, boolean water, double t, long seed) {
        Vec3 d = new Vec3(ahead.x, 0, ahead.z).normalize(), x = side(d);
        double grow = Math.min(1, t / 4);
        for (int i = 0; i < 4; i++) {
            double a = -t * .55 + i * Math.TAU / 4, r = (1.15 + .16 * i) * grow;
            int n = 14;
            Rib[] ribs = new Rib[n + 1];
            for (int k = 0; k <= n; k++) {
                double u = (double) k / n, w = a + 1.9 * (1 - u), wide = .44 * Math.pow(Math.sin(Math.PI * Math.clamp(u, .04, .96)), .7);
                Vec3 o = d.scale(Math.cos(w)).add(0, Math.sin(w), 0), across = x.scale((i % 2 == 0 ? .22 : -.22) * Math.sin(w * .5 + i));
                ribs[k] = new Rib(middle.add(across).add(o.scale(r - wide)), middle.add(across).add(o.scale(r + wide * .3)), 1, .42 * (1 - u));
            }
            p.ink(i % 2 == 0 ? water ? Ramp.WATER : Ramp.AIR : Ramp.WHITE, .95).seed(seed + i);
            p.wake(ribs);
        }
        p.ink(Ramp.AIR, .9);
        for (int i = 0; i < 6; i++) {
            double c = (t * .11 + i / 6.0) % 1, a = i * 2.4 - t * .3;
            Vec3 at = middle.add(d.scale(Math.cos(a) * 1.5)).add(0, Math.sin(a) * 1.5, 0).add(x.scale((chance(seed, i) - .5) * 1.4));
            Vec3 turn = d.scale(-Math.sin(a)).add(0, Math.cos(a), 0);
            p.streak(at.add(turn.scale(.45 * (1 - c))), at, .016 * (1 - c));
        }
    }
}
