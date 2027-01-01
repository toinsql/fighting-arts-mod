package fightingarts;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Os sete padroes da caixa da Fonte Escura. Tudo aqui e conta pura: a tecla, uma semente e os ticks desde o comeco dizem onde esta
 * cada perigo. O servidor usa isto para saber quem apanhou e o cliente para desenhar, entao os dois sempre concordam. Os lugares
 * sao contados do meio da caixa: x para leste, z para o sul.
 */
public final class FloweryTricks {
    /** Do meio ate a borda da caixa. */
    public static final double HALF = 4.5;
    /** Quanto cada padrao dura, quanto gasta de energia e quanto espera para repetir, em ticks. Posicao 0 nao existe. */
    public static final int[] LENGTH = {0, 56, 64, 68, 72, 86, 64, 116}, COST = {0, 20, 25, 30, 25, 40, 45, 120}, WAIT = {0, 50, 60, 64, 60, 84, 64, 400};
    /** Dano de cada toque, em vezes o chute. */
    static final double[] POWER = {0, .95, 1.1, 1.3, .5, .42, 1.7, .6};
    static final double BLAST = 4;

    private FloweryTricks() {}

    /**
     * Um perigo agora. shape CAPSULE: de (x0,z0) a (x1,z1) com raio r. RECT: o retangulo entre os dois cantos. RING: anel de raio x0
     * no meio, grossura r, com um vao no angulo z0 de meia abertura x1. high = ate que altura pega. wave = cada onda pega uma vez.
     */
    public record Danger(int shape, double x0, double z0, double x1, double z1, double r, double high, int wave) {
        boolean touches(double x, double z, double body, double above) {
            if (above > high) return false;
            return switch (shape) {
                case CAPSULE -> {
                    double dx = x1 - x0, dz = z1 - z0, n = dx * dx + dz * dz, k = n < 1e-6 ? 0 : Math.clamp(((x - x0) * dx + (z - z0) * dz) / n, 0, 1);
                    yield Math.hypot(x - x0 - dx * k, z - z0 - dz * k) < r + body;
                }
                case RECT -> x > x0 - body * .5 && x < x1 + body * .5 && z > z0 - body * .5 && z < z1 + body * .5;
                default -> {
                    double far = Math.hypot(x, z), turn = Math.abs(wrap(Math.atan2(z, x) - z0));
                    yield Math.abs(far - x0) < r + body * .6 && turn > x1 - body * .3 / Math.max(.6, far);
                }
            };
        }
    }

    public static final int CAPSULE = 0, RECT = 1, RING = 2;

    public static double chance(long seed, int i) {
        long h = seed * 0x9E3779B97F4A7C15L + i * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) * 0x1.0p-53;
    }

    public static double wrap(double w) { return w - Math.TAU * Math.floor((w + Math.PI) / Math.TAU); }

    // ---------------------------------------------------------------- 1: jaronas cruzando
    /** Quando cada uma passa. As ultimas vem juntas. */
    public static final int[] LANE_AT = {10, 18, 26, 34, 34, 44, 44, 44};
    public static final int LANE_WARN = 9, LANE_RUN = 8;
    public static final double LANE_FAR = 7.5;

    /** {linha em x?, lugar, sentido}. */
    public static double[] lane(long seed, int i) {
        boolean along = (i + (seed & 1)) % 2 == 0;
        double spot = i >= 5 ? (i - 6) * 2.9 : i >= 3 ? (i == 3 ? -1 : 1) * (1.2 + 1.8 * chance(seed, i)) : (chance(seed, i) - .5) * 7;
        return new double[]{along ? 1 : 0, spot, chance(seed, i + 20) < .5 ? -1 : 1};
    }

    // ---------------------------------------------------------------- 2: bambu com um vao
    public static final int[] STALK_AT = {12, 30, 48};
    public static final int STALK_WARN = 11, STALK_LIVE = 7, STALK_LANES = 6;

    /** {linha em x?, qual coluna fica livre}. */
    public static int[] stalks(long seed, int wave) { return new int[]{(int) ((wave + (seed >>> 1)) & 1), (int) (chance(seed, wave + 40) * STALK_LANES)}; }

    public static double stalk(int column) { return -3.75 + 1.5 * column; }

    // ---------------------------------------------------------------- 3: espinhos que varrem
    public static final int[] SWEEP_AT = {8, 36};
    public static final int SWEEP_RUN = 27;
    public static final double SWEEP_GAP = 1.25;

    /** {anda em x?, sentido, meio do vao}. */
    public static double[] sweep(long seed, int wave) { return new double[]{(wave + (seed >>> 2) & 1), chance(seed, wave + 50) < .5 ? -1 : 1, (chance(seed, wave + 60) - .5) * 6}; }

    public static double sweepAt(double age) { return -5 + 10 * Math.clamp(age / SWEEP_RUN, 0, 1); }

    // ---------------------------------------------------------------- 4: facas
    public static final int KNIVES = 18, KNIFE_WARN = 11, KNIFE_RUN = 12;
    public static final double KNIFE_FAR = 6.4;

    public static double knifeAt(int i) { return 2 + i * 2.5; }

    /** {de x, de z, direcao x, direcao z}. */
    public static double[] knife(long seed, int i) {
        double w = chance(seed, i + 70) * Math.TAU, x = Math.cos(w) * KNIFE_FAR, z = Math.sin(w) * KNIFE_FAR;
        double tx = (chance(seed, i + 100) - .5) * 5 - x, tz = (chance(seed, i + 130) - .5) * 5 - z, n = Math.hypot(tx, tz);
        return new double[]{x, z, tx / n, tz / n};
    }

    // ---------------------------------------------------------------- 5: os amigos em volta
    public static final int SHOTS = 32, SHOT_LIFE = 36;
    public static final double FRIENDS_FAR = 5.9, SHOT_SPEED = .30;

    public static double shotAt(int i) { return 12 + i * 1.15; }

    public static double[] friend(int n) { double w = n * Math.TAU / 6 + .3; return new double[]{Math.cos(w) * FRIENDS_FAR, Math.sin(w) * FRIENDS_FAR, w}; }

    /** Onde o tiro i esta t ticks depois do comeco do padrao: {x, z}. */
    public static double[] shot(long seed, int i, double t) {
        var from = friend(i % 6);
        double age = t - shotAt(i), turn = from[2] + Math.PI + .75 * Math.sin(i * .42 + (seed & 7)), far = age * SHOT_SPEED;
        return new double[]{from[0] + Math.cos(turn) * far, from[1] + Math.sin(turn) * far};
    }

    // ---------------------------------------------------------------- 6: luvas gigantes
    public static final int[] PUNCH_AT = {17, 33, 52};
    public static final int PUNCH_WARN = 15, PUNCH_LIVE = 3;

    /** Os retangulos que a onda amassa: {x0, z0, x1, z1}. */
    public static double[][] punches(long seed, int wave) {
        boolean flip = (wave + (seed & 1)) % 2 == 1;
        double h = HALF;
        if (wave == 2) return chance(seed, 7) < .5 ? new double[][]{chance(seed, 8) < .5 ? new double[]{-h, -h, .4, h} : new double[]{-.4, -h, h, h}}
                : new double[][]{chance(seed, 8) < .5 ? new double[]{-h, -h, h, .4} : new double[]{-h, -.4, h, h}};
        return flip ? new double[][]{{-h, -h, 0, 0}, {0, 0, h, h}} : new double[][]{{0, -h, h, 0}, {-h, 0, 0, h}};
    }

    // ---------------------------------------------------------------- 7: os sete aneis e o branco
    public static final int RING_STEP = 9, RING_AT = 8, RING_RUN = 24, BLAST_AT = 98;
    public static final double RING_FAR = 6.8, RING_GAP = .55;

    /** O vao do anel i, que anda de um anel para o outro. */
    public static double ringGap(long seed, int i) { return wrap(chance(seed, 3) * Math.TAU + i * .85 * (chance(seed, 4) < .5 ? -1 : 1)); }

    public static double ringAt(int i, double t) { return RING_FAR * (1 - Math.clamp((t - RING_AT - i * RING_STEP) / RING_RUN, 0, 1)); }

    // ---------------------------------------------------------------- tudo junto
    /** O que machuca neste tick. */
    static List<Danger> live(int key, long seed, int t) {
        var out = new ArrayList<Danger>();
        switch (key) {
            case 1 -> {
                for (int i = 0; i < LANE_AT.length; i++) {
                    int age = t - LANE_AT[i];
                    if (age < 0 || age >= LANE_RUN) continue;
                    var l = lane(seed, i);
                    double a = (-LANE_FAR + 2 * LANE_FAR * age / LANE_RUN) * l[2], b = (-LANE_FAR + 2 * LANE_FAR * (age + 1) / LANE_RUN) * l[2];
                    out.add(l[0] == 1 ? new Danger(CAPSULE, a, l[1], b, l[1], .62, 2.1, i) : new Danger(CAPSULE, l[1], a, l[1], b, .62, 2.1, i));
                }
            }
            case 2 -> {
                for (int w = 0; w < STALK_AT.length; w++) {
                    int age = t - STALK_AT[w];
                    if (age < 0 || age >= STALK_LIVE) continue;
                    var s = stalks(seed, w);
                    for (int c = 0; c < STALK_LANES; c++) {
                        if (c == s[1]) continue;
                        double at = stalk(c);
                        out.add(s[0] == 1 ? new Danger(CAPSULE, -HALF, at, HALF, at, .42, 3, w) : new Danger(CAPSULE, at, -HALF, at, HALF, .42, 3, w));
                    }
                }
            }
            case 3 -> {
                for (int w = 0; w < SWEEP_AT.length; w++) {
                    int age = t - SWEEP_AT[w];
                    if (age < 0 || age > SWEEP_RUN) continue;
                    var s = sweep(seed, w);
                    double at = sweepAt(age) * s[1];
                    for (int side = -1; side <= 1; side += 2) {
                        double a = s[2] + side * SWEEP_GAP, b = side * (HALF + .5);
                        out.add(s[0] == 1 ? new Danger(CAPSULE, at, a, at, b, .34, 2.4, w) : new Danger(CAPSULE, a, at, b, at, .34, 2.4, w));
                    }
                }
            }
            case 4 -> {
                for (int i = 0; i < KNIVES; i++) {
                    double age = t - knifeAt(i) - KNIFE_WARN;
                    if (age < 0 || age >= KNIFE_RUN) continue;
                    var k = knife(seed, i);
                    double a = 2 * KNIFE_FAR * age / KNIFE_RUN, b = 2 * KNIFE_FAR * (age + 1) / KNIFE_RUN;
                    out.add(new Danger(CAPSULE, k[0] + k[2] * a, k[1] + k[3] * a, k[0] + k[2] * b, k[1] + k[3] * b, .22, 1.7, i));
                }
            }
            case 5 -> {
                for (int i = 0; i < SHOTS; i++) {
                    double age = t - shotAt(i);
                    if (age < 2 || age >= SHOT_LIFE) continue;
                    var a = shot(seed, i, t - 1);
                    var b = shot(seed, i, t);
                    out.add(new Danger(CAPSULE, a[0], a[1], b[0], b[1], .20, 1.7, i));
                }
            }
            case 6 -> {
                for (int w = 0; w < PUNCH_AT.length; w++) {
                    int age = t - PUNCH_AT[w];
                    if (age < 0 || age >= PUNCH_LIVE) continue;
                    for (var r : punches(seed, w)) out.add(new Danger(RECT, r[0], r[1], r[2], r[3], 0, 4, w));
                }
            }
            default -> {
                for (int i = 0; i < 7; i++) {
                    int age = t - RING_AT - i * RING_STEP;
                    if (age < 0 || age > RING_RUN - 4) continue;
                    out.add(new Danger(RING, ringAt(i, t), ringGap(seed, i), RING_GAP, 0, .26, 1.9, i));
                }
                if (t == BLAST_AT) out.add(new Danger(RECT, -HALF - 1, -HALF - 1, HALF + 1, HALF + 1, 0, 12, 99));
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- o chao
    /** A altura do chao de uma area de 11 por 11 em volta do meio da caixa. */
    public static final class Ground {
        public static final int N = 11;
        private final double[] high = new double[N * N];
        final Vec3 middle;

        public Ground(Level level, Vec3 middle) {
            this.middle = middle;
            for (int i = 0; i < high.length; i++) high[i] = floor(level, middle, middle.x + i % N - N / 2, middle.z + i / N - N / 2);
        }

        /** A altura no mundo num lugar contado do meio. */
        public double at(double x, double z) {
            int i = Math.clamp(Math.round(x) + N / 2, 0, N - 1), j = Math.clamp(Math.round(z) + N / 2, 0, N - 1);
            return high[j * N + i];
        }

        public Vec3 place(double x, double up, double z) { return new Vec3(middle.x + x, at(x, z) + up, middle.z + z); }

        /** Quanto o lugar e torto. 0 = um piso liso. */
        double rough() {
            double all = 0;
            for (double h : high) all += Math.abs(h - middle.y);
            return all / high.length;
        }
    }

    static double floor(Level level, Vec3 middle, double x, double z) {
        Vec3 from = new Vec3(x, middle.y + 2.4, z), to = new Vec3(x, middle.y - 4, z);
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS ? middle.y : hit.getLocation().y;
    }
}
