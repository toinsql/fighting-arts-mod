package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * As luzes e a poeira. As pedras sao blocos de verdade e ficam em BastaoStage. Ocre e a forca do golpe, jade e a serra
 * acordada, e a poeira reage a luz do lugar. Tudo some com gone (dissolve), nunca de uma vez.
 * t = ticks desde o comeco, life = duracao, k = t / life de 0 a 1, light = luz do lugar.
 */
public final class BastaoFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private BastaoFx() {}

    private static Ramp main(boolean awake) { return awake ? Ramp.JADE : Ramp.GOLD; }

    private static Ramp soft(boolean awake) { return awake ? Ramp.GOLD : Ramp.WEB; }

    /** O brilho da batida: a estrela branca, um anel e fagulhas para fora. axis = para onde a batida empurra. */
    private static void star(Pen p, Vec3 at, Vec3 axis, double size, boolean awake, double t, long seed) {
        if (t < 0 || t > 12) return;
        if (t < 6) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(size > 1.3 ? Cell.BURST_BIG : Cell.BURST_1, frame(size > 1.3 ? Cell.BURST_BIG : Cell.BURST_1, t / 6), at, size, chance(seed, 3) * 6);
        }
        Vec3 n = axis.normalize(), x = side(n), y = n.cross(x);
        p.ink(main(awake), 1, ease(t / 9)).seed(seed + 1);
        p.ring(at, x, y, size * (.35 + 1.1 * out(t / 9)), .20 * size * (1 - t / 12) + .01, -.3);
        p.ink(Ramp.SPARK);
        p.sparks(at, n, 1.25, (int) (8 + size * 6), size * 2.1, t, 10, .022, seed);
    }

    /** O chao apanhou: rachadura acesa, frente que corre e poeira em roda. */
    private static void ground(Pen p, Vec3 at, double r, boolean awake, double light, double t, double life, long seed) {
        double k = t / life;
        p.ink(main(awake), 1, ease((k - .35) / .65)).seed(seed);
        p.floor(seed % 2 == 0 ? Cell.CRACK_0 : Cell.CRACK_1, 0, at, r * .95, seed);
        p.ink(soft(awake), 1, Math.min(1, t / 11)).seed(seed + 1);
        p.front(at, r * 1.15);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, r * .95, (int) (6 + r * 4), .26 + .10 * r, t / (14 + r * 2), seed);
    }

    // ---------------------------------------------------------------- o rastro das pontas

    /** Um arco por ponta, feito do lugar onde ela passou de verdade. So aparece quando o bastao anda depressa. */
    public static void trail(Pen p, List<Vec3[]> path, List<Double> times, boolean awake, double power, long seed) {
        int n = path.size();
        if (n < 3) return;
        for (int end = 0; end < 2; end++) {
            Rib[] wide = new Rib[n], thin = new Rib[n];
            double most = 0;
            for (int i = 0; i < n; i++) {
                Vec3 tip = path.get(i)[end], other = path.get(i)[1 - end];
                int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
                double speed = path.get(a)[end].distanceTo(path.get(b)[end]) / Math.max(.05, times.get(b) - times.get(a)), age = p.now - times.get(i);
                double force = span(speed, .42, 1.15) * power, gone = ease(age / 4.2), head = Math.min(1, age * 2 + .25);
                most = Math.max(most, force);
                double deep = (.10 + .24 * force) * (1 - .5 * gone) * head;
                wide[i] = new Rib(tip.lerp(other, deep), tip, force, gone);
                thin[i] = new Rib(tip.lerp(other, deep * .22), tip.lerp(other, -.01), force, gone * .9);
            }
            if (most < .05) continue;
            p.ink(main(awake)).seed(seed + end);
            p.wake(wide);
            p.ink(Ramp.WHITE).seed(seed + end + 2);
            p.wake(thin);
        }
    }

    // ---------------------------------------------------------------- golpes

    /** A ponta encostou em alguma coisa de leve. */
    public static void tap(Pen p, Vec3 at, boolean big, boolean awake, double light, double t, double life, long seed) {
        star(p, at.add(0, .12, 0), UP, big ? .8 : .5, awake, t, seed);
        p.ink(main(awake), 1, ease(t / life)).seed(seed);
        p.ring(at.add(0, .05, 0), X, Z, (big ? 1.9 : 1.2) * out(t / life), .14 * (1 - t / life) + .01);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, big ? 1.1 : .7, big ? 7 : 5, .26, t / life, seed);
    }

    /** O terceiro golpe do combo no chao. */
    public static void slam(Pen p, Vec3 at, double r, boolean awake, double light, double t, double life, long seed) {
        ground(p, at, r, awake, light, t, life, seed);
        star(p, at.add(0, .2, 0), UP, 1.1, awake, t, seed);
    }

    /** O anel que sobe do chao para o bastao deixa um fio. */
    public static void take(Pen p, Vec3 from, Vec3 to, boolean awake, double t, double life, long seed) {
        double k = ease(t / 7);
        for (int i = 0; i < 5; i++) {
            double a = Math.max(0, k - .05 * i - .05), b = Math.max(0, k - .05 * i);
            Vec3 p0 = from.lerp(to, a).add(0, 1.1 * Math.sin(Math.PI * a), 0), p1 = from.lerp(to, b).add(0, 1.1 * Math.sin(Math.PI * b), 0);
            p.ink(i == 0 ? Ramp.WHITE : main(awake), (1 - i * .18) * (1 - span(t, 7, 9)));
            p.streak(p0, p1, .05 - .007 * i);
        }
        if (t > 6.5) {
            p.ink(main(awake), 1, span(t, 6.5, life));
            Vec3 x = p.right, y = p.up;
            p.ring(to, x, y, .2 + .6 * out((t - 6.5) / 3), .07);
        }
    }

    /** Um anel quebrou no lugar dele. */
    public static void shatter(Pen p, Vec3 at, boolean awake, double light, double t, double life, long seed) {
        star(p, at, p.look.scale(-1), .9, awake, t, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.smoke(at, .6, .3, 5, .34, t / life, seed);
    }

    /** Os tres aneis viram forca: o bastao acende e uma roda abre em volta do lutador. */
    public static void heavy(Pen p, Vec3 feet, Vec3 a, Vec3 b, boolean awake, double light, double t, double life, long seed) {
        double k = t / life;
        p.ink(Ramp.WHITE, 1, ease(k * 1.3)).seed(seed);
        p.beam(a, b, .16 * (1 - k));
        p.ink(main(awake), 1, ease(k)).seed(seed + 1);
        p.beam(a, b, .34 * (1 - .5 * k));
        for (int i = 0; i < 2; i++) {
            double own = (t - i * 2.5) / (life - 3);
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 0 ? main(awake) : Ramp.WHITE, 1, ease(own)).seed(seed + i);
            p.ring(feet.add(0, .9, 0), X, Z, .6 + 2.1 * out(own), .22 * (1 - own) + .02, .3);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.8, 10, .34, k, seed);
    }

    // ---------------------------------------------------------------- 1, Giro no Mastro

    public static void plant(Pen p, Vec3 at, boolean awake, double light, double t, double life, long seed) {
        ground(p, at, 1.3, awake, light, t, life, seed);
        star(p, at.add(0, .1, 0), UP, .8, awake, t, seed);
        // O mastro fica aceso enquanto ele roda.
        p.ink(main(awake), .7, ease((t - 10) / 10)).seed(seed);
        p.shaft(at, at.add(0, 3.0, 0), .05);
    }

    /** n = 0, 1, 2 os chutes de passagem. end = o coice. */
    public static void kick(Pen p, Vec3 feet, Vec3 look, int n, boolean end, boolean awake, double r, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, 1.0 + .12 * (n % 3), 0), f = flat(look), x = side(f);
        if (!end) {
            double k = t / life, a0 = Math.PI * .5 + n * 2.1, tilt = n % 2 == 0 ? .10 : -.12;
            Vec3 u = f.add(0, tilt, 0).normalize();
            p.ink(main(awake)).seed(seed);
            p.slash(o, x, u, r, a0, a0 + 4.9, .40, k);
            p.ink(soft(awake)).seed(seed + 3);
            p.slash(o.add(0, .10, 0), x, u, r * .80, a0 - .2, a0 + 4.6, .18, k * 1.06);
            p.ink(Ramp.WHITE).seed(seed + 5);
            p.slash(o, x, u, r * 1.02, a0, a0 + 4.9, .05, k * 1.1);
            p.ink(Ramp.DUSTY).place(light);
            p.dust(feet, r * .8, 9, .30, t / (life + 3), seed);
            return;
        }
        Vec3 at = o.add(f.scale(1.5));
        star(p, at, f, 1.5, awake, t, seed);
        Vec3 y = x.cross(f);
        for (int i = 0; i < 3; i++) {
            double own = (t - i * 1.1) / 9;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 1 ? Ramp.WHITE : main(awake), 1, ease(own)).seed(seed + i);
            p.ring(at.add(f.scale(.5 + i * .8 + 1.2 * out(own))), x, y, .5 + (1.3 + .2 * i) * out(own), .26 * (1 - own) + .02, -.6);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, r * .7, 12, .36, t / (life + 5), seed);
    }

    /** O anel de colunas que aquele chute levantou. */
    public static void pillars(Pen p, Vec3 feet, double r, boolean awake, double light, double t, double life, long seed) {
        p.ink(main(awake), 1, ease(t / 9)).seed(seed);
        p.ring(feet.add(0, .08, 0), X, Z, r + .5 * out(t / 5), .5 * (1 - t / 12) + .02);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 9; i++) p.dust(feet.add(polar(i * Math.TAU / 9, r, 0)), .7, 3, .34, (t - (double) i / 9 * 3) / 15, seed + i);
        p.ink(Ramp.DUSTY).place(light);
        if (t > life - 6) for (int i = 0; i < 7; i++) p.dust(feet.add(polar(i * Math.TAU / 7 + .4, r, 0)), .6, 2, .30, (t - life + 6) / 12, seed + i + 20);
    }

    // ---------------------------------------------------------------- 2, Quique

    /** Aneis de ar que o bastao jogado deixa. */
    public static void flying(Pen p, Vec3 at, Vec3 way, boolean awake, double t, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        p.ink(main(awake), .8);
        p.board(Cell.GLOW, 0, at, .55, 0);
        for (int i = 0; i < 3; i++) {
            double k = (t * .28 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : main(awake), Math.min(1, t) * (1 - k), k * .8).seed(seed + i);
            p.ring(at.subtract(d.scale(.3 + 1.7 * k)), x, y, .35 + .45 * k, .07 * (1 - k) + .015, -.3);
        }
    }

    public static void bounce(Pen p, Vec3 at, Vec3 away, boolean body, boolean awake, double light, double t, double life, long seed) {
        if (body) {
            star(p, at, away, 1.25, awake, t, seed);
            return;
        }
        ground(p, at.add(0, -.1, 0), 1.2, awake, light, t, life, seed);
        star(p, at, UP, .9, awake, t, seed);
    }

    /** A terra agarrou: o selo no chao e o fio que liga o preso a quem jogou. */
    public static void pin(Pen p, Vec3 feet, double wide, double tall, double light, double t, double life, long seed) {
        double in = out(t / 5), fade = span(t, life - 8, life);
        p.ink(main(true), .9, fade).place(.97).shade(-.1).seed(seed);
        p.floor(Cell.CRACK_1, 0, feet, (wide * .5 + .9) * in, seed);
        p.ink(main(true), .5 + .4 * Math.sin(p.now * .5), fade).seed(seed + 1);
        p.ring(feet.add(0, .1, 0), X, Z, (wide * .5 + .75) * in, .05);
        p.ring(feet.add(0, .1 + tall * .42 * in, 0), X, Z, wide * .5 + .42, .035);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, wide * .6 + .6, 8, .32, t / 14, seed);
    }

    public static void crush(Pen p, Vec3 feet, double wide, double tall, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, tall * .5, 0);
        if (t < 2.4) {
            p.ink(main(true), t / 2.4);
            for (int i = 0; i < 10; i++) {
                Vec3 d = polar(i * Math.TAU / 10, 1, 0);
                double a = wide * 2.6 * (1 - t / 3);
                p.streak(o.add(d.scale(a + .9)), o.add(d.scale(a)), .03);
            }
            return;
        }
        star(p, o, UP, 1.6, true, t - 2.4, seed);
        ground(p, feet, wide + 1.3, true, light, t - 2.4, life, seed);
        p.ink(Ramp.WHITE, 1, ease((t - 2.4) / 8)).seed(seed);
        p.shaft(feet, feet.add(0, tall + 2.2 * out((t - 2.4) / 4), 0), .16 * (1 - (t - 2.4) / 12));
        p.ink(Ramp.DUSTY).place(light);
        p.smoke(o, wide * .9, .8, 7, .5, (t - 2.4) / 16, seed);
    }

    // ---------------------------------------------------------------- 3, Bate-Estaca

    /** O bastao abre para baixo: a linha de luz desce do lutador ao chao e o resto corre pelo piso. */
    public static void pile(Pen p, Vec3 at, Vec3 from, double r, boolean awake, double light, double t, double life, long seed) {
        Vec3 top = new Vec3(at.x, Math.max(from.y, at.y + 2), at.z);
        if (t < 9) {
            double k = t / 9;
            p.ink(main(awake), 1, ease(k)).seed(seed);
            p.beam(top, at, .5 * (1 - .6 * k));
            p.ink(Ramp.WHITE, 1, ease(k * 1.1)).seed(seed + 1);
            p.beam(top, at, .2 * (1 - .7 * k));
            for (int i = 0; i < 3; i++) {
                p.ink(i == 1 ? Ramp.WHITE : main(awake), 1, ease(k)).seed(seed + i);
                p.ring(at.lerp(top, .22 + .26 * i), X, Z, .35 + (1.0 - .22 * i) * out(k), .16 * (1 - k) + .02, .4);
            }
        }
        star(p, at.add(0, .25, 0), UP, 1.7, awake, t, seed);
        ground(p, at, r, awake, light, t, life, seed);
        p.ink(Ramp.WHITE, 1, ease(t / 10)).seed(seed + 2);
        p.ring(at.add(0, .12, 0), X, Z, r * 1.15 * out(t / 8), .35 * (1 - t / 12) + .02, .2);
    }

    /** O chao treme e acende cada vez mais debaixo de quem ficou enterrado. */
    public static void sink(Pen p, Vec3 feet, double wide, double light, double t, double life, long seed) {
        double k = in(t / life);
        p.ink(main(true), .4 + .6 * k).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet, (wide + 1.2) * (.5 + .7 * k), seed);
        for (int i = 0; i < 8; i++) {
            double own = (t * .16 + chance(seed, i)) % 1;
            Vec3 at = feet.add(polar(i * 2.39996, (wide + .9) * (.4 + .6 * chance(seed, i + 9)), 0));
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(true), k * (1 - own));
            p.shaft(at, at.add(0, (.3 + 1.1 * k) * own, 0), .03);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, wide + .7, 9, .32, t / life, seed);
    }

    public static void erupt(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        ground(p, feet, r, true, light, t, life, seed);
        star(p, feet.add(0, 1.2, 0), UP, 2.1, true, t, seed);
        if (t < 11) {
            double k = t / 11;
            p.ink(main(true), 1, ease(k)).seed(seed);
            p.shaft(feet, feet.add(0, 9 * out(t / 4), 0), .75 * (1 - k));
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed + 1);
            p.shaft(feet, feet.add(0, 9 * out(t / 4), 0), .28 * (1 - k));
        }
        for (int i = 0; i < 3; i++) {
            double own = (t - i * 1.4) / 12;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 1 ? Ramp.WHITE : main(true), 1, ease(own)).seed(seed + i);
            p.ring(feet.add(0, .4 + 1.5 * i + 1.3 * out(own), 0), X, Z, r * (.35 + .6 * out(own)) * (1 - .18 * i), .3 * (1 - own) + .02, .4);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.smoke(feet, r * .7, 2.6, 12, .8, t / 26, seed);
    }

    // ---------------------------------------------------------------- 4, salto, helice e mergulho

    public static void launch(Pen p, Vec3 feet, boolean awake, double light, double t, double life, long seed) {
        ground(p, feet, 1.4, awake, light, t, life, seed);
        double k = t / 12;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : main(awake), 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .15 + (.8 + 1.1 * i) * out(k), 0), X, Z, (.9 - .2 * i) * (.4 + .6 * out(k)), .15 * (1 - k) + .02, .35);
        }
    }

    /** A helice: dois discos de ar que o bastao desenha em cima da cabeca, e fios que descem em espiral. */
    public static void glide(Pen p, Vec3 hub, double r, boolean awake, boolean own, double t, long seed) {
        double in = Math.min(1, t / 5), a = own ? .45 : .8;
        p.ink(main(awake), a * in, .25).seed(seed);
        p.ring(hub, X, Z, r, .30, -.12);
        p.ink(Ramp.WHITE, a * in, .35).seed(seed + 1);
        p.ring(hub.add(0, .03, 0), X, Z, r * 1.02, .06, -.05);
        if (own) return;
        for (int i = 0; i < 4; i++) {
            double k = (p.now * .09 + i * .25) % 1, w = i * Math.TAU / 4 + p.now * .5;
            p.ink(i % 2 == 0 ? Ramp.WHITE : main(awake), in * Math.sin(Math.PI * k));
            Vec3 b = hub.add(polar(w, r * (.95 - .3 * k), -2.6 * k)), c = hub.add(polar(w - .55, r * (.95 - .3 * k), -2.6 * k + .25));
            p.streak(c, b, .025);
        }
    }

    public static void landing(Pen p, Vec3 feet, double r, boolean hard, boolean awake, double light, double t, double life, long seed) {
        if (!hard) {
            p.ink(Ramp.DUSTY).place(light);
            p.dust(feet, 1.4, 9, .38, t / 17, seed);
            return;
        }
        ground(p, feet, r, awake, light, t, life, seed);
        star(p, feet.add(0, .3, 0), UP, 1.7, awake, t, seed);
        p.ink(Ramp.WHITE, 1, ease(t / 10)).seed(seed + 2);
        p.ring(feet.add(0, .12, 0), X, Z, r * 1.1 * out(t / 8), .35 * (1 - t / 12) + .02, .2);
    }

    public static void dive(Pen p, Vec3 tip, Vec3 fall, boolean awake, long seed) {
        Vec3 d = fall.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .16 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : main(awake), 1, k * .8).seed(seed + i);
            p.ring(tip.subtract(d.scale(.2 + 2.6 * k)), x, y, .15 + .75 * k, .16 * (1 - k) + .02, -.5);
        }
    }

    // ---------------------------------------------------------------- 5, Pedreira

    public static void unearth(Pen p, Vec3 at, boolean big, boolean awake, double light, double t, double life, long seed) {
        p.ink(main(awake), 1, ease(t / (life + 6))).seed(seed);
        p.floor(Cell.CRACK_1, 0, at, big ? 1.7 : .9, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, big ? 1.3 : .7, big ? 10 : 6, big ? .42 : .28, t / (life + 8), seed);
    }

    /** O bloco rebatido: a pancada no comeco e a cauda de po e luz atras dele. */
    public static void rock(Pen p, Vec3 from, Vec3 way, double far, double speed, double size, boolean awake, double light, double t, double end, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        if (t < 10) star(p, from, d, size < .6 ? .35 : .5 + .5 * size, awake, t, seed);
        double head = Math.min(t, end) * speed, dead = Math.max(0, t - end);
        if (dead > 12) return;
        for (int i = 0; i < 3; i++) {
            double w = i * Math.TAU / 3 + t * .35;
            Vec3 off = turn(x, y, w).scale(size * .42);
            p.ink(i == 0 ? Ramp.WHITE : main(awake), 1 - dead / 12, .15 + dead / 14);
            Vec3 a = from.add(d.scale(Math.max(0, head - 2.6 - size))).add(off.scale(.3)), b = from.add(d.scale(head)).add(off);
            if (a.distanceTo(b) > .2) p.streak(a, b, .05 + .05 * size);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i * 2.2 < Math.min(head, far); i++) {
            double age = (t - i * 2.2 / speed) / 13;
            if (age > 0 && age < 1) p.smoke(from.add(d.scale(i * 2.2)), size * .45, .25, 2, .24 + .2 * size, age, seed + i);
        }
    }

    public static void burst(Pen p, Vec3 at, double r, boolean big, boolean awake, double light, double t, double life, long seed) {
        star(p, at, UP, big ? 2.3 : 1.05, awake, t, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.smoke(at, r * .6, .7, big ? 12 : 6, big ? .85 : .42, t / (life + 4), seed);
        if (!big) return;
        for (int i = 0; i < 2; i++) {
            double own = (t - i * 1.6) / 11;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : main(awake), 1, ease(own)).seed(seed + i);
            p.ring(at, X, Z, r * 1.2 * out(own), .4 * (1 - own) + .02, .15);
            p.ring(at, p.right, p.up, r * (.8 + .2 * i) * out(own), .24 * (1 - own) + .02);
        }
    }

    // ---------------------------------------------------------------- 6, Obra

    /** kind = 0 paredao, 1 torre, 2 escudo. */
    public static void work(Pen p, Vec3 at, Vec3 way, int kind, double wide, double high, double light, double t, double life, long seed) {
        if (kind == 1) {
            p.ink(Ramp.DUSTY).place(light);
            for (int i = 0; i < 3; i++) p.dust(at, 2.3, 9, .46, (t - i * 5) / 16, seed + i);
            double k = t / Math.max(1, high);
            p.ink(main(true), 1, ease((t - high) / 8)).seed(seed);
            p.floor(Cell.CRACK_0, 0, at, 2.8, seed);
            if (k > 1.4) return;
            for (int i = 0; i < 8; i++) {
                Vec3 foot = at.add(polar(i * Math.TAU / 8, 2.15, .1));
                double own = (t * .12 + i * .37) % 1;
                p.ink(i % 2 == 0 ? Ramp.WHITE : main(true), (1 - own) * .8);
                p.shaft(foot.add(0, 3.2 * own, 0), foot.add(0, 3.2 * own + 1.3, 0), .035);
            }
            return;
        }
        Vec3 f = flat(way), x = side(f);
        p.ink(main(true), 1, ease((t - 6) / 12)).seed(seed);
        p.scratch(at.add(x.scale(-wide - .6)).subtract(f.scale(.7)).add(0, .04, 0), at.add(x.scale(wide + .6)).subtract(f.scale(.7)).add(0, .04, 0), f.scale(.06), true);
        p.scratch(at.add(x.scale(-wide - .6)).add(f.scale(.7)).add(0, .04, 0), at.add(x.scale(wide + .6)).add(f.scale(.7)).add(0, .04, 0), f.scale(.06), true);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = -2; i <= 2; i++) p.dust(at.add(x.scale(i * wide / 2.2)), 1.3, 7, .46, (t - Math.abs(i) * .9) / 18, seed + i);
        if (t > 6) for (int i = -2; i <= 2; i++) p.smoke(at.add(x.scale(i * wide / 2.2)).add(0, high * .9, 0), .6, .5, 2, .3, (t - 6) / 13, seed + i + 9);
        star(p, at.add(0, .3, 0), UP, 1.0, true, t, seed);
    }

    /** O fio de luz que segura as placas do escudo na roda. */
    public static void shield(Pen p, Vec3 o, double r, double fade, long seed) {
        p.ink(main(true), .5 * fade, .2).seed(seed);
        p.ring(o, X, Z, r, .035);
        p.ring(o.add(0, .45, 0), X, Z, r * .96, .02);
    }

    // ---------------------------------------------------------------- 7, Coluna do Mundo

    public static void gather(Pen p, Vec3 feet, double r, double t, double life, long seed) {
        double k = t / life;
        p.ink(main(true), .5 + .5 * k, .1).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet, r * .55 * (.3 + .7 * out(k)), seed);
        for (int i = 0; i < 3; i++) {
            double own = (k * 2.2 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : main(true), own, 1 - own).seed(seed + i);
            p.ring(feet.add(0, .07, 0), X, Z, r * (1 - own) + .4, .05 + .12 * own);
        }
        for (int i = 0; i < 26; i++) {
            double q = (t * (.05 + .05 * k) + chance(seed, i)) % 1, w = i * 2.39996 + q * 1.4;
            Vec3 a = feet.add(polar(w, r * (1 - q) + .3, .2 + 1.6 * q * chance(seed, i + 40))), b = feet.add(polar(w + .10, r * Math.max(0, .90 - q) + .3, .3 + 1.7 * q * chance(seed, i + 40)));
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(true), Math.sin(Math.PI * q));
            p.streak(a, b, .035);
        }
    }

    /** A coluna nasce: o chao cede, o ar abre e aneis sobem junto com ela. */
    public static void column(Pen p, Vec3 foot, double high, double light, double t, double life, long seed) {
        ground(p, foot, 4.2, true, light, t, 34, seed);
        star(p, foot.add(0, 1, 0), UP, 2.4, true, t, seed);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 3; i++) p.dust(foot, 3.4, 14, .62, (t - i * 5) / 20, seed + i * 9);
        for (int i = 0; i < 5; i++) {
            double own = (t - 3 - i * 3.2) / 13;
            if (own <= 0 || own >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : main(true), 1, ease(own)).seed(seed + i);
            p.ring(foot.add(0, high * (.15 + .2 * i), 0), X, Z, .9 + 2.2 * out(own), .30 * (1 - own) + .02, .35);
        }
        if (t < 24) for (int i = 0; i < 10; i++) {
            double own = (t * .11 + chance(seed, i)) % 1;
            Vec3 a = foot.add(polar(i * Math.TAU / 10, 1.25 + .5 * chance(seed, i + 5), high * own));
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(true), Math.sin(Math.PI * own));
            p.shaft(a, a.add(0, 2.2, 0), .04);
        }
    }

    /** O tombo: a ponta rasga um quarto de circulo no ceu. lean = angulo agora, em radianos. */
    public static void topple(Pen p, Vec3 foot, Vec3 way, double high, double lean, double t, double life, long seed) {
        Vec3 f = flat(way);
        int n = 22;
        for (int layer = 0; layer < 3; layer++) {
            Rib[] ribs = new Rib[n + 1];
            double back = layer == 2 ? .55 : .9;
            for (int i = 0; i <= n; i++) {
                double u = (double) i / n, w = Math.max(0, lean - back * (1 - u));
                Vec3 d = f.scale(Math.sin(w)).add(0, Math.cos(w), 0);
                double deep = layer == 2 ? .03 : (.20 + .18 * layer) * u;
                ribs[i] = new Rib(foot.add(d.scale(high * (1 - deep))), foot.add(d.scale(high + .2)), u, (1 - u) * .8);
            }
            p.ink(layer == 2 ? Ramp.WHITE : layer == 0 ? main(true) : soft(true), Math.min(1, t / 3) * (layer == 1 ? .6 : 1)).seed(seed + layer);
            p.wake(ribs);
        }
        // A sombra de onde vai cair.
        Vec3 x = side(f);
        p.ink(main(true), .35 + .5 * t / life).seed(seed);
        for (int way2 = -1; way2 <= 1; way2 += 2) p.scratch(foot.add(x.scale(way2 * 1.3)).add(0, .06, 0), foot.add(f.scale(high)).add(x.scale(way2 * 1.3)).add(0, .06, 0), x.scale(.05), true);
        p.ring(foot.add(f.scale(high)).add(0, .08, 0), X, Z, 4.6, .10);
    }

    public static void fallen(Pen p, Vec3 foot, Vec3 tip, double r, boolean inside, double light, double t, double life, long seed) {
        Vec3 f = flat(tip.subtract(foot)), x = side(f);
        double far = foot.distanceTo(tip);
        ground(p, tip, r, true, light, t, life, seed);
        star(p, tip.add(0, 1, 0), UP, 4.2, true, t * .8, seed);
        for (int i = 0; i * 2.4 < far; i++) {
            Vec3 at = foot.add(f.scale(i * 2.4 + 1));
            p.ink(main(true), 1, ease((t / life - .3) / .7)).seed(seed + i);
            p.floor(i % 2 == 0 ? Cell.CRACK_0 : Cell.CRACK_1, 0, at, 2.1, seed + i * 1.3);
            p.ink(Ramp.DUSTY).place(light);
            for (int s = -1; s <= 1; s += 2) p.dust(at.add(x.scale(s * 1.4)), 2.0, 7, .7, (t - i * .25) / 24, seed + i * 3 + s);
        }
        // A parede de ar que sai para os dois lados.
        for (int s = -1; s <= 1; s += 2) {
            double own = t / 13;
            if (own >= 1) break;
            int n = 14;
            Rib[] ribs = new Rib[n + 1];
            for (int i = 0; i <= n; i++) {
                double u = (double) i / n;
                Vec3 at = foot.add(f.scale(far * u)).add(x.scale(s * (.8 + 4.2 * out(own) * (.6 + .4 * u))));
                ribs[i] = new Rib(at.add(0, .05, 0), at.add(x.scale(s * .5)).add(0, 1.9 * (1 - own) * (.5 + .5 * u), 0), Math.sin(Math.PI * (.08 + .84 * u)), ease(own));
            }
            p.ink(s < 0 ? main(true) : Ramp.WHITE).seed(seed + s);
            p.wake(ribs);
        }
        for (int i = 0; i < 3; i++) {
            double own = (t - i * 1.7) / 15;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 1 ? Ramp.WHITE : main(true), 1, ease(own)).seed(seed + i);
            p.ring(tip.add(0, .2 + .7 * i, 0), X, Z, r * 1.5 * out(own), .8 * (1 - own) + .03, .25);
        }
        if (t < 12) {
            p.ink(main(true), 1, ease(t / 12)).seed(seed);
            p.shaft(tip, tip.add(0, 16 * out(t / 4), 0), 1.0 * (1 - t / 12));
            p.ink(Ramp.WHITE, 1, ease(t / 12)).seed(seed + 1);
            p.shaft(tip, tip.add(0, 16 * out(t / 4), 0), .36 * (1 - t / 12));
        }
        p.ink(Ramp.DUSTY).place(light);
        // Em primeira pessoa ele cai dentro desta fumaca, entao ela fica so em volta.
        if (!inside) p.smoke(tip, r * .8, 3.2, 14, 1.2, t / 38, seed);
        p.ink(Ramp.SPARK);
        p.sparks(tip.add(0, .5, 0), UP, 1.3, 36, 8, t, 20, .045, seed);
    }

    // ---------------------------------------------------------------- cenas

    public static void ready(Pen p, Vec3 a, Vec3 b, boolean awake, double t, double life, long seed) {
        double k = t / life;
        p.ink(Ramp.WHITE, 1, ease(k * 1.4)).seed(seed);
        p.beam(a, b, .12 * (1 - k));
        for (int i = 0; i < 2; i++) {
            Vec3 at = i == 0 ? a : b;
            if (t < 8) {
                p.ink(Ramp.WHITE);
                p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), at, .34, .3);
            }
            p.ink(main(awake), 1, ease(k)).seed(seed + i);
            p.ring(at, p.right, p.up, .1 + .55 * out(k), .07 * (1 - k) + .01);
        }
    }

    public static void awaken(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        ground(p, feet, r, true, light, t, life, seed);
        star(p, feet.add(0, 1, 0), UP, 3.0, true, t * .85, seed);
        for (int i = 0; i < 4; i++) {
            double own = (t - i * 2) / 15;
            if (own <= 0 || own >= 1) continue;
            p.ink(i % 2 == 1 ? Ramp.WHITE : main(true), 1, ease(own)).seed(seed + i);
            p.ring(feet.add(0, .15 + .9 * i, 0), X, Z, r * (1.15 - .18 * i) * out(own), .6 * (1 - own) + .03, .3);
        }
        if (t < 16) {
            p.ink(main(true), 1, ease(t / 16)).seed(seed);
            p.shaft(feet, feet.add(0, 18 * out(t / 4), 0), .9 * (1 - t / 16));
            p.ink(Ramp.WHITE, 1, ease(t / 16)).seed(seed + 1);
            p.shaft(feet, feet.add(0, 18 * out(t / 4), 0), .32 * (1 - t / 16));
        }
        p.ink(Ramp.SPARK);
        p.sparks(feet.add(0, .5, 0), UP, 1.4, 34, r * .8, t, 18, .04, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.smoke(feet, r * .6, 2.2, 12, .9, t / 30, seed);
    }

    /** Fica ligada enquanto desperto. Discreta: pedrinhas de luz que sobem do chao e um risco que respira debaixo dele. */
    public static void aura(Pen p, Vec3 feet, double light, long seed) {
        p.ink(main(true), .30 + .12 * Math.sin(p.now * .12)).seed(seed);
        p.floor(Cell.CRACK_1, 0, feet, .85, seed);
        for (int i = 0; i < 6; i++) {
            double turn = p.now * .016 + i / 6.0, k = turn % 1, w = i * 2.4 + Math.floor(turn) * 1.7;
            p.ink(i % 2 == 0 ? main(true) : Ramp.GOLD, Math.sin(Math.PI * k)).seed(seed + i);
            p.board(Cell.ROCK, i, feet.add(polar(w, .55 + .15 * Math.sin(i), .05 + 1.5 * k * k)), .05, k * 3 + i);
        }
        for (int i = 0; i < 3; i++) {
            double turn = p.now * .022 + i / 3.0, k = turn % 1, w = i * 2.4 + Math.floor(turn) * 1.7;
            p.ink(Ramp.DUSTY, .4 * Math.sin(Math.PI * k), .2 * k).place(light).seed(seed + i);
            p.board(Sink.SMOKE, Cell.DUST_0, frame(Cell.DUST_0, k), feet.add(polar(w, .45 + .35 * k, .16)), .22 + .12 * k, 0);
        }
    }

    public static void aim(Pen p, List<Vec3> path, Vec3 landing, boolean awake) {
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1).add(0, .12, 0), b = path.get(i).add(0, .12, 0);
            double near = Math.clamp((a.distanceTo(p.eye) - 1.4) / 1.6, 0, 1);
            if (near <= 0) continue;
            p.ink(main(awake), .85 * near).seed(i);
            p.streak(a.lerp(b, .15), a.lerp(b, .75), Math.min(.075, .02 + a.distanceTo(p.eye) * .003));
        }
        p.ink(main(awake)).place(.97).shade(-.1).seed(3);
        p.floor(Cell.CRACK_1, 0, landing, 1.05 + .06 * Math.sin(p.now * .3), 0);
        p.ink(main(awake));
        p.ring(landing.add(0, .06, 0), X, Z, 1.1 + .06 * Math.sin(p.now * .3), .07);
        p.shaft(landing, landing.add(0, 1.5, 0), .05);
    }
}
