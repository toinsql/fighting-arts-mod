package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.function.DoubleFunction;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Akker: rust, turned earth, thorns and blood. Times are in ticks. */
public final class EnxadaFx {
    private EnxadaFx() {}

    /** Skill 2: the hoe reaps a wide slice and throws the soil it tore out. */
    public static void slash(Pen p, Vec3 origin, Vec3 heading, Vec3 across, boolean awakened, double light, double t, long seed) {
        Vec3 d = heading.normalize(), x = across.normalize(), n = d.cross(x);
        double k = t / 12, w = Math.toRadians(awakened ? 48 : 42);
        p.ink(Ramp.RUST).seed(seed);
        p.slash(origin, d, x, 3.25, 3.25, -w, w, .46, k, .35);
        p.ink(Ramp.BLOOD).seed(seed + 3);
        p.slash(origin.add(n.scale(-.10)), d, x, 2.9, 2.9, -w * .92, w * .92, .34, k - .04, .30);
        p.ink(Ramp.WHITE).seed(seed + 5);
        p.slash(origin.add(n.scale(.05)), d, x, 3.32, 3.32, -w * .9, w * .9, .06, k * 1.15, .35);
        p.ink(Ramp.RUST);
        p.sparks(origin.add(d.scale(2.4)), d, 1.1, 16, 2.2, t, 10, .026, seed);
        p.ink(Ramp.BARK).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, origin.add(d.scale(1.8)).add(0, -.5, 0), d.add(0, .9, 0), 1.0, 16, 2.6, t, 17, .085, .9, seed);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = -1; i <= 1; i++) p.dust(origin.add(turn(d, x, i * .4).scale(2.3)).multiply(1, 0, 1).add(0, origin.y - 1.05, 0), .5, 3, .30, (t - 1) / 14, seed + i);
    }

    /** The awakened slice travels on: a crescent of rust with briars that break the floor under it. */
    public static void wave(Pen p, Vec3 at, Vec3 heading, Vec3 across, double half, double light, double t, long seed) {
        Vec3 d = heading.normalize(), x = across.normalize(), n = d.cross(x);
        double fade = span(t, 2, 5);
        p.ink(Ramp.RUST, 1, fade).seed(seed);
        SantoryuFx.leaf(p, at, d, x, half, Math.min(1.6, half * .34), 1.05, .08 + .10 * Math.min(2.4, half), fade);
        p.ink(Ramp.BLOOD, 1, fade).seed(seed + 1);
        SantoryuFx.crescent(p, at.add(n.scale(-.16)).subtract(d.scale(.22)), d, x, half * .92, Math.min(1.5, half * .32), .7);
        p.ink(Ramp.RUST, 1, fade);
        for (int i = 0; i < 6; i++) {
            Vec3 o = at.add(x.scale((chance(seed, i) * 2 - 1) * half * .9)).subtract(d.scale(.6));
            p.streak(o.subtract(d.scale(1.3)), o, .03);
        }
    }

    /** Briars that shoot out of the floor along the front of the wave and sink again. */
    public static void briars(Pen p, Vec3 floor, Vec3 across, double half, double light, double t, long seed) {
        double up = out(t / 4) * (1 - ease(span(t, 12, 20)));
        if (up <= .02) return;
        int n = Math.clamp((int) (half * 2.2), 3, 14);
        for (int i = 0; i < n; i++) {
            double s = ((i + .5) / n * 2 - 1) * half, h = (.45 + .65 * chance(seed, i)) * up;
            Vec3 o = floor.add(across.scale(s)), lean = across.scale((chance(seed, i + 9) - .5) * .8).add(0, 1, 0);
            p.ink(i % 3 == 0 ? Ramp.BARK : Ramp.MOSS).place(light).seed(seed + i);
            p.spike(o.add(0, -.1, 0), o.add(lean.scale(h)), .085);
            p.spike(o.add(lean.scale(h * .4)), o.add(lean.scale(h * .55)).add(across.scale(.24 * up)), .035);
        }
    }

    /** Skill 1 and 4: soil thrown up behind the blade that drags on the floor. */
    public static void furrow(Pen p, Vec3 from, Vec3 to, boolean awakened, double light, double t, long seed) {
        Vec3 d = to.subtract(from);
        if (d.lengthSqr() < 1e-4) return;
        Vec3 f = d.normalize(), x = side(f), mid = from.lerp(to, .5);
        if (t < 16) {
            p.ink(Ramp.BARK).place(light);
            CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, mid.add(0, .05, 0), f.scale(-.6).add(0, 1, 0), .8, 5, 1.5, t, 14, .07, .9, seed);
            p.ink(Ramp.DUSTY).place(light);
            p.dust(mid, .45, 2, .24, t / 14, seed);
            if (awakened) {
                p.ink(Ramp.MOSS).place(light);
                CombatFx.bits(p, Sink.SMOKE, Cell.LEAF, mid.add(0, .1, 0), UP, 1.2, 3, 1.6, t, 16, .085, .45, seed + 4);
            }
        }
        if (t < 5) {
            p.ink(Ramp.SPARK);
            p.sparks(to.add(0, .06, 0), f.scale(-1).add(0, .5, 0), .6, 5, 1.2, t, 6, .017, seed);
        }
        if (awakened && chance(seed, 2) > .35) {
            double grow = out(t / 9) * (1 - ease(span(t, 78, 98)));
            for (int s = -1; s <= 1; s += 2) sprout(p, mid.add(x.scale(.20 * s)), x.scale(s), grow, light, seed + s);
        }
    }

    static void sprout(Pen p, Vec3 o, Vec3 out, double grow, double light, long seed) {
        if (grow < .03) return;
        double h = (.34 + .34 * chance(seed, 4)) * grow, w = .22 * grow;
        DoubleFunction<Vec3> stem = u -> o.add(out.scale(w * u * u)).add(0, h * Math.sin(u * 1.45), 0);
        p.ink(Ramp.MOSS).place(light).seed(seed);
        p.root(stem, u -> .036 * (1.05 - u), 5);
        for (int i = 1; i <= 2; i++) p.board(Sink.SMOKE, Cell.LEAF, (int) Math.floorMod(seed + i * 3, 8L), stem.apply(i * .48), .13 * grow, i);
    }

    /** Skill 3: the leap ends with the hoe buried in the target. */
    public static void chop(Pen p, Vec3 floor, Vec3 heading, boolean finish, double light, double t, long seed) {
        Vec3 d = flat(heading), x = side(d);
        double k = t / 11;
        p.ink(Ramp.RUST).seed(seed);
        p.slash(floor.add(0, .9, 0).subtract(d.scale(.9)), UP, d, 2.3, 2.1, -.15, 2.0, .44, k, 0);
        p.ink(Ramp.WHITE).seed(seed + 1);
        p.slash(floor.add(0, .9, 0).subtract(d.scale(.9)).add(x.scale(.05)), UP, d, 2.36, 2.16, 0, 1.95, .07, k * 1.1, 0);
        if (t < 9) {
            p.ink(Ramp.RUST).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), floor.add(0, .7, 0), finish ? 1.7 : 1.15, .5);
        }
        p.ink(Ramp.RUST, 1, ease(span(t, 14, 34))).seed(seed);
        p.floor(finish ? Cell.CRACK_1 : Cell.CRACK_0, 0, floor, finish ? 2.6 : 1.7, seed % 6);
        p.ink(Ramp.DUSTY, 1, t / 12).place(light).seed(seed);
        if (t < 12) p.front(floor, finish ? 3.2 : 2.1);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(floor, finish ? 2.1 : 1.4, finish ? 14 : 9, finish ? .55 : .40, t / 18, seed);
        p.ink(Ramp.BARK).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, floor.add(0, .15, 0), UP, 1.0, finish ? 26 : 14, finish ? 3.4 : 2.4, t, 21, .11, 1.0, seed);
        p.ink(Ramp.SPARK);
        p.sparks(floor.add(0, .5, 0), UP, 1.4, finish ? 26 : 14, 2.6, t, 11, .026, seed);
    }

    /** Blood that leaves a wound. */
    public static void wound(Pen p, Vec3 at, Vec3 dir, double weight, double t, long seed) {
        Vec3 d = dir.lengthSqr() < 1e-6 ? UP : dir.normalize();
        p.ink(Ramp.BLOOD).seed(seed);
        if (t < 8) p.board(Cell.CUT, (int) (seed & 1), at, .55 + .5 * weight, chance(seed, 1) * 3);
        p.ink(Ramp.BLOOD, 1, ease(t / 9)).seed(seed);
        if (t < 9) p.board(Cell.SPLAT, (int) Math.floorMod(seed, 3L), at.add(d.scale(.2)), (.35 + .55 * weight) * (.6 + .6 * out(t / 6)), seed);
        p.ink(Ramp.BLOOD).place(.8);
        CombatFx.bits(p, Sink.SMOKE, Cell.DROP, at, d.add(0, .6, 0), .9, 7 + (int) (14 * weight), 1.6 + weight, t, 14, .055 + .02 * weight, 1.0, seed);
    }

    /** Skill 5 on the floor: vines that crawl from the fighter to the target. */
    public static void crawl(Pen p, Vec3 from, Vec3 to, double light, double t, double fade, long seed) {
        Vec3 d = to.subtract(from);
        double l = d.length();
        if (l < .02) return;
        Vec3 f = d.normalize(), x = side(f);
        double grow = out(t / 3);
        for (int i = 0; i < 3; i++) {
            double ph = i * 2.1 + from.x * 2.2 + from.z * 1.9;
            DoubleFunction<Vec3> path = u -> from.add(f.scale(l * u * grow)).add(x.scale(.15 * Math.sin(ph + u * l * 2.6))).add(0, .05 + .07 * Math.abs(Math.sin(ph * .7 + u * l * 3.1)), 0);
            p.ink(i == 0 ? Ramp.BARK : Ramp.MOSS, 1, 1 - fade).place(light).seed(seed + i);
            double thick = .052 - .010 * i;
            p.root(path, u -> thick, 5);
        }
        Vec3 tip = from.lerp(to, chance(seed, 2));
        p.ink(Ramp.MOSS, 1, 1 - fade).place(light).seed(seed);
        p.spike(tip, tip.add(x.scale(chance(seed, 3) - .5)).add(0, .26 * grow, 0), .035);
        if (chance(seed, 5) > .4) p.board(Sink.SMOKE, Cell.LEAF, (int) Math.floorMod(seed, 8L), tip.add(0, .17 * grow, 0), .15, seed);
        if (t < 13) {
            p.ink(Ramp.BARK).place(light);
            CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, from.lerp(to, .5), UP, .9, 4, 1.2, t, 12, .055, .9, seed);
        }
    }

    /** Skill 5 when it reaches the target: the vines burst out of the floor and tear it open under the throw. */
    public static void uproot(Pen p, Vec3 floor, double light, double t, double life, long seed) {
        double up = out(t / 5) * (1 - ease(span(t, life - 16, life - 2))), fade = span(t, life - 12, life);
        p.ink(Ramp.BARK, 1, fade).seed(seed + 2);
        p.floor(Cell.CRACK_1, 0, floor, 2.1 * out(t / 4), seed % 5);
        if (t < 11) {
            p.ink(Ramp.MOSS, 1, ease(t / 11)).seed(seed + 5);
            p.ring(floor.add(0, .08, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .5 + 2.3 * out(t / 10), .30 * (1 - t / 12));
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.TAU / 8 + .4 * chance(seed, i), h = (i % 2 == 0 ? 2.5 : 1.5) * (.8 + .4 * chance(seed, i + 8)) * up, lean = i % 2 == 0 ? .34 : .95;
            if (h < .05) continue;
            Vec3 o = floor.add(polar(a, .30, -.10));
            double sway = .10 * Math.sin(t * .22 + i);
            DoubleFunction<Vec3> vine = u -> o.add(polar(a + sway * u + .8 * u * u, lean * Math.sin(u * 2.3) * Math.min(1, up * 1.2), h * Math.sin(u * 1.85)));
            p.ink(i % 2 == 0 ? Ramp.MOSS : Ramp.BARK, 1, fade).place(Math.max(light, .45)).seed(seed + i);
            p.root(vine, u -> .13 * (1.04 - u), 10);
            for (int j = 1; j < 4; j++) {
                Vec3 q = vine.apply(j / 4.0);
                p.ink(Ramp.MOSS, 1, fade).place(Math.max(light, .45));
                p.board(Sink.SMOKE, Cell.LEAF, (int) Math.floorMod(seed + j * 3 + i, 8L), q.add(polar(a + j, .12, .04)), .17 * up, j + i);
            }
        }
        p.ink(Ramp.BARK).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, floor.add(0, .1, 0), UP, .75, 24, 4.4, t, 22, .12, 1.0, seed);
        p.ink(Ramp.MOSS).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.LEAF, floor.add(0, .3, 0), UP, .9, 16, 3.4, t, 26, .11, .55, seed + 3);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(floor, 1.5, 11, .46, t / 19, seed);
    }

    /** Skill 5 on the target, and the briars of the awakened third skill: coils with thorns that climb the body. */
    public static void coil(Pen p, Vec3 feet, double width, double height, boolean thorns, double light, double t, double fade, long seed) {
        double grow = out(t / 9), r = width * .5 + .17, squeeze = .05 * Math.sin(t * .35);
        for (int i = 0; i < (thorns ? 4 : 3); i++) {
            double top = height * (.88 - .10 * (i % 3)), a0 = i * Math.TAU / (thorns ? 4 : 3), turn = (i % 2 == 0 ? 1 : -1) * (3.9 + .5 * i);
            DoubleFunction<Vec3> path = u -> feet.add(polar(a0 + turn * u * grow, r * (1.35 - .45 * u) + squeeze, 0)).add(0, top * u * grow - .05, 0);
            p.ink(i % 2 == 0 ? Ramp.BARK : Ramp.MOSS, 1, 1 - fade).place(light).seed(seed + i);
            p.root(path, u -> .075 * (1 - .72 * u), 13);
            for (int j = 1; j < (thorns ? 7 : 4); j++) {
                Vec3 o = path.apply(j / (thorns ? 7.0 : 4.0)), n = flat(o.subtract(feet.add(0, 0, 1e-4)));
                p.ink(thorns ? Ramp.RUST : Ramp.MOSS, 1, 1 - fade).place(light).seed(seed + i * 9 + j);
                if (thorns) p.spike(o, o.add(n.scale(.26 * grow)).add(0, .10, 0), .040);
                else p.board(Sink.SMOKE, Cell.LEAF, (int) Math.floorMod(seed + j * 3 + i, 8L), o.add(n.scale(.10)), .15 * grow, j);
            }
        }
        if (!thorns) {
            p.ink(Ramp.MOSS, .8, 1 - fade).seed(seed);
            p.floor(Cell.SEAL_ROOTS, 0, feet, 1.5 * grow, t * .02);
        } else if (t % 60 < 8) {
            p.ink(Ramp.BLOOD, 1, (t % 60) / 8).seed(seed);
            p.ring(feet.add(0, height * .5, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), r + .35, .14);
        }
    }

    /** Skill 6: the floor swallows the target. */
    public static void grave(Pen p, Vec3 floor, double light, double t, double fade, long seed) {
        double open = out(t / 6), hot = 1 - ease((t - 8) / 26);
        p.ink(Ramp.SOOT, 1, 1 - fade).seed(seed);
        p.floor(Cell.SPLAT, 1, floor.add(0, .01, 0), 1.55 * open, seed);
        p.ink(Ramp.BARK, 1, ease(span(t, 20, 60)) * .9 + .1 * (1 - fade)).seed(seed + 2);
        p.floor(Cell.CRACK_1, 0, floor, 2.5 * open, seed % 5);
        // The seal burns while the earth closes, then only its embers stay.
        p.ink(Ramp.BLOOD, .55 + .45 * hot, 1 - fade * open).seed(seed + 4);
        p.floor(Cell.SEAL_ROOTS, 0, floor.add(0, .02, 0), 1.95 * open, t * .02);
        if (t < 14) {
            p.ink(Ramp.RUST, 1, ease(t / 14)).seed(seed + 5);
            p.ring(floor.add(0, .08, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .6 + 2.4 * out(t / 13), .34 * (1 - t / 15));
        }
        p.ink(Ramp.BARK).place(light);
        CombatFx.bits(p, Sink.SMOKE, Cell.ROCK, floor.add(0, .1, 0), UP, .8, 26, 3.2, t, 22, .13, 1.0, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(floor, 1.9, 14, .50, t / 20, seed);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.TAU / 9 + .3 * chance(seed, i), h = (.95 + .75 * chance(seed, i + 8)) * open * fade, sway = .06 * Math.sin(t * .13 + i);
            Vec3 o = floor.add(polar(a, .98, -.08));
            DoubleFunction<Vec3> claw = u -> o.add(polar(a + sway * u, -.78 * u * u * open, h * Math.sin(u * 1.95)));
            p.ink(Ramp.BARK, 1, 1 - fade).place(Math.max(light, .5)).seed(seed + i);
            p.root(claw, u -> .115 * (1.06 - u), 7);
            Vec3 tip = claw.apply(1);
            p.ink(Ramp.BLOOD, 1, 1 - fade);
            p.board(Cell.TWINKLE, (int) (t * .3 + i) % 6, tip, .10, 0);
        }
        p.ink(Ramp.SOUL, .85);
        for (int i = 0; i < 5; i++) {
            double c = (t * .02 + i / 5.0) % 1;
            Vec3 at = floor.add(polar(i * 2.4 + t * .04, .7 - .3 * c, .1 + 1.7 * c));
            p.board(Cell.PUFF_2, frame(Cell.PUFF_2, c), at, (.10 + .16 * c) * fade, 0);
        }
    }

    /** Flowers of the entrance and of the end of a burial: petals that rise and fall. */
    public static void petals(Pen p, Vec3 at, double r, int count, double light, double t, double life, long seed) {
        for (int i = 0; i < count; i++) {
            double own = t / (life * (.6 + .4 * chance(seed, i)));
            if (own >= 1) continue;
            double a = i * 2.4 + t * .05, q = r * (.35 + .65 * chance(seed, i + 40)) * (.4 + .6 * out(own * 1.5));
            p.ink(i % 5 == 0 ? Ramp.GOLD : i % 3 == 0 ? Ramp.FLESH : Ramp.BLOOD, 1, span(own, .75, 1)).place(light);
            p.board(Sink.SMOKE, Cell.PETAL, (int) (t * .4 + i) & 7, at.add(polar(a, q, .1 + 1.9 * Math.sin(Math.PI * Math.pow(own, .7)) * (.5 + .5 * chance(seed, i + 80)))), .105, i + t * .05);
        }
    }

    /** Dark smoke of the seventh skill and of the scarecrows, with something looking out of it. */
    public static void shade(Pen p, Vec3 at, boolean moss, double light, double t, double life, long seed) {
        p.ink(moss ? Ramp.ROT : Ramp.SOOT).place(light);
        p.smoke(at, .65, 1.1, 7, .50, t / life, seed);
        if (moss) return;
        p.ink(Ramp.SOUL);
        for (int i = 0; i < 4; i++) {
            double own = t / life + i * .06;
            if (own < 1) p.board(Cell.TWINKLE, frame(Cell.TWINKLE, own), at.add(polar(i * 1.7 + t * .1, .45, .3 + own * 1.4)), .15, 0);
        }
    }

    /** Pale fire of a soul around a scarecrow that stands guard. */
    public static void soul(Pen p, Vec3 feet, int level, double t, long seed) {
        p.ink(Ramp.SOUL, .85);
        for (int i = 0; i < 2 + Math.min(4, level); i++) {
            double a = t * .09 + i * Math.TAU / (2 + Math.min(4, level)), h = 1.15 + .45 * Math.sin(t * .07 + i * 2);
            Vec3 o = feet.add(polar(a, .62, h));
            p.board(Cell.FLAME_1, p.loop(Cell.FLAME_1, .5, i * 3), o, .17, 0);
        }
        p.ink(Ramp.SOUL, .55).seed(seed);
        p.floor(Cell.SEAL_ROOTS, 0, feet, .85, -t * .03);
    }

    /** Smoke that rolls over the outside of the fog. */
    public static void plume(Pen p, Vec3 at, double size, double t, int i, double opacity) {
        Cell c = switch (i & 3) { case 0 -> Cell.PUFF_0; case 1 -> Cell.PUFF_1; case 2 -> Cell.PUFF_2; default -> Cell.PUFF_3; };
        p.board(Sink.SMOKE, c, 2 + (int) Math.floorMod((long) (t * .05 + i * .7), 3L), at, size, .5 * Math.sin(i * 1.3 + t * .012));
    }

    /** Red mark on the target that is being aimed at, and the claws of the grapple. */
    public static void grip(Pen p, Vec3 chest, Vec3 heading, double t, long seed) {
        Vec3 d = flat(heading), x = side(d);
        for (int i = 0; i < 3; i++) {
            double c = (t * .11 + i / 3.0) % 1;
            p.ink(Ramp.RUST, 1, c).seed(seed + i);
            p.ring(chest.subtract(d.scale(c * 1.4)), x, UP, .45 + .5 * c, .12 * (1 - c) + .02, .2);
        }
        p.ink(Ramp.BLOOD).place(.85);
        CombatFx.bits(p, Sink.SMOKE, Cell.DROP, chest, d.scale(-1).add(0, .4, 0), .8, 6, 1.4, t % 9, 9, .05, 1, seed + (long) (t / 9));
    }

    /** One tick of the charge: torn air beside the body, earth and leaves thrown up by the feet. */
    public static void rush(Pen p, Vec3 from, Vec3 to, boolean awakened, double light, double t, long seed) {
        Vec3 d = to.subtract(from).normalize(), x = side(d);
        p.ink(awakened ? Ramp.BLOOD : Ramp.RUST, .9);
        for (int i = 0; i < 3; i++) {
            double own = t / (5 + 3 * chance(seed, i));
            if (own >= 1) continue;
            double w = (chance(seed, i + 4) - .5) * 1.5, h = .25 + 1.5 * chance(seed, i + 8);
            Vec3 at = to.add(x.scale(w + Math.signum(w) * .22)).add(0, h, 0);
            p.streak(at.subtract(d.scale(1.5 * (1 - own * .5))), at.subtract(d.scale(1.4 * own)), .022 * (1 - own));
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(from.add(x.scale(.18 * ((seed & 1) == 0 ? 1 : -1))), .55, 3, .30, t / 13, seed);
        p.ink(Ramp.LEAFY).place(light);
        for (int i = 0; i < 2; i++) {
            double own = t / (12 + 5 * chance(seed, i + 20));
            if (own >= 1) continue;
            Vec3 at = from.add(x.scale((chance(seed, i + 24) - .5) * (.6 + own))).subtract(d.scale(.5 * own)).add(0, .1 + 2.2 * own * (1 - own) * (.6 + chance(seed, i + 28)), 0);
            p.board(Cell.LEAF, (int) (t * .8) + i * 3 & 7, at, .085, 0);
        }
    }
}
