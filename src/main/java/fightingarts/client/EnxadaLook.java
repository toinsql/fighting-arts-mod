package fightingarts.client;

import fightingarts.StyleBoss;
import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Akker: briars, crows, straw, and the thing in the field. */
final class EnxadaLook extends MasterLook {
    EnxadaLook() { super(Cell.SEAL_ROOTS, Ramp.RUST, Ramp.GOLD, Ramp.BLOOD); }

    @Override void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        double up = out((t - warn + 1) / 4) * (1 - ease(span(t, warn + stay, warn + stay + 8)));
        if (kind == 1) {
            // One of the others, small and old.
            double k = out(t / warn) * (1 - ease(span(t, warn + stay, warn + stay + 8)));
            if (k > .02) figure(p, at.add(0, -2.4 * (1 - k), 0), .5, Math.atan2(-at.z, -at.x) + .2 * Math.sin(seed), light, t, new Act("erguer", 1, 0, t), false, false, seed);
            return;
        }
        if (t < warn) {
            // The sand trembles before it opens.
            p.ink(Ramp.BARK, span(t, 0, 4)).seed(seed);
            p.floor(Cell.CRACK_0, 0, at, size * .9 * (t / warn), seed % 6);
        }
        if (up <= .02) return;
        for (int i = 0; i < 9; i++) {
            double a = i * Math.TAU / 9 + chance(seed, i), r = size * (.15 + .75 * chance(seed, i + 20)), h = (1.2 + 1.5 * chance(seed, i + 40)) * up;
            Vec3 o = at.add(polar(a, r, -.1)), tip = o.add(polar(a, .7 * h * (chance(seed, i + 60) - .35), h));
            p.ink(i % 3 == 0 ? Ramp.BARK : i % 3 == 1 ? Ramp.MOSS : Ramp.BLOOD).place(Math.max(.4, light)).seed(seed + i);
            p.spike(o, tip, .17);
            p.spike(o.lerp(tip, .45), o.lerp(tip, .6).add(polar(a + 1.6, .4 * up, 0)), .06);
            p.spike(o.lerp(tip, .3), o.lerp(tip, .5).add(polar(a - 1.4, .35 * up, 0)), .06);
        }
        if (t - warn < 18) {
            p.ink(Ramp.BARK).place(light);
            CombatFx.bits(p, Pen.Sink.SMOKE, Cell.ROCK, at, UP, .8, 12, 3.4, Math.max(0, t - warn), 20, .1, 1, seed);
        }
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 d = to.subtract(from), dir = flat(d), s = side(dir);
        double length = d.horizontalDistance();
        for (double x = .6; x < length; x += 2.1) {
            // The row comes up from the near end to the far one.
            double own = t - x * .12;
            if (own > 0) EnxadaFx.briars(p, from.add(dir.scale(x)), s, half * .9, light, own, seed + (long) (x * 10));
        }
        p.ink(Ramp.RUST, 1 - span(t, 4, 16)).seed(seed);
        p.scratch(from.add(0, .06, 0), to.add(0, .06, 0), s.scale(half * .5), false);
        p.ink(Ramp.DUSTY).place(light);
        for (double x = 1; x < length; x += 3.4) p.dust(from.add(dir.scale(x)), .8, 2, .5, t / 22, seed + (long) x);
    }

    @Override void wave(Pen p, Vec3 mid, Vec3 d, Vec3 s, double half, double t, double fade, long seed) { EnxadaFx.wave(p, mid.add(0, .5, 0), d, s, half, .8, t, seed); }

    /** A crow: two wings, a beak and bad intentions. */
    @Override void trail(Pen p, int kind, List<Vec3> path, double size, double gone, double t, long seed) {
        Vec3 at = path.getLast(), from = path.get(Math.max(0, path.size() - 3));
        Vec3 d = at.subtract(from).lengthSqr() < 1e-5 ? new Vec3(0, 0, 1) : at.subtract(from).normalize(), s = side(d), up = s.cross(d);
        if (gone > 0) {
            p.ink(Ramp.SOOT, 1, gone);
            for (int i = 0; i < 9; i++) p.board(Pen.Sink.SMOKE, Cell.FEATHER, i & 7, at.add(polar(i * 2.4, .2 + 1.3 * out(gone), .5 * chance(seed, i) - gone)), .2, i + gone * 3);
            return;
        }
        double flap = Math.sin(t * 1.15) * .75;
        p.ink(Ramp.SOOT).place(.75).seed(seed);
        p.box(at, s.scale(.13), up.scale(.12), d.scale(.3));
        p.spike(at.add(d.scale(.25)).add(up.scale(.06)), at.add(d.scale(.62)), .07);
        p.spike(at.subtract(d.scale(.2)), at.subtract(d.scale(.75)), .15);
        for (int i = -1; i <= 1; i += 2) {
            Vec3 w = s.scale(i * Math.cos(flap)).add(up.scale(Math.sin(flap))), tip = s.scale(i * Math.cos(flap * 1.7)).add(up.scale(Math.sin(flap * 1.7)));
            Vec3 a = at.add(w.scale(.1)), b = at.add(w.scale(.52)), c = b.add(tip.scale(.5)).subtract(d.scale(.25)), n = up;
            p.slab(a.add(d.scale(.16)), b.add(d.scale(.2)), b.subtract(d.scale(.3)), a.subtract(d.scale(.2)), n);
            p.slab(b.add(d.scale(.2)), c.add(d.scale(.05)), c.subtract(d.scale(.2)), b.subtract(d.scale(.3)), n);
        }
        p.ink(Ramp.PARRY);
        for (int i = -1; i <= 1; i += 2) p.board(Cell.GLOW, 0, at.add(d.scale(.3)).add(s.scale(.09 * i)).add(up.scale(.09)), .09, 0);
        p.ink(Ramp.PARRY, .5);
        for (int i = Math.max(1, path.size() - 7); i < path.size(); i++) p.streak(path.get(i - 1), path.get(i), .05);
    }

    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        double a = Math.min(span(t, 0, 14), 1 - span(t, life - 20, life));
        for (int i = 0; i < 46; i++) {
            double w = i * 2.4 + t * .004 * (i % 2 == 0 ? 1 : -1), q = r * Math.sqrt((i + .5) / 46);
            p.ink(i % 4 == 0 ? Ramp.ROT : Ramp.SOOT, a * .5).place(light);
            EnxadaFx.plume(p, at.add(polar(w, q, .4 + .6 * chance(seed, i))), 1.7 + chance(seed, i + 50), t, i, a * .5);
        }
    }

    @Override void arm(Pen p, Vec3 at, Vec3 d, double length, double half, double way, boolean high, double t, double fade, double light, long seed) {
        Vec3 o = at.add(0, .45, 0), ahead = new Vec3(-d.z, 0, d.x).scale(way);
        p.ink(Ramp.BARK).place(Math.max(.5, light)).seed(seed);
        p.root(k -> o.add(d.scale(length * k * fade)), k -> .2, 10);
        p.ink(Ramp.STEEL).place(.9);
        Vec3 tip = o.add(d.scale(length * fade));
        p.root(k -> tip.add(ahead.scale(3.2 * k)).subtract(d.scale(2.2 * k * k)), k -> .3 * (1.05 - k), 7);
        for (int i = 1; i < 6; i++) {
            p.ink(i % 2 == 0 ? Ramp.BLOOD : Ramp.RUST, fade * (1 - i / 6.)).seed(seed + i);
            Vec3 b = ahead.scale(-i * .55);
            p.streak(o.add(d.scale(2)).add(b.scale(.3)), o.add(d.scale(length)).add(b), .22);
        }
        p.ink(Ramp.CRIMSON, fade);
        p.scratch(at.add(0, .07, 0), at.add(d.scale(length)).add(0, .07, 0), ahead.scale(.1), true);
    }

    @Override int spirits() { return -1; }

    @Override void body(Pen p, StyleBoss b, Vec3 feet, double now, double light, Act act) {
        double yaw = Math.toRadians(b.getPreciseBodyRotation(p.partial()) + 90);
        boolean weak = b.state() == StyleBoss.BROKEN;
        figure(p, feet, b.getScale() / 2.4, yaw, Math.max(.35, light), now, weak ? new Act("kneel", 1, 0, act.t()) : act, b.phase() > 1, b.hurtTime > 6, b.getId());
    }

    /** yaw is the angle of its face. */
    private static void figure(Pen p, Vec3 feet, double u, double yaw, double light, double now, Act act, boolean awake, boolean hurt, long seed) {
        double lift = act.lift(), swing = 0, high = 0, lean = .06 * Math.sin(now * .05), bounce = 0, squat = 0, open = 0;
        boolean odd = false;
        switch (act.name()) {
            case "ceifar", "colher" -> { swing = act.after() > 0 ? 2.3 - 1.0 * ease(act.after()) : -1.5 * ease(act.wind()); lean = -.15; }
            case "cravar" -> { high = act.after() > 0 ? -1 : 1.25 * ease(act.wind()); lean = act.after() > 0 ? .5 * (1 - ease(span(act.after(), .6, 1))) : -.3 * ease(act.wind()); }
            case "erguer", "despertar", "sumir" -> { high = .9 * ease(Math.min(1, act.t() / 12)); open = high; lean = -.12; }
            case "pular" -> { squat = act.after() > 0 ? .6 * (1 - act.after()) : act.wind() < .2 ? .5 * act.wind() / .2 : 0; lean = act.wind() > .2 && act.after() == 0 ? .25 : 0; high = .8 * Math.sin(Math.PI * act.wind()); }
            case "girar" -> { yaw += act.wind() < 1 ? -ease(act.wind()) * 1.2 : act.t() * .34; open = ease(act.wind()); }
            case "repelir" -> { squat = act.after() > 0 ? 0 : .5 * ease(act.wind()); open = act.after() > 0 ? 1 : 0; }
            case "kneel" -> { squat = 1.15 * ease(Math.min(1, act.t() / 7)); lean = .55 * ease(Math.min(1, act.t() / 7)); high = -.9; }
            default -> bounce = Math.abs(Math.sin(now * .22)) * .12;
        }
        yaw -= swing;
        Vec3 f = new Vec3(Math.cos(yaw), 0, Math.sin(yaw)), s = new Vec3(-f.z, 0, f.x);
        Vec3 up = UP.add(f.scale(lean)).add(s.scale(.05 * Math.sin(now * .04 + seed))).normalize(), fw = s.cross(up).normalize().scale(-1);
        if (fw.dot(f) < 0) fw = fw.scale(-1);
        Vec3 o = feet.add(0, bounce * u, 0), front = fw;
        double hip = (1.75 - squat) * u;
        Vec3 waist = o.add(up.scale(hip));
        java.util.function.BiFunction<Ramp, Double, Pen> ink = (r, l) -> p.ink(hurt ? Ramp.CRIMSON : r).place(hurt ? 1 : Math.max(l, .2)).seed(seed);
        // The one leg, older than the coat.
        ink.apply(Ramp.BARK, light);
        p.root(k -> o.lerp(waist.add(up.scale(1.9 * u)), k).add(s.scale(.06 * u * Math.sin(k * 9))), k -> (.2 - .04 * k) * u, 7);
        for (int i = 0; i < 5; i++) p.spike(o.add(up.scale(.25 * u)), o.add(polar(i * 1.257 + .4, .75 * u, -.05)), .09 * u);
        // Coat with torn ends.
        ink.apply(Ramp.ROT, light);
        Vec3 chest = waist.add(up.scale(1.05 * u));
        p.box(chest, s.scale(.62 * u), up.scale(.85 * u), front.scale(.36 * u));
        ink.apply(Ramp.RUST, light * .9);
        p.box(waist.add(up.scale(.35 * u)), s.scale(.66 * u), up.scale(.1 * u), front.scale(.4 * u));
        for (int i = 0; i < 12; i++) {
            double a = i * Math.TAU / 12, w = .24 * u, flow = .14 * Math.sin(now * .13 + i * 1.7);
            Vec3 dir = s.scale(Math.cos(a) * .6 * u).add(front.scale(Math.sin(a) * .36 * u)), out = dir.normalize(), side = out.cross(up).normalize();
            Vec3 top = waist.add(up.scale(.3 * u)).add(dir), low = top.subtract(up.scale((.9 + .55 * chance(seed, i)) * u)).add(out.scale((.3 + flow) * u));
            ink.apply(i % 3 == 0 ? Ramp.BARK : Ramp.ROT, light * .85);
            p.slab(top.add(side.scale(w)), top.subtract(side.scale(w)), low.subtract(side.scale(w * .55)), low.add(side.scale(w * .55)), out);
        }
        // Straw at the neck, and the heart that shows through the seams.
        ink.apply(Ramp.GOLD, light);
        Vec3 neck = chest.add(up.scale(.85 * u));
        for (int i = 0; i < 10; i++) { double a = i * .628; Vec3 d = s.scale(Math.cos(a)).add(front.scale(Math.sin(a))); p.spike(neck.add(d.scale(.2 * u)), neck.add(d.scale(.75 * u)).subtract(up.scale((.1 + .2 * chance(seed, i)) * u)), .07 * u); }
        p.ink(awake ? Ramp.SOUL : Ramp.BLOOD, .6 + .4 * Math.sin(now * .2)).seed(seed);
        Vec3 heart = chest.add(front.scale(.38 * u)).add(up.scale(.15 * u));
        p.board(Cell.GLOW, 0, heart, .5 * u, 0);
        for (int i = -1; i <= 1; i++) p.scratch(heart.add(s.scale((.18 * i - .1) * u)).add(up.scale(.3 * u)), heart.add(s.scale((.18 * i + .1) * u)).subtract(up.scale(.3 * u)), s.scale(.03 * u), true);
        // Arms of wood: the right one keeps the tool, the left one only points.
        Vec3 shoulder = chest.add(up.scale(.6 * u));
        Vec3 reach = swing != 0 ? front.scale(.9).add(s.scale(.35)) : s.scale(.95 - .5 * Math.abs(high)).add(up.scale(high * .9 - .15)).add(front.scale(.35 + (high < 0 ? .6 : 0)));
        Vec3 other = swing != 0 ? front.scale(.7).subtract(s.scale(.6)) : s.scale(-.95 + .35 * Math.abs(high) * (open > 0 ? 1 : 0)).add(up.scale(open * .95 - .12 + .06 * Math.sin(now * .09))).add(front.scale(.15));
        Vec3 right = arm(p, ink, shoulder.add(s.scale(.55 * u)), reach.normalize(), up, u, light, now, seed);
        arm(p, ink, shoulder.subtract(s.scale(.55 * u)), other.normalize(), up, u, light, now, seed + 5);
        Vec3 along = swing != 0 ? front.scale(.95).add(up.scale(-.28)).add(s.scale(.2)) : high > .2 ? up.add(front.scale(-.25 * high)).add(s.scale(.15)) : high < 0 ? front.add(up.scale(-.35)) : up.scale(.96).add(s.scale(.22));
        Vec3 edge = swing != 0 ? s : front;
        tool(p, ink, right, along.normalize(), edge, u, light, now, awake);
        // A sack with a face.
        double nod = act.is("kneel") ? .5 : .1 * Math.sin(now * .06 + 1);
        Vec3 hu = up.add(front.scale(nod)).add(s.scale(.13 * Math.sin(now * .05))).normalize(), hf = front.subtract(hu.scale(front.dot(hu))).normalize(), hs = hf.cross(hu).normalize();
        Vec3 head = neck.add(hu.scale(.52 * u));
        ink.apply(Ramp.WEB, light);
        p.box(head, hs.scale(.42 * u), hu.scale(.46 * u), hf.scale(.4 * u));
        ink.apply(Ramp.BARK, light);
        Vec3 face = head.add(hf.scale(.41 * u));
        for (int i = -3; i <= 3; i++) p.scratch(face.add(hs.scale(.085 * i * u)).subtract(hu.scale((.12 + .03 * Math.abs(i)) * u)), face.add(hs.scale((.085 * i + .02) * u)).subtract(hu.scale((.27 - .02 * Math.abs(i)) * u)), hs.scale(.014 * u), false);
        p.scratch(face.subtract(hs.scale(.3 * u)).subtract(hu.scale(.16 * u)), face.add(hs.scale(.3 * u)).subtract(hu.scale(.16 * u)), hu.scale(.018 * u), false);
        for (int i = -1; i <= 1; i += 2) {
            Vec3 eye = face.add(hs.scale(.19 * i * u)).add(hu.scale(.1 * u)).add(hf.scale(.02 * u));
            p.ink(Ramp.INK).place(.3);
            p.plane(Pen.Sink.SMOKE, Cell.SPLAT, 1, eye, hs.scale(.2 * u), hu.scale(.2 * u));
            p.ink(awake ? Ramp.SOUL : Ramp.CRIMSON);
            p.board(Cell.GLOW, 0, eye.add(hf.scale(.05 * u)), (.22 + .04 * Math.sin(now * .3)) * u, 0);
            p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .3, i), eye.add(hf.scale(.06 * u)), .16 * u, 0);
            if (awake) p.streak(eye.add(hu.scale(.5 * u)).add(hs.scale(.35 * i * u)).subtract(hf.scale(.35 * u)), eye, .05 * u);
        }
        ink.apply(Ramp.DUSTY, light * .8);
        Vec3 crown = head.add(hu.scale(.46 * u));
        p.box(crown, hs.scale(.95 * u), hu.scale(.045 * u), hf.scale(.85 * u));
        p.box(crown.add(hu.scale(.2 * u)), hs.scale(.44 * u), hu.scale(.2 * u), hf.scale(.42 * u));
        p.spike(crown.add(hu.scale(.36 * u)), crown.add(hu.scale(1.15 * u)).subtract(hf.scale(.4 * u)), .5 * u);
        ink.apply(Ramp.BLOOD, light);
        p.box(crown.add(hu.scale(.1 * u)), hs.scale(.46 * u), hu.scale(.06 * u), hf.scale(.44 * u));
        if (awake) {
            EnxadaFx.soul(p, feet, 4, now, seed);
            for (int i = 0; i < 6; i++) {
                double a = now * .06 + i * Math.TAU / 6;
                p.ink(Ramp.SOUL, .9);
                p.board(Cell.FLAME_1, p.loop(Cell.FLAME_1, .5, i * 3), feet.add(polar(a, 1.9 * u, (1.6 + 1.1 * Math.sin(now * .05 + i * 1.3)) * u)), .34 * u, 0);
            }
        }
    }

    private static Vec3 arm(Pen p, java.util.function.BiFunction<Ramp, Double, Pen> ink, Vec3 from, Vec3 d, Vec3 up, double u, double light, double now, long seed) {
        Vec3 bend = up.scale(-.18 * u), hand = from.add(d.scale(1.75 * u));
        ink.apply(Ramp.BARK, light);
        p.root(k -> from.add(d.scale(1.75 * u * k)).add(bend.scale(Math.sin(k * Math.PI))), k -> (.13 - .04 * k) * u, 6);
        Vec3 s = d.cross(up).normalize(), v = s.cross(d);
        ink.apply(Ramp.ROT, light * .95);
        p.box(from.add(d.scale(.5 * u)).add(bend.scale(.5)), d.scale(.58 * u), v.scale(.24 * u), s.scale(.24 * u));
        ink.apply(Ramp.ROT, light * .8);
        for (int i = 0; i < 4; i++) {
            Vec3 top = from.add(d.scale((.25 + .25 * i) * u)).add(bend.scale(.6));
            Vec3 low = top.subtract(UP.scale((.6 + .5 * chance(seed, i)) * u)).add(s.scale(.12 * u * Math.sin(now * .14 + i)));
            p.slab(top.add(d.scale(.13 * u)), top.subtract(d.scale(.13 * u)), low.subtract(d.scale(.05 * u)), low.add(d.scale(.05 * u)), s);
        }
        ink.apply(Ramp.GOLD, light);
        for (int i = 0; i < 6; i++) p.spike(hand.subtract(d.scale(.1 * u)), hand.add(d.scale(.5 * u)).add(v.scale((chance(seed, i) - .5) * .6 * u)).add(s.scale((chance(seed, i + 9) - .5) * .6 * u)), .06 * u);
        return hand;
    }

    private static void tool(Pen p, java.util.function.BiFunction<Ramp, Double, Pen> ink, Vec3 grip, Vec3 t, Vec3 edge, double u, double light, double now, boolean awake) {
        Vec3 low = grip.subtract(t.scale(1.5 * u)), tip = grip.add(t.scale(3.1 * u)), e = edge.subtract(t.scale(edge.dot(t))).normalize();
        ink.apply(Ramp.BARK, light);
        p.root(k -> low.lerp(tip, k), k -> .085 * u, 5);
        ink.apply(Ramp.BLOOD, light);
        for (int i = 0; i < 4; i++) { Vec3 o = tip.subtract(t.scale((.2 + .16 * i) * u)); p.box(o, e.scale(.12 * u), t.scale(.05 * u), e.cross(t).scale(.12 * u)); }
        ink.apply(Ramp.STEEL, Math.max(light, .7));
        Vec3 n = e.cross(t).normalize();
        Vec3 last = tip, lastIn = tip.subtract(t.scale(.42 * u));
        for (int i = 1; i <= 7; i++) {
            double k = i / 7.;
            Vec3 o = tip.add(e.scale(2.5 * u * k)).subtract(t.scale(1.5 * u * k * k)).add(t.scale(.35 * u * Math.sin(k * Math.PI)));
            Vec3 in = o.subtract(t.scale(.42 * u * (1 - k) + .01));
            p.slab(last, o, in, lastIn, n);
            last = o;
            lastIn = in;
        }
        p.ink(awake ? Ramp.SOUL : Ramp.BLOOD, .9);
        Vec3 a = tip;
        for (int i = 1; i <= 7; i++) {
            double k = i / 7.;
            Vec3 o = tip.add(e.scale(2.5 * u * k)).subtract(t.scale(1.5 * u * k * k + .42 * u * (1 - k))).add(t.scale(.35 * u * Math.sin(k * Math.PI)));
            if (i > 1) p.streak(a, o, .035 * u);
            a = o;
        }
    }
}
