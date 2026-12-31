package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * Os desenhos do Saque Rubro. A linguagem: o corte passa rapido demais para ser visto e o que fica no ar e um rasgo preto com a
 * borda em brasa, em forma de lente. Ele espera. Quando a espada fecha na bainha, o rasgo se abre de vez e some.
 * t = ticks desde o comeco, life = duracao, k = t / life, light = luz do lugar.
 */
public final class SaqueFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private SaqueFx() {}

    // ================================================================ pecas

    /**
     * Um rasgo do ar: nasce como um fio branco, abre numa lente e fecha no clique.
     * @param click tick em que ele fecha
     */
    private static void wound(Pen p, Vec3 a, Vec3 b, Vec3 across, double half, double teeth, double t, double click, long seed) {
        if (t < 0 || t > click + 5) return;
        double run = out(t / 1.6), open = out((t - .8) / 3.2), shut = ease((t - click) / 3.4);
        // No clique ele se abre mais um pouco antes de sumir.
        double burst = 1 + .8 * Math.sin(Math.PI * span(t, click - 1, click + 3.4)), wide = half * (.10 + .90 * open) * burst * (1 - .92 * shut) + .012;
        Vec3 end = a.lerp(b, run), start = a.lerp(b, .5 * shut), tip = end.lerp(a, .5 * shut);
        double shiver = .02 * Math.sin(t * 2.7 + seed);
        p.ink(Ramp.CRIMSON, 1, shut * .7).seed(seed);
        if (across == null) p.rift(start, tip, wide + shiver * half, teeth);
        else p.rift(start, tip, across, wide + shiver * half, teeth);
        if (t < 3.2) {
            p.ink(Ramp.WHITE, 1, ease((t - 1) / 2.2)).seed(seed + 1);
            p.beam(a, end, .05 + .05 * half);
        }
        if (t > click - .5) {
            double q = span(t, click - .5, click + 4.5);
            p.ink(Ramp.WHITE, 1 - q).seed(seed + 2);
            p.beam(start, tip, .045 * (1 - q) + .01);
        }
    }

    private static void wound(Pen p, Vec3 a, Vec3 b, double half, double teeth, double t, double click, long seed) { wound(p, a, b, null, half, teeth, t, click, seed); }

    /** Lascas pretas e vermelhas que voam retas e param no ar. */
    private static void shards(Pen p, Vec3 o, Vec3 axis, int count, double far, double size, double t, double life, long seed) {
        if (t < 0 || t >= life) return;
        Vec3 n = axis.lengthSqr() < 1e-6 ? UP : axis.normalize(), x = side(n), y = n.cross(x);
        for (int i = 0; i < count; i++) {
            double age = t / (life * (.6 + .4 * chance(seed, i + 60)));
            if (age >= 1) continue;
            double w = i * 2.39996 + seed, q = .4 + .6 * chance(seed, i), reach = far * q * out(age * 1.3);
            Vec3 d = turn(x, y, w).add(n.scale(.35 + .5 * chance(seed, i + 20))).normalize(), at = o.add(d.scale(reach)).add(0, -.5 * age * age, 0);
            p.ink(i % 3 == 0 ? Ramp.VOID : i % 3 == 1 ? Ramp.CRIMSON : Ramp.WHITE, 1, ease((age - .5) * 2)).seed(seed + i);
            if (i % 2 == 0) p.streak(at.subtract(d.scale(size * 3.2 * (1 - age) + .02)), at, size * .28);
            else p.board(Cell.SHARD, i, at, size * (.7 + .6 * q), w + t * .12);
        }
    }

    /** Fumaca preta que sobra de um lugar vazio. */
    private static void soot(Pen p, Vec3 at, double r, double climb, int count, double size, double k, double light, long seed) {
        if (k < 0 || k >= 1) return;
        p.ink(Ramp.SOOT, .85).place(light * .8);
        p.smoke(at, r, climb, count, size, k, seed);
    }

    // ================================================================ golpes

    /**
     * Os cortes de mao: 1 cai da esquerda para a direita, 2 sobe na diagonal, 3 desce reto, 4 atravessa o 3, 5 e o da frente na skill 2 e
     * 6 e o de tras. O lado e o mesmo do clipe e da area do golpe.
     */
    public static void swing(Pen p, Vec3 o, Vec3 look, int n, boolean awake, boolean own, double t, double life, long seed) {
        Vec3 flat = new Vec3(look.x, look.y * .6, look.z).normalize(), across = side(flat), high = across.cross(flat);
        // Na altura dos olhos o corte viraria uma linha. Em primeira pessoa ele nasce baixo e sobe.
        Vec3 ahead = own ? flat.scale(Math.cos(.24)).add(high.scale(Math.sin(.24))) : flat;
        if (own) high = across.cross(ahead);
        double lean = switch (n) { case 2 -> -.70; case 3 -> 1.42; case 4 -> .10; case 6 -> -.25; default -> .42; };
        double k = t / life, r = (n >= 5 ? 3.1 : n >= 3 ? 2.8 : 2.5) * (awake ? 1.08 : 1);
        Vec3 x = across.scale(-Math.cos(lean)).add(high.scale(Math.sin(lean)));
        p.ink(Ramp.VOID, .96).seed(seed + 9);
        p.slash(o, x, ahead, r * .97, -.30, Math.PI + .15, own ? .42 : .40, k * .92);
        p.ink(Ramp.CRIMSON).seed(seed);
        p.slash(o, x, ahead, r, -.25, Math.PI + .1, own ? .26 : .22, k);
        p.ink(Ramp.WHITE).seed(seed + 5);
        p.slash(o, x, ahead, r * 1.02, -.15, Math.PI, .05, k * 1.14);
        // Por onde a ponta passou fica um rasgo fino, na frente.
        Vec3 middle = o.add(ahead.scale(r * .80)), s = x.scale(r * .98);
        wound(p, middle.add(s), middle.subtract(s), ahead, awake ? .17 : .12, 0, t - .4, life - 4, seed + 11);
        shards(p, o.add(ahead.scale(r * .75)), x.scale(-1), awake ? 9 : 5, 1.1, .08, t - 1.2, 9, seed);
    }

    /** Antes de cada skill: o corpo se encolhe, a mao aperta o cabo e o chao perde o ar. */
    public static void coil(Pen p, Vec3 feet, Vec3 hip, double light, double t, double life, long seed) {
        double k = t / life, pull = out(k * 1.4);
        p.ink(Ramp.CRIMSON, 1 - ease((k - .5) * 2)).seed(seed);
        p.ring(feet.add(0, .06, 0), X, Z, 1.5 - 1.15 * pull, .05 + .07 * (1 - k));
        for (int i = 0; i < 9; i++) {
            double w = i * 2.39996 + seed, q = span(k + .25 * chance(seed, i), .05, .85);
            Vec3 way = polar(w, 1.7, .1 + chance(seed, i + 9) * .8), from = feet.add(way), at = from.lerp(hip, q);
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.CRIMSON, Math.sin(Math.PI * q));
            p.streak(at, at.lerp(hip, .22), .018);
        }
        p.ink(Ramp.DUSTY, .8).place(light);
        p.dust(feet, .7, 4, .26, k, seed);
        p.ink(Ramp.WHITE, Math.sin(Math.PI * k));
        p.board(Cell.TWINKLE, frame(Cell.TWINKLE, k), hip, .22, .4);
    }

    /** O salto entre dois lugares: um fio, as linhas do vento e a fumaca de quem nao esta mais la. */
    public static void blink(Pen p, Vec3 from, Vec3 to, boolean awake, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length(), k = t / life;
        soot(p, from.add(0, .15, 0), .45, .9, 5, .42, k, light, seed);
        if (far < .4) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d), chest = new Vec3(0, 1, 0);
        for (int i = 0; i < 9; i++) {
            double lag = .15 * chance(seed, i), head = out((t - lag * 4) / 2.4), tail = ease((t - .6 - lag * 5) / (life * .55));
            if (head - tail < .02) continue;
            Vec3 o = chest.add(x.scale((chance(seed, i + 20) - .5) * 1.1)).add(y.scale((chance(seed, i + 40) - .5) * 1.7));
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? Ramp.CRIMSON : Ramp.VOID, 1, tail * .6).seed(seed + i);
            p.streak(from.add(o).add(way.scale(tail)), from.add(o).add(way.scale(head)), .022 + .022 * chance(seed, i + 60));
        }
        for (int i = 0; i < 2; i++) {
            double age = (t - i * 1.2) / 7;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : Ramp.CRIMSON, .9, ease(age)).seed(seed + i);
            p.ring(from.add(chest).add(d.scale(.3 + i * .8)), x, y, .3 + 1.1 * out(age), .16 * (1 - age) + .02, -.4 * (1 - age));
        }
        if (Math.abs(d.y) < .8) {
            p.ink(Ramp.DUSTY, .9).place(light);
            p.dust(to, .8, 6, .34, t / 11, seed + 4);
            p.dust(from, .9, 5, .34, t / 11, seed + 5);
        }
        if (awake) shards(p, to.add(chest), d, 6, 1.4, .08, t - 1, 10, seed);
    }

    /** O rasgo grande: skill 1 e o corte que sai da viagem. */
    public static void rift(Pen p, Vec3 a, Vec3 b, boolean awake, boolean own, double light, double t, double life, long seed) {
        Vec3 way = b.subtract(a);
        double far = way.length();
        if (far < .3) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d);
        // Em primeira pessoa o rasgo passa embaixo dos olhos e nao em cima deles.
        if (own) {
            a = a.add(0, -.38, 0);
            b = b.add(0, -.12, 0);
        }
        Vec3 lean = turn(x, y, .28 * (chance(seed, 3) < .5 ? -1 : 1));
        wound(p, a, b, lean, awake ? .62 : .42, awake ? .5 : .15, t, life, seed);
        // O golpe em si, atravessado na ponta.
        Vec3 tip = b.subtract(d.scale(1.5)), cross = turn(x, y, -.75).scale(awake ? 2.7 : 2.1);
        wound(p, tip.subtract(cross), tip.add(cross), awake ? .34 : .24, awake ? .3 : 0, t - 1, life - 1, seed + 5);
        for (int i = 0; i < (int) (far / 1.7); i++) {
            Vec3 at = a.add(d.scale(1 + i * 1.7));
            soot(p, at.add(0, -.25, 0), .5, .5, 3, .34, (t - i * .25) / 15, light, seed + i);
        }
        shards(p, tip, d, awake ? 20 : 12, 2.2, .11, t - 1, 13, seed + 2);
        if (t > life - .5) shards(p, a.lerp(b, .5), UP, 14, 1.8, .10, t - life + .5, 10, seed + 7);
    }

    /** O estouro do rasgo desperto. */
    public static void boom(Pen p, Vec3 o, double r, double light, double t, double life, long seed) {
        double k = t / life, grow = out(t / 6);
        if (t < 9) {
            p.ink(Ramp.WHITE, 1, ease(t / 9)).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), o, 1.6 + .8 * grow, seed);
            p.ink(Ramp.CRIMSON, .9, t / 9).seed(seed + 1);
            p.bubble(o, r * grow);
        }
        for (int i = 0; i < 7; i++) {
            double w = i * Math.TAU / 7 + seed, tilt = (chance(seed, i) - .5) * 1.5, long0 = r * (.75 + .5 * chance(seed, i + 9));
            Vec3 d = polar(w, Math.cos(tilt), Math.sin(tilt));
            wound(p, o.add(d.scale(.2)), o.add(d.scale(long0)), .26, .6, t - .3 * i, 9 + i * .3, seed + i);
        }
        for (int i = 0; i < 10; i++) {
            double w = i * 2.39996, age = (t - .5) / (12 + 5 * chance(seed, i));
            if (age <= 0 || age >= 1) continue;
            Vec3 at = o.add(polar(w, r * .7 * out(age), (chance(seed, i + 5) - .3) * 1.5 + age));
            p.ink(i % 3 == 0 ? Ramp.VOID : Ramp.CRIMSON, 1, ease((age - .4) / .6)).seed(seed + i);
            p.board(i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1, frame(Cell.FLAME_0, age), at, .85 * (1 - .4 * age), 0);
        }
        p.ink(Ramp.CRIMSON, 1, k).seed(seed);
        p.front(o.add(0, -1, 0), r * 1.5);
        soot(p, o.add(0, -.5, 0), r * .7, 1.7, 11, .85, (t - 2) / (life - 2), light, seed + 3);
        p.ink(Ramp.CRIMSON);
        p.sparks(o, UP, 2.2, 26, r * 1.5, t, 15, .035, seed);
        shards(p, o, UP, 22, r * 1.2, .13, t, 17, seed + 6);
    }

    // ================================================================ skill 2: as quatro formas

    /** @param at ticks em que cada forma fecha, contados do comeco */
    public static void shapes(Pen p, Vec3 feet, Vec3 look, double r, double[] at, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, 1.05, 0), ahead = flat(look), x = side(ahead);
        double leave = ease((t - at[3] - 3) / 9);
        p.ink(Ramp.CRIMSON, .9 * out(t / 4), Math.max(1 - out(t / 5), leave)).place(.97).shade(-.2).seed(seed);
        p.floor(Cell.SEAL_DRAW, 0, feet, r * 1.12, t * .035);
        int[] sides = {3, 4, 6, 40};
        for (int n = 0; n < 4; n++) {
            double s = t - at[n] + 2.6;
            if (s < 0 || s > 16) continue;
            // Cada forma e escrita aresta por aresta, bate, e depois aperta o alvo.
            double tilt = new double[]{.55, -.48, .30, 0}[n], turn = n * .7 + .3, wide = r * (n == 3 ? 1.05 : .98);
            Vec3 up = UP.scale(Math.cos(tilt)).add(x.scale(Math.sin(tilt))), u = side(up.add(ahead.scale(.01))), v = up.cross(u);
            double write = out(s / 2.6), hold = ease((s - 5) / 10), size = wide * (1 - .30 * ease((s - 2.4) / 9));
            if (n == 3) {
                p.ink(Ramp.WHITE, 1, hold).seed(seed + 40);
                p.ring(o, u, v, size, .07);
                p.ink(Ramp.CRIMSON, 1, hold).seed(seed + 41);
                p.ring(o, u, v, size * (1 + .02 * Math.sin(t)), .34 * (1 - .5 * hold));
                p.ink(Ramp.VOID, .95, hold).seed(seed + 42);
                p.ring(o, u, v, size * .88, .5 * (1 - hold));
                if (s > 2.2) {
                    double q = (s - 2.2) / 10;
                    p.ink(Ramp.CRIMSON, 1, q).seed(seed);
                    p.front(feet, r * 1.8);
                    for (int i = 0; i < 6; i++) {
                        Vec3 d = turn(u, v, i * Math.PI / 3 + .4).scale(r * 1.1);
                        wound(p, o.subtract(d), o.add(d), .22, .3, s - 2.2 - i * .18, 5, seed + 60 + i);
                    }
                    shards(p, o, UP, 26, r * 1.3, .13, s - 2.2, 14, seed + 8);
                }
                continue;
            }
            for (int i = 0; i < sides[n]; i++) {
                double part = span(write, (double) i / sides[n], (i + 1.0) / sides[n]);
                if (part <= 0) break;
                Vec3 a = o.add(turn(u, v, turn + Math.TAU * i / sides[n]).scale(size)), b = o.add(turn(u, v, turn + Math.TAU * (i + 1) / sides[n]).scale(size));
                Vec3 along = b.subtract(a).scale(.10);
                wound(p, a.subtract(along), a.lerp(b, part).add(along.scale(part)), .15, .12, s - 2.6 * i / sides[n], 8, seed + n * 20 + i);
            }
        }
        soot(p, feet.add(0, .1, 0), r * .6, .8, 7, .55, (t - at[3]) / 14, light, seed + 5);
    }

    // ================================================================ skill 3: a pisada

    public static void slam(Pen p, Vec3 feet, double r, int n, double light, double t, double life, long seed) {
        double k = t / life, fade = ease((k - .45) / .55);
        int power = Math.max(1, n);
        p.ink(Ramp.VOID, 1, fade).seed(seed);
        p.floor(chance(seed, 1) < .5 ? Cell.CRACK_0 : Cell.CRACK_1, 0, feet, r * 1.05 * out(t / 2.5), seed);
        p.ink(Ramp.CRIMSON, 1, ease((k - .12) / .5)).place(.97).seed(seed + 1);
        p.floor(chance(seed, 1) < .5 ? Cell.CRACK_0 : Cell.CRACK_1, 0, feet.add(0, .01, 0), r * .98 * out(t / 2.5), seed);
        p.ink(Ramp.CRIMSON, 1, k * 1.3).seed(seed + 2);
        p.front(feet, r * 1.35);
        // O chao se abre em bocas que correm para fora.
        int cuts = power == 3 ? 11 : 5 + power * 2;
        for (int i = 0; i < cuts; i++) {
            double w = i * Math.TAU / cuts + chance(seed, i) * .5, far = r * (.72 + .36 * chance(seed, i + 9));
            Vec3 d = polar(w, 1, 0), a = feet.add(d.scale(.5)).add(0, .06, 0), b = feet.add(d.scale(far)).add(0, .06, 0);
            wound(p, a, b, new Vec3(-d.z, 0, d.x), .16 + .09 * power, .75, t - .2 * i % 1, life * .42 + i % 3, seed + i);
            double high = (.7 + .5 * power * chance(seed, i + 30)) * out((t - 1) / 3) * (1 - ease((k - .35) / .5));
            if (high > .05) {
                Vec3 root = feet.add(d.scale(far * .86));
                p.ink(Ramp.VOID, 1, fade * .5).place(Math.max(.25, light)).seed(seed + i);
                p.spike(root.add(0, -.2, 0), root.add(d.scale(high * .45)).add(0, high, 0), .16 + .03 * power);
            }
        }
        if (t < 8) {
            p.ink(Ramp.WHITE, 1, ease(t / 8)).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 8), feet.add(0, .7, 0), .9 + .35 * power, seed);
            p.ink(Ramp.CRIMSON, 1, ease(t / 8));
            p.shaft(feet, feet.add(0, 3.5 + 2 * power, 0), .30 * (1 - t / 8));
            p.ink(Ramp.WHITE, 1, ease(t / 6));
            p.shaft(feet, feet.add(0, 3 + 2 * power, 0), .10 * (1 - t / 8));
        }
        for (int i = 0; i < 2; i++) {
            double age = (t - i * 1.6) / 11;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : Ramp.CRIMSON, .9, ease(age)).seed(seed + i);
            p.ring(feet.add(0, .12 + .25 * i, 0), X, Z, r * (.3 + .85 * out(age)), .30 * (1 - age) + .03, .5 * (1 - age));
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, r * .95, 9 + power * 3, .55 + .08 * power, t / 20, seed);
        soot(p, feet.add(0, .1, 0), r * .6, 1.1, 6 + power, .6, (t - 2) / 22, light, seed + 5);
        p.ink(Ramp.CRIMSON);
        p.sparks(feet.add(0, .2, 0), UP, 1.25, 12 + power * 5, r * .9, t, 14, .032, seed);
        shards(p, feet.add(0, .3, 0), UP, 10 + power * 5, r * .8, .14, t, 18, seed + 3);
    }

    // ================================================================ skill 4: a viagem

    /** O caminho entre os pontos por onde o corpo passou, do mais velho para o mais novo. @param ages ticks de cada ponto */
    public static void voyage(Pen p, List<Vec3> points, double[] ages, boolean awake, long seed) {
        for (int i = 1; i < points.size(); i++) {
            Vec3 a = points.get(i - 1).add(0, 1.0, 0), b = points.get(i).add(0, 1.0, 0);
            double t = ages[i];
            if (t > 13 || t < 0 || a.distanceToSqr(b) > 144) continue;
            wound(p, a, b, awake ? .22 : .15, .1, t, 6, seed + i);
            if (t < 6) {
                p.ink(Ramp.WHITE, 1, ease(t / 6)).seed(seed + i);
                p.board(Cell.BURST_0, frame(Cell.BURST_0, t / 6), b, .55, seed + i);
                Vec3 d = b.subtract(a).normalize();
                p.ink(Ramp.CRIMSON, 1, ease(t / 7)).seed(seed + i);
                p.ring(b.subtract(d.scale(.4)), side(d), side(d).cross(d), .3 + .9 * out(t / 6), .12, -.3);
            }
            shards(p, b, b.subtract(a), 4, .9, .07, t, 10, seed + i * 7L);
        }
    }

    public static void pass(Pen p, Vec3 at, Vec3 look, double t, double life, long seed) {
        Vec3 d = look.normalize(), x = side(d), y = x.cross(d), cut = turn(x, y, chance(seed, 1) * Math.PI).scale(1.1);
        wound(p, at.subtract(cut), at.add(cut), .13, 0, t, life - 3, seed);
        p.ink(Ramp.CRIMSON);
        p.sparks(at, cut, .6, 7, 1.5, t, 8, .02, seed);
    }

    /** O golpe achou so o vulto. */
    public static void dodge(Pen p, Vec3 feet, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, 1, 0);
        for (int i = 0; i < 3; i++) {
            Vec3 d = p.right.scale(Math.cos(i * 1.1 - .9)).add(p.up.scale(Math.sin(i * 1.1 - .9))).scale(1.2);
            wound(p, o.subtract(d), o.add(d), .10, 0, t - i * .6, 5, seed + i);
        }
        soot(p, feet, .5, 1.1, 7, .5, t / life, light, seed);
        shards(p, o, UP, 12, 1.5, .10, t, life, seed);
    }

    // ================================================================ skill 5: o zigue-zague

    /** @param at pontos do caminho, da saida a chegada @param every ticks por passo @param click quando tudo abre */
    public static void zigzag(Pen p, Vec3[] at, double every, double click, double light, double t, double life, long seed) {
        for (int i = 1; i < at.length; i++) {
            double s = t - (i - 1) * every;
            if (s < 0) break;
            Vec3 a = at[i - 1].add(0, 1.0, 0), b = at[i].add(0, 1.0, 0), d = b.subtract(a), more = d.lengthSqr() < 1e-4 ? Vec3.ZERO : d.normalize().scale(.55);
            // Finos enquanto ele corre. No clique todos se abrem de uma vez, do primeiro ao ultimo.
            double open = click + i * .35, calm = s < open - (i - 1) * every ? .30 : 1;
            double flash = out((t - open + 1) / 2.5);
            wound(p, a.subtract(more), b.add(more), side(d.lengthSqr() < 1e-4 ? X : d.normalize()).lerp(UP, .25 * (i % 2 == 0 ? 1 : -1)), calm < 1 ? .16 : .16 + .62 * flash, .15 + .5 * flash, s, open - (i - 1) * every + 3, seed + i);
            if (s < 7) {
                p.ink(Ramp.WHITE, 1, ease(s / 7)).seed(seed + i);
                p.board(Cell.BURST_1, frame(Cell.BURST_1, s / 7), b, .7, seed + i);
            }
            p.ink(Ramp.DUSTY).place(light);
            p.dust(at[i], .8, 4, .34, s / 11, seed + i);
            double boom = t - open;
            if (boom < 0) continue;
            Vec3 middle = a.lerp(b, .5);
            shards(p, middle, UP, 14, 2.4, .13, boom, 15, seed + i * 3L);
            soot(p, middle.add(0, -.6, 0), .9, 1.2, 5, .55, (boom - 1) / 17, light, seed + i * 5L);
            p.ink(Ramp.CRIMSON);
            p.sparks(middle, d, 1.4, 10, 2.8, boom, 13, .03, seed + i);
            if (boom < 7) {
                p.ink(Ramp.CRIMSON, 1, boom / 7).seed(seed + i);
                p.ring(middle, side(d.normalize()), side(d.normalize()).cross(d.normalize()), .4 + 2.1 * out(boom / 6), .3 * (1 - boom / 7) + .03, -.3);
            }
        }
    }

    // ================================================================ skill 6: a boca

    /** Dentes de tres tamanhos em dois arcos. Eles sobem tortos, esperam tremendo e fecham. @param bite tick em que ela fecha */
    public static void fangs(Pen p, Vec3 feet, Vec3 look, double r, double rise, double bite, double light, double t, double life, long seed) {
        Vec3 ahead = flat(look), x = side(ahead);
        double leave = ease((t - bite - 10) / (life - bite - 10)), open = out(t / rise), shut = out((t - bite + 1.2) / 2.2);
        // O chao abre como um olho deitado.
        double wide = r * (.62 * open) * (1 - .55 * shut) * (1 - leave);
        p.ink(Ramp.CRIMSON, 1, leave).seed(seed);
        if (wide > .05) p.rift(feet.add(x.scale(-r * 1.18 * open)).add(0, .07, 0), feet.add(x.scale(r * 1.18 * open)).add(0, .07, 0), ahead, wide, .9);
        p.ink(Ramp.CRIMSON, .8 * open, Math.max(1 - open, leave)).place(.97).shade(-.2).seed(seed + 1);
        p.floor(Cell.SEAL_DRAW, 0, feet, r * 1.35, -t * .03);
        p.ink(Ramp.VOID, 1, Math.max(leave, 1 - open)).seed(seed + 2);
        p.floor(Cell.CRACK_1, 0, feet, r * 1.4, seed);
        for (int jaw = 0; jaw < 2; jaw++) for (int i = 0; i < 9; i++) {
            double u = (i + .5) / 9 * 2 - 1, wild = chance(seed, i + jaw * 20), side0 = jaw == 0 ? -1 : 1;
            double bow = Math.sqrt(Math.max(0, 1 - u * u)), late = .12 * Math.abs(u) * rise;
            Vec3 root = feet.add(x.scale(u * r * 1.02)).add(ahead.scale(side0 * bow * r * .86));
            double big = i % 2 == 0 ? 1 : .62, up = out((t - rise * .45 - late * 3) / (rise * .7)), high = (1.15 + .55 * wild) * big * r * .42;
            double grown = high * (.55 * up + .75 * shut) * (1 - leave);
            if (grown < .05) continue;
            double tremble = t < bite ? .035 * Math.sin(t * 2.3 + i * 1.7) * up : 0;
            // Antes ele se dobra para fora. No fechar os dois lados se cruzam em cima do alvo.
            double bend = -.30 * up * (1 - shut) + shut * (bow * r * .80 / Math.max(.4, grown)) + tremble, hook = .30 + .35 * wild;
            Vec3 inward = ahead.scale(-side0), twist = x.scale((chance(seed, i + jaw * 20 + 7) - .5) * .5);
            java.util.function.DoubleFunction<Vec3> path = k -> root.add(0, -.25 + (grown + .25) * Math.sin(k * (1.25 + .3 * hook)) / Math.sin(1.25 + .3 * hook), 0)
                    .add(inward.scale(grown * bend * k * k)).add(twist.scale(grown * k * (1 - .5 * k)));
            double thick = (.20 + .07 * wild) * big * (r / 3.4);
            p.ink(Ramp.VOID, 1, leave).place(Math.max(.35, light)).seed(seed + i + jaw * 9);
            p.root(path, k -> thick * Math.pow(1 - k, .72) * (1 + .22 * Math.sin(k * 9)), 9);
            // A ponta e o fio de cada dente queimam.
            p.ink(Ramp.CRIMSON, 1, leave).seed(seed + i);
            p.root(k -> path.apply(.66 + .34 * k).add(0, .015, 0), k -> thick * .62 * Math.pow(1 - k, .8), 4);
            if (shut > .9 && t < bite + 7 && i % 2 == 0) {
                p.ink(Ramp.WHITE, 1, ease((t - bite) / 7));
                p.board(Cell.TWINKLE, frame(Cell.TWINKLE, (t - bite) / 7), path.apply(1), .3, i);
            }
        }
        if (t < rise + 9) {
            p.ink(Ramp.DUSTY).place(light);
            p.dust(feet, r, 12, .5, (t - rise * .5) / 16, seed);
        }
        double s = t - bite;
        if (s >= 0) {
            Vec3 o = feet.add(0, 1.3, 0);
            if (s < 9) {
                p.ink(Ramp.WHITE, 1, ease(s / 9)).seed(seed);
                p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, s / 9), o, 1.7, seed);
            }
            for (int i = 0; i < 5; i++) {
                Vec3 a = o.add(x.scale(-r * .9)).add(0, (i - 2) * .32, 0), b = o.add(x.scale(r * .9)).add(0, (2 - i) * .32, 0);
                wound(p, a, b, .14 + .05 * (i % 2), .9, s - i * .3, 5, seed + 30 + i);
            }
            p.ink(Ramp.CRIMSON, 1, s / 14).seed(seed);
            p.front(feet, r * 1.6);
            p.ink(Ramp.CRIMSON);
            p.sparks(o, UP, 1.8, 24, r, s, 15, .035, seed);
            shards(p, o, UP, 22, r, .13, s, 17, seed + 4);
            soot(p, feet.add(0, .2, 0), r * .7, 1.4, 9, .7, s / 20, light, seed + 6);
        } else {
            soot(p, feet.add(0, .05, 0), r * .7, .5, 5, .45, (t % 12) / 12, light, seed + (long) (t / 12));
        }
    }

    // ================================================================ o clique e os brilhos

    public static void click(Pen p, Vec3 hip, boolean strong, double t, double life, long seed) {
        double k = t / life;
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
        p.board(Cell.TWINKLE, frame(Cell.TWINKLE, k), hip, strong ? .46 : .26, .3);
        double far = (strong ? 1.5 : .8) * out(k * 1.5);
        for (int i = 0; i < 4; i++) {
            Vec3 d = turn(p.right, p.up, i * Math.PI / 2 + .3);
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.CRIMSON, 1 - ease(k));
            p.streak(hip.add(d.scale(far * .4)), hip.add(d.scale(far)), .020 * (1 - k) + .004);
        }
        p.ink(Ramp.CRIMSON, 1, ease(k)).seed(seed + 1);
        p.ring(hip, p.right, p.up, (strong ? 1.3 : .6) * out(k), .05 * (1 - k) + .01);
        if (strong) shards(p, hip, UP, 6, .8, .05, t, life, seed);
    }

    /** Um brilho corre pela bainha: a lamina descansou. */
    public static void glint(Pen p, Vec3 mouth, Vec3 tip, double t, double life, long seed) {
        double k = t / life;
        Vec3 at = mouth.lerp(tip, ease(k));
        p.ink(Ramp.CRIMSON, Math.sin(Math.PI * k)).seed(seed);
        p.streak(at.lerp(mouth, .35), at, .045);
        p.ink(Ramp.WHITE, Math.sin(Math.PI * k));
        p.board(Cell.TWINKLE, frame(Cell.TWINKLE, k), at, .24, k * 2);
    }

    public static void struck(Pen p, Vec3 at, Vec3 way, boolean great, double light, double t, double life, long seed) {
        Vec3 d = way.lengthSqr() < 1e-6 ? UP : way.normalize();
        Vec3 u = great ? side(d) : turn(p.right, p.up, chance(seed, 2) * Math.PI), half = u.scale(great ? 2.4 : 1.6);
        wound(p, at.subtract(half), at.add(half), great ? .32 : .22, .5, t, life * .5, seed);
        if (t < 8) {
            p.ink(Ramp.WHITE, 1, ease(t / 8)).seed(seed);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, t / 8), at, great ? 1.5 : .95, seed);
        }
        p.ink(Ramp.CRIMSON);
        p.sparks(at, u, .8, 14, 2.6, t, 12, .028, seed);
        shards(p, at, UP, 10, 1.5, .10, t, life, seed + 2);
        soot(p, at.add(0, -.5, 0), .5, .8, 4, .4, t / life, light, seed);
    }

    // ================================================================ skill 7

    /**
     * O circulo em que o corte e riscado. Ele fica na frente dos olhos e vira junto com a mira.
     * @param line os dois pontos riscados, de -1 a 1, ou null @param chord a linha inteira que vai cortar, ou null
     */
    public static void circle(Pen p, Vec3 eye, Vec3 ahead, Vec3 right, Vec3 up, double far, double r, double[] line, double[] chord, boolean own, double t, long seed) {
        double open = out(t / 9), breathe = 1 + .012 * Math.sin(t * .22);
        Vec3 o = eye.add(ahead.scale(far));
        p.ink(Ramp.CRIMSON, .75 * open, 1 - out(t / 11)).shade(-.12).seed(seed);
        p.plane(Sink.LIGHT, Cell.SEAL_DRAW, 0, o, turn(right, up, t * .012).scale(r * 1.12 * open * breathe), turn(right, up, t * .012 + Math.PI / 2).scale(r * 1.12 * open * breathe));
        p.ink(Ramp.WHITE, open).seed(seed + 1);
        p.ring(o, right, up, r * open, .016 * far / 3);
        p.ink(Ramp.CRIMSON, open).seed(seed + 2);
        p.ring(o, right, up, r * open * (1.03 + .01 * Math.sin(t * .4)), .05 * far / 3);
        // Cinza que sobe parada no tempo: o mundo em volta dele esta lento.
        for (int i = 0; i < 26; i++) {
            double k = (t * .006 + chance(seed, i)) % 1, w = i * 2.39996;
            Vec3 at = eye.add(turn(right, up, w).scale(1.1 + 2.6 * chance(seed, i + 50))).add(ahead.scale(.8 + 3.8 * chance(seed, i + 80))).add(0, -1 + 2.2 * k, 0);
            p.ink(i % 4 == 0 ? Ramp.WHITE : Ramp.CRIMSON, Math.sin(Math.PI * k) * open).seed(seed + i);
            p.board(Cell.SHARD, i, at, .022 + .02 * chance(seed, i + 9), w + t * .02);
        }
        if (line == null) {
            p.ink(Ramp.WHITE, open * (.6 + .4 * Math.sin(t * .35)));
            p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .25, 0), o, .10, t * .03);
            return;
        }
        Vec3 a = o.add(right.scale(line[0] * r)).add(up.scale(line[1] * r)), b = o.add(right.scale(line[2] * r)).add(up.scale(line[3] * r));
        if (chord != null) {
            Vec3 from = o.add(right.scale(chord[0] * r)).add(up.scale(chord[1] * r)), to = o.add(right.scale(chord[2] * r)).add(up.scale(chord[3] * r));
            p.ink(Ramp.CRIMSON, .8).seed(seed + 5);
            p.beam(from, to, .020);
            p.ink(Ramp.WHITE);
            for (Vec3 end : new Vec3[]{from, to}) p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .5, 1), end, .09, t * .1);
            // O papel ja comeca a abrir.
            p.ink(Ramp.CRIMSON).seed(seed + 6);
            p.rift(from.lerp(to, .06), from.lerp(to, .94), .035 + .008 * Math.sin(t * .8), .2);
        }
        p.ink(Ramp.WHITE).seed(seed + 7);
        p.beam(a, b, .030);
        p.board(Cell.TWINKLE, p.loop(Cell.TWINKLE, .6, 0), b, .16, t * .2);
    }

    /**
     * O corte no mundo, no plano dele: um fio atravessa a tela, a folha corre ate o fim com o circulo de runas crescendo nela, e as
     * bordas do que foi cortado ficam em brasa ate a espada fechar.
     */
    public static void slice(Pen p, Vec3 eye, Vec3 a, Vec3 b, Vec3 n, double far, double speed, Vec3[] scars, double click, double t, double life, long seed) {
        Vec3 middle = a.add(b).normalize(), u = n.cross(middle).normalize();
        double half = Math.acos(Math.clamp(middle.dot(a.normalize()), -1, 1)), front = Math.min(far, t * speed), burn = ease((t - far / speed) / 9);
        // O fio: a primeira coisa que se ve, mais largo que a tela.
        if (t < 5) {
            double k = t / 5;
            Vec3 o = eye.add(middle.scale(4));
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
            p.beam(o.subtract(u.scale(9 * out(t / 1.2))), o.add(u.scale(9 * out(t / 1.2))), .10 * (1 - k) + .01);
            p.ink(Ramp.CRIMSON, 1, ease(k)).seed(seed + 1);
            p.rift(o.subtract(u.scale(9 * out(t / 1.2))), o.add(u.scale(9 * out(t / 1.2))), .34 * (1 - k * .5), .5);
        }
        // A folha, do rastro para a frente.
        double tail = far * ease((t - 3) / (far / speed + 7));
        if (front - tail > .5 && burn < 1) {
            int m = 40;
            for (int layer = 0; layer < 3; layer++) {
                Rib[] ribs = new Rib[m + 1];
                double deep = layer == 0 ? front - tail : layer == 1 ? Math.min(front - tail, 7) : .9;
                for (int i = 0; i <= m; i++) {
                    double w = (i * 2.0 / m - 1) * half, bow = 1 - .10 * Math.pow(Math.abs(i * 2.0 / m - 1), 3);
                    Vec3 d = turn(middle, u, w);
                    ribs[i] = new Rib(eye.add(d.scale(Math.max(1.6, front * bow - deep))), eye.add(d.scale(Math.max(1.7, front * bow))), 1, burn);
                }
                p.ink(layer == 0 ? Ramp.VOID : layer == 1 ? Ramp.CRIMSON : Ramp.WHITE, layer == 0 ? .75 : 1).seed(seed + layer);
                p.wake(ribs);
            }
        }
        // O circulo de runas deitado no plano do corte.
        double grow = out(t / 12), gone = ease((t - click - 4) / 12);
        for (int i = 0; i < 2; i++) {
            Vec3 o = eye.add(middle.scale(i == 0 ? 9 : 21));
            double r = (i == 0 ? 6.5 : 13) * out((t - 1 - i * 3) / 13), turn = (i == 0 ? 1 : -1) * t * .02;
            if (r < .1 || gone >= 1) continue;
            p.ink(Ramp.CRIMSON, .9, Math.max(gone, .15 * (1 - grow))).shade(-.05).seed(seed + 10 + i);
            p.plane(Sink.LIGHT, Cell.SEAL_DRAW, 0, o, turn(middle, u, turn).scale(r), turn(middle, u, turn + Math.PI / 2).scale(r));
            p.ink(Ramp.WHITE, .9, gone).seed(seed + 12 + i);
            p.ring(o, middle, u, r * 1.02, .10);
        }
        // Raios que fogem pelo plano enquanto ele espera.
        for (int i = 0; i < 16; i++) {
            double age = (t - 2 - 9 * chance(seed, i)) / 9;
            if (age <= 0 || age >= 1) continue;
            Vec3 d = turn(middle, u, (chance(seed, i + 20) * 2 - 1) * half);
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.CRIMSON, 1, age * .6).seed(seed + i);
            p.streak(eye.add(d.scale(4 + (far - 6) * out(age) * .8)), eye.add(d.scale(6 + (far - 6) * out(age))), .06);
        }
        // Brasa nas bordas do corte, e no clique tudo pisca branco.
        double after = t - click;
        for (int i = 0; i < scars.length; i++) {
            double d = scars[i].distanceTo(eye), s = t - d / speed;
            if (s < 0) continue;
            double heat = after < 0 ? 1 - .55 * ease(s / 16) : Math.max(0, 1 - after / 13), size = .35 + .35 * chance(seed, i);
            if (heat <= .02) continue;
            Vec3 at = scars[i];
            p.ink(after >= 0 && after < 3 ? Ramp.WHITE : Ramp.CRIMSON, heat * (.6 + .4 * Math.sin(t * .7 + i))).seed(seed + i);
            p.board(Cell.GLOW, 0, at, size * (after >= 0 && after < 4 ? 1.7 : 1), 0);
            if (s < 11) {
                p.ink(Ramp.CRIMSON);
                p.sparks(at, middle.scale(-1).add(n), 1.1, 4, 2.2, s, 11, .035, seed + i);
            }
            if (i % 3 == 0) {
                Vec3 w = turn(middle, u, chance(seed, i + 70) * Math.PI).scale(1.1 + chance(seed, i + 90));
                p.ink(Ramp.CRIMSON, heat, 1 - heat).seed(seed + i);
                p.rift(at.subtract(w), at.add(w), n.cross(w), .22 * heat, .5);
            }
            // Nevoa que vaza do corte e desce.
            if (i % 2 == 0) {
                double k = (s - 3 - 5 * chance(seed, i + 5)) / 30;
                if (k > 0 && k < 1) {
                    p.ink(Ramp.STEAM, .5 * Math.sin(Math.PI * k)).place(light(k));
                    p.smoke(at, 1.2, -.7, 2, 1.1, k, seed + i);
                }
            }
        }
        if (after >= 0 && after < 8) {
            Vec3 o = eye.add(middle.scale(6));
            p.ink(Ramp.WHITE, 1, ease(after / 8)).seed(seed + 30);
            p.beam(eye.add(a.normalize().scale(far * .8)), eye.add(b.normalize().scale(far * .8)), .14 * (1 - after / 8));
            p.ink(Ramp.CRIMSON, 1, after / 8).seed(seed + 31);
            p.ring(o, middle, u, 3 + 16 * out(after / 8), .8 * (1 - after / 8) + .05);
        }
    }

    private static double light(double k) { return .75 - .2 * k; }

    /** O pedaco chegou ao chao. @param weight 0 a 1 */
    public static void rubble(Pen p, Vec3 floor, double wide, double weight, double light, double t, double life, long seed) {
        double r = 1.5 + wide * 1.2;
        p.ink(Ramp.DUSTY).place(light);
        p.dust(floor, r, 10 + (int) (14 * weight), .7 + .9 * weight, t / life, seed);
        p.smoke(floor.add(0, .3, 0), r * .7, 1.6 + 2 * weight, 7 + (int) (9 * weight), .9 + weight, (t - 1) / life, seed + 2);
        if (t < 12) {
            p.ink(Ramp.CRIMSON, .7, t / 12).seed(seed);
            p.front(floor, r * 1.5);
        }
        for (int i = 0; i < 10 + 12 * weight; i++) {
            double age = t / (13 + 9 * chance(seed, i)), w = i * 2.39996, q = .4 + .6 * chance(seed, i + 30);
            if (age >= 1) continue;
            p.ink(i % 4 == 0 ? Ramp.VOID : Ramp.DUSTY, 1, ease((age - .7) / .3)).place(light).seed(seed + i);
            p.board(Sink.SMOKE, Cell.ROCK, i, floor.add(polar(w, r * q * out(age), 3.4 * weight * q * 4 * age * (1 - age) + .2)), .14 + .12 * q, w + t * .3);
        }
    }

    // ================================================================ cenas e aura

    /** O chapeu de palha da lenda, feito de sombra, e o risco vermelho do olho. */
    public static void lord(Pen p, Vec3 head, Vec3 ahead, double show, boolean own, long seed) {
        if (show <= .01) return;
        Vec3 x = side(ahead);
        if (!own) {
            Vec3 brim = head.add(0, .20, 0), peak = head.add(0, .62, 0);
            int n = 16;
            for (int layer = 0; layer < 2; layer++) {
                Rib[] ribs = new Rib[n + 1];
                for (int i = 0; i <= n; i++) {
                    Vec3 d = turn(x, ahead, Math.TAU * i / n);
                    double r = .56 + .02 * Math.sin(i * 5 + seed);
                    ribs[i] = layer == 0 ? new Rib(peak, brim.add(d.scale(r)), 1, 1 - show) : new Rib(brim.add(d.scale(r - .06)), brim.add(d.scale(r)), 1, 1 - show);
                }
                p.ink(layer == 0 ? Ramp.VOID : Ramp.CRIMSON, layer == 0 ? .62 : .95).seed(seed + layer);
                p.wake(ribs);
            }
        }
        // O olho deixa um risco para tras quando ele se mexe.
        Vec3 eye = head.add(x.scale(.12)).add(ahead.scale(.29)).add(0, -.02, 0);
        double beat = .75 + .25 * Math.sin(p.now * .21);
        p.ink(Ramp.CRIMSON, show * beat).seed(seed);
        p.streak(eye.add(x.scale(.46)).add(0, .13 + .03 * Math.sin(p.now * .4), 0).subtract(ahead.scale(.22)), eye, .045);
        p.board(Cell.GLOW, 0, eye, .15, 0);
        p.ink(Ramp.WHITE, show * beat);
        p.board(Cell.GLOW, 0, eye.add(ahead.scale(.02)), .05, 0);
    }

    /** Fica ligada enquanto desperto. Discreta: nao pode tapar o jogador. */
    public static void aura(Pen p, Vec3 feet, double light, long seed) {
        for (int i = 0; i < 5; i++) {
            double turn = p.now * .022 + i * .2, k = turn % 1, w = i * 2.4 + Math.floor(turn) * 1.7;
            p.ink(Ramp.SOOT, .55 * Math.sin(Math.PI * k), .2 * k).place(light * .8).seed(seed + i);
            p.board(Sink.SMOKE, Cell.DUST_0, frame(Cell.DUST_0, k), feet.add(polar(w, .45 + .35 * k, .16)), .24 + .12 * k, 0);
        }
        for (int i = 0; i < 4; i++) {
            double turn = p.now * .03 + i * .25, k = turn % 1, w = i * 1.9 + Math.floor(turn) * 2.3;
            Vec3 at = feet.add(polar(w, .55 + .15 * k, .15 + 1.6 * k));
            p.ink(i % 2 == 0 ? Ramp.CRIMSON : Ramp.VOID, Math.sin(Math.PI * k)).seed(seed + i);
            p.streak(at, at.add(0, .22, 0), .016);
        }
    }

    /** Despertar, carga: tudo corre para a bainha e o olho abre no chao. */
    public static void gather(Pen p, Vec3 feet, double r, double t, double life, long seed) {
        double k = t / life;
        p.ink(Ramp.CRIMSON, .9 * Math.min(1, t / 8), 1 - out(t / 12)).place(.97).shade(-.2).seed(seed);
        p.floor(Cell.SEAL_DRAW, 0, feet, r * .55 * (.6 + .4 * out(k)), -t * .04);
        double beat = Math.pow(Math.max(0, Math.sin(t * Math.PI * 2 / 14)), 6);
        p.ink(Ramp.CRIMSON, .5 + .5 * beat).seed(seed + 1);
        p.ring(feet.add(0, .08, 0), X, Z, r * (.55 + .05 * beat), .06 + .10 * beat);
        // Tres rasgos se escrevem em volta, um por batida.
        for (int i = 0; i < 6; i++) {
            double s = t - 6 - i * life / 9, w = i * 2.4 + seed;
            Vec3 o = feet.add(polar(w, 2.1, 1.1 + .5 * chance(seed, i))), d = polar(w + 1.57, .8, 1.2 - 2.4 * chance(seed, i + 4)).normalize().scale(1.5);
            wound(p, o.subtract(d), o.add(d), .16, .4, s, life - 6 - i * life / 9, seed + i);
        }
        for (int i = 0; i < 26; i++) {
            double q = (t * (.03 + .05 * k) + chance(seed, i)) % 1, w = i * 2.39996 + q * 1.4;
            Vec3 a = feet.add(polar(w, r * (1 - q) * .8 + .3, .2 + 1.4 * q * chance(seed, i + 40))), b = feet.add(polar(w + .12, r * Math.max(0, .90 - q) * .8 + .3, .3 + 1.4 * q * chance(seed, i + 40)));
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? Ramp.CRIMSON : Ramp.VOID, Math.sin(Math.PI * q));
            p.streak(a, b, .035);
        }
    }

    /** Despertar, no clique: o ar em volta se abre em lentes, o chao racha e tudo fica preto e vermelho por um instante. */
    public static void awaken(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        slam(p, feet, r * .42, 3, light, t, life * .8, seed);
        Vec3 o = feet.add(0, 1.2, 0);
        for (int i = 0; i < 12; i++) {
            double w = i * Math.TAU / 12 + .2, far = r * (.35 + .35 * chance(seed, i)), tilt = (chance(seed, i + 5) - .35) * .9;
            Vec3 d = polar(w, Math.cos(tilt), Math.sin(tilt));
            wound(p, o.add(d.scale(1.4)), o.add(d.scale(far)), .55, .6, t - .25 * (i % 5), 12 + i % 4, seed + 50 + i);
        }
        if (t < 12) {
            p.ink(Ramp.WHITE, 1, ease(t / 12)).seed(seed);
            p.shaft(feet, feet.add(0, 16, 0), .5 * (1 - t / 12));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 12), o, 2.6, .3);
            p.ink(Ramp.CRIMSON, .85, t / 12).seed(seed + 1);
            p.bubble(o, r * .5 * out(t / 9));
        }
        p.ink(Ramp.CRIMSON, 1, t / 22).seed(seed + 2);
        p.front(feet, r);
        p.ink(Ramp.CRIMSON, .9 * (1 - ease((t - life + 14) / 14)), 0).place(.97).shade(-.2).seed(seed);
        p.floor(Cell.SEAL_DRAW, 0, feet, r * .36 * out(t / 8), t * .02);
        shards(p, o, UP, 40, r * .5, .17, t, 26, seed + 9);
        p.ink(Ramp.CRIMSON);
        p.sparks(o, UP, 1.8, 36, r * .5, t, 20, .045, seed);
    }

    /** Entrada: um brilho quando a lamina aparece. */
    public static void ready(Pen p, Vec3 feet, double t, double life, long seed) {
        double k = t / life;
        if (t < 8) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), feet.add(0, 1.3, 0), .4, .3);
        }
        p.ink(Ramp.CRIMSON, 1, ease(k)).seed(seed);
        p.ring(feet.add(0, .08, 0), X, Z, .4 + 1.7 * out(k), .10 * (1 - k) + .02);
        shards(p, feet.add(0, .6, 0), UP, 8, 1.2, .08, t, 14, seed);
    }
}
