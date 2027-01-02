package fightingarts.client;

import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** The bow: wood, leaves and weather. */
final class HighwoodLook extends MasterLook {
    HighwoodLook() { super(Cell.SEAL_ROOTS, Ramp.LEAFY, Ramp.GOLD, Ramp.BARK); }

    private static int mask(int kind) { return kind == 1 ? HighwoodFx.FIRE : kind == 2 ? HighwoodFx.ICE : kind == 3 ? HighwoodFx.LIGHTNING : HighwoodFx.WIND; }

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize(), s = side(d), up = s.cross(d);
        p.ink(Ramp.BARK).place(.9).seed(seed);
        p.box(at, d.scale(.5), s.scale(.035), up.scale(.035));
        p.ink(Ramp.STEEL).place(1);
        p.spike(at.add(d.scale(.45)), at.add(d.scale(.8)), .09);
        p.ink(red ? Ramp.BLOOD : Ramp.WHITE);
        for (Vec3 v : new Vec3[]{s, up}) p.slab(at.subtract(d.scale(.5)).add(v.scale(.13)), at.subtract(d.scale(.25)).add(v.scale(.05)), at.subtract(d.scale(.25)).subtract(v.scale(.05)), at.subtract(d.scale(.5)).subtract(v.scale(.13)), v == s ? up : s);
        p.ink(red ? Ramp.CRIMSON : Ramp.PARRY, .9).seed(seed);
        p.streak(at.subtract(d.scale(2.6)), at, .1);
        p.board(Cell.GLOW, 0, at.add(d.scale(.5)), .32, 0);
        if (kind > 0) { p.ink(HighwoodFx.ramp(mask(kind))); p.streak(at.subtract(d.scale(3.4)), at, .2); }
    }

    @Override void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        double up = out((t - warn + 2) / 4) * (1 - in(span(t, warn + stay, warn + stay + 8)));
        if (up <= 0) return;
        for (int i = 0; i < 5; i++) {
            double a = i * 1.256 + chance(seed, i), h = size * (1.3 + chance(seed, i + 9)) * up;
            p.ink(Ramp.BARK).place(Math.max(.5, light)).seed(seed + i);
            p.root(u -> at.add(polar(a + u * 1.5, size * .75 * (1 - u * .8), h * u - .1)), u -> size * .13 * (1.1 - u), 9);
            p.ink(Ramp.LEAFY).seed(seed + i);
            p.board(Pen.Sink.LIGHT, Cell.LEAF, i & 3, at.add(polar(a + 1, size * .4, h * .8)), .2, a + t * .05);
        }
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 up = new Vec3(0, 1.1, 0);
        if (kind == 4) HighwoodFx.supreme(p, from.add(up), to.add(up), 2, light, t, life, seed);
        else HighwoodFx.flight(p, from.add(up), to.add(up), kind == 3 ? HighwoodFx.LIGHTNING | HighwoodFx.WIND : HighwoodFx.WIND, half * .8, t, life, seed);
        super.beam(p, kind, from, to, half * (kind == 4 ? .9 : .55), t, life, light, seed);
    }

    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        double a = Math.min(span(t, 0, 4), 1 - span(t, life - 10, life));
        int n = (int) (r * r * 2.2);
        for (int i = 0; i < n; i++) {
            p.ink(i % 3 == 0 ? Ramp.GOLD : Ramp.FIRE, a).seed(seed + i);
            p.standing(Pen.Sink.LIGHT, Cell.FLAME_1, p.loop(Cell.FLAME_1, .5, i * 5), at.add(polar(i * 2.4, r * Math.sqrt((i + .5) / n), 0)), .45, .7 + .8 * chance(seed, i));
        }
        p.ink(Ramp.CRIMSON, a);
        p.ring(at.add(0, .06, 0), X, Z, r, .08);
    }

    /** Ice comes out of the floor. */
    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        int n = (int) Math.clamp((out * out - in * in) * .9, 8, 60);
        double k = Math.sin(Math.PI * Math.min(1, t / life * 1.15));
        for (int i = 0; i < n; i++) {
            double r = Math.sqrt(in * in + (out * out - in * in) * (i + .5) / n);
            p.ink(Ramp.ICE, 1, span(t, life - 8, life)).place(Math.max(.7, light)).seed(seed + i);
            p.crystal(at.add(polar(i * 2.39996, r, 0)), new Vec3(.4 * chance(seed, i) - .2, 1, .4 * chance(seed, i + 50) - .2), (.8 + 1.3 * chance(seed, i + 9)) * k, .2);
        }
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        MasterFx.crash(p, at, r, ink, light, t, seed);
        // All those arrows stay for a moment.
        int n = (int) Math.clamp(r * r * .35, 0, 90);
        for (int i = 0; r > 8 && i < n; i++) {
            Vec3 o = at.add(polar(i * 2.39996, r * Math.sqrt((i + .5) / n), 0)), lean = new Vec3(.3 * chance(seed, i) - .15, 1, .3);
            double fall = Math.max(0, 1 - (t - chance(seed, i) * 4) / 3) * 12;
            p.ink(i % 5 == 0 ? Ramp.GOLD : Ramp.BARK, 1, span(t, 16, 22)).place(.9);
            p.streak(o.add(lean.scale(1.1 + fall)), o.add(0, fall, 0), .05);
        }
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        HighwoodFx.rain(p, at.add(1.5, 14, 1.5), at, HighwoodFx.LIGHTNING, t, 8, seed);
        if (t > 2) HighwoodFx.impact(p, at.add(0, .2, 0), HighwoodFx.LIGHTNING, size * .6, light, t - 2, 20, seed);
    }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        if (weak) return;
        double h = boss.getBbHeight();
        // Branches grow out of the back.
        Vec3 look = flat(boss.getViewVector(p.partial())), s = side(look);
        for (int i = 0; i < 6; i++) {
            int sign = i % 2 == 0 ? 1 : -1;
            double rise = .5 + .28 * (i / 2), wave = .08 * Math.sin(now * .05 + i);
            Vec3 o = feet.add(0, h * .66, 0).subtract(look.scale(.25));
            p.ink(Ramp.BARK).place(.8).seed(i);
            Vec3 end = s.scale(sign * (1.5 + .2 * i)).add(0, rise * 2.4 + wave * 4, 0).subtract(look.scale(.5));
            p.root(u -> o.add(end.scale(u)).add(0, .5 * Math.sin(u * 3), 0), u -> .1 * (1.15 - u), 8);
            for (int k = 2; k < 7; k++) {
                p.ink(k % 3 == 0 ? Ramp.GOLD : Ramp.LEAFY).seed(k + i * 9);
                p.board(Pen.Sink.LIGHT, Cell.LEAF, k & 3, o.add(end.scale(k / 6.)).add(polar(k * 2.4 + i, .22, .1 + .5 * Math.sin(k * .5))), .2, k + wave * 6);
            }
        }
    }

    @Override int spirits() { return 0xc8ff7a; }
}
