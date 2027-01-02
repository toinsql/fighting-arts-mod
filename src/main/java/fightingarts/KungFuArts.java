package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Three Dragons. In the duel it is an old man with empty hands. At full strength the lake comes along. */
final class KungFuArts {
    private KungFuArts() {}
    static final int DRAGON = 1;

    private static final BossArt GATES = new ArtKit.Row("portoes", 6, 13, 150, 3, 1, CombatSounds.SWING_KICK, CombatSounds.IRON_PALM,
            new Blow(11, "=hit_combo1@3", 0, 2.9, 110, 4, 12), new Blow(18, "=hit_combo2@3", 0, 2.9, 110, 4, 12),
            new Blow(25, "=hit_combopunch@3", 0, 2.9, 90, 4, 12), new Blow(50, "=skill3@4", 0, 3.4, 150, 9, 46)) {
        @Override void struck(MasterGoal g, Blow b, int i) {
            if (i == 3 && g.boss.form() == 1) g.shock(g.mob.position(), 12, .62, 6);
        }
    };

    /** The palm that takes the prey along to the edge. */
    private static final BossArt PALM = new ArtKit.Dash("palma_de_ferro", 10, 190, 3, 1, 20, 6, 1.3, 9) {
        @Override int passes(MasterGoal g) { return g.boss.phase() + g.boss.form(); }
        @Override void ready(MasterGoal g, int i) { g.pose("=hit_combopunch2@3", 0, warn, warn + 10); g.sound(CombatSounds.KATA.get(), 1.4f, .9f); }
        @Override void go(MasterGoal g, int i) { g.sound(CombatSounds.PALM_DRAG.get(), 1.8f, .9f); }
        @Override void done(MasterGoal g, int i) { g.sound(CombatSounds.IRON_PALM.get(), 1.8f, .8f); g.crescent(g.mob.position(), g.heading, .9, 2.4, 6, 20); }
    };

    /** A dragon swims after the prey. A blade in time turns its head away. */
    private static final BossArt SERPENTS = new ArtKit.Volley("dragao_dagua", 4, 11, 220, 3, 1, 18, 13, "=skill1@10") {
        @Override int many(MasterGoal g) { return 1 + g.boss.phase() + g.boss.form(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.DRAGON_WAKE.get(), 1.8f, 1.2f); g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 2, 1, 18, false); }
        @Override void send(MasterGoal g, int i) {
            List<ServerPlayer> prey = g.boss.prey();
            if (prey.isEmpty()) return;
            ServerPlayer aim = prey.get(i % prey.size());
            Vec3 way = g.towards(aim.position()).yRot((i % 2 == 0 ? 1 : -1) * 1.25f).add(0, .5, 0).normalize().scale(.58);
            g.sound(CombatSounds.WATER_DRAGONS.get(), 1.6f, 1 + .08f * i);
            g.hunt(aim, g.mob.position().add(0, 2.2, 0), way, .6, 7, .105, 70, DRAGON, at -> g.fx(Kind.CRASH, at, at, 1.6, 1, 14, false));
        }
    };

    /** The heel comes down, and where it hits a pool stays. */
    private static final BossArt HEEL = new ArtKit.Hops("calcanhar_da_mare", 11, 190, 3, 1, 22, 5.5, 3.2, 9) {
        @Override int hops(MasterGoal g) { return 1 + g.boss.phase() + g.boss.form(); }
        @Override void leap(MasterGoal g, int i) { g.pose("=jump@3", 0, 5, 24); g.sound(CombatSounds.WATER_LEAP.get(), 1.5f, .8f); }
        @Override void over(MasterGoal g, int i) { g.pose("=skill3@4", 0, 3, 12); }
        @Override void land(MasterGoal g, int i) { g.sound(CombatSounds.WATER_BURST.get(), 1.8f, .8f); g.field(g.mark, 2.5, 6, 70, 12, 3, 0); }
    };

    /** A wave as wide as the yard, with one place where it is open. */
    private static final BossArt TIDE = new ArtKit.Volley("mare_alta", 0, 11, 300, 3, 1, 12, 30, "=skill1@10") {
        @Override int many(MasterGoal g) { return 1 + g.boss.phase() + g.boss.form(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.WATER_WAVE.get(), 2.4f, .6f); g.heading = dir(g.roll(63) / 10.); }
        @Override void send(MasterGoal g, int i) {
            Vec3 way = g.heading.yRot(i * 1.9f), aside = new Vec3(-way.z, 0, way.x);
            double at = g.enemy.position().subtract(g.boss.trial.middle()).dot(aside);
            // The gap is never where the prey stands.
            double where = Math.clamp(at + (at > 0 ? -1 : 1) * (4 + g.roll(3)), -11, 11);
            g.sound(CombatSounds.WATER_WAVE.get(), 2.2f, .7f + .1f * i);
            if (i % 3 == 2) g.wall(way, 0, -1, .62, 7, 20); else g.wall(way, where, 2.1 - .2 * g.boss.form(), .62, 9, 22);
        }
    };

    /** The middle of the yard drinks everybody. */
    private static final BossArt WHIRL = new BossArt("redemoinho", 0, 30, 9, 400, 3, 2) {
        @Override void begin(MasterGoal g) { g.pose("=skill2@20", 0, 20, 60); g.sound(CombatSounds.CHAIN_WHIRL.get(), 1.6f, .5f); g.mark = g.boss.trial.middle(); g.fx(Kind.CIRCLE, g.mark, g.mark, 3.4, 1, 24, true); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 24) { g.fx(Kind.FIELD, g.mark, g.mark, 3.4, 1, 112, true); g.pose("=skill1@10", 0, 10, 110); }
            if (t > 24 && t < 136) {
                if (t % 10 == 0) { g.disc(g.mark, 3.2, 6, true, 2); g.sound(CombatSounds.POOL.get(), 1.2f, .7f); }
                for (ServerPlayer p : g.boss.prey()) {
                    Vec3 to = g.mark.subtract(p.position()).multiply(1, 0, 1);
                    if (to.length() < .5) continue;
                    Vec3 n = to.normalize();
                    p.push(n.x * .045 - n.z * .03, 0, n.z * .045 + n.x * .03);
                    p.hurtMarked = true;
                }
                if (t % 26 == 0) g.band(g.mark, 9.5, 17, 20, 7);
                if (t % 26 == 13 && g.boss.form() == 1) g.beam(g.boss.trial.clamp(g.enemy.position().add(-12, 0, g.roll(9) - 4)), g.boss.trial.clamp(g.enemy.position().add(12, 0, g.roll(9) - 4)), 1.2, 8, 22, DRAGON);
            }
            return t < 146;
        }
    }.reaches().stubborn();

    /** Three of them swim through the yard, one after the other, and each goes where the prey will be. */
    private static final BossArt THREE = new ArtKit.Volley("tres_dragoes", 0, 12, 260, 2, 1, 14, 16, "=hit_combopunch2@3") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 3 * g.boss.phase(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.DRAGON_ROAR.get(), 2.4f, 1.1f); }
        @Override void send(MasterGoal g, int i) {
            Vec3 over = ahead(g, g.enemy, i % 2 == 0 ? 10 : 2), way = dir(g.roll(63) / 10. + i * 2.1);
            g.beam(floor(g, over.subtract(way.scale(20))), floor(g, over.add(way.scale(20))), 1.5, 9, 22, DRAGON);
            g.later(22, () -> g.sound(CombatSounds.DRAGON_PASS.get(), 2, 1.1f));
        }
    };

    /** The flood. Waves from every side, the three dragons between them, and at last one drop. */
    private static final BossArt FLOOD = new BossArt("diluvio", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) {
            g.mob.setPos(g.boss.trial.middle());
            g.pose("=skill1@10", 0, 10, 240);
            g.sound(CombatSounds.DRAGON_ROAR.get(), 4, .6f);
            g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 12, 1, 24, false);
        }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(Vec3.ZERO);
            if (t % 60 == 1) g.pose("=skill1@10", 0, 10, 66);
            if (t >= 26 && t < 210 && (t - 26) % 26 == 0) {
                int i = (t - 26) / 26;
                Vec3 way = dir(i * 1.5708 + (i > 3 ? .785 : 0)), aside = new Vec3(-way.z, 0, way.x);
                double at = g.enemy.position().subtract(g.boss.trial.middle()).dot(aside);
                g.sound(CombatSounds.WATER_WAVE.get(), 3, .6f + .05f * i);
                if (i % 3 == 2) g.wall(way, 0, -1, .68, 8, 20); else g.wall(way, Math.clamp(at + (at > 0 ? -1 : 1) * 4.5, -10, 10), 1.9, .68, 11, 22);
            }
            if (t > 60 && t < 220 && t % 30 == 0) {
                Vec3 over = ahead(g, g.enemy, 8), way = dir(g.roll(63) / 10.);
                g.beam(floor(g, over.subtract(way.scale(20))), floor(g, over.add(way.scale(20))), 1.3, 8, 24, DRAGON);
            }
            if (t == 250) { g.call(3, 40); g.sound(CombatSounds.WATER_LEAP.get(), 2, .5f); g.pose("=jump@3", 0, 4, 20); }
            if (t == 256) g.mob.setPos(floor(g, g.enemy.position().subtract(g.enemy.getLookAngle().multiply(1, 0, 1).normalize().scale(-3))));
            if (t == 258) { g.pose("=skill3@4", 0, 26, 46); g.glint(26, false); g.worth = 90; }
            if (t > 262 && t < 282 && g.gap() > 1.4) g.glide(g.towards(g.enemy.position()), .6);
            if (t == 284) { g.sound(CombatSounds.HEEL.get(), 3, .7f); g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 4, 1, 18, false); g.fx(Kind.QUAKE, g.mob.position(), g.mob.position(), 1.4, 1, 14, false); g.cut(4.4, 200, 17, false); }
            return t < 304;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        Vec3 over = ahead(g, g.enemy, 9), way = dir(g.roll(63) / 10.);
        g.beam(floor(g, over.subtract(way.scale(20))), floor(g, over.add(way.scale(20))), 1.2, 7, 28, DRAGON);
        for (ServerPlayer p : g.boss.prey()) for (int i = 0; i < 2; i++) g.bolt(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(3 + g.roll(7)))), 26 + 5 * i, 1.8, 5);
    }

    static final Moves MOVES = new Moves(List.of(FEINT, GATES, PALM, SERPENTS, HEEL, TIDE, WHIRL, THREE), FLOOD, KungFuArts::sky);
}
