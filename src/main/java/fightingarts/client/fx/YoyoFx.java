package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * Os desenhos do vento. Regra de cada efeito: um miolo branco fino, uma camada na cor do estilo, uma no segundo tom, materia que reage
 * a luz do lugar (vapor ou poeira) e penas pequenas que voam. Tudo some com gone (dissolve), nunca some de uma vez.
 * t = ticks desde o comeco, life = duracao, k = t / life de 0 a 1, light = luz do lugar.
 */
public final class YoyoFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
    private static final Cell SIGN = Cell.SEAL_COMPASS, BIT = Cell.FEATHER;

    private YoyoFx() {}

    private static Ramp main(boolean awake) { return awake ? Ramp.GOLD : Ramp.FOAM; }

    private static Ramp soft(boolean awake) { return awake ? Ramp.FOAM : Ramp.AIR; }

    private static Ramp tone(int i, boolean awake) { return i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? main(awake) : soft(awake); }

    /** Penas espalhadas em volta de um eixo: saem rapido, freiam e descem balancando. */
    private static void plumes(Pen p, Vec3 o, Vec3 axis, int count, double far, double size, boolean awake, double t, double life, long seed) {
        if (t < 0) return;
        Vec3 n = axis.normalize(), x = side(n), y = n.cross(x);
        for (int i = 0; i < count; i++) {
            double age = t / (life * (.6 + .4 * chance(seed, i + 60)));
            if (age >= 1) continue;
            double w = i * 2.39996 + seed, q = .5 + .5 * chance(seed, i), sway = .18 * Math.sin(t * .35 + i * 2) * age;
            Vec3 at = o.add(turn(x, y, w).scale(far * q * out(age))).add(n.scale(far * .7 * q * out(age))).add(p.right.scale(sway)).add(0, -1.3 * age * age, 0);
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? main(awake) : soft(awake), 1, ease((age - .5) * 2)).seed(seed + i);
            p.board(BIT, i + (int) (t * .6), at, size * (.7 + .6 * q), w + Math.sin(t * .3 + i) * .9);
        }
    }

    private static void star(Pen p, Vec3 at, double size, double t, double life, Ramp ink, long seed) {
        if (t < 0 || t >= life) return;
        p.ink(Ramp.WHITE).seed(seed);
        p.board(Cell.BURST_1, frame(Cell.BURST_1, t / life), at, size, seed);
        p.ink(ink, .9).seed(seed + 1);
        p.board(Cell.BURST_0, frame(Cell.BURST_0, t / life), at, size * 1.35, seed + .7);
    }

    // ================================================================ O RASTRO

    /**
     * O corte que o yo-yo deixa no ar: sai do lugar por onde ele passou, entao acompanha qualquer caminho.
     * @param way os lugares, do mais antigo ao mais novo, com null onde ele nao estava, @param hand de onde sai a linha
     * @param deep quanto o rastro entra na direcao da mao, de 0 a 1
     */
    public static void trail(Pen p, Vec3[] way, Vec3 hand, double deep, double edge, boolean awake, boolean gale, double gone, long seed) {
        int n = way.length;
        Vec3[] q = way;
        for (int layer = 0; layer < (gale ? 4 : 3); layer++) {
            var ribs = new Rib[n];
            double in = layer == 0 ? deep : layer == 1 ? deep * .55 : layer == 2 ? .035 : -.10, out = layer == 3 ? .20 : layer == 0 ? .0 : edge * (layer == 1 ? .6 : 1);
            for (int i = 0; i < n; i++) {
                if (q[i] == null) continue;
                double s = (double) i / (n - 1), full = Math.pow(s, .8) * Math.min(1, (1 - s) * 9 + .35);
                Vec3 to = hand.subtract(q[i]);
                double far = to.length();
                Vec3 d = far < .05 ? Pen.UP : to.scale(1 / far);
                ribs[i] = new Rib(q[i].add(d.scale(far * in * full + .03)), q[i].subtract(d.scale(out * full + .02)), Math.min(1, s * 2.2), gone + .55 * (1 - s) * (layer == 0 ? 1.2 : 1));
            }
            p.ink(layer == 0 ? soft(awake) : layer == 1 ? main(awake) : layer == 2 ? Ramp.WHITE : Ramp.HOLY, layer == 0 ? .55 : layer == 3 ? .7 : 1).seed(seed + layer * 3);
            p.wake(ribs);
        }
    }

    /** O yo-yo girando parado: dois aneis, faiscas que escapam e o ar torcido em volta. */
    public static void hum(Pen p, Vec3 at, Vec3 axis, double spin, boolean awake, double grow, long seed) {
        Vec3 n = axis.normalize(), x = side(n), y = n.cross(x);
        double r = (.34 + .12 * spin) * grow;
        for (int i = 0; i < 3; i++) {
            double w = p.now * (.9 + .3 * i) + i * 2.1, a = r * (1 + .30 * i);
            p.ink(tone(i, awake), .9 - .2 * i, .12 * i).seed(seed + i);
            p.slash(at, turn(x, y, w), turn(x, y, w + Math.PI / 2), a, 0, Math.PI * 1.25, .30 - .06 * i, .33);
        }
        for (int i = 0; i < 4 + (int) (4 * spin); i++) {
            double k = (p.now * .11 + chance(seed, i)) % 1, w = i * 2.39996 + p.now * .5;
            p.ink(i % 2 == 0 ? Ramp.WHITE : main(awake), 1 - k);
            Vec3 d = turn(x, y, w), f = turn(x, y, w + Math.PI / 2);
            p.streak(at.add(d.scale(r * (.9 + .9 * k))), at.add(d.scale(r * (1 + 1.1 * k))).add(f.scale(.16)), .012);
        }
    }

    public static void spark(Pen p, Vec3 at, Vec3 away, boolean awake, double t, long seed) {
        star(p, at, .34, t, 5, main(awake), seed);
        p.ink(awake ? Ramp.SPARK : Ramp.FOAM);
        p.sparks(at, away.scale(-1), 1.5, 9, 1.3, t, 8, .016, seed);
    }

    /** Golpe do clique na Ventania: um crescente de vento passa do alcance do yo-yo. */
    public static void gust(Pen p, Vec3 o, Vec3 look, int n, double reach, boolean awake, double t, double life, long seed) {
        double k = t / life;
        if (k >= 1) return;
        Vec3 s = side(look), up = s.cross(look);
        double go = out(k), far = reach * (.55 + .62 * go), lean = n == 3 ? Math.PI / 2 : n == 2 ? -.28 : .28;
        Vec3 x = turn(s, up, lean);
        for (int layer = 0; layer < 3; layer++) {
            int m = 16;
            var ribs = new Rib[m + 1];
            double wide = (n == 3 ? 1.1 : 2.3) * (.6 + .5 * go);
            for (int i = 0; i <= m; i++) {
                double u = (double) i / m * 2 - 1, bow = 1 - u * u;
                Vec3 edge = o.add(look.scale(far - .9 * (1 - bow) - .2 * layer)).add(x.scale(u * wide));
                ribs[i] = new Rib(edge.subtract(look.scale((layer == 2 ? .10 : .55 + .2 * layer) * (.1 + bow))), edge, 1, ease((k - .35) / .65) + .2 * (1 - bow));
            }
            p.ink(layer == 2 ? Ramp.WHITE : layer == 0 ? main(awake) : soft(awake), layer == 1 ? .7 : 1).seed(seed + layer);
            p.wake(ribs);
        }
        plumes(p, o.add(look.scale(far * .8)), look, 4, 1.0, .09, awake, t - 2, 14, seed);
    }

    public static void back(Pen p, Vec3 from, Vec3 hand, boolean awake, double t, double life, long seed) {
        double k = t / life;
        if (k >= 1) return;
        p.ink(Ramp.WHITE, 1 - k, k * .6).seed(seed);
        p.streak(from.lerp(hand, in(k) * .8), from.lerp(hand, Math.min(1, .25 + k)), .05 * (1 - k) + .01);
        if (k > .7) star(p, hand, hand.distanceToSqr(p.eye) < 2.5 ? .05 : .22, t - life * .7, 4, main(awake), seed);
    }

    // ================================================================ TECLA 1

    /**
     * A helice. c = o meio, look = para onde ela aponta.
     * @param cone ate onde vai o tornado deitado, 0 = so o escudo
     */
    public static void helix(Pen p, Vec3 c, Vec3 look, double cone, boolean awake, boolean own, double light, double grow, double gone, long seed) {
        Vec3 s = side(look), up = s.cross(look);
        double r = 1.12 * grow, w = -p.now * 1.9;
        // Quatro pas de vento com tamanhos diferentes: da para ver que gira, sem virar um disco chapado.
        for (int i = 0; i < 4; i++) {
            double a = w + i * Math.PI / 2;
            p.ink(tone(i, awake), own ? .55 : .85, gone + .10).seed(seed + i);
            p.slash(c, turn(s, up, a), turn(s, up, a + Math.PI / 2), r * (1.04 - .07 * i), 0, 1.45, .42 - .05 * i, .30);
        }
        p.ink(Ramp.WHITE, own ? .6 : .9, gone).seed(seed + 9);
        p.ring(c, s, up, r * 1.06, .035);
        p.ink(main(awake), .6, gone + .15 + .1 * Math.sin(p.now * .7)).seed(seed + 10);
        p.ring(c, s, up, r * (1.22 + .05 * Math.sin(p.now * .9)), .09, -.25);
        for (int i = 0; i < 12; i++) {
            double k = (p.now * .13 + chance(seed, i)) % 1, a = i * 2.39996 - p.now * .35;
            p.ink(i % 2 == 0 ? Ramp.WHITE : soft(awake), (1 - k) * grow, gone);
            p.streak(c.add(turn(s, up, a).scale(r * (1 + .5 * k))).add(look.scale(.5 * k)), c.add(turn(s, up, a - .25).scale(r * (1.08 + .6 * k))).add(look.scale(.8 * k)), .016);
        }
        if (cone <= 0) return;
        // Tornado deitado: espirais que abrem para a frente, e o ar que volta por dentro.
        for (int i = 0; i < 5; i++) {
            int n = 34;
            var ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, a = w * .55 + i * Math.TAU / 5 - u * 7.5, wide = (.55 + 2.5 * Math.pow(u, 1.15)) * grow * (1 + .06 * Math.sin(u * 20 + p.now));
                Vec3 o = c.add(look.scale(.2 + cone * u * grow)), d = turn(s, up, a);
                ribs[j] = new Rib(o.add(d.scale(wide * .80)), o.add(d.scale(wide)).add(look.scale(.25)), Math.min(1, u * 5) * (own ? .35 + .5 * u : 1), gone + .55 * Math.pow(u, 2.2) + .10);
            }
            p.ink(tone(i, awake), i % 3 == 0 ? .9 : .7).seed(seed + 20 + i);
            p.wake(ribs);
        }
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .075 + i / 3.0) % 1;
            p.ink(soft(awake), .8 * Math.sin(Math.PI * k), gone + .2).seed(seed + 30 + i);
            p.ring(c.add(look.scale(cone * k)), s, up, (.6 + 2.5 * k) * grow, .30 * (1 - k) + .05, -.6);
        }
        p.ink(Ramp.STEAM).place(light);
        for (int i = 0; i < 5; i++) {
            double k = (p.now * .06 + i * .2) % 1;
            p.board(Sink.SMOKE, Cell.PUFF_1, frame(Cell.PUFF_1, k), c.add(look.scale(cone * k)).add(turn(s, up, i * 2.4 + p.now * .2).scale(1.1 + 1.3 * k)), (.35 + .5 * k) * (1 - .3 * gone), i);
        }
    }

    public static void deflect(Pen p, Vec3 at, Vec3 look, boolean awake, double t, double life, long seed) {
        star(p, at, .55, t, 6, main(awake), seed);
        double k = t / life;
        Vec3 s = side(look), up = s.cross(look);
        p.ink(Ramp.GUARD, 1, k).seed(seed);
        p.ring(at, s, up, .3 + 1.0 * out(k), .12 * (1 - k) + .01);
        p.ink(Ramp.SPARK);
        p.sparks(at, look, .9, 14, 2.4, t, 10, .022, seed);
    }

    /** Um tornado em pe. high = altura, r = raio na base e em cima. */
    public static void tornado(Pen p, Vec3 feet, double r, double high, boolean awake, double light, double grow, double gone, long seed) {
        if (gone >= 1) return;
        double w = -p.now * .62;
        for (int i = 0; i < 7; i++) {
            int n = 30;
            var ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, a = w * (1 + .15 * (i % 3)) + i * Math.TAU / 7 - u * 6.2, wide = r * (.28 + .85 * Math.pow(u, .9)) * grow * (1 + .10 * Math.sin(u * 9 + p.now * .5 + i));
                // O olho danca: cada altura fica um pouco para um lado.
                Vec3 o = feet.add(polar(p.now * .22 + u * 3.0, .30 * u, high * grow * u));
                ribs[j] = new Rib(o.add(polar(a, wide * .74, -.14)), o.add(polar(a, wide, .14)), Math.min(1, u * 6) * Math.min(1, (1 - u) * 5 + .15), gone + .30 * u + (i > 4 ? .2 : 0));
            }
            p.ink(tone(i, awake), i % 3 == 2 ? .7 : .95).seed(seed + i);
            p.wake(ribs);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 7; i++) {
            double k = (p.now * .05 + i / 7.0) % 1, a = i * 2.4 - p.now * .4;
            p.board(Sink.SMOKE, i % 2 == 0 ? Cell.DUST_0 : Cell.DUST_1, frame(Cell.DUST_0, k), feet.add(polar(a, r * (.5 + .5 * k), .25 + .9 * k)), (.5 + .35 * k) * grow * (1 - gone * .7), 0);
        }
        for (int i = 0; i < 9; i++) {
            double k = (p.now * .035 + chance(seed, i)) % 1, a = w * 1.3 + i * 2.39996 + k * 7;
            p.ink(i % 2 == 0 ? Ramp.WHITE : main(awake), Math.sin(Math.PI * k), gone).seed(seed + i);
            p.board(BIT, i + (int) (p.now * .5), feet.add(polar(a, r * (.5 + .8 * k) * grow, high * k)), .13, a);
        }
    }

    public static void release(Pen p, Vec3 o, Vec3 look, boolean awake, double t, double life, long seed) {
        Vec3 s = side(look), up = s.cross(look);
        for (int i = 0; i < 3; i++) {
            double k = (t - i * 1.5) / (life - 4);
            if (k <= 0 || k >= 1) continue;
            p.ink(tone(i, awake), 1, ease(k)).seed(seed + i);
            p.ring(o.add(look.scale(1.5 + 4.5 * out(k))), s, up, .8 + 1.7 * out(k), .35 * (1 - k) + .03, -.5);
        }
        plumes(p, o.add(look.scale(2)), look, 10, 2.8, .13, awake, t, 18, seed);
    }

    // ================================================================ TECLA 2

    /** O risco do yo-yo que corre no chao. track = por onde ele passou. */
    public static void track(Pen p, List<Vec3> track, boolean awake, double light, double gone, long seed) {
        int n = track.size();
        for (int i = 1; i < n; i++) {
            Vec3 a = track.get(i - 1), b = track.get(i), d = b.subtract(a).multiply(1, 0, 1);
            if (d.lengthSqr() < .01) continue;
            double age = (n - i) / 24.0, fade = gone + ease(age);
            if (fade >= 1) continue;
            Vec3 s = side(d.normalize());
            p.ink(awake ? Ramp.GOLD : Ramp.FOAM, .9 * (1 - fade), fade * .5).seed(seed + i);
            p.scratch(a.add(0, .035, 0), b.add(0, .035, 0), s.scale(.10 + .10 * age), true);
            // A terra se abre para os dois lados, como agua na proa de um barco.
            if (i % 2 == 0) for (int k = -1; k <= 1; k += 2) {
                p.ink(Ramp.DUSTY).place(light);
                double q = Math.min(1, age * 1.7);
                if (q < 1) p.board(Sink.SMOKE, Cell.DUST_0, frame(Cell.DUST_0, q), b.add(s.scale(k * (.15 + .75 * out(q)))).add(0, .22 + .2 * q, 0), .26 + .22 * q, 0);
            }
        }
    }

    /** Faiscas e vento em volta do yo-yo que corre. */
    public static void roll(Pen p, Vec3 at, Vec3 way, boolean awake, double light, long seed) {
        Vec3 s = side(way), up = Pen.UP, o = at.add(0, .24, 0);
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .2 + i / 3.0) % 1;
            p.ink(tone(i, awake), 1 - k, k * .6).seed(seed + i);
            p.slash(o.subtract(way.scale(.9 * k)), up, way.scale(-1), .45 + .5 * k, -1.2, 1.3, .4, .32);
        }
        for (int i = 0; i < 9; i++) {
            double k = (p.now * .19 + chance(seed, i)) % 1, a = (chance(seed, i + 30) - .5) * 1.6;
            Vec3 d = way.scale(-1).add(s.scale(a)).add(0, .5 + .7 * chance(seed, i + 9), 0).normalize();
            p.ink(awake ? Ramp.SPARK : i % 2 == 0 ? Ramp.WHITE : Ramp.FOAM, 1 - k);
            p.streak(at.add(d.scale(1.2 * k)).add(0, -.5 * k * k, 0), at.add(d.scale(1.2 * k + .22)).add(0, -.55 * k * k, 0), .02 * (1 - k) + .004);
        }
    }

    /** O puxao para o ceu: um funil fino, o corte que sobe e o chao que solta poeira. */
    public static void up(Pen p, Vec3 feet, Vec3 way, double r, boolean awake, double light, double t, double life, long seed) {
        double k = t / life, high = awake ? 7 : 5.4;
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, r * 1.1, 14, .5, t / 20, seed);
        for (int i = 0; i < 6; i++) {
            int n = 24;
            double head = out((t - i * .35) / 6), tail = ease((t - 3 - i * .3) / 12);
            if (head - tail < .03) continue;
            var ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = tail + (head - tail) * j / n, a = i * Math.TAU / 6 + u * 5.5 + seed, wide = r * (.34 + .55 * Math.sin(Math.PI * Math.min(1, u * .9 + .1)));
                Vec3 o = feet.add(0, high * u, 0);
                ribs[j] = new Rib(o.add(polar(a, wide * .72, -.2)), o.add(polar(a, wide, .2)), Math.sin(Math.PI * (double) j / n), ease((k - .25) / .75) + .1);
            }
            p.ink(tone(i, awake)).seed(seed + i);
            p.wake(ribs);
        }
        Vec3 f = flat(way), s = side(f);
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed + 9);
        p.slash(feet.add(0, 1.4, 0), f.scale(-1), Pen.UP, 2.5, -1.0, 2.5, .30, k * 1.1);
        p.ink(main(awake), 1, ease(k)).seed(seed + 11);
        p.slash(feet.add(s.scale(.3)).add(0, 1.2, 0), f.scale(-1), Pen.UP, 2.9, -.8, 2.7, .42, k);
        for (int i = 0; i < 3; i++) {
            double q = (t - i * 2) / 12;
            if (q <= 0 || q >= 1) continue;
            p.ink(tone(i + 1, awake), 1, ease(q)).seed(seed + 20 + i);
            p.ring(feet.add(0, .15 + high * .8 * out(q), 0), X, Z, r * (.5 + .5 * out(q)), .25 * (1 - q) + .02, .4);
        }
        plumes(p, feet.add(0, 1.5, 0), Pen.UP, awake ? 18 : 10, 2.6, .13, awake, t, 24, seed);
    }

    // ================================================================ TECLA 3

    /** O laco rodando em cima da cabeca. */
    public static void loop(Pen p, Vec3 o, double r, boolean awake, double t, long seed) {
        double w = t * 1.35;
        for (int i = 0; i < 3; i++) {
            p.ink(tone(i, awake), .9, .1 + .12 * i).seed(seed + i);
            p.slash(o.add(0, .03 * i, 0), turn(X, Z, w - i * .25), turn(X, Z, w - i * .25 + Math.PI / 2), r * (1 + .05 * i), -2.6, .1, .18 + .1 * i, .33);
        }
    }

    /** O funil de vento que junta todo mundo na linha: aneis que correm para a mao. */
    public static void funnel(Pen p, Vec3 from, Vec3 look, double far, double wide, double light, double grow, double gone, long seed) {
        Vec3 s = side(look), up = s.cross(look);
        for (int i = 0; i < 6; i++) {
            double k = 1 - (p.now * .055 + i / 6.0) % 1;
            p.ink(tone(i, true), .8 * Math.sin(Math.PI * k) * grow, gone + .15).seed(seed + i);
            p.ring(from.add(look.scale(far * k)), s, up, .4 + wide * k, .35 * k + .06, .9);
        }
        for (int i = 0; i < 4; i++) {
            int n = 32;
            var ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, a = p.now * .4 + i * Math.PI / 2 + u * 6, r = .3 + wide * u;
                Vec3 o = from.add(look.scale(far * u)), d = turn(s, up, a);
                ribs[j] = new Rib(o.add(d.scale(r * .86)), o.add(d.scale(r)), Math.min(1, u * 4) * (1 - u * .6), gone + .25 + .5 * u);
            }
            p.ink(tone(i, true), .75 * grow).seed(seed + 10 + i);
            p.wake(ribs);
        }
        for (int i = 0; i < 26; i++) {
            double k = 1 - (p.now * .07 + chance(seed, i)) % 1, a = i * 2.39996 + k * 2.5, r = .2 + wide * k * (.4 + .6 * chance(seed, i + 40));
            Vec3 o = from.add(look.scale(far * k)), d = turn(s, up, a);
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.FOAM, Math.sin(Math.PI * k) * grow, gone);
            p.streak(o.add(d.scale(r)), from.add(look.scale(far * Math.max(0, k - .06))).add(turn(s, up, a + .12).scale(r * .93)), .03);
        }
        p.ink(Ramp.STEAM).place(light);
        for (int i = 0; i < 6; i++) {
            double k = 1 - (p.now * .05 + i / 6.0) % 1;
            p.board(Sink.SMOKE, Cell.PUFF_2, frame(Cell.PUFF_2, 1 - k), from.add(look.scale(far * k)).add(turn(s, up, i * 2.4 + p.now * .15).scale(wide * k * .7)), .4 + .5 * k, i);
        }
    }

    /** A linha saiu: um fio de luz e aneis que ficam para tras. */
    public static void cast(Pen p, Vec3 from, Vec3 head, Vec3 look, boolean awake, double t, double life, long seed) {
        Vec3 s = side(look), up = s.cross(look);
        double far = from.distanceTo(head), k = t / life;
        p.ink(Ramp.WHITE, 1, ease((k - .4) / .6)).seed(seed);
        p.streak(head.subtract(look.scale(Math.min(far, 4))), head, .05);
        for (int i = 0; i < 4; i++) {
            double q = (t - i * 1.4) / 9;
            if (q <= 0 || q >= 1) continue;
            p.ink(tone(i, awake), 1, ease(q)).seed(seed + i);
            p.ring(from.add(look.scale(far * (.15 + .22 * i))), s, up, .15 + .5 * out(q), .08 * (1 - q) + .01);
        }
    }

    /** O no que aperta em volta de quem foi pego. */
    public static void wrap(Pen p, Vec3 feet, double wide, double tall, boolean awake, double t, double life, long seed) {
        Vec3 o = feet.add(0, tall * .5, 0);
        double tight = out(t / 5), end = ease((t - life + 6) / 6);
        if (t < 7) star(p, o, .5 + wide * .3, t, 6, main(awake), seed);
        for (int i = 0; i < 3; i++) {
            double r = wide * (1.7 - .85 * tight) + .1, w = p.now * .35 + i * 2.1;
            p.ink(tone(i, awake), .9, end + .08).seed(seed + i);
            p.slash(feet.add(0, tall * (.25 + .25 * i), 0), turn(X, Z, w), turn(X, Z, w + Math.PI / 2), r, 0, 4.4, .16, .32);
        }
    }

    /** Puxou ou jogou: riscos que seguem quem voa. */
    public static void haul(Pen p, Vec3 body, Vec3 way, double wide, boolean awake, double light, double t, double life, long seed) {
        double k = t / life;
        if (k >= 1) return;
        Vec3 d = way.lengthSqr() < 1e-4 ? Pen.UP : way.normalize(), s = side(d), up = s.cross(d);
        for (int i = 0; i < 9; i++) {
            Vec3 o = body.add(turn(s, up, i * 2.39996).scale(wide * (.5 + .7 * chance(seed, i))));
            p.ink(tone(i, awake), 1 - k, k * .5).seed(seed + i);
            p.streak(o.subtract(d.scale(1.2 + 2.2 * chance(seed, i + 20))), o, .035 * (1 - k) + .006);
        }
        for (int i = 0; i < 2; i++) {
            double q = (t - i * 2) / 9;
            if (q <= 0 || q >= 1) continue;
            p.ink(tone(i + 1, awake), 1, ease(q)).seed(seed + 30 + i);
            p.ring(body.subtract(d.scale(.8 * i)), s, up, wide * (.6 + 1.1 * out(q)), .2 * (1 - q) + .02, .5);
        }
        p.ink(Ramp.STEAM).place(light);
        p.smoke(body.subtract(d.scale(.8)), .5, .3, 4, .35, k, seed);
    }

    // ================================================================ TECLA 4

    public static void stick(Pen p, Vec3 at, Vec3 n, boolean awake, double light, double t, long seed) {
        if (t < 0) return;
        Vec3 x = side(n), y = n.cross(x);
        star(p, at.add(n.scale(.1)), .42, t, 6, main(awake), seed);
        p.ink(Ramp.DUSTY).place(light);
        p.smoke(at.add(n.scale(.15)), .5, .15, 5, .28, t / 14, seed);
        double k = t / 10;
        if (k >= 1) return;
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
        p.ring(at.add(n.scale(.05)), x, y, .2 + .7 * out(k), .10 * (1 - k) + .01);
        p.ink(Ramp.SPARK);
        p.sparks(at, n, 1.1, 10, 1.5, t, 9, .018, seed);
    }

    /** Onde a barra nao gruda: um X curto. */
    public static void dud(Pen p, Vec3 at, double t, long seed) {
        if (t < 0 || t > 10) return;
        p.ink(Ramp.SMOKE, 1, ease(t / 10)).seed(seed);
        p.board(Cell.CUT, 0, at, .32, .78);
        p.board(Cell.CUT, 0, at, .32, -.78);
    }

    /** A barra que a tecla 4 agarra: um anel de vento na ponta dela. */
    public static void wanted(Pen p, Vec3 tip, Vec3 way, boolean awake) {
        Vec3 x = side(way), y = way.cross(x);
        double beat = .5 + .5 * Math.sin(p.now * .4), size = Math.clamp(tip.distanceTo(p.eye) / 9, .7, 2.2);
        p.ink(main(awake), .95).seed(3);
        p.ring(tip, p.right, p.up, (.30 + .05 * beat) * size, .045 * size);
        p.ink(Ramp.WHITE, .9).seed(4);
        for (int i = 0; i < 3; i++) p.slash(tip, turn(p.right, p.up, p.now * .12 + i * Math.TAU / 3), turn(p.right, p.up, p.now * .12 + i * Math.TAU / 3 + Math.PI / 2), .44 * size, 0, .9, .14, .32);
        p.ink(soft(awake), .6).seed(5);
        p.ring(tip, x, y, .18 * size, .04);
    }

    public static void snap(Pen p, Vec3 tip, boolean awake, double t, long seed) {
        if (t < 0) return;
        star(p, tip, .36, t, 5, main(awake), seed);
        double k = t / 9;
        if (k < 1) for (int i = 0; i < 2; i++) {
            p.ink(tone(i, awake), 1, ease(k)).seed(seed + i);
            p.ring(tip, i == 0 ? p.right : X, i == 0 ? p.up : Z, .15 + .55 * out(k), .08 * (1 - k) + .01);
        }
    }

    /** Fitas de vento no corpo de quem balanca rapido. */
    public static void rush(Pen p, Vec3 body, Vec3 v, boolean awake, boolean own, long seed) {
        double speed = v.length(), strong = ease((speed - .35) / .7);
        if (strong <= 0) return;
        Vec3 d = v.scale(1 / speed), s = side(d), up = s.cross(d);
        for (int i = 0; i < 10; i++) {
            double k = (p.now * .17 + chance(seed, i)) % 1, r = (own ? 1.3 : .55) + .7 * chance(seed, i + 20);
            Vec3 o = body.add(turn(s, up, i * 2.39996).scale(r)).add(d.scale((own ? 5 : 1.4) * (1 - 2 * k)));
            p.ink(tone(i, awake), strong * Math.sin(Math.PI * k) * (own ? .7 : 1));
            p.streak(o.subtract(d.scale(.7 + speed)), o, .018);
        }
    }

    public static void flick(Pen p, Vec3 o, Vec3 look, boolean awake, double light, double t, double life, long seed) {
        double k = t / life;
        for (int i = 0; i < 3; i++) {
            double q = (t - i * 1.3) / 11;
            if (q <= 0 || q >= 1) continue;
            p.ink(tone(i, awake), 1, ease(q)).seed(seed + i);
            p.ring(o.add(0, -.5 - .25 * i, 0), X, Z, .3 + 1.25 * out(q), .22 * (1 - q) + .02, .35);
        }
        p.ink(Ramp.STEAM).place(light);
        p.smoke(o.add(0, -.8, 0), .8, .1, 6, .36, k, seed);
        plumes(p, o, Pen.UP, 7, 1.5, .11, awake, t, life, seed);
    }

    public static void kick(Pen p, Vec3 at, Vec3 way, boolean awake, double t, double life, long seed) {
        star(p, at, .8, t, 7, main(awake), seed);
        Vec3 s = side(way), up = s.cross(way);
        double k = t / life;
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
        p.ring(at.add(way.scale(.6 * k)), s, up, .3 + 1.3 * out(k), .22 * (1 - k) + .02, -.4);
        p.ink(Ramp.SPARK);
        p.sparks(at, way, 1.0, 14, 2.4, t, 10, .025, seed);
    }

    public static void launch(Pen p, Vec3 feet, boolean awake, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.5, 12, .42, t / 16, seed);
        double k = t / 13;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : soft(awake), 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .15 + (.8 + 1.1 * i) * out(k), 0), X, Z, (.85 - .2 * i) * (.4 + .6 * out(k)), .15 * (1 - k) + .02, .35);
        }
        plumes(p, feet.add(0, .5, 0), Pen.UP, 6, 1.2, .10, awake, t, 14, seed);
    }

    /** Chegada no chao. hard = o mergulho, com o yo-yo batendo junto. */
    public static void landing(Pen p, Vec3 feet, boolean hard, boolean awake, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, hard ? 2.8 : 1.5, hard ? 18 : 9, .42, t / 17, seed);
        if (!hard) return;
        quake(p, feet, 3.4, awake, t, life, seed);
        star(p, feet.add(0, .5, 0), 1.1, t, 7, main(awake), seed);
    }

    /** O chao racha, tres ondas de ar correm e as pedrinhas pulam. */
    private static void quake(Pen p, Vec3 feet, double r, boolean awake, double t, double life, long seed) {
        double k = t / life;
        p.ink(main(awake), 1, ease((k - .4) / .6)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet, r * .8, seed);
        p.ink(soft(awake), 1, k).seed(seed + 1);
        p.front(feet, r);
        for (int i = 0; i < 3; i++) {
            double age = (t - i * 1.6) / 14;
            if (age <= 0 || age >= 1) continue;
            p.ink(tone(i, awake), 1, ease(age)).seed(seed + i);
            p.ring(feet.add(0, .22 + .4 * i, 0), X, Z, r * out(age), .5 * (1 - age) + .03, .25);
        }
        p.ink(awake ? Ramp.SPARK : Ramp.FOAM);
        p.sparks(feet.add(0, .2, 0), Pen.UP, 1.35, 16, r * .8, t, 14, .03, seed);
        plumes(p, feet.add(0, .3, 0), Pen.UP, 12, r * .75, .13, awake, t, 20, seed);
    }

    public static void dive(Pen p, Vec3 tip, Vec3 fall, boolean awake, long seed) {
        Vec3 d = fall.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .16 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : soft(awake), 1, k * .8).seed(seed + i);
            p.ring(tip.subtract(d.scale(.2 + 2.6 * k)), x, y, .15 + .75 * k, .16 * (1 - k) + .02, -.5);
        }
        p.ink(main(awake), 1, .1).seed(seed);
        p.beam(tip.subtract(d.scale(4)), tip.add(d.scale(.3)), .22);
    }

    // ================================================================ TECLA 5

    /** A lua: sobe um fio de luz, o ceu abre um halo, ela cai com uma cauda e moi o chao. land = quando bate, burst = quando estoura. */
    public static void moon(Pen p, Vec3 hand, Vec3 spot, double r, double pull, double land, double burst, double light, double t, long seed) {
        if (t < 14) {
            p.ink(Ramp.GOLD, 1, ease((t - 5) / 9)).seed(seed);
            p.beam(hand, hand.add(0, 34 * out(t / 7), 0), .16);
            for (int i = 0; i < 4; i++) {
                double q = (t - 2 - i * 1.6) / 9;
                if (q <= 0 || q >= 1) continue;
                p.ink(tone(i, true), 1, ease(q)).seed(seed + i);
                p.ring(hand.add(0, 1 + 3.2 * i, 0), X, Z, .3 + 1.1 * out(q), .16 * (1 - q) + .02, .3);
            }
        }
        if (t > 6 && t < land + 8) {
            // O alvo no chao e o halo no alto avisam onde ela vai cair.
            double come = ease((t - 6) / 8), go = ease((t - land) / 8);
            p.ink(Ramp.GOLD, .9 * come, go).place(.97).shade(-.2).seed(seed);
            p.floor(SIGN, 0, spot, r * (.5 + .5 * come), t * .05);
            p.ink(Ramp.HOLY, come, go).seed(seed + 1);
            p.ring(spot.add(0, .08, 0), X, Z, r * (1.5 - .5 * come), .10);
            p.ink(Ramp.HOLY, .8 * come, go).seed(seed + 2);
            p.board(Cell.MOON, 0, spot.add(0, 30, 0), 5 * come, t * .02);
            p.shaft(spot, spot.add(0, 30, 0), .35 * come * (1 - go));
        }
        double fall = span(t, land - 12, land);
        if (fall > 0 && t < land + 4) {
            double y = 38 * (1 - in(fall)) + r * .7;
            for (int i = 0; i < 9; i++) {
                double a = i * 2.39996, q = .5 + .6 * chance(seed, i);
                Vec3 o = spot.add(polar(a, 2.0 * q, y));
                p.ink(tone(i, true), 1, ease((t - land) / 4)).seed(seed + i);
                p.streak(o.add(0, 5 + 9 * q * fall, 0), o, .12 * q);
            }
            p.ink(Ramp.HOLY, .7, ease((t - land) / 4)).seed(seed);
            p.board(Cell.GLOW, 0, spot.add(0, y + 1, 0), 5.2, 0);
        }
        double g = t - land;
        if (g < 0 || t > burst + 10) return;
        double end = ease((t - burst) / 8), hot = Math.min(1, g / (burst - land));
        quake(p, spot, r, true, g, 24, seed);
        p.ink(Ramp.GOLD, 1, end).seed(seed + 5);
        p.floor(Cell.CRACK_1, 0, spot, r * (1.0 + .25 * hot), .6);
        // A roda de vento puxa para o meio, e as faiscas saem para cima como numa pedra de amolar.
        for (int i = 0; i < 5; i++) {
            double k = 1 - (p.now * .05 + i / 5.0) % 1;
            p.ink(tone(i, true), .9 * Math.sin(Math.PI * k), end + .15).seed(seed + 40 + i);
            p.slash(spot.add(0, .25 + .15 * i, 0), turn(X, Z, -p.now * .3 + i), turn(X, Z, -p.now * .3 + i + Math.PI / 2), 1.5 + (pull - 1.5) * k, 0, 3.6, .22, .32);
        }
        for (int i = 0; i < 30; i++) {
            double k = (p.now * (.10 + .05 * hot) + chance(seed, i)) % 1, a = i * 2.39996 + Math.floor(p.now * .1);
            Vec3 d = polar(a, 1, 1.0 + 1.3 * chance(seed, i + 50)).normalize(), o = spot.add(polar(a, .9, .1));
            double far = (2.0 + 2.6 * hot) * k;
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.SPARK, 1 - k, end);
            p.streak(o.add(d.scale(far)).add(0, -1.5 * k * k, 0), o.add(d.scale(far + .5)).add(0, -1.5 * k * k - .05, 0), .05 * (1 - k) + .006);
        }
        for (int i = 0; i < 16; i++) {
            double k = 1 - (p.now * .06 + chance(seed, i + 90)) % 1, a = i * 2.39996 - k * 1.6;
            p.ink(i % 2 == 0 ? Ramp.FOAM : Ramp.WHITE, Math.sin(Math.PI * k), end);
            p.streak(spot.add(polar(a, pull * k, .3 + 1.5 * (1 - k))), spot.add(polar(a + .12, pull * Math.max(0, k - .08), .35 + 1.6 * (1 - k))), .05);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 8; i++) {
            double k = (p.now * .05 + i / 8.0) % 1;
            p.board(Sink.SMOKE, Cell.DUST_1, frame(Cell.DUST_1, k), spot.add(polar(i * 2.4, r * (.4 + .5 * k), .5 + .5 * k)), (.6 + .5 * k) * (1 - end), 0);
        }
    }

    /** O estouro do fim: uma parede de ar que corre, tudo voa para longe. up = para cima em vez de para fora. */
    public static void burst(Pen p, Vec3 feet, double r, boolean up, double light, double t, double life, long seed) {
        quake(p, feet, r, true, t, life, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, r, 24, .8, t / 24, seed);
        if (t < 13) {
            double k = t / 13;
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, k), feet.add(0, 1.3, 0), 3.4, .3);
            p.ink(Ramp.GOLD, .9, k).seed(seed + 1);
            p.bubble(feet.add(0, .8, 0), r * out(t / 9));
        }
        for (int i = 0; i < 14; i++) {
            double k = (t - .5 - 2 * chance(seed, i)) / 13, a = i * Math.TAU / 14 + seed;
            if (k <= 0 || k >= 1) continue;
            Vec3 d = polar(a, 1, 0), o = feet.add(d.scale(r * (up ? .5 : .3 + .8 * out(k))));
            p.ink(tone(i, true), 1, ease(k)).seed(seed + i);
            if (up) p.shaft(o, o.add(d.scale(.4)).add(0, 7 * out(k), 0), .16 * (1 - k));
            else p.slash(o.add(0, .6, 0), d, Pen.UP, 1.1 + .9 * chance(seed, i + 9), -.9, 1.5, .5, k);
        }
        if (up) for (int i = 0; i < 4; i++) {
            double k = (t - i * 1.5) / 16;
            if (k <= 0 || k >= 1) continue;
            p.ink(tone(i, true), 1, ease(k)).seed(seed + 60 + i);
            p.ring(feet.add(0, .4 + 6.5 * out(k), 0), X, Z, r * (.75 - .3 * k), .5 * (1 - k) + .03, .5);
        }
        plumes(p, feet.add(0, 1, 0), Pen.UP, 26, r * .9, .17, true, t, 30, seed + 5);
    }

    // ================================================================ TECLA 6

    /** O olho do furacao, em volta de quem gira. r = raio, k = quanto ja cresceu, gone = quanto ja se foi. */
    public static void storm(Pen p, Vec3 feet, double r, double grow, double rise, double gone, boolean own, double light, long seed) {
        double w = -p.now * .5;
        int walls = own ? 5 : 8;
        for (int i = 0; i < walls; i++) {
            int n = 36;
            var ribs = new Rib[n + 1];
            double base = .15 + 3.6 * i / walls + .3 * Math.sin(p.now * .2 + i * 1.7), big = r * (.62 + .45 * i / walls) * grow;
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, a = w * (1.5 - .09 * i) + i * 1.9 - u * 4.2, tall = .30 + .30 * Math.sin(Math.PI * u);
                Vec3 o = feet.add(0, base + .9 * u * rise, 0);
                ribs[j] = new Rib(o.add(polar(a, big * .97, -tall)), o.add(polar(a, big * 1.03, tall)), Math.sin(Math.PI * Math.min(1, u * 1.05)) * (own ? .7 : 1), gone + .20 + .35 * Math.abs(u - .6));
            }
            p.ink(tone(i, true), i % 3 == 2 ? .75 : .95).seed(seed + i);
            p.wake(ribs);
        }
        p.ink(Ramp.GOLD, .8 * grow, gone).place(.97).shade(-.2).seed(seed);
        p.floor(SIGN, 0, feet, r * .8 * grow, -p.now * .12);
        for (int i = 0; i < 22; i++) {
            double k = 1 - (p.now * .06 + chance(seed, i)) % 1, a = i * 2.39996 + k * 3 + w * .4;
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.FOAM, Math.sin(Math.PI * k) * grow, gone);
            p.streak(feet.add(polar(a, (r + 2) * k + .8, .2 + 2.6 * (1 - k))), feet.add(polar(a + .16, (r + 2) * Math.max(0, k - .07) + .8, .3 + 2.7 * (1 - k))), .045);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 9; i++) {
            double k = (p.now * .05 + i / 9.0) % 1;
            p.board(Sink.SMOKE, i % 2 == 0 ? Cell.DUST_0 : Cell.DUST_1, frame(Cell.DUST_0, k), feet.add(polar(i * 2.4 + w, r * (.7 + .3 * k) * grow, .35 + 1.1 * k)), (.5 + .5 * k) * grow * (1 - gone), 0);
        }
    }

    /** Cada corte do furacao: um arco inclinado que sobe mais alto que o anterior. */
    public static void sweep(Pen p, Vec3 feet, double r, int n, double t, double life, long seed) {
        double k = t / life, tilt = n % 2 == 0 ? .38 : -.38, w = n * 2.1;
        Vec3 x = polar(w, 1, 0), z = polar(w + Math.PI / 2, 1, 0), lift = new Vec3(0, tilt, 0);
        Vec3 o = feet.add(0, .6 + .45 * n + .6 * out(k), 0);
        for (int i = 0; i < 3; i++) {
            p.ink(tone(i, true)).seed(seed + i * 3);
            p.slash(o, x.add(lift).normalize(), z, r * (.98 - .09 * i), -.4, 4.6, i == 0 ? .07 : .22 + .10 * i, k * (1 + .06 * i));
        }
        p.ink(Ramp.SPARK);
        p.sparks(o.add(x.scale(r * .8)), Pen.UP, .9, 10, 2.2, t, 12, .03, seed);
        plumes(p, o, Pen.UP, 5, r * .8, .13, true, t, 20, seed);
    }

    // ================================================================ TECLA 7

    /** O assobio: a linha vira luz, um selo abre no ceu e as primeiras penas caem. */
    public static void call(Pen p, Vec3 feet, Vec3 hand, double t, double life, long seed) {
        double k = t / life;
        for (int i = 0; i < 3; i++) {
            double q = (t - i * 2.5) / 10;
            if (q <= 0 || q >= 1) continue;
            p.ink(tone(i, true), 1, ease(q)).seed(seed + i);
            p.ring(feet.add(0, 1.6, 0), p.right, p.up, .2 + 1.5 * out(q), .10 * (1 - q) + .01);
        }
        if (t > 3) {
            p.ink(Ramp.GOLD, 1, ease((t - 12) / 10)).seed(seed);
            p.beam(hand, hand.add(0, 30 * out((t - 3) / 8), 0), .13);
        }
        double open = out((t - 8) / 9), fade = ease((k - .75) / .25);
        if (open > 0) {
            Vec3 sky = feet.add(0, 17, 0);
            p.ink(Ramp.GOLD, .95, fade).seed(seed + 5);
            p.plane(Sink.LIGHT, SIGN, 0, sky, turn(X, Z, t * .05).scale(7 * open), turn(X, Z, t * .05 + Math.PI / 2).scale(7 * open));
            p.ink(Ramp.HOLY, 1, fade).seed(seed + 6);
            p.ring(sky, X, Z, 7.4 * open, .35, .3);
            p.ring(sky.add(0, .4, 0), X, Z, 4.2 * open, .18, .3);
        }
        for (int i = 0; i < 16; i++) {
            double q = (t - 9 - i * .5) / 20;
            if (q <= 0 || q >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.GOLD, Math.sin(Math.PI * q)).seed(seed + i);
            p.board(BIT, i, feet.add(polar(i * 2.39996, 1 + 2.6 * chance(seed, i), 11 * (1 - q) + .3)).add(.5 * Math.sin(t * .2 + i), 0, 0), .20, Math.sin(t * .2 + i));
        }
    }

    public static void mount(Pen p, Vec3 feet, boolean own, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 4, 22, .8, t / 20, seed);
        for (int i = 0; i < 4; i++) {
            double k = (t - i * 1.5) / 14;
            if (k <= 0 || k >= 1) continue;
            p.ink(tone(i, true), own ? .6 : 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .2 + .3 * i, 0), X, Z, .8 + 4.5 * out(k), .6 * (1 - k) + .03, .25);
        }
        plumes(p, feet.add(0, 1, 0), Pen.UP, 18, 3.2, .20, true, t, 28, seed);
    }

    /** As pontas das asas riscam o ar. tips = {direita, esquerda}, agora e um pouco antes. */
    public static void wings(Pen p, Vec3 body, Vec3 way, double beat, double bank, long seed) {
        Vec3 d = way.lengthSqr() < 1e-4 ? Z : way.normalize(), s = side(d);
        for (int k = -1; k <= 1; k += 2) {
            int n = 14;
            for (int layer = 0; layer < 2; layer++) {
                var ribs = new Rib[n + 1];
                for (int i = 0; i <= n; i++) {
                    double u = (double) i / n, b = beat - (1 - u) * 3.2, high = .9 * Math.sin(b) + k * bank * 1.2;
                    Vec3 o = body.subtract(d.scale((1 - u) * 5.5)).add(s.scale(k * (2.25 + .1 * Math.cos(b)))).add(0, .5 + high, 0);
                    ribs[i] = new Rib(o.subtract(s.scale(k * (layer == 0 ? .5 : .07) * u)), o, u, .55 * (1 - u) + .1);
                }
                p.ink(layer == 0 ? Ramp.FOAM : Ramp.WHITE, layer == 0 ? .7 : 1).seed(seed + k + layer * 5);
                p.wake(ribs);
            }
        }
        for (int i = 0; i < 6; i++) {
            double k = (p.now * .04 + i / 6.0) % 1;
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.GOLD, Math.sin(Math.PI * k)).seed(seed + i);
            p.board(BIT, i, body.subtract(d.scale(1 + 5 * k)).add(s.scale((i % 2 == 0 ? 1 : -1) * (.6 + i * .25))).add(0, -1.2 * k, 0), .13, Math.sin(p.now * .2 + i));
        }
    }

    /** Uma pena que vira dardo, com a batida no fim. */
    public static void feather(Pen p, Vec3 from, Vec3 to, int n, double flight, boolean hits, double light, double t, double life, long seed) {
        Vec3 mid = from.lerp(to, .35).add(polar(n * 1.7 + seed, 1.6, .9));
        double u = t / flight;
        if (u < 1) {
            Vec3 at = bend(from, mid, to, u), was = bend(from, mid, to, Math.max(0, u - .22)), d = at.subtract(was);
            p.ink(Ramp.GOLD).seed(seed);
            p.streak(was, at, .11);
            p.ink(Ramp.WHITE).seed(seed + 1);
            p.streak(at.subtract(d.scale(.6)), at.add(d.normalize().scale(.35)), .05);
            p.board(BIT, n, at, .30, Math.atan2(d.dot(p.up), d.dot(p.right)) - Math.PI / 2);
            return;
        }
        double a = t - flight;
        star(p, to, hits ? .6 : .32, a, 6, Ramp.GOLD, seed);
        p.ink(Ramp.SPARK);
        p.sparks(to, Pen.UP, 1.3, hits ? 10 : 5, 1.5, a, 9, .02, seed);
        plumes(p, to, Pen.UP, 3, .8, .12, true, a, 14, seed);
    }

    private static Vec3 bend(Vec3 a, Vec3 b, Vec3 c, double u) { return a.lerp(b, u).lerp(b.lerp(c, u), u); }

    /** O mergulho: uma ponta de ar na frente das garras e a cauda de um cometa. */
    public static void plunge(Pen p, Vec3 o, Vec3 way, boolean own, double t, long seed) {
        Vec3 d = way.normalize(), s = side(d), up = s.cross(d), head = o.add(d.scale(2.6));
        double grow = ease(t / 4), soft = own ? .45 : 1;
        for (int i = 0; i < 4; i++) {
            double k = (p.now * .14 + i / 4.0) % 1;
            p.ink(tone(i, true), soft * (1 - k * .5), k * .9).seed(seed + i);
            p.ring(head.subtract(d.scale(4.5 * k)), s, up, (.3 + 2.6 * k) * grow, .5 * (1 - k) + .05, -.8);
        }
        for (int i = 0; i < 18; i++) {
            double k = (p.now * .16 + chance(seed, i)) % 1, r = .8 + 1.8 * chance(seed, i + 30);
            Vec3 at = head.add(turn(s, up, i * 2.39996).scale(r * (.3 + .8 * k))).subtract(d.scale(9 * k));
            p.ink(tone(i, true), grow * soft * Math.sin(Math.PI * k));
            p.streak(at.subtract(d.scale(2.6)), at, .05);
        }
        if (own) return;
        p.ink(Ramp.GOLD, .9 * grow, .15).seed(seed);
        p.beam(o.subtract(d.scale(10)), head, .7);
    }

    /** O pouso das garras: tres rasgos no chao, a onda, a coluna de penas. E o golpe mais forte do estilo. */
    public static void crash(Pen p, Vec3 feet, double yaw, double r, double light, double t, double life, long seed) {
        burst(p, feet, r, false, light, t, life - 8, seed);
        Vec3 f = new Vec3(-Math.sin(Math.toRadians(yaw)), 0, Math.cos(Math.toRadians(yaw))), s = side(f);
        double k = t / life;
        for (int i = -1; i <= 1; i++) {
            Vec3 a = feet.add(s.scale(i * 1.5)).add(f.scale(-2.6)).add(0, .10, 0), b = feet.add(s.scale(i * 2.1)).add(f.scale(4.6 - Math.abs(i) * .8)).add(0, .10, 0);
            p.ink(Ramp.GOLD, 1, ease((k - .45) / .55)).seed(seed + i);
            p.rift(a, a.lerp(b, out(t / 3)), s, .55 * (1 - .3 * k), .35);
        }
        for (int i = 0; i < 2; i++) {
            double q = (t - i * 3) / 20;
            if (q <= 0 || q >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : Ramp.FOAM, .9, ease(q)).seed(seed + 9 + i);
            p.wall(feet, r * 1.25 * out(q));
        }
        p.ink(Ramp.HOLY, 1, ease(t / 16)).seed(seed);
        if (t < 16) p.shaft(feet, feet.add(0, 22, 0), 1.1 * (1 - t / 16));
        for (int i = 0; i < 30; i++) {
            double q = t / (life * (.7 + .3 * chance(seed, i)));
            if (q >= 1) continue;
            double a = i * 2.39996 + q * 4, far = r * (.25 + .6 * chance(seed, i + 30)) * (1 - .3 * q);
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? Ramp.GOLD : Ramp.FOAM, 1, ease((q - .6) / .4)).seed(seed + i);
            p.board(BIT, i + (int) (t * .4), feet.add(polar(a, far, 5.5 * out(q * 1.4) - 3.5 * q * q)), .24, a);
        }
    }

    // ================================================================ AS CENAS

    public static void swap(Pen p, Vec3 hand, boolean awake, double t, long seed) {
        if (t < 8) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), hand, .28, t * .1);
        }
        double k = t / 10;
        if (k >= 1) return;
        p.ink(main(awake), 1, ease(k)).seed(seed);
        p.slash(hand, p.right, p.up, .45, t * .3, t * .3 + 4.5, .22, k);
    }

    /** O Giro passou para a Ventania: o ar sobe em volta dele. */
    public static void gale(Pen p, Vec3 feet, boolean awake, boolean own, double t, double life, long seed) {
        for (int i = 0; i < 4; i++) {
            double k = (t - i * 1.6) / 13;
            if (k <= 0 || k >= 1) continue;
            p.ink(i % 2 == 0 ? main(awake) : soft(awake), own ? .5 : .85, .22 + .78 * ease(k)).seed(seed + i);
            p.ring(feet.add(0, .1 + 2.1 * out(k), 0), X, Z, .95 - .25 * k, .11 * (1 - k) + .015, .35);
        }
        plumes(p, feet.add(0, .6, 0), Pen.UP, 9, 1.3, .12, awake, t, life, seed);
    }

    public static void ready(Pen p, Vec3 feet, Vec3 hand, double t, double life, long seed) {
        double k = t / life;
        if (t < 8) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), hand, .46, .3);
        }
        for (int i = 0; i < 2; i++) {
            p.ink(tone(i + 1, false), 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .08 + .12 * i, 0), X, Z, .4 + (1.7 + .5 * i) * out(k), .12 * (1 - k) + .02, .2);
        }
        plumes(p, hand, Pen.UP, 8, 1.1, .11, false, t, 16, seed);
    }

    /** O casulo: a linha da voltas nele e o vento entra junto. */
    public static void cocoon(Pen p, Vec3 feet, double t, double life, long seed) {
        // Os dois ultimos ticks passam por baixo do estouro: sem eles sobra um quadro vazio entre os dois.
        double k = Math.min(1, t / (life - 2));
        p.ink(Ramp.GOLD, .9 * Math.min(1, t / 8)).place(.97).shade(-.2).seed(seed);
        p.floor(SIGN, 0, feet, 1.2 + 1.6 * out(k), -t * .06);
        for (int i = 0; i < 9; i++) {
            double there = ease((k * 10.5 - i) / 1.5);
            if (there <= 0) continue;
            double y = .15 + 2.05 * (i * .37 % 1), w = t * (.18 + .30 * k) + i * 1.3, r = (.95 + .30 * Math.sin(Math.PI * y / 2.2)) * (1.25 - .35 * k);
            p.ink(tone(i, true), there, .12).seed(seed + i);
            p.slash(feet.add(0, y, 0), turn(X, Z, w).add(0, .16 * (i % 2 == 0 ? 1 : -1), 0).normalize(), turn(X, Z, w + Math.PI / 2), r, 0, 5.2 * there, .09 + .07 * k, .33);
        }
        for (int i = 0; i < 26; i++) {
            double q = (t * (.04 + .05 * k) + chance(seed, i)) % 1, w = i * 2.39996 + q * 2.2;
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? Ramp.GOLD : Ramp.FOAM, Math.sin(Math.PI * q) * Math.min(1, t / 6));
            p.streak(feet.add(polar(w, 5 * (1 - q) + .7, .2 + 1.8 * q)), feet.add(polar(w + .14, 5 * Math.max(0, .92 - q) + .7, .3 + 1.9 * q)), .04);
        }
        // So um brilho no peito, que cresce no fim: grande demais ele vira um bloco branco atras do corpo.
        p.ink(Ramp.HOLY, .12 + .55 * in(in(k))).seed(seed);
        p.board(Cell.GLOW, 0, feet.add(0, 1.1, 0), .5 + .9 * in(in(k)), 0);
    }

    /** O Sopro do Grifo: o casulo arrebenta e duas asas de vento se abrem nas costas dele. */
    public static void awaken(Pen p, Vec3 feet, Vec3 ahead, double light, double t, double life, long seed) {
        burst(p, feet, 6, false, light, t, 36, seed);
        Vec3 f = flat(ahead), s = side(f), back = feet.add(0, 1.45, 0).subtract(f.scale(.35));
        double open = out(t / 7), gone = ease((t - 20) / (life - 20));
        wing(p, back, s, f, 1, open, gone, 3.6, t, seed);
        wing(p, back, s, f, -1, open, gone, 3.6, t, seed + 50);
        p.ink(Ramp.HOLY, 1, ease(t / 9)).seed(seed);
        if (t < 9) p.shaft(feet, feet.add(0, 24, 0), .9 * (1 - t / 9));
    }

    /** Uma asa feita de sopro: sete penas longas, abertas em leque, cada uma atrasada da anterior. */
    private static void wing(Pen p, Vec3 root, Vec3 s, Vec3 f, int k, double open, double gone, double size, double t, long seed) {
        for (int i = 0; i < 7; i++) {
            double own = Math.clamp(open * 1.5 - i * .07, 0, 1), a = (1.15 - i * .27) * own + .2 - .9 * (1 - own) + .05 * Math.sin(t * .25 - i * .5), far = size * (1 - .085 * i) * own;
            Vec3 d = s.scale(k * Math.cos(a)).add(0, Math.sin(a), 0).subtract(f.scale(.30)).normalize(), low = s.scale(k * Math.sin(a)).add(0, -Math.cos(a), 0);
            int n = 12;
            var ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, wide = .40 * size / 3.6 * Math.pow(Math.sin(Math.PI * Math.min(1, u * .86 + .12)), .7);
                Vec3 o = root.add(d.scale(far * u)).add(low.scale(.35 * u * u * far * .3));
                ribs[j] = new Rib(o.add(low.scale(wide)), o.subtract(low.scale(wide * .25)), 1, gone + .45 * u * u + .05);
            }
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? Ramp.GOLD : Ramp.FOAM, .92).seed(seed + i);
            p.wake(ribs);
        }
    }

    /** Fica ligada enquanto desperto: duas asas pequenas de vento nas costas e penas que sobem. Discreta, para nao tapar o jogador. */
    public static void aura(Pen p, Vec3 feet, Vec3 ahead, double spread, double light, long seed) {
        Vec3 f = flat(ahead), s = side(f), back = feet.add(0, 1.32, 0).subtract(f.scale(.24));
        double beat = Math.sin(p.now * .11), open = .66 + .12 * beat + .22 * spread;
        wing(p, back, s, f, 1, open, .30, .95, p.now, seed);
        wing(p, back, s, f, -1, open, .30, .95, p.now, seed + 50);
        for (int i = 0; i < 4; i++) {
            double k = (p.now * .017 + i * .25) % 1;
            p.ink(i % 2 == 0 ? Ramp.GOLD : Ramp.WHITE, Math.sin(Math.PI * k)).seed(seed + i);
            p.board(BIT, i, feet.add(polar(i * 1.9 + p.now * .02, .62, .2 + 1.6 * k)), .065, Math.sin(k * 6));
        }
        p.ink(Ramp.STEAM, .4).place(light).seed(seed);
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .02 + i / 3.0) % 1;
            p.board(Sink.SMOKE, Cell.DUST_0, frame(Cell.DUST_0, k), feet.add(polar(i * 2.4, .4 + .35 * k, .14)), .2 + .12 * k, 0);
        }
    }

    public static void aim(Pen p, List<Vec3> path, Vec3 landing) {
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1).add(0, .12, 0), b = path.get(i).add(0, .12, 0);
            double near = Math.clamp((a.distanceTo(p.eye) - 1.4) / 1.6, 0, 1);
            if (near <= 0) continue;
            p.ink(main(false), .85 * near).seed(i);
            p.streak(a.lerp(b, .15), a.lerp(b, .75), Math.min(.075, .02 + a.distanceTo(p.eye) * .003));
        }
        p.ink(main(false)).place(.97).shade(-.2).seed(3);
        p.floor(SIGN, 0, landing, 1.05 + .06 * Math.sin(p.now * .3), p.now * .05);
        p.ink(main(false));
        p.shaft(landing, landing.add(0, 1.5, 0), .05);
    }
}
