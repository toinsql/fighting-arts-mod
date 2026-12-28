package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * Os desenhos. Regra de cada efeito: um miolo branco fino, uma camada na cor do estilo, uma camada no segundo tom, materia
 * que reage a luz do lugar (fumaca ou poeira) e pecas pequenas que voam. Tudo some com gone (dissolve), nunca some de uma vez.
 * t = ticks desde o comeco, life = duracao, k = t / life de 0 a 1, light = luz do lugar.
 */
public final class SondaFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
    /** Perfil • o simbolo do estilo no chao e na carga. Os nomes estao em Cell. */
    private static final Cell SIGN = Cell.SEAL_TIDE;
    /** Perfil • a peca pequena que voa (LEAF, PETAL, FEATHER, SHARD, ROCK, THORN, DROP, SNOW, NOTE). */
    private static final Cell BIT = Cell.DROP;

    private SondaFx() {}

    /** Cor principal e segundo tom, normal e desperto. As cores estao em Ramp. */
    private static Ramp main(boolean awake) { return awake ? Ramp.WATER : Ramp.STORM; }

    private static Ramp soft(boolean awake) { return awake ? Ramp.STORM : Ramp.FOAM; }

    /** Pecas do simbolo espalhadas em volta de um eixo. */
    private static void bits(Pen p, Vec3 o, Vec3 axis, int count, double far, double size, boolean awake, double t, double life, long seed) {
        if (t < 0) return;
        Vec3 n = axis.normalize(), x = side(n), y = n.cross(x);
        for (int i = 0; i < count; i++) {
            double age = t / (life * (.6 + .4 * chance(seed, i + 60)));
            if (age >= 1) continue;
            double w = i * 2.39996, q = .5 + .5 * chance(seed, i);
            Vec3 at = o.add(turn(x, y, w).scale(far * q * out(age))).add(n.scale(far * .6 * q * out(age))).add(0, -.9 * age * age, 0);
            p.ink(i % 4 == 0 ? Ramp.WHITE : i % 2 == 0 ? main(awake) : soft(awake), 1, ease((age - .5) * 2)).seed(seed + i);
            p.board(BIT, i + (int) (t * .6), at, size * (.7 + .6 * q), w + t * .25);
        }
    }

    /** Os tres golpes: 1 da direita para a esquerda, 2 da esquerda para a direita, 3 de cima para baixo. Confira o lado com o clipe. */
    public static void swing(Pen p, Vec3 o, Vec3 look, int n, boolean awake, boolean own, double t, double life, long seed) {
        Vec3 flat = new Vec3(look.x, look.y * .5, look.z).normalize(), across = side(flat), high = across.cross(flat);
        // Na altura dos olhos o corte viraria uma linha. Em primeira pessoa ele nasce baixo e sobe.
        Vec3 ahead = own ? flat.scale(Math.cos(.24)).add(high.scale(Math.sin(.24))) : flat;
        if (own) high = across.cross(ahead);
        double lean = n == 3 ? .18 : .06, k = t / life, r = 2.55;
        if (n == 1 || n == 3) {
            Vec3 tip = o.add(flat.scale((n == 1 ? 3 : 4.4)*out(k*2)));
            p.ink(main(awake), .85, k).seed(seed);
            p.streak(o,tip,.09);
            p.ring(tip,across,high,.15+.46*k,.038);
            bits(p,tip,flat,6,.48,.09,awake,t,life,seed);
            return;
        }
        Vec3 x = across.scale((n == 2 ? -1 : 1) * Math.cos(lean)).add(high.scale(Math.sin(lean)));
        p.ink(main(awake)).seed(seed);
        p.slash(o, x, ahead, r, -.25, Math.PI + .1, own ? .46 : .32, k);
        p.ink(soft(awake)).seed(seed + 3);
        p.slash(o, x, ahead, r * .86, -.10, Math.PI, .16, k * 1.05);
        p.ink(Ramp.WHITE).seed(seed + 5);
        p.slash(o, x, ahead, r * 1.02, -.15, Math.PI, .05, k * 1.14);
        if (n == 3) bits(p, o.add(ahead.scale(1.8)), ahead, 7, 1.1, .09, awake, t - 2, 10, seed);
    }

    /** Tecla 1: crescente que atravessa o campo e deixa fumaca. */
    public static void wave(Pen p, Vec3 from, Vec3 to, double wide, double speed, boolean awake, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .2) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d), o = from.add(way.scale(Math.min(1, t * speed / far)));
        double end = far / speed, fade = ease((t - end) / 5), grow = .45 + .55 * out(t / 3), tilt = .22 * (chance(seed, 1) < .5 ? -1 : 1);
        Vec3 s = x.scale(Math.cos(tilt)).add(y.scale(Math.sin(tilt)));
        if (fade < 1) for (int layer = 0; layer < 3; layer++) {
            int n = 18;
            Rib[] ribs = new Rib[n + 1];
            for (int i = 0; i <= n; i++) {
                double u = (double) i / n * 2 - 1, bow = 1 - u * u, deep = (layer == 2 ? .22 : .85 + .35 * layer) * (.12 + bow);
                Vec3 edge = o.add(s.scale(u * wide * grow)).add(d.scale(.95 * bow * grow - .55 - layer * .32));
                ribs[i] = new Rib(edge.subtract(d.scale(deep)), edge, 1, fade + .18 * layer * (1 - bow));
            }
            p.ink(layer == 2 ? Ramp.WHITE : layer == 0 ? main(awake) : soft(awake), layer == 1 ? .8 : 1).seed(seed + layer);
            p.wake(ribs);
        }
        for (int i = 0; i < 9 && i * 1.7 <= far; i++) {
            double age = (t - i) / 17;
            if (age <= 0 || age >= 1) continue;
            Vec3 at = from.add(d.scale(i * 1.7 + .3));
            p.ink(Ramp.SMOKE).place(light);
            p.smoke(at.add(0, -.35, 0), wide * .7, .55, 4, .55, age, seed + i);
            bits(p, at, d, 2, 1.0, .09, awake, t - i, 14, seed + i * 17);
        }
        if (t > end && t < end + 7) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, (t - end) / 7), to, .9, seed);
            p.ink(Ramp.SPARK);
            p.sparks(to, d.scale(-1), 1.2, 14, 2.6, t - end, 9, .022, seed);
        }
    }

    /** Tecla 2, carga: o simbolo se escreve no ar e tudo em volta e puxado para o meio. */
    public static void charge(Pen p, Vec3 o, Vec3 look, boolean awake, double t, double life, long seed) {
        Vec3 d = look.normalize(), x = side(d), y = x.cross(d);
        double grow = out(t / 7), pull = in(span(t, 7, 11)), r = (awake ? 1.7 : 1.35) * (.55 + .45 * grow) * (1 - .22 * pull), spin = t * .10;
        p.ink(main(awake), Math.min(1, grow * 1.2), 1 - Math.min(1, t / 6)).shade(-.22).seed(seed);
        p.plane(Sink.LIGHT, SIGN, 0, o, turn(x, y, spin).scale(r), turn(x, y, spin + Math.PI / 2).scale(r));
        p.ink(soft(awake)).seed(seed + 1);
        p.ring(o, x, y, r * 1.04, .035 + .05 * pull);
        for (int i = 0; i < 16; i++) {
            double q = (t * .16 + chance(seed, i)) % 1;
            Vec3 way = turn(x, y, i * 2.39996);
            p.ink(i % 3 == 0 ? Ramp.WHITE : soft(awake), Math.min(1, t / 3) * (1 - q));
            p.streak(o.add(way.scale(r * (1.7 - 1.5 * q))), o.add(way.scale(r * (1.5 - 1.5 * q))), .022);
        }
    }

    /** Tecla 2, golpe: feixe com tres fios que giram em volta e aneis de ar. */
    public static void thrust(Pen p, Vec3 from, Vec3 to, boolean awake, boolean own, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .3) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d), start = own ? from.add(d.scale(.9)) : from;
        double k = t / life, burn = ease((t - 3) / (life - 3)), head = out(t / 3.4), size = awake ? 1.35 : 1;
        p.ink(main(awake), 1, burn).seed(seed);
        p.beam(start, from.add(d.scale(far * head)), .42 * size * (1 - .55 * k));
        p.ink(Ramp.WHITE, 1, burn * .9).seed(seed + 1);
        p.beam(start, from.add(d.scale(far * head)), .17 * size * (1 - .4 * k));
        for (int i = 0; i < 3; i++) {
            int n = Math.clamp((int) (far * 2.6), 12, 44);
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n * head, w = u * far * .85 + i * Math.TAU / 3 - t * .5, r = size * (.34 + .75 * u * (1 - .3 * u)) * (.8 + .5 * out(k));
                Vec3 o = from.add(d.scale(far * u)), s = turn(x, y, w);
                ribs[j] = new Rib(o.add(s.scale(r * .72)), o.add(s.scale(r)), Math.min(1, u * 6), burn + .25 * (1 - u));
            }
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? main(awake) : soft(awake)).seed(seed + i * 7);
            p.wake(ribs);
        }
        for (int i = 0; i < (int) (far / 2.6); i++) {
            double age = (t - .6 - i * .45) / 9;
            if (age <= 0 || age >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : soft(awake), 1, ease(age)).seed(seed + i);
            p.ring(from.add(d.scale(2.2 + i * 2.6)), x, y, size * (.35 + 1.35 * out(age)), .26 * (1 - age) + .02, -.55 * (1 - age));
        }
        bits(p, from.add(d.scale(1.9)), d, 20, 2.4, .13, awake, t, 14, seed);
        if (t < 8) {
            p.ink(Ramp.WHITE).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 8), to.subtract(d.scale(.3)), 1.25 * size, seed);
        }
        p.ink(Ramp.SMOKE).place(light);
        for (int i = 0; i < 4; i++) p.smoke(from.add(d.scale(far * (.2 + .25 * i))), .7 * size, .5, 4, .42, (t - 1.5 - i * .5) / 15, seed + i);
    }

    /** Tecla 3: o chao racha e tudo sobe. O raio e o mesmo do dano. */
    public static void blast(Pen p, Vec3 feet, double r, boolean awake, double light, double t, double life, long seed) {
        double k = t / life;
        p.ink(main(awake), 1, ease((k - .4) / .6)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet, r * .75, seed);
        p.ink(main(awake), 1, k).seed(seed + 1);
        p.front(feet, r);
        p.ink(Ramp.SMOKE).place(light);
        p.dust(feet, r * .8, 16, .55, t / 20, seed);
        for (int i = 0; i < 3; i++) {
            double age = (t - i * 1.6) / 14;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? main(awake) : soft(awake), 1, ease(age)).seed(seed + i);
            p.ring(feet.add(0, .25 + .4 * i, 0), X, Z, r * out(age), .5 * (1 - age) + .03, .25);
        }
        for (int i = 0; i < 12; i++) {
            double age = (t - 1) / (9 + 5 * chance(seed, i));
            if (age <= 0 || age >= 1) continue;
            Vec3 d = polar(i * Math.TAU / 12 + seed, 1, 0), at = feet.add(d.scale(r * (.35 + .5 * chance(seed, i + 9))));
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(awake), 1, ease(age)).seed(seed + i);
            p.shaft(at, at.add(d.scale(.5)).add(0, 2.6 * out(age), 0), .09 * (1 - age));
        }
        bits(p, feet.add(0, .3, 0), UP, 18, r * .8, .13, awake, t, 18, seed);
    }

    /** Tecla 4, saida do chao. */
    public static void launch(Pen p, Vec3 feet, boolean awake, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.5, 12, .42, t / 16, seed);
        double k = t / 13;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : soft(awake), 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .15 + (.8 + 1.1 * i) * out(k), 0), X, Z, (.85 - .2 * i) * (.4 + .6 * out(k)), .15 * (1 - k) + .02, .35);
        }
        bits(p, feet.add(0, .5, 0), UP, 6, 1.2, .10, awake, t, 14, seed);
    }

    /** Tecla 4, chegada. hard = mergulho. */
    public static void landing(Pen p, Vec3 feet, boolean hard, boolean awake, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, hard ? 2.5 : 1.5, hard ? 16 : 9, .40, t / 17, seed);
        if (hard) blast(p, feet, 3.4, awake, light, t, life, seed);
    }

    /** Caindo com a ponta para baixo. */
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

    /** Tecla 5: cada golpe da rajada e um corte grande, um para cada lado, e o ultimo e um tombo de cima. */
    public static void flurry(Pen p, Vec3 feet, Vec3 way, int n, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, 1.15, 0);
        swing(p, o, way, n == 3 ? 3 : n % 2 + 1, true, false, t, life, seed);
        Vec3 d = flat(way), hit = feet.add(d.scale(2.2));
        p.ink(Ramp.SMOKE).place(light);
        p.dust(hit, 1.4, 6, .4, t / 14, seed);
        if (n < 3) return;
        p.ink(main(true), 1, ease((t - 4) / 12)).seed(seed);
        p.floor(Cell.CRACK_1, 0, hit, 2.4, seed);
        p.ink(Ramp.WHITE, 1, ease(t / 10)).seed(seed + 1);
        p.ring(hit.add(0, .2, 0), X, Z, 3.2 * out(t / 10), .4 * (1 - t / 18) + .02, .25);
        bits(p, hit, UP, 16, 2.4, .14, true, t, 16, seed);
    }

    /** Tecla 6: ondas calmas que saem do jogador. */
    public static void chant(Pen p, Vec3 feet, double r, double t, double life, long seed) {
        double k = t / life;
        for (int i = 0; i < 3; i++) {
            double far = r * out((t - i * 1.6) / life);
            if (far < .2) continue;
            p.ink(i == 1 ? main(true) : soft(true), .9, ease((k - .35) / .65)).seed(seed + i);
            p.ring(feet.add(0, .4 + .32 * i, 0), X, Z, far, .16 * (1 - k) + .03);
        }
        p.ink(main(true), .8, ease((k - .3) / .7)).place(.97).shade(-.22).seed(seed);
        p.floor(SIGN, 0, feet, .6 + r * .5 * out(k), t * .03);
        for (int i = 0; i < 18; i++) {
            double w = i * 2.39996 + seed, q = .35 + .65 * chance(seed, i);
            p.ink(i % 4 == 0 ? Ramp.WHITE : soft(true), 1, ease((k - .4) / .6)).seed(seed + i);
            p.board(BIT, i, feet.add(polar(w + t * .03, r * out(k) * q, .7 + 1.5 * chance(seed, i + 30) + .2 * Math.sin(t * .3 + i))), .14, .3 * Math.sin(t * .25 + i));
        }
    }

    /** Tecla 7 e despertar, carga: tudo corre para o jogador e o chao marca ate onde vai pegar. */
    public static void gather(Pen p, Vec3 feet, double r, double t, double life, long seed) {
        double k = t / life;
        p.ink(main(true), .9 * Math.min(1, t / 5), 0).place(.97).shade(-.2).seed(seed);
        p.floor(SIGN, 0, feet, r * .5 * (.6 + .4 * out(k)), -t * .06);
        p.ink(soft(true), Math.min(1, t / 5), .1).seed(seed + 1);
        p.ring(feet.add(0, .08, 0), X, Z, r, .10 + .12 * k);
        for (int i = 0; i < 30; i++) {
            double q = (t * (.05 + .05 * k) + chance(seed, i)) % 1, w = i * 2.39996 + q * 1.4;
            Vec3 a = feet.add(polar(w, r * (1 - q) + .3, .2 + 1.6 * q * chance(seed, i + 40))), b = feet.add(polar(w + .10, r * Math.max(0, .90 - q) + .3, .3 + 1.7 * q * chance(seed, i + 40)));
            p.ink(i % 3 == 0 ? Ramp.WHITE : main(true), Math.sin(Math.PI * q));
            p.streak(a, b, .04);
        }
        p.ink(main(true), .5 + .5 * k).seed(seed);
        p.board(Cell.GLOW, 0, feet.add(0, 1.1, 0), .5 + 1.2 * in(k), 0);
    }

    /** Tecla 7 e despertar, estouro. */
    public static void finish(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        blast(p, feet, r, true, light, t, life, seed);
        if (t < 12) {
            p.ink(Ramp.WHITE, 1, ease(t / 12)).seed(seed);
            p.shaft(feet, feet.add(0, 14, 0), .55 * (1 - t / 12));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 12), feet.add(0, 1.1, 0), 2.6, .3);
            p.ink(main(true), .8, t / 12).seed(seed);
            p.bubble(feet.add(0, 1, 0), r * out(t / 9));
        }
        p.ink(Ramp.SPARK);
        p.sparks(feet.add(0, .5, 0), UP, 1.4, 34, r * .8, t, 18, .04, seed);
    }

    public static void reveal(Pen p, Vec3 feet, double t, double life, long seed) {
        double k = t/life;
        p.ink(main(true), .83, ease(k)).seed(seed);
        p.floor(SIGN,0,feet.add(0,.06,0),3.8+out(k),t*.018);
        for (int i=0; i<3; i++) {
            double age = (t-i*3)/20;
            if (age > 0 && age < 1) {
                p.ink(i==1 ? soft(true) : main(true),.7,ease(age));
                p.ring(feet.add(0,.08+.26*i,0),X,Z,.4+out(age)*5,.13*(1-age)+.018);
            }
        }
        bits(p,feet.add(0,.6,0),UP,28,3.6,.21,true,t,life,seed);
    }

    /** Entrada: um brilho quando a arma fica pronta. */
    public static void ready(Pen p, Vec3 feet, double t, double life, long seed) {
        double k = t / life;
        if (t < 8) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), feet.add(0, 1.3, 0), .4, .3);
        }
        p.ink(main(false), 1, ease(k)).seed(seed);
        p.ring(feet.add(0, .08, 0), X, Z, .4 + 1.7 * out(k), .10 * (1 - k) + .02);
        bits(p, feet.add(0, .6, 0), UP, 6, 1.2, .10, false, t, 14, seed);
    }

    /** Fica ligada enquanto desperto. Discreta: nao pode tapar o jogador. */
    public static void aura(Pen p, Vec3 feet, double light, long seed) {
        for (int i = 0; i < 5; i++) {
            double turn = p.now * .022 + i * .2, k = turn % 1, w = i * 2.4 + Math.floor(turn) * 1.7;
            p.ink(Ramp.SMOKE, .5 * Math.sin(Math.PI * k), .2 * k).place(light).seed(seed + i);
            p.board(Sink.SMOKE, Cell.DUST_0, frame(Cell.DUST_0, k), feet.add(polar(w, .45 + .35 * k, .16)), .24 + .12 * k, 0);
        }
        for (int i = 0; i < 4; i++) {
            double k = (p.now * .017 + i * .25) % 1;
            p.ink(i % 2 == 0 ? main(true) : Ramp.WHITE, Math.sin(Math.PI * k)).seed(seed + i);
            p.board(BIT, i, feet.add(polar(i * 1.9 + p.now * .02, .62, .2 + 1.6 * k)), .06, k * 3);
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
