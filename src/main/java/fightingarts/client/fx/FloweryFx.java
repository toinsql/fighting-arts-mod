package fightingarts.client.fx;

import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * O brilho do Flowery: aneis, riscos brancos, petalas e poeira. As pecas de cor lisa (flores, bambu, sombras, planetas) moram em
 * FloweryVfx com Flora. Normal = branco e azul. Desperto = as sete cores.
 * t = ticks desde o comeco, life = duracao, k = t / life de 0 a 1, light = luz do lugar.
 */
public final class FloweryFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);
    private static final Cell BIT = Cell.PETAL;
    /** As sete cores do No Branco, na mesma ordem de Flora.SEVEN. */
    private static final Ramp[] SEVEN = {Ramp.CRIMSON, Ramp.FIRE, Ramp.SPARK, Ramp.WIND, Ramp.JADE, Ramp.GUARD, Ramp.THUNDER};

    private FloweryFx() {}

    public static Ramp seven(int i) { return SEVEN[Math.floorMod(i, 7)]; }

    private static Ramp tone(boolean awake, int i) { return awake ? seven(i) : i % 2 == 0 ? Ramp.GUARD : Ramp.WATER; }

    /** Petalas que saem de um ponto, param no ar e caem rodando. */
    public static void petals(Pen p, Vec3 o, Vec3 axis, int count, double far, double size, boolean awake, double t, double life, long seed) {
        if (t < 0) return;
        Vec3 n = axis.lengthSqr() < 1e-6 ? UP : axis.normalize(), x = side(n), y = n.cross(x);
        for (int i = 0; i < count; i++) {
            double own = life * (.65 + .35 * chance(seed, i + 60)), age = t / own;
            if (age >= 1) continue;
            double w = i * 2.39996 + seed % 7, q = .35 + .65 * chance(seed, i), go = 1 - Math.pow(1 - age, 3.2);
            Vec3 at = o.add(turn(x, y, w).scale(far * q * go)).add(n.scale(far * (.2 + .7 * chance(seed, i + 30)) * go))
                    .add(.10 * Math.sin(t * .35 + i), -1.4 * age * age, .10 * Math.cos(t * .31 + i * 2));
            p.ink(awake ? seven(i) : i % 3 == 0 ? Ramp.GUARD : Ramp.WHITE, 1, ease((age - .62) / .38)).seed(seed + i);
            p.board(BIT, i + (int) (t * .55), at, size * (.7 + .6 * q), w + t * (.14 + .12 * chance(seed, i + 90)));
        }
    }

    /** Uma estrela branca de quatro pontas: o brilho de batida da luta original. */
    public static void star(Pen p, Vec3 o, double size, double roll, double k) {
        if (k >= 1 || k < 0) return;
        double grow = out(k * 2.5), thin = .032 * size * (1 - k);
        p.ink(Ramp.WHITE, 1, 0);
        for (int i = 0; i < 4; i++) {
            Vec3 d = turn(p.right, p.up, roll + i * Math.PI / 2);
            double far = size * grow * (i % 2 == 0 ? 1.5 : 1) * (1 - .4 * k);
            // Camadas cada vez mais curtas e grossas: viram uma ponta lisa.
            for (int j = 0; j < 7; j++) p.streak(o, o.add(d.scale(far * (1 - .13 * j))), thin * (.25 + .28 * j));
        }
        p.board(Cell.GLOW, 0, o, size * .35 * (1 - k), 0);
    }

    /** 1: o pe vai reto. 2: meia-lua larga. 3: cones de ar. */
    public static void swing(Pen p, Vec3 o, Vec3 look, int n, boolean awake, boolean own, double t, double life, long seed) {
        Vec3 flat = new Vec3(look.x, look.y * .5, look.z).normalize(), across = side(flat), high = across.cross(flat);
        double k = t / life;
        if (n == 2) {
            if (own) o = o.add(0, -.25, 0);
            double lean = .16;
            Vec3 x = across.scale(-Math.cos(lean)).add(high.scale(-Math.sin(lean)));
            p.ink(tone(awake, (int) seed)).seed(seed);
            p.slash(o, x, flat, 2.7, -.2, Math.PI + .2, .30, k);
            p.ink(tone(awake, (int) seed + 3)).seed(seed + 3);
            p.slash(o.add(0, -.06, 0), x, flat, 2.3, -.1, Math.PI, .14, k * 1.05);
            p.ink(Ramp.WHITE).seed(seed + 5);
            p.slash(o, x, flat, 2.76, -.15, Math.PI + .1, .06, k * 1.12);
            return;
        }
        Vec3 d = look.normalize(), x = side(d), y = x.cross(d), from = o.add(d.scale(own ? 1.3 : .7)).add(0, n == 1 ? -.05 : -.15, 0);
        int cones = n == 3 ? 3 : 2;
        for (int i = 0; i < cones; i++) {
            double age = (t - i * .7) / 7;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : tone(awake, i + (int) seed), 1, ease(age)).seed(seed + i);
            p.ring(from.add(d.scale(.5 + i * .8)), x, y, (own ? .26 : .30) + (n == 3 ? .75 : .5) * out(age), .18 * (1 - age) + .02, -.5);
        }
        for (int i = 0; i < 12; i++) {
            double w = i * 2.39996, r = .18 + .5 * chance(seed, i), go = out(t / 5);
            p.ink(i % 2 == 0 ? Ramp.WHITE : tone(awake, i), 1 - ease(k));
            p.streak(from.add(turn(x, y, w).scale(r)).add(d.scale(go * .5)), from.add(turn(x, y, w).scale(r * 1.1)).add(d.scale(.6 + go * (1.5 + chance(seed, i + 20)))), .026 * (1 - k));
        }
        petals(p, from.add(d.scale(1.5)), d, 6, 1.0, .08, awake, t - 1, 12, seed);
    }

    /** Apertou no branco: um clarao branco e um anel da cor que acendeu. */
    public static void press(Pen p, Vec3 chest, int lit, boolean own, double t, double life, long seed) {
        double k = t / life;
        Ramp c = seven(lit - 1);
        star(p, chest, own ? .5 : 1.5, .4, t / 7);
        for (int i = 0; i < 2; i++) {
            double age = (t - i * 1.5) / 10;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : c, 1, ease(age)).seed(seed + i);
            p.ring(chest, p.right, p.up, .3 + 1.7 * out(age), .22 * (1 - age) + .02);
        }
        p.ink(c);
        p.sparks(chest, UP, 3.1, 10 + 2 * lit, 1.8, t, life, .03, seed);
        if (lit < 7) return;
        // A setima: todas as cores de uma vez.
        for (int i = 0; i < 7; i++) {
            double age = (t - i * .7) / 9;
            if (age <= 0 || age >= 1) continue;
            p.ink(seven(i), 1, ease(age)).seed(seed + i);
            p.ring(chest, p.right, p.up, .5 + 2.6 * out(age), .16 * (1 - age) + .02);
        }
    }

    /** Saida da Jarona. */
    public static void dash(Pen p, Vec3 feet, Vec3 way, int n, boolean awake, double light, double t, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d), o = feet.add(0, .9, 0);
        p.ink(Ramp.DUSTY).place(light);
        if (n == 0) p.dust(feet, 1.5, 10, .38, t / 14, seed);
        for (int i = 0; i < 4; i++) {
            double age = (t - i * 1.1) / 8;
            if (age <= 0 || age >= 1) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : awake ? seven(n) : Ramp.GUARD, 1, ease(age)).seed(seed + i);
            p.ring(o.add(d.scale(.6 + i * 1.8)), x, y, .40 + .85 * out(age), .11 * (1 - age) + .02, -.7);
        }
    }

    /** Riscos em volta de quem voa. Fica ligado durante o voo. */
    public static void flight(Pen p, Vec3 chest, Vec3 way, Ramp tone, boolean own, long seed) {
        Vec3 d = way.lengthSqr() < 1e-6 ? Z : way.normalize(), x = side(d), y = x.cross(d), foot = chest.add(d.scale(1.05));
        for (int i = 0; i < 12; i++) {
            double k = (p.now * .24 + chance(seed, i)) % 1, w = i * 2.39996, r = (own ? .9 : .35) + .55 * chance(seed, i + 20);
            Vec3 a = chest.add(turn(x, y, w).scale(r)).add(d.scale(1.6 - 4.4 * k));
            p.ink(i % 2 == 0 ? Ramp.WHITE : tone, Math.sin(Math.PI * k));
            p.streak(a.subtract(d.scale(1.1)), a, .028);
        }
        if (own) return;
        double k = (p.now * .25) % 1;
        p.ink(Ramp.WHITE, 1, k * .9).seed(seed);
        p.ring(foot.subtract(d.scale(.1 + 1.3 * k)), x, y, .10 + .7 * k, .15 * (1 - k) + .02, -.6);
    }

    /** A batida da Jarona: um risco branco que atravessa, um circulo e aneis cinza. */
    public static void clash(Pen p, Vec3 o, Vec3 way, int n, boolean awake, boolean own, double light, double t, double life, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        Ramp c = awake ? seven(n) : Ramp.GUARD;
        // O risco: fino nas pontas, atravessa o alvo na diagonal.
        double cut = t / 9;
        if (cut < 1) {
            Vec3 line = d.add(y.scale(n % 2 == 0 ? .35 : -.35)).add(x.scale(n % 3 == 0 ? .25 : -.25)).normalize();
            double far = 1.2 + 4.6 * out(cut * 2);
            p.ink(Ramp.WHITE, 1, ease((cut - .45) / .55)).seed(seed);
            p.streak(o.subtract(line.scale(far * .8)), o.add(line.scale(far)), (own ? .035 : .10) * (1 - cut));
            p.streak(o.add(line.scale(far)), o.subtract(line.scale(far * .8)), (own ? .035 : .10) * (1 - cut));
        }
        star(p, o, 1.5 + .15 * n, .5 + n, t / 8);
        for (int i = 0; i < 4; i++) {
            double age = (t - i * 1.2) / 11;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : i == 1 ? c : Ramp.STEAM, 1, ease(age)).seed(seed + i);
            p.ring(o, p.right, p.up, .35 + (1.5 + .45 * i) * out(age), (i == 1 ? .30 : .16) * (1 - age) + .02);
        }
        for (int i = 0; i < 12; i++) {
            double age = t / (7 + 4 * chance(seed, i));
            if (age >= 1) continue;
            Vec3 s = turn(x, y, i * Math.TAU / 12 + chance(seed, i) * .3).scale(.9).add(d.scale(.6)).normalize();
            p.ink(i % 2 == 0 ? Ramp.WHITE : c, 1, ease(age)).seed(seed + i);
            p.streak(o.add(s.scale(.5 + 1.2 * out(age))), o.add(s.scale(.9 + 2.7 * out(age))), .04 * (1 - age));
        }
        p.ink(Ramp.DUSTY).place(light);
        for (int i = 0; i < 2; i++) p.smoke(o.add(d.scale(.5 * i)), .5, .4, 3, .36, (t - 1 - i) / 13, seed + i);
        petals(p, o, d, 12, 1.8, .10, awake, t, life, seed);
    }

    /** Ele caiu: as cores espirram e estrelas giram. */
    public static void fall(Pen p, Vec3 o, Vec3 way, double t, double life, long seed) {
        star(p, o.add(way.normalize().scale(.6)), 1.3, .2, t / 7);
        p.ink(Ramp.PARRY, 1, ease(t / 10)).seed(seed);
        p.ring(o, p.right, p.up, .3 + 1.8 * out(t / 10), .20 * (1 - Math.min(1, t / 10)) + .01);
        petals(p, o, way.scale(-1).add(0, .6, 0), 16, 1.6, .10, true, t, life, seed);
    }

    /** Terra que pula onde algo nasce. */
    public static void sprout(Pen p, Vec3 at, double wide, double light, double t, long seed) {
        if (t < 0) return;
        p.ink(Ramp.DUSTY).place(light);
        p.dust(at, wide, 7, .34, t / 14, seed);
        double k = t / 8;
        if (k >= 1) return;
        p.ink(Ramp.WHITE, .8, ease(k)).seed(seed);
        p.ring(at.add(0, .06, 0), X, Z, wide * (.3 + .8 * out(k)), .12 * (1 - k) + .02, .2);
    }

    /** O azul do bambu estilhaca. */
    public static void shatter(Pen p, Vec3 at, double high, double t, double life, long seed) {
        for (int i = 0; i < 9; i++) {
            double age = t / (life * (.55 + .45 * chance(seed, i)));
            if (age >= 1) continue;
            Vec3 o = at.add(0, high * chance(seed, i + 9), 0).add(polar(i * 2.4, 1.5 * out(age) * (.4 + chance(seed, i + 20)), 1.1 * age - 2.6 * age * age));
            p.ink(i % 3 == 0 ? Ramp.WHITE : Ramp.GUARD, 1, ease((age - .6) / .4)).seed(seed + i);
            p.board(Cell.SHARD, i, o, .16, i + t * .4);
        }
        star(p, at.add(0, high * .5, 0), 1.1, seed, t / 7);
    }

    public static void vine(Pen p, Vec3 feet, double r, double high, double t, double life, long seed) {
        for (int i = 0; i < 4; i++) {
            double age = (t - 2 - i * 5) / 14;
            if (age <= 0 || age >= 1) continue;
            p.ink(seven(i * 2), 1, ease(age)).seed(seed + i);
            p.ring(feet.add(0, .2 + high * out(age), 0), X, Z, r * (.9 - .35 * age), .26 * (1 - age) + .02, .3);
        }
        for (int i = 0; i < 26; i++) {
            double k = (t * .045 + chance(seed, i)) % 1, w = i * 2.4 + k * 7;
            p.ink(seven(i), Math.sin(Math.PI * k) * (1 - ease((t - life + 8) / 8))).seed(seed + i);
            p.board(BIT, i + (int) (t * .5), feet.add(polar(w, r * (.95 - .4 * k), .2 + (high + 1) * k)), .10, w);
        }
    }

    public static void launch(Pen p, Vec3 feet, boolean awake, double light, double t, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 1.5, 12, .42, t / 16, seed);
        double k = t / 13;
        if (k >= 1) return;
        for (int i = 0; i < 3; i++) {
            p.ink(i == 0 ? Ramp.WHITE : tone(awake, i * 2), 1, ease(k)).seed(seed + i);
            p.ring(feet.add(0, .15 + (.8 + 1.1 * i) * out(k), 0), X, Z, (.85 - .2 * i) * (.4 + .6 * out(k)), .15 * (1 - k) + .02, .35);
        }
        petals(p, feet.add(0, .5, 0), UP, 8, 1.2, .09, awake, t, 16, seed);
    }

    /** A folha joga ele: agua em volta e um anel verde. */
    public static void pad(Pen p, Vec3 at, int n, boolean awake, double t, long seed) {
        double k = t / 12;
        if (k < 1) for (int i = 0; i < 2; i++) {
            p.ink(i == 0 ? Ramp.WHITE : awake ? seven(3 + n) : Ramp.LEAFY, 1, ease(k)).seed(seed + i);
            p.ring(at.add(0, .1 * i, 0), X, Z, .5 + (1.4 + .4 * n + .5 * i) * out(k), .22 * (1 - k) + .02, .25);
        }
        p.ink(Ramp.FOAM);
        p.sparks(at, UP, 1.1, 14 + 4 * n, 1.6 + .3 * n, t, 13, .03, seed);
    }

    /** n = 0 pouso leve, 1 ou mais = chute que caiu, com n - 1 folhas antes. O raio desenhado e o do dano. */
    public static void landing(Pen p, Vec3 feet, int n, boolean awake, double light, double t, double life, long seed) {
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, n > 0 ? 2.5 : 1.5, n > 0 ? 16 : 9, .40, t / 17, seed);
        if (n == 0) return;
        double k = t / life;
        p.ink(Ramp.GUARD, 1, ease((k - .4) / .6)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet, 2.2 + .3 * n, seed);
        star(p, feet.add(0, .5, 0), 1.6 + .3 * n, .4, t / 8);
        for (int i = 0; i < 2 + n; i++) {
            double age = (t - i * 1.5) / 13;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 ? Ramp.WHITE : tone(awake, i), 1, ease(age)).seed(seed + i);
            p.ring(feet.add(0, .2 + .3 * i, 0), X, Z, 3.4 * out(age), .36 * (1 - age) + .03, .25);
        }
        petals(p, feet.add(0, .2, 0), UP, 16 + 6 * n, 2.3, .11, awake, t, 20, seed);
    }

    public static void dive(Pen p, Vec3 tip, Vec3 fall, boolean awake, long seed) {
        Vec3 d = fall.normalize(), x = side(d), y = x.cross(d);
        for (int i = 0; i < 3; i++) {
            double k = (p.now * .16 + i / 3.0) % 1;
            p.ink(i == 0 ? Ramp.WHITE : tone(awake, i), 1, k * .8).seed(seed + i);
            p.ring(tip.subtract(d.scale(.2 + 2.6 * k)), x, y, .15 + .75 * k, .16 * (1 - k) + .02, -.5);
        }
        p.ink(Ramp.WHITE, 1, .1).seed(seed);
        p.beam(tip.subtract(d.scale(4)), tip.add(d.scale(.3)), .14);
    }

    // ---------------------------------------------------------------- amigos
    /** A batida de um amigo. n = qual deles. */
    public static void act(Pen p, int n, Vec3 from, Vec3 at, double light, double t, double life, long seed) {
        Ramp c = switch (n) { case 0 -> Ramp.THUNDER; case 1 -> Ramp.ICE; case 2 -> Ramp.FIRE; case 3 -> Ramp.WIND; case 4 -> Ramp.SPARK; default -> Ramp.GUARD; };
        Vec3 d = at.subtract(from).lengthSqr() < .01 ? UP : at.subtract(from).normalize();
        switch (n) {
            case 1 -> {
                for (int i = 0; i < 3; i++) {
                    double age = (t - 6 - 2 * i) / 8;
                    if (age <= 0 || age >= 1) continue;
                    Vec3 line = turn(p.right, p.up, .7 + i * 1.1);
                    p.ink(i % 2 == 0 ? Ramp.WHITE : c, 1, ease((age - .4) / .6));
                    p.streak(at.subtract(line.scale(1.5)), at.add(line.scale(1.5)), .09 * (1 - age));
                    p.ink(c);
                    p.sparks(at, d, 1, 6, 1.5, t - 6 - 2 * i, 9, .025, seed + i);
                }
            }
            case 2 -> {
                for (int i = 0; i < 3; i++) {
                    double at0 = i == 2 ? 12 : 6 + 3 * i, age = (t - at0) / 9;
                    if (age <= 0 || age >= 1) continue;
                    p.ink(i == 2 ? Ramp.WHITE : c, 1, ease(age)).seed(seed + i);
                    p.board(Cell.BURST_0, frame(Cell.BURST_0, age), at.add(0, i == 2 ? .3 : 0, 0), i == 2 ? 1.1 : .7, seed + i);
                    p.ink(c, 1, ease(age)).seed(seed + i);
                    p.ring(at, p.right, p.up, .3 + (i == 2 ? 1.9 : 1.1) * out(age), .20 * (1 - age) + .02);
                }
            }
            case 3 -> {
                double k = (t - 5) / 15;
                if (k <= 0 || k >= 1) return;
                Vec3 feet = at.add(0, -.9, 0);
                for (int i = 0; i < 16; i++) {
                    double own = Math.clamp(k * 1.3 - .3 * chance(seed, i), 0, 1), w = i * 2.4;
                    if (own <= 0 || own >= 1) continue;
                    p.ink(i % 4 == 0 ? Ramp.LIME : c, 1, ease((own - .6) / .4)).seed(seed + i);
                    p.standing(Sink.LIGHT, i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1, p.loop(Cell.FLAME_0, .6, i), feet.add(polar(w, 2.8 * Math.sqrt(chance(seed, i + 30)), 0)), 1.1, 2.3 * out(own * 2));
                }
                p.ink(c, 1, k).seed(seed);
                p.front(feet, 3);
            }
            case 5 -> {
                double k = (t - 9) / 13;
                if (k <= 0 || k >= 1) return;
                for (int i = 0; i < 3; i++) {
                    p.ink(i == 0 ? Ramp.WHITE : i == 1 ? c : Ramp.PEARL, 1, ease(k)).seed(seed + i);
                    p.ring(at, p.right, p.up, (.6 + 2.5 * out(k)) * (1 - .18 * i), .28 * (1 - k) + .02);
                }
                for (int i = 0; i < 14; i++) {
                    p.ink(i % 2 == 0 ? Ramp.WHITE : c, 1);
                    p.board(Cell.TWINKLE, frame(Cell.TWINKLE, Math.min(.99, k * (1 + chance(seed, i)))), at.add(turn(p.right, p.up, i * 2.4).scale(3 * out(k) * chance(seed, i + 7))), .22, i);
                }
            }
            default -> {
                double k = (t - 6) / 10;
                if (k <= 0 || k >= 1) return;
                star(p, at, n == 0 ? 1.4 : 1.1, .3, k);
                p.ink(c, 1, ease(k)).seed(seed);
                p.ring(at, p.right, p.up, .3 + 1.7 * out(k), .22 * (1 - k) + .02);
                p.ink(c);
                p.sparks(at, d, 1.1, 14, 2.1, t - 6, 11, .03, seed);
            }
        }
    }

    /** Uma copia atravessa o alvo. hitAt = tick da batida. */
    public static void copy(Pen p, Vec3 from, Vec3 o, int n, double hitAt, double t, double life, long seed) {
        Vec3 way = o.subtract(from);
        double far = way.length();
        if (far < .1) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d);
        double head = Math.min(1.35, t / hitAt), fade = ease((t - hitAt) / (life - hitAt));
        for (int i = 0; i < 3; i++) {
            int m = 12;
            Rib[] ribs = new Rib[m + 1];
            for (int j = 0; j <= m; j++) {
                double u = (double) j / m * head;
                Vec3 at = from.add(d.scale(far * u)).add(y.scale((i - 1) * .45));
                double w = (.06 + .10 * (i == 1 ? 1 : .4)) * Math.sin(Math.PI * Math.min(1, (double) j / m * .98 + .02));
                ribs[j] = new Rib(at.subtract(y.scale(w)), at.add(y.scale(w)), 1, fade + .35 * (1 - (double) j / m));
            }
            p.ink(i == 1 ? Ramp.GUARD : Ramp.WHITE, i == 1 ? 1 : .7).seed(seed + i);
            p.wake(ribs);
        }
        double k = (t - hitAt) / 10;
        if (k < 0 || k >= 1) return;
        star(p, o, 1.4, n * .8, k);
        p.ink(Ramp.GUARD, 1, ease(k)).seed(seed);
        p.ring(o, p.right, p.up, .3 + 1.8 * out(k), .22 * (1 - k) + .02);
        petals(p, o, d, 7, 1.4, .09, false, t - hitAt, 13, seed);
    }

    // ---------------------------------------------------------------- Ultima Jarona
    /** Uma passagem: riscos grossos coloridos, o circulo da batida e uma onda que corre ate a borda. */
    public static void pass(Pen p, Vec3 from, Vec3 middle, Vec3 to, int n, boolean perfect, double radius, double hitAt, double light, double t, double life, long seed) {
        double head = Math.min(1, t / (hitAt * 2)), fade = ease((t - hitAt) / (life - hitAt - 6));
        boolean last = n == 6;
        for (int c = 0; c < 7; c++) {
            int m = 26;
            Rib[] ribs = new Rib[m + 1];
            for (int j = 0; j <= m; j++) {
                double u = (double) j / m * head;
                Vec3 at = from.lerp(middle, u).lerp(middle.lerp(to, u), u).add(0, (c - 3) * .24, 0);
                double w = (last ? .17 : .12) * Math.sin(Math.PI * Math.min(1, u * .96 + .04));
                ribs[j] = new Rib(at.add(0, -w, 0), at.add(0, w, 0), 1, fade + .45 * (1 - u / Math.max(.05, head)));
            }
            p.ink(c == 3 ? Ramp.WHITE : last ? seven(c) : seven(n + c % 2)).seed(seed + c);
            p.wake(ribs);
        }
        double k = (t - hitAt) / 16;
        if (k < 0 || k >= 1) return;
        Vec3 o = middle.lerp(from.lerp(to, .5), .5), floor = new Vec3(o.x, middle.y - 1.1, o.z);
        star(p, o, last ? 7 : 3.4, n * .9, k);
        for (int i = 0; i < (last ? 7 : 3); i++) {
            double age = (t - hitAt - i * (last ? 1 : .8)) / 15;
            if (age <= 0 || age >= 1) continue;
            p.ink(i == 0 && !last ? Ramp.WHITE : last ? seven(i) : seven(n + i), 1, ease(age)).seed(seed + i);
            p.ring(o, p.right, p.up, (.8 + (last ? 9 - .7 * i : 4.6 - i) * out(age)), (last ? .7 : .34) * (1 - age) + .03);
        }
        p.ink(last ? Ramp.WHITE : seven(n), 1, k).seed(seed);
        p.front(floor, radius);
        if (perfect) {
            p.ink(Ramp.WHITE, 1, ease(k));
            p.shaft(floor, floor.add(0, 26, 0), 1.3 * (1 - k));
        }
        petals(p, o, UP, last ? 80 : 20, last ? 7 : 3.6, .16, true, t - hitAt, 26, seed);
        p.ink(Ramp.DUSTY).place(light);
        p.dust(floor, last ? 6 : 2.8, last ? 24 : 10, .7, (t - hitAt) / 20, seed);
    }

    /** A carga da Ultima: linhas que correm para dentro dele. */
    public static void gather(Pen p, Vec3 chest, double r, double power, long seed) {
        for (int i = 0; i < 34; i++) {
            double turn = p.now * .07 + chance(seed, i), k = turn % 1, w = i * 2.39996 + Math.floor(turn), h = (chance(seed, i + 50) - .3) * 5;
            Vec3 a = chest.add(polar(w, r * (1 - k) * (.6 + .4 * chance(seed, i + 9)), h * (1 - k))), b = chest.add(polar(w, r * Math.max(0, .9 - k) * (.6 + .4 * chance(seed, i + 9)), h * Math.max(0, .9 - k)));
            p.ink(i % 4 == 0 ? Ramp.WHITE : seven(i), power * Math.sin(Math.PI * k));
            p.streak(a, b, .05);
        }
    }

    // ---------------------------------------------------------------- cenas
    public static void awaken(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        Vec3 o = feet.add(0, 1.1, 0);
        for (int i = 0; i < 7; i++) {
            double age = (t - i * 1.1) / 20;
            if (age <= 0 || age >= 1) continue;
            p.ink(seven(i), 1, ease(age)).seed(seed + i);
            p.ring(o, p.right, p.up, r * .45 * out(age) * (1 - .05 * i), .75 * (1 - age) + .03);
            p.ring(feet.add(0, .1 + .06 * i, 0), X, Z, r * .6 * out(age), .6 * (1 - age) + .03, .15);
        }
        if (t < 14) {
            star(p, o, 6, .4, t / 14);
            p.ink(Ramp.WHITE, 1, ease(t / 12)).seed(seed);
            p.shaft(feet, feet.add(0, 16, 0), .7 * (1 - Math.min(1, t / 12)));
        }
        p.ink(Ramp.DUSTY).place(light);
        p.dust(feet, 3.4, 20, .6, t / 24, seed);
        petals(p, o, UP, 110, 5.5, .15, true, t, life, seed);
    }

    public static void ready(Pen p, Vec3 feet, boolean grand, double t, double life, long seed) {
        double k = Math.min(1, t / 20);
        star(p, feet.add(0, 1.2, 0), grand ? 2.2 : 1, .4, t / 9);
        if (k < 1) {
            p.ink(Ramp.WHITE, 1, ease(k)).seed(seed);
            p.ring(feet.add(0, .08, 0), X, Z, .4 + 1.9 * out(k), .12 * (1 - k) + .02);
        }
        petals(p, feet.add(0, .8, 0), UP, grand ? 30 : 8, grand ? 2.4 : 1.1, .09, false, t, Math.min(life, 24), seed);
    }

    /** Fica ligada enquanto desperto: sete petalas em volta, uma de cada cor. Discreta, nao tapa o jogador. */
    public static void aura(Pen p, Vec3 feet, long seed) {
        for (int i = 0; i < 7; i++) {
            double w = p.now * .06 + i * Math.TAU / 7, h = .95 + .5 * Math.sin(p.now * .05 + i * 1.8);
            p.ink(seven(i), .95).seed(seed + i);
            p.board(BIT, i + (int) (p.now * .2), feet.add(polar(w, .78, h)), .075, w * 2);
        }
    }

    public static void aim(Pen p, List<Vec3> path, Vec3 landing) {
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1).add(0, .12, 0), b = path.get(i).add(0, .12, 0);
            double near = Math.clamp((a.distanceTo(p.eye) - 1.4) / 1.6, 0, 1);
            if (near <= 0) continue;
            p.ink(i % 2 == 0 ? Ramp.WHITE : Ramp.GUARD, .85 * near).seed(i);
            p.streak(a.lerp(b, .15), a.lerp(b, .75), Math.min(.075, .02 + a.distanceTo(p.eye) * .003));
        }
        p.ink(Ramp.GUARD).place(.97).shade(-.2).seed(3);
        p.ring(landing.add(0, .06, 0), X, Z, 1.05 + .06 * Math.sin(p.now * .3), .12);
        p.ink(Ramp.WHITE);
        p.ring(landing.add(0, .07, 0), X, Z, .7 + .06 * Math.sin(p.now * .3), .05);
        p.shaft(landing, landing.add(0, 1.5, 0), .05);
    }
}
