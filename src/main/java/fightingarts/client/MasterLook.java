package fightingarts.client;

import fightingarts.*;
import fightingarts.client.fx.*;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * What the great fights look like in one style. {@link MasterFx} knows when something happens and where, this knows what it is
 * made of. Everything has a plain form in the inks of the style, so that a new style has to write only what is its own.
 */
class MasterLook {
    static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
    /** Body, heart and dark. */
    final Ramp[] ink;
    final Cell seal;

    MasterLook(Cell seal, Ramp... ink) { this.seal = seal; this.ink = ink; }

    private static final java.util.Map<StyleId, MasterLook> ALL = new java.util.EnumMap<>(StyleId.class);

    static MasterLook of(StyleId style) {
        return ALL.computeIfAbsent(style, s -> switch (s) {
            case SANTORYU -> new MasterLook(Cell.SEAL_BLADES, Ramp.WIND, Ramp.LIME, Ramp.STORM);
            case ENXADA -> new EnxadaLook();
            case MATERIA -> new MateriaLook();
            case KUNGFU -> new KungFuLook();
            case HIGHWOOD -> new HighwoodLook();
            case ESGRIMA -> new EsgrimaLook();
            case SAQUE -> new SaqueLook();
            case TEATRO -> new TeatroLook();
            case FLOWERY -> new FloweryLook();
            case DIABLE -> new DiableLook();
            case NUNCHAKU -> new NunchakuLook();
            case BOXE -> new BoxeLook();
            case PISTOLAS -> new PistolasLook();
            case BASTAO -> new BastaoLook();
            case YOYO -> new YoyoLook();
        });
    }

    /** A thing in the air, seen for one moment. way is what it flies in one tick. */
    void shot(Pen p, int kind, Vec3 at, Vec3 way, double size, double t, boolean red, long seed) {
        Vec3 d = way.normalize();
        p.ink(red ? Ramp.CRIMSON : Ramp.PARRY).seed(seed);
        p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .5, 0), at, size * .9, t * .2);
        for (int i = 0; i < 3; i++) {
            p.ink(ink[i]).seed(seed + i);
            Vec3 off = polar(i * Math.TAU / 3 + t * .5, size * .35, 0);
            p.streak(at.add(off).subtract(d.scale(1.6 + size * 2)), at.add(off), size * .22);
        }
    }

    /** A long body along its own way. The first point is the tail. gone runs from 0 to 1 when it is over. */
    void trail(Pen p, int kind, List<Vec3> path, double size, double gone, double t, long seed) {
        for (int i = 1; i < path.size(); i++) {
            double u = i / (double) path.size();
            p.ink(ink[i % 2], u * (1 - gone)).seed(seed + i);
            p.streak(path.get(i - 1), path.get(i), size * .6 * u);
        }
        if (path.size() > 1 && gone <= 0) shot(p, kind, path.getLast(), path.getLast().subtract(path.get(path.size() - 2)).add(0, 1e-4, 0), size, t, false, seed);
    }

    /** Comes at warn and stays for stay ticks. */
    void prop(Pen p, int kind, Vec3 at, double size, double t, double warn, double stay, double light, long seed) {
        double up = out((t - warn + 3) / 4) * (1 - in(span(t, warn + stay, warn + stay + 8)));
        if (up <= 0) return;
        p.ink(ink[0]).place(Math.max(.4, light)).seed(seed);
        p.crystal(at, new Vec3(.1, 1, .05), size * up, size * .2);
    }

    void field(Pen p, int kind, Vec3 at, double r, double t, double life, double light, long seed) {
        double a = Math.min(span(t, 0, 5), 1 - span(t, life - 6, life));
        p.ink(ink[2], a * .9).seed(seed);
        p.floor(seal, 0, at, r * .9, t * .04);
        for (int i = 0; i < 3; i++) {
            double k = (t / 14 + i / 3.) % 1;
            p.ink(ink[i], a * (1 - k)).seed(seed + i);
            p.ring(at.add(0, .08 + .3 * k, 0), X, Z, r * k, .2 * (1 - k) + .04, .3 * (1 - k));
        }
        p.ink(Ramp.CRIMSON, a);
        p.ring(at.add(0, .06, 0), X, Z, r, .1);
    }

    void beam(Pen p, int kind, Vec3 from, Vec3 to, double half, double t, double life, double light, long seed) {
        double wide = half * (1 - in(t / life)), a = 1 - span(t, life * .5, life);
        Vec3 up = new Vec3(0, 1.1, 0);
        p.ink(ink[1], a).seed(seed);
        p.beam(from.add(up), to.add(up), wide * .5);
        p.ink(ink[0], a).seed(seed + 1);
        p.beam(from.add(up), to.add(up), wide);
    }

    void crossing(Pen p, Vec3 from, Vec3 to, double half, double light, double t, long seed) { MasterFx.crossing(p, from, to, half, ink, light, t, seed); }

    void crash(Pen p, Vec3 at, double r, double light, double t, long seed) { MasterFx.crash(p, at, r, ink, light, t, seed); }

    /** The thing that comes over the whole sand, now at this line. gap is 0 for the low one. up grows while it gathers. */
    void wall(Pen p, Vec3 at, Vec3 d, Vec3 s, double wide, double where, double gap, double up, double gone, double t, double light, long seed) {
        int n = (int) (wide * 1.6);
        for (int i = -n; i <= n; i++) {
            double x = i * wide / n;
            if (gap > 0 && Math.abs(x - where) < gap) continue;
            double h = (gap > 0 ? 3.4 : .8) * up * (.8 + .3 * Math.sin(i * 1.3 + t * .5));
            Vec3 o = at.add(s.scale(x));
            p.ink(ink[Math.floorMod(i, 3)], 1, gone).seed(seed + i);
            p.streak(o, o.add(0, h, 0).subtract(d.scale(h * .3)), .45);
        }
        if (gap <= 0) { p.ink(ink[1], 1, gone); p.beam(at.subtract(s.scale(wide)).add(0, .45, 0), at.add(s.scale(wide)).add(0, .45, 0), .22 * up); }
    }

    /** The only light that is left. */
    void spot(Pen p, Vec3 at, double r, double t, double fade, long seed) {
        p.ink(Ramp.LIME, fade).seed(seed);
        p.ring(at.add(0, .08, 0), X, Z, r, .14);
        p.ink(Ramp.HOLY, fade * .5);
        p.ring(at.add(0, .07, 0), X, Z, r * .5, r * .5);
        for (int i = 0; i < 9; i++) { Vec3 q = polar(i * Math.TAU / 9 + t * .01, r, 0); p.ink(Ramp.HOLY, fade * .35); p.streak(at.add(q), at.add(q.scale(.35)).add(0, 15, 0), .3); }
    }

    /** The blow on a ring of the floor. */
    void band(Pen p, Vec3 at, double in, double out, double t, double life, double light, long seed) {
        double k = t / life;
        int n = (int) Math.clamp(out * 6, 10, 60);
        for (int i = 0; i < n; i++) {
            double a = i * Math.TAU / n + chance(seed, i) * .2, r = in + (out - in) * chance(seed, i + 70), h = (1.2 + 2 * chance(seed, i + 140)) * Math.sin(Math.PI * Math.min(1, k * 1.3));
            p.ink(ink[i % 3], 1, k).seed(seed + i);
            Vec3 o = at.add(polar(a, r, 0));
            p.streak(o, o.add(0, h, 0), .12 * (1 - k));
        }
        p.ink(ink[0], 1, k).seed(seed);
        p.ring(at.add(0, .1, 0), X, Z, (in + out) / 2, (out - in) * .5, .3 * (1 - k));
    }

    /** The arm that goes around. way is the side to which it turns. */
    void arm(Pen p, Vec3 at, Vec3 d, double length, double half, double way, boolean high, double t, double fade, double light, long seed) {
        Vec3 o = at.add(0, high ? 1.3 : .35, 0), back = new Vec3(-d.z, 0, d.x).scale(-way);
        p.ink(ink[1], fade).seed(seed);
        p.beam(o.add(d.scale(.5)), o.add(d.scale(length)), half * .5);
        p.ink(ink[0], fade).seed(seed + 1);
        p.beam(o.add(d.scale(.5)), o.add(d.scale(length)), half);
        for (int i = 1; i < 5; i++) {
            p.ink(ink[0], fade * .5 * (1 - i / 5.)).seed(seed + i);
            p.streak(o.add(d.scale(1)).add(back.scale(i * .1)), o.add(d.scale(length)).add(back.scale(i * .7)), half * .5);
        }
        p.ink(Ramp.CRIMSON, fade);
        p.scratch(at.add(0, .07, 0), at.add(d.scale(length)).add(0, .07, 0), back.scale(.1), true);
    }

    /** The crescent that runs over the sand. d is ahead, s aside. */
    void wave(Pen p, Vec3 mid, Vec3 d, Vec3 s, double half, double t, double fade, long seed) {
        p.ink(ink[0]).seed(seed);
        SantoryuFx.leaf(p, mid, d, s, half, .9, 1.5, .28, fade);
        // A second blade stands on end, so that it is also seen from ahead.
        p.ink(ink[1]).seed(seed + 3);
        SantoryuFx.leaf(p, mid.add(0, .25, 0), d, turn(s, UP, .42), half * .82, .8, 1.1, .2, fade);
    }

    /** One slice of the sand, {@code half} to each side of {@code angle}. Red is loaded, green is the empty one. */
    void sector(Pen p, Vec3 at, double angle, double half, double r, boolean red, double t, double life, double light, long seed) {
        double a = span(t, 0, 4) * (1 - span(t, life, life + 3)), k = span(t, 0, life), near = .9;
        Ramp main = red ? life - t < 5 ? Ramp.WHITE : Ramp.CRIMSON : Ramp.LIME;
        if (a > 0) {
            Vec3 o = at.add(0, .07, 0);
            p.ink(red ? Ramp.CRIMSON : Ramp.LIME, a).seed(seed);
            for (int s = -1; s <= 1; s += 2) { double w = angle + s * (half - .012); p.scratch(o.add(polar(w, near, 0)), o.add(polar(w, r, 0)), polar(w + Math.PI / 2, .07, 0), red); }
            int n = Math.max(6, (int) (half * 2 * r / 1.1));
            // The slice fills from the middle. Full is fire.
            double to = near + (r - near) * (red ? k : 1);
            Rib[] ribs = new Rib[n + 1], edge = new Rib[n + 1];
            for (int i = 0; i <= n; i++) {
                double w = angle - half + 2 * half * i / n;
                ribs[i] = new Rib(o.add(polar(w, near, 0)), o.add(polar(w, to, 0)), red ? .55 + .3 * k : .42, .25);
                edge[i] = new Rib(o.add(polar(w, r - .2, .01)), o.add(polar(w, r, .01)), 1, 0);
            }
            p.ink(main, a * (red ? .45 + .4 * k : .5 + .2 * Math.sin(t * .4))).seed(seed + 1);
            p.wake(ribs);
            p.ink(main, a).seed(seed + 2);
            p.wake(edge);
        }
        if (!red || t <= life) return;
        double q = (t - life) / 20;
        int n = (int) Math.clamp(half * r * r * .22, 5, 34);
        for (int i = 0; i < n; i++) {
            double w = angle + half * .92 * (2 * chance(seed, i) - 1), far = r * Math.sqrt((i + .5) / n), own = q * 1.25 - .25 * i / n;
            if (own <= 0 || own >= 1) continue;
            slice(p, at.add(polar(w, far, 0)), own, i, light, seed + i);
        }
    }

    /** One of the many small blows that fill a slice. own runs from 0 to 1. */
    void slice(Pen p, Vec3 at, double own, int i, double light, long seed) {
        p.ink(ink[i % 3], 1, ease(own)).seed(seed);
        p.streak(at, at.add(0, 2.6 * Math.sin(Math.PI * Math.min(1, own * 1.2)), 0), .22 * (1 - own));
    }

    /** What falls from the sky of this style. */
    void bolt(Pen p, Vec3 at, double size, double t, double light, long seed) {
        SantoryuFx.strike(p, at.add(2 * chance(seed, 1) - 1, 14, 2 * chance(seed, 2) - 1), at.add(0, .15, 0), t, seed);
    }

    /** What a beast does: wind runs to 1 until the blow, after from 0 on behind it, 0 and 0 if it only waits. */
    record Act(String name, double wind, double after, double t) {
        static Act of(StyleBoss b, double now) {
            MobFrame f = MobPresentation.current(b);
            if (f == null || f.end() <= now || f.end() <= f.start()) return new Act("idle", 0, 0, 0);
            double t = now - f.start(), c = Math.max(1, f.contact() - f.start());
            return new Act(f.action(), Math.clamp(t / c, 0, 1), Math.max(0, now - f.contact()) / Math.max(1, f.end() - f.contact()), t);
        }
        boolean is(String n) { return name.equals(n); }
        /** Up with the wind, down with the blow. */
        double lift() { return after > 0 ? 1 - out(after * 3) : ease(wind); }
    }

    /** The body of a master who is no longer a person. */
    void body(Pen p, StyleBoss boss, Vec3 feet, double now, double light, Act act) {}

    /** The same for a body of blocks or of a model. The pose stands at the feet and looks to the south. */
    void mesh(StyleBoss boss, double partial, com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, Act act) {}

    /** What stands around a master in the second life of the full strength. */
    void aura(Pen p, LivingEntity boss, Vec3 feet, double now, boolean weak) {}

    /** Two more bodies of light beside the real one, or -1. */
    int spirits() { return ink[0] == Ramp.WIND ? 0x7dffb0 : -1; }
}
