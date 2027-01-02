package fightingarts;

import fightingarts.MasterNetwork.Fx.Kind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** The bow. The warden keeps away, and the clearing itself does the rest. */
final class HighwoodArts {
    private HighwoodArts() {}
    static final int ARROW = 0, FIRE = 1, ICE = 2, BOLT = 3, SUPREME = 4, ROOT = 0;

    private static Vec3 hand(MasterGoal g) { return g.mob.position().add(0, 1.45 * g.mob.getBbHeight() / 1.9, 0).add(g.flat().scale(.7)); }

    private static void arrow(MasterGoal g, Vec3 at, double speed, double damage, int kind, boolean red) {
        Vec3 from = hand(g), way = at.add(0, 1, 0).subtract(from).normalize();
        g.shot(from, way.scale(speed), .24, damage, (int) (34 / speed), kind, red);
    }

    /** One, two, three, and then the one that waits. */
    private static final BossArt BURST = new BossArt("rajada", 5, 30, 14, 110, 3, 1) {
        private int due(MasterGoal g, int i) { return 14 + i * 7 + (i >= 3 ? 13 : 0) + (i >= 6 ? 8 : 0); }
        private int many(MasterGoal g) { return 3 + g.boss.phase() + 2 * g.boss.form(); }
        @Override void begin(MasterGoal g) { g.pose("bow", 0, 14, 20); g.glint(14, false); g.sound(CombatSounds.BOW_DRAW.get(), 1.4f, 1); }
        @Override boolean run(MasterGoal g, int t) {
            if (g.beat >= many(g)) return t < due(g, many(g) - 1) + 12;
            if (t > 4) g.glide(g.towards(g.enemy.position()).yRot(1.5f * g.side), .3);
            if (t < due(g, g.beat)) return true;
            g.worth = 12;
            arrow(g, ahead(g, g.enemy, g.beat % 3 == 1 ? 6 : 1), 1.25, 6, ARROW, false);
            g.sound(CombatSounds.BOW_SHOT.get(), 1.6f, .95f + .04f * g.beat);
            if (++g.beat < many(g)) { int w = due(g, g.beat) - t; g.pose("bow", 0, w, w + 6); g.glint(w, false); }
            return true;
        }
    }.reaches();

    /** A fan of arrows, twice. The second one fills the gaps of the first. */
    private static final BossArt FAN = new ArtKit.Volley("salva", 3, 11, 190, 3, 1, 20, 18, "bow") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 1 + g.boss.phase(); }
        @Override void start(MasterGoal g) { g.glint(20, true); g.sound(CombatSounds.BOW_DRAW.get(), 1.8f, .7f); }
        @Override void send(MasterGoal g, int i) {
            Vec3 to = g.towards(g.enemy.position()), from = g.mob.position().add(0, 1, 0);
            int n = g.boss.form() == 0 ? 7 : 11;
            for (int k = 0; k < n; k++) g.shot(from, to.yRot((float) Math.toRadians((k - (n - 1) / 2.) * 11 + (i % 2) * 5.5)).scale(.85), .26, 6, 36, ARROW, true);
            g.sound(CombatSounds.BOW_FAN.get(), 2, .9f + .1f * i);
            if (i < many(g) - 1) g.glint(18, true);
        }
    };

    /** Elements in turn: the floor burns, then it freezes outwards, then it thunders. */
    private static final BossArt SEASONS = new ArtKit.Volley("estacoes", 0, 11, 300, 3, 1, 14, 20, "bow") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 3 + 3 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.STORM_CALL.get(), 2, 1); }
        @Override void send(MasterGoal g, int i) {
            Vec3 at = ahead(g, g.enemy, 9);
            g.sound(CombatSounds.BOW_SHOT.get(), 1.6f, .8f);
            switch (i % 3) {
                case 0 -> { g.field(at, 3.1, 18, 90, 12, 4, FIRE); g.later(18, () -> g.sound(CombatSounds.ARROW_FIRE.get(), 2, .8f)); }
                case 1 -> { ArtKit.rings(g, at, 2.6, 4, 0, 20, 7); ArtKit.rings(g, at, 2.6, 4, 1, 34, 7); g.later(20, () -> g.sound(CombatSounds.ARROW_ICE.get(), 2, .8f)); g.later(34, () -> g.sound(CombatSounds.ARROW_ICE.get(), 2, 1)); }
                default -> { for (int k = 0; k < 7; k++) g.bolt(k == 0 ? at : floor(g, at.add(dir(k * 1.05 + g.roll(9) / 10.).scale(3.6 + g.roll(3)))), 20 + k * 2, 1.8, 7); }
            }
        }
    };

    /** Roots come up in a line, and the next line starts where the last one ended. */
    private static final BossArt ROOTS = new BossArt("raizes_da_copa", 0, 30, 9, 230, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill5@20", 0, 16, 60); g.sound(CombatSounds.ROOTS.get(), 2, .7f); g.mark = g.mob.position(); }
        @Override boolean run(MasterGoal g, int t) {
            int many = 14 + 8 * g.boss.form();
            if (t >= 10 && (t - 10) % 4 == 0 && (t - 10) / 4 < many) {
                Vec3 to = g.enemy.position().subtract(g.mark).multiply(1, 0, 1);
                double d = to.length();
                g.mark = d < 2.2 ? ahead(g, g.enemy, 12) : floor(g, g.mark.add(to.normalize().yRot((g.roll(7) - 3) * .12f).scale(Math.min(2.4, d))));
                root(g, g.mark);
            }
            return t < 10 + many * 4 + 18;
        }
    }.reaches().stubborn();

    static void root(MasterGoal g, Vec3 at) {
        g.fx(Kind.CIRCLE, at, at, 1.6, 1, 17, true);
        g.prop(at, 1.6, ROOT, 17, 26);
        g.later(17, () -> { g.level.playSound(null, at.x, at.y, at.z, CombatSounds.ROOT_GRAB.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.3f, .8f); g.disc(at, 1.6, 6, true, 2.4); });
    }

    /** Beams between the trunks. Then between the other trunks. */
    private static final BossArt GAPS = new ArtKit.Volley("entre_galhos", 0, 10, 340, 3, 2, 12, 24, "bow") {
        @Override boolean again() { return true; }
        @Override int many(MasterGoal g) { return 2 + g.boss.phase(); }
        @Override void start(MasterGoal g) { g.heading = g.towards(g.enemy.position()); g.sound(CombatSounds.GALE_CHARGE.get(), 2, 1); }
        @Override void send(MasterGoal g, int i) {
            Vec3 way = i < 2 ? g.heading : g.heading.yRot(1.5708f * (i - 1)), side = new Vec3(-way.z, 0, way.x), mid = g.boss.trial.middle();
            for (int k = -4; k <= 4; k++) {
                if ((k & 1) != (i & 1)) continue;
                double x = k * 3.6, half = Math.sqrt(Math.max(1, 290 - x * x));
                g.beam(mid.add(side.scale(x)).subtract(way.scale(half)), mid.add(side.scale(x)).add(way.scale(half)), 1.5, 8, 22, BOLT);
            }
            g.later(22, () -> g.sound(CombatSounds.GALE_SHOT.get(), 2, 1.2f));
        }
    };

    /** A rope, a flight over the head of the prey, and four arrows straight down. */
    private static final BossArt SWING = new BossArt("gancho", 3, 30, 11, 180, 3, 1) {
        @Override void begin(MasterGoal g) {
            g.pose("bow", 0, 8, 14);
            g.from = g.mob.position();
            Vec3 over = g.towards(g.enemy.position()).scale(g.mob.distanceTo(g.enemy) + 9);
            g.mark = floor(g, g.from.add(over.yRot((g.roll(5) - 2) * .15f)));
            g.sound(CombatSounds.ROPE_SHOT.get(), 1.8f, 1);
        }
        @Override boolean run(MasterGoal g, int t) {
            if (t == 9) { g.pose("=jump@3", 0, 3, 28); g.sound(CombatSounds.ROPE_RIDE.get(), 1.6f, .9f); }
            if (t >= 9 && t <= 33) {
                double u = (t - 9) / 24.;
                Vec3 at = g.from.lerp(g.mark, u);
                g.mob.setNoGravity(true);
                g.mob.setPos(at.x, at.y + Math.sin(u * Math.PI) * 8, at.z);
                g.mob.setDeltaMovement(Vec3.ZERO);
                g.mob.fallDistance = 0;
                if (t % 5 == 0) for (ServerPlayer p : g.boss.prey()) { g.bolt(ahead(g, p, t % 10 == 0 ? 10 : 2), 18, 1.9, 6); g.sound(CombatSounds.BOW_SHOT.get(), 1.4f, 1.2f); }
            }
            if (t == 33) { g.mob.setNoGravity(false); g.pose("bow", 0, 13, 24); g.glint(13, false); }
            if (t == 46) { g.worth = 34; arrow(g, ahead(g, g.enemy, 2), 1.5, 9, ICE, false); g.sound(CombatSounds.GALE_SHOT.get(), 1.6f, 1.3f); }
            return t < 56;
        }
    }.reaches();

    /** The bow is also a staff. */
    private static final BossArt STAVE = new ArtKit.Row("arcada", 4.5, 12, 150, 3, 1, CombatSounds.HIT_WOOD, CombatSounds.SWING_HEAVY,
            new ArtKit.Blow(12, "guard", 0, 2.9, 130, 5, 20), new ArtKit.Blow(26, "bow", 0, 3.1, 120, 7.5, 34)) {
        @Override void struck(MasterGoal g, ArtKit.Blow b, int i) {
            if (i == 1) for (ServerPlayer p : g.boss.prey()) if (p.distanceTo(g.mob) < 4) { Vec3 a = g.towards(p.position()); p.setDeltaMovement(a.x * .9, .3, a.z * .9); p.hurtMarked = true; }
        }
    };

    /** The whole forest points at you. */
    private static final BossArt MARK = new ArtKit.Volley("marca", 2, 10, 300, 2, 1, 20, 6, "bow") {
        @Override int many(MasterGoal g) { return 8 + 4 * g.boss.phase(); }
        @Override void start(MasterGoal g) { g.sound(CombatSounds.HAWK_MARK.get(), 2.2f, .8f); g.fx(Kind.FOLLOW, g.enemy.position(), g.enemy.position(), 1.6, g.enemy.getId(), 90, true); }
        @Override void send(MasterGoal g, int i) {
            List<ServerPlayer> prey = g.boss.prey();
            if (prey.isEmpty()) return;
            ServerPlayer aim = prey.get(i % prey.size());
            Vec3 edge = g.boss.trial.middle().add(dir(i * 2.4).scale(16)).add(0, 5 + i % 3, 0);
            g.hunt(aim, edge, aim.position().subtract(edge).normalize().scale(.72), .24, 5, .05, 60, ARROW, null);
            g.sound(CombatSounds.BOW_SHOT.get(), 1.2f, 1 + .03f * i);
        }
    };

    /** From the crown of the tree. */
    private static final BossArt SUPREME_ARROW = new BossArt("suprema", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) { g.sound(CombatSounds.GALE_CHARGE.get(), 4, .6f); g.pose("=jump@3", 0, 5, 30); g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 12, 1, 24, false); }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            if (t < 16) { g.mob.setNoGravity(true); g.mob.setDeltaMovement(0, .8, 0); return true; }
            if (t < 236) { g.mob.setDeltaMovement(Vec3.ZERO); g.mob.setPos(mid.x, mid.y + 11, mid.z - 17); g.mob.setYRot((float) Math.toDegrees(Math.atan2(g.enemy.getZ() - g.mob.getZ(), g.enemy.getX() - g.mob.getX())) - 90); }
            // Rain with circles of light, and between the rains the great arrow.
            for (int w = 0; w < 3; w++) {
                int at = 22 + w * 72;
                if (t == at) {
                    List<Vec3> safe = new ArrayList<>();
                    for (ServerPlayer p : g.boss.prey()) safe.add(floor(g, p.position().add(dir(g.roll(63) / 10.).scale(5 + g.roll(4)))));
                    safe.add(anywhere(g, 13));
                    g.reap(safe, 2.4 - .2 * w, 36, 12);
                    g.pose("=skill5@20", 0, 34, 44);
                    g.sound(CombatSounds.STORM_CALL.get(), 3, .8f);
                    g.later(34, () -> g.sound(CombatSounds.ARROW_RAIN.get(), 4, .8f));
                }
                if (t == at + 40) {
                    g.pose("suprema", 0, 26, 40);
                    g.glint(26, true);
                    Vec3 to = ahead(g, g.enemy, 7), from = mid.add(0, 0, -17), way = to.subtract(from).multiply(1, 0, 1).normalize();
                    g.beam(from, from.add(way.scale(34)), 3.1, 17, 26, SUPREME);
                    if (w > 0) for (int s = -1; s <= 1; s += 2) { Vec3 v = way.yRot(.55f * s); g.beam(from, from.add(v.scale(32)), 2, 12, 26, SUPREME); }
                    g.later(26, () -> { g.sound(CombatSounds.GALE_SHOT.get(), 4, .6f); g.fx(Kind.QUAKE, mid, mid, 1.5, 1, 16, false); });
                }
            }
            if (t == 240) { g.mob.setNoGravity(false); g.mob.setPos(mid); g.fx(Kind.CRASH, mid, mid, 4, 1, 20, true); g.disc(mid, 4, 9, true, 3); g.shock(mid, 16, .66, 8); g.pose("=fall_ground@2", 0, 1, 24); }
            return t < 262;
        }
    }.stubborn();

    private static void sky(MasterGoal g) {
        for (ServerPlayer p : g.boss.prey()) {
            g.bolt(ahead(g, p, 10), 24, 1.7, 5);
            root(g, floor(g, p.position().add(dir(g.roll(63) / 10.).scale(3 + g.roll(5)))));
            root(g, floor(g, p.position().add(dir(g.roll(63) / 10.).scale(5 + g.roll(6)))));
        }
    }

    static final Moves MOVES = new Moves(List.of(BURST, FAN, SEASONS, ROOTS, GAPS, SWING, STAVE, MARK), SUPREME_ARROW, HighwoodArts::sky);
}
