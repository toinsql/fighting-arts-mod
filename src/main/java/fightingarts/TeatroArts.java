package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Cardboard and truth. Half of what one sees cannot hurt, and the other half waits for that thought. */
final class TeatroArts {
    private TeatroArts() {}
    static final int WALL = 0, DOUBLE = 1, FIGURE = 2, SUN = 3, KICK = 1;

    /** Two lies and a true fist. */
    private static final BossArt LIES = new ArtKit.Row("mentira_mentira_verdade", 7, 13, 150, 3, 1, CombatSounds.SWING_PAPER, CombatSounds.HIT_FIST,
            new Blow(12, "=hit1@3", 0, 3, 140, 3, 14), new Blow(22, "=hit2@3", 0, 3.4, 160, 3, 14), new Blow(54, "=hit3@5", 0, 3.2, 110, 11, 52)) {
        @Override void struck(MasterGoal g, Blow b, int i) { if (i == 1) g.sound(CombatSounds.APPLAUSE.get(), 1.2f, 1.2f); }
    };

    private static final BossArt KICKS = new ArtKit.Dash("voadora", 11, 180, 3, 1, 19, 7, 1.2, 9) {
        @Override int passes(MasterGoal g) { return 1 + g.boss.phase() + g.boss.form(); }
        @Override void ready(MasterGoal g, int i) { g.pose("=leap@4", 0, warn - 4, warn); g.sound(CombatSounds.PAGE_FLIP.get(), 1.8f, .8f); }
        @Override void go(MasterGoal g, int i) { g.pose("=skill5_kick@4", 0, 1, move + 6); g.sound(CombatSounds.PAPER_KICK.get(), 1.9f, .9f); }
        @Override void done(MasterGoal g, int i) { g.sound(CombatSounds.TRUE_KICK.get(), 1.6f, 1); if (g.boss.form() == 1) g.prop(g.mob.position(), 2, WALL, 1, 14); }
    };

    /** Scenery falls over, piece after piece, towards the prey. */
    private static final BossArt DOMINO = new BossArt("domino", 0, 28, 11, 210, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill3@6", 0, 12, 40); g.heading = g.towards(g.enemy.position()); g.from = g.mob.position(); g.sound(CombatSounds.BOARD_RISE.get(), 2, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            int rows = g.boss.form() == 0 ? 1 : g.boss.phase() + 1, many = 7;
            for (int r = 0; r < rows; r++) for (int i = 0; i < many; i++) if (t == 6 + r * 30 + i * 5) {
                Vec3 way = g.heading.yRot(r == 0 ? 0 : (r == 1 ? .7f : -.7f)), side = new Vec3(-way.z, 0, way.x), c = floor(g, g.from.add(way.scale(2.5 + i * 2.7)));
                double half = 1.6 + i * .5;
                g.fx(Kind.LANE, c.subtract(side.scale(half)), c.add(side.scale(half)), 1, 1.35, 20, true);
                g.prop(c, half, WALL, 20, 10);
                int n = i;
                g.later(20, () -> { g.level.playSound(null, c.x, c.y, c.z, CombatSounds.BOARD_FALL.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.8f, .8f + .05f * n); g.lane(c.subtract(side.scale(half)), c.add(side.scale(half)), 1.35, 8, true); });
            }
            return t < 6 + (rows - 1) * 30 + many * 5 + 22;
        }
    }.reaches().stubborn();

    /** Four of them raise the arm. Only the true one shines. */
    private static final BossArt DOUBLES = new BossArt("dubles", 0, 20, 12, 260, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill2@6", 0, 6, 12); g.sound(CombatSounds.PAPER_CLONE.get(), 2, .9f); }
        @Override boolean run(MasterGoal g, int t) {
            int many = 1 + g.boss.phase() + g.boss.form(), each = 44, k = (t - 6) % each, i = (t - 6) / each;
            if (t < 6) return true;
            if (i >= many) return k < 10;
            if (k == 0) {
                int n = 4 + g.boss.form(), true_ = g.roll(n);
                double a = g.roll(63) / 10.;
                g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 1.2, 1, 8, false);
                for (int c = 0; c < n; c++) {
                    Vec3 at = floor(g, g.enemy.position().add(dir(a + c * Math.TAU / n).scale(3.4 + g.extra())));
                    if (c == true_) { g.mob.teleportTo(at.x, at.y, at.z); continue; }
                    g.prop(at, g.mob.getBbHeight(), DOUBLE, 1, 26);
                    // A lie that is believed bursts.
                    g.later(38, () -> { g.fx(Kind.CRASH, at, at, 2.1, 1, 12, true); g.disc(at, 2.1, 5, true, 2.5); });
                    g.fx(Kind.CIRCLE, at, at, 2.1, 1, 38, true);
                }
                g.sound(CombatSounds.POOF.get(), 2, 1);
                g.pose("=hit3@5", 0, 24, 34);
            }
            if (k == 12) g.glint(12, false);
            if (k == 20) g.locked = true;
            if (k == 24) { g.worth = 40; g.sound(CombatSounds.HIT_FIST.get(), 2, .8f); g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 4, 1, 8, false); g.cut(3.9, 130, 9, false); }
            if (k == 28) g.locked = false;
            return true;
        }
    }.reaches().stubborn();

    /** The cast walks on, and each of them does one thing. */
    private static final BossArt CAST = new ArtKit.Volley("elenco", 0, 11, 280, 3, 1, 14, 11, "=skill5@14") {
        @Override int many(MasterGoal g) { return 4 + g.boss.phase() + 3 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.CAST_UP.get(), 2.2f, 1); }
        @Override void send(MasterGoal g, int i) {
            Vec3 edge = floor(g, g.enemy.position().add(dir(i * 2.4 + 1).scale(9))), at = ahead(g, g.enemy, 8);
            g.prop(edge, 2, FIGURE + 4 * (i % 7), 2, 34);
            g.sound(CombatSounds.PAGE_FLIP.get(), 1.6f, .9f + .04f * i);
            switch (i % 4) {
                case 0 -> g.beam(edge, floor(g, edge.add(at.subtract(edge).normalize().scale(22))), 1, 7, 24, 0);
                case 1 -> g.later(12, () -> { for (int s = -1; s <= 1; s++) g.shot(edge.add(0, 1, 0), g.enemy.position().subtract(edge).multiply(1, 0, 1).normalize().yRot(s * .22f).scale(.8), .3, 5, 34, 0, false); });
                case 2 -> g.bolt(at, 24, 2.6, 8);
                default -> g.later(14, () -> { List<ServerPlayer> p = g.boss.prey(); if (!p.isEmpty()) g.hunt(p.get(i % p.size()), edge.add(0, 2, 0), new Vec3(0, .6, 0), .32, 5, .1, 60, 0, null); });
            }
        }
    };

    /** Who leaves the light is not in the play. */
    private static final BossArt SPOT = new BossArt("holofote", 0, 30, 9, 400, 3, 2) {
        @Override void begin(MasterGoal g) { g.pose("=skill6@7", 0, 14, 40); g.sound(CombatSounds.STAGE_BELL.get(), 2.6f, 1); g.call(4, 60); }
        @Override boolean run(MasterGoal g, int t) {
            int ticks = 130 + 30 * g.boss.form();
            if (t == 2) {
                Vec3 d = g.enemy.position().subtract(g.boss.trial.middle());
                g.spotlight(Math.atan2(d.z, d.x), .024 * g.side * (1 + .25 * g.boss.form()), Math.clamp(d.horizontalDistance(), 5, 10), 2.9 - .3 * g.boss.form(), 24, ticks, 4);
            }
            if (t > 34 && t < ticks && t % 22 == 0) { Vec3 f = g.mob.position().add(0, 1, 0); g.pose("=bow@10", 0, 8, 16); g.glint(8, false); g.later(8, () -> { g.shot(f, g.towards(ahead(g, g.enemy, 6)).scale(.95), .34, 6, 34, 0, false); g.sound(CombatSounds.PAPER_BOUNCE.get(), 1.6f, 1); }); }
            return t < ticks + 26;
        }
    }.reaches().stubborn();

    /** The sun on its chain. */
    private static final BossArt SUNFALL = new ArtKit.Volley("sol_de_papelao", 0, 9, 320, 2, 1, 16, 34, "=skill7@16") {
        @Override int many(MasterGoal g) { return 1 + g.boss.phase(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.SUN_CHAIN.get(), 2.6f, .9f); }
        @Override void send(MasterGoal g, int i) { sun(g, ahead(g, g.enemy, i % 2 == 0 ? 3 : 14), 5.6, 34); }
    };

    static void sun(MasterGoal g, Vec3 at, double r, int warn) {
        g.fx(Kind.CIRCLE, at, at, r, 1, warn, true);
        g.prop(at, r, SUN, warn, 10);
        g.later(warn, () -> {
            g.sound(CombatSounds.SUN_FALL.get(), 3, .9f);
            g.fx(Kind.QUAKE, at, at, 1.2, 1, 12, false);
            g.disc(at, r, 11, true, 4);
            g.shock(at, r + 9, .62, 6);
        });
    }

    /** It dies beautifully. Nobody claps. Then it gets up. */
    private static final BossArt FINALE = new BossArt("grande_final", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) { g.pose("=fall_ground@2", 0, 4, 60); g.sound(CombatSounds.CURTAIN.get(), 3, .8f); g.sound(CombatSounds.APPLAUSE.get(), 2, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 44) { g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 6.5, 1, 18, true); g.call(5, 36); g.sound(CombatSounds.LIE_MARK.get(), 4, .8f); }
            if (t == 62) { g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 6.5, 1, 18, true); g.disc(g.mob.position(), 6.5, 15, true, 4); g.pose("=skill7@16", 0, 6, 60); g.sound(CombatSounds.TRUTH.get(), 4, 1); g.mob.teleportTo(mid.x, mid.y, mid.z); }
            for (int w = 0; w < 3; w++) {
                int at = 84 + w * 62;
                if (t == at) {
                    List<Vec3> lights = new ArrayList<>();
                    for (ServerPlayer p : g.boss.prey()) lights.add(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(7 + g.roll(4)))));
                    if (w == 0) lights.add(anywhere(g, 13));
                    g.call(4, 40);
                    g.reap(lights, 2.5 - .25 * w, 42 - 3 * w, 15);
                    g.pose("=skill7@46", 0, 42 - 3 * w, 56);
                    g.sound(CombatSounds.STAGE_BELL.get(), 3, 1 + .1f * w);
                }
                if (t == at + 42 - 3 * w) g.sound(CombatSounds.STAGE_LAUNCH.get(), 4, .8f);
            }
            if (t == 276) { g.sound(CombatSounds.SUN_CHAIN.get(), 4, .8f); sun(g, mid, 10, 44); for (int i = 0; i < 6; i++) { int n = i; g.later(10 + i * 5, () -> sun(g, mid.add(dir(n * 1.05).scale(13)), 3.2, 44)); } g.pose("=skill7@72", 0, 44, 70); }
            return t < 372;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        Vec3 c = ahead(g, g.enemy, 9), side = dir(g.roll(63) / 10.);
        g.fx(Kind.LANE, c.subtract(side.scale(4)), c.add(side.scale(4)), 1, 1.5, 26, true);
        g.prop(c, 4, WALL, 26, 10);
        g.later(26, () -> { g.sound(CombatSounds.BOARD_FALL.get(), 1.6f, .8f); g.lane(c.subtract(side.scale(4)), c.add(side.scale(4)), 1.5, 6, true); });
        g.bolt(floor(g, c.add(dir(g.roll(63) / 10.).scale(5))), 30, 2, 5);
    }

    static final Moves MOVES = new Moves(List.of(FEINT, LIES, KICKS, DOMINO, DOUBLES, CAST, SPOT, SUNFALL), FINALE, TeatroArts::sky);
}
