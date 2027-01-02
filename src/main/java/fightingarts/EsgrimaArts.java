package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** A concert with one listener. Everything comes on the beat, and the rests are the dangerous part. */
final class EsgrimaArts {
    private EsgrimaArts() {}
    static final int STRING = 0, SOUL = 1, NOTE = 1, SCABBARD = 0;

    /** Short, short, long. Always in time. */
    private static final BossArt ALLEGRO = new ArtKit.Row("allegro", 7, 13, 150, 1, 1, CombatSounds.CANE_CLICK, CombatSounds.CANE_DRAW,
            new Blow(12, "=hit1@2", 0, 3.3, 60, 4, 13), new Blow(20, "=hit1@2", 0, 3.3, 60, 4, 13), new Blow(28, "=hit2@3", 0, 3, 150, 5, 15), new Blow(48, "=hit3@4", 0, 3.7, 70, 9, 46));
    private static final BossArt PRESTO = new ArtKit.Row("presto", 8, 13, 140, 2, 1, CombatSounds.CANE_CLICK, CombatSounds.CANE_DRAW,
            new Blow(10, "=hit1@2", 0, 3.5, 60, 4, 10), new Blow(16, "=hit1@2", 0, 3.5, 60, 4, 10), new Blow(22, "=hit1@2", 0, 3.5, 60, 4, 10), new Blow(36, "=hit2@3", 0, 3.4, 170, 6, 16),
            new Blow(42, "=hit1@2", 0, 3.5, 60, 4, 10), new Blow(48, "=hit1@2", 0, 3.5, 60, 4, 10), new Blow(76, "=pierce@10", 0, 5, 60, 12, 60));

    /** Notes fly off the blade, in chords. */
    private static final BossArt CHORDS = new ArtKit.Volley("acordes", 4, 11, 170, 3, 1, 16, 10, "=lullaby@10") {
        @Override int many(MasterGoal g) { return 3 + g.boss.phase() + 2 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.glint(16, false); }
        @Override void send(MasterGoal g, int i) {
            Vec3 to = g.towards(ahead(g, g.enemy, 5)), from = g.mob.position().add(0, 1.1, 0);
            int n = i % 4 == 3 ? 5 : 1 + i % 2;
            for (int k = 0; k < n; k++) g.shot(from, to.yRot((float) Math.toRadians((k - (n - 1) / 2.) * 14)).scale(.7), .34, 5.5, 46, NOTE, n == 5);
            g.sound(CombatSounds.VIOLIN_NOTE.get(), 2, (float) Math.pow(2, (new int[]{0, 3, 7, 12, 10, 7, 3, 0, 2, 5}[i % 10] - 5) / 12.));
        }
    };

    /** Strings are drawn over the stage, low. Jump them on the beat. */
    private static final BossArt STRINGS = new ArtKit.Volley("cordas", 0, 11, 280, 3, 1, 10, 20, "=pierce@10") {
        @Override int many(MasterGoal g) { return 2 + g.boss.phase() + g.boss.form(); }
        @Override void start(MasterGoal g) { g.heading = dir(g.roll(63) / 10.); g.sound(CombatSounds.VIOLIN_NOTE.get(), 2, .6f); }
        @Override void send(MasterGoal g, int i) {
            g.wall(g.heading.yRot(i * (g.boss.form() == 0 ? 1.5708f : 2.2f)), 0, -1, .8, 7, 18);
            g.later(18, () -> g.sound(CombatSounds.VIOLIN_NOTE.get(), 2, .8f + .12f * (i % 4)));
        }
    };

    /** The rest. Whoever moves in it is cut. */
    private static final BossArt REST = new BossArt("pausa", 0, 30, 10, 380, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=hush@10", 0, 26, 74); g.sound(CombatSounds.HUSH_READY.get(), 2.6f, 1); g.stillness(28, 30 + 8 * g.boss.phase(), 9); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int end = 58 + 8 * g.boss.phase();
            if (t == 28) g.sound(CombatSounds.HUSH_OPEN.get(), 2.6f, 1);
            // The bow comes down with the first beat after it.
            if (t == end) { g.pose("=finale@10", 0, 14, 30); g.glint(14, false); g.sound(CombatSounds.HUSH_CUTS.get(), 2, 1); }
            if (t == end + 14) {
                Vec3 to = g.towards(g.enemy.position());
                g.crescent(g.mob.position(), to, 1.1, 3.4, 8, 26);
                if (g.boss.form() == 1) g.later(9, () -> g.crescent(g.mob.position(), g.towards(g.enemy.position()), 1.1, 3.4, 8, 26));
            }
            return t < end + 32;
        }
    }.reaches().stubborn();

    /** One, two, three. One, two, three. */
    private static final BossArt WALTZ = new ArtKit.Dash("valsa", 11, 200, 3, 1, 16, 5, 1.2, 8) {
        @Override int passes(MasterGoal g) { return 3 * (g.boss.form() == 0 ? 1 : g.boss.phase()); }
        @Override void ready(MasterGoal g, int i) { g.pose(i % 3 == 2 ? "=pierce@10" : "=hit1@2", 0, warn, warn + 8); g.sound(CombatSounds.VIOLIN_NOTE.get(), 1.8f, i % 3 == 0 ? .7f : 1.05f); }
        @Override void go(MasterGoal g, int i) { g.sound(CombatSounds.GHOST_DASH.get(), 1.7f, .9f + .1f * (i % 3)); }
        @Override void done(MasterGoal g, int i) { if (i % 3 == 2) g.shock(g.mob.position(), 11, .6, 6); }
    };

    /** The soul behind the conductor copies the arm: over the sand, back again, and down. */
    private static final BossArt SOUL_ARM = new BossArt("alma_gigante", 0, 24, 11, 300, 3, 2) {
        @Override void begin(MasterGoal g) { g.pose("=requiem@13", 0, 26, 110); g.sound(CombatSounds.SOUL_RISE.get(), 2.4f, .8f); ready(g, 26, 0); }
        private void ready(MasterGoal g, int warn, int i) {
            g.heading = g.towards(ahead(g, g.enemy, 3));
            g.mark = g.mob.position();
            if (i == 2) { g.beam(g.mark, floor(g, g.mark.add(g.heading.scale(20))), 2.2, 13, warn, SOUL); return; }
            g.fx(Kind.CIRCLE, g.mark, g.mark, 11, 1, warn, true);
        }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int round = (t - 1) / 92, k = (t - 1) % 92;
            if (round >= (g.boss.form() == 0 ? 1 : g.boss.phase())) return k < 8;
            if (k == 0 && round > 0) { g.pose("=requiem@13", 0, 26, 92); ready(g, 26, 0); }
            if (k == 26 || k == 50) {
                // Waist high for a giant: a jump is enough.
                g.sound(CombatSounds.SOUL_SWING.get(), 2.4f, k == 26 ? .8f : .9f);
                g.fx(Kind.SWEEP, g.mark, g.heading, 11, k == 26 ? 1 : -1, 12, true);
                g.disc(g.mark, 11, 9, true, .7);
                if (k == 26) ready(g, 24, 1); else ready(g, 26, 2);
            }
            if (k == 76) { g.sound(CombatSounds.SOUL_SLAM.get(), 2.6f, .8f); g.fx(Kind.QUAKE, g.mark, g.mark, 1.2, 1, 12, false); }
            return true;
        }
    }.reaches().stubborn();

    /** Scabbards rain and stay, and then they all ring. */
    private static final BossArt ENCORE = new ArtKit.Volley("bainhas", 0, 10, 300, 3, 1, 12, 5, "=throw@6") {
        @Override int many(MasterGoal g) { return 8 + 5 * g.boss.form() + 2 * g.boss.phase(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.SHEATH_THROW.get(), 2, .8f); }
        @Override void send(MasterGoal g, int i) {
            Vec3 at = i % 3 == 0 ? ahead(g, g.enemy, 8) : floor(g, g.enemy.position().add(dir(i * 2.4).scale(3 + i % 5)));
            int left = (many(g) - i) * step + 18;
            g.fx(Kind.CIRCLE, at, at, 1.4, 1, 16, true);
            g.prop(at, 1.4, SCABBARD, 16, left);
            g.later(16, () -> { g.disc(at, 1.4, 6, true, 3); g.level.playSound(null, at.x, at.y, at.z, CombatSounds.SHEATH_STICK.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.4f, .9f + .02f * i); });
            g.later(16 + left - 16, () -> g.fx(Kind.CIRCLE, at, at, 2.6, 1, 16, true));
            g.later(16 + left, () -> { g.disc(at, 2.6, 6, true, 2); g.fx(Kind.CRASH, at, at, 2.6, 1, 14, true); });
            if (i == many(g) - 1) g.later(34, () -> g.sound(CombatSounds.CANE_CLICK.get(), 3, .7f));
        }
    };

    /** The last movement: rests between everything that came before, and a coda of seven blades. */
    private static final BossArt MOVEMENT = new BossArt("ultimo_movimento", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) {
            g.mob.setPos(g.boss.trial.middle());
            g.pose("=lullaby@10", 0, 20, 60);
            g.sound(CombatSounds.VIOLIN_SONG.get(), 4, 1);
            g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 12, 1, 24, false);
        }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(Vec3.ZERO);
            for (int w = 0; w < 3; w++) {
                int at = 26 + w * 80;
                if (t == at || t == at + 14) { g.wall(dir(w * 1.1 + (t == at ? 0 : 1.57)), 0, -1, .95, 8, 14); g.sound(CombatSounds.VIOLIN_NOTE.get(), 3, .7f + .1f * w); }
                if (t == at + 18) { g.pose("=hush@10", 0, 20, 62); g.sound(CombatSounds.HUSH_READY.get(), 3, 1 + .1f * w); g.stillness(26 - 3 * w, 26, 13); }
                if (t == at + 46) g.sound(CombatSounds.HUSH_OPEN.get(), 3, 1);
            }
            // The coda. Gold, from every side, on the beat.
            int[] coda = {286, 298, 310, 319, 328, 337, 360};
            for (int i = 0; i < coda.length; i++) {
                if (t == coda[i] - 14) {
                    g.glint(14, false);
                    Vec3 side = dir(g.roll(63) / 10.);
                    g.mob.setPos(floor(g, g.enemy.position().add(side.scale(3.2 + g.extra()))));
                    g.pose(i == 6 ? "=pierce@10" : "=hit1@2", 0, 14, 20);
                }
                if (t == coda[i]) {
                    g.worth = i == 6 ? 70 : 12;
                    g.sound(i == 6 ? CombatSounds.SOUL_CUT.get() : CombatSounds.VIOLIN_NOTE.get(), 2.4f, (float) Math.pow(2, (new int[]{0, 2, 3, 5, 7, 8, 12}[i] - 6) / 12.));
                    g.fx(Kind.SWEEP, g.mob.position(), g.flat(), i == 6 ? 5 : 3.6, i % 2 == 0 ? 1 : -1, 8, false);
                    g.cut(i == 6 ? 5 : 3.8, 200, i == 6 ? 15 : 7, false);
                }
            }
            if (t == 266) g.call(3, 90);
            return t < 384;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        g.wall(dir(g.roll(63) / 10.), 0, -1, .7, 6, 24);
        for (ServerPlayer p : g.boss.prey()) g.bolt(ahead(g, p, 10), 26, 1.8, 5);
    }

    static final Moves MOVES = new Moves(List.of(FEINT, ALLEGRO, PRESTO, CHORDS, STRINGS, REST, WALTZ, SOUL_ARM, ENCORE), MOVEMENT, EsgrimaArts::sky);
}
