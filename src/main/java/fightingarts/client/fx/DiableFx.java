package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * Os desenhos da Perna Negra. Regra de cada efeito: um miolo branco fino, uma camada na cor do tom, uma camada no segundo tom, materia
 * que reage a luz do lugar (fumaca ou poeira) e pecas pequenas que voam. Tudo some com gone (dissolve), nunca some de uma vez.
 * tone = 0 so ar, 1 fogo, 2 fogo azul. t = ticks desde o comeco, life = duracao, k = t / life de 0 a 1, light = luz do lugar.
 */
public final class DiableFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private DiableFx() {}

    /** Cor principal, segundo tom, parte quente e borda de cada tom. */
    private static Ramp main(int tone) { return tone == 0 ? Ramp.AIR : tone == 1 ? Ramp.FIRE : Ramp.VOLT; }

    private static Ramp soft(int tone) { return tone == 0 ? Ramp.STEAM : tone == 1 ? Ramp.BLAST : Ramp.GUARD; }

    private static Ramp hot(int tone) { return tone == 0 ? Ramp.WHITE : tone == 1 ? Ramp.SPARK : Ramp.ICE; }

    private static Ramp deep(int tone) { return tone == 0 ? Ramp.WEB : tone == 1 ? Ramp.CRIMSON : Ramp.WATER; }

    // ================================================================ PECAS

    private static void tongue(Pen p, Vec3 at, double size, int i, double roll) {
        Cell c = i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1;
        p.board(c, p.loop(c, .55, i * 3), at, size, roll);
    }

    /** Chamas em pe numa roda, que nascem, crescem e se desfazem. */
    private static void fence(Pen p, Vec3 at, double r, int count, double high, int tone, double k, double spin, long seed) {
        if (k <= 0 || k >= 1) return;
        for (int i = 0; i < count; i++) {
            double w = i * Math.TAU / count + spin, q = .6 + .5 * chance(seed, i), own = Math.clamp(k * (1 + .4 * chance(seed, i + 30)), 0, 1);
            Cell c = i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1;
            p.ink(i % 4 == 0 ? hot(tone) : i % 3 == 0 ? deep(tone) : main(tone), 1, ease((own - .45) / .55)).seed(seed + i);
            p.standing(Sink.LIGHT, c, p.loop(c, .5, i * 3), at.add(polar(w, r * (.94 + .1 * chance(seed, i + 9)), 0)), high * q * .8, high * q * out(own * 4) * (1 - .4 * own));
        }
    }

    /** Brasas que sobem torcendo. */
    private static void embers(Pen p, Vec3 o, double r, double high, int count, double size, int tone, double t, double life, long seed) {
        for (int i = 0; i < count; i++) {
            double k = (t - 3 * chance(seed, i + 70)) / (life * (.55 + .45 * chance(seed, i)));
            if (k <= 0 || k >= 1) continue;
            double w = i * 2.39996 + t * .12 * (i % 2 == 0 ? 1 : -1), q = .4 + .6 * chance(seed, i + 20);
            Vec3 at = o.add(polar(w, r * q * (.4 + .6 * out(k)), high * q * out(k)));
            p.ink(i % 3 == 0 ? hot(tone) : main(tone), 1, ease((k - .4) / .6)).seed(seed + i);
            p.streak(at.add(polar(w - .4, -.06, -size * 2.4)), at, size * (1.1 - k));
        }
    }

    /** Uma fita que se enrola num caminho: a helice das Frites e do Boeuf Burst. */
    private static void helix(Pen p, Vec3 from, Vec3 d, double far, double r0, double r1, double turns, double start, double tail, double head, double thick, double gone) {
        if (head - tail < .02) return;
        Vec3 x = side(d), y = x.cross(d);
        int n = Math.clamp((int) ((head - tail) * (turns * 22 + far * 2)), 10, 80);
        Rib[] ribs = new Rib[n + 1];
        for (int i = 0; i <= n; i++) {
            double s = (double) i / n, u = tail + (head - tail) * s, r = r0 + (r1 - r0) * u, w = start + u * turns * Math.TAU;
            Vec3 o = from.add(d.scale(far * u)), e = turn(x, y, w);
            double full = Math.min(1, s * 4 + .1) * Math.min(1, (1 - s) * 7 + .2);
            ribs[i] = new Rib(o.add(e.scale(r * (1 - thick * full))), o.add(e.scale(r)), 1, gone + .3 * (1 - s) * (1 - s));
        }
        p.wake(ribs);
    }

    /** Uma volta inteira de vento ou fogo em volta de um eixo, com cabeca e cauda. */
    private static void arc(Pen p, Vec3 o, Vec3 x, Vec3 y, double r, double head, double length, double thick, double gone) {
        int n = Math.clamp((int) (length * r * 5), 10, 44);
        Rib[] ribs = new Rib[n + 1];
        for (int i = 0; i <= n; i++) {
            double s = (double) i / n, full = s * Math.min(1, (1 - s) * 8 + .15);
            Vec3 e = turn(x, y, head - length * (1 - s));
            ribs[i] = new Rib(o.add(e.scale(r * (1 - thick * full))), o.add(e.scale(r)), 1, gone + .55 * (1 - s) * (1 - s));
        }
        p.wake(ribs);
    }

    // ================================================================ A PERNA

    /** Fogo que fica na perna. hip a toe no mundo. k = quanto ela queima, de 0 a 1. */
    public static void leg(Pen p, Vec3 hip, Vec3 toe, double k, int tone, double light, long seed) {
        if (k <= .02) return;
        Vec3 d = toe.subtract(hip);
        for (int i = 0; i < 6; i++) {
            double rise = (p.now * .085 + i / 6.0) % 1, u = .38 + .62 * ((i * .37 + .2) % 1);
            Vec3 at = hip.add(d.scale(u)).add(polar(i * 2.4 + p.now * .05, .10 + .05 * rise, .05 + .30 * rise * k));
            p.ink(i % 3 == 0 ? hot(tone) : i % 3 == 1 ? main(tone) : deep(tone), .9, .15 + .85 * ease((rise - .35) / .65)).seed(seed + i);
            tongue(p, at, (.13 + .10 * u) * (1.15 - .5 * rise) * (.6 + .4 * k), i, .15 * Math.sin(p.now * .3 + i));
        }
        // A ponta do pe e a parte mais quente.
        p.ink(hot(tone), .55 * k).seed(seed);
        p.board(Cell.GLOW, 0, toe, .26 + .03 * Math.sin(p.now * .9), 0);
        for (int i = 0; i < 4; i++) {
            double q = (p.now * .045 + i * .25) % 1;
            p.ink(i % 2 == 0 ? hot(tone) : main(tone), Math.sin(Math.PI * q) * k).seed(seed + i);
            Vec3 at = toe.lerp(hip, .25 * i).add(polar(i * 1.9 + q * 3, .12 + .22 * q, .9 * q));
            p.streak(at.add(0, -.05, 0), at, .016);
        }
        double q = (p.now * .04) % 1;
        p.ink(Ramp.SMOKE, .35 * Math.sin(Math.PI * q) * k, .3 * q).place(light).seed(seed + (long) (p.now * .04));
        p.board(Sink.SMOKE, Cell.PUFF_1, frame(Cell.PUFF_1, q), hip.lerp(toe, .6).add(0, .35 + .8 * q, 0), .16 + .14 * q, q);
    }

    /** O rastro do pe de verdade. Cada costela e {joelho, pe, idade em ticks}, da mais velha para a mais nova. */
    public static void trail(Pen p, List<Vec3[]> path, double[] age, double last, int tone, double power, long seed) {
        int n = path.size();
        if (n < 3) return;
        for (int layer = 0; layer < 3; layer++) {
            Rib[] ribs = new Rib[n];
            for (int i = 0; i < n; i++) {
                Vec3 knee = path.get(i)[0], toe = path.get(i)[1], d = toe.subtract(knee);
                double s = (double) i / (n - 1), old = age[i] / last, wide = (layer == 2 ? .16 : layer == 0 ? .95 : .55) * (.25 + .75 * s);
                Vec3 edge = toe.add(d.scale(layer == 1 ? .28 : .12));
                ribs[i] = new Rib(edge.subtract(d.scale(wide)), edge, power * Math.min(1, s * 5), Math.clamp(old * old * 1.05 + (layer == 1 ? .18 : 0), 0, 1.1));
            }
            p.ink(layer == 2 ? Ramp.WHITE : layer == 0 ? main(tone) : tone == 0 ? soft(0) : deep(tone), layer == 2 ? .95 : tone == 0 ? .62 : .9).seed(seed + layer);
            p.wake(ribs);
        }
    }

    // ================================================================ GOLPES

    /** 1 chute reto de lado, 2 o mesmo no queixo, 3 o giro de esquerda, 4 o que fecha a rajada. */
    public static void swing(Pen p, Vec3 o, Vec3 look, int n, int tone, boolean own, double t, double life, long seed) {
        Vec3 d = new Vec3(look.x, look.y * .45, look.z).normalize(), x = side(d), y = x.cross(d);
        double k = t / life;
        if (n == 3) {
            // Da direita dele para a esquerda, por tras: a volta inteira.
            Vec3 f = Pen.flat(look), s = side(f), c = o.add(0, own ? -.35 : 0, 0);
            p.ink(main(tone), tone == 0 ? .75 : 1).seed(seed);
            p.slash(c, s, f.add(0, own ? .10 : .05, 0), 2.7, -1.1, Math.PI + .35, .34, k);
            p.ink(tone == 0 ? soft(0) : deep(tone)).seed(seed + 2);
            p.slash(c, s, f.add(0, .05, 0), 2.35, -1.3, Math.PI + .2, .2, k * 1.08);
            p.ink(Ramp.WHITE).seed(seed + 4);
            p.slash(c, s, f.add(0, .05, 0), 2.75, -.9, Math.PI + .35, .06, k * 1.16);
            if (tone > 0) embers(p, c.add(f.scale(1.9)), 1.3, .9, 10, .03, tone, t - 1, 12, seed);
            return;
        }
        double high = n == 2 ? .34 : n == 4 ? .05 : -.02, far = n == 4 ? 3.1 : 2.5, go = out(t / 2.4), fade = ease((k - .25) / .75);
        Vec3 w = d.add(0, high, 0).normalize(), a = o.add(x.scale(own ? .22 : .1)).add(w.scale(own ? 1.0 : .5)).add(0, own ? -.30 : 0, 0), b = a.add(w.scale((far - .5) * go));
        x = side(w);
        y = x.cross(w);
        // O brilho fica depois do pe, para a perna aparecer.
        p.ink(main(tone), tone == 0 ? .35 : .8, fade).seed(seed);
        p.shaft(a.lerp(b, .45), b, .13 * (1 - .5 * k));
        p.ink(Ramp.WHITE, .8, fade).seed(seed + 1);
        p.shaft(a.lerp(b, .62), b, .035 * (1 - .5 * k));
        for (int i = 0; i < (n == 4 ? 3 : 2); i++) {
            double q = (t - .5 - i * .9) / 7;
            if (q <= 0 || q >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : main(tone), .95, ease(q)).seed(seed + i);
            p.ring(a.lerp(b, .95 - .32 * i), x, y, (.25 + (n == 4 ? 1.05 : .62) * out(q)) * (1 - .2 * i), .20 * (1 - q) + .02, -.6 * (1 - q));
        }
        if (tone > 0) for (int i = 0; i < (n == 4 ? 9 : 5); i++) {
            double q = (t - .6 - .25 * i) / 8;
            if (q <= 0 || q >= 1) continue;
            p.ink(i % 3 == 0 ? hot(tone) : main(tone), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, a.lerp(b, .35 + .14 * i).add(turn(x, y, i * 2.4).scale(.22 * q)).add(0, .35 * q, 0), .30 + .22 * q, i, i);
        }
    }

    /** Arranque: riscos de vento para tras, poeira no lugar de onde saiu. */
    public static void dash(Pen p, Vec3 from, Vec3 now, Vec3 way, int tone, double light, double t, long seed) {
        Vec3 d = Pen.flat(way), x = side(d);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(from.subtract(d.scale(.3)), 1.1, 9, .40, t / 13, seed);
        double k = t / 11;
        if (k >= 1) return;
        p.ink(Ramp.WHITE, .9, ease(k)).seed(seed);
        p.ring(from.add(0, .9, 0), x, UP, .4 + .7 * out(k), .10 * (1 - k) + .015, .5);
        for (int i = 0; i < 9; i++) {
            Vec3 s = x.scale((chance(seed, i) - .5) * 1.3).add(0, .2 + 1.5 * chance(seed, i + 9), 0);
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(tone), .85, ease((k - .1 * chance(seed, i + 40)) * 1.1)).seed(seed + i);
            p.streak(from.add(s), from.lerp(now, .92).add(s.scale(.8)), .028);
        }
    }

    /** Um chute entrou. how = 0 leve, 1 medio, 2 pesado. */
    public static void impact(Pen p, Vec3 at, Vec3 way, int how, int tone, boolean own, double light, double t, double life, long seed) {
        Vec3 d = way.lengthSqr() < 1e-6 ? UP : way.normalize(), x = side(d), y = x.cross(d);
        double size = new double[]{.36, .52, .92}[how] * (own ? .72 : 1), n = new double[]{5, 7, 9}[how];
        if (t < n) {
            p.ink(tone == 0 ? Ramp.WHITE : hot(tone)).seed(seed);
            Cell c = how == 2 ? Cell.BURST_BIG : how == 1 ? Cell.BURST_1 : Cell.BURST_0;
            p.board(c, frame(c, t / n), at, size * (.8 + .3 * out(t / 3)), chance(seed, 1) * 6);
            p.ink(Ramp.WHITE, 1, ease(t / n)).seed(seed + 1);
            p.ring(at, x, y, size * (.35 + 1.2 * out(t / n)), .16 * size * (1 - t / n) + .015, .35);
        }
        p.ink(tone == 0 ? Ramp.SPARK : hot(tone));
        p.sparks(at, d, 1.0, 5 + how * 7, .9 + how * .9, t, 6 + 3 * how, .018 + .006 * how, seed);
        if (how == 2) for (int i = 0; i < 2; i++) {
            double q = (t - 1 - i * 1.6) / 9;
            if (q <= 0 || q >= 1) continue;
            p.ink(main(tone), 1, ease(q)).seed(seed + i);
            p.ring(at.add(d.scale(.8 + 1.3 * i)), x, y, 1.5 * out(q) * (1 - .25 * i), .24 * (1 - q) + .02, .7 * (1 - q));
        }
        if (tone == 0 || how == 0) return;
        for (int i = 0; i < 5 + how * 3; i++) {
            double q = (t - .8 * chance(seed, i)) / (life * (.6 + .4 * chance(seed, i + 9)));
            if (q <= 0 || q >= 1) continue;
            p.ink(i % 3 == 0 ? hot(tone) : i % 3 == 1 ? main(tone) : deep(tone), 1, ease((q - .25) / .75)).seed(seed + i);
            tongue(p, at.add(turn(x, y, i * 2.39996).scale(size * .9 * out(q) * (.4 + .6 * chance(seed, i + 20)))).add(d.scale(size * out(q))).add(0, .5 * q, 0), size * (.38 - .14 * q), i, i * 1.3);
        }
        p.ink(Ramp.SMOKE).place(light);
        p.smoke(at, size * .7, .8, 3 + how, .30 + .14 * how, (t - 3) / 16, seed);
    }

    /** O corte do Flambage Shot: uma meia-lua inclinada de fogo que voa, deixa o chao aceso e estoura no fim. */
    public static void slash(Pen p, Vec3 from, Vec3 to, double wide, double speed, int tone, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .2) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d), o = from.add(way.scale(Math.min(1, t * speed / far)));
        double end = far / speed, fade = ease((t - end) / 5), grow = .5 + .6 * out(t / 3);
        Vec3 s = x.scale(Math.cos(.62)).add(y.scale(Math.sin(.62)));
        if (fade < 1) for (int layer = 0; layer < 4; layer++) {
            int n = 20;
            Rib[] ribs = new Rib[n + 1];
            for (int i = 0; i <= n; i++) {
                double u = (double) i / n * 2 - 1, bow = 1 - u * u, lick = .18 * Math.sin(u * 9 + p.now * .9 + layer * 2) * (layer < 3 ? 1 : 0);
                double thick = (layer == 3 ? .24 : 1.25 - .28 * layer) * (.10 + bow) + lick * bow;
                Vec3 edge = o.add(s.scale(u * wide * 1.15 * grow)).add(d.scale(1.25 * bow * grow - .6 - (layer == 3 ? 0 : layer * .10)));
                ribs[i] = new Rib(edge.subtract(d.scale(thick)), edge, 1, fade + .15 * (1 - bow));
            }
            p.ink(layer == 3 ? Ramp.WHITE : layer == 0 ? deep(tone) : layer == 1 ? main(tone) : hot(tone)).seed(seed + layer);
            p.wake(ribs);
        }
        for (int i = 0; i < 12 && i * 1.3 <= far; i++) {
            double age = (t - i * 1.3 / speed) / 17;
            if (age <= 0 || age >= 1) continue;
            Vec3 at = from.add(d.scale(i * 1.3 + .3));
            for (int j = 0; j < 3; j++) {
                p.ink(j == 0 ? hot(tone) : main(tone), 1, ease((age - .15) / .85)).seed(seed + i * 5 + j);
                tongue(p, at.add(s.scale((j - 1) * wide * .7)).add(0, .7 * age, 0), .42 - .2 * age, i + j, i + j);
            }
            p.ink(Ramp.SMOKE, .8).place(light);
            p.smoke(at, wide * .6, .8, 2, .45, (t - i * 1.3 / speed - 4) / 17, seed + i);
        }
        if (t > end) impact(p, to, d, 2, tone, false, light, t - end, 14, seed);
    }

    /** O Concasse girando no ar: rodas de vento e fogo em volta do corpo, cada vez mais rapidas. */
    public static void flips(Pen p, Vec3 o, Vec3 look, int tone, double t, double until, long seed) {
        Vec3 f = Pen.flat(look);
        double k = Math.min(1, t / until), fade = ease((t - until) / 6), spin = -(t * .35 + t * t * .055);
        if (fade >= 1) return;
        for (int i = 0; i < 2; i++) {
            p.ink(main(tone), tone == 0 ? .7 : 1).seed(seed + i);
            arc(p, o, f, UP, 1.15 + .35 * k, spin + i * Math.PI, 1.0 + 1.7 * k, .42, fade + .1);
            p.ink(Ramp.WHITE, .9).seed(seed + i + 4);
            arc(p, o, f, UP, 1.2 + .35 * k, spin + i * Math.PI + .05, .8 + k, .07, fade + .1);
        }
        if (tone > 0) for (int i = 0; i < 10; i++) {
            double q = (p.now * .12 + i * .1) % 1;
            p.ink(i % 3 == 0 ? hot(tone) : main(tone), 1, Math.max(fade, ease(q))).seed(seed + i);
            tongue(p, o.add(turn(f, UP, spin - i * .33).scale(1.15 + .3 * k)).add(0, .2 * q, 0), .26 * (1.2 - .5 * q), i, i);
        }
    }

    /** O calcanhar no chao. r e o raio do dano. Desperto, a cratera fica em brasa. */
    public static void stomp(Pen p, Vec3 feet, double r, int tone, double light, double t, double life, long seed) {
        double k = t / 24;
        p.ink(Ramp.SOOT, 1, ease((t / life - .7) / .3)).place(light).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet, r * .95, seed);
        if (tone > 0) {
            // A lava brilha por dentro das rachaduras e pulsa a cada mordida.
            double pulse = .75 + .25 * Math.cos((t % 10) / 10 * Math.TAU);
            p.ink(main(tone), pulse, ease((t / life - .55) / .45)).seed(seed + 1);
            p.floor(Cell.CRACK_0, 0, feet.add(0, .01, 0), r * .9, seed);
            p.ink(hot(tone), pulse, ease((t / life - .35) / .5)).seed(seed + 2);
            p.floor(Cell.CRACK_1, 0, feet.add(0, .015, 0), r * .55, seed + 1);
            fence(p, feet, r * .88, 18, 1.15, tone, t / life, .01 * t, seed);
            fence(p, feet, r * .45, 8, .9, tone, t / (life * .8), -.02 * t, seed + 50);
            embers(p, feet, r, 2.6, 26, .03, tone, t % 20, 20, seed + (long) (t / 20));
        }
        if (k < 1) {
            p.ink(tone == 0 ? Ramp.AIR : main(tone), 1, k).seed(seed + 1);
            p.front(feet, r);
            p.ink(Ramp.DUSTY).place(light);
            p.dust(feet, r * .9, 20, .62, t / 21, seed);
        }
        for (int i = 0; i < 3; i++) {
            double q = (t - i * 1.4) / 12;
            if (q <= 0 || q >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : main(tone), 1, ease(q)).seed(seed + i);
            p.ring(feet.add(0, .2 + .45 * i, 0), X, Z, r * out(q) * (1 - .18 * i), .55 * (1 - q) + .03, .3);
        }
        // Lascas de chao sobem em roda.
        for (int i = 0; i < 16; i++) {
            double q = t / (11 + 6 * chance(seed, i));
            if (q >= 1) continue;
            double w = i * Math.TAU / 16 + chance(seed, i + 5), v = .5 + .5 * chance(seed, i + 9);
            p.ink(tone > 0 && i % 2 == 0 ? main(tone) : Ramp.DUSTY, 1, ease((q - .6) / .4)).place(tone > 0 && i % 2 == 0 ? .98 : light).seed(seed + i);
            p.board(Cell.ROCK, i, feet.add(polar(w, r * (.3 + .6 * q) * v, 2.6 * v * (q - q * q) * 2)), .10 + .08 * v, t * .4 + i);
        }
        if (t < 9) {
            p.ink(tone == 0 ? Ramp.WHITE : hot(tone)).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), feet.add(0, .7, 0), tone == 0 ? 1.5 : 2.3, .4);
            p.ink(Ramp.WHITE, 1, ease(t / 9)).seed(seed + 3);
            p.shaft(feet, feet.add(0, 5.5 * out(t / 3), 0), .38 * (1 - t / 9));
        }
        p.ink(tone == 0 ? Ramp.SPARK : hot(tone));
        p.sparks(feet.add(0, .3, 0), UP, 1.3, 18, r, t, 13, .03, seed);
    }

    /** A rajada: cada chute abre um furo no ar na frente dele. Desperta, cada furo e um cone de fogo. */
    /** Preto de nanquim, que nao brilha. */
    private static Pen black(Pen p) { return p.ink(Ramp.INK, 1).place(.9).shade(-1); }

    /** Lanca de tinta: larga e rasgada atras, pontuda na frente. */
    private static void spear(Pen p, Vec3 a, Vec3 b, double half, double gone) {
        Vec3 d = b.subtract(a);
        if (d.lengthSqr() < .01) return;
        Vec3 w = p.facing(d.normalize(), a.lerp(b, .5));
        Rib[] ribs = new Rib[13];
        for (int i = 0; i <= 12; i++) {
            double s = i / 12.0, wide = half * Math.pow(1 - s, .8) * Math.min(1, s * 6 + .5);
            Vec3 at = a.add(d.scale(s));
            ribs[i] = new Rib(at.subtract(w.scale(wide)), at.add(w.scale(wide + .004)), 1, Math.min(1, gone + .50 * Math.pow(1 - s, 2.6)));
        }
        p.wake(ribs);
    }

    /**
     * Extra Hachis. As pernas inteiras sao do DiableModel e cada uma deixa aqui uma lanca de tinta que fecha no alvo, uma estrela
     * amarela onde bate, lascas pretas e riscos em trio. kicks = {lado, altura, quanto esticou, quanto se ve, numero}.
     */
    public static void hachis(Pen p, Vec3 o, Vec3 look, double reach, double[][] kicks, int at, int step, int count, int tone, boolean own, double light, double t, long seed) {
        Vec3 d = new Vec3(look.x, look.y * .6, look.z).normalize(), x = side(d), y = x.cross(d), goal = o.add(d.scale(reach * .70));
        if (kicks.length > 0) {
            // O clarao atras do alvo: e ele que faz o preto aparecer.
            p.ink(tone == 0 ? Ramp.WHITE : hot(tone), own ? .22 : .16).seed(seed);
            p.board(Cell.GLOW, 0, goal.add(d.scale(.9)), own ? 1.5 : 1.5, 0);
            for (int i = 0; i < 7; i++) {
                double w = i * Math.TAU / 7 + (int) (t / 1.7) * .9;
                p.ink(Ramp.WHITE, .30).seed(seed + i);
                spear(p, goal.add(d.scale(.7)).add(turn(x, y, w).scale(1.9)), goal.add(d.scale(.7)), .16, .15);
            }
        }
        for (double[] k : kicks) {
            int i = (int) k[4];
            if (own && i % 2 == 0) continue;
            double r = Math.max(.05, Math.hypot(k[0], k[1])), gone = .9 * (1 - k[3]), wide = (own ? .09 : .27) * (.7 + .5 * chance(seed, i));
            Vec3 off = x.scale(-k[0]).add(y.scale(k[1])), a = o.add(off.scale(own ? .9 / r : .58)).add(d.scale(own ? 1.1 : -.45));
            Vec3 tip = a.lerp(goal.add(off.scale(own ? .38 : .80)).add(d.scale(.3 * (chance(seed, i + 20) - .5))), .25 + .75 * k[2]);
            black(p).seed(seed + i * 7L);
            spear(p, a, tip, wide, gone);
            if (tone > 0) {
                p.ink(deep(tone), 1).seed(seed + i * 7L);
                spear(p, a.lerp(tip, .05), tip, wide * .86, gone);
                p.ink(main(tone), 1).seed(seed + i * 7L + 1);
                spear(p, a.lerp(tip, .12), tip, wide * .72, gone);
                p.ink(hot(tone), 1).seed(seed + i * 7L + 2);
                spear(p, a.lerp(tip, .35), tip, wide * .34, gone);
                p.ink(i % 2 == 0 ? main(tone) : hot(tone), 1, gone).seed(seed + i);
                tongue(p, a.lerp(tip, .7), own ? .14 : .26, i, r * i);
            }
        }
        double ran = t - at;
        if (ran > 0 && ran < count * step + 3) {
            // Riscos em trio em volta do alvo, trocados a cada dois ticks.
            int beat = (int) Math.floor((t - at + 1.5) / 1.7);
            // As estrelas piscam num desenho sim e noutro nao, espalhadas pelo corpo do alvo.
            if (beat % 2 == 1) for (int i = 0; i < 5; i++) {
                double w = i * 2.39996 + beat, far = .18 + .5 * chance(seed + beat, i + 50);
                p.ink(Ramp.SPARK).seed(seed + beat + i);
                p.board(Cell.BURST_0, 1, goal.add(x.scale(far * Math.cos(w))).add(y.scale(1.25 * far * Math.sin(w))).subtract(d.scale(.35)), (own ? .30 : .50) * (.7 + .7 * chance(seed + beat, i + 40)), w);
            }
            for (int i = 0; i < 9; i++) for (int j = -1; j <= 1; j++) {
                double w = (i + .8 * chance(seed + beat, i)) * Math.TAU / 9, far = .9 + .35 * chance(seed + beat, i + 9);
                Vec3 e = turn(x, y, w + j * .035);
                (tone == 0 ? black(p) : p.ink(hot(tone), .8)).seed(seed + i);
                p.shaft(goal.add(e.scale(far)), goal.add(e.scale(far + .5 + .4 * chance(seed + beat, i + 30 + j))), .007);
            }
            for (int n = 0; n < count; n++) {
                black(p);
                p.sparks(goal, d, 1.3, 4, 1.1, ran - n * step, 7, .02, seed + n * 11L);
            }
        }
        double end = t - at - count * step;
        if (tone > 0 && end > -4) {
            p.ink(Ramp.SMOKE, .8).place(light);
            p.smoke(o.add(d.scale(reach * .6)).add(0, -.6, 0), 1.3, 1.2, 7, .5, (end + 4) / 22, seed);
        }
    }

    // ================================================================ 4, NO AR

    public static void launch(Pen p, Vec3 feet, int tone, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.5, 12, .42, t / 16, seed);
        double k = t / 13;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 1 ? main(tone) : Ramp.WHITE, 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .15 + (.8 + 1.1 * i) * out(k), 0), X, Z, (.85 - .2 * i) * (.4 + .6 * out(k)), .15 * (1 - k) + .02, .35);
        }
        if (tone > 0) fence(p, feet, .8 * out(k), 8, .8, tone, k, t * .1, seed);
    }

    /** O chute no ar: uma chapa de ar comprimido aparece debaixo do pe, racha e empurra ele. */
    public static void sky(Pen p, Vec3 foot, Vec3 way, int n, int tone, double t, double life, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        double k = t / life, s = .8 + .07 * n;
        for (int i = 0; i < 4; i++) {
            double q = (t - i * 1.1) / (9 + 2 * i);
            if (q <= 0 || q >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : tone == 0 ? Ramp.AIR : main(tone), 1, ease(q)).seed(seed + i);
            p.ring(foot.subtract(d.scale((.2 + .75 * i) * out(q))), x, y, s * (.3 + (1.25 - .22 * i) * out(q)), .24 * (1 - q) + .02, -.5 * (1 - q));
        }
        if (t < 8) {
            p.ink(Ramp.WHITE, 1, ease(t / 8)).seed(seed);
            p.plane(Sink.LIGHT, Cell.CRACK_1, 0, foot, x.scale(s * (.7 + .5 * out(t / 4))), y.scale(s * (.7 + .5 * out(t / 4))));
            p.board(Cell.BURST_1, frame(Cell.BURST_1, t / 8), foot, .55, seed);
        }
        p.ink(Ramp.STEAM, .8).seed(seed);
        p.smoke(foot.subtract(d.scale(.3)), .8, -.5, 6, .34, k, seed);
        p.ink(tone == 0 ? Ramp.WHITE : hot(tone));
        p.sparks(foot, d.scale(-1), .9, 10, 2.1, t, 10, .022, seed);
        if (tone > 0) for (int i = 0; i < 6; i++) {
            double q = t / (8 + 5 * chance(seed, i));
            if (q >= 1) continue;
            p.ink(i % 2 == 0 ? main(tone) : hot(tone), 1, ease((q - .1) / .9)).seed(seed + i);
            tongue(p, foot.add(turn(x, y, i * 1.05).scale(.75 * out(q))).subtract(d.scale(.9 * q)), .32 * (1.1 - .4 * q), i, i);
        }
    }

    /** Chegada no chao. hard = mergulho. */
    public static void landing(Pen p, Vec3 feet, boolean hard, int tone, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, hard ? 2.5 : 1.5, hard ? 16 : 9, .40, t / 17, seed);
        if (!hard) return;
        double k = t / life;
        p.ink(Ramp.SOOT, 1, ease((k - .4) / .6)).place(light).seed(seed);
        p.floor(Cell.CRACK_1, 0, feet, 2.2, seed);
        p.ink(main(tone), 1, k).seed(seed + 1);
        p.front(feet, 3.2);
        for (int i = 0; i < 2; i++) {
            double q = (t - i * 1.6) / 11;
            if (q <= 0 || q >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : main(tone), 1, ease(q)).seed(seed + i);
            p.ring(feet.add(0, .2 + .4 * i, 0), X, Z, 3.2 * out(q), .42 * (1 - q) + .03, .25);
        }
        if (tone > 0) fence(p, feet, 2.3 * out(k * 2), 12, 1, tone, k, 0, seed);
        p.ink(tone == 0 ? Ramp.SPARK : hot(tone));
        p.sparks(feet.add(0, .3, 0), UP, 1.3, 14, 2.4, t, 11, .026, seed);
    }

    /** Caindo com o pe na frente: o ar abre em cone, e desperto ele vira um cometa. */
    public static void dive(Pen p, Vec3 foot, Vec3 fall, int tone, boolean own, long seed) {
        Vec3 d = fall.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 4; i++) {
            double k = (p.now * .19 + i / 4.0) % 1;
            p.ink(i % 2 == 0 ? Ramp.WHITE : main(tone), 1, .1 + k * .9).seed(seed + i);
            p.ring(foot.subtract(d.scale(-.1 + 3.0 * k)), x, y, .2 + 1.0 * k, .2 * (1 - k) + .02, -.8);
        }
        if (own) return;
        p.ink(main(tone), tone == 0 ? .6 : 1, .12).seed(seed);
        p.beam(foot.subtract(d.scale(4)), foot.add(d.scale(.2)), tone == 0 ? .16 : .34);
        if (tone == 0) return;
        p.ink(Ramp.WHITE, 1, .15).seed(seed + 1);
        p.beam(foot.subtract(d.scale(2.5)), foot.add(d.scale(.2)), .13);
        for (int i = 0; i < 12; i++) {
            double k = (p.now * .13 + i / 12.0) % 1;
            p.ink(i % 3 == 0 ? hot(tone) : i % 3 == 1 ? main(tone) : deep(tone), 1, ease((k - .2) / .8)).seed(seed + i);
            tongue(p, foot.subtract(d.scale(3.6 * k)).add(turn(x, y, i * 2.4).scale(.18 + .45 * k)), .44 * (1 - .45 * k), i, i);
        }
    }

    // ================================================================ 5, O TORNADO

    /** Party Table. r e o raio do dano. O tornado cresce, gira e sobe; o fim fica por conta do bouquet. */
    public static void party(Pen p, Vec3 feet, double r, int tone, boolean own, double light, double t, double end, long seed) {
        double grow = ease((t - 5) / 9), fade = ease((t - end) / 9), high = 6.2 * grow, spin = t * .30 + t * t * .004;
        if (grow <= 0) return;
        double shown = own ? .55 : 1;
        // Cinco fitas sobem torcendo. Embaixo fechado, em cima aberto.
        for (int i = 0; i < 5; i++) {
            int n = 40;
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, w = -spin - i * Math.TAU / 5 - u * 4.4, q = funnel(u, r) * grow * (1 + .05 * Math.sin(t * .7 + u * 8 + i));
                Vec3 a = feet.add(polar(w, q, high * u)), b = feet.add(polar(w - .10, q * 1.02, high * u + .75 * (1 - .45 * u) * grow));
                ribs[j] = new Rib(a, b, shown * Math.min(1, u * 7 + .15), fade + .10 + .75 * Math.pow(u, 2.4));
            }
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? hot(tone) : i == 4 ? deep(tone) : main(tone)).seed(seed + i);
            p.wake(ribs);
        }
        // Aneis deitados que sobem.
        for (int i = 0; i < 5; i++) {
            double u = (t * .045 + i * .2) % 1;
            p.ink(i % 2 == 0 ? main(tone) : hot(tone), .8 * shown, fade + .15 + .8 * u * u).seed(seed + 20 + i);
            arc(p, feet.add(0, high * u + .15, 0), X, Z, funnel(u, r) * grow, -spin * 1.3 - i * 1.7, 4.2, .20, fade + .6 * u * u);
        }
        for (int i = 0; i < 26; i++) {
            double u = (t * .05 + chance(seed, i)) % 1, w = -spin * 1.1 - i * 2.4;
            p.ink(i % 4 == 0 ? hot(tone) : i % 4 == 3 ? deep(tone) : main(tone), shown, Math.max(fade, ease((u - .35) / .65))).seed(seed + i);
            tongue(p, feet.add(polar(w, funnel(u, r) * grow * (.8 + .25 * chance(seed, i + 30)), high * u + .25)), .34 + .34 * u, i, .3 * Math.sin(w));
        }
        // O chao mostra ate onde pega.
        p.ink(main(tone), .9, fade + .1).seed(seed + 9);
        arc(p, feet.add(0, .10, 0), X, Z, r * grow, -spin * 1.5, 5.6, .16, fade);
        fence(p, feet, r * .97 * grow, 14, .75, tone, Math.min(.5, t / 30) + .5 * fade, -spin * .35, seed + 80);
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 3; i++) p.dust(feet, r * .9, 6, .42, ((t + i * 5) % 15) / 15 + (fade > 0 ? 1 : 0), seed + i + (long) ((t + i * 5) / 15) * 9);
        for (int i = 0; i < 14; i++) {
            double u = (t * .06 + chance(seed, i + 90)) % 1, w = -spin - i * 1.7;
            Vec3 a = feet.add(polar(w, funnel(u, r) * grow * 1.25, high * u));
            p.ink(hot(tone), Math.sin(Math.PI * u) * (1 - fade)).seed(seed + i);
            p.streak(feet.add(polar(w + .16, funnel(u, r) * grow * 1.25, high * u - .1)), a, .03);
        }
    }

    private static double funnel(double u, double r) { return r * (.30 + .26 * u + .62 * u * u); }

    /** O fim: o tornado abre como uma flor de fogo. */
    public static void bouquet(Pen p, Vec3 feet, double r, int tone, double light, double t, double life, long seed) {
        double k = t / life;
        stompless(p, feet, r, tone, light, t, seed);
        for (int i = 0; i < 9; i++) {
            double w = i * Math.TAU / 9 + seed, q = t / (18 + 5 * chance(seed, i));
            if (q >= 1) continue;
            Vec3 d = polar(w, 1, 0), s = side(d);
            int n = 16;
            Rib[] ribs = new Rib[n + 1];
            // Cada petala sai do chao, sobe e dobra para fora.
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, reach = out(q * 1.8);
                Vec3 o = feet.add(d.scale(r * (.16 + .95 * u * u) * reach)).add(0, 4.4 * reach * Math.sin(u * 2.2) * (1 - .25 * q), 0);
                double wide = .62 * Math.sin(Math.PI * Math.min(1, u * .9 + .1)) * (1 + q);
                ribs[j] = new Rib(o.subtract(s.scale(wide)), o.add(s.scale(wide)), 1, ease((q - .2) / .8) + .2 * u);
            }
            p.ink(i % 3 == 0 ? hot(tone) : i % 3 == 1 ? main(tone) : deep(tone)).seed(seed + i);
            p.wake(ribs);
        }
        if (t < 11) {
            p.ink(Ramp.WHITE, 1, ease(t / 11)).seed(seed);
            p.shaft(feet, feet.add(0, 10 * out(t / 3), 0), .6 * (1 - t / 11));
            p.ink(hot(tone));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 11), feet.add(0, 1.6, 0), 2.6, .2);
        }
        embers(p, feet, r * 1.1, 5.5, 34, .038, tone, t, life, seed);
        p.ink(Ramp.SMOKE).place(light);
        p.smoke(feet.add(0, 1, 0), r * .8, 3, 12, .85, (k - .12) / .88, seed);
    }

    /** Aneis, poeira e marca no chao de um estouro, sem a cratera. */
    private static void stompless(Pen p, Vec3 feet, double r, int tone, double light, double t, long seed) {
        p.ink(Ramp.SOOT, .9, ease((t - 10) / 20)).place(light).seed(seed);
        p.floor(Cell.SPLAT, 1, feet, r * .8, seed);
        p.ink(main(tone), 1, Math.min(1, t / 20)).seed(seed + 1);
        p.front(feet, r);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, r, 20, .6, t / 22, seed);
        for (int i = 0; i < 3; i++) {
            double q = (t - i * 1.5) / 13;
            if (q <= 0 || q >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? main(tone) : deep(tone), 1, ease(q)).seed(seed + i);
            p.ring(feet.add(0, .2 + .5 * i, 0), X, Z, r * out(q), .6 * (1 - q) + .03, .3);
        }
    }

    // ================================================================ 6, A PEDALADA

    /** As duas rodas da bicicleta, desenhadas com o rastro dos pes. */
    public static void wheel(Pen p, Vec3 o, Vec3 way, int tone, boolean own, double t, double life, long seed) {
        Vec3 f = Pen.flat(way), s = side(f), hub = o.add(f.scale(own ? 1.9 : 1.15)).add(0, own ? .30 : 0, 0);
        double fade = ease((t - life + 5) / 5), grow = out(t / 4), spin = -t * 1.15;
        for (int w = -1; w <= 1; w += 2) {
            Vec3 c = hub.add(s.scale(.24 * w));
            double a = spin + (w > 0 ? Math.PI : 0), r = .95 * grow;
            p.ink(main(tone)).seed(seed + w);
            arc(p, c, f, UP, r, a, 4.6, .40, fade + .05);
            p.ink(hot(tone)).seed(seed + w + 3);
            arc(p, c, f, UP, r * .98, a, 2.4, .20, fade);
            p.ink(Ramp.WHITE).seed(seed + w + 6);
            arc(p, c, f, UP, r * 1.03, a + .05, 1.5, .07, fade);
            // Os raios da roda.
            for (int i = 0; i < 3; i++) {
                p.ink(deep(tone), .75, fade + .2).seed(seed + i);
                p.streak(c, c.add(turn(f, UP, a - i * 2.09).scale(r * .9)), .03);
            }
        }
        // O fogo fica para tras, como o rastro de um foguete.
        for (int i = 0; i < 14; i++) {
            double k = (t * .10 + i / 14.0) % 1;
            p.ink(i % 3 == 0 ? hot(tone) : i % 3 == 1 ? main(tone) : deep(tone), own ? .5 : 1, Math.max(fade, ease((k - .15) / .85))).seed(seed + i);
            tongue(p, hub.subtract(f.scale(.4 + 3.0 * k)).add(s.scale((chance(seed, i) - .5) * .9)).add(0, .2 * k + (chance(seed, i + 9) - .5) * .8, 0), .34 * (1.15 - .5 * k), i, i);
        }
        p.ink(hot(tone));
        p.sparks(hub.add(f.scale(.8)), f.add(0, .7, 0), 1.1, 9, 1.5, t % 5, 5, .022, seed + (long) (t / 5));
    }

    /** A marca da grelha: cinco riscos em brasa no corpo, que esfriam devagar. at segue o alvo. */
    public static void grill(Pen p, Vec3 at, Vec3 way, int tone, double light, double t, double life, long seed) {
        Vec3 d = Pen.flat(way), x = side(d);
        double k = t / life, cool = ease((k - .15) / .5);
        for (int i = -2; i <= 2; i++) {
            double own = Math.clamp((t - Math.abs(i) * .4) / 2, 0, 1), half = (.62 - .07 * Math.abs(i)) * own;
            Vec3 o = at.add(0, i * .17, 0), slant = x.scale(half).add(0, half * .35, 0);
            p.ink(t < 5 ? Ramp.WHITE : cool < .5 ? hot(tone) : main(tone), 1, ease((k - .55) / .45)).seed(seed + i);
            p.streak(o.subtract(slant), o.add(slant), .055);
            p.ink(deep(tone), .9, ease((k - .6) / .4)).seed(seed + i + 9);
            p.shaft(o.subtract(slant), o.add(slant), .085);
        }
        p.ink(Ramp.STEAM).place(light);
        p.smoke(at, .4, 1.6, 6, .34, (t - 2) / (life - 2), seed);
        for (int i = 0; i < 2; i++) {
            double q = (t - i * 2) / 12;
            if (q <= 0 || q >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : main(tone), 1, ease(q)).seed(seed + i);
            p.ring(at.add(d.scale(1.0 * i + .3)), x, UP, .4 + 1.9 * out(q), .30 * (1 - q) + .02, .7 * (1 - q));
        }
    }

    // ================================================================ 7, IFRIT JAMBE

    /** O fogo gira, fica branco e vira azul no tick turn. */
    public static void ignite(Pen p, Vec3 feet, double turn, double light, double t, double life, long seed) {
        int tone = t < turn ? 1 : 2;
        double fade = ease((t - life + 7) / 7), spin = -(t * .45 + t * t * .02);
        for (int i = 0; i < 4; i++) {
            double r = (1.9 - .25 * i) * out(t / 6) * (t < turn ? 1 - .35 * ease((t - turn + 5) / 5) : .65 + .55 * out((t - turn) / 5));
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? hot(tone) : i == 2 ? main(tone) : deep(tone)).seed(seed + i);
            arc(p, feet.add(0, .15 + .55 * i, 0), X, Z, r, spin - i * 1.6, 4.2, .26, fade + .1);
        }
        fence(p, feet, 1.7, 12, 1.1, tone, .12 + .3 * Math.min(1, t / life) + .58 * fade, spin * .2, seed);
        embers(p, feet, 1.9, 3.2, 20, .03, tone, t % 12, 12, seed + (long) (t / 12));
        double b = t - turn;
        if (b < 0 || b > 16) return;
        if (b < 9) {
            p.ink(Ramp.WHITE, 1, ease(b / 9)).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, b / 9), feet.add(0, .9, 0), 1.9, .5);
            p.shaft(feet, feet.add(0, 8, 0), .35 * (1 - b / 9));
        }
        p.ink(hot(2), 1, ease(b / 14)).seed(seed + 7);
        p.ring(feet.add(0, .3, 0), X, Z, 4.2 * out(b / 12), .5 * (1 - b / 16) + .02, .3);
        for (int i = 0; i < 4; i++) if (b < 11) {
            p.ink(i % 2 == 0 ? Ramp.ICE : Ramp.VOLT, 1, ease((b - 5) / 6)).seed(seed + i);
            p.bolt(feet.add(0, .9, 0), feet.add(polar(i * 1.57 + seed, 2.6, .4 + 1.6 * chance(seed, i))), .045, seed + i, .5, 1);
        }
    }

    /** Uma passagem: ele atravessa como um raio azul e o fogo fica no caminho. */
    public static void pass(Pen p, Vec3 from, Vec3 to, int n, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from), d = way.normalize(), x = side(d), y = x.cross(d);
        double head = out(t / 4), tail = ease((t - 3) / 8), fade = ease((t - 5) / (life - 5));
        Vec3 a = from.add(way.scale(tail * .9)), b = from.add(way.scale(head));
        p.ink(deep(2), 1, fade).seed(seed);
        p.beam(a, b, .55 * (1 - .5 * fade));
        p.ink(main(2), 1, fade).seed(seed + 1);
        p.beam(a, b, .32 * (1 - .5 * fade));
        p.ink(Ramp.WHITE, 1, fade).seed(seed + 2);
        p.beam(a.lerp(b, .15), b, .12);
        for (int i = 0; i < 2; i++) {
            p.ink(i == 0 ? hot(2) : main(2)).seed(seed + i);
            helix(p, from, d, way.length(), .35, 1.0, 2.6, i * Math.PI + n, tail * .8, head, .45, fade);
        }
        if (t < 11) {
            p.ink(Ramp.ICE, 1, ease((t - 4) / 7)).seed(seed + 4);
            p.bolt(a, b, .05, seed + n, .7, 2);
        }
        for (int i = 0; i < 12; i++) {
            double u = i / 11.0, q = (t - u * 3.5) / 12;
            if (q <= 0 || q >= 1) continue;
            p.ink(i % 3 == 0 ? hot(2) : i % 3 == 1 ? main(2) : deep(2), 1, ease((q - .1) / .9)).seed(seed + i);
            tongue(p, from.add(way.scale(u)).add(turn(x, y, i * 2.4).scale(.4 * q)).add(0, .6 * q, 0), .46 * (1.1 - .4 * q), i, i);
        }
        // O corte no meio, onde o alvo esta.
        Vec3 mid = from.lerp(to, .5);
        double c = (t - 2.5) / 11;
        if (c > 0 && c < 1) {
            p.ink(main(2)).seed(seed + 8);
            p.slash(mid, d, y.scale(n % 2 == 0 ? 1 : -1).add(x.scale(.5)), 2.5, -.4, Math.PI + .2, .34, c);
            p.ink(Ramp.WHITE).seed(seed + 9);
            p.slash(mid, d, y.scale(n % 2 == 0 ? 1 : -1).add(x.scale(.5)), 2.55, -.3, Math.PI + .2, .06, c * 1.1);
        }
    }

    /** Boeuf Burst: uma broca de fogo azul sai do pe, abre enquanto avanca e explode no fim. */
    public static void burst(Pen p, Vec3 from, Vec3 way, double far, double wide, double light, double t, double life, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d), to = from.add(d.scale(far));
        double head = out(t / 6), tail = ease((t - 9) / 20) * .85, fade = ease((t - 12) / (life - 16));
        for (int i = 0; i < 6; i++) {
            p.ink(i == 0 ? Ramp.WHITE : i % 3 == 1 ? main(2) : i % 3 == 2 ? hot(2) : deep(2)).seed(seed + i);
            helix(p, from, d, far, .25, wide * (i < 3 ? 1.15 : .75), 2.2, i * Math.TAU / 6 - t * .32, tail, head, i == 0 ? .10 : .46, fade);
        }
        p.ink(main(2), 1, fade).seed(seed + 9);
        p.beam(from.add(d.scale(far * tail)), from.add(d.scale(far * head)), .95 * (1 - .6 * fade));
        p.ink(Ramp.WHITE, 1, ease((t - 6) / 14)).seed(seed + 10);
        p.beam(from, from.add(d.scale(far * head)), .42 * (1 - .5 * fade));
        for (int i = 0; i < 6; i++) {
            double q = (t - .5 - i * .9) / 14;
            if (q <= 0 || q >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : hot(2), 1, ease(q)).seed(seed + i);
            p.ring(from.add(d.scale(.6 + far * i / 6)), x, y, (.6 + wide * (.5 + .16 * i) * 1.1) * out(q), .46 * (1 - q) + .03, -.7 * (1 - q));
        }
        for (int i = 0; i < 5; i++) if (t < 18) {
            p.ink(i % 2 == 0 ? Ramp.ICE : Ramp.VOLT, 1, ease((t - 9) / 9)).seed(seed + i);
            p.bolt(from, from.add(d.scale(far * head * (.6 + .4 * chance(seed, i)))).add(turn(x, y, i * 1.26 + seed).scale(wide * 1.1 * head)), .06, seed + i * 7, 1.0, 2);
        }
        for (int i = 0; i < 34; i++) {
            double u = chance(seed, i), q = (t - u * 6) / (life * (.35 + .35 * chance(seed, i + 40)));
            if (q <= 0 || q >= 1) continue;
            p.ink(i % 4 == 0 ? hot(2) : i % 4 == 3 ? deep(2) : main(2), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, from.add(d.scale(far * u)).add(turn(x, y, i * 2.4 + q).scale(wide * (.3 + .7 * u) * (.4 + .6 * out(q)))).add(0, .9 * q, 0), .55 + .35 * u - .3 * q, i, i);
        }
        if (t < 10) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 10), from, 2.2, .3);
        }
        // A bola do fim.
        double e = t - 6;
        if (e > 0) {
            if (e < 12) {
                p.ink(hot(2), .9, e / 12).seed(seed + 3);
                p.bubble(to, wide * 1.35 * out(e / 8));
                p.ink(Ramp.WHITE).seed(seed + 4);
                p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, e / 12), to, 3.0, .9);
            }
            p.ink(Ramp.SMOKE).place(light);
            p.smoke(to, wide, 2.4, 12, 1.0, (e - 3) / (life - 9), seed);
        }
        p.ink(hot(2));
        p.sparks(from.add(d.scale(1.5)), d, .9, 34, far * .7, t, 18, .045, seed);
        p.ink(Ramp.SMOKE, .8).place(light);
        for (int i = 0; i < 4; i++) p.smoke(from.add(d.scale(far * (.15 + .22 * i))), wide * .7, 1.2, 4, .6, (t - 8 - i) / 26, seed + i);
    }

    // ================================================================ O PONTO DA CARNE

    /** Quanto o alvo ja cozinhou: 1 um fio de vapor, 2 fumaca e brasas, 3 chamas baixas e brilho. */
    public static void cooked(Pen p, Vec3 feet, double wide, double high, int level, double fade, int tone, double light, long seed) {
        for (int i = 0; i < level + 1; i++) {
            double k = (p.now * .03 + i / (level + 1.0)) % 1;
            p.ink(level == 3 ? Ramp.SMOKE : Ramp.STEAM, .55 * Math.sin(Math.PI * k) * fade, .2 * k).place(light).seed(seed + i);
            Cell c = i % 2 == 0 ? Cell.PUFF_0 : Cell.PUFF_2;
            p.board(Sink.SMOKE, c, frame(c, k), feet.add(polar(i * 2.4, wide * .4, high * (.75 + .6 * k))), .16 + .16 * k, k);
        }
        if (level < 2) return;
        for (int i = 0; i < level * 3; i++) {
            double k = (p.now * .05 + chance(seed, i)) % 1, w = i * 2.4 + p.now * .03;
            p.ink(i % 2 == 0 ? hot(tone) : main(tone), Math.sin(Math.PI * k) * fade).seed(seed + i);
            Vec3 at = feet.add(polar(w, wide * .65, high * k));
            p.streak(at.add(0, -.07, 0), at, .02);
        }
        if (level < 3) return;
        for (int i = 0; i < 6; i++) {
            Cell c = i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1;
            p.ink(i % 3 == 0 ? hot(tone) : main(tone), .9 * fade, .15).seed(seed + i);
            p.standing(Sink.LIGHT, c, p.loop(c, .5, i * 3), feet.add(polar(i * Math.TAU / 6 + .4, wide * .62, 0)), .34, .42 + .1 * (i % 2));
        }
        double k = (p.now * .05) % 1;
        p.ink(hot(tone), .8 * fade, ease(k)).seed(seed);
        p.ring(feet.add(0, .08, 0), X, Z, wide * .7 + .6 * k, .09 * (1 - k) + .02);
    }

    /** Bien Cuit: servido. */
    public static void served(Pen p, Vec3 at, double r, int tone, double light, double t, double life, long seed) {
        double k = t / life;
        if (t < 10) {
            p.ink(hot(tone)).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 10), at, 1.7, seed);
            p.ink(main(tone), .8, t / 10).seed(seed + 1);
            p.bubble(at, r * .8 * out(t / 7));
        }
        for (int i = 0; i < 14; i++) {
            double q = t / (10 + 9 * chance(seed, i));
            if (q >= 1) continue;
            Vec3 d = polar(i * 2.39996, 1, .2 + 1.2 * chance(seed, i + 9)).normalize();
            p.ink(i % 3 == 0 ? hot(tone) : i % 3 == 1 ? main(tone) : deep(tone), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, at.add(d.scale(r * .75 * out(q))), .50 * (1.1 - .5 * q), i, i);
        }
        // Estrelinhas douradas de prato pronto.
        for (int i = 0; i < 6; i++) {
            double q = (t - 3 - i) / 13;
            if (q <= 0 || q >= 1) continue;
            p.ink(Ramp.GOLD).seed(seed + i);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, q), at.add(polar(i * 1.05 + seed, 1.1 + .4 * q, .5 + .8 * q)), .30, i);
        }
        p.ink(Ramp.SPARK);
        p.sparks(at, UP, 2.2, 18, 2.6, t, 13, .028, seed);
        p.ink(Ramp.SMOKE).place(light);
        p.smoke(at, r * .5, 1.6, 7, .5, (k - .1) / .9, seed);
    }

    // ================================================================ HELL MEMORIES

    /** O corpo pega fogo. O ar e sugado para ele, e no tick 5 uma cortina de chamas sobe e cobre tudo, como no anime. */
    public static void hell(Pen p, Vec3 feet, int tone, boolean own, double light, double t, double life, long seed) {
        Vec3 heart = feet.add(0, 1, 0);
        if (t < 6) {
            double k = t / 6;
            for (int i = 0; i < 16; i++) {
                Vec3 d = polar(i * 2.39996 + seed, 1, -.6 + 1.6 * chance(seed, i)).normalize();
                double far = 2.6 * (1 - ease(k + .25 * chance(seed, i + 20))) + .3;
                p.ink(i % 2 == 0 ? hot(tone) : main(tone), k).seed(seed + i);
                p.streak(heart.add(d.scale(far + .5)), heart.add(d.scale(far)), .022);
            }
            p.ink(deep(tone), .9 * k).seed(seed);
            p.ring(feet.add(0, .06, 0), X, Z, 2.2 - 1.7 * ease(k), .10);
        }
        double b = t - 5;
        if (b < 0) return;
        double k = b / (life - 5);
        p.ink(main(tone), 1, ease((k - .3) / .7)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet.add(0, .01, 0), 1.8, seed);
        // A cortina: duas rodas de chamas que giram ao contrario, abertas o bastante para ver a silhueta dele de bracos abertos.
        fence(p, feet, 1.3 + 1.1 * out(b / 12), own ? 12 : 16, own ? 2.2 : 1.7, tone, k * 1.15, .05 * b, seed);
        fence(p, feet, .7 + .4 * out(b / 10), 9, own ? 1.4 : .9, tone, k * 1.3, -.06 * b, seed + 50);
        for (int i = 0; i < 2; i++) if (b < 14) {
            p.ink(i == 0 ? Ramp.WHITE : hot(tone)).seed(seed + i);
            helix(p, feet, UP, 4.5, .7, 1.9, 1.3, i * Math.PI - b * .3, ease((b - 3) / 11) * .9, out(b / 5), .28, ease((b - 5) / 9));
        }
        if (b < 9) {
            if (!own) {
                p.ink(Ramp.WHITE, 1, b / 9).seed(seed);
                p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, b / 9), heart, 1.5, .4);
                p.shaft(feet, feet.add(0, 9, 0), .4 * (1 - b / 9));
            }
            p.ink(soft(tone), 1, b / 9).seed(seed + 3);
            p.ring(feet.add(0, .25, 0), X, Z, 3.6 * out(b / 8), .45 * (1 - b / 9) + .02, .3);
        }
        embers(p, feet, 1.6, 4, 24, .035, tone, b, life - 5, seed);
        p.ink(hot(tone));
        p.sparks(heart, UP, 1.8, 22, 2.4, b, 15, .03, seed);
        p.ink(Ramp.SMOKE).place(light);
        p.smoke(feet.add(0, 1.8, 0), 1.1, 2.2, 6, .6, (k - .15) / .85, seed);
    }

    /** O fogo que fica no corpo enquanto a vida esta baixa. Por dentro, so as pontas lambem a borda de baixo da tela. */
    public static void aura(Pen p, Vec3 feet, double wide, double high, double k, int tone, boolean own, double light, long seed) {
        if (own) {
            for (int i = 0; i < 8; i++) {
                Cell c = i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1;
                p.ink(i % 3 == 0 ? hot(tone) : main(tone), .8 * k, .2).seed(seed + i);
                p.standing(Sink.LIGHT, c, p.loop(c, .5, i * 3), feet.add(polar(i * Math.TAU / 8 + .2, 1.15, 0)), .62, .84 + .26 * chance(seed, i));
            }
            embers(p, feet, 1.3, 2.2, 10, .018, tone, p.now % 30, 30, seed + (long) (p.now / 30));
            return;
        }
        // Linguas que nascem nos pes, nas costas e nos ombros e sobem soltando do corpo.
        for (int i = 0; i < 16; i++) {
            double rise = (p.now * .062 + i / 16.0 * 5) % 1, w = i * 2.39996 + Math.floor(p.now * .062 + i / 16.0 * 5) * 1.3, from = high * (.05 + .80 * ((i * .37) % 1));
            Vec3 at = feet.add(polar(w, wide * (.52 + .25 * rise), from + high * .42 * rise));
            p.ink(i % 4 == 0 ? hot(tone) : i % 4 == 3 ? deep(tone) : main(tone), .95 * k, .1 + .9 * ease((rise - .4) / .6)).seed(seed + i);
            tongue(p, at, (.20 + .13 * chance(seed, i)) * (1.25 - .6 * rise) * high / 1.8, i, .18 * Math.sin(p.now * .3 + i));
        }
        // A chama que sai do alto, a parte que mais se ve de longe.
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? main(tone) : hot(tone), .9 * k, .1).seed(seed + 40 + i);
            tongue(p, feet.add(polar(i * 2.1 + p.now * .03, wide * .25, high * (1.06 + .06 * i))), (.42 - .09 * i) * high / 1.8, i, .12 * Math.sin(p.now * .25 + i));
        }
        embers(p, feet, wide * 1.3, high * 1.6, 9, .025, tone, p.now % 24, 24, seed + (long) (p.now / 24));
        double q = (p.now * .04) % 1;
        p.ink(main(tone), .7 * k, ease(q)).seed(seed);
        p.ring(feet.add(0, .07, 0), X, Z, wide * .7 + .7 * q, .08 * (1 - q) + .02);
        p.ink(Ramp.SMOKE, .4 * Math.sin(Math.PI * q) * k, .3 * q).place(light).seed(seed + (long) (p.now * .04));
        p.board(Sink.SMOKE, Cell.PUFF_1, frame(Cell.PUFF_1, q), feet.add(0, high * (1.1 + .6 * q), 0), .24 + .2 * q, q);
    }

    /** O chute Hell Memories: o alvo inteiro some dentro de uma bola de fogo, com faixas de chama cruzando na diagonal. */
    public static void inferno(Pen p, Vec3 at, double wide, double high, double reach, int tone, double light, double t, double life, long seed) {
        double r = Math.max(wide, high) * .72, k = t / life, live = 1 - ease((k - .55) / .45), grow = out(t / 4) * (1 + .05 * Math.sin(t * .9));
        Vec3 floor = at.add(0, -high / 2, 0);
        if (t < 9) {
            p.ink(Ramp.WHITE, 1, t / 9).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), at, r * 2.2, seed);
            p.ink(hot(tone), 1, t / 9).seed(seed + 1);
            p.ring(floor.add(0, .1, 0), X, Z, reach * out(t / 7), .5 * (1 - t / 9) + .02, .3);
            // O estalo preto do anime, um desenho so antes de o fogo fechar.
            if (t < 3) for (int i = 0; i < 9; i++) {
                Vec3 d = polar(i * 2.39996 + seed, 1, -.5 + 1.5 * chance(seed, i)).normalize();
                black(p).seed(seed + i);
                spear(p, at.add(d.scale(r * 2.6)), at.add(d.scale(r * .7)), .16, t / 3);
            }
        }
        // A bola: a casca de linguas que envolve o corpo todo.
        for (int i = 0; i < 26; i++) {
            double y = 1 - 2 * (i + .5) / 26, w = i * 2.39996 + t * .07, flat = Math.sqrt(1 - y * y);
            Vec3 d = new Vec3(flat * Math.cos(w), y, flat * Math.sin(w));
            p.ink(i % 4 == 0 ? hot(tone) : i % 4 == 3 ? deep(tone) : main(tone), 1, .05 + ease((k - .45 - .2 * chance(seed, i)) / .35)).seed(seed + i);
            tongue(p, at.add(d.scale(r * grow)).add(0, .5 * k * chance(seed, i + 9), 0), r * (.50 + .22 * chance(seed, i + 30)) * (.5 + .5 * live), i, .2 * Math.sin(t * .4 + i));
        }
        // As faixas amarelas na diagonal, a marca deste golpe.
        Vec3 tilt = new Vec3(.55, .83, 0).normalize();
        for (int i = 0; i < 3; i++) {
            p.ink(i == 1 ? Ramp.WHITE : hot(tone), 1, ease((k - .4) / .4)).seed(seed + 70 + i);
            Vec3 o = at.add(tilt.scale((i - 1) * r * .55)), x = side(tilt), y = x.cross(tilt);
            arc(p, o, x, y, r * grow * (i == 1 ? 1.12 : .95), t * .55 + i * 2, 4.4, r * .22, ease((k - .4) / .4));
        }
        if (k < .5) {
            p.ink(main(tone), .7, k * 2).seed(seed);
            p.bubble(at, r * 1.1 * grow);
        }
        p.ink(hot(tone), .5 * live).seed(seed);
        p.board(Cell.GLOW, 0, at, r * 1.8, 0);
        embers(p, floor, r * 1.4, high * 2, 22, .035, tone, t, life, seed);
        p.ink(hot(tone));
        p.sparks(at, UP, 2.4, 26, reach, t, 16, .032, seed);
        p.ink(Ramp.SMOKE).place(light);
        p.smoke(at.add(0, high * .4, 0), r, 2.4, 9, .7, (k - .3) / .7, seed);
    }

    // ================================================================ ENTRADAS

    /** O giro do despertar: o sapato raspa o chao, solta fagulha, risca um anel de brasa e o anel sobe num tornado. */
    public static void friction(Pen p, Vec3 feet, double light, double t, double life, long seed) {
        double k = t / life, spin = -(t * .35 + t * t * .014), heat = ease((t - 12) / 16), rise = ease((t - 20) / (life - 24)), fade = ease(t - life + 1);
        // O risco no chao fica vermelho e depois amarelo.
        p.ink(heat < .35 ? Ramp.SOOT : heat < .8 ? Ramp.CRIMSON : Ramp.FIRE, .95).seed(seed);
        arc(p, feet.add(0, .07, 0), X, Z, 1.15, spin, Math.min(6.2, 1.2 + t * .18), .16, .05);
        if (heat > .3) {
            p.ink(Ramp.SPARK, heat).seed(seed + 1);
            arc(p, feet.add(0, .09, 0), X, Z, 1.18, spin, 2.2 + 2 * heat, .07, .05);
        }
        // As fagulhas saem do pe, para tras do giro.
        Vec3 foot = feet.add(polar(spin, 1.15, .08));
        for (int i = 0; i < 4; i++) {
            double a = (t + i * 1.5) % 6;
            p.ink(i % 2 == 0 ? Ramp.SPARK : Ramp.GOLD);
            p.sparks(feet.add(polar(spin + a * (.35 + .028 * t), 1.15, .08)), polar(spin + Math.PI / 2, 1, .7), .5, 7 + (int) (10 * k), 1.4 + 1.6 * k, a, 6, .024, seed + i + (long) ((t + i * 1.5) / 6) * 13);
        }
        p.ink(Ramp.DUSTY, 1 - .6 * heat).place(light);
        for (int i = 0; i < 3; i++) p.dust(feet, 1.5 + k, 6, .36, ((t + i * 5) % 15) / 15, seed + i + (long) ((t + i * 5) / 15) * 7);
        if (heat > 0) {
            p.ink(Ramp.FIRE).seed(seed);
            for (int i = 0; i < 7; i++) {
                p.ink(i % 2 == 0 ? Ramp.FIRE : Ramp.SPARK, heat, .1 + i * .11).seed(seed + i);
                tongue(p, foot.add(feet.subtract(foot).multiply(1, 0, 1).scale(.03 * i)).add(polar(spin + i * .22, .04 * i, .12 + .05 * i)), .30 * heat + .02, i, 0);
            }
            fence(p, feet, 1.2 + .5 * rise, 14, .55 + 1.0 * rise, 1, .1 + .3 * k + .6 * fade, spin * .25, seed + 30);
        }
        if (rise <= 0) return;
        double high = 5.4 * rise;
        for (int i = 0; i < 4; i++) {
            int n = 34;
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, w = spin * .8 - i * Math.TAU / 4 - u * 5, q = (.95 + .55 * u + 1.25 * u * u) * (1.1 - .1 * rise);
                ribs[j] = new Rib(feet.add(polar(w, q, high * u)), feet.add(polar(w - .14, q * 1.03, high * u + 1.05 * rise)), Math.min(1, u * 6 + .2) * rise, fade + .12 + .8 * u * u);
            }
            p.ink(i == 0 ? Ramp.SPARK : i == 3 ? Ramp.CRIMSON : Ramp.FIRE).seed(seed + i);
            p.wake(ribs);
        }
        for (int i = 0; i < 24; i++) {
            double u = (t * .05 + chance(seed, i)) % 1, w = spin * .8 - i * 2.4;
            p.ink(i % 4 == 0 ? Ramp.SPARK : i % 4 == 3 ? Ramp.CRIMSON : Ramp.FIRE, rise, Math.max(fade, ease((u - .4) / .6))).seed(seed + i);
            tongue(p, feet.add(polar(w, (.95 + .55 * u + 1.25 * u * u) * (.85 + .25 * chance(seed, i + 30)), high * u + .25)), (.30 + .36 * u) * rise, i, .3 * Math.sin(w));
        }
        embers(p, feet, 2.4, high + 1, 20, .03, 1, t % 14, 14, seed + (long) (t / 14));
    }

    /** O estouro do despertar: a parede de fogo abre, e sobra uma roda de chamas em volta dele. */
    public static void awaken(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        stompless(p, feet, r, 1, light, t, seed);
        p.ink(Ramp.FIRE, 1, ease((t / life - .3) / .7)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet.add(0, .01, 0), 3.2, seed);
        fence(p, feet, 1.5 + r * .5 * out(t / 16), 26, 2.0, 1, t / (life * .8), .02 * t, seed);
        fence(p, feet, 1.5, 12, 1.2, 1, t / life, -.02 * t, seed + 60);
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? Ramp.SPARK : Ramp.FIRE).seed(seed + i);
            if (t < 20) helix(p, feet, UP, 8, 1.4, 3.4, 1.6, i * 2.09 - t * .25, ease((t - 4) / 16) * .9, out(t / 6), .42, ease((t - 6) / 14));
        }
        if (t < 12) {
            p.ink(Ramp.WHITE, 1, ease(t / 12)).seed(seed);
            p.shaft(feet, feet.add(0, 15, 0), .6 * (1 - t / 12));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 12), feet.add(0, 1.1, 0), 2.8, .3);
            p.ink(Ramp.BLAST, .8, t / 12).seed(seed);
            p.bubble(feet.add(0, 1, 0), 5.5 * out(t / 9));
        }
        embers(p, feet, r * .7, 6, 40, .04, 1, t, life, seed);
        p.ink(Ramp.SPARK);
        p.sparks(feet.add(0, .5, 0), UP, 1.4, 34, r * .8, t, 18, .04, seed);
    }

    /** Entrada: o chute para cima abre um anel de ar. */
    public static void ready(Pen p, Vec3 feet, Vec3 way, double t, double life, long seed) {
        double k = t / life;
        Vec3 top = feet.add(0, 1.9, 0).add(Pen.flat(way).scale(.4));
        for (int i = 0; i < 3; i++) {
            double q = (t - i * 1.2) / 12;
            if (q <= 0 || q >= 1) continue;
            p.ink(i == 1 ? Ramp.AIR : Ramp.WHITE, 1, ease(q)).seed(seed + i);
            p.ring(top.add(0, .5 * i * out(q), 0), X, Z, .2 + (1.1 - .2 * i) * out(q), .16 * (1 - q) + .02, .4);
        }
        p.ink(Ramp.WHITE, .9, ease(k)).seed(seed);
        p.ring(feet.add(0, .08, 0), X, Z, .4 + 1.9 * out(k), .12 * (1 - k) + .02);
        p.ink(Ramp.DUSTY).place(FAINT);
        p.dust(feet, 1.4, 8, .34, k, seed);
        if (t < 8) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), top, .42, .3);
        }
    }

    private static final double FAINT = .8;

    public static void aim(Pen p, List<Vec3> path, Vec3 landing, int tone) {
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1).add(0, .12, 0), b = path.get(i).add(0, .12, 0);
            double near = Math.clamp((a.distanceTo(p.eye) - 1.4) / 1.6, 0, 1);
            if (near <= 0) continue;
            p.ink(tone == 0 ? Ramp.WHITE : main(tone), .85 * near).seed(i);
            p.streak(a.lerp(b, .15), a.lerp(b, .75), Math.min(.075, .02 + a.distanceTo(p.eye) * .003));
        }
        for (int i = 0; i < 3; i++) {
            p.ink(i == 1 ? Ramp.WHITE : main(tone), .9).seed(i);
            arc(p, landing.add(0, .06, 0), X, Z, 1.0 - .28 * i, p.now * (.14 + .05 * i) * (i % 2 == 0 ? 1 : -1), 4.4, .12, .05);
        }
        p.ink(tone == 0 ? Ramp.WHITE : main(tone));
        p.shaft(landing, landing.add(0, 1.5, 0), .05);
    }
}
