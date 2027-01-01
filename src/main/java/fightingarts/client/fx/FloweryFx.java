package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * O brilho do Flowery: petalas, confete, poeira de papelao e riscos de velocidade. As pecas de papelao moram em PaperStage.
 * Cada efeito tem um miolo branco fino, uma camada dourada, uma creme, materia que pega a luz do lugar e pecas que voam.
 * t = ticks desde o comeco, life = duracao, k = t / life de 0 a 1, light = luz do lugar.
 */
public final class FloweryFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
    private static final Cell SIGN = Cell.SEAL_COMPASS, BIT = Cell.PETAL;
    /** O confete usa as cores do elenco inteiro. */
    private static final Ramp[] PARTY = {Ramp.CRIMSON, Ramp.FIRE, Ramp.SPARK, Ramp.WIND, Ramp.JADE, Ramp.GUARD, Ramp.THUNDER};

    private FloweryFx() {}

    private static Ramp main(boolean awake) { return awake ? Ramp.SPARK : Ramp.GOLD; }

    private static Ramp soft(boolean awake) { return Ramp.WEB; }

    private static Ramp party(int i) { return PARTY[Math.floorMod(i, PARTY.length)]; }

    /** Petalas que saem de um ponto, param no ar e caem rodando. party = confete colorido. */
    public static void petals(Pen p, Vec3 o, Vec3 axis, int count, double far, double size, boolean party, double t, double life, long seed) {
        if (t < 0) return;
        Vec3 n = axis.lengthSqr() < 1e-6 ? UP : axis.normalize(), x = side(n), y = n.cross(x);
        for (int i = 0; i < count; i++) {
            double own = life * (.65 + .35 * chance(seed, i + 60)), age = t / own;
            if (age >= 1) continue;
            double w = i * 2.39996 + seed % 7, q = .35 + .65 * chance(seed, i), go = 1 - Math.pow(1 - age, 3.2);
            Vec3 at = o.add(turn(x, y, w).scale(far * q * go)).add(n.scale(far * (.2 + .7 * chance(seed, i + 30)) * go))
                    .add(.10 * Math.sin(t * .35 + i), -1.5 * age * age, .10 * Math.cos(t * .31 + i * 2));
            p.ink(party ? party(i) : i % 5 == 0 ? Ramp.WHITE : i % 2 == 0 ? Ramp.GOLD : Ramp.SPARK, 1, ease((age - .62) / .38)).seed(seed + i);
            p.board(BIT, i + (int) (t * .55), at, size * (.7 + .6 * q), w + t * (.14 + .12 * chance(seed, i + 90)));
        }
    }

    /** 1: o arco grosso do martelo. 2: o arco comprido da espadona, do outro lado. 3: o soco, um tunel reto. */
    public static void swing(Pen p, Vec3 o, Vec3 look, int n, boolean awake, boolean own, double light, double t, double life, long seed) {
        Vec3 flat = new Vec3(look.x, look.y * .5, look.z).normalize(), across = side(flat), high = across.cross(flat);
        double k = t / life;
        if (n == 3) {
            Vec3 d = look.normalize(), x = side(d), y = x.cross(d), from = o.add(d.scale(own ? 1.3 : .6));
            for (int i = 0; i < 3; i++) {
                double age = (t - i * .7) / 7;
                if (age <= 0 || age >= 1) continue;
                p.ink(i == 0 ? Ramp.WHITE : main(awake), 1, ease(age)).seed(seed + i);
                p.ring(from.add(d.scale(.5 + i * .75)), x, y, (own ? .30 : .36) + .55 * out(age), .20 * (1 - age) + .02, -.5);
            }
            for (int i = 0; i < 14; i++) {
                double w = i * 2.39996, r = .25 + .55 * chance(seed, i), go = out(t / 5);
                p.ink(i % 3 == 0 ? Ramp.WHITE : main(awake), 1 - ease(k));
                p.streak(from.add(turn(x, y, w).scale(r)).add(d.scale(go * .5)), from.add(turn(x, y, w).scale(r * 1.1)).add(d.scale(.6 + go * (1.6 + chance(seed, i + 20)))), .028 * (1 - k));
            }
            petals(p, from.add(d.scale(1.4)), d, 9, 1.2, .09, awake, t - 1, 13, seed);
            return;
        }
        Vec3 ahead = own ? flat.scale(Math.cos(.24)).add(high.scale(Math.sin(.24))) : flat;
        if (own) high = across.cross(ahead);
        double lean = n == 1 ? .30 : -.35, r = n == 1 ? 2.3 : 2.9;
        Vec3 x = across.scale((n == 2 ? -1 : 1) * Math.cos(lean)).add(high.scale(Math.sin(lean)));
        p.ink(main(awake)).seed(seed);
        p.slash(o, x, ahead, r, -.25, Math.PI + .1, n == 1 ? .42 : .24, k);
        p.ink(soft(awake)).seed(seed + 3);
        p.slash(o, x, ahead, r * .84, -.10, Math.PI, n == 1 ? .26 : .12, k * 1.05);
        p.ink(Ramp.WHITE).seed(seed + 5);
        p.slash(o, x, ahead, r * 1.02, -.15, Math.PI, .05, k * 1.14);
        // Farelo de papelao que solta do brinquedo.
        for (int i = 0; i < 7; i++) {
            double age = (t - 1) / (7 + 4 * chance(seed, i));
            if (age <= 0 || age >= 1) continue;
            Vec3 at = o.add(turn(x, ahead, .5 + i * .34).scale(r * (.9 + .3 * out(age)))).add(0, -.7 * age * age, 0);
            p.ink(Ramp.DUSTY, 1, ease((age - .5) * 2)).place(light).seed(seed + i);
            p.board(Sink.SMOKE, Cell.ROCK, i, at, .045, i + t * .4);
        }
    }

    /** Uma mentira pegou: um puf creme e petalas que grudam. */
    public static void lie(Pen p, Vec3 head, int count, double light, double t, double life, long seed) {
        double k = t / 8;
        if (k < 1) {
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
            p.board(Cell.BURST_0, frame(Cell.BURST_0, k), head.add(0, -.45, 0), .42 + .08 * count, seed);
            p.ink(Ramp.GOLD, 1, ease(k)).seed(seed + 1);
            p.ring(head.add(0, -.45, 0), p.right, p.up, .25 + .8 * out(k), .11 * (1 - k) + .015);
        }
        petals(p, head.add(0, -.35, 0), UP, 6 + count * 2, .95, .085, false, t, life, seed);
    }

    /** A cobranca: todas as petalas estouram juntas, maiores quanto mais havia. */
    public static void cash(Pen p, Vec3 o, Vec3 way, int count, double light, double t, double life, long seed) {
        double big = .55 + .15 * count;
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        if (t < 9) {
            p.ink(Ramp.WHITE, 1, ease((t - 3) / 6)).seed(seed);
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 9), o, 1.15 * big, seed);
        }
        for (int i = 0; i < 2 + count / 2; i++) {
            double age = (t - i * 1.3) / 12;
            if (age <= 0 || age >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.SPARK : Ramp.WHITE, 1, ease(age)).seed(seed + i);
            p.ring(o.add(d.scale(.3 * i)), x, y, (.5 + 2.1 * out(age)) * big, .30 * (1 - age) * big + .02, -.3);
        }
        // Cada petala vira um raio de flor.
        for (int i = 0; i < count; i++) {
            double w = i * Math.TAU / count - Math.PI / 2, age = t / 11;
            if (age >= 1) break;
            Vec3 s = turn(p.right, p.up, w);
            p.ink(Ramp.GOLD, 1, ease(age)).seed(seed + i * 3);
            p.shaft(o.add(s.scale(.3 + 1.1 * out(age))), o.add(s.scale(.6 + 2.5 * out(age))), .16 * (1 - age) * big);
        }
        petals(p, o, d, 14 + 9 * count, 1.5 + .45 * count, .12, false, t, life, seed);
        p.ink(Ramp.SPARK);
        p.sparks(o, d, 1.2, 10 + 5 * count, 2.2 + .3 * count, t, 12, .026, seed);
    }

    /** As petalas caem sem valer nada. */
    public static void drop(Pen p, Vec3 o, double light, double t, double life, long seed) {
        for (int i = 0; i < 9; i++) {
            double age = t / (life * (.7 + .3 * chance(seed, i)));
            if (age >= 1) continue;
            Vec3 at = o.add(polar(i * 2.4, .35 + .25 * age, .6 - 1.8 * age * age)).add(.12 * Math.sin(t * .4 + i), 0, 0);
            p.ink(Ramp.DUSTY, 1, ease((age - .5) * 2)).place(light).seed(seed + i);
            p.board(Sink.SMOKE, BIT, i + (int) (t * .4), at, .09, i + t * .2);
        }
    }

    /** Saida da voadora: o chao solta poeira e o ar abre em cones. */
    public static void launchKick(Pen p, Vec3 feet, Vec3 way, boolean awake, double light, double t, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d), o = feet.add(0, .9, 0);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.7, 12, .42, t / 15, seed);
        for (int i = 0; i < 4; i++) {
            double age = (t - i * 1.1) / 8;
            if (age <= 0 || age >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : awake ? party(i) : Ramp.GOLD, 1, ease(age)).seed(seed + i);
            p.ring(o.add(d.scale(.6 + i * 1.7)), x, y, .45 + .9 * out(age), .26 * (1 - age) + .02, -.7);
        }
    }

    /** Riscos de velocidade em volta de quem voa. Fica ligado durante o voo. */
    public static void flight(Pen p, Vec3 chest, Vec3 way, boolean awake, boolean own, long seed) {
        Vec3 d = way.lengthSqr() < 1e-6 ? Z : way.normalize(), x = side(d), y = x.cross(d), foot = chest.add(d.scale(own ? 2.4 : 1.05));
        for (int i = 0; i < 12; i++) {
            double k = (p.now * .21 + chance(seed, i)) % 1, w = i * 2.39996, r = (own ? .9 : .35) + .55 * chance(seed, i + 20);
            Vec3 a = chest.add(turn(x, y, w).scale(r)).add(d.scale(1.6 - 4.2 * k));
            p.ink(i % 3 == 0 ? Ramp.WHITE : awake ? party(i) : Ramp.GOLD, Math.sin(Math.PI * k));
            p.streak(a.subtract(d.scale(.9)), a, .03);
        }
        if (own) return;
        for (int i = 0; i < 2; i++) {
            double k = (p.now * .25 + i * .5) % 1;
            p.ink(i == 0 ? Ramp.WHITE : main(awake), 1, k * .9).seed(seed + i);
            p.ring(foot.subtract(d.scale(.1 + 1.3 * k)), x, y, .10 + .75 * k, .17 * (1 - k) + .02, -.6);
        }
    }

    /** O pe acertou. */
    public static void kickHit(Pen p, Vec3 o, Vec3 way, boolean awake, double light, double t, double life, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 3; i++) {
            double age = (t - i * .9) / 11;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? main(awake) : awake ? party(seed(seed)) : Ramp.WEB, 1, ease(age)).seed(seed + i);
            p.ring(o.add(d.scale(-.3 + i * .55)), x, y, .35 + (1.9 + .4 * i) * out(age), .42 * (1 - age) + .02, -.35);
        }
        for (int i = 0; i < 16; i++) {
            double age = t / (7 + 4 * chance(seed, i));
            if (age >= 1) continue;
            Vec3 s = turn(x, y, i * Math.TAU / 16 + chance(seed, i) * .3).scale(.9).add(d.scale(.55)).normalize();
            p.ink(i % 3 == 0 ? Ramp.WHITE : awake ? party(i) : Ramp.GOLD, 1, ease(age)).seed(seed + i);
            p.streak(o.add(s.scale(.5 + 1.4 * out(age))), o.add(s.scale(.9 + 3.1 * out(age))), .045 * (1 - age));
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 4; i++) p.smoke(o.add(d.scale(.5 * i)), .6, .4, 4, .42, (t - 1 - i) / 14, seed + i);
        petals(p, o, d, 18, 2.1, .11, awake, t, life, seed);
    }

    private static int seed(long s) { return (int) Math.floorMod(s, 97); }

    /** Papel rasgado: poeira parda e um estalo branco. */
    public static void tear(Pen p, Vec3 o, double wide, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 6; i++) p.smoke(o.add(polar(i * 1.05 + seed, wide * .45, (i % 3) * .5 - .4)), .55 + .12 * wide, .45, 4, .55, (t - i * .3) / 16, seed + i);
        double k = t / 7;
        if (k < 1) {
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
            p.board(Cell.BURST_1, frame(Cell.BURST_1, k), o, .5 + .22 * wide, seed);
        }
    }

    /** A parede caiu: poeira que corre para os lados e uma onda no chao. */
    public static void slam(Pen p, Vec3 middle, double wide, double light, double t, double life, long seed) {
        if (t < 0) return;
        p.ink(Ramp.DUSTY).place(light);
        p.dust(middle, wide * .55, 22, .62, t / 22, seed);
        p.dust(middle, wide * .30, 12, .5, (t - 2) / 20, seed + 5);
        double k = t / 12;
        if (k < 1) {
            p.ink(Ramp.WEB, 1, k).seed(seed);
            p.front(middle, wide * .75);
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed + 1);
            p.ring(middle.add(0, .15, 0), X, Z, wide * .7 * out(k), .25 * (1 - k) + .02, .2);
        }
        petals(p, middle.add(0, .1, 0), UP, 16, 1.7, .09, false, t, life, seed);
    }

    /** O boneco estoura em petalas. */
    public static void burst(Pen p, Vec3 feet, double r, boolean awake, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, 1, 0);
        tear(p, o, 1.2, light, t, life, seed);
        double k = t / 13;
        if (k < 1) {
            p.ink(Ramp.SPARK, 1, ease(k)).seed(seed);
            p.bubble(o, r * out(t / 6));
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed + 2);
            p.ring(o, p.right, p.up, r * out(t / 8), .22 * (1 - k) + .02);
            p.ink(Ramp.GOLD, 1, k).seed(seed + 1);
            p.front(feet, r);
        }
        petals(p, o, UP, 46, r * .95, .12, awake, t, life, seed);
    }

    /** Ele some: petalas giram no lugar e o contorno se dobra. */
    public static void vanish(Pen p, Vec3 feet, boolean awake, double t, double life, long seed) {
        for (int i = 0; i < 26; i++) {
            double age = t / (life * (.6 + .4 * chance(seed, i)));
            if (age >= 1) continue;
            double w = i * 2.39996 + t * .28, r = .25 + 1.1 * out(age);
            p.ink(awake ? party(i) : i % 3 == 0 ? Ramp.WHITE : Ramp.GOLD, 1, ease((age - .5) * 2)).seed(seed + i);
            p.board(BIT, i + (int) (t * .5), feet.add(polar(w, r, .2 + 1.8 * i / 26.0 + .5 * age)), .09, w);
        }
        p.ink(Ramp.WHITE, 1, ease(t / 8)).seed(seed);
        p.ring(feet.add(0, .95, 0), p.right, p.up, .3 + 1.1 * out(t / 8), .14 * (1 - Math.min(1, t / 8)) + .01);
    }

    public static void swap(Pen p, Vec3 a, Vec3 b, double t, double life, long seed) {
        double k = t / life;
        for (int n = 0; n < 2; n++) vanish(p, n == 0 ? a : b, true, t, life, seed + n);
        Vec3 x = a.add(0, 1, 0), y = b.add(0, 1, 0), mid = x.lerp(y, .5).add(0, .25 * x.distanceTo(y), 0);
        for (int i = 0; i < 14; i++) {
            double u = (i + t * .8) / 14 % 1;
            Vec3 at = x.lerp(mid, u).lerp(mid.lerp(y, u), u);
            p.ink(party(i), 1, ease(k)).seed(seed + i);
            p.board(BIT, i, at, .10, u * 9);
        }
    }

    public static void launch(Pen p, Vec3 feet, boolean awake, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.5, 12, .42, t / 16, seed);
        double k = t / 13;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : awake ? party(i * 2) : Ramp.GOLD, 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .15 + (.8 + 1.1 * i) * out(k), 0), X, Z, (.85 - .2 * i) * (.4 + .6 * out(k)), .15 * (1 - k) + .02, .35);
        }
        petals(p, feet.add(0, .5, 0), UP, 8, 1.2, .09, awake, t, 16, seed);
    }

    /** hard = mergulho. O raio desenhado e o do dano. */
    public static void landing(Pen p, Vec3 feet, boolean hard, boolean awake, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, hard ? 2.5 : 1.5, hard ? 16 : 9, .40, t / 17, seed);
        if (!hard) return;
        double k = t / life;
        p.ink(main(awake), 1, ease((k - .4) / .6)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet, 2.4, seed);
        for (int i = 0; i < 3; i++) {
            double age = (t - i * 1.5) / 13;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : awake ? party(i * 3) : i == 1 ? Ramp.GOLD : Ramp.WEB, 1, ease(age)).seed(seed + i);
            p.ring(feet.add(0, .2 + .35 * i, 0), X, Z, 3.4 * out(age), .42 * (1 - age) + .03, .25);
        }
        petals(p, feet.add(0, .2, 0), UP, 26, 2.3, .12, awake, t, 20, seed);
    }

    public static void dive(Pen p, Vec3 tip, Vec3 fall, boolean awake, long seed) {
        Vec3 d = fall.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .16 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : awake ? party(i) : Ramp.GOLD, 1, k * .8).seed(seed + i);
            p.ring(tip.subtract(d.scale(.2 + 2.6 * k)), x, y, .15 + .75 * k, .16 * (1 - k) + .02, -.5);
        }
        p.ink(main(awake), 1, .1).seed(seed);
        p.beam(tip.subtract(d.scale(4)), tip.add(d.scale(.3)), .22);
    }

    /** Uma figura do elenco passa: risco na cor do estilo dela e a batida no meio. hitAt = tick da batida. */
    public static void cameo(Pen p, Vec3 from, Vec3 o, Vec3 to, Ramp tone, double hitAt, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .1) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d);
        double head = Math.min(1, t / (hitAt * 2)), fade = ease((t - hitAt) / (life - hitAt));
        for (int i = 0; i < 3; i++) {
            int n = 16;
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n * head;
                Vec3 at = from.add(d.scale(far * u)).add(y.scale((i - 1) * .55 + .12 * Math.sin(u * 9 + i)));
                double w = (.10 + .16 * (i == 1 ? 1 : .5)) * Math.sin(Math.PI * Math.min(1, u / Math.max(.05, head) * .98 + .02));
                ribs[j] = new Rib(at.subtract(y.scale(w)), at.add(y.scale(w)), 1, fade + .35 * (1 - u));
            }
            p.ink(i == 1 ? tone : Ramp.WHITE, i == 1 ? 1 : .7).seed(seed + i);
            p.wake(ribs);
        }
        double k = (t - hitAt) / 10;
        if (k < 0 || k >= 1) return;
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
        p.board(Cell.BURST_1, frame(Cell.BURST_1, k), o, .95, seed);
        for (int i = 0; i < 2; i++) {
            p.ink(i == 0 ? tone : Ramp.WHITE, 1, ease(k)).seed(seed + i);
            p.ring(o, turn(x, d, .5 + i * .9), y, (.4 + 1.9 * out(k)) * (1 + .3 * i), .24 * (1 - k) + .02);
        }
        p.ink(tone);
        p.sparks(o, d, 1, 12, 2.4, t - hitAt, 10, .028, seed);
        petals(p, o, d, 8, 1.4, .10, false, t - hitAt, 14, seed);
    }

    /** A placa de vida infinita brilha quando sobe e quando guarda um golpe. n = golpes guardados, 6 quebrou, 7 venceu. */
    public static void plate(Pen p, Vec3 o, int n, boolean own, double light, double t, double life, long seed) {
        if (n >= 6) tear(p, o, 1.0, light, t, life, seed);
        double k = t / 12;
        if (k < 1) {
            p.ink(n == 0 ? Ramp.SPARK : n >= 6 ? Ramp.CRIMSON : Ramp.WHITE, 1, ease(k)).seed(seed);
            p.ring(o, p.right, p.up, .4 + 1.5 * out(k), .20 * (1 - k) + .02);
            p.ink(Ramp.GOLD, 1, ease(k)).seed(seed + 1);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, k), o.add(p.right.scale(.5)).add(p.up.scale(.3)), .30, .3);
        }
        petals(p, o, UP, n == 0 ? 22 : 10, 1.2, .09, false, t, life, seed);
    }

    /** O chao do palco: uma roda de luz ate onde os chutes pegam, e confete que nao para de cair. k0 = 0 a 1 enquanto monta, gone some. */
    public static void stage(Pen p, Vec3 feet, double r, double grow, double gone, double light, double t, long seed) {
        p.ink(Ramp.GOLD, .9, gone).place(.97).shade(-.2).seed(seed);
        p.floor(SIGN, 0, feet, r * .42 * grow, t * .012);
        p.ink(Ramp.SPARK, 1, gone).seed(seed + 1);
        p.ring(feet.add(0, .07, 0), X, Z, r * grow, .16);
        p.ink(Ramp.WHITE, .8, gone).seed(seed + 2);
        p.ring(feet.add(0, .08, 0), X, Z, r * grow * .97, .05);
        for (int i = 0; i < 40; i++) {
            double turn = t * .011 + chance(seed, i), k = turn % 1, w = i * 2.39996 + Math.floor(turn);
            Vec3 at = feet.add(polar(w, r * .92 * Math.sqrt(chance(seed, i + 50)), 6.5 * (1 - k))).add(.2 * Math.sin(t * .15 + i), 0, .2 * Math.cos(t * .13 + i));
            p.ink(party(i), grow * Math.min(1, Math.sin(Math.PI * k) * 2), gone).seed(seed + i);
            p.board(BIT, i + (int) (t * .4), at, .10, t * .1 + i);
        }
    }

    /** Um chute que cruza o palco inteiro, do chao ao teto. hitAt = tick em que passa pelo meio. */
    public static void pass(Pen p, Vec3 from, Vec3 middle, Vec3 to, boolean last, double hitAt, double light, double t, double life, long seed) {
        double head = Math.min(1, t / (hitAt * 2)), fade = ease((t - hitAt) / (life - hitAt));
        for (int c = 0; c < 7; c++) {
            int n = 26;
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n * head;
                Vec3 at = from.lerp(middle, u).lerp(middle.lerp(to, u), u).add(0, (c - 3) * .20, 0);
                double w = .10 * Math.sin(Math.PI * Math.min(1, u * .96 + .04));
                ribs[j] = new Rib(at.add(0, -w, 0), at.add(0, w, 0), 1, fade + .45 * (1 - u / Math.max(.05, head)));
            }
            p.ink(party(c)).seed(seed + c);
            p.wake(ribs);
        }
        double k = (t - hitAt) / 13;
        if (k < 0 || k >= 1) return;
        Vec3 d = to.subtract(from).normalize(), x = side(d), y = x.cross(d), o = middle.lerp(from.lerp(to, .5), .5);
        for (int i = 0; i < (last ? 7 : 3); i++) {
            double age = (t - hitAt - i * .7) / 13;
            if (age <= 0 || age >= 1) continue;
            p.ink(last ? party(i) : i == 0 ? Ramp.WHITE : party(seed(seed) + i), 1, ease(age)).seed(seed + i);
            p.ring(o, x, y, (.8 + (last ? 1.5 * i + 3 : 3.4) * out(age)), .45 * (1 - age) + .03);
        }
        p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
        p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, k), o, last ? 2.5 : 1.3, seed);
        petals(p, o, UP, last ? 90 : 30, last ? 6 : 3.4, .15, true, t - hitAt, 26, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(new Vec3(o.x, middle.y - (last ? 2.5 : .7), o.z), last ? 5 : 2.6, last ? 24 : 12, .7, (t - hitAt) / 20, seed);
    }

    /** O elenco entra no lutador: fios das cores dele ate o peito. */
    public static void thread(Pen p, Vec3 from, Vec3 chest, Ramp tone, double power, long seed) {
        if (power <= .01) return;
        Vec3 mid = from.lerp(chest, .5).add(0, .5 * Math.sin(p.now * .2 + seed), 0);
        int n = 12;
        Rib[] ribs = new Rib[n + 1];
        for (int j = 0; j <= n; j++) {
            double u = (double) j / n;
            Vec3 at = from.lerp(mid, u).lerp(mid.lerp(chest, u), u);
            double w = .05 * (.4 + .6 * Math.sin(Math.PI * u)) * power;
            ribs[j] = new Rib(at.subtract(p.up.scale(w)), at.add(p.up.scale(w)), power, .25);
        }
        p.ink(tone).seed(seed);
        p.wake(ribs);
        for (int i = 0; i < 3; i++) {
            double u = (p.now * .05 + i / 3.0) % 1;
            p.ink(Ramp.WHITE, power * Math.sin(Math.PI * u));
            p.board(Cell.GLOW, 0, from.lerp(mid, u).lerp(mid.lerp(chest, u), u), .09, 0);
        }
    }

    /** Estouro do despertar: um anel de cada cor, um atras do outro. */
    public static void awaken(Pen p, Vec3 feet, double r, Ramp[] tones, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, 1.1, 0);
        for (int i = 0; i < tones.length; i++) {
            double age = (t - i * 1.1) / 20;
            if (age <= 0 || age >= 1) continue;
            p.ink(tones[i], 1, ease(age)).seed(seed + i);
            p.ring(o, p.right, p.up, r * .42 * out(age) * (1 - .05 * i), .55 * (1 - age) + .03);
            p.ring(feet.add(0, .1 + .06 * i, 0), X, Z, r * .6 * out(age), .6 * (1 - age) + .03, .15);
        }
        if (t < 12) {
            p.ink(Ramp.WHITE, 1, ease(t / 12)).seed(seed);
            p.shaft(feet, feet.add(0, 14, 0), .6 * (1 - t / 12));
            p.board(Cell.BURST_BIG, frame(Cell.BURST_BIG, t / 12), o, 2.8, .3);
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 3.4, 20, .6, t / 24, seed);
        petals(p, o, UP, 110, 5.5, .15, true, t, life, seed);
    }

    /** Entrada: confete e um brilho quando o cenario abre. */
    public static void ready(Pen p, Vec3 feet, boolean grand, double t, double life, long seed) {
        double k = t / life;
        if (t < 8) {
            p.ink(Ramp.WHITE);
            p.board(Cell.TWINKLE, frame(Cell.TWINKLE, t / 8), feet.add(0, 1.3, 0), .4, .3);
        }
        p.ink(Ramp.GOLD, 1, ease(k)).seed(seed);
        p.ring(feet.add(0, .08, 0), X, Z, .4 + 1.7 * out(k), .10 * (1 - k) + .02);
        petals(p, feet.add(0, .8, 0), UP, grand ? 46 : 12, grand ? 2.6 : 1.2, .10, grand, t, life, seed);
    }

    /** Fica ligada enquanto desperto: petalas de todas as cores sobem devagar. Discreta, nao tapa o jogador. */
    public static void aura(Pen p, Vec3 feet, double light, long seed) {
        for (int i = 0; i < 7; i++) {
            double k = (p.now * .014 + i / 7.0) % 1;
            p.ink(party(i), Math.sin(Math.PI * k)).seed(seed + i);
            p.board(BIT, i + (int) (p.now * .2), feet.add(polar(i * 2.4 + p.now * .03, .62 + .1 * Math.sin(p.now * .07 + i), .1 + 2.0 * k)), .07, k * 5);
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
