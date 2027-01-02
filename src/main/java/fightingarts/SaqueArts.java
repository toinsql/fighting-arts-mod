package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** The cut happens first. The click is when it counts. */
final class SaqueArts {
    private SaqueArts() {}
    static final int RIFT = 0, WORLD = 1, MAW = 0;

    private static void click(MasterGoal g, float pitch) { g.sound(CombatSounds.SHEATH_SNAP.get(), 2.6f, pitch); }

    private static final BossArt CROSS = new ArtKit.Row("cruz", 7, 12, 140, 3, 1, CombatSounds.SWING_BLADE, CombatSounds.RIFT,
            new Blow(9, "=hit1@2", 0, 3.3, 130, 5, 14), new Blow(15, "=hit2@2", 0, 3.3, 130, 5, 14), new Blow(40, "=hit3@4", 0, 3.9, 160, 10, 50)) {
        @Override void struck(MasterGoal g, Blow b, int i) {
            if (i == 2 && g.boss.form() == 1) { Vec3 f = g.flat(); for (int s = -1; s <= 1; s += 2) g.beam(g.mob.position(), floor(g, g.mob.position().add(f.yRot(.35f * s).scale(16))), .8, 7, 14, RIFT); g.later(14, () -> click(g, 1)); }
        }
    };

    /** Steps through the prey. Each step leaves a rift, and they all open on one click. */
    private static final BossArt STEPS = new BossArt("passos", 3, 30, 13, 170, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill1@4", 0, 13, 18); g.sound(CombatSounds.COIL.get(), 1.8f, 1); }
        @Override boolean run(MasterGoal g, int t) {
            int many = 2 + g.boss.phase() + 2 * g.boss.form(), each = 9, end = 13 + many * each + 8;
            if (t >= 5 && (t - 5) % each == 0 && (t - 5) / each < many) {
                int i = (t - 5) / each;
                Vec3 way = g.towards(ahead(g, g.enemy, i % 2 == 0 ? 7 : 1));
                g.from = g.mob.position();
                g.mark = floor(g, g.from.add(way.scale(Math.min(22, g.mob.distanceTo(g.enemy) + 6))));
                Vec3 a = g.from, b = g.mark;
                // The line is red from now until the click.
                g.fx(Kind.LANE, a, b, 1, 1.05, end - t, true);
                g.later(end - t, () -> { g.fx(Kind.BEAM, a, b, 1.05, RIFT, 16, true); g.lane(a, b, 1.05, 8, true); });
            }
            if (t >= 13 && (t - 13) % each == 0 && (t - 13) / each < many) {
                g.fx(Kind.CROSSING, g.mob.position(), g.mark, 1, .6, 9, false);
                g.sound(CombatSounds.BLINK_OUT.get(), 1.6f, .9f + .05f * (t % 7));
                g.mob.teleportTo(g.mark.x, g.mark.y, g.mark.z);
                if ((t - 13) / each < many - 1) g.pose("=skill1@4", 0, each, each + 4); else g.pose("=skill5@23", 0, 8, 22);
            }
            if (t == end) { click(g, .9f); g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), .7, 1, 8, false); }
            return t < end + 14;
        }
    }.reaches().stubborn();

    /** Not there any more. Behind you. Gold, and fast. */
    private static final BossArt BEHIND = new BossArt("atras", 0, 24, 12, 160, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=leap@4", 0, 5, 10); g.sound(CombatSounds.VOYAGE.get(), 1.6f, 1); }
        @Override boolean run(MasterGoal g, int t) {
            int many = 1 + g.boss.phase() + g.boss.form(), each = 26, k = (t - 8) % each, i = (t - 8) / each;
            if (t < 8) return true;
            if (i >= many) { g.mob.setInvisible(false); return k < 10; }
            if (k == 0) { g.mob.setInvisible(true); g.sound(CombatSounds.BLINK_OUT.get(), 1.6f, 1); }
            if (k == 8) {
                Vec3 look = g.enemy.getLookAngle().multiply(1, 0, 1).normalize();
                Vec3 at = floor(g, g.enemy.position().add(look.yRot(i % 3 == 2 ? 0 : i % 2 == 0 ? 3.14f : 1.57f * g.side).scale(2.4 + g.extra())));
                g.mob.teleportTo(at.x, at.y, at.z);
                g.mob.setInvisible(false);
                g.pose(i == many - 1 ? "=hit3@4" : "=hit2@2", 0, 12, 20);
                g.glint(12, false);
                g.worth = i == many - 1 ? 44 : 20;
                g.sound(CombatSounds.BLINK_IN.get(), 1.8f, 1.1f);
            }
            if (k == 18) g.locked = true;
            if (k == 20) { g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 3.6, i % 2 == 0 ? 1 : -1, 8, false); click(g, 1.1f); g.cut(3.6, 170, i == many - 1 ? 9 : 6.5, false); }
            if (k == 22) g.locked = false;
            return true;
        }
    }.reaches();

    /** Triangle, square, hexagon, circle: the forms close around the prey. */
    private static final BossArt FORMS = new ArtKit.Volley("formas", 0, 10, 320, 3, 1, 12, 17, "=skill2@8") {
        @Override int many(MasterGoal g) { return 4; }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.GLINT.get(), 2, .7f); g.mark = floor(g, g.enemy.position()); }
        @Override void send(MasterGoal g, int i) {
            int sides = new int[]{3, 4, 6, 8}[i];
            double r = 12 - i * 2.6;
            if (i < 3 || g.boss.form() == 1) for (int k = 0; k < sides; k++) {
                Vec3 a = g.mark.add(dir(k * Math.TAU / sides + i * .5).scale(r)), b = g.mark.add(dir((k + 1) * Math.TAU / sides + i * .5).scale(r));
                g.beam(floor(g, a), floor(g, b), .9, 7, 24, RIFT);
            }
            if (i == 3) g.band(g.mark, 0, 3, 24, 8);
            g.later(24, () -> click(g, .8f + .1f * i));
        }
    };

    /** The mouth in the shadow. */
    private static final BossArt MAWS = new ArtKit.Volley("bocas", 0, 11, 240, 3, 1, 12, 11, "=skill6@6") {
        @Override int many(MasterGoal g) { return 2 + 2 * g.boss.phase() + 2 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.MAW_OPEN.get(), 2, .7f); }
        @Override void send(MasterGoal g, int i) {
            Vec3 at = ahead(g, g.enemy, i % 3 == 0 ? 1 : 13);
            double r = i % 4 == 3 ? 3.8 : 2.5;
            g.fx(Kind.CIRCLE, at, at, r, 1, 20, true);
            g.prop(at, r, MAW, 20, 12);
            g.later(20, () -> { g.level.playSound(null, at.x, at.y, at.z, CombatSounds.MAW_BITE.get(), net.minecraft.sounds.SoundSource.HOSTILE, 2, .9f); g.disc(at, r, 8, true, 2.6); });
        }
    };

    private static final BossArt STOMPS = new ArtKit.Hops("pisada_rubra", 11, 190, 3, 1, 19, 7, 3.3, 9) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase() + g.boss.form(); }
        @Override void leap(MasterGoal g, int i) { g.pose("=dive@4", 0, 16, 20); g.sound(CombatSounds.BLINK_OUT.get(), 1.6f, .7f); }
        @Override void over(MasterGoal g, int i) { g.pose("=dive_land@2", 0, 3, 14); }
        @Override void land(MasterGoal g, int i) { g.sound(CombatSounds.CRATER.get(), 2, .8f); if (i == hops(g) - 1) { g.sound(CombatSounds.RED_THUNDER.get(), 2, 1); g.shock(g.mark, 14, .64, 7); } }
    };

    /** The eye closes. Nobody is seen, only heard. */
    private static final BossArt BLIND = new BossArt("so_o_som", 0, 30, 9, 420, 2, 2) {
        private final int[] at = {40, 64, 82, 96, 124};
        @Override void begin(MasterGoal g) { g.pose("=leap@4", 0, 8, 12); g.sound(CombatSounds.HEART.get(), 3, .8f); g.call(3, 120); g.fx(Kind.FIELD, g.boss.trial.middle(), g.boss.trial.middle(), 17, 8, 124, false); }
        @Override boolean run(MasterGoal g, int t) {
            if (t == 10) g.mob.setInvisible(true);
            for (int i = 0; i < at.length; i++) {
                if (t == at[i] - 11) {
                    Vec3 b = floor(g, g.enemy.position().add(dir(g.roll(63) / 10.).scale(3 + g.extra())));
                    g.mob.teleportTo(b.x, b.y, b.z);
                    g.glint(11, false);
                    g.sound(CombatSounds.GLINT.get(), 2.4f, 1 + .1f * i);
                }
                if (t == at[i] - 2) { g.mob.setInvisible(false); g.pose("=hit3@4", 0, 2, 9); }
                if (t == at[i]) { g.worth = i == 4 ? 60 : 16; g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 4, i % 2 == 0 ? 1 : -1, 8, false); click(g, 1); g.cut(4.2, 220, i == 4 ? 12 : 8, false); }
                if (t == at[i] + 6 && i < 4) g.mob.setInvisible(true);
            }
            return t < 142;
        }
    }.reaches().stubborn();

    /** From one side of the world to the other. Three times, and the third time there is only a sound. */
    private static final BossArt WORLD_CUT = new BossArt("corte_do_mundo", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) { g.mob.setPos(g.boss.trial.middle()); g.pose("=aim@20", 0, 20, 70); g.sound(CombatSounds.WORLD_OPEN.get(), 4, .8f); g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 12, 1, 24, false); }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(Vec3.ZERO);
            int[] cuts = {26, 84, 136, 180};
            for (int w = 0; w < cuts.length; w++) {
                int warn = 44 - w * 5;
                if (t == cuts[w]) {
                    g.pose("=aim@20", 0, warn - 6, warn);
                    g.fx(Kind.FIELD, mid, mid, 17, 8, warn + 8, false);
                    g.sound(CombatSounds.HEART.get(), 3, .7f + .1f * w);
                    int lines = w + 1;
                    Vec3 over = ahead(g, g.enemy, 4);
                    for (int i = 0; i < lines; i++) {
                        Vec3 way = dir(g.roll(31) / 10. + i * Math.PI / lines), c = i == 0 ? over : floor(g, over.add(dir(g.roll(63) / 10.).scale(3)));
                        g.beam(c.subtract(way.scale(34)), c.add(way.scale(34)), 2.3, 17, warn, WORLD);
                    }
                }
                if (t == cuts[w] + warn - 3) g.pose("=skill7@2", 0, 3, 24);
                if (t == cuts[w] + warn) { g.sound(CombatSounds.WORLD_CUT.get(), 4, .9f); click(g, .6f); g.fx(Kind.QUAKE, mid, mid, 1.5, 1, 14, false); }
            }
            if (t == 222) { g.call(3, 50); g.mob.setInvisible(true); g.fx(Kind.FIELD, mid, mid, 17, 8, 60, false); g.sound(CombatSounds.HEART.get(), 4, .5f); }
            if (t == 250) { Vec3 b = floor(g, g.enemy.position().add(g.enemy.getLookAngle().multiply(1, 0, 1).normalize().scale(3.4 + g.extra()))); g.mob.teleportTo(b.x, b.y, b.z); }
            if (t == 256) { g.glint(14, false); g.sound(CombatSounds.GLINT.get(), 4, .7f); }
            if (t == 267) { g.mob.setInvisible(false); g.pose("=hit3@4", 0, 3, 40); g.worth = 100; }
            if (t == 270) { g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 7, 1, 10, false); g.sound(CombatSounds.WORLD_CUT.get(), 4, 1.3f); click(g, 1.2f); g.cut(6.5, 300, 18, false); }
            return t < 306;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        Vec3 over = ahead(g, g.enemy, 9), way = dir(g.roll(63) / 10.);
        g.beam(floor(g, over.subtract(way.scale(20))), floor(g, over.add(way.scale(20))), 1, 7, 26, RIFT);
        Vec3 b = floor(g, over.add(dir(g.roll(63) / 10.).scale(4))), v = way.yRot(1.2f);
        g.beam(floor(g, b.subtract(v.scale(20))), floor(g, b.add(v.scale(20))), 1, 7, 30, RIFT);
        g.later(26, () -> click(g, .8f));
    }

    static final Moves MOVES = new Moves(List.of(CROSS, STEPS, BEHIND, FORMS, MAWS, STOMPS, BLIND), WORLD_CUT, SaqueArts::sky);
}
