package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.BossArts.*;

/**
 * The gardener dances. The flower plays a game with turns: in its own one the prey stands in a box and may only dodge, and
 * then the box opens, and the flower takes whatever comes.
 */
final class FloweryArts {
    private FloweryArts() {}
    static final int BAMBOO = 0, THORNS = 1, LILY = 2, COPY = 3;
    /** Fields: the box, and the dark around it. */
    static final int BOX = 1;
    /** How long the prey may strike. */
    static final int FREE = 105;

    // ------------------------------------------------------------------ the gardener

    /** Blue, blue, white. The same kick three times, never at the same time. */
    private static final BossArt JARONAS = new ArtKit.Dash("jaronas", 13, 150, 1, 1, 17, 6, 1, 8) {
        @Override int passes(MasterGoal g) { return 2 + g.boss.phase(); }
        @Override void ready(MasterGoal g, int i) { g.pose("=skill1@4", 0, warn - 2, warn); g.glint(warn - 2, false); g.sound(CombatSounds.WHITE_CUE.get(), 1.8f, 1 + .06f * i); }
        @Override void go(MasterGoal g, int i) { g.pose("=skill1@10", 0, 1, move + 8); g.sound(CombatSounds.JARONA.get(), 2, 1 + .06f * i); }
        @Override void done(MasterGoal g, int i) { g.sound(CombatSounds.JARONA_HIT.get(), 1.4f, 1); }
    };

    private static final BossArt DANCE = new ArtKit.Row("danca", 8, 14, 140, 1, 1, CombatSounds.SWING_KICK, CombatSounds.HIT_KICK,
            new Blow(11, "=hit1@3", 0, 3.2, 130, 4, 14), new Blow(19, "=hit2@3", 0, 3.4, 190, 4, 14), new Blow(38, "=hit1@3", 0, 3.2, 130, 4, 14), new Blow(44, "=hit2@3", 0, 3.4, 190, 4, 14), new Blow(70, "=hit3@6", 0, 3.6, 130, 12, 55)) {
        @Override void struck(MasterGoal g, Blow b, int i) { g.sound(CombatSounds.PETAL_BELL.get(), 1.3f, (float) Math.pow(2, new int[]{0, 2, 4, 5, 12}[i] / 12.)); }
    };

    /** Rows of bamboo across the sand, and one of them stays empty. */
    private static final BossArt GROVE = new BossArt("bambuzal", 0, 30, 12, 200, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill2@8", 0, 12, 40); g.sound(CombatSounds.BAMBOO_GROW.get(), 2, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            int many = 1 + g.boss.phase() + g.boss.form();
            if (t % 34 == 6 && t / 34 < many) {
                Vec3 way = g.towards(g.enemy.position()), side = new Vec3(-way.z, 0, way.x), at = ahead(g, g.enemy, 4);
                int free = 1 + g.roll(3);
                for (int i = 0; i < 5; i++) if (i != free) stalks(g, at.add(side.scale((i - 2) * 2.1)), way, 9, .95, 24);
                if (t / 34 > 0) g.pose("=skill2@8", 0, 12, 30);
            }
            return t < many * 34 + 18;
        }
    }.reaches().stubborn();

    static void stalks(MasterGoal g, Vec3 mid, Vec3 way, double half, double wide, int warn) {
        Vec3 a = floor(g, mid.subtract(way.scale(half))), b = floor(g, mid.add(way.scale(half)));
        g.beam(a, b, wide, 8, warn, BAMBOO);
        g.later(warn, () -> g.level.playSound(null, mid.x, mid.y, mid.z, CombatSounds.BAMBOO_GROW.get(), SoundSource.HOSTILE, 1.5f, 1));
    }

    /** They grow behind the prey and push it towards him. */
    private static final BossArt BRAMBLE = new BossArt("espinheiro", 0, 30, 11, 200, 1, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill3@9", 0, 14, 60); g.sound(CombatSounds.THORNS_BLOOM.get(), 2, .9f); }
        @Override boolean run(MasterGoal g, int t) {
            if (t == 4) { Vec3 m = g.mob.position(); g.struck.clear(); int n = 5; for (int i = 0; i < n; i++) { int k = n - 1 - i; g.later(i * 8, () -> g.band(m, 2.2 + k * 2.6, 4.8 + k * 2.6, 22, 7)); } }
            if (t == 58) { g.pose("=hit3@6", 0, 14, 26); g.glint(14, false); }
            if (t > 58 && t < 72 && g.gap() > 1.6) g.glide(g.towards(g.enemy.position()), .7);
            if (t == 72) { g.worth = 40; g.sound(CombatSounds.JARONA_HIT.get(), 2, .9f); g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 3.4, 1, 8, false); g.cut(3.6, 130, 9, false); }
            return t < 86;
        }
    }.stubborn();

    /** From leaf to leaf. */
    private static final BossArt LILIES = new ArtKit.Hops("vitoria_regia", 11, 170, 1, 1, 22, 7, 3.6, 9) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase(); }
        @Override void leap(MasterGoal g, int i) { g.prop(g.mob.position(), 2, LILY, 1, 16); g.pose("leap", 0, 18, 28); g.sound(CombatSounds.LILY_BOING.get(), 2, 1 + .1f * i); }
        @Override void land(MasterGoal g, int i) { g.sound(CombatSounds.SLAM.get(), 1.8f, 1); g.pose("dive_land", 0, 1, 10); g.shock(g.mob.position(), 9, .55, 5); }
    };

    /** Four of him, and a fan of petals. */
    private static final BossArt COPIES = new ArtKit.Volley("copias", 0, 10, 300, 1, 2, 16, 11, "=skill6@16") {
        @Override int many(MasterGoal g) { return 5; }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.COPIES.get(), 2.2f, 1); }
        @Override void send(MasterGoal g, int i) {
            g.sound(CombatSounds.COPY_GO.get(), 2, 1 + .06f * i);
            if (i == 4) { for (int k = -4; k <= 4; k++) g.shot(g.mob.position().add(0, 1.2, 0), g.towards(g.enemy.position()).yRot(k * .17f).scale(.8), .28, 5, 34, 0, false); return; }
            Vec3 at = ahead(g, g.enemy, 5), from = floor(g, at.add(dir(g.roll(63) / 10.).scale(9)));
            g.beam(from, floor(g, at.add(at.subtract(from).multiply(1, 0, 1).normalize().scale(8))), 1, 7, 20, COPY);
        }
    };

    // ------------------------------------------------------------------ the first flower

    /** No box this time: petals in spirals, of every colour, and the gaps turn. */
    private static final BossArt PETALS = new BossArt("petalas", 0, 99, 13, 260, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("petalas", 0, 14, 130); g.sound(CombatSounds.PETAL_FAN.get(), 2.4f, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            int arms = 3 + g.boss.phase(), ticks = 90 + 20 * g.boss.phase();
            if (t >= 14 && t < ticks && t % 5 == 0) {
                Vec3 o = g.mob.position().add(0, 1, 0);
                double turn = t * .034 * (t < ticks / 2 ? 1 : -1);
                for (int i = 0; i < arms; i++) g.shot(o, dir(turn + i * Math.TAU / arms).scale(.4), .26, 5, 44, t / 5 + i, false);
                if (t % 20 == 0) g.sound(CombatSounds.PETAL_SKIP.get(), 1.6f, 1 + t * .004f);
            }
            if (t % 40 == 30 && t < ticks) g.shock(g.mob.position(), 16, .5, 6);
            return t < ticks + 16;
        }
    }.reaches().stubborn();

    /** What runs in the box now. */
    private static final class Play {
        final int key, at; final long seed; final Map<UUID, Set<Integer>> met = new HashMap<>();
        Play(int key, int at, long seed) { this.key = key; this.at = at; this.seed = seed; }
    }

    /** The turn of the flower. lots: what comes one after the other, and what comes together. */
    private static abstract class Turn extends BossArt {
        private final Map<MasterGoal, State> games = new WeakHashMap<>();
        private static final class State { Vec3 mid; FloweryTricks.Ground ground; List<Play> plays = new ArrayList<>(); int ends; final Set<UUID> hurt = new HashSet<>(); }

        Turn(String id, double weight, int rest, int phase) { super(id, 0, 99, weight, rest, 2, phase); reaches(); stubborn(); away = true; }

        /** keys in rows: each row waits until the one before it is over, the keys of one row run together. */
        abstract int[][] keys(MasterGoal g);
        boolean last() { return false; }

        @Override void begin(MasterGoal g) {
            State s = new State();
            games.put(g, s);
            Vec3 m = g.boss.trial.middle(), d = g.enemy.position().subtract(m).multiply(1, 0, 1);
            s.mid = floor(g, m.add(d.scale(Math.min(1, 6 / Math.max(.1, d.length())))));
            s.ground = new FloweryTricks.Ground(g.level, s.mid);
            int at = 26;
            for (int[] row : keys(g)) {
                int longest = 0;
                for (int i = 0; i < row.length; i++) { s.plays.add(new Play(row[i], at + i * 22, g.mob.getRandom().nextLong() & 0xffffffL)); longest = Math.max(longest, i * 22 + FloweryTricks.LENGTH[row[i]]); }
                at += longest + 6;
            }
            s.ends = at;
            // It leaves the box, and looks into it.
            Vec3 away = s.mid.subtract(m).multiply(1, 0, 1), side = away.length() < 1 ? dir(g.roll(63) / 10.) : away.normalize().scale(-1), to = floor(g, s.mid.add(side.scale(8.2)));
            g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 2.4, 1, 10, false);
            g.mob.teleportTo(to.x, to.y, to.z);
            g.pose("vez", 0, 12, at);
            g.sound(CombatSounds.TURN_BOX.get(), 2.4f, 1);
            g.call(1, 44);
            g.field(s.mid, FloweryTricks.HALF, 1, at, 999, 0, BOX);
            g.boss.prey().forEach(p -> { for (int i = 0; i < 1; i++) { double r = Math.min(2.6, g.roll(20) / 10.); Vec3 o = s.mid.add(dir(g.roll(63) / 10.).scale(r)); p.teleportTo(o.x, o.y + .05, o.z); p.setDeltaMovement(Vec3.ZERO); p.hurtMarked = true; } });
        }

        @Override boolean run(MasterGoal g, int t) {
            State s = games.get(g);
            if (s == null) return false;
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            double side = FloweryTricks.HALF - .35;
            for (ServerPlayer p : g.boss.prey()) {
                // The client holds its own player already. This is for who got out all the same.
                double x = p.getX() - s.mid.x, z = p.getZ() - s.mid.z;
                if (Math.abs(x) > side + .5 || Math.abs(z) > side + .5) p.teleportTo(s.mid.x + Math.clamp(x, -side, side), p.getY(), s.mid.z + Math.clamp(z, -side, side));
            }
            for (Play play : s.plays) {
                int age = t - play.at;
                if (age == 0) PacketDistributor.sendToPlayersNear(g.level, null, s.mid.x, s.mid.y, s.mid.z, 96, new Flowery.Fx(Flowery.Effect.TRICK, g.mob.getId(), g.now(), FloweryTricks.LENGTH[play.key] + 8, true, play.key, s.mid, new Vec3(play.seed, 0, 0)));
                if (age < 0 || age > FloweryTricks.LENGTH[play.key]) continue;
                cue(g, s.mid, play, age);
                for (ServerPlayer p : g.boss.prey()) for (var d : FloweryTricks.live(play.key, play.seed, age)) {
                    double x = p.getX() - s.mid.x, z = p.getZ() - s.mid.z;
                    if (!d.touches(x, z, .22, p.getY() - s.mid.y)) continue;
                    if (!play.met.computeIfAbsent(p.getUUID(), u -> new HashSet<>()).add(d.wave())) continue;
                    // The white of the seventh fills everything: a blade in time, or a dash.
                    boolean white = d.wave() == 99;
                    g.worth = 60;
                    if (g.hit(p, white ? 14 : 4.4 + 4 * FloweryTricks.POWER[play.key], !white, s.mid.add(0, 1, 0))) s.hurt.add(p.getUUID());
                }
            }
            if (t < s.ends) return true;
            games.remove(g);
            g.sound(CombatSounds.TURN_BOX_OPEN.get(), 2.2f, 1);
            if (last()) return false;
            int free = FREE - 25 * (g.boss.phase() - 1);
            g.quiet = g.now() + free;
            g.call(2, 50);
            g.pose("sua_vez", 0, 10, free);
            // Nobody was touched: that frightens it.
            if (s.hurt.isEmpty() && !g.boss.prey().isEmpty()) { g.later(14, () -> { g.call(6, 36); g.sound(CombatSounds.ONCE_MORE.get(), 2.4f, 1); }); g.boss.strain(70); }
            return false;
        }

        private static void cue(MasterGoal g, Vec3 m, Play play, int t) {
            net.minecraft.sounds.SoundEvent s = null;
            float pitch = 1, loud = 1.4f;
            switch (play.key) {
                case 1 -> { for (int a : FloweryTricks.LANE_AT) if (t == a) s = CombatSounds.JARONA.get(); }
                case 2 -> { for (int a : FloweryTricks.STALK_AT) if (t == a) s = CombatSounds.BAMBOO_GROW.get(); }
                case 3 -> { if (t >= 8 && t < 62 && t % 5 == 0) { s = CombatSounds.THORN_SNAP.get(); pitch = .9f + .003f * t; } }
                case 4 -> { if (t % 5 == 0 && t < 48) s = CombatSounds.FRIEND_KNIFE.get(); }
                case 5 -> { if (t >= 12 && t < 50 && t % 4 == 0) { s = CombatSounds.PETAL_SKIP.get(); pitch = 1 + .004f * t; } }
                case 6 -> { for (int a : FloweryTricks.PUNCH_AT) if (t == a) { s = CombatSounds.SLAM.get(); loud = 2; } }
                default -> {
                    for (int i = 0; i < 7; i++) if (t == FloweryTricks.RING_AT + i * FloweryTricks.RING_STEP) { s = CombatSounds.PETAL_BELL.get(); pitch = (float) Math.pow(2, (new int[]{0, 2, 4, 5, 7, 9, 11}[i] - 5) / 12.); }
                    if (t == FloweryTricks.BLAST_AT - 18) { s = CombatSounds.LAST_CHARGE.get(); loud = 2.4f; g.call(3, 20); g.glint(18, false); }
                    if (t == FloweryTricks.BLAST_AT) { s = CombatSounds.LAST_END.get(); loud = 3; }
                }
            }
            if (s != null) g.level.playSound(null, m.x, m.y + 1, m.z, s, SoundSource.HOSTILE, loud, pitch);
        }
    }

    private static int[] pick(MasterGoal g, int n) {
        List<Integer> all = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6));
        Collections.shuffle(all, new Random(g.mob.getRandom().nextLong()));
        return all.subList(0, n).stream().mapToInt(i -> i).toArray();
    }

    private static final BossArt TURN = new Turn("vez_da_flor", 20, 0, 1) {
        @Override int[][] keys(MasterGoal g) {
            int[] k = pick(g, 4);
            return g.boss.phase() == 1 ? new int[][]{{k[0]}, {k[1]}, {k[2]}} : new int[][]{{k[0], k[1]}, {k[2], k[3]}};
        }
    };

    private static final BossArt TURN_OF_WHITE = new Turn("sete_cores", 9, 700, 1) {
        @Override int[][] keys(MasterGoal g) { int[] k = pick(g, 2); return g.boss.phase() == 1 ? new int[][]{{k[0]}, {7}} : new int[][]{{k[0], k[1]}, {7}}; }
    };

    /** It sings. Everything it knows, at once, and the white at the end of it. */
    private static final BossArt FINALE = new Turn("ultima_jarona", 0, 0, 3) {
        @Override int[][] keys(MasterGoal g) { return new int[][]{{1, 4}, {6, 3}, {2, 5}, {7, 4}}; }
        @Override boolean last() { return true; }
    };

    /** In the turn of the prey the garden still moves, a little. */
    private static void sky(MasterGoal g) {
        if (!g.hush(g.now()) && g.boss.beast()) return;
        Vec3 o = g.mob.position();
        double a = g.roll(63) / 10.;
        for (int i = 0; i < 7; i++) g.shot(o.add(0, 1, 0), dir(a + i * Math.TAU / 7).scale(.34), .24, 4, 40, i, false);
        g.sound(CombatSounds.PETAL_FAN.get(), 1.4f, 1);
    }

    static final Moves MOVES = new Moves(List.of(FEINT, JARONAS, DANCE, GROVE, BRAMBLE, LILIES, COPIES, PETALS, TURN, TURN_OF_WHITE), FINALE, FloweryArts::sky);
}
