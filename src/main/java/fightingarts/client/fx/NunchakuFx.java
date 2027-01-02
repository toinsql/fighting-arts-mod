package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.function.DoubleFunction;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * Os desenhos do Nunchaku. Perola e aco enquanto e so madeira e vento, e o verde das almas quando os fantasmas respondem.
 * Cada efeito tem um fio branco, a cor, o segundo tom, materia que pega a luz do lugar e pecas pequenas.
 * t = ticks desde o comeco, life = duracao, k = t / life de 0 a 1, light = luz do lugar.
 */
public final class NunchakuFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private NunchakuFx() {}

    private static Ramp main(boolean awake) { return awake ? Ramp.SOUL : Ramp.PEARL; }

    private static Ramp soft(boolean awake) { return awake ? Ramp.PEARL : Ramp.STEEL; }

    // ---------------------------------------------------------------- pecas
    /** Uma alminha: gota que balanca, com dois olhos. way = para onde ela vai. */
    public static void wisp(Pen p, Vec3 at, Vec3 way, double size, boolean awake, double alpha, double gone, long seed) {
        if (alpha <= .02 || gone >= 1) return;
        Vec3 d = way.lengthSqr() < 1e-6 ? UP.scale(-1) : way.normalize(), x = side(d), y = d.cross(x);
        DoubleFunction<Vec3> path = u -> at.subtract(d.scale(size * 3.4 * u * u + size * .2 * u)).add(x.scale(size * .8 * u * Math.sin(p.now * .5 + seed - u * 4))).add(y.scale(size * .6 * u * Math.cos(p.now * .41 + seed - u * 3)));
        p.ink(main(awake), alpha, gone).seed(seed);
        p.tube(Sink.SOLID, Pen.WATER, path, u -> size * (u < .16 ? Math.sqrt(Math.max(0, u / .16)) : Math.pow(1 - (u - .16) / .84, .8)), 12, 7, 0);
        p.ink(main(awake), .5 * alpha, gone);
        p.board(Cell.GLOW, 0, at, size * 2.4, 0);
        // Os olhos ficam do lado de quem ve.
        Vec3 see = p.eye.subtract(at).normalize(), e = side(see.scale(-1)), h = e.cross(see);
        p.ink(Ramp.INK, alpha, gone);
        for (int s = -1; s <= 1; s += 2) p.box(at.add(see.scale(size * 1.02)).add(e.scale(s * size * .36)).add(h.scale(-size * .05)), e.scale(size * .15), h.scale(size * .26), see.scale(size * .06));
    }

    /** Lascas e luzes em volta de um eixo. */
    private static void bits(Pen p, Vec3 o, Vec3 axis, int count, double far, double size, boolean awake, double t, double life, long seed) {
        if (t < 0) return;
        Vec3 n = axis.normalize(), x = side(n), y = n.cross(x);
        for (int i = 0; i < count; i++) {
            double age = t / (life * (.6 + .4 * chance(seed, i + 60)));
            if (age >= 1) continue;
            double w = i * 2.39996, q = .5 + .5 * chance(seed, i);
            Vec3 at = o.add(turn(x, y, w).scale(far * q * out(age))).add(n.scale(far * .6 * q * out(age))).add(0, (awake ? .5 : -.9) * age * age, 0);
            p.ink(i % 4 == 0 ? Ramp.WHITE : i % 2 == 0 ? main(awake) : soft(awake), 1, ease((age - .5) * 2)).seed(seed + i);
            p.board(i % 3 == 0 ? Cell.TWINKLE : Cell.SHARD, i + (int) (t * .6), at, size * (.7 + .6 * q), w + t * .25);
        }
    }

    /** Pedras que saltam do chao e voltam. */
    private static void rocks(Pen p, Vec3 at, double r, int count, double size, double light, double t, double life, long seed) {
        for (int i = 0; i < count; i++) {
            double age = t / (life * (.6 + .4 * chance(seed, i)));
            if (age <= 0 || age >= 1) continue;
            double w = i * 2.39996 + seed, q = .4 + .6 * chance(seed, i + 20), s = size * (.5 + .7 * chance(seed, i + 40)) * (1 - .5 * age);
            Vec3 o = at.add(polar(w, r * q * (.5 + .6 * age), 4.2 * q * (1 + r * .12) * age * (1 - age) + s * .4));
            Vec3 x = polar(t * .3 + i, 1, .4).normalize(), y = side(x), z = x.cross(y);
            p.ink(Ramp.SMOKE).place(light).seed(seed + i);
            p.box(o, x.scale(s), y.scale(s * .8), z.scale(s * .7));
        }
    }

    /** O selo: dois elos presos um no outro dentro de um aro. Deitado no chao, ou no plano x, y. */
    private static void seal(Pen p, Vec3 o, Vec3 x, Vec3 y, double r, double spin, boolean awake, double alpha, double gone, long seed) {
        if (r < .05 || alpha <= .01 || gone >= 1) return;
        Vec3 a = turn(x, y, spin), b = turn(x, y, spin + Math.PI / 2);
        p.ink(main(awake), alpha, gone).seed(seed);
        p.ring(o, a, b, r, r * .07);
        p.ink(soft(awake), alpha, gone).seed(seed + 1);
        p.ring(o, a, b, r * .88, r * .025);
        p.ring(o.add(a.scale(r * .25)), a, b, r * .46, r * .09);
        p.ink(main(awake), alpha, gone).seed(seed + 2);
        p.ring(o.subtract(a.scale(r * .25)), a, b, r * .46, r * .09);
        for (int i = 0; i < 12; i++) {
            Vec3 d = turn(a, b, i * Math.PI / 6);
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(awake), alpha, gone).seed(seed + i);
            p.streak(o.add(d.scale(r * (i % 3 == 0 ? 1.18 : 1.1))), o.add(d.scale(r * .99)), r * .022);
        }
    }

    private static void seal(Pen p, Vec3 floor, double r, double spin, boolean awake, double alpha, double gone, long seed) { seal(p, floor.add(0, .07, 0), X, Z, r, spin, awake, alpha, gone, seed); }

    /** Um arco que ainda esta girando: a cabeca corre e a cauda se apaga. */
    private static void arc(Pen p, Vec3 o, Vec3 x, Vec3 y, double r, double wide, double head, double length, double gone) {
        int n = Math.clamp((int) (length * r * 3.2), 10, 40);
        Rib[] ribs = new Rib[n + 1];
        for (int i = 0; i <= n; i++) {
            double u = (double) i / n, w = head - length * (1 - u), full = Math.pow(u, .7) * Math.min(1, (1 - u) * 9 + .12);
            Vec3 d = turn(x, y, w);
            ribs[i] = new Rib(o.add(d.scale(r - wide * full)), o.add(d.scale(r)), 1, Math.min(1, gone + .55 * (1 - u) * (1 - u)));
        }
        p.wake(ribs);
    }

    /** Uma parede baixa de ar que corre em volta. */
    private static void lip(Pen p, Vec3 feet, double r, double high, double gone) {
        int n = Math.clamp((int) (r * 14), 28, 84);
        Rib[] ribs = new Rib[n + 1];
        for (int i = 0; i <= n; i++) {
            Vec3 d = polar(Math.TAU * i / n, 1, 0);
            ribs[i] = new Rib(feet.add(d.scale(r - high * .25)).add(0, .04, 0), feet.add(d.scale(r + high * .3)).add(0, high * (.8 + .2 * Math.sin(i * 1.9)), 0), 1, gone);
        }
        p.wake(ribs);
    }

    // ---------------------------------------------------------------- cliques
    /** 1 vem da direita, 2 da esquerda e 3 de cima. Curtos: cabem no alcance de verdade. */
    public static void swing(Pen p, Vec3 o, Vec3 look, int n, boolean awake, boolean own, double t, double life, long seed) {
        Vec3 flat = new Vec3(look.x, look.y * .6, look.z).normalize(), across = side(flat), high = across.cross(flat);
        Vec3 ahead = own ? flat.scale(Math.cos(.2)).add(high.scale(Math.sin(.2))) : flat;
        if (own) high = across.cross(ahead);
        double lean = n == 3 ? 1.38 : .36, k = t / life, r = n == 3 ? 2.25 : 1.95, s = n == 2 ? -1 : 1;
        Vec3 x = across.scale(s * Math.cos(lean)).add(high.scale(Math.sin(lean)));
        p.ink(main(awake)).seed(seed);
        p.slash(o, x, ahead, r, -.5, Math.PI + .2, own ? .36 : .28, k);
        p.ink(soft(awake)).seed(seed + 3);
        p.slash(o.add(high.scale(-.08)), x, ahead, r * .8, -.3, Math.PI, .14, k * 1.1);
        p.ink(Ramp.WHITE).seed(seed + 5);
        p.slash(o, x, ahead, r * 1.02, -.3, Math.PI + .1, .05, k * 1.18);
        if (n == 3) {
            // O fantasma cruza por dentro: o mesmo golpe do outro lado.
            Vec3 other = across.scale(-Math.cos(.5)).add(high.scale(-Math.sin(.5)));
            p.ink(Ramp.SOUL, .9).seed(seed + 7);
            p.slash(o, other, ahead, r * .95, -.2, Math.PI, .2, (t - 1.6) / life);
            bits(p, o.add(ahead.scale(1.5)), ahead, 7, .9, .08, true, t - 2, 10, seed);
        }
    }

    // ---------------------------------------------------------------- 1
    /** O moinho: um quarto de cada vez. 0 = direita, 2 = esquerda, 1 e 3 = frente. */
    public static void mill(Pen p, Vec3 feet, Vec3 look, int phase, boolean awake, boolean own, double light, double t, double life, long seed) {
        Vec3 f = flat(look), r = side(f), d = new Vec3(look.x, look.y * .7, look.z).normalize();
        boolean ahead = phase % 2 == 1;
        double k = t / life, gone = ease((k - .35) / .65), head = -.6 + t * 1.5;
        Vec3 o, x, y;
        if (ahead) {
            o = feet.add(0, own ? 1.35 : 1.15, 0).add(d.scale(own ? 1.5 : 1.25));
            x = r.scale(phase == 1 ? 1 : -1);
            y = r.cross(d);
        } else {
            o = feet.add(0, 1.15, 0).add(r.scale(phase == 0 ? .85 : -.85)).add(f.scale(.45));
            x = f;
            y = UP;
        }
        double size = ahead ? 1.15 : 1.25;
        if (own && !ahead) { o = o.add(f.scale(.7)); }
        double see = own ? .6 : 1;
        for (int i = 0; i < 2; i++) {
            p.ink(i == 0 ? main(awake) : soft(awake), see, gone).seed(seed + i);
            arc(p, o, x, y, size * (i == 0 ? 1 : .74), i == 0 ? .36 : .2, head + i * Math.PI, 3.6, gone);
        }
        p.ink(Ramp.WHITE, see, gone * .8).seed(seed + 4);
        arc(p, o, x, y, size * 1.03, .06, head + .1, 2.6, gone);
        if (!own) {
            p.ink(Ramp.STEAM, .5).place(light);
            p.dust(feet.add(f.scale(.8)), .9, 3, .22, t / 12, seed);
        }
        if (ahead) {
            p.ink(soft(awake), .8 * see, ease(t / 7)).seed(seed + 6);
            p.ring(o.add(d.scale(.5 + .12 * t)), x, y, size * (.5 + .07 * t), .10 * (1 - k) + .02, -.5);
        }
    }

    /** Desperto: o corte que se solta do giro e cresce enquanto viaja. */
    public static void disc(Pen p, Vec3 from, Vec3 to, double speed, double small, double big, double span, int phase, boolean awake, double light, double t, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .05) return;
        Vec3 d = way.scale(1 / far), s = side(d), n = s.cross(d);
        double end = far / speed, go = Math.min(t, end), grow = small + (big - small) * Math.min(1, go / span), gone = ease((t - end + 2) / 7), tilt = phase == 0 ? .3 : phase == 2 ? -.3 : .12 * (phase - 2);
        Vec3 o = from.add(d.scale(speed * go)), x = s.scale(Math.cos(tilt)).add(n.scale(Math.sin(tilt)));
        if (gone < 1) {
            p.ink(main(awake), .8, gone).seed(seed);
            p.ring(o, x, d, grow, .16 + .1 * grow);
            for (int i = 0; i < 3; i++) {
                p.ink(i == 0 ? Ramp.WHITE : main(awake), 1, gone).seed(seed + i);
                arc(p, o.add(n.scale(.05 * i)), x, d, grow * (1.06 - .1 * i), .2 + .2 * grow, t * .95 + i * Math.TAU / 3, 1.9, gone);
            }
            p.ink(soft(awake), .6, gone).seed(seed + 8);
            p.ring(o, x, d, grow * .55, .05);
        }
        for (int i = 1; i < 5 && i * 1.4 < far; i++) {
            double age = (t - i * 1.4 / speed) / 9;
            if (age <= 0 || age >= 1) continue;
            p.ink(soft(awake), .7, ease(age)).seed(seed + i);
            p.ring(from.add(d.scale(i * 1.4)), x, d, (small + (big - small) * i * 1.4 / speed / span) * (1 - .1 * age), .07 * (1 - age));
        }
        if (t > end) bits(p, to, d.scale(-1), 8, 1.3, .1, awake, t - end, 9, seed);
    }

    /** Flecha rebatida. */
    public static void deflect(Pen p, Vec3 at, Vec3 way, double t, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        double k = t / 10;
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
        p.board(Cell.BURST_1, frame(Cell.BURST_1, k), at, .6, seed);
        p.ring(at, x, y, .2 + 1.1 * out(k), .14 * (1 - k) + .01, -.4);
        p.ink(Ramp.SPARK);
        p.sparks(at, d, .7, 12, 2.4, t, 9, .02, seed);
    }

    // ---------------------------------------------------------------- 2
    /** O ciclone que anda em volta do jogador. Desperto: cortes deitados saem para todo lado. */
    public static void cyclone(Pen p, Vec3 feet, double radius, boolean awake, boolean own, double light, double t, double stop, long seed) {
        double grow = out(t / 7), gone = ease((t - stop) / 6), spin = t * .62 + t * t * .006;
        if (gone >= 1) return;
        double wide = awake ? 2.5 : 1.75;
        int layers = 7;
        for (int i = 0; i < layers; i++) {
            double h = (double) i / (layers - 1), y = .12 + 2.7 * h * grow, r = (wide * (.62 + .55 * h) + .12 * Math.sin(t * .5 + i)) * grow;
            // Em primeira pessoa o funil abre na altura dos olhos.
            if (own && y > .9 && y < 2.5) continue;
            Vec3 o = feet.add(.10 * Math.sin(t * .3 + i), y, .10 * Math.cos(t * .27 + i));
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? main(awake) : soft(awake), own ? .7 : .95, gone + .08).seed(seed + i);
            arc(p, o, X, Z, r, .46 + .30 * h, spin * (1.15 - .25 * h) + i * 2.1, 4.6, gone);
            p.ink(main(awake), own ? .5 : .85, gone + .1).seed(seed + i + 10);
            arc(p, o.add(0, .07, 0), X, Z, r * 1.08, .26, spin * (1.15 - .25 * h) + i * 2.1 + Math.PI, 2.8, gone);
            p.ink(soft(awake), .75, gone + .15).seed(seed + i + 20);
            arc(p, o.add(0, .14, 0), X, Z, r * .86, .14, spin * 1.3 + i * 2.1 + 2.6, 2.6, gone);
        }
        // O vento de fora mostra ate onde o giro puxa.
        p.ink(main(awake), .55, .25 + .75 * gone).seed(seed + 40);
        p.ring(feet.add(0, .06, 0), X, Z, radius * grow, .10);
        for (int i = 0; i < 22; i++) {
            double q = (t * .055 + chance(seed, i)) % 1, w = i * 2.39996 + spin * .55 + q * 2.2, r = radius * (1 - .72 * q), y = .15 + 2.2 * q * chance(seed, i + 30);
            p.ink(i % 4 == 0 ? Ramp.WHITE : soft(awake), Math.sin(Math.PI * q) * grow * (1 - gone));
            p.streak(feet.add(polar(w - .22, r + .06, y)), feet.add(polar(w, r, y + .04)), .025);
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 3; i++) {
            double c = (t / 13 + i / 3.0) % 1;
            if (t > i * 4 && gone < .5) p.dust(feet, 1.1 + wide * .8, 5, .38, c, seed + i + (int) (t / 13 + i / 3.0) * 7L);
        }
        for (int i = 0; i < (awake ? 5 : 3); i++) {
            double w = spin * .5 + i * Math.TAU / (awake ? 5 : 3);
            if (!own) wisp(p, feet.add(polar(w, wide * 1.05 * grow, .9 + .9 * Math.sin(w * .7 + i))), polar(w + Math.PI / 2, 1, .2), .15, true, grow, gone, seed + i);
        }
        if (!awake) return;
        for (int i = 0; i * 1.7 < stop - 3; i++) {
            double age = (t - 3 - i * 1.7) / 9;
            if (age <= 0 || age >= 1) continue;
            double a = i * 2.39996, tilt = (chance(seed, i + 300) - .5) * .5, far = radius * (.62 + .38 * chance(seed, i + 400));
            Vec3 d = polar(a, 1, 0), s = side(d), x = s.scale(i % 2 == 0 ? 1 : -1).add(0, tilt, 0).normalize();
            Vec3 o = feet.add(0, own ? .55 : .55 + 1.2 * chance(seed, i + 500), 0).add(d.scale(far * .42 * out(age)));
            p.ink(i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? main(true) : soft(true)).seed(seed + i);
            p.slash(o, x, d, far * .62, -.1, Math.PI + .1, .24, age);
        }
    }

    /** Cada tombo do ciclone desperto, um mais perto do centro que o outro. */
    public static void drag(Pen p, Vec3 feet, double radius, int n, double light, double t, double life, long seed) {
        double r = radius * (.74 - .18 * n), k = t / life;
        p.ink(main(true), 1, k).seed(seed);
        p.front(feet, r + 1);
        p.ink(main(true), 1, ease((k - .3) / .7)).seed(seed + 1);
        p.floor(Cell.CRACK_1, 0, feet, r * .9, seed);
        for (int i = 0; i < 10; i++) {
            double age = (t - .15 * i) / 8;
            if (age <= 0 || age >= 1) continue;
            Vec3 at = feet.add(polar(i * Math.TAU / 10 + n, r, 0));
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(true), 1, ease(age)).seed(seed + i);
            p.shaft(at.add(0, 3.2 * (1 - age), 0), at, .10 * (1 - age));
        }
        // O anel fecha em vez de abrir: a forca vai para o meio.
        p.ink(Ramp.WHITE, 1, ease(t / 11)).seed(seed + 2);
        p.ring(feet.add(0, .15, 0), X, Z, r * (1.15 - .75 * out(t / 11)), .35 * (1 - t / 13) + .02, .3);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, r * 1.1, 14, .5, t / 17, seed);
        rocks(p, feet, r, 9, .14, light, t, 15, seed);
    }

    /** O giro solta todo mundo. */
    public static void hurl(Pen p, Vec3 feet, double radius, boolean awake, double light, double t, double life, long seed) {
        double k = t / life;
        for (int i = 0; i < 3; i++) {
            double age = (t - i * 1.3) / 13;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? main(awake) : soft(awake), 1, ease(age)).seed(seed + i);
            p.ring(feet.add(0, .5 + .45 * i, 0), X, Z, (radius + 2) * out(age), .7 * (1 - age) + .03, .2);
        }
        for (int i = 0; i < 9; i++) {
            Vec3 d = polar(i * Math.TAU / 9 + seed, 1, 0);
            p.ink(i % 2 == 0 ? main(awake) : soft(awake)).seed(seed + i);
            p.slash(feet.add(0, .9 + .1 * (i % 3), 0).add(d.scale(radius * .35 * out(k))), side(d), d, radius * .7, .3, Math.PI - .3, .26, k * 1.15);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, radius + 1, 20, .55, t / 19, seed);
        bits(p, feet.add(0, .8, 0), UP, 18, radius, .13, awake, t, 16, seed);
    }

    // ---------------------------------------------------------------- 3
    /** O bastao bate no chao. */
    public static void strike(Pen p, Vec3 at, boolean awake, double light, double t, double life, long seed) {
        double k = t / life;
        if (t < 7) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, t / 7), at.add(0, .25, 0), 1.0, seed);
        }
        p.ink(main(awake), 1, ease((k - .3) / .7)).seed(seed);
        p.floor(Cell.CRACK_0, 0, at, 1.35, seed);
        p.ink(soft(awake), 1, ease(t / 9)).seed(seed + 1);
        p.ring(at.add(0, .12, 0), X, Z, 1.9 * out(t / 9), .22 * (1 - t / 12) + .02, .3);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, 1.3, 9, .36, t / 14, seed);
        rocks(p, at, 1.1, 6, .09, light, t, 12, seed);
    }

    /** O pisao. O anel tem altura e anda na velocidade do dano, entao da para pular por cima. */
    public static void stomp(Pen p, Vec3 feet, double max, double speed, boolean awake, double light, double t, double life, long seed) {
        double r = Math.min(max, .9 + speed * t), run = span(r, max * .72, max), gone = ease(run) * .55 + .45 * ease((t - max / speed) / 5), k = t / life;
        if (gone < 1) {
            p.ink(main(awake), 1, gone).seed(seed);
            lip(p, feet, r, .78 * (1 - .4 * run), gone);
            p.ink(Ramp.WHITE, 1, gone).seed(seed + 1);
            p.ring(feet.add(0, .10, 0), X, Z, r + .12, .16);
            p.ink(soft(awake), .9, Math.min(1, gone + .15)).seed(seed + 2);
            lip(p, feet, r * .78, .4, Math.min(1, gone + .2));
        }
        p.ink(main(awake), 1, Math.min(1, t / (max / speed + 3))).seed(seed + 3);
        p.front(feet, max);
        p.ink(main(awake), 1, ease((k - .35) / .65)).seed(seed + 4);
        p.floor(Cell.CRACK_0, 0, feet, max * .55, seed);
        for (int i = 0; i < 16; i++) {
            double w = i * Math.TAU / 16 + seed, reach = 1 + (i % 4);
            double at = (reach - .9) / speed, age = (t - at) / 13;
            if (age <= 0 || age >= 1 || reach > max) continue;
            p.ink(Ramp.DUSTY).place(light);
            p.board(Sink.SMOKE, i % 2 == 0 ? Cell.DUST_0 : Cell.DUST_1, frame(Cell.DUST_0, age), feet.add(polar(w, reach + .7 * out(age), .25 + .3 * age)), .34 + .22 * out(age), 0);
        }
        if (t < 7) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, t / 7), feet.add(0, .3, 0), max * .28, .2);
        }
        rocks(p, feet, max * .6, 12, .13, light, t, 17, seed);
    }

    /** O pe gigante. fall = tick em que ele chega ao chao. */
    public static void foot(Pen p, Vec3 at, Vec3 ahead, double radius, double fall, double light, double t, double life, long seed) {
        Vec3 f = flat(ahead), s = side(f);
        double after = t - fall, k = Math.clamp(t / fall, 0, 1);
        if (after < 0) {
            // A sombra encolhe ate o tamanho do pe: da para ver onde e sair.
            p.ink(Ramp.INK, .75 * k).seed(seed);
            p.ring(at.add(0, .05, 0), X, Z, radius * (1.25 - .25 * k), radius * (.3 + .6 * k));
            p.ink(main(true), k, .2).seed(seed + 1);
            p.ring(at.add(0, .09, 0), X, Z, radius, .16);
            p.ring(at.add(0, .09, 0), X, Z, radius * (1.9 - .9 * k), .08);
        }
        double high = after < 0 ? 17 * (1 - k * k * k) : 0, squash = after < 0 ? 1 + .12 * k : 1 - .26 * Math.exp(-after * .4) * Math.cos(after * .9);
        double gone = ease((after - 8) / 15), flatOut = 2 - squash;
        if (gone < 1 && t > 1) {
            Vec3 o = at.add(0, high, 0);
            double alpha = .93;
            p.ink(Ramp.SOUL, alpha, gone).seed(seed);
            // Canela em gomos, que vira fumaca la em cima.
            for (int i = 0; i < 6; i++) {
                double y0 = 1.5 + i * 1.5, sway = .18 * Math.sin(t * .25 + i * .7) * i * .3;
                p.ink(i % 2 == 0 ? Ramp.SOUL : Ramp.PEARL, alpha, Math.min(1, gone + Math.max(0, i - 1) * .15)).seed(seed + i);
                p.box(o.add(f.scale(-.75 + sway)).add(0, (y0 + .75) * squash, 0), s.scale((1.25 + .06 * i) * flatOut), UP.scale(.76 * squash), f.scale((1.25 + .06 * i) * flatOut));
            }
            p.ink(Ramp.SOUL, alpha, gone).seed(seed + 9);
            p.box(o.add(f.scale(.25)).add(0, .85 * squash, 0), s.scale(1.42 * flatOut), UP.scale(.75 * squash), f.scale(2.5 * flatOut));
            p.ink(Ramp.WHITE, alpha, gone).seed(seed + 10);
            p.box(o.add(f.scale(.25)).add(0, .14 * squash, 0), s.scale(1.55 * flatOut), UP.scale(.17), f.scale(2.68 * flatOut));
            for (int i = -1; i <= 1; i++) p.box(o.add(f.scale(1.9 * flatOut)).add(s.scale(i * .85 * flatOut)).add(0, 1.1 * squash, 0), s.scale(.3), UP.scale(.55), f.scale(.72));
            if (after < 0) for (int i = 0; i < 12; i++) {
                Vec3 b = o.add(polar(i * Math.TAU / 12, 1.9 + .5 * chance(seed, i), .6));
                p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.SOUL, k);
                p.streak(b.add(0, 4 + 3 * chance(seed, i + 9), 0), b, .05);
            }
        }
        if (after < 0) return;
        p.ink(Ramp.SOUL, 1, Math.min(1, after / 16)).seed(seed);
        p.front(at, radius + 2.5);
        p.ink(Ramp.SOUL, 1, ease((after - 12) / 18)).seed(seed + 1);
        p.floor(Cell.CRACK_1, 0, at, radius * 1.05, seed);
        for (int i = 0; i < 3; i++) {
            double age = (after - i * 1.4) / 15;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? Ramp.SOUL : Ramp.PEARL, 1, ease(age)).seed(seed + i);
            lip(p, at, (radius + 2.5) * out(age), (1.7 - .4 * i) * (1 - age), ease(age));
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, radius + 1.8, 26, .85, after / 24, seed);
        rocks(p, at, radius, 20, .24, light, after, 22, seed);
        for (int i = 0; i < 7; i++) {
            double age = after / (16 + 8 * chance(seed, i));
            if (age < 1) wisp(p, at.add(polar(i * Math.TAU / 7 + age, radius * (.5 + .5 * out(age)), .4 + 3.4 * age)), new Vec3(0, 1, 0), .22, true, 1, ease((age - .5) * 2), seed + i);
        }
    }

    // ---------------------------------------------------------------- 4
    public static void launch(Pen p, Vec3 feet, boolean awake, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.9, 14, .42, t / 16, seed);
        double k = t / 13;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : soft(awake), 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .15 + (.7 + .8 * i) * out(k), 0), X, Z, (1.2 - .2 * i) * (.4 + .8 * out(k)), .18 * (1 - k) + .02, .35);
        }
    }

    /** O rotor em cima da cabeca e o ar que ele empurra. */
    public static void rotor(Pen p, Vec3 hub, double ground, boolean awake, boolean own, double light, double age, long seed) {
        double in = Math.min(1, age / 5), spin = p.now * 1.35;
        Vec3 o = own ? hub.add(0, .35, 0) : hub;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? main(awake) : soft(awake), (own ? .55 : .9) * in, .08).seed(seed + i);
            arc(p, o.add(0, .03 * i, 0), X, Z, .98 - .1 * i, .22 + .08 * i, -spin + i * Math.TAU / 3, 2.3, .1);
        }
        for (int i = 0; i < 3; i++) {
            double c = (p.now * .07 + i / 3.0) % 1;
            if (own) break;
            p.ink(soft(awake), .6 * in * (1 - c), .2 + .7 * c).seed(seed + i + 5);
            p.ring(o.add(0, -.3 - 2.3 * c, 0), X, Z, .8 + .5 * c, .08, .2);
        }
        if (hub.y - ground > 7) return;
        Vec3 floor = new Vec3(hub.x, ground, hub.z);
        for (int i = 0; i < 2; i++) {
            double c = (p.now * .055 + i * .5) % 1;
            p.ink(Ramp.DUSTY, .8 * in).place(light);
            p.dust(floor, 2.1, 5, .28, c, seed + i + (int) (p.now * .055 + i * .5) * 5L);
        }
    }

    public static void landing(Pen p, Vec3 feet, boolean hard, double max, double speed, boolean awake, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, hard ? 2.5 : 1.3, hard ? 16 : 8, .38, t / 17, seed);
        if (hard) stomp(p, feet, max, speed, awake, light, t, life, seed);
    }

    /** Caindo com o bastao para baixo. */
    public static void dive(Pen p, Vec3 tip, Vec3 fall, boolean awake, long seed) {
        Vec3 d = fall.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .16 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : soft(awake), 1, k * .8).seed(seed + i);
            p.ring(tip.subtract(d.scale(.2 + 2.6 * k)), x, y, .25 + .85 * k, .16 * (1 - k) + .02, -.5);
        }
        for (int i = 0; i < 3; i++) {
            Vec3 a = turn(x, y, i * Math.TAU / 3 + p.now * .6).scale(.45);
            p.ink(main(awake), 1, .1).seed(seed + i);
            p.beam(tip.add(a).subtract(d.scale(3.4)), tip.add(a.scale(.3)).add(d.scale(.3)), .09);
        }
    }

    // ---------------------------------------------------------------- 5
    /** O buraco para o outro lado. t corre ate life e ele fecha no fim. */
    public static void portal(Pen p, Vec3 at, double size, double light, double t, double life, long seed) {
        double open = Math.min(1, out(t / 7) * (1 + .18 * Math.sin(Math.min(Math.PI, t / 7 * Math.PI)))), shut = ease((t - life + 7) / 7), r = size * open * (1 - shut);
        if (r < .05) return;
        Vec3 o = at.add(0, .05, 0);
        p.ink(Ramp.INK, 1, 0).shade(-.5).seed(seed);
        p.tube(Sink.GROUND, Pen.SOLID, u -> o.add(0, .005 * u, 0), u -> r * (1 - u), 1, 28, 0);
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.SOUL : i == 1 ? Ramp.PEARL : Ramp.WHITE, 1, .05 * i).seed(seed + i);
            arc(p, o.add(0, .03 + .02 * i, 0), X, Z, r * (1.02 - .24 * i), .30 - .06 * i, -p.now * (.22 + .08 * i) + i * 2, 4.4, .05);
        }
        p.ink(Ramp.SOUL, 1, .1).seed(seed + 5);
        p.ring(o.add(0, .03, 0), X, Z, r * 1.08, .12);
        for (int i = 0; i < 10; i++) {
            double c = (t * .05 + chance(seed, i)) % 1, w = i * 2.39996;
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.SOUL, Math.sin(Math.PI * c) * (1 - shut));
            p.streak(at.add(polar(w, r * (1 - .4 * c), .1 + 1.5 * c)), at.add(polar(w, r * (1 - .45 * c), .4 + 1.7 * c)), .03);
        }
        if (t < 14) {
            p.ink(Ramp.DUSTY).place(light);
            p.dust(at, size * 1.25, 10, .4, t / 14, seed);
            rocks(p, at, size, 10, .15, light, t, 14, seed);
        }
    }

    /**
     * A minhoca. O caminho vai do rabo (0) ate a boca (1).
     * @param open quanto a boca esta aberta, de 0 a 1 @param face para onde a cabeca aponta
     */
    public static void worm(Pen p, DoubleFunction<Vec3> path, Vec3 face, double length, double r, double open, double gone, long seed) {
        if (gone >= 1 || length < .2) return;
        int steps = Math.clamp((int) (length * 5), 12, 64);
        // Gomos: o corpo aperta entre um anel e outro, e uma onda passa por ele quando ela engole.
        p.ink(Ramp.SOUL, 1, gone).seed(seed);
        p.tube(Sink.SOLID, Pen.WATER, path, u -> r * Math.min(1, .15 + 1.25 * Math.sqrt(u)) * (.86 + .14 * Math.abs(Math.sin(u * length * 2.5)) + .10 * Math.max(0, Math.sin(u * 9 - p.now * .45))), steps, 11, 0);
        int rings = Math.max(3, (int) (length * 1.6));
        Vec3 last = path.apply(0);
        for (int i = 1; i <= rings; i++) {
            double u = (double) i / (rings + 1);
            Vec3 o = path.apply(u), d = o.subtract(last);
            last = o;
            if (d.lengthSqr() < 1e-6) continue;
            d = d.normalize();
            Vec3 x = side(d), y = x.cross(d);
            double q = r * Math.min(1, .15 + 1.25 * Math.sqrt(u));
            p.ink(i % 2 == 0 ? Ramp.PEARL : Ramp.WHITE, .95, gone).seed(seed + i);
            p.ring(o, x, y, q * 1.13, q * .16);
            // Uma crista mole nas costas.
            p.ink(Ramp.PEARL, 1, gone).seed(seed + i);
            Vec3 b = o.add(y.scale(q * .85)), tip = o.add(y.scale(q * 1.75)).subtract(d.scale(q * (.9 + .25 * Math.sin(p.now * .4 - i))));
            p.slab(b.add(d.scale(q * .55)), b.subtract(d.scale(q * .45)), tip, tip.add(d.scale(.02)), x);
        }
        head(p, path.apply(1), face, r * 1.16, open, gone, seed);
    }

    /** Cabeca redonda, boca enorme de bicho de pelucia assombrado, dentes e olhos vazios. */
    private static void head(Pen p, Vec3 o, Vec3 face, double r, double open, double gone, long seed) {
        Vec3 f = face.normalize(), s = side(f), h = s.cross(f);
        double a = .12 + .85 * open;
        p.ink(Ramp.SOUL, 1, gone).seed(seed);
        p.tube(Sink.SOLID, Pen.WATER, u -> o.add(f.scale(r * (1.5 * u - .9))), u -> r * 1.12 * Math.sqrt(Math.max(0, Math.sin(Math.PI * Math.clamp(u * .9 + .05, 0, 1)))), 9, 12, 0);
        for (int j = 0; j < 2; j++) {
            // Os dois labios sao meias luas que se abrem.
            double w = j == 0 ? a * .8 : -a, lip = r * (j == 0 ? .92 : .78);
            Vec3 d = f.scale(Math.cos(w)).add(h.scale(Math.sin(w))), up = s.cross(d).scale(j == 0 ? 1 : -1);
            Vec3 root = o.add(f.scale(r * .25)).add(h.scale(r * (j == 0 ? .30 : -.34)));
            p.ink(Ramp.SOUL, 1, gone).seed(seed + j + 1);
            p.tube(Sink.SOLID, Pen.WATER, u -> root.add(d.scale(r * 1.75 * u)).add(up.scale(r * .12 * Math.sin(Math.PI * u))), u -> lip * Math.sqrt(Math.max(.0, 1 - u * u * .96)), 8, 10, 0);
            p.ink(Ramp.INK, 1, gone);
            p.tube(Sink.SOLID, Pen.SOLID, u -> root.add(d.scale(r * 1.5 * u)).subtract(up.scale(r * .30)), u -> r * .66 * Math.sqrt(Math.max(0, 1 - u * u)), 5, 8, 0);
            p.ink(Ramp.WHITE, 1, gone);
            for (int i = 0; i < 7; i++) {
                double c = (i - 3) / 3.0 * 1.25;
                Vec3 at = root.add(d.scale(r * (.35 + 1.25 * Math.cos(c)))).add(s.scale(r * .74 * Math.sin(c))).subtract(up.scale(r * .16));
                p.spike(at, at.subtract(up.scale(r * (i % 2 == 0 ? .62 : .44))).add(f.scale(r * .06)), r * .15);
            }
        }
        for (int i = -1; i <= 1; i += 2) {
            Vec3 e = o.add(f.scale(r * .62)).add(h.scale(r * .98)).add(s.scale(i * r * .56)), out = h.scale(.75).add(s.scale(i * .5)).add(f.scale(.55)).normalize(), ex = side(out), ey = out.cross(ex);
            p.ink(Ramp.INK, 1, gone);
            p.tube(Sink.SOLID, Pen.SOLID, u -> e.add(out.scale(r * (.34 * u - .05))), u -> r * .36 * Math.sqrt(Math.max(0, 1 - u * u)), 4, 9, 0);
            p.ink(Ramp.WHITE, 1, gone);
            p.board(Cell.GLOW, 0, e.add(out.scale(r * .36)), r * .22, 0);
            // Antena com uma luzinha.
            Vec3 base = o.add(h.scale(r * .9)).add(s.scale(i * r * .34)).subtract(f.scale(r * .2));
            double sway = .25 * Math.sin(p.now * .35 + i);
            Vec3 tip = base.add(h.scale(r * 1.3)).subtract(f.scale(r * (1.1 + sway))).add(s.scale(i * r * .5));
            p.ink(Ramp.PEARL, 1, gone);
            p.root(u -> base.lerp(tip, u).add(h.scale(r * .35 * Math.sin(Math.PI * u))), u -> r * .07 * (1.2 - u * .6), 6);
            p.ink(Ramp.WHITE, 1, gone);
            p.board(Cell.GLOW, 0, tip, r * .42, 0);
        }
    }

    /** A queda da minhoca. */
    public static void crash(Pen p, Vec3 at, double radius, double light, double t, double life, long seed) {
        p.ink(Ramp.SOUL, 1, Math.min(1, t / 14)).seed(seed);
        p.front(at, radius + 1.6);
        p.ink(Ramp.SOUL, 1, ease((t - 10) / 16)).seed(seed + 1);
        p.floor(Cell.CRACK_1, 0, at, radius * 1.1, seed);
        for (int i = 0; i < 3; i++) {
            double age = (t - i * 1.3) / 13;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? Ramp.SOUL : Ramp.PEARL, 1, ease(age)).seed(seed + i);
            lip(p, at, (radius + 1.6) * out(age), (1.5 - .4 * i) * (1 - age), ease(age));
        }
        for (int i = 0; i < 10; i++) {
            double age = t / (9 + 5 * chance(seed, i));
            if (age >= 1) continue;
            Vec3 d = polar(i * Math.TAU / 10 + seed, 1, 0), b = at.add(d.scale(radius * (.3 + .5 * chance(seed, i + 9))));
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.SOUL, 1, ease(age)).seed(seed + i);
            p.shaft(b, b.add(d.scale(.9 * out(age))).add(0, 2.8 * out(age), 0), .11 * (1 - age));
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, radius + 1.2, 20, .7, t / 21, seed);
        rocks(p, at, radius, 16, .2, light, t, 20, seed);
    }

    // ---------------------------------------------------------------- 6
    /** O corpo vira fumaca e sobram os outros. */
    public static void vanish(Pen p, Vec3 feet, double light, double t, double life, long seed) {
        double k = t / life;
        if (t < 9) {
            p.ink(Ramp.WHITE, 1, ease(t / 9)).seed(seed);
            p.ring(feet.add(0, .9, 0), p.right, p.up, .3 + 1.9 * out(t / 9), .3 * (1 - t / 9) + .02);
        }
        p.ink(Ramp.STEAM).place(light);
        p.smoke(feet.add(0, .5, 0), 1.1, 1.2, 11, .55, k, seed);
        seal(p, feet, 1.9 * out(t / 9), t * .12, true, .9, ease((k - .35) / .65), seed);
        for (int i = 0; i < 4; i++) {
            double w = i * Math.TAU / 4 + seed, far = 2.1 * out(k);
            wisp(p, feet.add(polar(w + k * 2, far, .8 + .6 * Math.sin(k * 5 + i))), polar(w + k * 2 + 1.1, 1, 0), .16, true, 1, ease((k - .45) / .5), seed + i);
        }
    }

    /** Um clone se desfaz. fooled = um inimigo caiu na mentira. */
    public static void pop(Pen p, Vec3 feet, boolean fooled, double light, double t, double life, long seed) {
        double k = t / life;
        Vec3 o = feet.add(0, 1, 0);
        if (t < 8) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, t / 8), o, fooled ? 1.2 : .8, seed);
            p.ink(Ramp.SOUL, 1, ease(t / 8)).seed(seed);
            p.ring(o, p.right, p.up, .3 + 1.3 * out(t / 8), .2 * (1 - t / 8) + .02);
        }
        p.ink(Ramp.STEAM).place(light);
        p.smoke(feet.add(0, .3, 0), .8, 1.3, 9, .5, k, seed);
        bits(p, o, UP, 9, 1.1, .09, true, t, 14, seed);
        // A alma ri e vai embora.
        wisp(p, o.add(.25 * Math.sin(t * .5), .3 + 1.9 * k, .25 * Math.cos(t * .5)), UP, .2, true, 1, ease((k - .5) * 2), seed);
    }

    // ---------------------------------------------------------------- 7
    private static final double LONG = 5.4, LINKS = 1.7;

    /** Tres pontos do nunchaku gigante num instante: ponta de tras, as duas bocas e a ponta solta. */
    private record Giant(Vec3 tail, Vec3 head, Vec3 mouth, Vec3 end) {
        Giant lerp(Giant o, double k) { return new Giant(tail.lerp(o.tail, k), head.lerp(o.head, k), mouth.lerp(o.mouth, k), end.lerp(o.end, k)); }
    }

    /** Roda em cima do jogador: theta e o angulo, e o bastao solto passa rente ao chao la fora. */
    private static Giant wheel(Vec3 feet, double theta) {
        Vec3 d = polar(theta, 1, 0), late = polar(theta - .34, 1, 0);
        Vec3 tail = feet.add(0, 2.6, 0).subtract(d.scale(.7)), head = feet.add(d.scale(3.7)).add(0, 5.3, 0), mouth = feet.add(late.scale(5.0)).add(0, 4.5, 0);
        return new Giant(tail, head, mouth, feet.add(polar(theta - .5, 9.0, .9)));
    }

    /** No plano da frente: a e o angulo do bastao preso e b o do solto, em radianos a partir do chao a frente. */
    private static Giant overhead(Vec3 feet, Vec3 f, double a, double b, double up) {
        Vec3 da = f.scale(Math.cos(a)).add(0, Math.sin(a), 0), db = f.scale(Math.cos(b)).add(0, Math.sin(b), 0);
        Vec3 tail = feet.add(0, up, 0), head = tail.add(da.scale(LONG)), mouth = head.add(da.add(db).normalize().scale(LINKS));
        return new Giant(tail, head, mouth, mouth.add(db.scale(LONG)));
    }

    private static double smooth(double[][] keys, double t, int c) {
        for (int i = 1; i < keys.length; i++) if (t < keys[i][0]) {
            double k = Math.clamp((t - keys[i - 1][0]) / (keys[i][0] - keys[i - 1][0]), 0, 1);
            return keys[i - 1][c] + (keys[i][c] - keys[i - 1][c]) * (keys[i].length > 3 && keys[i][3] > 0 ? k * k * k : ease(k));
        }
        return keys[keys.length - 1][c];
    }

    /** O angulo da roda: o bastao solto passa na frente do jogador no tick de cada golpe (28, 38 e 48), e e ali que ele corre mais. */
    private static double theta(double t) {
        double x = (Math.clamp(t, 20, 53) - 28) / 10;
        return Math.TAU * x + .5 * Math.sin(Math.TAU * x) + .5;
    }

    private static Giant giant(Vec3 feet, Vec3 f, double t) {
        double heading = Math.atan2(f.z, f.x);
        // Termina atras do jogador, para tombar por cima.
        Giant wheel = wheel(feet, heading + theta(t));
        if (t < 52) return wheel;
        double[][] keys = {{52, 2.0, 3.3}, {57.5, 2.15, 2.9}, {62, .30, -.30, 1}, {64, .36, -.16}, {66, .30, -.28}, {70, .30, -.28}};
        Giant over = overhead(feet, f, smooth(keys, t, 1), smooth(keys, t, 2), 1.8);
        return wheel.lerp(over, ease((t - 52) / 3.5));
    }

    private static DoubleFunction<Vec3> line(Vec3 a, Vec3 b, double wave, double now) {
        Vec3 s = side(b.subtract(a).normalize());
        return u -> a.lerp(b, u).add(s.scale(wave * Math.sin(u * 5 - now * .6)));
    }

    /** Uma curva de quatro pontos. */
    private static DoubleFunction<Vec3> curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        return u -> { double v = 1 - u; return a.scale(v * v * v).add(b.scale(3 * v * v * u)).add(c.scale(3 * v * u * u)).add(d.scale(u * u * u)); };
    }

    /** O pedaco de uma curva entre dois pontos dela. */
    private static DoubleFunction<Vec3> part(DoubleFunction<Vec3> path, double from, double to) { return u -> path.apply(from + (to - from) * u); }

    private static Vec3 heading(DoubleFunction<Vec3> path) { return path.apply(1).subtract(path.apply(.93)); }

    private static void link(Pen p, Vec3 o, Vec3 along, Vec3 wide, double size, double gone, long seed) {
        p.ink(Ramp.PEARL, 1, gone).seed(seed);
        p.tube(Sink.SOLID, Pen.SOLID, u -> o.add(along.scale(Math.cos(u * Math.TAU) * size * .8)).add(wide.scale(Math.sin(u * Math.TAU) * size * .5)), u -> size * .17, 16, 6, 0);
    }

    private static void chain(Pen p, Vec3 a, Vec3 b, double gone, long seed) {
        Vec3 d = b.subtract(a);
        double l = d.length();
        if (l < .1) return;
        d = d.scale(1 / l);
        Vec3 x = side(d), y = x.cross(d);
        int n = 4;
        for (int i = 0; i < n; i++) link(p, a.lerp(b, (i + .5) / n), d, i % 2 == 0 ? x : y, l / n * .86, gone, seed + i);
        p.ink(Ramp.SOUL, .7, gone).seed(seed);
        p.beam(a, b, .30);
    }

    /** O Ultimo Elo inteiro: portais, mordida, as voltas, o tombo e a volta para debaixo da terra. */
    public static void last(Pen p, Vec3 feet, Vec3 ahead, double join, double fall, boolean own, double light, double t, double life, long seed) {
        Vec3 f = flat(ahead), s = side(f);
        Giant first = giant(feet, f, join);
        double r = .72;
        if (t < join + 2) portal(p, feet.add(s.scale(4.2)), 1.3, light, t - 6, 20, seed);
        if (t < join + 2) portal(p, feet.add(s.scale(-4.2)), 1.3, light, t - 6, 20, seed + 1);
        seal(p, feet, 2.6 * out((t - 2) / 10), t * .05, true, .8, ease((t - fall) / 12), seed);
        if (t >= 7 && t < join) {
            // Elas saem do chao, sobem em arco e mordem as pontas da corrente.
            double k = (t - 7) / (join - 7), run = ease(k) * .3 + .7 * k * k;
            Vec3[] meet = {first.head, first.mouth};
            for (int i = 0; i < 2; i++) {
                double side = i == 0 ? -4.2 : 4.2;
                Vec3 hole = feet.add(s.scale(side)).add(0, -.3, 0);
                var path = curve(hole, hole.add(s.scale(side * .3)).add(0, 5, 0), meet[i].add(s.scale(side * .6)).add(0, 3.2, 0), meet[i]);
                double to = .12 + .88 * run, from = Math.max(0, to - .62);
                var body = part(path, from, to);
                worm(p, body, heading(body), LONG, r, k > .9 ? 1 - (k - .9) * 8 : .35 + .6 * k, 0, seed + i);
            }
            double c = out((t - 9) / 6);
            if (c > 0) chain(p, first.head.lerp(first.mouth, .5 - .5 * c), first.head.lerp(first.mouth, .5 + .5 * c), 1 - c, seed);
            return;
        }
        if (t >= join && t < join + 10) {
            Vec3 o = first.head.lerp(first.mouth, .5);
            double k = (t - join) / 10;
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
            p.ring(o, p.right, p.up, .5 + 4.5 * out(k), .6 * (1 - k) + .02);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, k), o, 2.4, .4);
            p.ink(Ramp.SPARK);
            p.sparks(o, UP, 2.4, 26, 5, t - join, 10, .05, seed);
        }
        double rest = fall + 9;
        if (t >= join && t < rest) {
            Giant g = giant(feet, f, t);
            if (t < join + 4) {
                // As pontas que ainda estavam moles viram madeira esticada.
                double k = ease((t - join) / 4);
                g = first.lerp(g, k);
            }
            // O rastro das voltas: a area inteira do bastao solto.
            double fast = t < 53 ? ease((t - 23) / 4) : t < 57.5 ? 0 : 1;
            if (fast > 0 && t < fall + 3) {
                int n = 20;
                for (int layer = 0; layer < 2; layer++) {
                    Rib[] ribs = new Rib[n + 1];
                    for (int i = 0; i <= n; i++) {
                        double u = (double) i / n, back = t - (1 - u) * (t < 53 ? 4.6 : 3.2);
                        Giant b = giant(feet, f, Math.max(join, back));
                        ribs[i] = new Rib(b.end.lerp(b.mouth, layer == 0 ? .95 * u : .16), b.end, fast, .08 + .8 * (1 - u) * (1 - u) + (t > fall ? (t - fall) / 3 : 0));
                    }
                    p.ink(layer == 0 ? Ramp.SOUL : Ramp.WHITE, own ? .6 : .9).seed(seed + layer);
                    p.wake(ribs);
                }
                if (t < 53) {
                    p.ink(Ramp.DUSTY).place(light);
                    for (int i = 0; i < 6; i++) {
                        double back = Math.floor(t) - i, age = (t - back) / 10;
                        if (back < 24 || age >= 1) continue;
                        Vec3 b = giant(feet, f, back).end;
                        p.board(Sink.SMOKE, Cell.DUST_1, frame(Cell.DUST_1, age), new Vec3(b.x, feet.y + .5, b.z), .6 + .5 * out(age), 0);
                    }
                }
            }
            double soft = t > fall ? .12 * Math.exp(-(t - fall) * .3) : .04;
            var held = line(g.tail, g.head, soft, p.now);
            var free = line(g.end, g.mouth, soft, p.now);
            worm(p, held, g.head.subtract(g.tail), LONG, r, .12, 0, seed);
            worm(p, free, g.mouth.subtract(g.end), LONG, r, .12, 0, seed + 1);
            for (Vec3[] e : new Vec3[][]{{g.tail, g.head}, {g.end, g.mouth}}) {
                // Aros de metal: agora elas sao uma arma.
                Vec3 d = e[1].subtract(e[0]).normalize(), x = side(d), y = x.cross(d);
                p.ink(Ramp.STEEL, 1, 0).place(.9);
                for (double u : new double[]{.02, .28, .72}) p.tube(Sink.SOLID, Pen.SOLID, v -> e[0].lerp(e[1], u).add(d.scale(v * .34)), v -> r * 1.16, 1, 12, 0);
            }
            chain(p, g.head.add(g.head.subtract(g.tail).normalize().scale(.6)), g.mouth.add(g.mouth.subtract(g.end).normalize().scale(.6)), 0, seed);
            return;
        }
        if (t < rest) return;
        // O elo quebra. Cada uma mergulha no seu portal.
        Giant g = giant(feet, f, rest);
        double k = Math.clamp((t - rest) / 16, 0, 1);
        Vec3[][] sides = {{g.tail, g.head}, {g.end, g.mouth}};
        for (int i = 0; i < 2; i++) {
            double way = i == 0 ? -1 : 1;
            Vec3 hole = feet.add(f.scale(5 + i * 2.2)).add(s.scale(way * 4));
            portal(p, hole, 1.3, light, t - rest, life - rest, seed + i);
            Vec3 a = sides[i][0], b = sides[i][1];
            var up = curve(b, b.add(b.subtract(a).normalize().scale(1.5)).add(0, 2.6, 0), hole.add(0, 5.2, 0), hole.add(0, -5.5, 0));
            // O corpo comeca esticado e vai sendo puxado para dentro da curva.
            double run = k * k * 1.55, body = .55;
            DoubleFunction<Vec3> path = u -> {
                double at = run - body * (1 - u);
                return at <= 0 ? b.lerp(a, Math.min(1, -at / body)) : up.apply(Math.min(1, at));
            };
            worm(p, path, heading(path), LONG, r, .5 * Math.sin(Math.PI * Math.min(1, k * 2)), ease((k - .8) / .2), seed + i);
        }
        Vec3 mid = g.head.lerp(g.mouth, .5);
        for (int i = 0; i < 4; i++) {
            double age = (t - rest) / 13;
            if (age >= 1) break;
            link(p, mid.add(polar(i * 1.6 + seed, 1.6 * age, .4 + 2.6 * age - 4.4 * age * age)), turn(X, UP, t * .4 + i), Z, .42, ease((age - .5) * 2), seed + i);
        }
        bits(p, mid, UP, 16, 2.4, .14, true, t - rest, 14, seed);
    }

    /** O tombo do nunchaku gigante. */
    public static void lastCrash(Pen p, Vec3 at, Vec3 ahead, double radius, double light, double t, double life, long seed) {
        Vec3 f = flat(ahead), s = side(f);
        p.ink(Ramp.SOUL, 1, Math.min(1, t / 20)).seed(seed);
        p.front(at, radius + 4);
        p.ink(Ramp.SOUL, 1, ease((t - 22) / 26)).seed(seed + 1);
        p.floor(Cell.CRACK_1, 0, at, radius * 1.15, seed);
        p.floor(Cell.CRACK_0, 0, at.add(f.scale(3.2)), radius * .8, seed + 2);
        p.floor(Cell.CRACK_0, 0, at.subtract(f.scale(3)), radius * .7, seed + 4);
        for (int i = 0; i < 4; i++) {
            double age = (t - i * 1.6) / 19;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i % 2 == 1 ? Ramp.SOUL : Ramp.PEARL, 1, ease(age)).seed(seed + i);
            lip(p, at, (radius + 4) * out(age), (3.0 - .5 * i) * (1 - age), ease(age));
        }
        // A parede de terra que o bastao levanta dos dois lados.
        for (int i = -5; i <= 5; i++) for (int q = -1; q <= 1; q += 2) {
            double age = (t - Math.abs(i) * .35) / (14 + 5 * chance(seed, i + 20));
            if (age <= 0 || age >= 1) continue;
            Vec3 b = at.add(f.scale(i * 1.05)).add(s.scale(q * (.7 + 1.5 * out(age))));
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.SOUL, 1, ease(age)).seed(seed + i * q);
            p.shaft(b, b.add(s.scale(q * .9)).add(0, (4.6 - .45 * Math.abs(i)) * out(age), 0), .2 * (1 - age));
        }
        if (t < 13) {
            p.ink(Ramp.WHITE, 1, ease(t / 13)).seed(seed);
            p.shaft(at, at.add(0, 18, 0), .8 * (1 - t / 13));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 13), at.add(0, 1, 0), 4.2, .3);
            p.ink(Ramp.SOUL, .8, t / 13).seed(seed);
            p.bubble(at.add(0, .5, 0), radius * 1.1 * out(t / 9));
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, radius + 3, 34, 1.15, t / 32, seed);
        rocks(p, at, radius * 1.2, 30, .32, light, t, 30, seed);
        p.ink(Ramp.SPARK);
        p.sparks(at.add(0, .5, 0), UP, 1.4, 34, radius * 1.3, t, 18, .05, seed);
        for (int i = 0; i < 12; i++) {
            double age = (t - 3) / (24 + 16 * chance(seed, i));
            if (age > 0 && age < 1) wisp(p, at.add(polar(i * 2.39996 + age * 1.5, radius * (.3 + .7 * chance(seed, i + 5)), .3 + 5.5 * age)), new Vec3(Math.sin(i + t * .2) * .3, 1, 0), .24, true, 1, ease((age - .5) * 2), seed + i);
        }
    }

    // ---------------------------------------------------------------- ecos, entrada e despertar
    /** Um eco que repete o golpe. O corpo do fantasma vem de NunchakuGhost; aqui fica o corte e o estalo. */
    public static void echo(Pen p, Vec3 from, Vec3 to, int n, double t, double hit, double life, long seed) {
        Vec3 d = flat(to.subtract(from)), s = side(d), o = from.add(0, 1.15, 0);
        p.ink(Ramp.SOUL).seed(seed);
        p.slash(o, s.scale(n % 2 == 0 ? .9 : -.9).add(0, .4, 0), d, 1.9, -.2, Math.PI + .1, .3, (t - hit + 1.2) / 8);
        if (t < hit) return;
        Vec3 at = to.add(0, 1, 0);
        double k = (t - hit) / 8;
        if (k < 1) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_0, frame(Cell.BURST_0, k), at, .75, seed);
        }
        bits(p, at, d, 6, 1, .09, true, t - hit, 10, seed);
    }

    /** Carga do despertar: as almas fecham o cerco, cada vez mais rapido. */
    public static void gather(Pen p, Vec3 feet, double r, double t, double life, long seed) {
        double k = t / life;
        seal(p, feet, r * .36 * (.5 + .5 * out(k)), -t * (.03 + .05 * k), true, Math.min(1, t / 6), 0, seed);
        p.ink(Ramp.SOUL, Math.min(1, t / 5), .15).seed(seed + 1);
        p.ring(feet.add(0, .08, 0), X, Z, r * (1 - .25 * k), .06 + .10 * k);
        for (int i = 0; i < 26; i++) {
            double q = (t * (.03 + .05 * k) + chance(seed, i)) % 1, w = i * 2.39996 + q * 1.6;
            Vec3 a = feet.add(polar(w, r * (1 - q) + .3, .2 + 1.6 * q * chance(seed, i + 40))), b = feet.add(polar(w + .12, r * Math.max(0, .92 - q) + .3, .3 + 1.7 * q * chance(seed, i + 40)));
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.SOUL, Math.sin(Math.PI * q) * k);
            p.streak(a, b, .035);
        }
        for (int i = 0; i < 6; i++) {
            double w = i * Math.TAU / 6 + t * (.06 + .09 * k), far = 2.6 - 1.2 * k;
            wisp(p, feet.add(polar(w, far, 1.1 + .6 * Math.sin(t * .13 + i * 2))), polar(w + Math.PI / 2, 1, .15), .19, true, Math.min(1, (t - i * 3) / 6), 0, seed + i);
        }
    }

    public static void awaken(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        stomp(p, feet, r * .85, .95, true, light, t, life, seed);
        seal(p, feet, r * .55 * (.5 + .5 * out(t / 8)), t * .03, true, 1, ease((t - 14) / 22), seed);
        if (t < 13) {
            p.ink(Ramp.WHITE, 1, ease(t / 13)).seed(seed);
            p.shaft(feet, feet.add(0, 15, 0), .6 * (1 - t / 13));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 13), feet.add(0, 1.1, 0), 2.6, .3);
            p.ink(Ramp.SOUL, .8, t / 13).seed(seed);
            p.bubble(feet.add(0, 1, 0), r * .7 * out(t / 9));
        }
        for (int i = 0; i < 9; i++) {
            double k = t / (26 + 12 * chance(seed, i));
            if (k < 1) wisp(p, feet.add(polar(i * Math.TAU / 9 + k * 2.4, .7 + 3.2 * out(k), .8 + 3.6 * k)), polar(i * Math.TAU / 9 + k * 2.4 + 1.2, 1, .8), .22, true, 1, ease((k - .55) * 2.2), seed + i);
        }
    }

    public static void ready(Pen p, Vec3 feet, double t, double life, long seed) {
        double k = t / life;
        if (t < 8) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), feet.add(0, 1.3, 0), .4, .3);
        }
        seal(p, feet, .5 + .9 * out(k), t * .1, false, 1, ease(k), seed);
        bits(p, feet.add(0, .6, 0), UP, 6, 1.2, .10, false, t, 14, seed);
    }

    /** As almas guardadas giram em volta do dono. */
    public static void echoes(Pen p, Vec3 feet, int count, boolean awake, double partialLife, long seed) {
        for (int i = 0; i < count; i++) {
            double w = p.now * .11 + i * Math.TAU / Math.max(1, count) + seed;
            Vec3 at = feet.add(polar(w, .78, 1.25 + .28 * Math.sin(p.now * .09 + i * 2)));
            wisp(p, at, polar(w + Math.PI / 2, 1, .12 * Math.cos(p.now * .09 + i * 2)), .105, true, .95, 0, seed + i);
        }
    }

    /** Fica ligada enquanto desperto: nevoa baixa e luzes que sobem. */
    public static void aura(Pen p, Vec3 feet, double light, long seed) {
        for (int i = 0; i < 6; i++) {
            double turn = p.now * .022 + i / 6.0, k = turn % 1, w = i * 2.4 + Math.floor(turn) * 1.7;
            p.ink(i % 2 == 0 ? Ramp.SOUL : Ramp.STEAM, .5 * Math.sin(Math.PI * k), .2 * k).place(Math.max(.5, light)).seed(seed + i);
            p.board(Sink.SMOKE, Cell.DUST_0, frame(Cell.DUST_0, k), feet.add(polar(w, .45 + .4 * k, .16)), .26 + .12 * k, 0);
        }
        for (int i = 0; i < 5; i++) {
            double k = (p.now * .017 + i * .2) % 1;
            p.ink(i % 2 == 0 ? Ramp.SOUL : Ramp.WHITE, Math.sin(Math.PI * k)).seed(seed + i);
            p.board(Cell.GLOW, 0, feet.add(polar(i * 1.9 + p.now * .02, .6, .2 + 1.8 * k)), .07, 0);
        }
    }

    /** O dono enxerga quais corpos sao falsos. */
    public static void mark(Pen p, Vec3 head, long seed) { wisp(p, head.add(0, .55 + .05 * Math.sin(p.now * .15 + seed), 0), UP.scale(-1), .07, true, .9, 0, seed); }
}
