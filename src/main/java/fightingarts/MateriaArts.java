package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/**
 * Matter. The duel is against a man with two blades on chains. The fight at full strength is against what lives in his
 * circle: it does not fight, it changes what the floor is, looks, and turns.
 */
final class MateriaArts {
    private MateriaArts() {}
    static final int CHAIN = 0, LIGHT = 1, CELL = 2, GAZE = 3, CROSS = 4;
    static final int FEATHER = 0, BLADE = 1;

    // ------------------------------------------------------------------ the man

    /** Goes out, and comes back: there are two blows in each throw. */
    private static final BossArt COMPASS = new ArtKit.Row("compasso", 9, 14, 140, 1, 1, CombatSounds.CHAIN_THROW, CombatSounds.CRYSTAL_CUT,
            new Blow(13, "hit_combo1_inicio", 0, 3.4, 170, 4, 14), new Blow(22, "hit_combo1_final", 0, 3.6, 170, 4, 14),
            new Blow(40, "hit_combo2_inicio", 0, 3.6, 170, 4, 14), new Blow(47, "hit_combo2_final", 0, 3.8, 170, 4, 14), new Blow(74, "hitslash", 0, 4.2, 130, 12, 55)) {
        @Override void struck(MasterGoal g, Blow b, int i) { if (i == 4) for (int s = -1; s <= 1; s += 2) g.crescent(g.mob.position(), g.flat().yRot(s * .5f), .8, 1.9, 6, 22); }
    };

    /** Both blades fly, turn in the air and come home through whoever stands between. */
    private static final BossArt THROW = new ArtKit.Volley("arremesso", 7, 10, 170, 1, 1, 13, 16, "=skill1@12") {
        @Override int many(MasterGoal g) { return 2 + g.boss.phase(); }
        @Override boolean again() { return true; }
        @Override void send(MasterGoal g, int i) {
            g.sound(CombatSounds.CHAIN_THROW.get(), 1.8f, .9f + .05f * i);
            Vec3 hand = g.mob.position().add(0, 1.3, 0), way = g.towards(ahead(g, g.enemy, 7)), far = hand.add(way.scale(15));
            g.shot(hand, way.scale(.95), .5, 6, 16, BLADE, false);
            g.later(19, () -> { Vec3 back = g.mob.position().add(0, 1.3, 0).subtract(far); g.shot(far, back.normalize().scale(.95), .5, 6, (int) (back.length() / .95), BLADE, false); g.sound(CombatSounds.CHAIN_CATCH.get(), 1.5f, 1.2f); });
        }
    };

    /** The chain bites the floor, and the man follows it. */
    private static final BossArt HOOK = new ArtKit.Dash("gancho", 10, 170, 1, 1, 18, 6, 1.1, 9) {
        @Override int passes(MasterGoal g) { return 1 + g.boss.phase(); }
        @Override void ready(MasterGoal g, int i) { g.pose("=hitslash@6", 0, warn - 3, warn); g.sound(CombatSounds.CHAIN_PIN.get(), 1.8f, .9f); }
        @Override void go(MasterGoal g, int i) { g.pose("=hit_falling@4", 0, 1, move + 8); g.sound(CombatSounds.CHAIN_REEL.get(), 1.9f, 1); }
        @Override void done(MasterGoal g, int i) { g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 3.2, 1, 14, true); g.disc(g.mob.position(), 3.2, 7, true, 1.2); g.sound(CombatSounds.CROSS_CUT.get(), 1.7f, .8f); }
    };

    /** The chains turn around him, low and then high. */
    private static final BossArt WHIRL = new BossArt("giro", 0, 8, 10, 210, 1, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill3@12", 0, 22, 96); g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 9, 1, 22, true); g.sound(CombatSounds.CHAIN_WHIRL.get(), 2, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 22) { double a = Math.atan2(g.flat().z, g.flat().x) + Math.PI / 2; for (int i = 0; i < 2; i++) g.arm(g.mob.position(), a + i * Math.PI, .11 * g.side, 9, .5, 7, 66, false); }
            if (t % 16 == 8) g.sound(CombatSounds.CHAIN_WHIRL.get(), 1.6f, 1);
            return t < 96;
        }
    }.slow().stubborn();

    // ------------------------------------------------------------------ both

    static void cross(MasterGoal g, Vec3 at, double a, double half, double damage, int warn, double length) {
        for (int i = 0; i < 2; i++) { Vec3 d = dir(a + i * Math.PI / 2).scale(length); g.beam(floor(g, at.subtract(d)), floor(g, at.add(d)), half, damage, warn, CROSS); }
        g.later(warn, () -> g.level.playSound(null, at.x, at.y, at.z, CombatSounds.CROSS_CUT.get(), SoundSource.HOSTILE, 2.2f, .8f));
    }

    /** The sky is cut in four where somebody stands. */
    private static final BossArt CROSSES = new ArtKit.Volley("cruz", 0, 13, 170, 3, 1, 12, 22, "=hitslash@7") {
        @Override int many(MasterGoal g) { return 2 + g.boss.phase() + 2 * g.boss.form(); }
        @Override void send(MasterGoal g, int i) {
            Vec3 at = ahead(g, g.enemy, 5);
            double a = i * Math.PI / 4 + (g.boss.form() == 1 ? g.roll(8) * .2 : 0);
            cross(g, at, a, g.boss.form() == 1 ? 1.15 : .9, 9, g.boss.form() == 1 ? 24 : 26, g.boss.form() == 1 ? 24 : 11);
            g.sound(CombatSounds.MARK.get(), 1.8f, .9f + .05f * i);
        }
    };

    // ------------------------------------------------------------------ the wheels full of eyes

    /** A man walks, this one is somewhere else. */
    private static void drift(MasterGoal g, Vec3 to) {
        Vec3 from = g.mob.position(), at = floor(g, to);
        g.fx(Kind.CROSSING, from, at, 1, .8, 8, false);
        g.mob.teleportTo(at.x, at.y, at.z);
        g.sound(CombatSounds.WARP_IN.get(), 2, .8f);
    }

    /** One cell of the net. */
    private static void cell(MasterGoal g, Vec3 mid, int i, int k, double wide, int warn, double damage) {
        Vec3 c = mid.add(i * wide, 0, k * wide), x = new Vec3(wide / 2 - .12, 0, 0);
        g.fx(Kind.LANE, c.subtract(x), c.add(x), 1, wide / 2 - .12, warn, true);
        g.later(warn, () -> {
            g.fx(Kind.BEAM, c.subtract(x), c.add(x), wide / 2 - .12, CELL, 16, true);
            for (ServerPlayer p : g.boss.prey()) if (Math.abs(p.getX() - c.x) < wide / 2 && Math.abs(p.getZ() - c.z) < wide / 2 && p.getY() < c.y + 6) g.hit(p, damage, true, c.add(0, 1, 0));
        });
    }

    /** The floor becomes a board, and only some of it goes on being a floor. */
    private static final BossArt DOMAIN = new BossArt("grade", 0, 40, 14, 230, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("grade", 0, 20, 150); g.sound(CombatSounds.DOMAIN_OPEN.get(), 3, .9f); g.field(g.boss.trial.middle(), 17, 1, 168 + 30 * g.boss.phase(), 999, 0, 1); }
        @Override boolean run(MasterGoal g, int t) {
            int turns = 4 + g.boss.phase(), each = g.boss.phase() > 1 ? 30 : 34, k = (t - 14) % each, n = (t - 14) / each;
            if (t < 14) return true;
            if (n >= turns) return k < 14;
            if (k == 0) {
                Vec3 mid = g.boss.trial.middle();
                int form = g.roll(4);
                for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) {
                    if (Math.hypot(i, j) > 3.5) continue;
                    boolean bad = switch (form) { case 0 -> (i + j & 1) == (n & 1); case 1 -> Math.floorMod(i + n, 3) != 0; case 2 -> Math.floorMod(j + n, 3) != 0; default -> Math.floorMod(i * 2 + j + n, 4) != 0; };
                    if (bad) cell(g, mid, i, j, 5, 24, 9);
                }
                g.sound(CombatSounds.MATTER_FORM.get(), 2.2f, .8f + .06f * n);
            }
            if (k == 24) { g.sound(CombatSounds.DEEP_CUT.get(), 2.4f, .7f); g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .7, 1, 9, false); }
            return true;
        }
    }.reaches().stubborn();

    /** It looks, and it turns its head. */
    private static final BossArt STARE = new BossArt("olhar", 0, 40, 12, 300, 2, 1) {
        @Override void begin(MasterGoal g) { drift(g, g.boss.trial.middle()); g.pose("olhar", 0, 26, 180); g.sound(CombatSounds.ANGEL_CHARGE.get(), 3, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int arms = 1 + g.boss.phase(), ticks = 130;
            Vec3 m = g.boss.trial.middle();
            if (t == 3) { g.from = g.towards(g.enemy.position()); for (int i = 0; i < arms; i++) { Vec3 d = g.from.yRot((float) (Math.PI / arms + i * Math.TAU / arms)); g.fx(Kind.LANE, m, m.add(d.scale(17)), 1, .8, 23, true); } }
            if (t == 26) {
                g.sound(CombatSounds.ANGEL_RAY.get(), 3, .9f);
                for (int i = 0; i < arms; i++) { Vec3 d = g.from.yRot((float) (Math.PI / arms + i * Math.TAU / arms)); double a = Math.atan2(d.z, d.x); g.arm(m, a, .034 * g.side, 17, .7, 9, ticks / 2, true); g.later(ticks / 2 + 8, () -> g.arm(m, a + .034 * g.side * (ticks / 2), -.042 * g.side, 17, .7, 9, ticks / 2, true)); }
            }
            if (t > 40 && t < 150 && t % (g.boss.phase() > 1 ? 18 : 26) == 0) g.shock(m, 17, .5, 6);
            return t < 26 + ticks + 20;
        }
    }.reaches().stubborn();

    /** Wheel within wheel: each ring of the floor in its turn. */
    private static final BossArt WHEELS = new BossArt("rodas", 0, 40, 12, 220, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("rodas", 0, 22, 130); g.sound(CombatSounds.ANGEL_HUM.get(), 3, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            int turns = 4 + 2 * g.boss.phase(), each = 20;
            if (t % each == 4 && t / each < turns) {
                int n = t / each;
                Vec3 m = g.boss.phase() > 1 && n % 3 == 2 ? ahead(g, g.enemy, 3) : g.boss.trial.middle();
                ArtKit.rings(g, m, 3.4, 6, n & 1, 21, 8);
                g.sound(CombatSounds.MATTER_RISE.get(), 2, .8f + .05f * n);
            }
            return t < turns * each + 26;
        }
    }.reaches().stubborn();

    /** Six wings shake. Every golden feather may be cut. */
    private static final BossArt FEATHERS = new BossArt("penas", 0, 40, 12, 200, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("penas", 0, 16, 110); g.sound(CombatSounds.ANGEL_RISE.get(), 2.6f, 1); }
        @Override boolean run(MasterGoal g, int t) {
            int waves = 5 + 3 * g.boss.phase();
            if (t >= 16 && (t - 16) % 10 == 0 && (t - 16) / 10 < waves) {
                int n = (t - 16) / 10, many = 13 + 3 * g.boss.phase();
                Vec3 o = g.mob.position().add(0, 1.1, 0);
                for (int i = 0; i < many; i++) g.shot(o, dir(i * Math.TAU / many + n * .17 * g.side).scale(.42), .26, 5, 42, FEATHER, n % 3 == 2);
                g.sound(CombatSounds.MATTER_BOLT.get(), 1.4f, 1 + .04f * n);
            }
            if (t == 40 || t == 80) { List<ServerPlayer> p = g.boss.prey(); for (int i = -2; i <= 2 && !p.isEmpty(); i++) g.hunt(p.get(g.roll(p.size())), g.mob.position().add(0, 4, 0), g.flat().yRot(i * .7f).scale(.5).add(0, .3, 0), .36, 6, .07, 80, FEATHER, null); }
            return t < 16 + waves * 10 + 20;
        }
    }.reaches().stubborn();

    /** Be not afraid. */
    private static final BossArt FEAR_NOT = new BossArt("nao_temas", 0, 40, 9, 420, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("nao_temas", 0, 26, 74); g.sound(CombatSounds.DOMAIN_HUM.get(), 4, .6f); g.stillness(26, 40, 13); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            // What was thrown before the word falls after it.
            if (t == 52) { Vec3 at = g.enemy.position(); g.later(16, () -> { cross(g, at, 0, 1.3, 11, 12, 24); if (g.boss.phase() > 1) cross(g, at, Math.PI / 4, 1.3, 11, 24, 24); }); }
            return t < 92;
        }
    }.reaches().stubborn();

    /** Light, as high as a wall, with one door. */
    private static final BossArt WINGS = new BossArt("asas", 0, 40, 11, 240, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("asas", 0, 18, 120); g.sound(CombatSounds.MATTER_STORM.get(), 2.6f, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            int many = 3 + g.boss.phase();
            if (t % 30 == 6 && t / 30 < many) {
                int n = t / 30;
                Vec3 way = dir(n * Math.PI / 2 * g.side + (n > 2 ? Math.PI / 4 : 0));
                Vec3 side = new Vec3(-way.z, 0, way.x);
                double own = g.enemy.position().subtract(g.boss.trial.middle()).dot(side), where = Math.clamp(own + (g.roll(2) * 2 - 1) * (3 + g.roll(3)), -10, 10);
                g.wall(way, where, 2, .52, 10, 24);
                g.sound(CombatSounds.CRYSTAL_CUT.get(), 2, .7f);
            }
            return t < many * 30 + 50;
        }
    }.reaches().stubborn();

    /** It falls on somebody, and the sand takes its shape. */
    private static final BossArt DESCENT = new ArtKit.Hops("descida", 12, 170, 2, 1, 26, 11, 5.2, 11) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase(); }
        @Override void leap(MasterGoal g, int i) { g.pose("descida", 0, 26, 36); g.sound(CombatSounds.WARP_OUT.get(), 2, .7f); }
        @Override void land(MasterGoal g, int i) { g.sound(CombatSounds.WHITE_FIRE.get(), 2.4f, .8f); g.shock(g.mob.position(), 14, .6, 6); for (int k = 0; k < 8; k++) g.shot(g.mob.position().add(0, 1, 0), dir(k * Math.PI / 4 + i * .4).scale(.5), .3, 5, 32, FEATHER, false); }
    };

    /** Everything that has been made is taken back, in the order in which it was made. */
    private static final BossArt SEVENTH = new BossArt("setimo_dia", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) { g.pose("setimo_dia", 0, 40, 420); drift(g, g.boss.trial.middle()); g.sound(CombatSounds.MATERIA_AWAKEN.get(), 4, .7f); g.field(g.boss.trial.middle(), 17, 1, 400, 999, 0, 1); }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 m = g.boss.trial.middle();
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t >= 16 && t < 120 && (t - 16) % 17 == 0) ArtKit.rings(g, m, 3.4, 6, (t - 16) / 17 & 1, 19, 9);
            if (t == 126) g.stillness(24, 30, 14);
            if (t == 196) for (int i = 0; i < 3; i++) { double a = i * Math.TAU / 3 + .4; g.arm(m, a, .04 * g.side, 17, .7, 10, 80, true); }
            if (t == 196) g.sound(CombatSounds.ANGEL_RAY.get(), 4, .8f);
            if (t > 290 && t <= 290 + 4 * 20 && (t - 291) % 20 == 0) { int n = (t - 291) / 20; cross(g, n == 3 ? m : ahead(g, g.enemy, 4), n * Math.PI / 4, 1.3 + .35 * n, 11, 20, 24); }
            if (t == 372) { List<Vec3> safe = new ArrayList<>(); for (ServerPlayer p : g.boss.prey()) safe.add(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(6)))); g.reap(safe, 2, 36, 17); g.sound(CombatSounds.ANGEL_CHARGE.get(), 4, .7f); }
            if (t == 408) g.sound(CombatSounds.CROSS_CUT.get(), 4, .5f);
            return t < 424;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        Vec3 at = ahead(g, g.enemy, 8);
        if (g.roll(3) == 0) cross(g, at, g.roll(63) / 10., .8, 6, 28, 7);
        else g.bolt(at, 26, 2, 6);
    }

    static final Moves MOVES = new Moves(List.of(FEINT, COMPASS, THROW, HOOK, WHIRL, CROSSES, DOMAIN, STARE, WHEELS, FEATHERS, FEAR_NOT, WINGS, DESCENT), SEVENTH, MateriaArts::sky);
}
