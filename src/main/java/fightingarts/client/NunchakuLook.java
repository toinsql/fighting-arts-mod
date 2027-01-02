package fightingarts.client;

import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** Nunchaku: everybody who ever fought here is still around, and they like her. */
final class NunchakuLook extends MasterLook {
    private static final int[] BLOW = {2, 2, 4};

    NunchakuLook() { super(Cell.SEAL_BLADES, Ramp.SOUL, Ramp.PEARL, Ramp.WHITE); }

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize(), s = side(d), n = s.cross(d);
        double r = size * (1 + Math.min(.6, t * .05)), tilt = .25 * Math.sin(seed);
        Vec3 x = s.scale(Math.cos(tilt)).add(n.scale(Math.sin(tilt)));
        for (int i = 0; i < 3; i++) {
            p.ink(ink[i]).seed(seed + i);
            p.slash(at.add(n.scale(.05 * i)), turn(x, d, t * 1.1 + i * 2.1), turn(x, d, t * 1.1 + i * 2.1 + Math.PI / 2), r * (1.1 - .12 * i), 0, 2.4, .32, .33);
        }
        p.ink(Ramp.SOUL, .9).seed(seed);
        p.ring(at, x, d, r, .16);
        p.ink(Ramp.PARRY);
        p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .5, 0), at, .5, t * .2);
        // Two sticks and a chain, so fast that they are a wheel.
        for (int i = 0; i < 2; i++) { Vec3 v = turn(x, d, t * 2.3 + i * Math.PI); p.ink(Ramp.WHITE).seed(seed); p.box(at.add(v.scale(r * .55)), v.scale(r * .32), n.scale(.06), v.cross(n).scale(.06)); }
        for (int i = 1; i < 4; i++) { p.ink(Ramp.PEARL, .5 * (1 - i / 4.)); p.ring(at.subtract(way.scale(i * 1.3)), x, d, r * (1 - .1 * i), .06); }
    }

    @Override void trail(Pen p, int kind, List<Vec3> path, double size, double gone, double t, long seed) {
        Vec3 at = path.getLast(), from = path.get(Math.max(0, path.size() - 3));
        NunchakuFx.wisp(p, at, at.subtract(from), size, true, 1, gone, seed);
        for (int i = Math.max(1, path.size() - 12); i < path.size(); i++) { p.ink(i % 2 == 0 ? Ramp.SOUL : Ramp.PEARL, .5 * (1 - gone)); p.streak(path.get(i - 1), path.get(i), .05); }
    }

    /** The foot of somebody for whom this place is a doormat. */
    private static void foot(Pen p, Vec3 at, Vec3 f, double u, double high, double squash, double gone, long seed) {
        Vec3 s = side(f), o = at.add(0, high, 0);
        for (int i = 0; i < 7; i++) {
            double y = (1.5 + i * 1.5) * u;
            p.ink(i % 2 == 0 ? Ramp.SOUL : Ramp.PEARL, .93, Math.min(1, gone + Math.max(0, i - 2) * .16)).seed(seed + i);
            p.box(o.add(f.scale(-.75 * u)).add(0, (y + .75 * u) * squash, 0), s.scale((1.2 + .08 * i) * u), UP.scale(.76 * u * squash), f.scale((1.2 + .08 * i) * u));
        }
        p.ink(Ramp.SOUL, .95, gone).seed(seed + 9);
        p.box(o.add(f.scale(.25 * u)).add(0, .85 * u * squash, 0), s.scale(1.42 * u / squash), UP.scale(.75 * u * squash), f.scale(2.5 * u));
        p.ink(Ramp.WHITE, .95, gone).seed(seed + 10);
        p.box(o.add(f.scale(.25 * u)).add(0, .14 * u, 0), s.scale(1.55 * u), UP.scale(.17 * u), f.scale(2.68 * u));
        for (int i = -1; i <= 1; i++) p.box(o.add(f.scale(1.9 * u)).add(s.scale(i * .85 * u)).add(0, 1.1 * u * squash, 0), s.scale(.3 * u), UP.scale(.55 * u * squash), f.scale(.72 * u));
    }

    @Override void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        if (kind == 1) { worm(p, at, size, t, warn, stay, light, seed); return; }
        Vec3 mid = MasterFx.middle(), f = mid == null || at.distanceToSqr(mid) < 1 ? new Vec3(0, 0, 1) : flat(at.subtract(mid).yRot(1.2f));
        double after = t - warn, k = Math.clamp(t / warn, 0, 1), u = size / 2.7;
        if (after < 0) {
            p.ink(Ramp.INK, .75 * k).seed(seed);
            p.ring(at.add(0, .05, 0), X, Z, size * (1.15 - .25 * k), size * (.3 + .6 * k));
            if (k > .25) foot(p, at, f, u, 26 * (1 - k * k * k), 1.08, .4 * (1 - k), seed);
            return;
        }
        double gone = ease((after - 5) / (stay + 4));
        if (gone < 1) foot(p, at, f, u, after > 6 ? .3 * (after - 6) : 0, 1 - .24 * Math.exp(-after * .4) * Math.cos(after * .9), gone, seed);
        NunchakuFx.stomp(p, at, size + 1.5, .9, true, light, after, stay + 9, seed);
        if (u > 2) MasterFx.crash(p, at, size, ink, light, after, seed);
    }

    /** It comes out of the hole with its mouth open, goes over, and is gone into the same hole. */
    private static void worm(Pen p, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        double life = warn + stay + 8;
        NunchakuFx.portal(p, at, size, light, t, life, seed);
        double k = (t - warn + 4) / (stay + 8);
        if (k <= 0 || k >= 1) return;
        Vec3 f = polar(seed % 7, 1, 0);
        java.util.function.DoubleFunction<Vec3> arc = w -> { double a = Math.clamp(w, 0, 1); return at.add(f.scale(1.1 * size * .5 * Math.sin(a * Math.PI) * (a < .5 ? -.3 : .6))).add(0, -2.5 + (7.4 + 2.5) * Math.sin(Math.PI * a), 0); };
        double head = Math.min(1, .12 + 1.5 * out(k * 1.35) * .6 + .5 * k), tail = Math.max(0, head - .5);
        Vec3 face = arc.apply(head).subtract(arc.apply(head - .03));
        NunchakuFx.worm(p, u -> arc.apply(tail + (head - tail) * u), face.lengthSqr() < 1e-6 ? UP : face.normalize(), 7, size * .36, k < .3 ? 1 : .3, ease((k - .88) / .12), seed);
        if (t > warn - 2) NunchakuFx.strike(p, at.add(0, .6, 0), true, light, t - warn + 2, 18, seed);
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 d = to.subtract(from);
        if (kind < 3) {
            // He stands where she stood, a breath behind her.
            double hit = life - 12, clip = Math.max(0, t - hit + BLOW[kind]) / 20, there = span(t, 1, hit * .7), gone = ease(span(t, hit + 3, life));
            NunchakuGhost g = NunchakuGhost.of("hit" + (kind + 1), clip, from, d);
            g.draw(p, true, .35 + .6 * there, gone, seed);
            p.ink(Ramp.PARRY, span(t, hit - 8, hit - 2) * (1 - span(t, hit, hit + 3)));
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, .5), from.add(0, 1.9, 0).add(d.normalize().scale(.4)), .5, t * .1);
            p.ink(Ramp.SOUL, .7 * there, gone);
            p.ring(from.add(0, .06, 0), X, Z, .9, .08);
            if (t >= hit) NunchakuFx.swing(p, from.add(0, 1.3, 0).add(d.normalize().scale(half * .35)), d.normalize(), kind, true, false, t - hit, 9, seed);
            return;
        }
        Vec3 dir = flat(d), s = side(dir);
        double far = d.horizontalDistance();
        if (kind == 3) {
            for (int i = 2; i >= 0; i--) {
                double k = out(Math.clamp((t - i * 1.1) / 9, 0, 1));
                NunchakuGhost.of("hit2", .05 + .03 * t, from.add(dir.scale(far * k)), dir).draw(p, true, .95 - .28 * i, Math.max(i * .22, ease(span(t, 9, life))), seed + i);
            }
            p.ink(Ramp.SOUL, 1, ease(t / life)).seed(seed);
            SantoryuFx.leaf(p, from.add(d.scale(.5)).add(0, 1.1, 0), s, dir, far * .5, 1, .9, .2, ease(t / life));
            MasterFx.crossing(p, from, to, half, ink, light, t, seed);
            return;
        }
        // The chain of two giants comes down over the whole sand.
        double fall = in(Math.min(1, (t + .6) / 2.4)), w = (1 - fall) * 1.1, gone = ease(span(t, life * .55, life));
        Vec3 lay = dir.scale(Math.cos(w)).add(0, Math.sin(w), 0), base = from.add(0, .8, 0), root = base.add(lay.scale(1)), a = base.add(lay.scale(far * .46)), b = base.add(lay.scale(far * .56)), c = base.add(lay.scale(far));
        stick(p, root, a, half * .42, gone, seed);
        stick(p, b, c, half * .42, gone, seed + 1);
        NunchakuFx.chain(p, a, b, gone, seed);
        if (t < 2) return;
        p.ink(Ramp.SOUL, 1, ease(t / life)).seed(seed);
        p.rift(from.add(0, .08, 0), to.add(0, .08, 0), s, half * .6, .35);
        for (int i = 0; i < 7; i++) NunchakuFx.strike(p, from.add(dir.scale(far * (i + .5) / 7)), true, light, t - 2 - i * .3, 15, seed + i);
        for (int k = -1; k <= 1; k += 2) { double o = t / 12; if (o < 1) { p.ink(k < 0 ? Ramp.SOUL : Ramp.WHITE, 1, ease(o)).seed(seed + k); p.streak(from.add(s.scale(k * (half + 3 * out(o)))).add(0, .4, 0), to.add(s.scale(k * (half + 3 * out(o)))).add(0, .4, 0), .6 * (1 - o)); } }
    }

    private static void stick(Pen p, Vec3 a, Vec3 b, double r, double gone, long seed) {
        Vec3 d = b.subtract(a).normalize(), x = side(d), y = d.cross(x);
        p.ink(Ramp.SOUL, .95, gone).seed(seed);
        p.box(a.lerp(b, .5), x.scale(r), y.scale(r), b.subtract(a).scale(.5));
        for (int i = 0; i < 4; i++) { p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.PEARL, .95, gone).seed(seed + i); p.box(a.lerp(b, .06 + .29 * i), x.scale(r * 1.16), y.scale(r * 1.16), d.scale(.2)); }
    }

    /** Somebody swings it, and he is not here. */
    @Override void arm(Pen p, Vec3 at, Vec3 d, double length, double half, double way, boolean high, double t, double fade, double light, long seed) {
        Vec3 o = at.add(0, .55, 0), back = new Vec3(-d.z, 0, d.x).scale(-way), bend = d.add(back.scale(.16)).normalize();
        Vec3 a = o.add(d.scale(length * .42 * fade)), b = o.add(d.scale(length * .5 * fade)), c = b.add(bend.scale(length * .5 * fade));
        stick(p, o.add(d.scale(.8)), a, half * .55, 1 - fade, seed);
        stick(p, b, c, half * .55, 1 - fade, seed + 1);
        NunchakuFx.chain(p, a, b, 1 - fade, seed);
        for (int i = 1; i < 6; i++) { p.ink(i % 2 == 0 ? Ramp.PEARL : Ramp.SOUL, fade * .8 * (1 - i / 6.)).seed(seed + i); p.streak(o.add(d.scale(1.5)).add(back.scale(i * .15)), c.add(back.scale(i * .75)), half * .6); }
        p.ink(Ramp.CRIMSON, fade);
        p.scratch(at.add(0, .07, 0), at.add(d.scale(length)).add(0, .07, 0), back.scale(.1), true);
    }

    /** The cyclone is sent again and again, so it turns with the world and not with the message. */
    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        double spin = p.now * .7, a = Math.min(1, life - t);
        StyleBossAt at2 = StyleBossAt.find(at, p.partial());
        Vec3 o = at2 == null ? at : at2.feet;
        for (int i = 0; i < 9; i++) {
            double h = i / 8., y = .12 + 4.6 * h, w = r * (.55 + .5 * h) + .15 * Math.sin(p.now * .5 + i);
            p.ink(ink[i % 3], .95 * a, .05 + .1 * h).seed(i);
            p.slash(o.add(0, y, 0), turn(X, Z, spin * (1.15 - .3 * h) + i * 2.1), turn(X, Z, spin * (1.15 - .3 * h) + i * 2.1 + Math.PI / 2), w, 0, 4.4, .34, .33);
        }
        p.ink(Ramp.CRIMSON, a);
        p.ring(o.add(0, .06, 0), X, Z, r, .1);
        for (int i = 0; i < 24; i++) {
            double q = (p.now * .05 + chance(3, i)) % 1, w = i * 2.39996 + spin * .5 + q * 2.2, far = r + 9 * (1 - q);
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.SOUL, Math.sin(Math.PI * q) * a);
            p.streak(o.add(polar(w - .1, far + .5, .2 + 1.5 * q)), o.add(polar(w, far, .25 + 1.6 * q)), .05);
        }
    }

    private record StyleBossAt(Vec3 feet) {
        static StyleBossAt find(Vec3 near, float partial) {
            var b = MasterHud.boss();
            return b == null || b.distanceToSqr(near) > 16 ? null : new StyleBossAt(b.getPosition(partial));
        }
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        NunchakuFx.stomp(p, at, r + 1, .8, true, light, t, 30, seed);
        for (int i = 0; i < 5; i++) { double k = t / (18 + 8 * chance(seed, i)); if (k < 1) NunchakuFx.wisp(p, at.add(polar(i * 1.26 + k, r * (.3 + .5 * out(k)), .5 + 3.4 * k)), UP, .2, true, 1, ease((k - .5) * 2), seed + i); }
        if (r > 4) super.crash(p, at, r, light, t, seed);
    }

    /** At the end of a long fight they all come to look. */
    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        Vec3 mid = MasterFx.middle();
        for (int i = 0; i < 5; i++) { double a = now * .05 + i * Math.TAU / 5; NunchakuFx.wisp(p, feet.add(polar(a, 1.5, 1.6 + .7 * Math.sin(now * .07 + i * 2))), polar(a + 1.57, 1, .2), .17, true, weak ? .4 : 1, 0, i); }
        if (mid == null) return;
        for (int i = 0; i < 14; i++) {
            double a = i * Math.TAU / 14 + .2 * chance(5, i), hop = weak ? 0 : .18 * Math.abs(Math.sin(now * .16 + i * 1.9));
            Vec3 at = mid.add(polar(a, 19.4 + 1.2 * chance(6, i), .15 + hop)), see = (i % 3 == 0 ? p.eye : feet).subtract(at);
            NunchakuGhost.of(i % 4 == 1 ? "idle2" : "idle", now * .05 % 2, at, see).draw(p, i % 2 == 0, .5 + .2 * Math.sin(now * .05 + i), .16, 40 + i);
        }
    }

    @Override int spirits() { return -1; }
}
