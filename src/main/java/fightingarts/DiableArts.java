package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Diable Jambe. Hands in the pockets, and the whole arena becomes a pan. */
final class DiableArts {
    private DiableArts() {}

    /** Neck, ribs, and the two feet that take their time. */
    private static final BossArt MENU = new ArtKit.Row("menu", 7, 12, 180, 1, 1, CombatSounds.FLAME_KICK, CombatSounds.FLAME_SLASH,
            new Blow(12, "=hit1@3", 0, 3, 120, 4, 14), new Blow(20, "=hit2@3", 0, 3, 120, 4, 14), new Blow(42, "=hit3@5", 0, 3.8, 200, 9, 48));
    private static final BossArt MENU_FULL = new ArtKit.Row("menu_completo", 8, 12, 170, 2, 1, CombatSounds.FLAME_KICK, CombatSounds.FLAME_SLASH,
            new Blow(11, "=hit1@3", 0, 3.4, 130, 4, 12), new Blow(18, "=hit2@3", 0, 3.4, 130, 4, 12), new Blow(25, "=hit1@3", 0, 3.4, 130, 4, 12),
            new Blow(44, "=hit3@5", 0, 4.4, 220, 8, 26), new Blow(52, "=hit2@3", 0, 3.4, 130, 5, 12), new Blow(76, "=hit3@5", 0, 5, 240, 12, 58)) {
        @Override void struck(MasterGoal g, Blow b, int i) { if (b.damage() > 7) g.crescent(g.mob.position().add(g.flat()).add(0, .1, 0), g.flat(), 1, 2.6, 6, 20); }
    };

    /** The leg cuts the air, and the air goes on burning. */
    private static final BossArt FLAMBAGE = new ArtKit.Volley("flambagem", 4, 10, 170, 3, 1, 14, 12, "=hit3@5") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 2 + g.boss.phase() + 2 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.glint(14, false); }
        @Override void send(MasterGoal g, int i) {
            Vec3 way = g.towards(ahead(g, g.enemy, 5)), from = g.mob.position().add(way).add(0, .1, 0);
            g.sound(CombatSounds.FLAME_SLASH.get(), 1.5f, .9f + .05f * i);
            g.crescent(from, way, 1.05, 2.4, 6, 24);
            if (g.boss.form() == 1 && i % 2 == 1) for (int s = -1; s <= 1; s += 2) g.crescent(from, way.yRot(.5f * s), .95, 2, 5, 24);
            if (i < many(g) - 1) g.glint(12, false);
        }
    };

    /** Rings of the stove. */
    private static final BossArt GRILL = new ArtKit.Volley("grelha", 0, 10, 300, 3, 1, 10, 20, "=skill2@12") {
        @Override int many(MasterGoal g) { return 3 + 2 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.SPIN_UP.get(), 2, .7f); }
        @Override void send(MasterGoal g, int i) {
            Vec3 mid = g.boss.form() == 1 ? g.boss.trial.middle() : g.mob.position();
            if (i == 0) g.mark = mid;
            int warn = 24 - 3 * g.boss.form();
            ArtKit.rings(g, g.mark, 3.6, g.boss.form() == 1 ? 5 : 4, i & 1, warn, 8);
            g.later(warn, () -> { g.sound(CombatSounds.STOMP_FIRE.get(), 2, .8f + .1f * (i % 3)); g.fx(Kind.QUAKE, g.mark, g.mark, .5, 1, 6, false); });
            if (i % 2 == 1) g.pose("=skill2@12", 0, 18, 30);
        }
    };

    /** Somersaults, a heel, and the coals it leaves. */
    private static final BossArt CONCASSE = new ArtKit.Hops("concasse_duplo", 11, 190, 3, 1, 22, 6, 3.2, 9) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase() + g.boss.form(); }
        @Override void leap(MasterGoal g, int i) { g.pose("=skill2@12", 0, 19, 24); g.sound(CombatSounds.SKY_STEP.get(), 1.6f, .8f); }
        @Override void over(MasterGoal g, int i) { g.pose("=skill2_land@2", 0, 2, 12); }
        @Override void land(MasterGoal g, int i) {
            g.sound(CombatSounds.STOMP_FIRE.get(), 1.8f, .9f);
            g.field(g.mark, 2.6, 4, 60, 10, 3, 0);
            if (g.boss.form() == 1 && i == hops(g) - 1) g.shock(g.mark, 15, .62, 7);
        }
    };

    /** A wheel of fire. */
    private static final BossArt WHEEL = new ArtKit.Dash("pedalada", 11, 200, 3, 1, 19, 9, 1.4, 8) {
        @Override int passes(MasterGoal g) { return 1 + g.boss.phase() + g.boss.form(); }
        @Override void ready(MasterGoal g, int i) { g.pose("=skill6@6", 0, warn, warn + move + 4); g.sound(CombatSounds.FIRE_WHEEL.get(), 1.6f, .8f + .08f * i); }
        @Override void go(MasterGoal g, int i) { g.sound(CombatSounds.FLAME_SLASH.get(), 1.8f, .8f); }
        @Override void done(MasterGoal g, int i) {
            g.sound(CombatSounds.GRILL.get(), 1.6f, 1);
            if (g.boss.form() == 1) for (int k = 1; k < 4; k++) g.field(g.from.lerp(g.mark, k / 4.), 1.7, 2, 50, 10, 3, 0);
        }
    };

    /** Upside down. The fire pulls, and its blades go round. */
    private static final BossArt PARTY = new BossArt("mesa_girante", 0, 14, 9, 420, 3, 2) {
        @Override void begin(MasterGoal g) { g.pose("=skill5@14", 0, 24, 122); g.sound(CombatSounds.WHIRL.get(), 2.2f, .8f); g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 3.2, 1, 24, true); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int arms = g.boss.form() == 1 ? 3 : 2;
            if (t == 24) {
                double a = Math.atan2(g.enemy.getZ() - g.mob.getZ(), g.enemy.getX() - g.mob.getX()) + .9;
                for (int i = 0; i < arms; i++) g.arm(g.mob.position(), a + i * Math.TAU / arms, .062, 15, .45, 7, 84, false);
                g.fx(Kind.FIELD, g.mob.position(), g.mob.position(), 3.2, 1, 84, true);
            }
            if (t == 66) g.pose("=skill5@14", 0, 2, 46);
            if (t > 24 && t < 108) {
                if (t % 14 == 0) { g.disc(g.mob.position(), 3, 5, true, 3); g.sound(CombatSounds.WHIRL.get(), 1.4f, 1); }
                for (ServerPlayer p : g.boss.prey()) {
                    Vec3 to = g.mob.position().subtract(p.position()).multiply(1, 0, 1);
                    if (to.length() < 3 || to.length() > 15) continue;
                    p.push(to.normalize().x * .03, 0, to.normalize().z * .03);
                    p.hurtMarked = true;
                }
            }
            if (t == 110) { g.sound(CombatSounds.PARTY_END.get(), 2, 1); g.shock(g.mob.position(), 13, .6, 6); }
            return t < 126;
        }
    }.stubborn();

    /** The blue one: four times through you, and then one honest kick. */
    private static final BossArt IFRIT = new ArtKit.Dash("ifrit", 12, 330, 2, 1, 15, 2, 1.5, 9) {
        @Override int passes(MasterGoal g) { return 3 + g.boss.phase(); }
        @Override double over(MasterGoal g) { return 9; }
        @Override void begin(MasterGoal g) { g.sound(CombatSounds.IFRIT_IGNITE.get(), 2.4f, .9f); }
        @Override void ready(MasterGoal g, int i) { g.pose(i % 2 == 0 ? "=skill7@4" : "=skill1@3", 0, warn, warn + 5); }
        @Override void go(MasterGoal g, int i) { g.sound(CombatSounds.IFRIT_PASS.get(), 2, .85f + .08f * i); }
        @Override void done(MasterGoal g, int i) { if (g.boss.phase() > 1) g.later(3, () -> g.fx(Kind.CROSSING, g.from.add(0, .4, 0), g.mark, 1, .6, 10, false)); }
        @Override boolean run(MasterGoal g, int t) {
            int all = passes(g) * (warn + move + 4);
            if (t <= all) return super.run(g, t);
            int k = t - all;
            if (k == 1) { g.locked = false; g.pose("=skill7_hit@6", 0, 26, 46); g.glint(26, false); g.worth = 70; g.sound(CombatSounds.HELL_ON.get(), 2, 1); }
            if (k > 8 && k < 25 && g.gap() > 1.5) g.glide(g.towards(g.enemy.position()), .62);
            if (k == 24) g.locked = true;
            if (k == 26) {
                g.sound(CombatSounds.IFRIT_BURST.get(), 2.4f, 1);
                g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 5, 1, 9, false);
                g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), 1, 1, 12, false);
                g.cut(4.6, 140, 13, false);
                g.crescent(g.mob.position().add(g.flat()), g.flat(), 1.2, 3.2, 8, 24);
            }
            return k < 48;
        }
    };

    /** So high that only the shadow is left. */
    private static final BossArt METEOR = new BossArt("boeuf_burst", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) { g.pose("=skill7@20", 0, 20, 40); g.sound(CombatSounds.HELL_ON.get(), 4, .7f); g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 10, 1, 20, false); }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            if (t < 20) return true;
            int k = (t - 20) % 78, i = (t - 20) / 78;
            if (i < 3) {
                int warn = 54 - i * 5;
                if (k == 0) {
                    g.mob.setNoGravity(true);
                    g.pose("=leap@4", 0, 4, warn);
                    g.sound(CombatSounds.SKY_STEP.get(), 3, .6f);
                    g.mark = floor(g, g.enemy.position());
                    g.fx(Kind.CIRCLE, g.mark, g.mark, 8 + i * 1.5, 1, warn, true);
                }
                if (k < 14) g.mob.setDeltaMovement(0, 1.7, 0);
                else if (k < warn - 6) { g.mob.setDeltaMovement(Vec3.ZERO); g.mob.setPos(g.mark.x, g.mark.y + 24, g.mark.z); }
                // While the sky holds its breath it rains coals.
                if (k > 8 && k < warn - 10 && k % 5 == 0) for (ServerPlayer p : g.boss.prey()) {
                    Vec3 at = k % 10 == 0 ? ahead(g, p, 12) : anywhere(g, 15);
                    g.bolt(at, 20, 1.8, 5);
                }
                if (k == warn - 6) g.pose("=dive", 0, 6, 8);
                if (k >= warn - 6 && k < warn) { double y = g.mark.y + 24 * (1 - (k - warn + 7) / 6.); g.mob.setPos(g.mark.x, Math.max(g.mark.y, y), g.mark.z); g.mob.fallDistance = 0; }
                if (k == warn) {
                    double r = 8 + i * 1.5;
                    g.mob.setNoGravity(false);
                    g.pose("=dive_land@2", 0, 1, 20);
                    g.fx(Kind.CRASH, g.mark, g.mark, r, 1, 20, true);
                    g.fx(Kind.QUAKE, g.mark, g.mark, 1.6, 1, 18, false);
                    g.sound(CombatSounds.IFRIT_BURST.get(), 4, .6f);
                    ArtKit.boom(g, .5f);
                    g.disc(g.mark, r, 16, true, 5);
                    if (i == 2) ArtKit.rings(g, mid, 3.6, 5, 0, 20, 8);
                }
                return true;
            }
            return (t - 254) < 14;
        }
    }.stubborn();

    /** Coals fall out of the heat. */
    private static void sky(MasterGoal g) {
        for (ServerPlayer p : g.boss.prey()) {
            g.bolt(ahead(g, p, 9), 24, 1.9, 6);
            for (int i = 0; i < 2; i++) g.bolt(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(4 + g.roll(7)))), 26 + 5 * i, 1.9, 6);
        }
    }

    static final Moves MOVES = new Moves(List.of(FEINT, THOUSAND, MENU, MENU_FULL, FLAMBAGE, GRILL, CONCASSE, WHEEL, PARTY, IFRIT), METEOR, DiableArts::sky);
}
