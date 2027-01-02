package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.function.DoubleFunction;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * Os desenhos das Pistolas. Duas familias: polvora (clarao, risco, capsula, fumaca, em dourado e marfim) e cobra (corpo de
 * caixas preto com losangos verdes, olhos acesos, presas). Comum e so polvora. Desperto, tudo que sai do cano e cobra.
 * t = ticks desde o comeco, life = duracao, light = luz do lugar. Tudo some com gone (dissolve).
 */
public final class PistolasFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private PistolasFx() {}

    private static Ramp main(boolean awake) { return awake ? Ramp.LIME : Ramp.GOLD; }

    private static Ramp soft(boolean awake) { return awake ? Ramp.GOLD : Ramp.WEB; }

    // ================================================================ A COBRA

    /**
     * Um corpo de cobra feito de caixas. path vai da cauda (0) a cabeca (1).
     * @param r     meia largura no meio do corpo
     * @param jaw   quanto a boca esta aberta, de 0 a 1
     * @param gone  quanto ja se desfez
     * @param shade so sombra, com os olhos acesos
     */
    public static void snake(Pen p, DoubleFunction<Vec3> path, double r, int parts, double jaw, double gone, double light, boolean shade, long seed) {
        if (gone >= 1) return;
        Vec3[] at = new Vec3[parts + 1];
        for (int i = 0; i <= parts; i++) at[i] = path.apply((double) i / parts);
        for (int i = 0; i < parts; i++) {
            Vec3 d = at[i + 1].subtract(at[i]);
            double l = d.length();
            if (l < 1e-3) continue;
            d = d.scale(1 / l);
            Vec3 s = side(d), n = s.cross(d);
            double u = (i + .5) / parts, w = r * Math.min(1, .16 + u * 3.2) * (1 - .28 * ease((u - .8) / .2)), melt = gone + .25 * (1 - u) * gone;
            Vec3 o = at[i].lerp(at[i + 1], .5), half = d.scale(l * .56);
            p.ink(Ramp.INK, 1, melt).place(Math.min(.95, light + .28)).shade(i % 2 == 0 ? -.04 : .2).seed(seed + i);
            p.box(o, s.scale(w), n.scale(w * .82), half);
            if (shade) continue;
            // A barriga clara e um losango nas costas a cada duas caixas.
            p.ink(Ramp.LIME, 1, melt).place(Math.min(.98, light + .5)).shade(.1).seed(seed + i + 90);
            p.box(o.subtract(n.scale(w * .62)), s.scale(w * .72), n.scale(w * .30), half.scale(.96));
            if (i % 2 == 1) p.box(o.add(n.scale(w * .72)), s.scale(w * .62), n.scale(w * .2), half.scale(.74));
        }
        Vec3 d = at[parts].subtract(at[parts - 1]);
        if (d.lengthSqr() > 1e-8) head(p, at[parts], d.normalize(), r, jaw, gone, light, shade, seed);
    }

    /** A cabeca: duas mandibulas, quatro presas, lingua e olhos que brilham. */
    public static void head(Pen p, Vec3 o, Vec3 d, double r, double jaw, double gone, double light, boolean shade, long seed) {
        Vec3 s = side(d), n = s.cross(d);
        double open = jaw * .75, w = r * 1.35;
        Vec3 du = turn(d, n, open * .55), nu = turn(n, d.scale(-1), open * .55), dl = turn(d, n, -open), nl = turn(n, d.scale(-1), -open);
        p.ink(Ramp.INK, 1, gone).place(Math.min(.95, light + .15)).shade(.05).seed(seed);
        p.box(o.add(d.scale(r * .3)).add(n.scale(r * .15)), s.scale(w), n.scale(r * .62), d.scale(r * .9));
        Vec3 top = o.add(d.scale(r * .7)).add(n.scale(r * .30));
        p.box(top.add(du.scale(r * 1.15)), s.scale(w * .84), nu.scale(r * .40), du.scale(r * 1.25));
        p.box(top.add(du.scale(r * 2.3)), s.scale(w * .58), nu.scale(r * .32), du.scale(r * .5));
        Vec3 low = o.add(d.scale(r * .6)).subtract(n.scale(r * .30));
        if (!shade) p.ink(Ramp.LIME, 1, gone).place(Math.min(.98, light + .3)).seed(seed + 1);
        p.box(low.add(dl.scale(r * 1.1)), s.scale(w * .74), nl.scale(r * .20), dl.scale(r * 1.35));
        if (!shade) p.box(top.add(du.scale(r * .6)).add(nu.scale(r * .42)), s.scale(w * .34), nu.scale(r * .10), du.scale(r * .7));
        // Por dentro da boca
        if (jaw > .05 && !shade) {
            p.ink(Ramp.BLOOD, 1, gone).place(Math.min(.98, light + .3)).seed(seed + 2);
            p.box(low.add(dl.scale(r * 1.05)).add(nl.scale(r * .22)), s.scale(w * .56), nl.scale(r * .05), dl.scale(r * 1.1));
        }
        if (jaw > .05) for (int i = -1; i <= 1; i += 2) {
            p.ink(Ramp.WHITE, 1, gone).seed(seed + 3);
            Vec3 root = top.add(du.scale(r * 2.3)).add(s.scale(i * w * .42)).subtract(nu.scale(r * .25));
            p.spike(root, root.subtract(nu.scale(r * 1.05)).subtract(du.scale(r * .15)), r * .16);
            root = low.add(dl.scale(r * 2.1)).add(s.scale(i * w * .46)).add(nl.scale(r * .15));
            p.spike(root, root.add(nl.scale(r * .6)), r * .12);
        }
        double flick = Math.sin(p.now * 1.1 + seed) * .5 + .5;
        if (jaw < .6 && flick > .35 && gone < .5) for (int i = -1; i <= 1; i += 2) {
            Vec3 tip = o.add(d.scale(r * (3.4 + .9 * flick)));
            p.ink(Ramp.FLESH, .9, gone).seed(seed);
            p.streak(o.add(d.scale(r * 2.6)), tip.add(s.scale(i * r * .32 * flick)), r * .09);
        }
        for (int i = -1; i <= 1; i += 2) {
            Vec3 eye = top.add(du.scale(r * .55)).add(s.scale(i * w * .80)).add(nu.scale(r * .26));
            p.ink(Ramp.LIME, 1, gone * .8).seed(seed + 5);
            p.board(Cell.GLOW, 0, eye, r * .62, 0);
            p.ink(Ramp.WHITE, 1, gone * .8);
            p.board(Cell.GLOW, 0, eye, r * .26, 0);
        }
    }

    private static Vec3 bend(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double u) {
        double v = 1 - u;
        return a.scale(v * v * v).add(b.scale(3 * v * v * u)).add(c.scale(3 * v * u * u)).add(d.scale(u * u * u));
    }

    /** O olho da vibora: a iris e um corte em pe. */
    private static void eye(Pen p, Vec3 o, double size, double open, double gone, boolean awake, long seed) {
        if (open <= .02 || gone >= 1) return;
        p.ink(main(awake), 1, gone).seed(seed);
        p.rift(o.subtract(p.right.scale(size)), o.add(p.right.scale(size)), p.up, size * .52 * open, 0);
        p.ink(main(awake), .9, gone).seed(seed + 1);
        p.board(Cell.GLOW, 0, o, size * .62 * Math.min(1, open), 0);
        p.ink(Ramp.INK, 1, gone).place(.3).seed(seed + 2);
        p.board(Sink.SMOKE, Cell.THORN, 0, o, size * .42 * open, Math.PI);
        p.ink(Ramp.WHITE, 1, gone).seed(seed + 3);
        p.shaft(o.subtract(p.up.scale(size * .40 * open)), o.add(p.up.scale(size * .40 * open)), size * .05);
    }

    // ================================================================ POLVORA

    /** O clarao na boca do cano: estrela, cone e um fio de fumaca que fica. */
    public static void flash(Pen p, Vec3 o, Vec3 way, double size, boolean awake, boolean own, double light, double t, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        double s = size * (own ? .62 : 1);
        if (t < 2.6) {
            double k = t / 2.6;
            p.ink(Ramp.WHITE, 1, k * .7).seed(seed);
            p.board(Cell.BURST_0, frame(Cell.BURST_0, k), o.add(d.scale(.12 * s)), .36 * s * (1 + .4 * k), chance(seed, 2) * 6);
            p.ink(main(awake), 1, k).seed(seed + 1);
            p.board(Cell.GLOW, 0, o, .55 * s, 0);
            // Cinco linguas de fogo: a maior para a frente, as outras abrem dos lados.
            for (int i = 0; i < 5; i++) {
                Vec3 a = i == 0 ? d : d.scale(.35).add(turn(x, y, i * Math.PI / 2 + chance(seed, i) * .8)).normalize();
                p.ink(i == 0 ? Ramp.WHITE : main(awake), 1, k).seed(seed + i);
                p.streak(o, o.add(a.scale((i == 0 ? 1.05 : .48) * s * (.7 + .6 * chance(seed, i + 9)))), (i == 0 ? .11 : .06) * s * (1 - k));
            }
        }
        if (own && t > 9 || size < .6) return;
        p.ink(Ramp.STEAM, .55).place(light);
        for (int i = 0; i < 3; i++) {
            double age = (t - 1 - i * 1.2) / 13;
            if (age <= 0 || age >= 1) continue;
            p.board(Sink.SMOKE, Cell.PUFF_1, frame(Cell.PUFF_1, age), o.add(d.scale(.15 + .5 * out(age))).add(0, .5 * age, 0), (.09 + .20 * age) * size, chance(seed, i) * 3);
        }
    }

    /** O risco da bala e o que ela faz onde bate. */
    public static void tracer(Pen p, Vec3 a, Vec3 b, boolean fang, boolean small, boolean awake, double light, double t, long seed) {
        Vec3 way = b.subtract(a);
        double far = way.length();
        if (far < .2) return;
        Vec3 d = way.scale(1 / far);
        double head = Math.min(1, (t + .55) * 9 / Math.max(9, far)), tail = Math.clamp((t - .4) * 7 / Math.max(7, far), 0, 1), w = small ? .6 : 1;
        if (tail < 1 && t < 5) {
            p.ink(fang ? Ramp.LIME : main(awake), 1, ease(t / 5)).seed(seed);
            p.beam(a.lerp(b, tail), a.lerp(b, head), .055 * w);
            p.ink(Ramp.WHITE, 1, ease(t / 4)).seed(seed + 1);
            p.streak(a.lerp(b, Math.max(tail, head - .5)), a.lerp(b, head), .034 * w);
            if (fang) for (int j = 0; j < 2; j++) {
                // A Presa deixa dois fios que se enroscam, como duas cobras.
                int n = Math.clamp((int) (far * 2), 8, 36);
                Rib[] ribs = new Rib[n + 1];
                Vec3 x = side(d), y = x.cross(d);
                for (int i = 0; i <= n; i++) {
                    double u = tail + (head - tail) * i / n, q = u * far * 1.7 + j * Math.PI - t * .6, r = .13 + .05 * t;
                    Vec3 o = a.add(d.scale(far * u)), s = turn(x, y, q);
                    ribs[i] = new Rib(o.add(s.scale(r * .6)), o.add(s.scale(r)), Math.min(1, u * 5), ease(t / 6));
                }
                p.ink(j == 0 ? Ramp.LIME : Ramp.WHITE).seed(seed + j);
                p.wake(ribs);
            }
        }
        double hit = t - far / 30;
        if (hit < 0) return;
        if (hit < 4) {
            p.ink(Ramp.WHITE, 1, hit / 5).seed(seed + 4);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, hit / 4), b.subtract(d.scale(.1)), .30 * w, chance(seed, 7) * 6);
        }
        p.ink(fang ? Ramp.LIME : Ramp.SPARK).seed(seed);
        p.sparks(b, d.scale(-1), 1.0, small ? 4 : 8, 1.3 * w, hit, 8, .018, seed);
        if (small) return;
        p.ink(Ramp.DUSTY, .7).place(light);
        p.smoke(b.subtract(d.scale(.15)), .18, .25, 2, .20, hit / 12, seed);
    }

    /** A capsula pula para o lado, gira e quica no chao. */
    public static void casing(Pen p, Vec3 from, Vec3 throwTo, double floor, double light, double t, double life, long seed) {
        double vx = .9 + .5 * chance(seed, 1), up = .17 + .05 * chance(seed, 2), g = .032, y = from.y + up * t - g * t * t / 2, land = (up + Math.sqrt(up * up + 2 * g * Math.max(.01, from.y - floor - .03))) / g;
        if (t > land) {
            double u = t - land, v = .11;
            y = floor + .03 + Math.max(0, v * u - g * u * u / 2);
        }
        double go = (1 - Math.exp(-t * .14)) * vx;
        Vec3 o = new Vec3(from.x + throwTo.x * go, y, from.z + throwTo.z * go);
        double a = t * (t > land + 7 ? 0 : 1.1) + seed, b = chance(seed, 4) * 6;
        Vec3 d = new Vec3(Math.cos(a) * Math.cos(b), Math.sin(a) * (t > land + 7 ? 0 : 1), Math.cos(a) * Math.sin(b)).normalize(), s = side(d), n = s.cross(d);
        p.ink(Ramp.GOLD, 1, ease((t - life + 6) / 6)).place(Math.min(.98, light + .3)).shade(.1).seed(seed);
        p.box(o, s.scale(.017), n.scale(.017), d.scale(.045));
    }

    /** Os canos puxam luz antes do tiro grande. */
    public static void charge(Pen p, Vec3 o, Vec3 look, boolean awake, double t, double life, long seed) {
        Vec3 d = look.normalize(), x = side(d), y = x.cross(d);
        double k = Math.min(1, t / life), fade = t > life - 1 ? 1 : 0;
        if (fade >= 1) return;
        for (int i = 0; i < 18; i++) {
            double q = (t * .11 + chance(seed, i)) % 1, w = i * 2.39996 + q * 2.2, r = 1.5 * (1 - q);
            Vec3 s = turn(x, y, w), e = turn(x, y, w + .22);
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? main(awake) : soft(awake), Math.sin(Math.PI * q) * Math.min(1, t / 3)).seed(seed + i);
            p.streak(o.add(s.scale(r)).subtract(d.scale(.5 * r)), o.add(e.scale(r * .8)).subtract(d.scale(.4 * r)), .020);
        }
        p.ink(main(awake), .7 + .3 * k).seed(seed);
        p.board(Cell.GLOW, 0, o, .18 + .42 * in(k), 0);
        p.ink(Ramp.WHITE);
        p.board(Cell.GLOW, 0, o, .07 + .17 * in(k), 0);
        for (int i = 0; i < 2; i++) {
            double q = (t / life * 2 + i * .5) % 1;
            p.ink(soft(awake), 1 - q * .3, .2).seed(seed + i);
            p.ring(o, x, y, .95 * (1 - q) + .08, .03 + .03 * q);
        }
    }

    /** Tecla 1: dois tiros que se trancam e viram um. */
    public static void twin(Pen p, Vec3 a, Vec3 b, Vec3 way, boolean awake, boolean own, double light, double t, double life, long seed) {
        Vec3 w = b.subtract(a);
        double far = w.length();
        if (far < .3) return;
        Vec3 d = w.scale(1 / far), x = side(d), y = x.cross(d);
        double burn = ease((t - 2) / (life - 4)), head = out(t / 2.2);
        p.ink(Ramp.GOLD, 1, burn).seed(seed);
        p.beam(a, a.add(d.scale(far * head)), .30 * (1 - .5 * t / life));
        p.ink(Ramp.WHITE, 1, burn * .9).seed(seed + 1);
        p.beam(a, a.add(d.scale(far * head)), .13);
        for (int i = 0; i < 2; i++) {
            int n = Math.clamp((int) (far * 2.4), 14, 60);
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n * head, q = u * far * .75 + i * Math.PI - t * .35, r = (.30 + .30 * out(t / life)) * Math.min(1, .25 + u * far * .25);
                Vec3 o = a.add(d.scale(far * u)), s = turn(x, y, q);
                ribs[j] = new Rib(o.add(s.scale(r * .66)), o.add(s.scale(r)), Math.min(1, u * 8), burn + .2 * (1 - u));
            }
            // Uma trança preta e dourada, a outra marfim: uma de cada pistola.
            p.ink(i == 0 ? Ramp.GOLD : Ramp.WEB).seed(seed + i * 7);
            p.wake(ribs);
        }
        for (int i = 0; i < 3; i++) {
            double age = (t - i * .8) / 9;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? Ramp.GOLD : Ramp.WEB, 1, ease(age)).seed(seed + i);
            p.ring(a.add(d.scale(.9 + i * 1.5)), x, y, (own ? .5 : .35) + (1.25 - .2 * i) * out(age), .24 * (1 - age) + .02, -.5 * (1 - age));
        }
        if (t < 5) {
            p.ink(Ramp.WHITE, 1, t / 6).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 5), a.add(d.scale(.3)), own ? .55 : .95, seed);
        }
        p.ink(Ramp.SMOKE, own ? .5 : 1).place(light);
        for (int i = 0; i < 4; i++) p.smoke(a.add(d.scale(.8 + far * .22 * i)), .45, .5, 3, .34, (t - 1 - i * .5) / 15, seed + i);
    }

    /** Tecla 1 desperta: duas cobras de luz trancadas num feixe que segue a mira. pulse sobe a cada dano. */
    public static void beam(Pen p, Vec3 a, Vec3 b, boolean own, double light, double t, double life, long seed) {
        Vec3 w = b.subtract(a);
        double far = w.length();
        if (far < .3) return;
        Vec3 d = w.scale(1 / far), x = side(d), y = x.cross(d);
        double grow = .55 + .45 * Math.min(1, t / life), beat = 1 + .22 * (1 - ease((t % 4) / 3)), close = ease((t - life + 1.5) / 1.5), head = out(t / 2.5), wide = grow * beat * (1 - .8 * close) * (own ? .8 : 1);
        Vec3 end = a.add(d.scale(far * head));
        p.ink(Ramp.LIME, 1, .05 + close).seed(seed);
        p.beam(a, end, .62 * wide);
        p.ink(Ramp.WHITE, 1, close).seed(seed + 1);
        p.beam(a, end, .30 * wide);
        for (int i = 0; i < 3; i++) {
            int n = Math.clamp((int) (far * 2.2), 14, 64);
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n * head, q = u * far * .62 + i * Math.TAU / 3 - t * .9, r = wide * (.62 + .18 * Math.sin(u * far * 1.3 - t * 1.4)) * Math.min(1, .3 + u * far * .3);
                Vec3 o = a.add(d.scale(far * u)), s = turn(x, y, q);
                ribs[j] = new Rib(o.add(s.scale(r * .70)), o.add(s.scale(r)), Math.min(1, u * 8), .1 + close);
            }
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? Ramp.LIME : Ramp.GOLD).seed(seed + i * 5);
            p.wake(ribs);
        }
        for (int i = 0; i < 5; i++) {
            double q = (t * .13 + i / 5.0) % 1;
            p.ink(i % 2 == 0 ? Ramp.LIME : Ramp.WHITE, 1 - q * .5, .3 * q + close).seed(seed + i);
            p.ring(a.add(d.scale(far * q)), x, y, wide * (1.0 + .5 * q), .13, -.5);
        }
        p.ink(Ramp.WHITE, 1, close).seed(seed);
        p.board(Cell.BURST_0, p.loop(Cell.BURST_0, .8, 0), a, (own ? .35 : .75) * wide, t);
        if (head < 1) return;
        p.board(Cell.BURST_BIG, p.loop(Cell.BURST_BIG, .7, 0), end.subtract(d.scale(.3)), 1.1 * wide, t * .7);
        p.ink(Ramp.LIME);
        double spray = t % 5;
        p.sparks(end.subtract(d.scale(.2)), d.scale(-1), 1.3, 14, 3.2, spray, 7, .035, seed + (long) (t / 5));
        p.ink(Ramp.SMOKE).place(light);
        p.smoke(end, 1.0, .8, 4, .6, (t % 8) / 8, seed + (long) (t / 8));
    }

    /** Explosao. big = a do fim do feixe. */
    public static void blast(Pen p, Vec3 o, double r, boolean big, boolean awake, double light, double t, double life, long seed) {
        double k = t / life;
        if (t < 9) {
            p.ink(Ramp.WHITE, 1, t / 10).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), o, r * .62, seed);
            p.ink(main(awake), .85, t / 9).seed(seed + 1);
            p.bubble(o, r * (.35 + .65 * out(t / 7)));
        }
        for (int i = 0; i < 3; i++) {
            double age = (t - i * 1.3) / 12;
            if (age <= 0 || age >= 1) continue;
            Vec3 n = polar(seed + i * 2.1, .7, 1).normalize(), x = side(n), y = x.cross(n);
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? main(awake) : soft(awake), 1, ease(age)).seed(seed + i);
            p.ring(o, x, y, r * 1.15 * out(age), .34 * r * .3 * (1 - age) + .02);
        }
        // Linguas de fogo que viram fumaca
        for (int i = 0; i < (big ? 18 : 10); i++) {
            double age = t / (8 + 7 * chance(seed, i));
            if (age >= 1) continue;
            Vec3 d = polar(i * 2.39996, 1, .2 + 1.2 * chance(seed, i + 20)).normalize(), at = o.add(d.scale(r * (.3 + .75 * out(age))));
            p.ink(i % 3 == 0 ? Ramp.SPARK : main(awake), 1, ease((age - .3) / .7)).seed(seed + i);
            p.board(Cell.FLAME_0, frame(Cell.FLAME_0, age), at, r * .24 * (1 - .4 * age), i);
            p.ink(Ramp.SMOKE, .9).place(light);
            p.smoke(at, r * .2, .8, 1, r * .17, (t - 3) / (life - 4), seed + i);
        }
        p.ink(awake ? Ramp.LIME : Ramp.SPARK);
        p.sparks(o, UP, 2.4, big ? 34 : 18, r * 1.3, t, 14, .035, seed);
        if (!big) return;
        p.ink(Ramp.WHITE, 1, ease(t / 8)).seed(seed);
        for (int i = 0; i < 6; i++) {
            Vec3 d = polar(i * Math.TAU / 6 + seed, 1, .4).normalize();
            p.shaft(o, o.add(d.scale(r * 1.5 * out(t / 5))), .09 * (1 - Math.min(1, t / 8)));
        }
        p.ink(Ramp.LIME, 1, ease((k - .2) / .8)).seed(seed + 9);
        p.floor(Cell.CRACK_0, 0, new Vec3(o.x, o.y - .95, o.z), r * .8, seed);
    }

    // ================================================================ RICOCHETE

    /** Quem levou bala do leque fica com um olho aberto em cima. */
    public static void mark(Pen p, Vec3 head, boolean awake, double t, double life, long seed) {
        double open = ease(t / 4) * (1 - ease((t - life + 6) / 6)) * (Math.sin(p.now * .21 + seed) > .97 ? .1 : 1);
        eye(p, head.add(0, .48 + .05 * Math.sin(p.now * .15), 0), .30, open, 0, awake, seed);
        if (t < 8) {
            p.ink(Ramp.WHITE, 1, t / 8).seed(seed);
            p.ring(head.add(0, .48, 0), p.right, p.up, .2 + .5 * out(t / 8), .07 * (1 - t / 8) + .01);
        }
    }

    /** Um salto da bala de um corpo para o outro. */
    public static void hop(Pen p, Vec3 a, Vec3 b, int i, boolean bare, boolean awake, double t, long seed) {
        if (t < 0) return;
        double head = Math.min(1, (t + .4) / 1.6), burn = ease((t - 1.5) / 8);
        p.ink(main(awake), 1, burn).seed(seed + i);
        p.beam(a, a.lerp(b, head), .085);
        p.ink(Ramp.WHITE, 1, burn * 1.1).seed(seed + i + 1);
        p.streak(a, a.lerp(b, head), .05);
        if (bare || head < 1) return;
        double k = (t - 1.2) / 8;
        if (k >= 1 || k < 0) return;
        Vec3 d = b.subtract(a).normalize(), x = side(d), y = x.cross(d);
        p.ink(Ramp.WHITE, 1, k).seed(seed + i);
        p.board(Cell.BURST_1, frame(Cell.BURST_1, k), b, .55, i);
        p.ink(soft(awake), 1, ease(k));
        p.ring(b, x, y, .25 + .8 * out(k), .14 * (1 - k) + .02);
        p.ink(Ramp.SPARK);
        p.sparks(b, d, .9, 12, 1.9, t - 1.2, 9, .026, seed + i);
    }

    /** A moeda sobe girando, fica quase parada no alto e espera o tiro. */
    public static void coin(Pen p, Vec3 from, Vec3 at, double light, double t, double life, long seed) {
        double k = out(t / 11), drop = in((t - life + 14) / 14);
        Vec3 o = from.lerp(at, k).add(0, 1.1 * Math.sin(Math.PI * Math.min(1, t / 11)) * .5 + .08 * Math.sin(t * .2 + seed) - 7 * drop, 0);
        double a = t * (.95 - .65 * ease((t - 8) / 8)) + seed;
        Vec3 n = new Vec3(Math.cos(a), .25, Math.sin(a)).normalize(), x = side(n), y = x.cross(n);
        double gone = ease((t - life + 5) / 5);
        for (int i = 0; i < 3; i++) {
            Vec3 u = turn(x, y, i * Math.PI / 3), v = turn(x, y, i * Math.PI / 3 + Math.PI / 2);
            p.ink(Ramp.GOLD, 1, gone).place(Math.min(.98, light + .45)).shade(.12).seed(seed);
            p.box(o, u.scale(.21), v.scale(.115), n.scale(.026));
        }
        p.ink(Ramp.LIME, 1, gone).seed(seed + 1);
        p.box(o, x.scale(.03), y.scale(.13), n.scale(.034));
        double blink = (p.now * .06 + seed * .37) % 1;
        if (blink < .3) {
            p.ink(Ramp.WHITE, 1, gone);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, blink / .3), o.add(.1, .12, 0), .26, 0);
        }
        p.ink(Ramp.GOLD, .5, gone);
        p.board(Cell.GLOW, 0, o, .34, 0);
    }

    /** O tiro na moeda. */
    public static void coinHit(Pen p, Vec3 a, Vec3 at, double t, double life, long seed) {
        p.ink(Ramp.LIME, 1, ease(t / 6)).seed(seed);
        p.beam(a, a.lerp(at, Math.min(1, (t + .5) * .9)), .07);
        p.ink(Ramp.WHITE, 1, ease(t / 5));
        p.streak(a, a.lerp(at, Math.min(1, (t + .5) * .9)), .045);
        if (t < .6) return;
        double k = t / life;
        p.ink(Ramp.WHITE, 1, k).seed(seed);
        p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, k), at, .9, seed);
        p.ink(Ramp.GOLD, 1, ease(k)).seed(seed + 1);
        p.ring(at, X, Z, 1.6 * out(k), .20 * (1 - k) + .02);
        p.ring(at, p.right, p.up, 1.1 * out(k), .14 * (1 - k) + .02);
        p.ink(Ramp.SPARK);
        p.sparks(at, UP.scale(-1), 1.5, 22, 2.4, t, 13, .035, seed);
    }

    /** A moeda virou bala, e a bala cai em pe. */
    public static void rain(Pen p, Vec3 from, Vec3 to, int j, double light, double t, double life, long seed) {
        double fly = 3.4 + j, k = Math.min(1, t / fly);
        Vec3 top = to.add(0, Math.max(3, from.y - to.y + 2.5), 0);
        DoubleFunction<Vec3> path = u -> bend(from, from.add(0, 2.2, 0).lerp(top, .35), top, to, u);
        int n = 12;
        Rib[] ribs = new Rib[n + 1];
        double burn = ease((t - fly) / 6), tail = Math.max(0, k - .55) * ease(t / fly);
        for (int i = 0; i <= n; i++) {
            Vec3 o = path.apply(tail + (k - tail) * i / n), s = p.right.scale(.06 * i / n);
            ribs[i] = new Rib(o.subtract(s), o.add(s), (double) i / n, burn);
        }
        p.ink(Ramp.LIME).seed(seed + j);
        p.wake(ribs);
        double hit = t - fly;
        if (hit < 0) {
            p.ink(Ramp.WHITE);
            p.board(Cell.GLOW, 0, path.apply(k), .13, 0);
            return;
        }
        double q = hit / (life - fly);
        if (q >= 1) return;
        p.ink(Ramp.WHITE, 1, ease(q)).seed(seed);
        p.shaft(to, to.add(0, 3.4 * (1 - q), 0), .10 * (1 - q));
        p.ink(Ramp.LIME, 1, ease(q));
        p.ring(to, X, Z, .9 * out(q), .14 * (1 - q) + .02, .2);
        p.board(Cell.BURST_1, frame(Cell.BURST_1, q), to, .42, j);
        p.ink(Ramp.DUSTY, .8).place(light);
        p.dust(to.subtract(0, .1, 0), .6, 4, .22, hit / 12, seed);
    }

    // ================================================================ UZI E COICE

    /** O calor do cano, enquanto a rajada dura. heat de 0 a 1. */
    public static void heat(Pen p, Vec3 o, Vec3 way, double heat, boolean awake, double light, long seed) {
        if (heat <= .05) return;
        p.ink(awake ? Ramp.LIME : Ramp.BLAST, .75 * heat).seed(seed);
        p.board(Cell.GLOW, 0, o.subtract(way.scale(.15)), .30 * heat, 0);
        p.ink(Ramp.STEAM, .5 * heat).place(light);
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .07 + i / 3.0) % 1;
            p.board(Sink.SMOKE, Cell.PUFF_0, frame(Cell.PUFF_0, k), o.subtract(way.scale(.2)).add(.05 * Math.sin(p.now * .3 + i * 2), .55 * k, 0), .07 + .14 * k, i);
        }
    }

    /** O bafo: a cabeca de uma cobra de vapor sai dos canos com a boca aberta e engole o que esta na frente. */
    public static void steam(Pen p, Vec3 o, Vec3 look, double range, double light, double t, double life, long seed) {
        Vec3 d = look.normalize(), x = side(d), y = x.cross(d);
        double k = t / life, far = range * out(t / 8);
        p.ink(Ramp.STEAM).place(Math.min(.98, light + .15));
        for (int i = 0; i < 26; i++) {
            double born = i * .22, age = (t - born) / (life - 7);
            if (age <= 0 || age >= 1) continue;
            double q = .25 + .75 * chance(seed, i), r = range * q * out(age) * .42;
            p.board(Sink.SMOKE, i % 2 == 0 ? Cell.PUFF_0 : Cell.PUFF_2, frame(Cell.PUFF_0, age), o.add(d.scale(range * q * out(age))).add(turn(x, y, i * 2.39996).scale(r)), .3 + 1.0 * age * q, i);
        }
        snake(p, u -> o.add(d.scale(far * u)).add(x.scale(.35 * Math.sin(u * 7 - t * .7) * (1 - u))).subtract(y.scale(.2)), .34, 12, ease(t / 4) * (1 - ease((t - 9) / 3)), ease((t - 8) / 7), light, false, seed);
        for (int i = 0; i < 3; i++) {
            double age = (t - i * 2) / 11;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : Ramp.LIME, 1, ease(age)).seed(seed + i);
            p.ring(o.add(d.scale(.5 + range * .75 * out(age))), x, y, .4 + 2.0 * out(age), .3 * (1 - age) + .02, -.5);
        }
    }

    /** O tiro que o empurra: um cone de polvora para um lado e o rastro dele para o outro. */
    public static void recoil(Pen p, Vec3 o, Vec3 look, double range, boolean awake, boolean own, double light, double t, double life, long seed) {
        Vec3 d = look.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 12; i++) {
            double q = .6 + .4 * chance(seed, i), k = t / (5 + 3 * chance(seed, i + 30));
            if (k >= 1) continue;
            Vec3 a = d.add(turn(x, y, i * 2.39996).scale(.12 + .5 * chance(seed, i + 50))).normalize();
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(awake), 1, ease(k)).seed(seed + i);
            p.streak(o.add(a.scale(range * q * .8 * in(k))), o.add(a.scale(range * q * out(k * 1.4 + .15))), .07 * (1 - k * .5));
        }
        for (int i = 0; i < 4; i++) {
            double age = (t - i * .7) / 11;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i % 2 == 1 ? main(awake) : soft(awake), 1, ease(age)).seed(seed + i);
            p.ring(o.add(d.scale(.5 + i * 1.1 * out(age))), x, y, .3 + (1.0 + .45 * i) * out(age), .32 * (1 - age) + .02, -.6 * (1 - age));
        }
        if (t < 5) {
            p.ink(Ramp.WHITE, 1, t / 6).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 5), o.add(d.scale(.4)), own ? .7 : 1.25, seed);
        }
        p.ink(Ramp.SMOKE).place(light);
        for (int i = 0; i < 7; i++) p.smoke(o.add(d.scale(.6 + i * .7)), .3 + .15 * i, .4, 2, .30 + .05 * i, (t - i * .5) / 17, seed + i);
    }

    /** Fica atras de quem esta no ar por causa do coice. */
    public static void trail(Pen p, Vec3 o, Vec3 going, boolean awake, double light, long seed) {
        if (going.lengthSqr() < .02) return;
        Vec3 d = going.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 6; i++) {
            double k = (p.now * .13 + i / 6.0) % 1;
            Vec3 s = turn(x, y, i * 2.4).scale(.45);
            p.ink(i % 2 == 0 ? Ramp.WHITE : main(awake), .8 * Math.sin(Math.PI * k)).seed(seed + i);
            p.streak(o.add(s).subtract(d.scale(1.9 * k + .9)), o.add(s).subtract(d.scale(1.9 * k + .2)), .022);
        }
    }

    public static void landing(Pen p, Vec3 feet, boolean awake, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.7, 12, .40, t / 16, seed);
        double k = t / 11;
        if (k >= 1) return;
        p.ink(soft(awake), 1, ease(k)).seed(seed);
        p.ring(feet.add(0, .12, 0), X, Z, .4 + 1.7 * out(k), .16 * (1 - k) + .02, .2);
    }

    // ================================================================ SEIS VIBORAS

    /** A bala e uma cobrinha: sai torta, acha o alvo e entra nele. */
    public static void viper(Pen p, Vec3 a, Vec3 b, Vec3 look, int hand, int n, double light, double t, double life, long seed) {
        Vec3 x = side(look), wide = x.scale((hand == 2 ? -1 : hand == 1 ? 1 : 0) * (2.2 + .5 * n)).add(0, 1.0 + .9 * (n % 3) - (n == 5 ? -1.5 : 0), 0);
        double far = a.distanceTo(b), k = ease(Math.min(1, (t + .3) / life) * .5 + .5) * 2 - 1;
        DoubleFunction<Vec3> path = u -> bend(a, a.add(look.scale(far * .35)).add(wide), b.add(wide.scale(-.45)).subtract(look.scale(far * .15)), b, Math.clamp(u, 0, 1));
        double tail = Math.max(0, k - 2.2 / Math.max(2.5, far));
        double gone = ease((t - life) / 4);
        if (t < life + 1) snake(p, u -> path.apply(tail + (k - tail) * u), .085, 9, .8 * ease((k - .6) / .3), gone, light, false, seed);
        int m = 22;
        Rib[] ribs = new Rib[m + 1];
        for (int i = 0; i <= m; i++) {
            double u = k * i / m;
            Vec3 o = path.apply(u), s = p.facing(path.apply(Math.min(1, u + .02)).subtract(path.apply(Math.max(0, u - .02))), o).scale(.07 * (.3 + .7 * i / m));
            ribs[i] = new Rib(o.subtract(s), o.add(s), Math.pow((double) i / m, 1.5), ease((t - life + 2) / 8) + .2 * (1 - (double) i / m));
        }
        p.ink(Ramp.LIME).seed(seed + 2);
        p.wake(ribs);
    }

    /** Presa no corpo, pisca cada vez mais depressa. */
    public static void stuck(Pen p, Vec3 body, double wide, double high, int n, double light, double t, double life, long seed) {
        double w = n * 2.39996 + seed, k = t / life;
        Vec3 o = body.add(polar(w, wide * .5 + .03, (chance(seed, n) - .5) * high * .6)), out = polar(w, 1, 0);
        snake(p, u -> o.add(turn(side(out), UP, u * 8).scale(.15 * (1 - .45 * u))).add(out.scale(.05 + .09 * u)), .045, 9, 0, 0, light, false, seed);
        double blink = Math.sin(t * (.55 + 1.5 * k * k)) > .1 ? 1 : .25;
        p.ink(k > .7 ? Ramp.WHITE : Ramp.LIME, blink);
        p.board(Cell.GLOW, 0, o.add(out.scale(.14)), .16 + .22 * k * blink, 0);
        double ring = (t * (.06 + .12 * k)) % 1;
        p.ink(Ramp.LIME, ring).seed(seed);
        p.ring(o.add(out.scale(.1)), p.right, p.up, .55 * (1 - ring) + .05, .025);
    }

    // ================================================================ NINHADA

    /** As duas armas abertas como uma boca, com luz juntando na garganta. */
    public static void maw(Pen p, Vec3 up, Vec3 low, Vec3 look, double t, double life, long seed) {
        Vec3 o = up.lerp(low, .5);
        double k = Math.min(1, t / (life - 4));
        if (t > life - 3.5) return;
        charge(p, o, look, true, t, life, seed);
        p.ink(Ramp.LIME, .9 * k).seed(seed);
        p.bolt(up, o, .03, seed, .25, 0);
        p.bolt(low, o, .03, seed + 5, .25, 0);
        for (int i = 0; i < 5; i++) {
            double w = t * .25 + i * Math.TAU / 5;
            Vec3 x = side(look), y = x.cross(look);
            DoubleFunction<Vec3> ring = u -> o.add(turn(x, y, w + u * .95).scale(.62 - .12 * k)).add(look.scale(.10 * Math.sin(u * 5 + t * .4)));
            snake(p, ring, .05 * ease(t / 5), 7, 0, 1 - ease(t / 6), .9, false, seed + i);
        }
    }

    /** A bala grande com as cobras que sobraram em volta dela. */
    public static void brood(Pen p, Vec3 a, Vec3 b, int spare, boolean own, double light, double t, double life, long seed) {
        Vec3 w = b.subtract(a);
        double far = w.length();
        if (far < .3) return;
        Vec3 d = w.scale(1 / far), x = side(d), y = x.cross(d);
        double go = Math.min(far, (t + .5) * 3.0), burn = ease((t - 4) / (life - 6));
        Vec3 o = a.add(d.scale(go));
        p.ink(Ramp.LIME, 1, burn).seed(seed);
        p.beam(a, o, .30);
        p.ink(Ramp.WHITE, 1, burn).seed(seed + 1);
        p.beam(a, o, .12);
        if (go < far) {
            p.ink(Ramp.WHITE);
            p.board(Cell.GLOW, 0, o, .75, 0);
            p.board(Cell.BURST_1, p.loop(Cell.BURST_1, 1, 0), o, .55, t);
        }
        for (int i = 0; i < spare; i++) {
            double q = i * Math.TAU / 5, tail = Math.max(0, go - 4.4);
            snake(p, u -> { double s = tail + (go - tail) * u; return a.add(d.scale(s)).add(turn(x, y, q + s * .8).scale(.8 + .02 * s)); }, .19, 16, .8, ease((t - far / 3 - 3) / 8), light, false, seed + i);
        }
        for (int i = 0; i < 4; i++) {
            double age = (t - i * .9) / 10;
            if (age <= 0 || age >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.LIME, 1, ease(age)).seed(seed + i);
            p.ring(a.add(d.scale(.8 + i * 2)), x, y, (own ? .6 : .4) + 1.4 * out(age), .26 * (1 - age) + .02, -.55 * (1 - age));
        }
        double hit = t - far / 3;
        if (hit > 0 && hit < 9) {
            p.ink(Ramp.WHITE, 1, hit / 9).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, hit / 9), b.subtract(d.scale(.2)), 1.3, seed);
        }
        p.ink(Ramp.SMOKE).place(light);
        for (int i = 0; i < 4; i++) p.smoke(a.add(d.scale(1 + far * .2 * i)), .5, .5, 3, .36, (t - 1 - i * .6) / 15, seed + i);
    }

    /** Cada cobra pula, morde, sobe enrolada e aperta. tight = quando aperta. */
    public static void coil(Pen p, Vec3 from, Vec3 feet, double wide, double high, Vec3 look, int n, double bite, double tight, double light, double t, double life, long seed) {
        double wrap = ease((t - bite + 1) / 7), squeeze = ease((t - tight + 3) / 3), phase = n * 1.3 + Math.atan2(from.z - feet.z, from.x - feet.x);
        double r = wide * .5 + .20 - .10 * squeeze + .03 * Math.sin(p.now * .5), gone = ease((t - tight - 1) / 7);
        DoubleFunction<Vec3> body = u -> feet.add(polar(phase + u * Math.TAU * 2.1, r * (1 - .12 * u) * (1 - .25 * ease((u - .88) / .12)), .10 + high * .84 * u));
        if (wrap < 1) {
            Vec3 mouth = body.apply(0), x = side(look);
            double go = ease(Math.min(1, (t + .6) / bite)), back = Math.max(0, go - .55);
            Vec3 y = x.cross(look);
            // As cinco saem juntas, torcidas em volta da bala, e cada uma abre para o seu lado antes do bote.
            DoubleFunction<Vec3> leap = u -> from.lerp(mouth, u).add(turn(x, y, n * Math.TAU / 5 + u * 7.5).scale(.95 * Math.pow(Math.max(0, Math.sin(Math.PI * u)), .7))).add(0, .55 * Math.sin(Math.PI * u), 0);
            // Do pulo para o abraco: a cabeca continua subindo pelo corpo e a cauda chega depois.
            snake(p, u -> { double s = u * (1 - back + wrap) + back; return s <= 1 || t < bite - 1 ? leap.apply(Math.min(go, s)) : body.apply(Math.min(1, (s - 1) / Math.max(.2, wrap) * wrap)); }, .20 - .05 * wrap, 20, 1 - wrap, 0, light, false, seed);
        } else snake(p, body, .15, 22, squeeze * (1 - gone), gone, light, false, seed);
        if (t > bite && t < bite + 7) {
            double k = (t - bite) / 7;
            p.ink(Ramp.WHITE, 1, k).seed(seed);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, k), feet.add(0, high * .5, 0), .7, n);
        }
    }

    public static void squeeze(Pen p, Vec3 o, double high, double t, double life, long seed) {
        double k = t / life;
        for (int i = 0; i < 3; i++) {
            double q = Math.clamp(t / 5 - i * .15, 0, 1);
            p.ink(i == 1 ? Ramp.WHITE : Ramp.LIME, 1, ease((t - 4) / 7)).seed(seed + i);
            p.ring(o.add(0, (i - 1) * high * .3, 0), X, Z, .35 + 1.5 * (1 - ease(q)) + 1.8 * out((t - 5) / 8), .11, .1);
        }
        if (t > 4) {
            p.ink(Ramp.LIME);
            p.sparks(o, UP, 2.2, 20, 2.2, t - 4, 11, .035, seed);
        }
        p.ink(Ramp.WHITE, 1, k);
        p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, k), o, .9, seed);
    }

    // ================================================================ BOIUNA

    /**
     * Ela sai do chao enrolada no dono e passa por cima do ombro dele. A boca abre e vira canhao.
     * @param ahead para onde ele olha, no chao. @param aim para onde ele mira. @param charge tick em que a luz comeca a juntar
     */
    public static void serpent(Pen p, Vec3 feet, Vec3 ahead, Vec3 aim, boolean own, double charge, double light, double t, double life, long seed) {
        // Para quem olha pelos olhos dele, a cabeca passa mais longe: ela aparece inteira e nao tampa a mira.
        Vec3 right = side(ahead), head = feet.add(ahead.scale(own ? 3.1 : 1.25)).add(right.scale(own ? 1.75 : 1.05)).add(0, own ? 2.7 : 2.55, 0);
        double grow = ease(t / (charge - 1)), load = Math.clamp((t - charge) / (life - charge), 0, 1), shakeBy = .05 * load * load;
        DoubleFunction<Vec3> body = q -> {
            Vec3 sway = polar(p.now * .16 + q * 9, .06 * (1 - q), 0);
            double a = Math.atan2(ahead.z, ahead.x);
            if (q < .62) {
                double u = q / .62;
                return feet.add(polar(a + 1.2 + u * Math.TAU * 1.55, 1.75 - .25 * u, .30 + 1.15 * u)).add(sway);
            }
            double u = (q - .62) / .38;
            Vec3 start = feet.add(polar(a + 1.2 + Math.TAU * 1.55, 1.5, 1.45));
            return bend(start, start.add(polar(a + 1.2 + Math.TAU * 1.55 + 1.57, 1.5, 1.3)), head.subtract(aim.scale(2.4)).add(0, 1.5, 0), head, u).add(sway.scale(1 - u)).add(Math.sin(t * 9) * shakeBy * u, Math.sin(t * 7) * shakeBy * u, 0);
        };
        double jaw = ease((t - charge + 3) / 6);
        snake(p, q -> body.apply(q * grow), .40, 40, jaw, 0, light, false, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 2.4, 14, .55, t / 22, seed);
        p.ink(Ramp.LIME, .9 * Math.min(1, t / 6)).place(.97).shade(-.2).seed(seed);
        p.floor(Cell.SEAL_EYE, 0, feet, 2.9 * out(t / 12), p.now * .02);
        if (load <= 0) return;
        Vec3 o = head.add(aim.scale(1.25)), x = side(aim), y = x.cross(aim);
        for (int i = 0; i < 26; i++) {
            double q = (t * .075 + chance(seed, i)) % 1, w = i * 2.39996 + q * 2.6, r = 3.4 * (1 - q);
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.LIME, Math.sin(Math.PI * q) * Math.min(1, load * 4)).seed(seed + i);
            p.streak(o.add(turn(x, y, w).scale(r)).add(aim.scale(1.2 * r * (chance(seed, i + 40) - .3))), o.add(turn(x, y, w + .2).scale(r * .78)).add(aim.scale(.95 * r * (chance(seed, i + 40) - .3))), .035);
        }
        p.ink(Ramp.LIME, 1).seed(seed);
        p.board(Cell.GLOW, 0, o, .5 + 1.5 * in(load), 0);
        p.ink(Ramp.WHITE);
        p.board(Cell.GLOW, 0, o, .2 + .7 * in(load), 0);
        for (int i = 0; i < 3; i++) {
            double q = (load * 3 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : Ramp.LIME, q).seed(seed + i);
            p.ring(o, x, y, 2.2 * (1 - q) + .2, .05 + .05 * load);
        }
        if (load > .3) {
            p.ink(Ramp.LIME, load);
            for (int i = 0; i < 3; i++) p.bolt(o, o.add(turn(x, y, i * 2.1 + Math.floor(t * .5)).scale(1.2 + load)), .03, seed + i, .5, 1);
        }
    }

    /** O tiro e ela: o corpo inteiro atravessa o campo. */
    public static void cannon(Pen p, Vec3 from, Vec3 to, boolean own, double flight, double light, double t, double life, long seed) {
        Vec3 w = to.subtract(from);
        double far = w.length();
        if (far < .5) return;
        Vec3 d = w.scale(1 / far), x = side(d), y = x.cross(d);
        double go = far * ease(Math.min(1, t / flight)), length = 13;
        DoubleFunction<Vec3> body = q -> {
            double s = Math.max(-1, go - length * (1 - q)), wave = .75 * Math.min(1, Math.max(0, s) * .25) * (1 - .6 * ease((q - .85) / .15));
            return from.add(d.scale(s)).add(turn(x, y, s * .55 - t * .25).scale(wave));
        };
        if (t < flight + 4) snake(p, body, .62, 34, 1, ease((t - flight + 1) / 5), light, false, seed);
        double burn = ease((t - 8) / (life - 9));
        p.ink(Ramp.LIME, 1, .15 + burn).seed(seed);
        p.beam(from, from.add(d.scale(go)), 1.25 * (1 - .5 * t / life));
        for (int i = 0; i < 4; i++) {
            int n = Math.clamp((int) (far * 1.8), 16, 60);
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, s = u * go, q = s * .42 + i * Math.PI / 2 - t * .5, r = 1.35 * Math.min(1, .3 + s * .2);
                Vec3 o = from.add(d.scale(s)), v = turn(x, y, q);
                ribs[j] = new Rib(o.add(v.scale(r * .72)), o.add(v.scale(r)), Math.min(1, u * 6), .25 * (1 - u) + burn);
            }
            p.ink(i % 2 == 0 ? Ramp.LIME : i == 1 ? Ramp.WHITE : Ramp.GOLD).seed(seed + i * 3);
            p.wake(ribs);
        }
        for (int i = 0; i * 4 < far; i++) {
            double born = flight * Math.sqrt(i * 4 / far) * .7, age = (t - born) / 11;
            if (age <= 0 || age >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.LIME, 1, ease(age)).seed(seed + i);
            p.ring(from.add(d.scale(i * 4 + .8)), x, y, (own && i == 0 ? 1.2 : .8) + 2.0 * out(age), .42 * (1 - age) + .03, -.6 * (1 - age));
            p.ink(Ramp.DUSTY).place(light);
            p.dust(from.add(d.scale(i * 4)).subtract(0, 1.4, 0), 1.8, 5, .5, (t - born) / 18, seed + i);
        }
        if (t < 6) {
            p.ink(Ramp.WHITE, 1, t / 7).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 6), from.add(d.scale(.6)), own ? 1.3 : 2.4, seed);
        }
    }

    /** No fim do caminho ela se enrola, ergue a cabeca e da o bote. bite = tick da mordida, rise = quando comeca a subir. */
    public static void jaws(Pen p, Vec3 floor, Vec3 way, double r, double rise, double bite, double light, double t, double life, long seed) {
        if (t < rise) return;
        Vec3 f = flat(way);
        double up = out((t - rise) / 7), strike = in((t - bite + 2.5) / 2.5), a = Math.atan2(f.z, f.x), gone = ease((t - bite - 5) / 16);
        Vec3 top = floor.add(f.scale(-1.9)).add(0, .6 + 6.8 * up, 0), head = top.lerp(floor.add(0, .9, 0), strike);
        DoubleFunction<Vec3> body = q -> {
            if (q < .66) {
                double u = q / .66;
                return floor.add(polar(a + u * Math.TAU * 2.1, 4.0 - .9 * u, .45 + 1.1 * u));
            }
            double u = (q - .66) / .34;
            Vec3 start = floor.add(polar(a + Math.TAU * 2.1, 3.1, 1.55));
            return bend(start, start.add(polar(a + Math.TAU * 2.1 + 1.57, 2.2, 3.2)), head.add(f.scale(-1.2)).add(0, 3.4 * (1 - .4 * strike), 0), head, u);
        };
        if (gone < 1) snake(p, q -> body.apply(q * Math.min(1, .5 + .5 * up)), .66, 46, t < bite + 1 ? ease((t - rise - 3) / 4) : 1 - ease((t - bite - 1) / 2), gone, light, false, seed);
        p.ink(Ramp.LIME, .95 * up, ease((t - bite) / 20)).place(.97).shade(-.15).seed(seed);
        p.floor(Cell.SEAL_EYE, 0, floor, r * .9 * up, a + t * .03);
        double k = t - bite;
        if (k < 0) {
            p.ink(Ramp.DUSTY).place(light);
            p.dust(floor, 3.6, 14, .6, (t - rise) / 18, seed);
            return;
        }
        // Os dentes do tamanho da area fecham de baixo para cima.
        for (int i = 0; i < 12; i++) {
            double w = i * Math.TAU / 12 + a, close = out(k / 3), melt = ease((k - 7) / 10);
            Vec3 root = floor.add(polar(w, r * .92, -.1)), tip = floor.add(polar(w, r * (.92 - .52 * close), 3.6 * close));
            p.ink(Ramp.WHITE, 1, melt).seed(seed + i);
            p.spike(root, tip, .34 * (1 - .4 * melt));
        }
        p.ink(Ramp.LIME, 1, ease(k / 22)).seed(seed);
        p.front(floor, r * 1.25);
        p.ink(Ramp.LIME, 1, ease((k - 8) / 18)).seed(seed + 1);
        p.floor(Cell.CRACK_0, 0, floor, r * .95, seed);
        for (int i = 0; i < 4; i++) {
            double age = (k - i * 1.5) / 14;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i % 2 == 1 ? Ramp.LIME : Ramp.GOLD, 1, ease(age)).seed(seed + i);
            p.ring(floor.add(0, .3 + .7 * i, 0), X, Z, r * 1.2 * out(age), .7 * (1 - age) + .03, .25);
        }
        if (k < 12) {
            p.ink(Ramp.WHITE, 1, ease(k / 12)).seed(seed);
            p.shaft(floor, floor.add(0, 16, 0), .8 * (1 - k / 12));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, k / 12), floor.add(0, 1.4, 0), 3.4, .3);
            p.ink(Ramp.LIME, .8, k / 12).seed(seed);
            p.bubble(floor.add(0, .8, 0), r * out(k / 8));
        }
        p.ink(Ramp.SMOKE).place(light);
        p.dust(floor, r * .95, 20, .8, k / 24, seed);
        p.ink(Ramp.LIME);
        p.sparks(floor.add(0, .6, 0), UP, 1.4, 40, r * 1.1, k, 20, .05, seed);
        for (int i = 0; i < 22; i++) {
            double age = k / (14 + 8 * chance(seed, i));
            if (age >= 1) continue;
            Vec3 v = polar(i * 2.39996, r * (.3 + .8 * chance(seed, i + 9)) * out(age), 5.5 * age * (1 - age) * (1 + chance(seed, i + 20)));
            p.ink(Ramp.SOOT).place(light).seed(seed + i);
            p.board(Sink.SMOKE, Cell.ROCK, i, floor.add(v), .18, age * 9 + i);
        }
    }

    // ================================================================ TAMBOR, ENTRADAS E DESPERTAR

    /** Os dois pentes caem e quicam. */
    public static void mag(Pen p, Vec3 from, double floor, int hand, double light, double t, double life, long seed) {
        if (t < 0) return;
        double g = .042, land = Math.sqrt(2 * Math.max(.05, from.y - floor - .05) / g), y = t < land ? from.y - g * t * t / 2 : floor + .05 + Math.max(0, .09 * (t - land) - g * (t - land) * (t - land) / 2);
        double a = Math.min(t, land + 4) * .32, turn = hand * 2.2 + seed;
        Vec3 d = new Vec3(Math.cos(turn) * Math.sin(a), Math.cos(a), Math.sin(turn) * Math.sin(a)), s = side(d), n = s.cross(d);
        p.ink(hand == 0 ? Ramp.INK : Ramp.WEB, 1, ease((t - life + 6) / 6)).place(Math.min(.95, light + .2)).seed(seed);
        p.box(new Vec3(from.x, y, from.z), s.scale(.04), n.scale(.055), d.scale(.15));
    }

    /** As balas entraram. perfect = no ritmo: um olho abre na frente dele e as armas acendem. */
    public static void loaded(Pen p, Vec3[] guns, Vec3 chest, boolean perfect, double t, double life, long seed) {
        double k = t / life;
        for (Vec3 o : guns) {
            if (t < 8) {
                p.ink(perfect ? Ramp.LIME : Ramp.WHITE);
                p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), o, perfect ? .55 : .30, .3);
            }
            if (!perfect) continue;
            p.ink(Ramp.LIME, 1, ease(k)).seed(seed);
            p.ring(o, p.right, p.up, .1 + .6 * out(k), .09 * (1 - k) + .01);
            p.ink(Ramp.LIME);
            p.sparks(o, UP, 2.5, 9, 1.1, t, 11, .022, seed);
        }
        if (perfect) eye(p, chest.add(0, 1.35, 0), .55, ease(t / 3) * (1 - ease((t - life + 7) / 6)), 0, true, seed);
    }

    public static void ready(Pen p, Vec3[] guns, Vec3 feet, boolean awake, double light, double t, double life, long seed) {
        for (Vec3 o : guns) if (t < 9) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 9), o, .5, .3);
        }
        double k = t / life;
        p.ink(main(awake), 1, ease(k)).seed(seed);
        p.ring(feet.add(0, .08, 0), X, Z, .4 + 1.9 * out(k), .11 * (1 - k) + .02);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.5, 9, .32, t / 15, seed);
    }

    /** Despertar: uma cobra de sombra sobe enrolada no corpo, de olhos acesos, e aperta. */
    public static void shed(Pen p, Vec3 feet, double light, double t, double life, long seed) {
        double grow = ease(t / (life * .72)), tight = ease((t - life * .7) / (life * .28));
        p.ink(Ramp.LIME, .9 * Math.min(1, t / 8)).place(.97).shade(-.2).seed(seed);
        p.floor(Cell.SEAL_EYE, 0, feet, 2.3 * out(t / 16), -t * .04);
        double r = .62 - .16 * tight + .02 * Math.sin(t * (1 + 2 * tight));
        for (int i = 0; i < 2; i++) {
            double way = (i == 0 ? 1 : -1) * Math.TAU * (1.9 - .4 * i), w = i * Math.PI + seed, wide = r + .10 * i;
            snake(p, q -> feet.add(polar(w + way * q * grow, wide * (1 - .25 * q * grow), .06 + 1.72 * q * grow)), .095, 26, .8 * tight, 0, light * .6, i == 1, seed + i);
        }
        for (int i = 0; i < 22; i++) {
            double q = (t * (.035 + .05 * tight) + chance(seed, i)) % 1, w = i * 2.39996 + q * 2;
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.LIME, Math.sin(Math.PI * q) * Math.min(1, t / 8)).seed(seed + i);
            p.streak(feet.add(polar(w, 3.4 * (1 - q) + .3, .1 + 1.5 * q)), feet.add(polar(w + .12, 3.1 * (1 - q) + .3, .15 + 1.6 * q)), .03);
        }
        p.ink(Ramp.LIME, .2 + .6 * tight);
        p.board(Cell.GLOW, 0, feet.add(0, 1.1, 0), .7 + .9 * tight, 0);
    }

    /** A pele estoura em pedacos e o olho da vibora abre atras dele. */
    public static void awaken(Pen p, Vec3 feet, Vec3 back, double r, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, 1.1, 0);
        for (int i = 0; i < 34; i++) {
            double age = t / (16 + 14 * chance(seed, i));
            if (age >= 1) continue;
            Vec3 d = polar(i * 2.39996, 1, 1.4 * chance(seed, i + 30) - .3).normalize(), at = o.add(d.scale(.5 + 4.6 * (.4 + .6 * chance(seed, i + 60)) * out(age))).add(0, -2.6 * age * age, 0);
            Vec3 s = turn(side(d), UP, t * .3 + i), n = d.cross(s).normalize();
            p.ink(i % 4 == 0 ? Ramp.LIME : Ramp.INK, 1, ease((age - .5) * 2)).place(Math.min(.95, light + .2)).seed(seed + i);
            p.box(at, s.scale(.13), n.scale(.10), s.cross(n).scale(.015));
        }
        blast(p, o, r * .42, false, true, light, t, Math.min(life, 24), seed);
        double k = ease(t / 24);
        p.ink(Ramp.LIME, 1, k).seed(seed);
        p.front(feet, r);
        for (int i = 0; i < 3; i++) {
            double age = (t - i * 2) / 16;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : Ramp.LIME, 1, ease(age)).seed(seed + i);
            p.ring(feet.add(0, .2 + .5 * i, 0), X, Z, r * out(age), .5 * (1 - age) + .03, .2);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, r * .6, 18, .6, t / 22, seed);
        eye(p, feet.add(back.scale(1.6)).add(0, 2.5, 0), 2.5, ease((t - 3) / 5) * (1 - ease((t - life + 9) / 7)), 0, true, seed);
    }

    /** Ligada enquanto desperto: escamas que sobem e duas sombras de cobra no chao. Discreta. */
    public static void aura(Pen p, Vec3 feet, double light, long seed) {
        for (int i = 0; i < 2; i++) {
            double w = p.now * .035 + i * Math.PI;
            for (int j = 0; j < 7; j++) {
                double a = w - j * .17;
                p.ink(Ramp.INK, .5 * (1 - j / 8.0)).place(.4).seed(seed + i * 9 + j);
                p.board(Sink.SMOKE, Cell.DUST_0, 2, feet.add(polar(a, .72 + .05 * Math.sin(a * 5), .08)), .13 * (1 - j * .09), 0);
            }
            p.ink(Ramp.LIME, .9);
            p.board(Cell.GLOW, 0, feet.add(polar(w + .05, .72, .12)), .07, 0);
        }
        for (int i = 0; i < 4; i++) {
            double k = (p.now * .016 + i * .25) % 1;
            p.ink(Ramp.LIME, Math.sin(Math.PI * k)).seed(seed + i);
            p.board(Cell.SHARD, i, feet.add(polar(i * 1.9 + p.now * .02, .60, .2 + 1.6 * k)), .055, k * 3);
        }
    }
}
