package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Boxe. Short arms, a bell, and a man who has been counted out more often than anyone and never to ten. */
final class BoxeArts {
    private BoxeArts() {}
    static final int PILLAR = 0;
    static final int CRACK = 0, BIRD = 1, PALM = 2;
    static final int SLASH = 0, ORB = 1;

    private static final class Combination extends ArtKit.Row {
        Combination(String id, int forms, Blow... blows) { super(id, 7, 13, 150, forms, 1, CombatSounds.GLOVE_SWING, CombatSounds.GLOVE_BOOM, blows); }
        @Override void struck(MasterGoal g, Blow b, int i) {
            if (b.damage() <= 7) return;
            g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .5, 1, 6, false);
            if (g.boss.form() == 1) g.crescent(g.mob.position().add(g.flat()).add(0, .1, 0), g.flat(), 1.05, 2.4, 6, 18);
        }
    }
    /** One, two. The third one waits until you have put your hands down. */
    private static final BossArt ONE_TWO = new Combination("um_dois", 1, new Blow(11, "=hit1@3", 0, 2.9, 100, 4, 13), new Blow(17, "=hit2@3", 0, 2.9, 100, 4, 13), new Blow(41, "=hit3@5", 0, 3.3, 140, 9, 48));
    /** The ropes swing left, the ropes swing right, and each swing ends in your ribs. */
    private static final BossArt PENDULUM = new Combination("pendulo", 2, new Blow(11, "=hit1@3", 0, 3.3, 110, 4, 10), new Blow(16, "=hit2@3", 0, 3.3, 110, 4, 10), new Blow(21, "=hit1@3", 0, 3.3, 110, 4, 10),
            new Blow(36, "=hit3@5", 0, 3.8, 150, 8, 20), new Blow(48, "=hit3@5", 0, 3.8, 150, 8, 20), new Blow(54, "=hit2@3", 0, 3.3, 110, 4, 10), new Blow(59, "=hit1@3", 0, 3.3, 110, 4, 10), new Blow(86, "=hit3@5", 0, 4.4, 160, 12, 60));

    /** Seven fists in the time of one, and each throws a blade of fire. */
    private static final BossArt BARRAGE = new ArtKit.Volley("barragem", 2, 11, 190, 3, 1, 14, 4, "=skill2_awake@5") {
        @Override int many(MasterGoal g) { return 7 + 4 * g.boss.form() + 2 * g.boss.phase(); }
        @Override void start(MasterGoal g) { g.glint(14, false); g.sound(CombatSounds.GLOVE_TAP.get(), 2, 1); }
        @Override void send(MasterGoal g, int i) {
            boolean last = i == many(g) - 1;
            Vec3 from = ArtKit.hand(g, i % 2 == 0 ? 1 : -1), way = ArtKit.aim(g, from, ahead(g, g.enemy, 3), 1.05);
            g.sound((last ? CombatSounds.GLOVE_BOOM : CombatSounds.FIRE_BOLT).get(), 1.3f, .9f + .03f * i);
            if (i == 7 || i == 11) { g.pose("=skill2_awake@5", 0, 4, 40); }
            if (last) { g.crescent(g.mob.position().add(g.flat()).add(0, .1, 0), way.multiply(1, 0, 1), 1.1, 2.8, 8, 20); return; }
            g.shot(from, way.yRot((i % 3 - 1) * .13f), .3, 3.5, 24, SLASH, false);
            if (g.boss.form() == 1 && i % 3 == 0) for (int s = -1; s <= 1; s += 2) g.shot(from, way.yRot(.45f * s), .3, 3.5, 24, SLASH, false);
        }
    };

    /** In under the guard, and everything goes up. What went up comes down in columns that follow. */
    private static final BossArt RISING = new BossArt("shoryuken", 0, 12, 11, 190, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=enter_mode_full@3", 0, 4, 9); g.beat = 0; g.sound(CombatSounds.DASH_LOW.get(), 1.6f, .9f); }
        @Override boolean run(MasterGoal g, int t) {
            int ups = g.boss.form() == 1 ? 1 + g.boss.phase() : 1, each = 44, k = (t - 1) % each, i = (t - 1) / each;
            if (i >= ups) return k < 8;
            if (k < 10 && g.gap() > 1.6) g.glide(g.towards(g.enemy.position()), .55);
            if (k == 8) { g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 3, 1, 12, true); g.pose(g.boss.form() == 1 ? "=skill1_awake@5" : "=skill1@5", 0, 12, 34); }
            if (k == 20) {
                g.sound(CombatSounds.RISE_FIRE.get(), 2, .9f);
                g.disc(g.mob.position(), 3, 9, true, 5);
                g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 3, 1, 16, true);
                g.mob.setDeltaMovement(0, .95, 0);
                // The fire looks for somebody to lift.
                int n = 2 + g.boss.phase() + 2 * g.boss.form();
                for (int c = 0; c < n; c++) { int q = c; g.later(4 + c * 6, () -> ArtKit.spot(g, ahead(g, g.enemy, q % 2 * 9), 1.9, 17, 7, PILLAR, 14, CombatSounds.RISE_FIRE)); }
            }
            if (k > 20) g.mob.fallDistance = 0;
            return true;
        }
    }.breaks().stubborn();

    /** Left, right, left: three straight lines that are not where he is. */
    private static final BossArt WEAVE = new ArtKit.Dash("investida", 11, 180, 3, 1, 15, 6, 1.3, 8) {
        @Override int passes(MasterGoal g) { return 2 + g.boss.phase() + g.boss.form(); }
        @Override void ready(MasterGoal g, int i) { g.pose(i % 2 == 0 ? "=leap@2" : "=hit3@5", 0, warn, warn + move + 4); g.sound(CombatSounds.DASH_LOW.get(), 1.4f, .8f + .1f * i); }
        @Override void go(MasterGoal g, int i) { g.sound(CombatSounds.DASH_FIRE.get(), 1.8f, .9f); }
        @Override void done(MasterGoal g, int i) { if (g.boss.form() == 1) for (int k = 1; k < 4; k++) g.field(g.from.lerp(g.mark, k / 4.), 1.6, 2, 44, 10, 3, 0); }
    };

    /** He hits what is between you and him. It holds for a moment. Then it does not. */
    private static final BossArt AIR = new BossArt("soco_no_ar", 2, 30, 10, 260, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill6@14", 0, 16, 40); g.glint(16, true); g.beat = 0; }
        @Override boolean run(MasterGoal g, int t) {
            int times = g.boss.form() == 1 ? 1 + g.boss.phase() : 1, each = 46, k = (t - 1) % each, i = (t - 1) / each;
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (i >= times) { g.locked = false; return k < 10; }
            if (k == 0) { g.locked = false; if (i > 0) { g.pose("=skill6@14", 0, 16, 40); g.glint(16, true); } }
            if (k == 15) {
                g.heading = g.towards(ahead(g, g.enemy, 3));
                g.locked = true;
                g.sound(CombatSounds.AIR_BREAK.get(), 2.4f, .8f);
                g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .8, 1, 8, false);
                int wide = g.boss.form() == 1 ? 2 : 1;
                // The cracks show where it will give way.
                for (int s = -wide; s <= wide; s++) {
                    Vec3 way = g.heading.yRot(s * .42f);
                    g.beam(g.mob.position().add(way), floor(g, g.mob.position().add(way.scale(19))), 1.2, 9, 17 + Math.abs(s) * 2, CRACK);
                }
                g.later(17, () -> { g.sound(CombatSounds.HADOU_BOOM.get(), 2.4f, 1); g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), 1.2, 1, 12, false); });
            }
            return true;
        }
    }.reaches().stubborn();

    /** A small sun that is in no hurry. It can be sent home. */
    private static final BossArt SUN = new ArtKit.Volley("hadouken", 4, 10, 240, 3, 1, 15, 22, "=skill5@15") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return g.boss.phase() + 2 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.HADOU_CHARGE.get(), 2, 1); g.glint(15, false); }
        @Override void send(MasterGoal g, int i) {
            var prey = g.boss.prey();
            if (prey.isEmpty()) return;
            ServerPlayer aim = prey.get(i % prey.size());
            Vec3 from = g.mob.position().add(g.flat().scale(1.4)).add(0, 1.3, 0);
            g.sound(CombatSounds.HADOU.get(), 2.2f, .9f + .06f * i);
            g.worth = 30;
            g.hunt(aim, from, ArtKit.aim(g, from, aim.position(), .5), .75, 9, .028, 52, ORB, at -> {
                Vec3 o = floor(g, at);
                g.fx(Kind.CRASH, o, o, 3, 1, 16, true);
                g.disc(o, 3, 7, true, 4);
                g.level.playSound(null, o.x, o.y, o.z, CombatSounds.HADOU_BOOM.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2, 1);
            });
            if (i < many(g) - 1) g.glint(22, false);
        }
    };

    /** The bell. The ring gets hot in squares of time: where it burnt last is where you stand next. */
    private static final BossArt ROUND = new ArtKit.Volley("assalto", 0, 10, 320, 3, 2, 12, 21, "=skill3_awake@11") {
        @Override int many(MasterGoal g) { return 3 + 2 * g.boss.form(); }
        @Override void start(MasterGoal g) { for (int i = 0; i < 3; i++) g.later(i * 3, () -> g.sound(SoundEvents.BELL_BLOCK, 3, 1.1f)); g.mark = g.boss.trial.middle(); }
        @Override void send(MasterGoal g, int i) {
            int warn = 24 - 3 * g.boss.form();
            ArtKit.rings(g, g.mark, 3.6, 5, i & 1, warn, 8);
            g.later(warn, () -> { g.sound(CombatSounds.HEAT_RISE.get(), 2, .8f + .1f * (i % 3)); g.fx(Kind.QUAKE, g.mark, g.mark, .5, 1, 6, false); });
            // He uses the time as well.
            for (int s = -1; s <= 1; s++) { Vec3 from = ArtKit.hand(g, 1); g.shot(from, ArtKit.aim(g, from, g.enemy.position(), .9).yRot(.3f * s), .3, 4, 26, SLASH, false); }
            g.pose(i % 2 == 0 ? "=hit1@3" : "=hit2@3", 0, 8, 18);
        }
    };

    private static void bird(MasterGoal g, Vec3 from, Vec3 to, int warn) {
        g.fx(Kind.BEAM, from.add(0, 1.4, 0), to, 5.2, BIRD, 44, true);
        g.fx(Kind.CIRCLE, to, to, 5.2, 1, warn, true);
        g.later(warn, () -> {
            g.sound(CombatSounds.PHOENIX_FLY.get(), 3, .8f);
            g.fx(Kind.CRASH, to, to, 5.2, 1, 20, true);
            g.fx(Kind.QUAKE, to, to, 1.3, 1, 14, false);
            g.disc(to, 5.2, 12, true, 4);
            g.field(to, 3, 2, 50, 10, 3, 0);
        });
    }

    /** It leaves his fist, it turns in the sky, and it remembers your face. */
    private static final BossArt PHOENIX = new BossArt("voo_da_fenix", 0, 30, 11, 340, 2, 2) {
        @Override void begin(MasterGoal g) { g.pose("=skill7@30", 0, 22, 46); g.sound(CombatSounds.PHOENIX_KINDLE.get(), 3, .9f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int birds = 3, each = 34, k = (t - 22) % each, i = (t - 22) / each;
            if (t < 22) return true;
            if (i >= birds) return k < 14;
            if (k == 0) {
                g.sound(CombatSounds.PHOENIX_CRY.get(), 3, .8f + .1f * i);
                bird(g, g.mob.position().add(g.flat()), ahead(g, g.enemy, 9), 26);
                if (i < birds - 1) g.later(8, () -> g.pose("=skill7@30", 0, 26, 42));
            }
            return true;
        }
    }.reaches().stubborn();

    /** He is on one knee and somebody counts. At every number the ring tries something else, and at ten he stands. */
    private static final BossArt COUNT = new BossArt("a_contagem", 0, 99, 0, 0, 2, 3) {
        private static final int STEP = 27;
        @Override void begin(MasterGoal g) {
            g.mob.setPos(g.boss.trial.middle());
            g.pose("=skill7@21", 0, 21, 320);
            g.sound(SoundEvents.BELL_BLOCK, 4, .7f);
        }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(Vec3.ZERO);
            if (t % 60 == 0 && t < 10 * STEP) g.pose("=skill7@21", 0, 2, 90);
            int n = (t - 18) / STEP;
            if (t >= 18 && (t - 18) % STEP == 0 && n < 10) {
                g.call(20 + n, 20);
                g.sound(SoundEvents.BELL_BLOCK, 4, .8f + .04f * n);
                g.fx(Kind.QUAKE, mid, mid, .4 + .08 * n, 1, 6, false);
                switch (n) {
                    case 0, 6 -> { for (ServerPlayer p : g.boss.prey()) for (int i = 0; i < 4 + n; i++) ArtKit.spot(g, i == 0 ? ahead(g, p, 8) : floor(g, p.position().add(dir(i * 1.3 + n).scale(3.4 + i % 3 * 2))), 1.9, 22 + i % 3 * 2, 8, PILLAR, 16, CombatSounds.RISE_FIRE); }
                    case 1, 3 -> ArtKit.rings(g, mid, 3.6, 5, n == 1 ? 0 : 1, 22, 8);
                    case 2 -> g.shock(mid, 18, .7, 8);
                    case 4 -> { double a = Math.atan2(g.enemy.getZ() - mid.z, g.enemy.getX() - mid.x); for (int i = 0; i < 6; i++) { Vec3 way = dir(a + i * Math.TAU / 6); g.beam(mid, mid.add(way.scale(17)), 1.3, 9, 22, CRACK); } }
                    case 5 -> { g.shock(mid, 18, .7, 8); g.later(13, () -> g.shock(mid, 18, .7, 8)); }
                    case 7 -> { ArtKit.rings(g, mid, 3.6, 5, 0, 18, 8); g.later(14, () -> ArtKit.rings(g, mid, 3.6, 5, 1, 18, 8)); }
                    case 8 -> { bird(g, mid, ahead(g, g.enemy, 10), 26); }
                    default -> {
                        List<Vec3> safe = new ArrayList<>();
                        for (ServerPlayer p : g.boss.prey()) {
                            Vec3 d = p.position().subtract(mid).multiply(1, 0, 1);
                            safe.add(mid.add(dir((d.lengthSqr() < 1 ? 0 : Math.atan2(d.z, d.x)) + (g.roll(2) * 2 - 1) * 1.3).scale(10 + g.roll(3))));
                        }
                        g.pose("=skill7@51", 0, 46, 70);
                        g.sound(CombatSounds.PHOENIX_CRY.get(), 5, .6f);
                        g.reap(safe, 2.4, 46, 17);
                        g.later(46, () -> { g.sound(CombatSounds.REBIRTH.get(), 5, .8f); g.fx(Kind.BEAM, mid, mid.add(0, 0, 1), 12, PALM, 40, true); });
                    }
                }
            }
            int up = 18 + 9 * STEP + 66;
            // And then one honest punch.
            if (t == up) { g.pose("=hit3@5", 0, 30, 54); g.glint(30, false); g.worth = 90; g.sound(CombatSounds.EMBER_FULL.get(), 3, 1); }
            if (t > up + 6 && t < up + 29 && g.gap() > 1.5) g.mob.setDeltaMovement(g.towards(g.enemy.position()).scale(.72));
            if (t == up + 28) g.locked = true;
            if (t == up + 30) {
                g.sound(CombatSounds.GLOVE_BOOM.get(), 4, .7f);
                g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 5, 1, 9, false);
                g.cut(4.4, 130, 15, false);
                g.crescent(g.mob.position().add(g.flat()).add(0, .1, 0), g.flat(), 1.2, 3.4, 8, 22);
            }
            return t < up + 56;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        for (ServerPlayer p : g.boss.prey()) {
            g.bolt(ahead(g, p, 9), 24, 1.9, 6);
            for (int i = 0; i < 2; i++) g.bolt(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(4 + g.roll(7)))), 26 + 5 * i, 1.9, 6);
        }
    }

    static final Moves MOVES = new Moves(List.of(FEINT, new Duel(FALL), ONE_TWO, PENDULUM, BARRAGE, RISING, WEAVE, AIR, SUN, ROUND, PHOENIX), COUNT, BoxeArts::sky);
}
