package fightingarts.client;

import fightingarts.StyleBoss;
import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/** White, gold and black. And eyes. */
final class MateriaLook extends MasterLook {
    MateriaLook() { super(Cell.SEAL_EYE, Ramp.GOLD, Ramp.HOLY, Ramp.VOLT); }

    private static Pen ink(Pen p, Ramp r, long seed) { return p.ink(r).place(1).seed(seed); }

    /** One eye that looks along d. lid: 0 closed, 1 open. */
    private static void eye(Pen p, Vec3 at, Vec3 d, double r, double lid, Ramp iris, long seed) {
        Vec3 s = side(d), up = s.cross(d).normalize();
        if (up.y < 0) up = up.scale(-1);
        ink(p, Ramp.WHITE, seed);
        Solid.disc(p, at, s.scale(r * 1.35), up.scale(r * Math.max(.08, lid)), 10);
        if (lid < .3) return;
        ink(p, iris, seed + 1);
        Solid.disc(p, at.add(d.scale(.03)), s.scale(r * .62), up.scale(r * .62 * lid), 8);
        ink(p, Ramp.INK, seed + 2);
        Solid.disc(p, at.add(d.scale(.06)), s.scale(r * .2), up.scale(r * .5 * lid), 6);
    }

    /** The one that lives in the circle. */
    @Override void body(Pen p, StyleBoss b, Vec3 feet, double now, double light, Act act) {
        boolean weak = b.state() == StyleBoss.BROKEN, late = b.phase() > 1;
        double u = b.getScale() / 2.4, lift = act.lift(), fast = 1, open = 1, spread = .5 + .12 * Math.sin(now * .07), high = 3.1, size = 1, wild = 0;
        Ramp iris = late ? Ramp.CRIMSON : Ramp.FIRE;
        switch (act.name()) {
            case "olhar" -> { fast = .3; size = 1 + .25 * lift; spread = .9; }
            case "nao_temas" -> { fast = 0; spread = 1.1; size = 1.25; iris = Ramp.CRIMSON; }
            case "rodas" -> fast = 3.4;
            case "grade" -> { spread = .9; fast = .6; }
            case "penas", "asas" -> spread = .25 + .9 * Math.abs(Math.sin(act.t() * .16));
            case "descida" -> { spread = act.wind() < 1 ? 1.2 * (1 - act.wind()) : 1; fast = 2; }
            case "repelir" -> { size = .7 + .6 * lift; fast = 2.6; }
            case "setimo_dia" -> { spread = 1.15; fast = 2; size = 1.2; wild = 1; iris = Ramp.CRIMSON; }
            case "despertar" -> { spread = 1.2; size = .6 + .8 * lift; fast = 4; }
            default -> {}
        }
        if (weak) { fast = .12; open = .22 + .1 * Math.sin(now * .5); spread = -.15; high = 1.9; }
        Vec3 o = feet.add(0, (high + (weak ? 0 : .22 * Math.sin(now * .06))) * u, 0);
        Vec3 look = p.eye.subtract(o).normalize();
        // The eyes of everybody else see it looking at the prey.
        if (MC.player != null) look = MC.player.getEyePosition(p.partial()).subtract(o).normalize();
        Vec3 f = flat(look), s = side(f);
        boolean hurt = b.hurtTime > 6;
        // The great eye.
        double r = .95 * u * size;
        ink(p, hurt ? Ramp.CRIMSON : Ramp.PEARL, 1);
        Solid.ball(p, o, r, 9, 14);
        Vec3 ls = side(look), lu = ls.cross(look).normalize();
        ink(p, Ramp.GOLD, 2); Solid.disc(p, o.add(look.scale(r * .96)), ls.scale(r * .78), lu.scale(r * .78 * open), 16);
        ink(p, iris, 3); Solid.disc(p, o.add(look.scale(r * 1.01)), ls.scale(r * .68), lu.scale(r * .68 * open), 16);
        double pupil = act.is("nao_temas") ? .1 : .26 - .1 * lift;
        ink(p, Ramp.INK, 4); Solid.disc(p, o.add(look.scale(r * 1.05)), ls.scale(r * pupil), lu.scale(r * .6 * open), 10);
        ink(p, Ramp.WHITE, 5); Solid.disc(p, o.add(look.scale(r * 1.08)).add(ls.scale(r * .25)).add(lu.scale(r * .3 * open)), ls.scale(r * .11), lu.scale(r * .11), 6);
        p.ink(late ? Ramp.CRIMSON : Ramp.GOLD, .55).seed(6);
        p.board(Cell.GLOW, 0, o, r * 2.6, 0);
        // Wheel in wheel in wheel, with eyes all around.
        int wheels = late ? 4 : 3;
        for (int i = 0; i < wheels; i++) {
            double spin = now * (.035 + .017 * i) * fast * (i % 2 == 0 ? 1 : -1) + i * 1.1, tilt = weak ? 1.35 + .1 * i : spin * .8 + i, turn = weak ? i * .5 : spin * .5 + i * 2;
            Vec3 x = new Vec3(Math.cos(turn), 0, Math.sin(turn)), y = turn(UP, new Vec3(-Math.sin(turn), 0, Math.cos(turn)), tilt).normalize();
            double R = (1.75 + .5 * i) * u * (1 + .12 * (size - 1)) * (1 + wild * .1 * Math.sin(now * .2 + i));
            ink(p, hurt ? Ramp.CRIMSON : i == 3 ? Ramp.INK : Ramp.GOLD, 10 + i);
            Solid.hoop(p, o, x, y, R, .17 * u, .06 * u, 28);
            ink(p, Ramp.HOLY, 20 + i);
            Solid.hoop(p, o, x, y, R, .07 * u, .085 * u, 28);
            int n = 7 + i * 2;
            for (int k = 0; k < n; k++) {
                Vec3 out = Solid.round(x, y, k * Math.TAU / n + spin);
                boolean wink = Math.floorMod((long) (now / 5) + k * 7L + i * 13L, 23L) == 0;
                eye(p, o.add(out.scale(R + .1 * u)), out, .2 * u, weak || wink ? .15 : 1, iris, k);
                eye(p, o.add(out.scale(R - .1 * u)), out.scale(-1), .15 * u, weak || wink ? .15 : 1, iris, k + 30);
            }
        }
        // Six wings behind it.
        for (int sg = -1; sg <= 1; sg += 2) for (int w = 0; w < 3; w++) {
            double a = new double[]{1.05, .25, -.55}[w] * (.55 + .6 * spread) + (spread - .5) * .35 + .07 * Math.sin(now * .09 + w), len = (4.3 - .55 * w) * u;
            Vec3 root = o.subtract(f.scale(.75 * u)).add(s.scale(sg * .3 * u)).add(0, .25 * (1 - w) * u, 0);
            Vec3 arm = s.scale(sg * Math.cos(a)).add(0, Math.sin(a), 0).subtract(f.scale(.25));
            ink(p, hurt ? Ramp.CRIMSON : Ramp.PEARL, 40 + w);
            for (int k = 0; k < 9; k++) {
                double q = (k + 1) / 9., drop = a - 1.15 * (1 - q * .55);
                Vec3 from = root.add(arm.scale(len * .52 * q)), d = s.scale(sg * Math.cos(drop)).add(0, Math.sin(drop), 0).subtract(f.scale(.18));
                double fl = len * (.34 + .28 * q);
                p.ink(hurt ? Ramp.CRIMSON : k % 2 == 0 ? Ramp.HOLY : Ramp.PEARL).place(1).seed(50 + k);
                Solid.leaf(p, v -> from.add(d.scale(fl * v)).add(0, -.12 * fl * v * v, 0), arm.cross(f).normalize().scale(.17 * u).add(arm.scale(.1 * u)), 4, .55);
                if (late) { p.ink(Ramp.GOLD, .8); p.streak(from, from.add(d.scale(fl)).add(0, -.12 * fl, 0), .03); }
            }
            ink(p, Ramp.GOLD, 60 + w);
            p.spike(root, root.add(arm.scale(len * .56)), .09 * u);
            eye(p, root.add(arm.scale(len * .3)).add(f.scale(.1 * u)), f, .17 * u, weak ? .15 : 1, iris, 70 + w);
        }
        // Cubes that wait to become something, and a halo.
        int cubes = late ? 10 : 6;
        for (int i = 0; i < cubes && !weak; i++) {
            double a = now * .025 * (fast + .4) + i * Math.TAU / cubes;
            Vec3 c = o.add(polar(a, 3.7 * u, Math.sin(now * .05 + i * 2) * 1.1 * u)), x = polar(a * 3 + i, .17 * u, 0);
            ink(p, i % 3 == 0 ? Ramp.INK : i % 3 == 1 ? Ramp.HOLY : Ramp.GOLD, i);
            p.box(c, x, new Vec3(-x.z, 0, x.x), new Vec3(0, .17 * u, 0));
        }
        p.ink(late ? Ramp.CRIMSON : Ramp.GOLD, weak ? .25 : .9).seed(9);
        p.ring(o.add(0, 3 * u, 0), X, Z, 1.1 * u, .09);
        for (int i = 0; i < 12 && !weak; i++) { Vec3 d = polar(i * Math.TAU / 12 + now * .01, 1, 0); p.streak(o.add(0, 3 * u, 0).add(d.scale(1.25 * u)), o.add(0, 3 * u, 0).add(d.scale((i % 3 == 0 ? 2.1 : 1.6) * u)), .05); }
        p.ink(late ? Ramp.CRIMSON : Ramp.GOLD, .8);
        p.floor(Cell.SEAL_EYE, 0, feet.add(0, .05, 0), 2.6 * u, now * .01);
    }
    private static final net.minecraft.client.Minecraft MC = net.minecraft.client.Minecraft.getInstance();

    @Override void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize(), s = side(d), up = s.cross(d);
        p.ink(red ? Ramp.CRIMSON : Ramp.PARRY).seed(seed);
        p.board(Cell.GLOW, 0, at, size * 2, 0);
        if (kind == 1) {
            MatterFx.thrown(p, at, way, t, 0);
            ink(p, Ramp.STEEL, seed);
            Vec3 a = turn(d, s, t * .9), b = turn(s, d.scale(-1), t * .9);
            p.slab(at.add(a.scale(.9)), at.add(b.scale(.17)), at.subtract(a.scale(.5)), at.subtract(b.scale(.17)), up);
            p.ink(Ramp.GOLD, .8); p.streak(at.subtract(d.scale(3)), at, .06);
            return;
        }
        ink(p, red ? Ramp.BLOOD : Ramp.HOLY, seed);
        Solid.leaf(p, v -> at.add(d.scale(.55 - 1.3 * v)), s.scale(.2), 4, .6);
        Solid.leaf(p, v -> at.add(d.scale(.55 - 1.3 * v)), up.scale(.14), 4, .6);
        p.ink(red ? Ramp.CRIMSON : Ramp.GOLD, .9); p.streak(at.subtract(d.scale(1.7)), at.add(d.scale(.6)), .05);
    }

    @Override void trail(Pen p, int kind, List<Vec3> path, double size, double gone, double t, long seed) {
        super.trail(p, kind, path, size, gone, t, seed);
        if (path.size() > 1 && gone <= 0) shot(p, 0, path.getLast(), path.getLast().subtract(path.get(path.size() - 2)).add(0, 1e-4, 0), size, t, false, seed);
    }

    @Override void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        Vec3 d = to.subtract(from).normalize(), s = new Vec3(-d.z, 0, d.x);
        double k = 1 - in(t / life);
        if (kind == 2) {
            // The cell falls out of the world, and a box of light stands there instead.
            double h = (.4 + 5.5 * out(t / 3)) * k;
            ink(p, Ramp.INK, seed);
            p.slab(from.add(s.scale(half)).add(0, .04, 0), to.add(s.scale(half)).add(0, .04, 0), to.subtract(s.scale(half)).add(0, .04, 0), from.subtract(s.scale(half)).add(0, .04, 0), UP);
            Vec3[] c = {from.add(s.scale(half)), to.add(s.scale(half)), to.subtract(s.scale(half)), from.subtract(s.scale(half))};
            for (int i = 0; i < 4; i++) {
                Vec3 a = c[i], b = c[(i + 1) % 4];
                p.ink(Ramp.HOLY, k).seed(seed + i);
                p.streak(a, a.add(0, h, 0), .09);
                p.ink(Ramp.CRIMSON, k).seed(seed + i); p.beam(a.add(0, .08, 0), b.add(0, .08, 0), .09);
                p.ink(Ramp.GOLD, k).seed(seed + i); p.streak(a.add(0, h, 0), b.add(0, h, 0), .06);
            }
            for (int i = 0; i < 5; i++) { Vec3 o = from.lerp(to, chance(seed, i)).add(s.scale((chance(seed, i + 9) * 2 - 1) * half)).add(0, h * chance(seed, i + 20), 0); ink(p, i % 2 == 0 ? Ramp.INK : Ramp.HOLY, seed + i); double q = .16 * k; p.box(o, d.scale(q), UP.scale(q), s.scale(q)); }
            return;
        }
        // A blade of light as high as a tower.
        p.ink(Ramp.HOLY, k).seed(seed);
        p.beam(from.add(0, .5, 0), to.add(0, .5, 0), half * .7 * k);
        ink(p, Ramp.WHITE, seed);
        Vec3 up = UP.scale(8 * out(t / 2.5));
        for (int i = -1; i <= 1; i += 2) {
            p.ink(i < 0 ? Ramp.GOLD : Ramp.HOLY, k * .8).seed(seed + i);
            p.streak(from.add(s.scale(i * half * .8 * k)).add(0, .1, 0), to.add(s.scale(i * half * .8 * k)).add(0, .1, 0), .16);
        }
        for (int i = 0; i < 12; i++) { Vec3 o = from.lerp(to, (i + .5) / 12); p.ink(i % 3 == 0 ? Ramp.GOLD : Ramp.HOLY, k).seed(seed + i); p.streak(o, o.add(up.scale(.4 + .6 * chance(seed, i))), .11 * k); }
        p.ink(Ramp.INK, 1, in(t / life)).seed(seed);
        p.scratch(from.add(0, .06, 0), to.add(0, .06, 0), s.scale(half * .5), false);
    }

    /** The gaze: a bar of light with an edge of fire. */
    @Override void arm(Pen p, Vec3 at, Vec3 d, double length, double half, double way, boolean high, double t, double fade, double light, long seed) {
        if (!high) { super.arm(p, at, d, length, half, way, false, t, fade, light, seed); MatterFx.spin(p, at.add(0, .6, 0), Math.atan2(d.z, d.x), length, fade, light, t); return; }
        Vec3 s = new Vec3(-d.z, 0, d.x), eye = at.add(0, 3.3, 0), end = at.add(d.scale(length)).add(0, .1, 0);
        p.ink(Ramp.CRIMSON, fade).seed(seed); p.beam(eye, end, half * .8);
        p.ink(Ramp.HOLY, fade).seed(seed); p.beam(eye, end, half * .35);
        for (int i = 0; i < 9; i++) {
            Vec3 o = at.add(d.scale(length * (i + .6) / 9));
            p.ink(i % 2 == 0 ? Ramp.FIRE : Ramp.HOLY, fade).seed(seed + i);
            p.streak(o, o.add(0, 2.2 + 1.2 * Math.sin(t * .8 + i), 0), .2 + half * .3);
        }
        p.ink(Ramp.CRIMSON, fade);
        for (int i = -1; i <= 1; i += 2) p.streak(at.add(s.scale(i * half)).add(0, .08, 0), end.add(s.scale(i * half)), .1);
    }

    @Override void wall(Pen p, Vec3 at, Vec3 d, Vec3 s, double wide, double where, double gap, double up, double gone, double t, double light, long seed) {
        for (int part = -1; part <= 1; part += 2) {
            double a = part < 0 ? -wide : where + gap, b = part < 0 ? where - gap : wide;
            if (b <= a) continue;
            int n = (int) Math.ceil((b - a) / 1.1);
            for (int i = 0; i < n; i++) {
                double x = a + (b - a) * (i + .5) / n, h = (4.6 + 1.2 * Math.sin(i * .9 + t * .2)) * up;
                Vec3 o = at.add(s.scale(x));
                p.ink(i % 2 == 0 ? Ramp.HOLY : Ramp.PEARL, 1, gone).place(1).seed(seed + i);
                Solid.leaf(p, v -> o.add(0, h * v, 0).add(d.scale(-.9 * v * v)), s.scale(.62), 5, .45);
                if (i % 3 == 1) eye(p, o.add(d.scale(.15)).add(0, h * .5, 0), d, .22, 1, Ramp.CRIMSON, i);
            }
            p.ink(Ramp.CRIMSON, up, gone).seed(seed + part);
            p.beam(at.add(s.scale(a)).add(0, .15, 0), at.add(s.scale(b)).add(0, .15, 0), .2);
            p.ink(Ramp.LIME, up, gone);
            Vec3 door = at.add(s.scale(where + part * gap));
            p.streak(door, door.add(0, 5, 0), .12);
        }
    }

    /** 1: the net over the sand. 9: the word. */
    @Override void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        double a = Math.min(span(t, 0, 8), 1 - span(t, life - 10, life));
        if (kind == 1) {
            for (int i = -3; i <= 4; i++) {
                double x = i * 5 - 2.5, h = Math.sqrt(Math.max(0, r * r - x * x));
                p.ink(Ramp.GOLD, a * .8).seed(i);
                p.streak(at.add(x, .05, -h), at.add(x, .05, h), .05);
                p.streak(at.add(-h, .05, x), at.add(h, .05, x), .05);
            }
            return;
        }
        // Every light that there is looks at the same time.
        for (int i = 0; i < 26; i++) {
            double w = i * 2.39996, h = 5 + 8 * chance(seed, i), q = r * (.55 + .5 * chance(seed, i + 30));
            Vec3 o = at.add(polar(w, q, h));
            eye(p, o, p.eye.subtract(o).normalize(), .5 + .6 * chance(seed, i + 60), a, Ramp.CRIMSON, i);
        }
        p.ink(Ramp.CRIMSON, a * (.6 + .4 * Math.sin(t * .9)));
        p.ring(at.add(0, .07, 0), X, Z, r - .3, .2);
    }

    @Override void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        double k = 1 - in(t / life), m = (in + out) / 2, h = 3.4 * out(t / 3) * k;
        p.ink(Ramp.HOLY, k).seed(seed);
        p.ring(at.add(0, .1, 0), X, Z, m, (out - in) * .48);
        int n = (int) Math.clamp(m * 3.4, 6, 44);
        for (int i = 0; i < n; i++) { Vec3 o = at.add(polar(i * Math.TAU / n, m, 0)); p.ink(i % 2 == 0 ? Ramp.GOLD : Ramp.HOLY, k).seed(seed + i); p.streak(o, o.add(0, h * (.6 + .4 * chance(seed, i)), 0), .22 * k); }
        p.ink(Ramp.CRIMSON, k); p.ring(at.add(0, .12, 0), X, Z, out, .09);
    }

    @Override void crash(Pen p, Vec3 at, double r, double light, double t, long seed) {
        MatterFx.impact(p, at.add(0, .3, 0), Math.min(r, 6) * .6, light, t, seed);
        MasterFx.crash(p, at, r, ink, light, t, seed);
        MatterFx.feathers(p, at.add(0, 1, 0), Math.min(r, 8), (int) Math.min(40, 8 + r * 3), t, 26, seed);
    }

    @Override void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) {
        MatterFx.feathers(p, from.add(0, 2, 0), 2, 10, t, 24, seed);
        super.crossing(p, from, to, half, light, t, seed);
    }

    @Override void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        MatterFx.lightning(p, at.add(1, 15, 1), at, .3, 4, t, 12, seed);
        MatterFx.impact(p, at.add(0, .2, 0), size * .7, light, t, seed);
    }

    @Override void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) { if (!weak) MatterFx.motes(p, feet.add(0, 2, 0), now, boss.getId()); }
}
