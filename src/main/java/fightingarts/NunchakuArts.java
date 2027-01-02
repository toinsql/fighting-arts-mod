package fightingarts;

import fightingarts.ArtKit.Blow;
import fightingarts.MasterNetwork.Fx.Kind;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Nunchaku. An old woman, two sticks, one chain, and everybody who ever fought on this sand. */
final class NunchakuArts {
    private NunchakuArts() {}
    static final int FOOT = 0, WORM = 1;
    /** Beams 0 to 2 are an echo of that blow, 3 is a ghost that runs the way, 4 the giant chain that falls. */
    static final int RUN = 3, CHAIN = 4;
    static final int DISC = 0, WISP = 1;

    /** Every blow is struck twice: now by her, and a breath later, on the same spot, by somebody else. */
    private static final class Echoes extends ArtKit.Row {
        private final int wait;
        Echoes(String id, int forms, int wait, Blow... blows) { super(id, 7, 13, 170, forms, 1, CombatSounds.CHUCK_SWING, CombatSounds.CHUCK_SLAM, blows); this.wait = wait; }
        @Override void struck(MasterGoal g, Blow b, int i) {
            g.echo(g.mob.position(), g.flat(), b.reach() + .4, 130, b.damage() > 7 ? 6 : 3.5, wait, b.damage() > 7 ? 2 : i % 2);
            g.later(wait, () -> g.sound(CombatSounds.ECHO_STRIKE.get(), 1.5f, .9f));
            if (b.damage() > 7 && g.boss.form() == 1) g.shock(g.mob.position(), 9, .6, 6);
        }
    }
    private static final BossArt TWICE = new Echoes("duas_vezes", 1, 22, new Blow(12, "=hit1@2", 0, 3, 130, 4, 13), new Blow(21, "=hit2@2", 0, 3, 130, 4, 13), new Blow(47, "=hit3@4", 0, 3.6, 150, 9, 46));
    private static final BossArt MANY = new Echoes("mil_vezes", 2, 17, new Blow(11, "=hit1@2", 0, 3.4, 140, 4, 10), new Blow(18, "=hit2@2", 0, 3.4, 140, 4, 10), new Blow(25, "=hit1@2", 0, 3.4, 140, 4, 10),
            new Blow(46, "=hit3@4", 0, 4, 160, 8, 24), new Blow(55, "=hit2@2", 0, 3.4, 140, 4, 10), new Blow(62, "=hit1@2", 0, 3.4, 140, 4, 10), new Blow(69, "=hit2@2", 0, 3.4, 140, 4, 10), new Blow(94, "=hit3@4", 0, 4.6, 170, 12, 58));

    /** The mill. At every quarter a wheel of wind leaves it. */
    private static final BossArt MILL = new ArtKit.Volley("moinho", 3, 11, 170, 3, 1, 12, 8, "=skill1_awake~") {
        @Override int many(MasterGoal g) { return 4 + 2 * g.boss.phase() + 2 * g.boss.form(); }
        @Override void start(MasterGoal g) { g.glint(12, false); g.sound(CombatSounds.CHUCK_MILL.get(), 2, .9f); }
        @Override void send(MasterGoal g, int i) {
            Vec3 from = ArtKit.hand(g, i % 2 == 0 ? 1 : -1), way = ArtKit.aim(g, from, ahead(g, g.enemy, i % 3 * 5), .78);
            int fan = g.boss.form() == 1 && i % 3 == 2 ? 1 : 0;
            for (int k = -fan; k <= fan; k++) g.shot(from, way.yRot(.4f * k + (i % 2 == 0 ? .05f : -.05f)), .75, 5, 32, DISC, false);
            g.sound(CombatSounds.CHUCK_DISC.get(), 1.8f, .85f + .04f * i);
        }
    };

    /** She pulls the whole room to herself, and then lets go of it. */
    private static final BossArt CYCLONE = new BossArt("ciclone", 0, 16, 10, 300, 3, 1) {
        @Override void begin(MasterGoal g) {
            g.pose("=skill2_awake@8", 0, 22, 100);
            g.sound(CombatSounds.CHUCK_CYCLONE.get(), 2.4f, .8f);
            g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 3.4, 1, 22, true);
        }
        @Override boolean run(MasterGoal g, int t) {
            int end = 82;
            double pull = g.boss.form() == 1 ? .062 : .046;
            if (t < 22) { g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0); return true; }
            if (t < end) {
                // It walks. Run around it, not away from it.
                g.glide(g.towards(g.enemy.position()), .17);
                if (t == 22 || t == 52) g.pose("=skill2_awake@14", 0, 4, 34);
                if (t % 8 == 0) { g.fx(Kind.FIELD, g.mob.position(), g.mob.position(), 3.4, 0, 9, true); g.sound(CombatSounds.CHUCK_MILL.get(), 1.4f, 1.1f); g.disc(g.mob.position(), 3.4, 5, true, 3); }
                for (ServerPlayer p : g.boss.prey()) {
                    Vec3 to = g.mob.position().subtract(p.position()).multiply(1, 0, 1);
                    if (to.length() < 2 || to.length() > 15) continue;
                    p.push(to.normalize().x * pull, 0, to.normalize().z * pull);
                    p.hurtMarked = true;
                }
                return true;
            }
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == end) { g.pose("=hit3@4", 0, 14, 30); g.mark = g.mob.position(); g.fx(Kind.BAND, g.mark, g.mark, 9, 2.6, 14, true); g.glint(14, true); }
            if (t == end + 14) {
                // Close to her is the quiet middle of it.
                g.sound(CombatSounds.CHUCK_THROW.get(), 2.4f, .8f);
                for (ServerPlayer p : g.boss.prey()) { double r = p.position().subtract(g.mark).horizontalDistance(); if (r > 2.7 && r < 9.2 && p.getY() < g.mark.y + 3) g.hit(p, 10, true, g.mark.add(0, 1, 0)); }
                if (g.boss.form() == 1) g.shock(g.mark, 17, .66, 6);
            }
            return t < end + 30;
        }
    }.breaks().stubborn();

    /** Somebody very large goes for a walk, and does not look down. */
    private static final BossArt STEPS = new BossArt("passo_de_gigante", 0, 30, 11, 290, 3, 1) {
        @Override void begin(MasterGoal g) {
            g.pose("=skill3_awake@14", 0, 14, 40);
            g.sound(CombatSounds.GHOST_OUT.get(), 3, .5f);
            g.heading = g.towards(g.enemy.position()).yRot(.5f * g.side);
            g.mark = floor(g, g.boss.trial.middle().subtract(g.heading.scale(15)));
        }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int steps = 4 + 2 * g.boss.phase() + 2 * g.boss.form(), each = g.boss.form() == 1 ? 12 : 15, warn = g.boss.form() == 1 ? 21 : 26;
            if (t >= 8 && (t - 8) % each == 0 && (t - 8) / each < steps) {
                int i = (t - 8) / each;
                Vec3 to = ahead(g, g.enemy, 8).subtract(g.mark).multiply(1, 0, 1);
                if (to.length() > 1) g.heading = to.normalize();
                g.mark = floor(g, g.mark.add(g.heading.scale(Math.min(5.6, to.length()))));
                Vec3 at = g.mark.add(new Vec3(-g.heading.z, 0, g.heading.x).scale(i % 2 == 0 ? 1.1 : -1.1));
                ArtKit.spot(g, at, 3.1, warn, 10, FOOT, 14, CombatSounds.GIANT_STOMP);
                g.later(warn, () -> g.fx(Kind.QUAKE, at, at, 1.1, 1, 9, false));
                if (i % 3 == 2) g.pose("=skill3_awake@14", 0, 14, 40);
            }
            return t < 8 + steps * each + 20;
        }
    }.reaches().stubborn();

    /** She steps out of herself, and five of them come for you. Only one of them has a shadow. */
    private static final BossArt CLONES = new BossArt("mil_ecos", 0, 30, 10, 330, 3, 2) {
        @Override void begin(MasterGoal g) { g.pose("=skill6@6", 0, 8, 16); g.sound(CombatSounds.GHOST_OUT.get(), 2.4f, 1); }
        @Override boolean run(MasterGoal g, int t) {
            int runs = g.boss.form() == 1 ? 6 + g.boss.phase() : 5, step = g.boss.form() == 1 ? 11 : 15, warn = g.boss.form() == 1 ? 18 : 22;
            if (t == 10) { g.mob.setInvisible(true); g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 1.4, 1, 14, false); g.heading = dir(g.roll(63) / 10.); }
            if (t < 12) return true;
            int k = t - 12, i = k / step;
            g.mob.setDeltaMovement(Vec3.ZERO);
            if (k % step == 0 && i < runs) {
                // Always from another side, always through you.
                Vec3[] way = ArtKit.chord(g, ahead(g, g.enemy, 7), g.heading.yRot(i * 1.1f));
                int a = i % 2;
                g.fx(Kind.LANE, way[a], way[1 - a], 1, 1.3, warn, true);
                g.later(warn, () -> {
                    g.fx(Kind.BEAM, way[a], way[1 - a], 1.3, RUN, 18, true);
                    g.sound(CombatSounds.GHOST_POP.get(), 2, .7f);
                    g.lane(way[a], way[1 - a], 1.3, 8, true);
                });
            }
            int out = runs * step + warn - 4;
            if (k == out) {
                // And the one who was left: behind you, and golden.
                Vec3 back = Vec3.directionFromRotation(0, g.enemy.getYRot()).scale(-1);
                g.mark = floor(g, g.enemy.position().add(back.scale(4)));
                g.mob.setPos(g.mark);
                g.mob.setInvisible(false);
                g.fx(Kind.CRASH, g.mark, g.mark, 1.4, 1, 14, false);
                g.pose("=hit3@4", 0, 16, 32);
                g.glint(16, false);
                g.worth = 46;
            }
            if (k > out + 2 && k < out + 15 && g.gap() > 1.5) g.glide(g.towards(g.enemy.position()), .5);
            if (k == out + 14) g.locked = true;
            if (k == out + 16) { g.sound(CombatSounds.CHUCK_SLAM.get(), 2, .9f); g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 4, 1, 8, false); g.cut(3.8, 150, 10, false); }
            return k < out + 34;
        }
    }.reaches().stubborn();

    /** A hole opens under you. What lives in it is hungry. */
    private static final BossArt WORMS = new BossArt("minhoca", 0, 30, 10, 270, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose("=skill5@12", 0, 14, 44); g.sound(CombatSounds.WORM_ROAR.get(), 2.4f, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            int many = 2 + g.boss.phase() + 2 * g.boss.form(), each = 16;
            if (t >= 6 && (t - 6) % each == 0 && (t - 6) / each < many) {
                int i = (t - 6) / each;
                g.level.playSound(null, g.enemy.blockPosition(), CombatSounds.PORTAL_OPEN.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.6f, 1);
                ArtKit.spot(g, ahead(g, g.enemy, i % 2 * 11), 2.5, 24, 9, WORM, 24, CombatSounds.WORM_BITE);
                if (g.boss.form() == 1) ArtKit.spot(g, floor(g, g.enemy.position().add(dir(i * 2.1).scale(6))), 2.5, 28, 9, WORM, 24, CombatSounds.WORM_BITE);
                if (i % 2 == 1) g.pose("=skill5@12", 0, 14, 40);
            }
            return t < 6 + many * each + 26;
        }
    }.reaches().stubborn();

    /** Two of them bite the same chain. It is now a weapon, and somebody swings it. */
    private static final BossArt LINK = new BossArt("elo", 0, 30, 9, 420, 2, 2) {
        @Override void begin(MasterGoal g) { g.pose("=skill7@22", 0, 24, 130); g.sound(CombatSounds.LINK_JOIN.get(), 3, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 2) g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 2.8, 1, 22, true);
            if (t == 24) {
                double a = Math.atan2(g.enemy.getZ() - g.mob.getZ(), g.enemy.getX() - g.mob.getX());
                // One low, one high: over the first, away from the second.
                g.arm(g.mob.position(), a + 1.8, .078 * g.side, 17, .55, 8, 70, false);
                g.later(40, () -> g.sound(CombatSounds.LINK_SWEEP.get(), 2.4f, .8f));
                g.later(70, () -> { for (int i = 0; i < 2; i++) g.arm(g.mob.position(), a + i * Math.PI + 1.6, -.066 * g.side, 17, .55, 8, 62, false); });
            }
            if (t > 24 && t < 150 && t % 13 == 0) g.sound(CombatSounds.LINK_SWEEP.get(), 1.8f, 1);
            if (t == 92) g.pose("=skill7@40", 0, 4, 66);
            return t < 164;
        }
    }.reaches().stubborn();

    /** Every ghost of this sand in one weapon. */
    private static final BossArt LAST_LINK = new BossArt("o_ultimo_elo", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) {
            g.mob.setPos(g.boss.trial.middle());
            g.pose("=skill7@22", 0, 24, 110);
            g.sound(CombatSounds.WORM_ROAR.get(), 4, .6f);
            g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 10, 1, 24, false);
        }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(Vec3.ZERO);
            if (t == 24) { double a = Math.atan2(g.enemy.getZ() - mid.z, g.enemy.getX() - mid.x); for (int i = 0; i < 3; i++) g.arm(mid, a + .9 + i * Math.TAU / 3, .06, 17, .55, 9, 100, false); }
            if (t > 24 && t < 124 && t % 11 == 0) g.sound(CombatSounds.LINK_SWEEP.get(), 2, .9f);
            // The chain comes down, and it is as long as the sand.
            for (int i = 0; i < 5; i++) {
                int at = 136 + i * 30;
                if (t == at) {
                    Vec3 way = g.towards(ahead(g, g.enemy, 6));
                    g.pose("=skill7@58", 0, 26, 34);
                    for (int s = i < 2 ? 0 : -1; s <= (i < 2 ? 0 : 1); s++) { Vec3 w = way.yRot(s * .62f); g.beam(mid, mid.add(w.scale(17.4)), 2, 12, 26, CHAIN); }
                    g.later(26, () -> { g.sound(CombatSounds.LINK_CRASH.get(), 4, .8f); g.fx(Kind.QUAKE, mid, mid, 1.3, 1, 12, false); });
                    if (i > 0) ArtKit.spot(g, ahead(g, g.enemy, 12), 3.1, 30, 10, FOOT, 14, CombatSounds.GIANT_STOMP);
                }
            }
            if (t == 292) { g.pose("=skill3_awake@14", 0, 46, 70); g.sound(CombatSounds.GIANT_FALL.get(), 5, .5f); ArtKit.spot(g, mid, 11, 50, 16, FOOT, 22, CombatSounds.GIANT_STOMP); }
            if (t == 342) { g.fx(Kind.QUAKE, mid, mid, 2, 1, 20, false); g.shock(mid, 18, .5, 8); g.later(14, () -> g.shock(mid, 18, .7, 8)); }
            return t < 384;
        }
    }.stubborn();

    /** They come up to have a look. */
    private static void sky(MasterGoal g) {
        int i = 0;
        for (ServerPlayer p : g.boss.prey()) {
            ArtKit.spot(g, ahead(g, p, 10), 2.1, 25, 6, WORM, 18, CombatSounds.WORM_BITE);
            for (int k = 0; k < 2; k++) {
                Vec3 from = floor(g, p.position().add(dir(g.roll(63) / 10.).scale(11))).add(0, 1, 0);
                g.hunt(p, from, ArtKit.aim(g, from, p.position(), .34), .35, 4, .08, 54, WISP, null);
            }
            if (++i > 1) break;
        }
    }

    static final Moves MOVES = new Moves(List.of(FEINT, FALL, TWICE, MANY, MILL, CYCLONE, STEPS, CLONES, WORMS, LINK), LAST_LINK, NunchakuArts::sky);
}
