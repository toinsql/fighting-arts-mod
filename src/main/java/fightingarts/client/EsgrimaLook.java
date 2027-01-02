package fightingarts.client;

import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** The concert: strings, notes, and frost where it is quiet. */
final class EsgrimaLook extends MasterLook {
    EsgrimaLook() { super(Cell.SEAL_STAVE, Ramp.ICE, Ramp.PEARL, Ramp.VOLT); }

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize();
        p.ink(red ? Ramp.CRIMSON : Ramp.PARRY).seed(seed);
        p.board(Cell.GLOW, 0, at, size * 2.2, 0);
        p.ink(red ? Ramp.BLOOD : Ramp.PEARL).seed(seed);
        p.board(Cell.NOTE, (int) (seed & 3), at.add(0, .12 * Math.sin(t * .6 + seed), 0), size * 1.9, .3 * Math.sin(t * .4));
        p.ink(red ? Ramp.CRIMSON : Ramp.ICE, .8);
        for (int i = -2; i <= 2; i++) p.streak(at.subtract(d.scale(2.2)).add(0, i * .09, 0), at.add(0, i * .09, 0), .025);
    }

    /** Five strings, as wide as the stage. */
    @Override void wall(Pen p, Vec3 at, Vec3 d, Vec3 s, double wide, double where, double gap, double up, double gone, double t, double light, long seed) {
        for (int i = 0; i < 5; i++) {
            double h = .12 + .15 * i;
            p.ink(i == 4 ? Ramp.CRIMSON : i % 2 == 0 ? Ramp.ICE : Ramp.PEARL, up, gone).seed(seed + i);
            Vec3 last = null;
            for (int k = 0; k <= 18; k++) {
                double x = -wide + k * wide / 9;
                Vec3 o = at.add(s.scale(x)).add(d.scale(-.12 * i)).add(0, h + .09 * Math.sin(k * 1.7 + t * 2.2 + i) * (1 - Math.abs(x) / wide), 0);
                if (last != null) p.shaft(last, o, .05);
                last = o;
            }
        }
        for (int i = 0; i < 6; i++) { p.ink(Ramp.PEARL, up * .9, gone); p.board(Cell.NOTE, i & 3, at.add(s.scale((i - 2.5) * wide / 3.2)).add(0, .7 + .2 * Math.sin(t * .5 + i), 0), .34, .2 * Math.sin(t * .3 + i)); }
    }

    /** A scabbard that stands in the floor. */
    @Override void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        double down = 1 - in(span(t, warn - 5, warn)), gone = span(t, warn + stay, warn + stay + 6);
        if (t < warn - 5 || gone >= 1) return;
        Vec3 lean = new Vec3(.35 * chance(seed, 1) - .17, 1, .35 * chance(seed, 2) - .17).normalize(), o = at.add(lean.scale(.9 + 13 * down));
        double ring = t > warn + stay - 16 ? .05 * Math.sin(t * 3) : 0;
        p.ink(Ramp.INK, 1, gone).place(Math.max(.6, light)).seed(seed);
        p.box(o.add(ring, 0, ring), lean.scale(.95), side(lean).scale(.09), side(lean).cross(lean).scale(.06));
        p.ink(Ramp.GOLD, 1, gone).place(1);
        p.box(o.add(lean.scale(.95)), lean.scale(.08), side(lean).scale(.12), side(lean).cross(lean).scale(.09));
        if (down > 0) { p.ink(Ramp.ICE); p.streak(o.add(lean.scale(4)), o, .14); }
        else { p.ink(Ramp.PEARL, .6 * (1 - gone)); p.ring(at.add(0, .06, 0), X, Z, .5 + .5 * ((t * .07 + seed * .13) % 1), .05); }
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        EsgrimaFx.pierce(p, from.add(0, 1.1, 0), to.add(0, 1.1, 0), true, false, light, t, life + 6, seed);
        super.beam(p, kind, from, to, half * .7, t, life, light, seed);
        for (int i = 0; i < 9; i++) {
            p.ink(Ramp.ICE, 1, span(t, life - 6, life)).place(.9).seed(seed + i);
            p.crystal(from.lerp(to, (i + .5) / 9).add(side(to.subtract(from).normalize()).scale((chance(seed, i) - .5) * half)), new Vec3(.3, 1, .2), 2.2 * out(t / 4), .28);
        }
    }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        EsgrimaFx.dash(p, from, to, true, light, t, 24, seed);
        super.crossing(p, from, to, half, light, t, seed);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        if (r < 6) EsgrimaFx.frost(p, at, r, false, light, t, 30, seed);
        MasterFx.crash(p, at, r, ink, light, t, seed);
    }

    /** The rest: grey light, strings that wait for a step. */
    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        EsgrimaFx.silence(p, at, r, t, life - t, light, seed);
        double a = Math.min(span(t, 0, 4), 1 - span(t, life - 4, life));
        for (int i = 0; i < 26; i++) {
            double w = i * 2.4, h = .6 + 3 * chance(seed, i), q = r * .9 * chance(seed, i + 30);
            Vec3 o = at.add(polar(w, q, h)), d = polar(w * 1.7, 1, .3 * chance(seed, i + 60) - .15);
            p.ink(i % 4 == 0 ? Ramp.CRIMSON : Ramp.PEARL, a * .55).seed(seed + i);
            p.shaft(o.subtract(d.scale(3.5)), o.add(d.scale(3.5)), .018);
        }
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        EsgrimaFx.slit(p, at.add(0, 1, 0), size, 5, true, true, t, 14, seed);
        EsgrimaFx.frost(p, at, size, false, light, t, 24, seed);
    }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {
        if (weak) return;
        EsgrimaFx.aura(p, feet, 1, boss.getId());
        // The soul stands behind and leads.
        Vec3 look = flat(boss.getViewVector(p.partial())), s = side(look), o = feet.subtract(look.scale(1.3)).add(0, boss.getBbHeight() * .9, 0);
        double beat = Math.sin(now * .13);
        p.ink(Ramp.ICE, .7).seed(4);
        p.root(u -> o.add(0, 2.6 * u - 1.6, 0).add(s.scale(.14 * Math.sin(u * 5 + now * .05))), u -> .5 * Math.sin(Math.PI * (.12 + .8 * u)), 10);
        p.ink(Ramp.PEARL, .9);
        p.board(Cell.GLOW, 0, o.add(0, 1.3, 0), .7, 0);
        for (int i = -1; i <= 1; i += 2) {
            Vec3 h = o.add(s.scale(i * (1.7 + .3 * beat))).add(0, 1 + .7 * beat * i, 0);
            p.ink(Ramp.ICE, .7).seed(6 + i);
            p.root(u -> o.add(0, .6, 0).lerp(h, u).add(0, .4 * Math.sin(u * Math.PI), 0), u -> .15 * (1.3 - u), 7);
            p.ink(Ramp.PEARL); p.board(Cell.NOTE, 1 + i, h.add(0, .5, 0), .35, beat * .4);
        }
    }

    @Override int spirits() { return 0xbfe9ff; }
}
