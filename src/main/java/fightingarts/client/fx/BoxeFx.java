package fightingarts.client.fx;

import fightingarts.Boxe;
import fightingarts.client.fx.Pen.Rib;
import fightingarts.client.fx.Pen.Sink;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import static fightingarts.client.fx.Pen.*;

/**
 * Os desenhos do Boxe. Sem fogo, o soco e ar e couro: branco, areia e faisca. Com fogo, cada efeito tem miolo branco fino, laranja,
 * uma borda escura, fumaca que reage a luz do lugar e linguas soltas. Tudo some com gone (dissolve), nunca de uma vez.
 * t = ticks desde o comeco, life = duracao, k = t / life de 0 a 1, light = luz do lugar.
 */
public final class BoxeFx {
    private static final Vec3 X = new Vec3(1, 0, 0), Z = new Vec3(0, 0, 1);

    private BoxeFx() {}

    // ================================================================ PECAS

    /** Branco, couro e poeira sao tinta: tem cor e nao brilham. So o fogo brilha, e por isso ele aparece. */
    private static Pen ink(Pen p, Ramp r, double alpha, double gone) {
        p.ink(r, alpha, gone);
        return switch (r) {
            case WHITE, WEB -> p.place(.92);
            case FLESH, AIR, STEAM -> p.place(.86);
            default -> p;
        };
    }

    private static Pen ink(Pen p, Ramp r, double alpha) { return ink(p, r, alpha, 0); }

    private static Pen ink(Pen p, Ramp r) { return ink(p, r, 1, 0); }

    private static Ramp heat(int i) { return i % 4 == 0 ? Ramp.SPARK : i % 4 == 3 ? Ramp.CRIMSON : Ramp.FIRE; }

    private static void tongue(Pen p, Vec3 at, double size, int i, double roll) {
        Cell c = i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1;
        p.board(c, p.loop(c, .55, i * 3), at, size, roll);
    }

    /** Chamas em pe numa roda. */
    private static void fence(Pen p, Vec3 at, double r, int count, double high, double k, double spin, long seed) {
        if (k <= 0 || k >= 1) return;
        for (int i = 0; i < count; i++) {
            double w = i * Math.TAU / count + spin, q = .6 + .5 * chance(seed, i), own = Math.clamp(k * (1 + .4 * chance(seed, i + 30)), 0, 1);
            Cell c = i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1;
            ink(p, heat(i), 1, ease((own - .45) / .55)).seed(seed + i);
            p.standing(Sink.LIGHT, c, p.loop(c, .5, i * 3), at.add(polar(w, r * (.94 + .1 * chance(seed, i + 9)), 0)), high * q * .8, high * q * out(own * 4) * (1 - .4 * own));
        }
    }

    /** Brasas que sobem torcendo. */
    private static void embers(Pen p, Vec3 o, double r, double high, int count, double size, double t, double life, long seed) {
        for (int i = 0; i < count; i++) {
            double k = (t - 3 * chance(seed, i + 70)) / (life * (.55 + .45 * chance(seed, i)));
            if (k <= 0 || k >= 1) continue;
            double w = i * 2.39996 + t * .12 * (i % 2 == 0 ? 1 : -1), q = .4 + .6 * chance(seed, i + 20);
            Vec3 at = o.add(polar(w, r * q * (.4 + .6 * out(k)), high * q * out(k)));
            ink(p, i % 3 == 0 ? Ramp.SPARK : Ramp.FIRE, 1, ease((k - .4) / .6)).seed(seed + i);
            p.streak(at.add(polar(w - .4, -.06, -size * 2.4)), at, size * (1.1 - k));
        }
    }

    /** Penas que caem balancando, acesas na borda. */
    private static void feathers(Pen p, Vec3 o, double r, double high, int count, double size, double t, double life, long seed) {
        for (int i = 0; i < count; i++) {
            double k = (t - 4 * chance(seed, i + 7)) / (life * (.7 + .3 * chance(seed, i)));
            if (k <= 0 || k >= 1) continue;
            double w = i * 2.39996 + seed, sway = Math.sin(t * .22 + i * 1.7), q = .35 + .65 * chance(seed, i + 20);
            Vec3 at = o.add(polar(w, r * q * out(k * 1.6), high * q * out(k * 2.2) - 1.5 * k * k)).add(polar(w + 1.57, .22 * sway, 0));
            ink(p, heat(i), 1, ease((k - .6) / .4)).seed(seed + i);
            p.board(Cell.FEATHER, i % 8, at, size * (.7 + .5 * q), .9 * sway + i);
        }
    }

    /** Uma fita que se enrola num caminho. */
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

    /** Uma volta em torno de um eixo, com cabeca e cauda. */
    private static void arc(Pen p, Vec3 o, Vec3 x, Vec3 y, double r, double head, double length, double thick, double gone) {
        int n = Math.clamp((int) (Math.abs(length) * r * 5), 10, 44);
        Rib[] ribs = new Rib[n + 1];
        for (int i = 0; i <= n; i++) {
            double s = (double) i / n, full = s * Math.min(1, (1 - s) * 8 + .15);
            Vec3 e = turn(x, y, head - length * (1 - s));
            ribs[i] = new Rib(o.add(e.scale(r * (1 - thick * full))), o.add(e.scale(r)), 1, gone + .55 * (1 - s) * (1 - s));
        }
        p.wake(ribs);
    }

    /** Anel que abre e afina. */
    private static void pulse(Pen p, Ramp ink, Vec3 o, Vec3 x, Vec3 y, double r, double w, double slope, double q, long seed) {
        if (q <= 0 || q >= 1) return;
        ink(p, ink, 1, ease(q)).seed(seed);
        p.ring(o, x, y, r * out(q), w * (1 - q) + .015, slope * (1 - q));
    }

    /** O estalo branco no ponto do golpe. */
    private static void star(Pen p, Vec3 at, double size, double t, double n, boolean fire, long seed) {
        if (t < 0 || t >= n) return;
        Cell c = size > .8 ? Cell.BURST_BIG : size > .45 ? Cell.BURST_1 : Cell.BURST_0;
        ink(p, fire ? Ramp.SPARK : Ramp.WHITE).seed(seed);
        p.board(c, frame(c, t / n), at, size * (.8 + .3 * out(t / 3)), chance(seed, 1) * 6);
    }

    // ================================================================ PUNHOS

    /** Fogo que mora na luva desperta. */
    public static void fist(Pen p, Vec3 wrist, Vec3 fist, double k, double light, long seed) {
        if (k <= .02) return;
        for (int i = 0; i < 5; i++) {
            double rise = (p.now * .09 + i / 5.0) % 1;
            Vec3 at = wrist.lerp(fist, .5 + .6 * ((i * .37 + .2) % 1)).add(polar(i * 2.4 + p.now * .05, .13 + .05 * rise, .03 + .30 * rise * k));
            ink(p, heat(i), .9, .12 + .88 * ease((rise - .35) / .65)).seed(seed + i);
            tongue(p, at, (.20 - .07 * rise) * (.6 + .4 * k), i, .15 * Math.sin(p.now * .3 + i));
        }
        ink(p, Ramp.SPARK, .42 * k).seed(seed);
        p.board(Cell.GLOW, 0, fist, .32 + .03 * Math.sin(p.now * .9), 0);
        for (int i = 0; i < 3; i++) {
            double q = (p.now * .045 + i / 3.0) % 1;
            ink(p, i == 0 ? Ramp.SPARK : Ramp.FIRE, Math.sin(Math.PI * q) * k).seed(seed + i);
            Vec3 at = fist.add(polar(i * 1.9 + q * 3, .14 + .2 * q, .9 * q));
            p.streak(at.add(0, -.05, 0), at, .016);
        }
        double q = (p.now * .04) % 1;
        ink(p, Ramp.SMOKE, .3 * Math.sin(Math.PI * q) * k, .3 * q).place(light).seed(seed + (long) (p.now * .04));
        p.board(Sink.SMOKE, Cell.PUFF_1, frame(Cell.PUFF_1, q), fist.add(0, .35 + .8 * q, 0), .15 + .14 * q, q);
    }

    /** Por onde o punho passou de verdade. Da costela mais velha para a mais nova. */
    public static void trail(Pen p, List<Vec3> path, double[] age, boolean fire, double power, long seed) {
        int n = path.size();
        if (n < 3) return;
        for (int layer = 0; layer < (fire ? 3 : 2); layer++) {
            Rib[] ribs = new Rib[n];
            for (int i = 0; i < n; i++) {
                Vec3 a = path.get(Math.max(0, i - 1)), b = path.get(Math.min(n - 1, i + 1)), d = b.subtract(a), at = path.get(i);
                double s = (double) i / (n - 1), half = (layer == 0 ? .19 : layer == 1 ? .07 : .27) * (.15 + .85 * s);
                Vec3 w = d.lengthSqr() < 1e-8 ? p.right : p.facing(d.normalize(), at);
                ribs[i] = new Rib(at.subtract(w.scale(half)), at.add(w.scale(half)), power * Math.min(1, s * 5), Math.clamp(age[i] * age[i] * 1.05 + (layer == 2 ? .25 : 0), 0, 1.1));
            }
            ink(p, layer == 1 ? Ramp.WHITE : layer == 2 ? Ramp.CRIMSON : fire ? Ramp.FIRE : Ramp.FLESH, layer == 1 ? .9 : fire ? .9 : .5).seed(seed + layer);
            p.wake(ribs);
        }
    }

    /** Os cliques: 1 jab, 2 cruzado, 3 o soco para cima. */
    public static void swing(Pen p, Vec3 o, Vec3 look, int n, boolean fire, boolean own, double t, double life, long seed) {
        Vec3 d = new Vec3(look.x, look.y * (own ? 1 : .6), look.z).normalize(), x = side(d), y = x.cross(d);
        double k = t / life;
        if (n < 3) {
            thrust(p, o.add(x.scale(n == 1 ? -.12 : .16)), d, n == 1 ? 2.2 : 2.5, n == 1 ? .42 : .58, fire, own, t, life, seed);
            return;
        }
        // Uma meia-lua que nasce embaixo e sobe na frente do rosto.
        Vec3 up = y.scale(-1).dot(UP) > 0 ? y.scale(-1) : y, c = o.add(d.scale(own ? 1.3 : .55)).add(0, own ? .1 : .15, 0);
        Vec3 low = up.scale(-1).add(d.scale(.15)).normalize(), ahead = d.add(x.scale(.28)).normalize();
        ink(p, fire ? Ramp.FIRE : Ramp.FLESH, fire ? 1 : .8).seed(seed);
        p.slash(c, low, ahead, own ? 1.0 : 1.35, -.15, Math.PI * .95, .36, k);
        ink(p, fire ? Ramp.CRIMSON : Ramp.WEB).seed(seed + 2);
        p.slash(c, low, ahead, own ? .82 : 1.1, -.3, Math.PI * .9, .2, k * 1.08);
        ink(p, Ramp.WHITE).seed(seed + 4);
        p.slash(c, low, ahead, own ? 1.02 : 1.4, 0, Math.PI, .07, k * 1.16);
        for (int i = 0; i < 2; i++) pulse(p, i == 0 ? Ramp.WHITE : fire ? Ramp.FIRE : Ramp.FLESH, c.add(ahead.scale(.7)).add(0, .6 + .5 * i, 0), X, Z, .8 - .15 * i, .18, .5, (t - 1.5 - i) / 7, seed + i);
        if (fire) embers(p, c.add(d.scale(.6)), .7, 1.6, 10, .026, t - 1, 12, seed);
    }

    /** Um soco reto: o ar e empurrado em cones na frente do punho. */
    private static void thrust(Pen p, Vec3 o, Vec3 d, double far, double size, boolean fire, boolean own, double t, double life, long seed) {
        Vec3 x = side(d), y = x.cross(d), a = o.add(d.scale(own ? 1.15 : .75)), b = o.add(d.scale(own ? far + .5 : far));
        double k = t / life, go = out(t / 2.2), fade = ease((k - .2) / .8);
        Vec3 head = a.lerp(b, go);
        ink(p, fire ? Ramp.FIRE : Ramp.FLESH, fire ? .85 : .5, fade).seed(seed);
        p.shaft(a, head, size * .24 * (1 - .5 * k));
        ink(p, Ramp.WHITE, .9, fade).seed(seed + 1);
        p.shaft(a.lerp(head, .3), head, size * .07 * (1 - .5 * k));
        for (int i = 0; i < 2; i++) pulse(p, i == 0 ? Ramp.WHITE : fire ? Ramp.FIRE : Ramp.FLESH, a.lerp(b, .95 - .4 * i), x, y, size * (1.15 - .3 * i), .20, -.7, (t - .6 - i * .8) / 6, seed + i);
        for (int i = 0; i < 5; i++) {
            Vec3 w = turn(x, y, i * 1.2566 + seed).scale(size * (.45 + .3 * chance(seed, i)));
            ink(p, Ramp.WHITE, .8, ease((k - .1) / .7)).seed(seed + i);
            p.streak(a.add(w), a.lerp(head, .9).add(w.scale(.55)), .014);
        }
        if (fire) for (int i = 0; i < 5; i++) {
            double q = (t - .5 - .25 * i) / 8;
            if (q <= 0 || q >= 1) continue;
            ink(p, heat(i), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, a.lerp(b, .35 + .16 * i).add(turn(x, y, i * 2.4).scale(.2 * q)).add(0, .35 * q, 0), size * (.48 + .3 * q), i, i);
        }
    }

    /** Um soco da barragem. n par = punho direito. */
    public static void jab(Pen p, Vec3 o, Vec3 look, int n, boolean fire, boolean own, double t, double life, long seed) {
        Vec3 x = side(look), y = x.cross(look);
        double s = n % 2 == 0 ? 1 : -1;
        Vec3 from = o.add(x.scale(s * (own ? .34 : .24))).add(y.scale(.12 * (chance(seed, 2) - .5)));
        Vec3 d = o.add(look.scale(own ? 4.6 : 3)).subtract(from).normalize();
        thrust(p, from, d, 2.3, .46, fire, own, t, life, seed);
    }

    /** O direto que fecha a barragem ou a investida: o corpo inteiro atras de um punho. */
    public static void straight(Pen p, Vec3 from, Vec3 way, boolean fire, boolean own, double light, double t, double life, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d), a = from.add(d.scale(own ? 1.4 : .8));
        double k = t / life, far = 3.6, head = out(t / 2.6), fade = ease((k - .2) / .7);
        ink(p, fire ? Ramp.FIRE : Ramp.FLESH, fire ? 1 : .7, fade).seed(seed);
        p.beam(a, a.add(d.scale(far * head)), .40 * (1 - .5 * k));
        ink(p, Ramp.WHITE, 1, fade).seed(seed + 1);
        p.beam(a, a.add(d.scale(far * head)), .15 * (1 - .5 * k));
        for (int i = 0; i < 4; i++) pulse(p, i % 2 == 0 ? Ramp.WHITE : fire ? Ramp.FIRE : Ramp.FLESH, a.add(d.scale(.4 + .85 * i)), x, y, 1.0 + .28 * i, .38, -.9, (t - .4 - i * .8) / 9, seed + i);
        for (int i = 0; i < 3; i++) {
            ink(p, i == 0 ? Ramp.WHITE : fire ? heat(i + 1) : Ramp.FLESH, .9).seed(seed + i);
            helix(p, a, d, far + .8, .25, 1.0, 1.1, i * 2.09 - t * .5, ease((t - 3) / 10) * .9, head, .3, fade);
        }
        ink(p, Ramp.SPARK);
        p.sparks(a.add(d.scale(1.2)), d, .8, 18, 3.4, t, 11, .024, seed);
        if (fire) for (int i = 0; i < 16; i++) {
            double u = chance(seed, i), q = (t - u * 3) / (9 + 5 * chance(seed, i + 40));
            if (q <= 0 || q >= 1) continue;
            ink(p, heat(i), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, a.add(d.scale(far * u)).add(turn(x, y, i * 2.4).scale((.2 + .6 * u) * out(q))).add(0, .6 * q, 0), .40 - .18 * q, i, i);
        }
        ink(p, fire ? Ramp.SMOKE : Ramp.DUSTY, .7).place(light);
        for (int i = 0; i < 2; i++) p.smoke(a.add(d.scale(1.2 + 1.4 * i)), .5, .5, 3, .42, (t - 2 - i) / 15, seed + i);
    }

    /** O gancho saltado: um arco largo da direita dele para a esquerda, na altura do queixo. */
    public static void hook(Pen p, Vec3 o, Vec3 way, boolean fire, boolean own, double light, double t, double life, long seed) {
        Vec3 f = flat(way), s = side(f);
        double k = t / life;
        Vec3 tilt = f.add(0, own ? .12 : .18, 0).normalize();
        ink(p, fire ? Ramp.FIRE : Ramp.FLESH).seed(seed);
        p.slash(o, s, tilt, 2.3, -.4, Math.PI + .2, .36, k);
        ink(p, fire ? Ramp.CRIMSON : Ramp.WEB).seed(seed + 2);
        p.slash(o, s, tilt, 1.95, -.6, Math.PI, .2, k * 1.08);
        ink(p, Ramp.WHITE).seed(seed + 4);
        p.slash(o, s, tilt, 2.35, -.2, Math.PI + .2, .07, k * 1.16);
        Vec3 hit = o.add(f.scale(1.9));
        pulse(p, Ramp.WHITE, hit, f, UP, 1.5, .3, .6, (t - .5) / 9, seed);
        pulse(p, fire ? Ramp.FIRE : Ramp.FLESH, hit.subtract(s.scale(.5)), f, UP, 1.1, .22, .6, (t - 1.5) / 9, seed + 1);
        ink(p, Ramp.SPARK);
        p.sparks(hit, s.scale(-1), .8, 16, 3, t, 11, .024, seed);
        if (fire) embers(p, hit, 1.2, .9, 14, .03, t - 1, 13, seed);
    }

    /** Um golpe entrou. how: 0 leve, 1 medio, 2 pesado, 3 de fogo, 4 tiro que apaga no alvo. */
    public static void contact(Pen p, Vec3 at, Vec3 way, int how, boolean fire, boolean own, double light, double t, double life, long seed) {
        Vec3 d = way.lengthSqr() < 1e-6 ? UP : way.normalize(), x = side(d), y = x.cross(d);
        double size = new double[]{.38, .56, .95, 1.15, .42}[how] * (own ? .46 : .8), n = how == 2 || how == 3 ? 9 : 6;
        fire |= how >= 3;
        star(p, at, size, t, n, fire, seed);
        pulse(p, Ramp.WHITE, at, x, y, size * 1.7, .17 * size, .35, t / n, seed + 1);
        ink(p, Ramp.SPARK);
        p.sparks(at, d, 1.0, 5 + (how % 4) * 6, .9 + (how % 4) * .8, t, 7 + 2 * (how % 4), .018 + .005 * (how % 4), seed);
        if (how == 2 || how == 3) {
            for (int i = 0; i < 2; i++) pulse(p, fire ? Ramp.FIRE : Ramp.FLESH, at.add(d.scale(.7 + 1.1 * i)), x, y, 1.6 - .4 * i, .26, .7, (t - 1 - i * 1.5) / 9, seed + i);
            // Riscos pretos de gibi atras do golpe, um desenho so.
            if (t < 3) for (int i = 0; i < 7; i++) {
                Vec3 e = turn(x, y, i * .8976 + seed).add(d.scale(-.35)).normalize();
                ink(p, Ramp.INK, 1, t / 3).place(.9).shade(-1).seed(seed + i);
                p.spike(at.add(e.scale(size * 1.0)), at.add(e.scale(size * (1.9 + chance(seed, i)))), .035);
            }
        }
        if (!fire) {
            if (how == 2) { ink(p, Ramp.DUSTY, .7).place(light); p.smoke(at, .4, .4, 4, .34, (t - 2) / 14, seed); }
            return;
        }
        for (int i = 0; i < 4 + (how % 4) * 4; i++) {
            double q = (t - .8 * chance(seed, i)) / (life * (.6 + .4 * chance(seed, i + 9)));
            if (q <= 0 || q >= 1) continue;
            ink(p, heat(i), 1, ease((q - .25) / .75)).seed(seed + i);
            tongue(p, at.add(turn(x, y, i * 2.39996).scale(size * out(q) * (.4 + .6 * chance(seed, i + 20)))).add(d.scale(size * out(q))).add(0, .5 * q, 0), size * (.40 - .15 * q), i, i * 1.3);
        }
        ink(p, Ramp.SMOKE).place(light);
        p.smoke(at, size * .7, .8, 3 + how % 4, .28 + .12 * (how % 4), (t - 3) / 16, seed);
    }

    // ================================================================ TECLA 1

    /** Shoryuken. now = onde ele esta. O ar (ou o fogo) se enrola atras do punho; desperto, um dragao sem rosto: uma coluna inteira. */
    public static void rise(Pen p, Vec3 from, Vec3 now, Vec3 way, boolean fire, boolean hot, boolean own, double light, double t, double life, long seed) {
        Vec3 f = flat(way);
        double k = t / life, high = Math.max(.6, now.y - from.y + 2.1), fade = ease((k - .38) / .5), up = out(t / 7);
        boolean lit = fire || hot;
        Vec3 base = from.add(f.scale(.25));
        ink(p, lit ? Ramp.SMOKE : Ramp.DUSTY).place(light);
        p.dust(from, 1.9, 13, .46, t / 17, seed);
        for (int i = 0; i < 3; i++) pulse(p, i == 0 ? Ramp.WHITE : lit ? Ramp.FIRE : Ramp.FLESH, from.add(0, .1 + .5 * i * up, 0), X, Z, 2.0 - .35 * i, .30, .4, (t - i * 1.1) / 10, seed + i);
        // Tres fitas que sobem girando com ele. O raio fecha em cima, no punho.
        for (int i = 0; i < (fire ? 5 : 3); i++) {
            double r = own ? 1.25 : 1;
            ink(p, i == 0 ? Ramp.WHITE : lit ? heat(i + 1) : i == 1 ? Ramp.FLESH : Ramp.SPARK, lit || i == 0 ? 1 : .8).seed(seed + i);
            helix(p, base, UP, high, (fire ? 1.55 : 1.15) * r, .42 * r, 1.5, i * Math.TAU / (fire ? 5 : 3) + t * .62, ease((t - 6) / (life - 12)) * .92, up, i == 0 ? .16 : fire ? .55 : .36, fade);
        }
        // O rasgo reto do punho, do chao ao ponto mais alto.
        if (!own) {
            ink(p, Ramp.WHITE, 1, ease((t - 3) / 9)).seed(seed + 8);
            p.shaft(base.add(f.scale(.35)), base.add(f.scale(.35)).add(0, high * up, 0), .10);
        }
        ink(p, Ramp.SPARK);
        p.sparks(base.add(0, 1, 0), UP, .7, fire ? 30 : 14, high * .9, t, 14, .026, seed);
        if (!lit) return;
        if (fire) {
            ink(p, Ramp.FIRE, .95, ease((t - 5) / (life - 10))).seed(seed + 20);
            p.floor(Cell.CRACK_0, 0, from.add(0, .02, 0), 2.1, seed);
            fence(p, from, 1.35 + .5 * out(k), 14, 1.5, t / (life * .9), t * .06, seed + 30);
        }
        for (int i = 0; i < (fire ? 42 : 16); i++) {
            double u = chance(seed, i), q = (t - u * 7) / (life * (.35 + .35 * chance(seed, i + 40)));
            if (q <= 0 || q >= 1) continue;
            double w = i * 2.39996 + t * .35, r = (1.15 - .75 * u) * (.5 + .6 * out(q)) * (own ? 1.5 : 1);
            ink(p, heat(i), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, base.add(polar(w, r, high * u + 1.1 * q)), (fire ? .62 : .40) * (1.1 - .6 * q), i, .3 * Math.sin(w));
        }
        ink(p, Ramp.SMOKE).place(light);
        p.smoke(base.add(0, high * .8, 0), .9, 1.8, fire ? 8 : 3, .6, (t - 8) / (life - 8), seed);
        embers(p, base, 1.6, high + 1.2, fire ? 26 : 10, .03, t, life, seed);
    }

    /** Chegada do Shoryuken. wrong = nao acertou ninguem e cai torto. */
    public static void land(Pen p, Vec3 feet, boolean wrong, boolean fire, double light, double t, double life, long seed) {
        ink(p, Ramp.DUSTY).place(light);
        p.dust(feet, wrong ? 1.9 : 1.4, wrong ? 14 : 9, .40, t / 17, seed);
        pulse(p, fire ? Ramp.FIRE : Ramp.WHITE, feet.add(0, .1, 0), X, Z, 1.5, .16, .3, t / 10, seed);
    }

    // ================================================================ TECLA 2 DESPERTA

    /** Um tiro de fogo: um corte em meia-lua com a cabeca branca e a cauda que se desfaz. last = o direto, um corte em pe e bem maior. */
    public static void bolt(Pen p, Vec3 from, Vec3 to, double speed, boolean last, boolean own, double light, double t, long seed) {
        Vec3 way = to.subtract(from);
        double far = way.length();
        if (far < .1) return;
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d);
        double end = far / speed, head = Math.min(far, t * speed), size = last ? 2.1 : 1, fade = ease((t - end) / 4);
        Vec3 at = from.add(d.scale(head)), tail = from.add(d.scale(Math.max(own ? Math.min(head, 1.2) : 0, head - (last ? 4.6 : 1.7))));
        if (fade < 1) {
            ink(p, Ramp.CRIMSON, .9, fade).seed(seed);
            p.shaft(tail, at, (last ? .30 : .17) * size);
            ink(p, Ramp.FIRE, 1, fade).seed(seed + 1);
            p.shaft(tail.lerp(at, .25), at.add(d.scale(.1)), (last ? .21 : .11) * size);
            ink(p, Ramp.WHITE, 1, fade).seed(seed + 2);
            p.shaft(tail.lerp(at, .6), at.add(d.scale(.16)), (last ? .09 : .05) * size);
        }
        // O corte: uma meia-lua de fogo, cada uma inclinada para um lado.
        double lean = last ? 1.57 : (seed % 2 == 0 ? .55 : -.55) + .3 * (chance(seed, 5) - .5), grow = (last ? 1 : own ? 1.15 : 1.6) * (.5 + .5 * out(t / 2.5));
        Vec3 s = turn(x, y, lean);
        if (fade < 1) for (int layer = 0; layer < 3; layer++) {
            int n = 14;
            Rib[] ribs = new Rib[n + 1];
            for (int i = 0; i <= n; i++) {
                double u = (double) i / n * 2 - 1, bow = 1 - u * u, thick = (layer == 2 ? .12 : .56 - .16 * layer) * (.05 + bow) * size * Math.max(1, grow * .8);
                Vec3 edge = at.add(s.scale(u * .72 * size * grow)).add(d.scale((.52 * bow - .22) * size * grow));
                ribs[i] = new Rib(edge.subtract(d.scale(thick)), edge, 1, fade + .15 * (1 - bow));
            }
            ink(p, layer == 2 ? Ramp.WHITE : layer == 0 ? Ramp.CRIMSON : Ramp.FIRE).seed(seed + 20 + layer);
            p.wake(ribs);
        }
        if (t < end) {
            ink(p, Ramp.SPARK, .9).seed(seed);
            p.board(Cell.GLOW, 0, at, .34 * size, 0);
            ink(p, Ramp.FIRE).seed(seed + 3);
            tongue(p, at.add(d.scale(-.12)), .30 * size, 1, t);
            ink(p, Ramp.WHITE);
            tongue(p, at, .15 * size, 0, -t);
        }
        for (int i = 0; i < (last ? 16 : 7); i++) {
            double when = i * far / (last ? 16 : 7) / speed, q = (t - when) / (last ? 12 : 8);
            if (q <= 0 || q >= 1 || own && i == 0) continue;
            ink(p, heat(i), 1, ease((q - .15) / .85)).seed(seed + i);
            tongue(p, from.add(d.scale(when * speed)).add(turn(x, y, i * 2.4).scale(.22 * size * q)).add(0, .3 * q, 0), (.24 - .12 * q) * size, i, i);
        }
        if (last) for (int i = 0; i < 3; i++) pulse(p, i == 1 ? Ramp.FIRE : Ramp.WHITE, from.add(d.scale(1.4 + 3 * i)), x, y, 1.1 + .2 * i, .3, -.8, (t - i * 1.5) / 9, seed + i);
        else pulse(p, Ramp.FIRE, from.add(d.scale(.9)), x, y, .55, .14, -.7, t / 6, seed);
        if (t > end) star(p, to.subtract(d.scale(.15)), last ? 1.3 : .55, t - end, 7, true, seed);
        if (last && t > end) { ink(p, Ramp.SPARK); p.sparks(to, d.scale(-1), 1.3, 18, 3, t - end, 10, .026, seed); }
        ink(p, Ramp.SMOKE, .6).place(light);
        if (last) for (int i = 0; i < 3; i++) p.smoke(from.add(d.scale(far * (.2 + .3 * i))), .4, .6, 3, .4, (t - 3 - i * 1.5) / 14, seed + i);
    }

    // ================================================================ TECLA 3

    /** As duas maos fecham na cabeca. */
    public static void grab(Pen p, Vec3 at, boolean own, double t, double life, long seed) {
        double k = t / life;
        for (int i = 0; i < 8; i++) {
            Vec3 w = polar(i * .7854 + .3, 1, .3 * Math.sin(i * 2.1));
            ink(p, Ramp.WHITE, 1, ease(k)).seed(seed + i);
            p.streak(at.add(w.scale(1.1 - .7 * out(k))), at.add(w.scale(.8 - .55 * out(k))), .02);
        }
        pulse(p, Ramp.FLESH, at, X, Z, .7, .12, 0, 1 - k, seed);
    }

    /** O joelho na cara: um leque para cima, estrelas que giram e o chao que treme. */
    public static void knee(Pen p, Vec3 at, Vec3 way, int second, boolean fire, boolean own, double light, double t, double life, long seed) {
        Vec3 f = flat(way), s = side(f), u = UP.add(f.scale(.25)).normalize();
        double k = t / life;
        // O clarao nasce acima do joelho: a coxa levantada e o que se ve.
        contact(p, at.add(u.scale(.35)), u, 1, fire, own, light, t, life, seed);
        ink(p, fire ? Ramp.FIRE : Ramp.WHITE, 1, ease((k - .2) / .7)).seed(seed + 2);
        for (int i = -2; i <= 2; i++) p.shaft(at.add(u.scale(.15)), at.add(u.scale((1.7 - .22 * i * i) * out(t / 3))).add(s.scale(.42 * i * out(t / 3))), .07 * (1 - .6 * k));
        // Estrelinhas de tontura em volta da cabeca.
        for (int i = 0; i < 5; i++) {
            double w = i * 1.2566 + t * .42;
            ink(p, i % 2 == 0 ? Ramp.GOLD : Ramp.WHITE, Math.min(1, t / 3) * (1 - ease((k - .6) / .4)));
            p.board(Cell.TWINKLE, (int) (t * .8 + i) % 6, at.add(f.scale(.4 * out(k))).add(polar(w, .62, .32 + .08 * Math.sin(w * 2))), .17, w);
        }
        for (int i = 0; i < 2; i++) pulse(p, i == 0 ? Ramp.WHITE : Ramp.SPARK, at.add(u.scale(.5 + .6 * i)), s, f, 1.3 - .3 * i, .2, .5, (t - i * 1.3) / 9, seed + i);
    }

    /** A Palma de Fogo: uma mao aberta feita de chama voa da mao dele. */
    public static void palm(Pen p, Vec3 from, Vec3 way, double far, boolean own, double light, double t, double life, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d).dot(UP) > 0 ? x.cross(d) : d.cross(x);
        double k = t / life, go = out(t / 9), grow = .55 + 1.05 * out(t / 8), fade = ease((t - 9) / 12);
        Vec3 o = from.add(d.scale(own ? .8 + (far - 1.4) * go : (far - .8) * go));
        // Os dedos: cada um e uma lamina de fogo mais comprida no meio. O polegar sai para o lado.
        double[][] tips = {{-.62, .62, .62}, {-.24, 1.10, .74}, {.14, 1.18, .76}, {.50, .98, .66}, {.98, .12, .54}};
        for (int layer = 0; layer < 3; layer++) for (int i = 0; i < 5; i++) {
            double wide = (layer == 0 ? .21 : layer == 1 ? .15 : .06) * grow;
            Vec3 root = o.add(x.scale((i == 4 ? .34 : tips[i][0] * .72) * grow)).add(y.scale((i == 4 ? -.24 : .12) * grow));
            Vec3 tip = o.add(x.scale(tips[i][0] * grow)).add(y.scale((tips[i][1] - .1) * grow)).add(d.scale(-.25 * grow + .08 * Math.sin(t * .8 + i)));
            plume(p, root, tip, x, wide, layer == 0 ? Ramp.CRIMSON : layer == 1 ? Ramp.FIRE : Ramp.WHITE, fade + .12 * (2 - layer) * .5, seed + i + layer * 9);
        }
        for (int i = 0; i < 14; i++) {
            Vec3 at = o.add(turn(x, y, i * 2.39996).scale(.46 * grow * Math.sqrt((i + .5) / 14))).add(y.scale(-.12 * grow));
            ink(p, i % 3 == 0 ? Ramp.SPARK : Ramp.FIRE, 1, fade).seed(seed + 40 + i);
            tongue(p, at, .34 * grow, i, i);
        }
        ink(p, Ramp.WHITE, 1, fade).seed(seed + 60);
        p.board(Cell.GLOW, 0, o, .55 * grow, 0);
        // O jato que empurra a mao.
        for (int i = 0; i < 3; i++) {
            ink(p, i == 0 ? Ramp.WHITE : heat(i + 1), 1).seed(seed + i);
            helix(p, from, d, far * go, .2, 1.0, 1.4, i * 2.09 - t * .4, ease((t - 5) / 12) * .95, 1, .4, ease((t - 7) / 12));
        }
        ink(p, Ramp.FIRE, 1, ease((t - 4) / 10)).seed(seed + 5);
        p.beam(from.add(d.scale(own ? .8 : 0)), o, .36);
        for (int i = 0; i < 4; i++) pulse(p, i % 2 == 0 ? Ramp.WHITE : Ramp.FIRE, from.add(d.scale(.6 + i * 1.5)), x, y, 1.2 + .35 * i, .42, -.9, (t - i * 1.1) / 11, seed + i);
        star(p, from, 1.2, t, 8, true, seed);
        for (int i = 0; i < 26; i++) {
            double u = chance(seed, i), q = (t - u * 6) / (life * (.35 + .35 * chance(seed, i + 40)));
            if (q <= 0 || q >= 1) continue;
            ink(p, heat(i), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, from.add(d.scale(far * u)).add(turn(x, y, i * 2.4).scale((.3 + .9 * u) * out(q))).add(0, .8 * q, 0), .46 - .2 * q, i, i);
        }
        ink(p, Ramp.SPARK);
        p.sparks(from.add(d), d, .9, 28, far * .8, t, 15, .03, seed);
        ink(p, Ramp.SMOKE).place(light);
        for (int i = 0; i < 3; i++) p.smoke(from.add(d.scale(1.2 + 2 * i)), .7, 1, 4, .55, (t - 6 - i) / 20, seed + i);
    }

    // ================================================================ TECLA 4

    /** A investida: ar comprimido na frente dos ombros, e poeira (ou fogo) atras. */
    public static void dash(Pen p, Vec3 from, Vec3 now, Vec3 way, boolean fire, boolean own, double light, double t, double life, long seed) {
        Vec3 d = flat(way), x = side(d), body = now.add(0, 1, 0);
        ink(p, Ramp.DUSTY).place(light);
        p.dust(from.subtract(d.scale(.3)), 1.5, 12, .46, t / 15, seed);
        pulse(p, Ramp.WHITE, from.add(0, .9, 0), x, UP, 1.5, .28, .6, t / 10, seed);
        double k = t / life, fade = ease((k - .65) / .35);
        if (!own && fade < 1) {
            // A concha de ar que ele empurra com a guarda, larga e curta.
            for (int i = 0; i < 3; i++) {
                double q = (t * .22 + i / 3.0) % 1;
                ink(p, i == 0 ? Ramp.WHITE : fire ? Ramp.FIRE : Ramp.FLESH, .6 * Math.sin(Math.PI * q), Math.max(fade, q * .7)).seed(seed + i);
                p.ring(body.add(d.scale(1.15 - 1.3 * q)), x, UP, .45 + .85 * q, .10 * (1 - q) + .02, -.5);
            }
        }
        for (int i = 0; i < 14; i++) {
            double lag = .25 + .6 * chance(seed, i + 30);
            Vec3 s = x.scale((chance(seed, i) - .5) * (own ? 3.4 : 1.5)).add(0, .1 + 1.7 * chance(seed, i + 9), 0);
            if (own && s.multiply(1, 0, 1).length() < .5) continue;
            ink(p, i % 3 == 0 ? Ramp.WHITE : fire ? heat(i) : Ramp.FLESH, .8, Math.max(fade, .12)).seed(seed + i);
            p.streak(from.lerp(now, 1 - lag * Math.min(1, 3 / Math.max(3, from.distanceTo(now)) )).add(s), now.add(s.scale(.9)).add(d.scale(own ? 1.4 : .1)), .024);
        }
        if (!fire) return;
        for (int i = 0; i < 16; i++) {
            double when = i * .8, q = (t - when) / 10;
            if (q <= 0 || q >= 1) continue;
            Vec3 at = from.lerp(now, Math.min(1, when / Math.max(1, Math.min(t, life - 4))));
            ink(p, heat(i), 1, ease((q - .15) / .85)).seed(seed + i);
            tongue(p, at.add(x.scale(.5 * (chance(seed, i) - .5))).add(0, .35 + .9 * chance(seed, i + 5) + .5 * q, 0), .55 - .28 * q, i, i);
        }
    }

    /** Um pedaco do rastro: chamas baixas que balancam, apagam e deixam o chao chamuscado. */
    public static void patch(Pen p, Vec3 at, double r, double light, double t, double life, long seed) {
        double k = t / life, born = out(t / 5), fade = ease((k - .7) / .3);
        ink(p, Ramp.SOOT, .6, ease((k - .8) / .2)).place(light * .6).seed(seed);
        p.floor(Cell.SPLAT, (int) (seed & 1), at.add(0, .012, 0), r * .9, seed);
        for (int i = 0; i < 5; i++) {
            double w = i * 2.39996 + seed, q = r * .75 * Math.sqrt((i + .4) / 5), beat = .85 + .25 * Math.sin(p.now * .5 + i * 2);
            Cell c = i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1;
            ink(p, heat(i), 1, .08 + fade).seed(seed + i);
            p.standing(Sink.LIGHT, c, p.loop(c, .5, i * 3), at.add(polar(w, q, 0)), .36 * born, (.55 + .35 * chance(seed, i)) * born * beat * (1 - .6 * fade));
        }
        double q = (t % 16) / 16;
        embers(p, at, r * .6, 1.3, 3, .02, t % 16, 16, seed + (long) (t / 16));
        ink(p, Ramp.SMOKE, .35 * (1 - fade)).place(light);
        p.smoke(at.add(0, .6, 0), .3, .9, 1, .3, q, seed + (long) (t / 16));
    }

    // ================================================================ PREPAROS

    /** 1 o agacho do Shoryuken, 3 a mao que encosta, 6 o ar puxado antes do soco. */
    public static void wind(Pen p, Vec3 feet, Vec3 eye, Vec3 look, int n, boolean fire, boolean own, double light, double t, double life, long seed) {
        double k = t / life;
        if (n == 1) {
            for (int i = 0; i < 12; i++) {
                double q = Math.min(1, k * 1.2 + .2 * chance(seed, i));
                Vec3 w = polar(i * 2.39996, 1, 0);
                ink(p, fire ? heat(i) : Ramp.WHITE, Math.sin(Math.PI * q)).seed(seed + i);
                p.streak(feet.add(w.scale(1.9 - 1.5 * q)).add(0, .1 + .5 * q, 0), feet.add(w.scale(1.5 - 1.3 * q)).add(0, .15 + .7 * q, 0), .024);
            }
            return;
        }
        Vec3 x = side(look), y = x.cross(look), o = eye.add(0, -.3, 0).add(look.scale(n == 3 ? 1.3 : 1.9));
        if (n == 3) {
            for (int i = 0; i < 8; i++) {
                Vec3 w = turn(x, y, i * .7854 + t * .3);
                ink(p, heat(i), 1, k * .4).seed(seed + i);
                p.streak(o.add(w.scale(1.0 - .8 * k)), o.add(w.scale(.75 - .6 * k)), .024);
            }
            ink(p, Ramp.SPARK, k).seed(seed);
            p.board(Cell.GLOW, 0, o, .2 + .35 * k, 0);
            return;
        }
        // O ar inteiro e sugado para o ponto do soco: fios curvos e aneis que fecham.
        for (int i = 0; i < 26; i++) {
            double q = (t * .09 + chance(seed, i)) % 1, r = 3.1 * (1 - q) + .12, w = i * 2.39996 + q * 2.1;
            Vec3 a = o.add(turn(x, y, w).scale(r)).add(look.scale((chance(seed, i + 9) - .5) * 1.8 * (1 - q)));
            Vec3 b = o.add(turn(x, y, w + .24).scale(r * .78)).add(look.scale((chance(seed, i + 9) - .5) * 1.4 * (1 - q)));
            ink(p, i % 3 == 0 ? Ramp.WHITE : heat(i), Math.sin(Math.PI * q) * Math.min(1, t / 3) * (own ? .7 : 1)).seed(seed + i);
            p.streak(a, b, .020);
        }
        for (int i = 0; i < 2; i++) {
            double q = (t * .11 + i * .5) % 1;
            ink(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, .8 * Math.sin(Math.PI * q) * Math.min(1, t / 3)).seed(seed + i);
            p.ring(o, x, y, 2.3 * (1 - q) + .1, .05 + .05 * q);
        }
        ink(p, Ramp.DUSTY, .8 * k).place(light);
        p.dust(feet, 1.5, 7, .3, (t % 9) / 9, seed + (long) (t / 9));
    }

    // ================================================================ TECLA 5

    /** O fogo junta entre as palmas: a bola cresce em tres pulos, e cada pulo solta um anel. */
    public static void cup(Pen p, Vec3 o, boolean awake, boolean hot, boolean own, double t, double life, long seed) {
        double k = t / life, grow = (.25 + .25 * ease(t / 3) + .25 * ease((t - 4) / 2) + .25 * ease((t - 8) / 2)) * (own ? .55 : 1);
        ball(p, o, (hot ? .46 : .38) * grow * (1 + .06 * Math.sin(t * 1.7)), 0, t, seed);
        for (int i = 0; i < 16; i++) {
            double q = (t * .14 + chance(seed, i)) % 1, r = 1.7 * (1 - q) * (own ? .6 : 1);
            Vec3 w = polar(i * 2.39996 + q * 1.8, 1, 1.1 * (chance(seed, i + 9) - .5)).normalize();
            ink(p, heat(i), Math.sin(Math.PI * q) * Math.min(1, t / 2)).seed(seed + i);
            p.streak(o.add(w.scale(r + .22)), o.add(w.scale(r)), own ? .010 : .020);
        }
        for (int i = 0; i < 3; i++) {
            Vec3 x = polar(i * 2.1 + .4, 1, .35).normalize(), y = side(x);
            ink(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, .9).seed(seed + i);
            arc(p, o, y, x.cross(y), .62 * grow, t * .8 + i * 2, 3.4, .3, .15);
            pulse(p, Ramp.SPARK, o, p.right, p.up, own ? .5 : 1.1, .1, 0, (t - 1 - i * 4) / 6, seed + i);
        }
        ink(p, Ramp.FIRE, .5 * k).seed(seed);
        p.board(Cell.GLOW, 0, o, (own ? .6 : 1.5) * grow, 0);
    }

    /** Uma esfera de fogo: miolo branco, casca laranja que gira, borda escura que lambe para tras. */
    private static void ball(Pen p, Vec3 o, double r, double gone, double t, long seed) {
        ink(p, Ramp.FIRE, .85, gone).seed(seed);
        p.board(Cell.GLOW, 0, o, r * 2.3, 0);
        for (int i = 0; i < 14; i++) {
            double y = 1 - 2 * (i + .5) / 14, w = i * 2.39996 + t * .42, f = Math.sqrt(1 - y * y);
            ink(p, i % 3 == 0 ? Ramp.CRIMSON : i % 3 == 1 ? Ramp.FIRE : Ramp.SPARK, 1, gone + .1).seed(seed + i);
            tongue(p, o.add(new Vec3(f * Math.cos(w), y, f * Math.sin(w)).scale(r * .78)), r * .72, i, t * .2 + i);
        }
        ink(p, Ramp.SPARK, 1, gone).seed(seed + 20);
        tongue(p, o, r * .85, 1, -t * .5);
        ink(p, Ramp.WHITE, 1, gone).seed(seed + 21);
        p.board(Cell.GLOW, 0, o, r * 1.15, 0);
        tongue(p, o, r * .52, 0, t * .6);
    }

    /** O Hadouken voando. step = blocos por tick, stop = o tick em que ele acabou. */
    public static void hadouken(Pen p, Vec3 from, Vec3 step, double stop, boolean own, double light, double t, long seed) {
        Vec3 d = step.normalize(), x = side(d), y = x.cross(d);
        double speed = step.length(), at = Math.min(t, stop) * speed, fade = ease((t - stop) / 4), r = .78 * (.55 + .45 * out(t / 3)) * (1 + .05 * Math.sin(t * 1.3));
        Vec3 o = from.add(d.scale(at));
        if (t < stop) {
            ball(p, o, r, 0, t, seed);
            // A concha na frente e dois aneis que giram cruzados.
            ink(p, Ramp.WHITE, .9, .2).seed(seed + 3);
            p.ring(o.add(d.scale(r * .7)), x, y, r * 1.05, .13, -.7);
            for (int i = 0; i < 2; i++) {
                Vec3 a = turn(x, y, t * .35 + i * 1.57), b = d.add(a.cross(d).scale(.5)).normalize();
                ink(p, i == 0 ? Ramp.SPARK : Ramp.FIRE).seed(seed + 5 + i);
                arc(p, o, a, b, r * 1.55, t * (i == 0 ? .9 : -.9), i == 0 ? 3.6 : -3.6, .26, .1);
            }
        }
        // A cauda: fitas que se enrolam e soltam.
        double tail = Math.max(own ? 1.2 : 0, at - 5.5);
        if (fade < 1 && at - tail > .3) for (int i = 0; i < 4; i++) {
            ink(p, i == 0 ? Ramp.WHITE : heat(i), 1).seed(seed + 10 + i);
            helix(p, from.add(d.scale(tail)), d, at - tail, .15, r * (i == 0 ? .7 : 1.1), 1.2, i * 1.57 - t * .5, 0, 1, i == 0 ? .2 : .6, fade);
        }
        for (int i = 0; i < 34; i++) {
            double when = i * .8, q = (t - when) / 11;
            if (q <= 0 || q >= 1 || when > stop || own && when < 1.4) continue;
            ink(p, heat(i), 1, ease((q - .1) / .9)).seed(seed + i);
            tongue(p, from.add(d.scale(when * speed)).add(turn(x, y, i * 2.4).scale(r * .7 * (.4 + q))).add(0, .5 * q, 0), r * (.72 - .38 * q), i, i);
        }
        for (int i = 0; i < 7; i++) {
            double when = i * 3.6;
            if (when < stop) pulse(p, i % 2 == 0 ? Ramp.WHITE : Ramp.FIRE, from.add(d.scale(when * speed + .6)), x, y, 1.7, .34, -.8, (t - when) / 11, seed + i);
        }
        if (t < 8) {
            star(p, from, own ? .6 : 1.3, t, 8, true, seed);
            ink(p, Ramp.SPARK);
            p.sparks(from, d, .8, 20, 4, t, 9, .024, seed);
        }
        ink(p, Ramp.SMOKE, .8).place(light);
        for (int i = 1; i < 9; i++) if (i * 3 < stop) p.smoke(from.add(d.scale(i * 3 * speed)), .5, .8, 2, .5, (t - i * 3 - 4) / 18, seed + i);
    }

    /** O estouro: a bola incha, fica branca, e abre em petalas de fogo. */
    public static void boom(Pen p, Vec3 o, double r, boolean hot, double light, double t, double life, long seed) {
        double k = t / life;
        blossom(p, o, r, light, t, life, seed);
        for (int i = 0; i < 3; i++) {
            Vec3 a = polar(i * 2.1 + seed, 1, .5).normalize(), b = side(a);
            pulse(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, o, b, a.cross(b), r * 1.25, .5, .2, (t - i) / 12, seed + i);
        }
        if (hot) fence(p, o.add(0, -1, 0), r * .8 * out(t / 8), 18, 1.6, k, t * .03, seed + 50);
    }

    /** Uma explosao redonda de fogo, para todos os estouros do estilo. */
    private static void blossom(Pen p, Vec3 o, double r, double light, double t, double life, long seed) {
        double k = t / life;
        if (t < 10) {
            ink(p, Ramp.WHITE, 1, ease((t - 2) / 8)).seed(seed);
            p.board(Cell.GLOW, 0, o, r * (.6 + .7 * out(t / 4)), 0);
            star(p, o, r * .95, t, 10, false, seed);
            ink(p, Ramp.BLAST, .8, t / 10).seed(seed + 1);
            p.bubble(o, r * out(t / 7));
        }
        for (int i = 0; i < 40; i++) {
            double y = 1 - 2 * (i + .5) / 40, w = i * 2.39996, f = Math.sqrt(1 - y * y), q = (t - 1.5 * chance(seed, i)) / (life * (.45 + .45 * chance(seed, i + 50)));
            if (q <= 0 || q >= 1) continue;
            Vec3 e = new Vec3(f * Math.cos(w), y, f * Math.sin(w));
            ink(p, heat(i), 1, ease((q - .25) / .75)).seed(seed + i);
            tongue(p, o.add(e.scale(r * .85 * out(q) * (.45 + .55 * chance(seed, i + 20)))).add(0, .8 * q, 0), r * (.34 - .14 * q), i, i);
        }
        ink(p, Ramp.SPARK);
        p.sparks(o, UP, 2.2, 34, r * 1.5, t, 17, .036, seed);
        embers(p, o.add(0, -.5, 0), r * 1.1, r, 22, .032, t, life, seed);
        ink(p, Ramp.SMOKE).place(light);
        p.smoke(o, r * .6, 1.8, 10, r * .26, (t - 3) / (life - 4), seed);
    }

    // ================================================================ TECLA 6

    /** As rachaduras no ar: raios que quebram em zigue-zague, sempre as mesmas para a mesma semente. */
    private static void web(Pen p, Vec3 o, Vec3 x, Vec3 y, double r, double grow, double half, double gone, long seed) {
        int rays = 9;
        for (int i = 0; i < rays; i++) {
            double w = i * Math.TAU / rays + .5 * (chance(seed, i) - .5), long_ = r * (.55 + .45 * chance(seed, i + 20));
            Vec3 a = o;
            for (int j = 1; j <= 4; j++) {
                double u = j / 4.0;
                if (grow < u - .25) break;
                Vec3 b = o.add(turn(x, y, w + .5 * (chance(seed, i * 5 + j) - .5)).scale(long_ * Math.min(u, grow)));
                ink(p, Ramp.SPARK, 1, gone).seed(seed + i * 7 + j);
                p.rift(a, b, half * (1.15 - u * .8), .5);
                ink(p, Ramp.WHITE, 1, gone).seed(seed + i * 7 + j);
                p.shaft(a, b, half * .22 * (1.1 - u));
                // Os galhos que ligam um raio ao outro, como vidro.
                if (j == 2 || j == 3) {
                    Vec3 c = o.add(turn(x, y, w + Math.TAU / rays).scale(long_ * u * (.8 + .3 * chance(seed, i + j + 60))));
                    if (grow > u) { ink(p, j == 2 ? Ramp.WHITE : Ramp.FIRE, .9, gone).seed(seed + i + j); p.shaft(b, b.lerp(c, Math.min(1, (grow - u) * 4)), half * .16); }
                }
                a = b;
            }
        }
    }

    /** O punho para no ar e o ar racha. Por dentro da rachadura, fogo. */
    public static void crack(Pen p, Vec3 o, Vec3 way, boolean own, double t, double life, long seed) {
        Vec3 d = way.normalize(), x = side(d), y = x.cross(d);
        if (t >= life) return;
        double k = t / life, shake = .03 * (1 + 2 * k), jitter = Math.floor(t * 2);
        Vec3 c = o.add(x.scale(shake * (chance(seed, (int) jitter) - .5))).add(y.scale(shake * (chance(seed, (int) jitter + 50) - .5)));
        web(p, c, x, y, 2.5, .35 + .65 * out(t / 4), .12 + .07 * k, 0, seed);
        for (int i = 0; i < 2; i++) pulse(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, o, x, y, 2.7, .22, .1, (t - i * 1.5) / 8, seed + i);
        ink(p, Ramp.FIRE, .35 + .45 * k).seed(seed);
        p.board(Cell.GLOW, 0, o, .8 + 1.0 * k, 0);
        star(p, o, own ? .7 : 1.1, t, 7, false, seed);
        ink(p, Ramp.SPARK);
        p.sparks(o, d.scale(-1), 1.4, 16, 2.2, t, 8, .02, seed);
    }

    /** O ar quebra: cacos, a onda que empurra, e o feixe. near = o raio de quem voa longe. */
    public static void shatter(Pen p, Vec3 o, Vec3 to, double near, boolean own, double light, double t, double life, long seed) {
        Vec3 way = to.subtract(o);
        double far = Math.max(.5, way.length());
        Vec3 d = way.scale(1 / far), x = side(d), y = x.cross(d);
        double k = t / life, head = out(t / 5), tail = ease((t - 8) / 16) * .9, fade = ease((t - 9) / (life - 15));
        web(p, o, x, y, 2.5 + .5 * out(t / 4), 1, .2 * (1 - .5 * k), ease(t / 7), seed - 0);
        // O feixe de calor: miolo, corpo, e fitas que abrem em volta.
        Vec3 from = own ? o.add(d.scale(.8)) : o;
        ink(p, Ramp.CRIMSON, .9, fade + .1).seed(seed + 1);
        p.beam(from.add(d.scale(far * tail)), o.add(d.scale(far * head)), 1.05 * (1 - .5 * fade));
        ink(p, Ramp.FIRE, 1, fade).seed(seed + 2);
        p.beam(from.add(d.scale(far * tail)), o.add(d.scale(far * head)), .72 * (1 - .5 * fade));
        ink(p, Ramp.WHITE, 1, ease((t - 5) / 12)).seed(seed + 3);
        p.beam(from, o.add(d.scale(far * head)), .32 * (1 - .5 * fade));
        for (int i = 0; i < 5; i++) {
            ink(p, i == 0 ? Ramp.WHITE : heat(i)).seed(seed + i);
            helix(p, o, d, far, .6, 1.9, 2.1, i * Math.TAU / 5 - t * .3, tail, head, i == 0 ? .1 : .42, fade);
        }
        for (int i = 0; i < 6; i++) pulse(p, i % 2 == 0 ? Ramp.WHITE : Ramp.FIRE, o.add(d.scale(.4 + far * i / 6)), x, y, 2.0 + .25 * i, .5, -.8, (t - .4 - i * .8) / 13, seed + i);
        // A parede de ar que joga longe quem estava perto.
        if (t < 12) {
            ink(p, Ramp.WHITE, .7, t / 12).seed(seed + 9);
            p.bubble(o.add(d.scale(-.6)), near * out(t / 8));
        }
        star(p, o, own ? 1.5 : 2.5, t, 10, false, seed);
        // Cacos do ar: laminas transparentes que giram e caem.
        for (int i = 0; i < 26; i++) {
            double q = t / (13 + 9 * chance(seed, i));
            if (q >= 1) continue;
            Vec3 e = turn(x, y, i * 2.39996), at = o.add(e.scale(.5 + 1.9 * chance(seed, i + 9) + 2.1 * out(q))).add(d.scale((chance(seed, i + 19) - .2) * 5 * out(q))).add(0, -1.7 * q * q, 0);
            ink(p, i % 3 == 0 ? Ramp.WHITE : i % 3 == 1 ? Ramp.SPARK : Ramp.FIRE, 1, ease((q - .5) / .5)).seed(seed + i);
            p.board(Cell.SHARD, i % 4, at, .12 + .17 * chance(seed, i + 29), i + t * .4);
        }
        for (int i = 0; i < 40; i++) {
            double u = chance(seed, i), q = (t - u * 5) / (life * (.35 + .4 * chance(seed, i + 40)));
            if (q <= 0 || q >= 1) continue;
            ink(p, heat(i), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, o.add(d.scale(far * u)).add(turn(x, y, i * 2.4).scale((.5 + 1.1 * u) * out(q))).add(0, 1.1 * q, 0), .66 + .3 * u - .4 * q, i, i);
        }
        ink(p, Ramp.SPARK);
        p.sparks(o.add(d), d, .9, 36, far * .6, t, 17, .04, seed);
        ink(p, Ramp.SMOKE, .9).place(light);
        for (int i = 0; i < 5; i++) p.smoke(o.add(d.scale(far * (.1 + .2 * i))), 1.1, 1.3, 4, .75, (t - 7 - i) / 25, seed + i);
    }

    /** Uma brasa que quica. path = um ponto por tick. */
    public static void cinder(Pen p, List<Vec3> path, double t, long seed) {
        int i = (int) t, last = path.size() - 1;
        if (i >= last) return;
        Vec3 at = path.get(i).lerp(path.get(i + 1), t - i);
        ball(p, at, .24, 0, t, seed);
        int n = Math.min(7, (int) (t * 2));
        if (n >= 2) {
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double w = Math.max(0, t - (n - j) * .5);
                int a = (int) w;
                Vec3 q = path.get(a).lerp(path.get(Math.min(last, a + 1)), w - a), s = p.facing(at.subtract(path.get(Math.max(0, i - 2))).normalize(), q).scale(.17 * j / n);
                ribs[j] = new Rib(q.subtract(s), q.add(s), 1, .5 * (1 - (double) j / n));
            }
            ink(p, Ramp.FIRE).seed(seed);
            p.wake(ribs);
        }
        for (int j = 0; j < 4; j++) {
            double q = ((t + j * 1.5) % 6) / 6, when = t - q * 6;
            if (when < 0) continue;
            int a = (int) when;
            ink(p, heat(j), 1, ease(q)).seed(seed + j + (long) when);
            tongue(p, path.get(a).lerp(path.get(Math.min(last, a + 1)), when - a).add(0, .3 * q, 0), .2 - .1 * q, j, j);
        }
    }

    public static void pop(Pen p, Vec3 o, double r, double light, double t, double life, long seed) {
        star(p, o, .7, t, 7, true, seed);
        for (int i = 0; i < 12; i++) {
            double q = t / (life * (.5 + .5 * chance(seed, i)));
            if (q >= 1) continue;
            Vec3 e = polar(i * 2.39996, 1, 1.2 * (chance(seed, i + 9) - .35)).normalize();
            ink(p, heat(i), 1, ease((q - .2) / .8)).seed(seed + i);
            tongue(p, o.add(e.scale(r * .7 * out(q))).add(0, .4 * q, 0), .36 - .18 * q, i, i);
        }
        pulse(p, Ramp.FIRE, o, X, Z, r, .2, .3, t / 9, seed);
        ink(p, Ramp.SPARK);
        p.sparks(o, UP, 1.8, 12, 2, t, 11, .022, seed);
        ink(p, Ramp.SMOKE, .7).place(light);
        p.smoke(o, .4, .7, 3, .36, (t - 2) / 12, seed);
    }

    /** O lugar quente: o ar ondula, o chao fica em brasa e rachado. r e o raio do dano. */
    public static void heat(Pen p, Vec3 at, double r, double light, double t, double life, long seed) {
        double k = t / life, born = out(t / 8), fade = ease((k - .75) / .25);
        ink(p, Ramp.FIRE, .9 - .25 * Math.sin(p.now * .2), .1 + .9 * fade).seed(seed);
        p.floor(Cell.CRACK_1, 0, at.add(0, .02, 0), r * .9 * born, seed);
        ink(p, Ramp.CRIMSON, .7, .15 + .85 * fade).seed(seed + 1);
        p.ring(at.add(0, .06, 0), X, Z, r * born, .12);
        // Ondas de calor: veus finos que sobem torcendo.
        for (int i = 0; i < 12; i++) {
            double q = (t * .028 + i / 12.0) % 1, w = i * 2.39996, far = r * .85 * Math.sqrt((i + .5) / 12);
            int n = 7;
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double u = (double) j / n, y = .1 + 2.6 * q + 1.1 * u, s = .16 * Math.sin(u * 7 + p.now * .25 + i);
                Vec3 o = at.add(polar(w, far, y)).add(p.right.scale(s));
                double half = .09 * Math.sin(Math.PI * u);
                ribs[j] = new Rib(o.subtract(p.right.scale(half)), o.add(p.right.scale(half)), 1, .2 + .6 * fade);
            }
            ink(p, i % 3 == 0 ? Ramp.SPARK : Ramp.BLAST, .42 * Math.sin(Math.PI * q) * born * (1 - fade)).seed(seed + i);
            p.wake(ribs);
        }
        for (int i = 0; i < 10; i++) {
            double w = i * 2.39996 + seed, q = r * .8 * Math.sqrt((i + .4) / 10);
            Cell c = i % 2 == 0 ? Cell.FLAME_0 : Cell.FLAME_1;
            ink(p, heat(i), 1, .1 + fade).seed(seed + i);
            p.standing(Sink.LIGHT, c, p.loop(c, .5, i * 3), at.add(polar(w, q, 0)), .34 * born, (.45 + .35 * chance(seed, i)) * born * (1 - .5 * fade));
        }
        embers(p, at, r * .8, 2.4, 9, .022, t % 20, 20, seed + (long) (t / 20));
    }

    // ================================================================ TECLA 7: A FENIX

    /** Uma pena ou lingua comprida, de root ate tip, que curva no meio e afina na ponta. */
    private static void plume(Pen p, Vec3 root, Vec3 tip, Vec3 bend, double half, Ramp ink, double gone, long seed) {
        if (gone >= 1) return;
        int n = 7;
        Rib[] ribs = new Rib[n + 1];
        Vec3 d = tip.subtract(root);
        double l = d.length();
        if (l < .02) return;
        for (int j = 0; j <= n; j++) {
            double u = (double) j / n, fat = Math.pow(Math.sin(Math.PI * Math.min(1, .12 + .88 * u)), .7) * (1 - .35 * u) + .02;
            Vec3 o = root.add(d.scale(u)).add(bend.scale(.12 * l * Math.sin(Math.PI * u)));
            Vec3 w = p.facing(d.scale(1 / l), o).scale(half * fat);
            ribs[j] = new Rib(o.subtract(w), o.add(w), Math.min(1, u * 8 + .3), gone + .32 * u * u);
        }
        ink(p, ink).seed(seed);
        p.wake(ribs);
    }

    private static Vec3 bone(Vec3[] b, double u) {
        double s = Math.clamp(u, 0, .9999) * (b.length - 1);
        int i = (int) s;
        Vec3 a = b[Math.max(0, i - 1)], c = b[i], d = b[i + 1], e = b[Math.min(b.length - 1, i + 2)];
        double t = s - i;
        return c.scale(2).add(d.subtract(a).scale(t)).add(a.scale(2).subtract(c.scale(5)).add(d.scale(4)).subtract(e).scale(t * t))
                .add(c.scale(3).subtract(a).subtract(d.scale(3)).add(e).scale(t * t * t)).scale(.5);
    }

    /** Uma asa. s = +1 direita. span = comprimento em blocos, beat de -1 (embaixo) a 1 (em cima), open 0 fechada a 1 aberta. */
    private static void wing(Pen p, Vec3 root, Vec3 f, Vec3 u, Vec3 r, double span, double beat, double open, double gone, long seed) {
        double late = beat - .35 * Math.cos(Math.asin(Math.clamp(beat, -1, 1)));
        Vec3[] b = {root,
                root.add(r.scale(.30 * span * (.35 + .65 * open))).add(u.scale(span * (.16 + .20 * beat + .18 * (1 - open)))).subtract(f.scale(.05 * span)),
                root.add(r.scale(.62 * span * (.25 + .75 * open))).add(u.scale(span * (.20 + .42 * beat + .34 * (1 - open)))).add(f.scale(.06 * span)),
                root.add(r.scale(span * (.18 + .82 * open))).add(u.scale(span * (.14 + .58 * late + .5 * (1 - open)))).subtract(f.scale(.14 * span))};
        // De tras para a frente: remiges escuras e longas, penas laranja, e as pequenas quase brancas junto do osso.
        int[] count = {11, 10, 8};
        double[] length = {.62, .44, .23}, half = {.085, .068, .050};
        for (int layer = 0; layer < 3; layer++) for (int i = 0; i < count[layer]; i++) {
            double q = (i + .35) / count[layer], w = .10 + .90 * q;
            Vec3 at = bone(b, w);
            Vec3 way = f.scale(-.75 * (1 - q)).add(u.scale(-.62 + .30 * q - .30 * beat * q)).add(r.scale(.10 + 1.05 * q * q)).normalize();
            double l = span * length[layer] * (.72 + .42 * Math.sin(Math.PI * Math.min(1, .25 + .75 * q))) * (.5 + .5 * open);
            Vec3 lick = u.scale(.06 * Math.sin(p.now * .45 + i * 1.3 + layer)).add(r.scale(.05 * Math.cos(p.now * .38 + i)));
            plume(p, at, at.add(way.scale(l)).add(lick.scale(span * .4)), u.scale(.6).subtract(f.scale(.3)), half[layer] * span * (1.1 - .25 * q),
                    layer == 0 ? i % 2 == 0 ? Ramp.CRIMSON : Ramp.FIRE : layer == 1 ? i % 3 == 0 ? Ramp.BLAST : Ramp.FIRE : Ramp.SPARK, gone + .06 * (2 - layer), seed + layer * 31 + i);
        }
        // O osso em brasa branca.
        for (int pass = 0; pass < 2; pass++) {
            int n = 12;
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double w = (double) j / n;
                Vec3 at = bone(b, w), side = p.facing(bone(b, w + .05).subtract(bone(b, w - .05)).normalize(), at).scale(span * (pass == 0 ? .040 : .018) * (1.15 - .9 * w));
                ribs[j] = new Rib(at.subtract(side), at.add(side), 1, gone);
            }
            ink(p, pass == 0 ? Ramp.SPARK : Ramp.WHITE).seed(seed + 90 + pass);
            p.wake(ribs);
        }
        for (int i = 0; i < 6; i++) {
            double q = (p.now * .07 + i / 6.0) % 1;
            ink(p, heat(i), .9, Math.max(gone, ease((q - .2) / .8))).seed(seed + 200 + i);
            tongue(p, bone(b, .2 + .8 * ((i * .37 + .1) % 1)).subtract(f.scale(.3 * span * q)).add(u.scale(-.12 * span * q)), span * (.13 - .06 * q), i, i);
        }
    }

    /** A Fenix inteira. size = do peito a ponta da asa, em blocos. */
    private static void phoenix(Pen p, Vec3 o, Vec3 ahead, Vec3 above, double size, double beat, double open, double gone, long seed) {
        if (gone >= 1) return;
        Vec3 f = ahead.normalize(), r = f.cross(above).lengthSqr() < 1e-4 ? side(f) : f.cross(above).normalize(), u = r.cross(f).normalize();
        double s = size;
        // A cauda: cinco penas longas que ondulam, cada uma com um olho de fogo na ponta.
        for (int i = -2; i <= 2; i++) {
            Vec3 root = o.subtract(f.scale(.26 * s)), a = root;
            double wave = Math.sin(p.now * .32 + i * .9);
            Vec3 tip = root.subtract(f.scale(s * (1.35 - .10 * i * i))).add(r.scale(s * (.20 * i + .07 * wave))).add(u.scale(s * (-.16 + .09 * Math.cos(p.now * .27 + i))));
            plume(p, a, tip, u.scale(.7 * wave), .070 * s, i % 2 == 0 ? Ramp.CRIMSON : Ramp.FIRE, gone + .05, seed + 300 + i);
            plume(p, a, root.lerp(tip, .8), u.scale(.7 * wave), .030 * s, Ramp.SPARK, gone, seed + 310 + i);
            ink(p, Ramp.FIRE, 1, gone).seed(seed + 320 + i);
            tongue(p, tip, .11 * s, i + 2, p.now * .2);
            ink(p, Ramp.WHITE, .9, gone).seed(seed + 330 + i);
            p.board(Cell.GLOW, 0, tip, .07 * s, 0);
        }
        wing(p, o.add(r.scale(.09 * s)).add(u.scale(.06 * s)), f, u, r, s, beat, open, gone, seed);
        wing(p, o.subtract(r.scale(.09 * s)).add(u.scale(.06 * s)), f, u, r.scale(-1), s, beat, open, gone, seed + 1000);
        // Corpo, pescoco e cabeca: uma gota de fogo que sobe e olha para a frente.
        Vec3 chest = o.add(f.scale(.10 * s)), neck = o.add(f.scale(.34 * s)).add(u.scale(.15 * s)), head = o.add(f.scale(.50 * s)).add(u.scale(.20 * s));
        plume(p, o.subtract(f.scale(.38 * s)), chest.add(f.scale(.22 * s)), u.scale(-.8), .165 * s, Ramp.CRIMSON, gone, seed + 400);
        plume(p, o.subtract(f.scale(.30 * s)), neck.add(f.scale(.05 * s)), u.scale(-.9), .125 * s, Ramp.FIRE, gone, seed + 401);
        plume(p, chest.subtract(f.scale(.12 * s)), head.add(f.scale(.04 * s)), u.scale(-.5), .075 * s, Ramp.SPARK, gone, seed + 402);
        ink(p, Ramp.FIRE, 1, gone).seed(seed + 410);
        p.board(Cell.GLOW, 0, chest, .34 * s, 0);
        ink(p, Ramp.SPARK, 1, gone).seed(seed + 411);
        p.board(Cell.GLOW, 0, head, .13 * s, 0);
        ink(p, Ramp.WHITE, 1, gone).seed(seed + 412);
        p.board(Cell.GLOW, 0, chest, .15 * s, 0);
        // O bico, curvo e claro, e a crista de tres chamas.
        plume(p, head.add(f.scale(.03 * s)), head.add(f.scale(.17 * s)).subtract(u.scale(.035 * s)), u.scale(.9), .034 * s, Ramp.GOLD, gone, seed + 420);
        for (int i = 0; i < 3; i++) plume(p, head.add(u.scale(.04 * s)), head.subtract(f.scale(s * (.16 + .05 * i))).add(u.scale(s * (.24 - .07 * i + .02 * Math.sin(p.now * .5 + i)))), u, .030 * s, i == 1 ? Ramp.SPARK : Ramp.FIRE, gone, seed + 430 + i);
        for (int i = -1; i <= 1; i += 2) {
            ink(p, Ramp.WHITE, 1, gone);
            p.board(Cell.TWINKLE, 2, head.add(r.scale(.045 * s * i)).add(u.scale(.02 * s)).add(f.scale(.02 * s)), .045 * s, 0);
        }
    }

    /** Ele ajoelha e o chao acende em volta: um ninho de brasas que respira. */
    public static void kneel(Pen p, Vec3 feet, Vec3 way, boolean own, double light, double t, double life, long seed) {
        double k = Math.min(1, t / life), fade = ease((t - life) / 6);
        fence(p, feet, 1.5 - .3 * k, 16, .5 + .9 * k, .12 + .2 * k + .7 * fade, -t * .07, seed);
        ink(p, Ramp.FIRE, k, .1 + fade).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet.add(0, .02, 0), 2.4 * out(k), seed);
        for (int i = 0; i < 26; i++) {
            double q = (t * .07 + chance(seed, i)) % 1, w = i * 2.39996 + q * 2.2;
            ink(p, heat(i), Math.sin(Math.PI * q) * (1 - fade)).seed(seed + i);
            p.streak(feet.add(polar(w, 3.6 * (1 - q) + .5, .1 + 1.3 * q * q)), feet.add(polar(w + .14, 3.6 * Math.max(0, .92 - q) + .5, .12 + 1.5 * q * q)), .028);
        }
        Vec3 back = feet.subtract(flat(way).scale(.5)).add(0, 1, 0);
        ink(p, Ramp.FIRE, .6 * k, fade).seed(seed + 1);
        p.board(Cell.GLOW, 0, back, .5 + 1.1 * k, 0);
    }

    /** As asas abrem atras dele: primeiro fechadas em volta do corpo, depois um estalo. */
    public static void wings(Pen p, Vec3 feet, Vec3 way, boolean own, double light, double t, double life, long seed) {
        Vec3 f = flat(way), o = feet.subtract(f.scale(own ? 1.4 : .55)).add(0, 1.5 + 1.0 * out(t / life), 0);
        double open = out((t - .5) / 4), beat = .55 * Math.sin(Math.min(1.6, t * .42)) + .1;
        phoenix(p, o, f.add(0, .55, 0), UP, 4.1 * (.45 + .55 * out(t / 4)), beat, open, .30 * (1 - ease(t / 3)), seed);
        for (int i = 0; i < 3; i++) pulse(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, o, side(f), UP, 4.6 - .6 * i, .5, .2, (t - i * 1.4) / 12, seed + i);
        star(p, o, 1.8, t, 8, true, seed);
        feathers(p, o, 4, 2, 14, .24, t, 22, seed);
        fence(p, feet, 1.4 + .8 * out(t / life), 16, 1.5, .3 + .5 * t / life, -.07 * t, seed + 60);
        embers(p, feet, 2.8, 4.5, 26, .034, t, life + 6, seed);
    }

    /** O voo. O caminho e o de Boxe.bird, o mesmo do servidor. out = ticks em linha reta. */
    public static void bird(Pen p, Vec3 from, Vec3 to, int out, double light, double t, double life, long seed) {
        Vec3 at = Boxe.bird(from, to, t, out), next = Boxe.bird(from, to, t + .6, out), prev = Boxe.bird(from, to, t - .6, out), go = next.subtract(prev);
        double climb = Boxe.CLIMB_AT - Boxe.BIRD_AT, fall = Boxe.FALL_AT - Boxe.BIRD_AT, gone = ease((t - life + 1) / 3);
        boolean dive = t > fall;
        Vec3 level = flat(to.subtract(from)), ahead = go.lengthSqr() < 1e-4 ? level : go.normalize();
        double size = 3.3 * (.6 + .4 * Pen.out(t / 4)), beat = dive ? .75 : t <= out ? .35 * Math.sin(t * .75) + .25 : .85 * Math.sin(t * 1.05);
        // No alto ele abre as asas inteiras, e despenca com elas fechadas.
        double open = t <= out ? .9 : dive ? .34 : 1, glide = t > climb && !dive ? 1 : 0;
        Vec3 up = dive ? level.scale(-1) : t > out ? UP.add(level.scale(-.4)) : UP;
        if (t > out && !dive) ahead = ahead.lerp(level.add(0, .55, 0), .45).normalize();
        phoenix(p, at, ahead, up, size * (1 + .15 * glide), glide > 0 ? .7 : beat, open, gone, seed);
        // O rastro: duas fitas saem das asas e uma do peito.
        for (int s = -1; s <= 1; s++) {
            int n = 56;
            Rib[] ribs = new Rib[n + 1];
            for (int j = 0; j <= n; j++) {
                double w = t - (n - j) * .125, u = (double) j / n;
                if (w < 0) w = 0;
                Vec3 o = Boxe.bird(from, to, w, out).add(Boxe.bird(from, to, w - .7, out)).add(Boxe.bird(from, to, Math.min(t, w + .7), out)).scale(1 / 3.0), d = Boxe.bird(from, to, w + .5, out).subtract(Boxe.bird(from, to, w - .5, out)), side = side(level);
                o = o.add(side.scale(s * size * .62 * open)).subtract(ahead.scale(.2 * size));
                Vec3 q = p.facing(d.lengthSqr() < 1e-5 ? level : d.normalize(), o).scale((s == 0 ? .34 : .16) * u);
                ribs[j] = new Rib(o.subtract(q), o.add(q), 1, .75 * (1 - u) * (1 - u) + gone);
            }
            ink(p, s == 0 ? Ramp.FIRE : Ramp.SPARK, .9).seed(seed + s);
            p.wake(ribs);
        }
        for (int i = 0; i < 44; i++) {
            double when = i * .62, q = (t - when) / 13;
            if (q <= 0 || q >= 1) continue;
            Vec3 o = Boxe.bird(from, to, when, out);
            ink(p, heat(i), 1, ease((q - .1) / .9)).seed(seed + i);
            tongue(p, o.add(polar(i * 2.4, .9 * chance(seed, i), .6 * (chance(seed, i + 9) - .5) + .4 * q)), .62 - .34 * q, i, i);
            if (i % 4 == 0) {
                ink(p, Ramp.FIRE, 1, ease((q - .5) / .5)).seed(seed + i);
                p.board(Cell.FEATHER, i % 8, o.add(polar(i * 1.7, 1.3 * Pen.out(q), -.9 * q)), .24, Math.sin(t * .3 + i));
            }
        }
        if (t < 9) {
            star(p, from, 1.7, t, 9, true, seed);
            Vec3 x = side(level);
            for (int i = 0; i < 3; i++) pulse(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, from.add(level.scale(i)), x, UP, 2.4, .5, -.7, (t - i) / 10, seed + i);
        }
        if (dive) {
            ink(p, Ramp.WHITE, .9, gone).seed(seed + 77);
            p.beam(at.add(0, 3.5, 0), at, .30);
            ink(p, Ramp.FIRE, .9, gone).seed(seed + 78);
            p.beam(at.add(0, 5.5, 0), at, .7);
        }
        // O chao embaixo mostra onde ela vai cair.
        if (t > out + 3) {
            double warn = ease((t - out - 3) / 6);
            ink(p, Ramp.FIRE, .8 * warn, .1).seed(seed + 80);
            p.ring(to.add(0, -.9, 0), X, Z, Boxe.CRASH_RADIUS * (1.15 - .15 * warn), .10 + .05 * Math.sin(p.now));
        }
    }

    /** A queda: coluna, asas de fogo abertas no chao, penas por toda parte. r e o raio do dano. */
    public static void crash(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        double k = t / life;
        blossom(p, feet.add(0, 1.2, 0), r * .62, light, t, life * .8, seed);
        ink(p, Ramp.FIRE, 1, ease((k - .35) / .65)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet.add(0, .02, 0), r * .8, seed);
        ink(p, Ramp.FIRE, 1, k).seed(seed + 1);
        p.front(feet, r);
        for (int i = 0; i < 4; i++) pulse(p, i % 2 == 0 ? Ramp.WHITE : Ramp.FIRE, feet.add(0, .2 + .45 * i, 0), X, Z, r * (1.1 - .1 * i), .7, .3, (t - i * 1.5) / 15, seed + i);
        if (t < 18) {
            ink(p, Ramp.FIRE, 1, ease((t - 4) / 14)).seed(seed + 2);
            p.beam(feet, feet.add(0, 15 * out(t / 5), 0), 1.3 * (1 - t / 26));
            ink(p, Ramp.WHITE, 1, ease((t - 2) / 12)).seed(seed + 3);
            p.beam(feet, feet.add(0, 16 * out(t / 5), 0), .55 * (1 - t / 22));
        }
        for (int i = 0; i < 4; i++) {
            ink(p, i == 0 ? Ramp.WHITE : heat(i)).seed(seed + i);
            helix(p, feet, UP, 9, 2.2, 4.2, 1.5, i * 1.57 - t * .22, ease((t - 6) / 18) * .95, out(t / 7), .4, ease((t - 8) / 16));
        }
        fence(p, feet, r * (.35 + .6 * out(t / 14)), 30, 2.3, k * 1.1, t * .015, seed + 60);
        // A ave sai da explosao mais uma vez, enorme, e se desfaz subindo.
        double up = (t - 5) / 24;
        if (up > 0 && up < 1) phoenix(p, feet.add(0, 2.5 + 6.5 * out(up), 0), new Vec3(0, .9, 0).add(flat(p.look).scale(-.45)), flat(p.look).scale(-1), 4.6, .5 + .4 * Math.sin(t * .5), 1, .12 + .88 * ease((up - .25) / .75), seed + 500);
        feathers(p, feet.add(0, 1.5, 0), r * 1.1, 5, 34, .30, t, life, seed);
        embers(p, feet, r, 7, 40, .042, t, life, seed);
        ink(p, Ramp.SMOKE).place(light);
        p.dust(feet, r * .9, 18, .8, (t - 1) / 24, seed);
        ink(p, Ramp.SPARK);
        p.sparks(feet.add(0, .6, 0), UP, 1.7, 40, r * 1.1, t, 20, .044, seed);
    }

    /** A Fenix nao deixa ele morrer: as asas fecham em volta dele, acendem e abrem. */
    public static void rebirth(Pen p, Vec3 feet, Vec3 way, double r, boolean own, double light, double t, double life, long seed) {
        Vec3 o = feet.subtract(way.scale(own ? 1.6 : .35)).add(0, 1.55, 0);
        double open = ease((t - 6) / 5), k = t / life;
        phoenix(p, o.add(0, .6 * open, 0), way.add(0, .5, 0), UP, 3.6, .2 + .6 * Math.sin(Math.max(0, t - 6) * .35), open, ease((k - .5) / .5), seed);
        double b = t - 7;
        if (b > 0) {
            for (int i = 0; i < 3; i++) pulse(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, feet.add(0, .3 + .6 * i, 0), X, Z, r * 1.1, .6, .3, (b - i * 1.3) / 13, seed + i);
            fence(p, feet, r * .3 + r * .6 * out(b / 12), 24, 1.9, b / (life - 9), b * .02, seed + 60);
            if (!own) star(p, feet.add(0, 1.1, 0), 2.2, b, 9, true, seed);
            ink(p, Ramp.SPARK);
            p.sparks(feet.add(0, 1, 0), UP, 2, 34, r, b, 17, .036, seed);
        } else fence(p, feet, .9, 12, 1.8, .15 + .03 * t, t * .1, seed + 60);
        if (!own) for (int i = 0; i < 3; i++) {
            ink(p, i == 0 ? Ramp.WHITE : heat(i)).seed(seed + i);
            helix(p, feet, UP, 4.5, .8, 1.5, 1.6, i * 2.09 + t * .3, ease((t - 10) / 18) * .95, out(t / 8), .4, ease((t - 14) / 16));
        }
        feathers(p, feet.add(0, 1, 0), 3, 2.6, 22, .24, t, life, seed);
        embers(p, feet, 2.4, 4, 26, .03, t, life, seed);
    }

    /** A bencao da Fenix: tres penas acesas rodam em volta dele enquanto a proxima morte nao vale. */
    public static void blessing(Pen p, Vec3 feet, boolean own, double k, long seed) {
        if (own) return;
        for (int i = 0; i < 3; i++) {
            double w = p.now * .09 + i * 2.094, y = 1.05 + .32 * Math.sin(p.now * .07 + i * 2);
            Vec3 at = feet.add(polar(w, .82, y));
            ink(p, i == 0 ? Ramp.SPARK : Ramp.FIRE, k).seed(seed + i);
            p.board(Cell.FEATHER, i, at, .16, .35 * Math.sin(p.now * .12 + i));
            ink(p, Ramp.FIRE, .5 * k).seed(seed + i);
            p.board(Cell.GLOW, 0, at, .16, 0);
            ink(p, Ramp.FIRE, .8 * k).seed(seed + i);
            arc(p, feet.add(0, y, 0), X, Z, .82, w - .12, 1.1, .05, .3);
        }
    }

    // ================================================================ BRASA, ENTRADAS

    /** A quinta brasa: os dois punhos pegam fogo de uma vez. */
    public static void full(Pen p, Vec3[] fists, boolean own, double t, double life, long seed) {
        for (int i = 0; i < 2; i++) {
            Vec3 o = fists[i];
            double s = own ? .42 : 1;
            star(p, o, .5 * s, t, 7, true, seed + i);
            pulse(p, Ramp.SPARK, o, p.right, p.up, .8 * s, .12 * s, 0, t / 9, seed + i);
            for (int j = 0; j < 7; j++) {
                double q = (t - j * .7) / 12;
                if (q <= 0 || q >= 1) continue;
                ink(p, heat(j), 1, ease((q - .3) / .7)).seed(seed + j + i * 10);
                tongue(p, o.add(polar(j * 2.4, .12 * s, (.05 + .55 * q) * s)), (.34 - .16 * q) * s, j, j);
            }
        }
    }

    /** As luvas se batem: couro, poeira e uma lingua de fogo. */
    public static void gloves(Pen p, Vec3[] fists, boolean own, double t, double life, long seed) {
        Vec3 o = fists[0].lerp(fists[1], .5);
        double s = own ? .45 : 1;
        star(p, o, .55 * s, t, 7, false, seed);
        for (int i = 0; i < 2; i++) pulse(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, o, p.right, p.up, (1.0 - .25 * i) * s, .14 * s, 0, (t - i) / 9, seed + i);
        ink(p, Ramp.SPARK);
        p.sparks(o, UP, 1.8, 16, 1.6 * s, t, 12, .018 * s, seed);
        for (int i = 0; i < 10; i++) {
            double q = (t - .6 * chance(seed, i)) / 13;
            if (q <= 0 || q >= 1) continue;
            ink(p, heat(i), 1, ease((q - .25) / .75)).seed(seed + i);
            tongue(p, o.add(polar(i * 2.4, .34 * out(q) * s, .5 * q * s)), (.34 - .16 * q) * s, i, i);
        }
    }

    /** Despertar: cada batida de punho acende mais. */
    public static void kindle(Pen p, Vec3[] fists, int n, double t, double life, long seed) {
        gloves(p, fists, false, t, life, seed);
        Vec3 o = fists[0].lerp(fists[1], .5);
        for (int i = 0; i < 2 + n; i++) pulse(p, i == 0 ? Ramp.WHITE : Ramp.FIRE, o, p.right, p.up, 1.8 + .8 * n, .3, 0, (t - i * 1.4) / 12, seed + i);
        embers(p, o, 1.1, 1.8, 16 + 8 * n, .024, t, life, seed);
    }

    /** Despertar, carga: o calor vem do chao, chamas giram para dentro e o ar treme. */
    public static void gather(Pen p, Vec3 feet, double r, double light, double t, double life, long seed) {
        double k = t / life, fade = ease(t - life + 1);
        ink(p, Ramp.FIRE, Math.min(1, t / 10), .1 + .5 * (1 - ease(k * 1.6)) + fade).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet.add(0, .02, 0), 1.2 + r * .5 * ease(k), seed);
        ink(p, Ramp.CRIMSON, .9 * ease(k * 2), .1 + fade).seed(seed + 1);
        arc(p, feet.add(0, .08, 0), X, Z, 2.2, -t * .2, 5.2, .07, .05);
        for (int i = 0; i < 34; i++) {
            double q = (t * (.03 + .05 * k) + chance(seed, i)) % 1, w = i * 2.39996 - q * 2.0;
            ink(p, heat(i), Math.sin(Math.PI * q) * Math.min(1, t / 8)).seed(seed + i);
            p.streak(feet.add(polar(w, r * (1 - q) + .35, .1 + 2.0 * q * q * chance(seed, i + 40))), feet.add(polar(w - .12, r * Math.max(0, .93 - q) + .35, .12 + 2.2 * q * q * chance(seed, i + 40))), .034);
        }
        double flame = ease((t - 20) / 14);
        fence(p, feet, 1.9 - .3 * k, 15, .35 + .75 * flame * k, (.1 + .28 * k) * Math.min(1, flame * 3) + .6 * fade, -t * .09, seed + 30);
        for (int i = 0; i < 3; i++) {
            ink(p, i == 0 ? Ramp.SPARK : heat(i + 1), flame).seed(seed + 50 + i);
            helix(p, feet, UP, 3.2 * flame + .1, 1.7, 1.1, 1.3, -i * 2.09 - t * .26, 0, flame, .35, .2 + fade);
        }
        ink(p, Ramp.DUSTY, 1 - .5 * flame).place(light);
        for (int i = 0; i < 2; i++) p.dust(feet, 1.7 + k, 7, .34, ((t + i * 7) % 14) / 14, seed + i + (long) ((t + i * 7) / 14) * 7);
        embers(p, feet, 2.2, 3.2, 16, .028, t % 14, 14, seed + (long) (t / 14));
    }

    /** O estouro do despertar: a Fenix abre as asas atras dele e vai embora em penas. */
    public static void awaken(Pen p, Vec3 feet, Vec3 way, double r, double light, double t, double life, long seed) {
        double k = t / life;
        ink(p, Ramp.FIRE, 1, ease((k - .3) / .7)).seed(seed);
        p.floor(Cell.CRACK_0, 0, feet.add(0, .02, 0), 4.0, seed);
        ink(p, Ramp.FIRE, 1, k).seed(seed + 1);
        p.front(feet, r);
        for (int i = 0; i < 4; i++) pulse(p, i % 2 == 0 ? Ramp.WHITE : Ramp.FIRE, feet.add(0, .2 + .5 * i, 0), X, Z, r * (1 - .12 * i), .7, .3, (t - i * 1.5) / 16, seed + i);
        fence(p, feet, 1.5 + 2.9 * out(t / 16), 24, 1.9, t / (life * .8), .02 * t, seed + 60);
        phoenix(p, feet.subtract(way.scale(.7)).add(0, 2.2 + 1.5 * out(t / 20), 0), way.add(0, .6, 0), UP, 5.2 * (.5 + .5 * out(t / 5)), .15 + .6 * Math.sin(t * .24), out(t / 5), .9 * ease((k - .45) / .5), seed + 500);
        for (int i = 0; i < 3; i++) {
            ink(p, i == 0 ? Ramp.WHITE : heat(i)).seed(seed + i);
            helix(p, feet, UP, 8, 1.6, 3.4, 1.6, i * 2.09 - t * .25, ease((t - 4) / 16) * .9, out(t / 6), .42, ease((t - 6) / 14));
        }
        if (t < 12) {
            ink(p, Ramp.WHITE, 1, ease(t / 12)).seed(seed);
            p.shaft(feet, feet.add(0, 15, 0), .6 * (1 - t / 12));
            star(p, feet.add(0, 1.1, 0), 2.8, t, 12, true, seed);
            ink(p, Ramp.BLAST, .8, t / 12).seed(seed);
            p.bubble(feet.add(0, 1, 0), 5.5 * out(t / 9));
        }
        feathers(p, feet.add(0, 2, 0), 6, 4, 36, .28, t, life, seed);
        embers(p, feet, r * .7, 6, 40, .04, t, life, seed);
        ink(p, Ramp.SPARK);
        p.sparks(feet.add(0, .5, 0), UP, 1.4, 34, r * .8, t, 18, .04, seed);
        ink(p, Ramp.SMOKE).place(light);
        p.dust(feet, r * .7, 16, .6, t / 22, seed);
    }

    /** Fica ligada enquanto desperto. Discreta: o calor sobe dos pes. */
    public static void aura(Pen p, Vec3 feet, double light, long seed) {
        for (int i = 0; i < 4; i++) {
            double turn = p.now * .03 + i * .25, k = turn % 1, w = i * 2.4 + Math.floor(turn) * 1.7;
            ink(p, heat(i), .8 * Math.sin(Math.PI * k), .25 + .6 * k).seed(seed + i);
            tongue(p, feet.add(polar(w, .38 + .1 * k, .10 + .35 * k)), .17 - .05 * k, i, 0);
        }
        for (int i = 0; i < 4; i++) {
            double k = (p.now * .017 + i * .25) % 1;
            ink(p, i % 2 == 0 ? Ramp.SPARK : Ramp.FIRE, Math.sin(Math.PI * k)).seed(seed + i);
            Vec3 at = feet.add(polar(i * 1.9 + p.now * .02, .55, .2 + 1.9 * k));
            p.streak(at.add(0, -.06, 0), at, .014);
        }
    }
}
