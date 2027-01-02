package fightingarts;

import fightingarts.MasterNetwork.Fx.Kind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import static fightingarts.BossArts.*;

/** Akker. The duel is a farmer with a hoe. The full strength is what has stood in the field since before the farmer. */
final class EnxadaArts {
    private EnxadaArts() {}
    static final int SPIKES = 0, SCARE = 1;

    // ------------------------------------------------------------------ the farmer

    /** Left, right, and then the tool stays up for a heartbeat too long. */
    private static final BossArt REAPING = new BossArt("ceifar", 0, 7, 11, 200, 1, 1) {
        private final int[] at = {14, 26, 38, 62};
        @Override void begin(MasterGoal g) { g.pose("basic", 0, at[0], at[0] + 8); g.glint(at[0], false); }
        @Override boolean run(MasterGoal g, int t) {
            if (g.beat >= at.length) return t < at[3] + 18;
            int due = at[g.beat];
            boolean last = g.beat == 3;
            g.locked = due - t <= 2;
            g.worth = last ? 55 : 16;
            if (due - t <= 8 && due - t > 1 && g.gap() > 1.2) g.glide(g.towards(g.enemy.position()), g.gap() > 3 ? .6 : .32);
            if (t != due) return true;
            g.sound(last ? CombatSounds.HARVEST_WAVE.get() : CombatSounds.SWING_HEAVY.get(), 1.1f, last ? .8f : 1);
            g.fx(Kind.SWEEP, g.mob.position(), g.flat(), last ? 4.4 : 3.2, g.beat % 2 == 0 ? 1 : -1, 8, false);
            g.cut(last ? 4 : 3.2, last ? 120 : 160, last ? 10 : 4.5, false);
            if (++g.beat < at.length) {
                int wait = at[g.beat] - t;
                g.pose(g.beat == 3 ? "ceifa" : "basic", g.beat % 2, wait, wait + 10);
                g.glint(wait, false);
            }
            return true;
        }
    }.stubborn().slow();

    /** The tool bites into the sand, and the briars run to where the prey stands. */
    private static final BossArt FURROWS = new BossArt("sulcos", 4, 22, 11, 150, 1, 1) {
        @Override void begin(MasterGoal g) { g.pose("raizes", 0, 20, 34); g.glint(20, true); g.sound(CombatSounds.CROW_CALL.get(), 1, .7f); }
        @Override boolean run(MasterGoal g, int t) {
            int rows = g.boss.phase() == 1 ? 1 : 3;
            for (int i = 0; i < rows; i++) if (t == 2 + i * 13) {
                Vec3 way = g.towards(ahead(g, g.enemy, 6));
                int fan = i % 2 == 0 ? 1 : 2;
                for (int k = 0; k < (fan == 1 ? 3 : 2); k++) {
                    Vec3 d = way.yRot((float) Math.toRadians(fan == 1 ? (k - 1) * 27 : k * 27 - 13.5));
                    g.beam(g.mob.position(), floor(g, g.mob.position().add(d.scale(19))), 1.1, 7, 20, SPIKES);
                }
                g.later(20, () -> g.sound(CombatSounds.HARVEST_WAVE.get(), 1.6f, .7f));
                if (i > 0) { g.pose("raizes", 0, 20, 34); g.glint(20, true); }
            }
            return t < 2 + (rows - 1) * 13 + 38;
        }
    }.reaches().stubborn();

    /** Something feels for the feet of the prey from below. Who keeps walking is never caught. */
    private static final BossArt ROOTS = new BossArt("raizes_vivas", 0, 22, 9, 220, 3, 1) {
        @Override void begin(MasterGoal g) { g.pose(g.boss.beast() ? "erguer" : "raizes", 0, 14, 60); g.sound(CombatSounds.SCARECROW.get(), 1.6f, .6f); }
        @Override boolean run(MasterGoal g, int t) {
            int many = g.boss.form() == 0 ? 4 + 2 * g.boss.phase() : 9 + 3 * g.boss.phase(), step = g.boss.form() == 0 ? 8 : 6;
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t % step == 0 && t / step <= many) for (ServerPlayer p : g.boss.prey()) erupt(g, ahead(g, p, t / step % 3 == 0 ? 13 : 1), g.boss.form() == 0 ? 1.7 : 2.1, 19, 6);
            return t < many * step + 14;
        }
    }.reaches().stubborn();

    static void erupt(MasterGoal g, Vec3 at, double r, int warn, double damage) {
        g.fx(Kind.CIRCLE, at, at, r, 1, warn, true);
        g.prop(at, r, SPIKES, warn, 16);
        g.later(warn, () -> {
            g.level.playSound(null, at.x, at.y, at.z, SoundEvents.ROOTED_DIRT_BREAK, net.minecraft.sounds.SoundSource.HOSTILE, 2, .6f);
            g.disc(at, r, damage, true, 2.2);
        });
    }

    /** The earth swallows the farmer and gives the body back right below the prey. */
    private static final BossArt MOLE = new BossArt("sob_a_terra", 3, 24, 8, 280, 1, 2) {
        @Override void begin(MasterGoal g) { g.pose("enterrar", 0, 12, 24); g.sound(CombatSounds.SCARECROW.get(), 1.3f, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            int pops = 3, each = 32, k = (t - 12) % each, i = (t - 12) / each;
            if (t < 12) return true;
            if (i >= pops) { g.mob.setInvisible(false); return k < 20; }
            if (k == 0) {
                g.fx(Kind.CRASH, g.mob.position(), g.mob.position(), 1.6, 1, 14, false);
                g.mob.setInvisible(true);
                g.fx(Kind.FOLLOW, g.enemy.position(), g.enemy.position(), 2.6, g.enemy.getId(), 24, true);
            }
            if (k > 2 && k < 16) { g.mark = floor(g, g.enemy.position()); g.mob.setPos(g.mob.position().lerp(g.mark, .25)); }
            if (k % 4 == 0 && k < 20) g.prop(g.mob.position(), .8, SPIKES, 3, 5);
            if (k == 16) g.mob.setPos(g.mark);
            if (k == 24) {
                g.mob.setInvisible(false);
                g.pose("colheita", 0, 2, 12);
                g.fx(Kind.CRASH, g.mark, g.mark, 2.6, 1, 16, true);
                g.sound(CombatSounds.HARVEST_WAVE.get(), 1.6f, 1);
                g.disc(g.mark, 2.6, 9, true, 2.6);
            }
            if (k == 28 && i < pops - 1) g.pose("enterrar", 0, 4, 10);
            return true;
        }
    }.reaches().stubborn();

    // ------------------------------------------------------------------ the scarecrow

    /** Low from the left, low from the right, then the blade comes from above. */
    private static final BossArt SCYTHE = new BossArt("foice", 0, 9, 12, 130, 2, 1) {
        @Override void begin(MasterGoal g) { g.sound(CombatSounds.SCARECROW.get(), 1.8f, .55f); }
        @Override boolean run(MasterGoal g, int t) {
            int[] at = g.boss.phase() > 1 ? new int[]{24, 42, 56, 82} : new int[]{24, 44, 70};
            if (g.beat >= at.length) return t < at[at.length - 1] + 16;
            boolean last = g.beat == at.length - 1;
            int start = g.beat == 0 ? 1 : at[g.beat - 1] + 3;
            if (t == start) {
                int wait = at[g.beat] - t;
                g.pose(last ? "cravar" : "ceifar", g.beat % 2, wait, wait + (last ? 14 : 8));
                g.glint(wait, true);
                if (!last) g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 7.4, 1, wait, true);
            }
            if (last && at[g.beat] - t == 15) {
                g.heading = g.towards(ahead(g, g.enemy, 4));
                g.mark = floor(g, g.mob.position().add(g.heading.scale(15)));
                g.fx(Kind.LANE, g.mob.position(), g.mark, 1, 1.5, 15, true);
            }
            g.locked = last && at[g.beat] - t <= 15 || at[g.beat] - t <= 4;
            if (!last && at[g.beat] - t > 8 && g.gap() > 2) g.glide(g.towards(g.enemy.position()), .2);
            if (t != at[g.beat]) return true;
            g.beat++;
            if (last) {
                g.fx(Kind.BEAM, g.mob.position(), g.mark, 1.5, SPIKES, 18, true);
                g.fx(Kind.QUAKE, g.mark, g.mark, 1, 1, 12, false);
                g.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4f, .7f);
                g.lane(g.mob.position(), g.mark, 1.5, 13, true);
                Vec3 mid = g.mob.position().add(g.heading.scale(5));
                for (int s = -1; s <= 1; s += 2) g.crescent(mid, g.heading.yRot(s * 1.35f), .85, 2.4, 7, 22);
            } else {
                // The blade runs a hand above the sand: jump.
                g.sound(CombatSounds.HARVEST_WAVE.get(), 2, .6f);
                g.fx(Kind.SWEEP, g.mob.position(), g.flat(), 7.4, g.beat % 2 == 1 ? 1 : -1, 9, true);
                g.disc(g.mob.position(), 7.4, 9, true, .6);
            }
            return true;
        }
    }.stubborn().slow();

    /** They all leave the hat at once. Gold: a blade in time takes them out of the air. */
    private static final BossArt MURDER = new BossArt("corvos", 3, 30, 10, 200, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("erguer", 0, 16, 66); g.sound(CombatSounds.CROW_CALL.get(), 2.2f, .8f); }
        @Override boolean run(MasterGoal g, int t) {
            int many = 7 + 4 * g.boss.phase();
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t >= 14 && (t - 14) % 4 == 0 && (t - 14) / 4 < many) crow(g, (t - 14) / 4);
            return t < 14 + many * 4 + 22;
        }
    }.reaches().stubborn();

    static void crow(MasterGoal g, int i) {
        List<ServerPlayer> prey = g.boss.prey();
        if (prey.isEmpty()) return;
        ServerPlayer aim = prey.get(i % prey.size());
        Vec3 from = g.mob.position().add(0, g.mob.getBbHeight() + .8, 0);
        Vec3 way = g.towards(aim.position()).yRot((i % 2 == 0 ? 1 : -1) * (1 + .12f * (i % 5))).add(0, .35, 0).normalize().scale(.62);
        if (i % 3 == 0) g.sound(CombatSounds.CROW_CALL.get(), 1.2f, 1 + .05f * (i % 6));
        g.hunt(aim, from, way, .32, 4.5, .115, 62, 0, null);
    }

    /** One leg is enough to jump on. */
    private static final BossArt HOPS = new BossArt("salto_torto", 3, 26, 11, 170, 2, 1) {
        @Override void begin(MasterGoal g) {}
        @Override boolean run(MasterGoal g, int t) {
            int hops = 2 + g.boss.phase(), each = 27, k = (t - 1) % each, i = (t - 1) / each;
            if (i >= hops) return k < 10;
            if (k == 0) {
                g.pose("pular", 0, 20, 26);
                g.heading = g.mob.position();
                g.mark = floor(g, ahead(g, g.enemy, 7));
                g.fx(Kind.CIRCLE, g.mark, g.mark, 3.4, 1, 20, true);
                g.sound(CombatSounds.LEAP.get(), 1.6f, .55f);
            }
            if (k >= 4 && k <= 20) {
                double u = (k - 4) / 16.;
                Vec3 at = g.heading.lerp(g.mark, u);
                g.mob.setNoGravity(true);
                g.mob.setPos(at.x, at.y + Math.sin(u * Math.PI) * 5.5, at.z);
                g.mob.setDeltaMovement(Vec3.ZERO);
                g.mob.fallDistance = 0;
            }
            if (k == 20) {
                g.mob.setNoGravity(false);
                g.fx(Kind.CRASH, g.mark, g.mark, 3.4, 1, 18, true);
                g.fx(Kind.QUAKE, g.mark, g.mark, 1, 1, 10, false);
                g.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f, .6f);
                g.disc(g.mark, 3.4, 10, true, 3);
                if (i == hops - 1) g.shock(g.mark, 15, .6, 7);
            }
            return true;
        }
    }.reaches().stubborn();

    /** The others stand at the edge, and each of them reaps its own row. */
    private static final BossArt ROWS = new BossArt("fileiras", 0, 30, 9, 330, 2, 1) {
        @Override void begin(MasterGoal g) { g.pose("erguer", 0, 18, 90); g.sound(CombatSounds.SCARECROW.get(), 2.4f, .5f); g.heading = dir(g.roll(4) * Math.PI / 2); }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle(), way = g.heading, side = new Vec3(-way.z, 0, way.x);
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 2) for (int i = -3; i <= 3; i++) {
                double x = i * 4.6, half = Math.sqrt(16.5 * 16.5 - x * x);
                g.prop(mid.add(side.scale(x)).subtract(way.scale(half)), 1, SCARE, 12, 74);
            }
            // First the even rows, then the odd ones, then all from the middle outwards.
            int[] when = g.boss.phase() > 1 ? new int[]{14, 32, 50, 64} : new int[]{14, 36, 58};
            for (int w = 0; w < when.length; w++) if (t == when[w]) for (int i = -3; i <= 3; i++) {
                if ((i & 1) != (w & 1)) continue;
                double x = i * 4.6, half = Math.sqrt(17 * 17 - x * x);
                Vec3 c = mid.add(side.scale(x));
                g.beam(c.subtract(way.scale(half)), c.add(way.scale(half)), 2, 9, 20, SPIKES);
            }
            for (int w : when) if (t == w + 20) g.sound(CombatSounds.HARVEST_WAVE.get(), 2, .75f);
            return t < when[when.length - 1] + 32;
        }
    }.reaches().stubborn();

    /** Fog. It is there, and there, and then it runs through you. */
    private static final BossArt FOG = new BossArt("neblina", 0, 30, 9, 360, 2, 2) {
        @Override void begin(MasterGoal g) {
            g.pose("sumir", 0, 14, 20);
            g.fx(Kind.FIELD, g.boss.trial.middle(), g.boss.trial.middle(), 17, 1, 110, true);
            g.sound(CombatSounds.SCARECROW.get(), 2, .45f);
        }
        @Override boolean run(MasterGoal g, int t) {
            int runs = 4, each = 24, k = (t - 14) % each, i = (t - 14) / each;
            if (t < 14) return true;
            if (i >= runs) { g.mob.setInvisible(false); return k < 12; }
            if (k == 0) {
                g.mob.setInvisible(true);
                Vec3 at = ahead(g, g.enemy, 5), way = dir(g.mob.getRandom().nextDouble() * Math.TAU);
                g.mark = floor(g, at.add(way.scale(11)));
                g.heading = way;
                g.fx(Kind.LANE, floor(g, at.subtract(way.scale(11))), g.mark, 1, 1.5, 18, true);
                g.mob.setPos(floor(g, at.subtract(way.scale(11))));
                if (i > 1) {
                    // From now on two of them run.
                    Vec3 b = way.yRot(1.57f), from = floor(g, at.subtract(b.scale(11))), to = floor(g, at.add(b.scale(11)));
                    g.fx(Kind.LANE, from, to, 1, 1.5, 18, true);
                    g.later(18, () -> { g.fx(Kind.CROSSING, from, to, 1, 1.5, 14, true); g.lane(from, to, 1.5, 9, true); });
                }
            }
            if (k == 12) { g.mob.setInvisible(false); g.mob.setYRot((float) Math.toDegrees(Math.atan2(g.heading.z, g.heading.x)) - 90); g.pose("ceifar", i % 2, 6, 12); g.locked = true; }
            if (k == 18) {
                Vec3 from = g.mob.position();
                g.mob.moveTo(g.mark.x, g.mark.y, g.mark.z, g.mob.getYRot(), 0);
                g.fx(Kind.CROSSING, from, g.mark, 1, 1.5, 14, true);
                g.sound(CombatSounds.HARVEST_WAVE.get(), 2, .8f);
                g.lane(from, g.mark, 1.5, 10, true);
            }
            if (k == 22) g.locked = false;
            return true;
        }
    }.reaches().stubborn();

    /** The tool goes round like the hand of a clock. Its handle is the only thing one can jump over. */
    private static final BossArt MILL = new BossArt("moinho", 0, 30, 8, 420, 2, 2) {
        @Override void begin(MasterGoal g) { g.pose("girar", 0, 20, 124); g.sound(CombatSounds.SCARECROW.get(), 2, .5f); }
        @Override boolean run(MasterGoal g, int t) {
            g.mob.setDeltaMovement(0, g.mob.getDeltaMovement().y, 0);
            if (t == 2) { g.mob.setPos(g.boss.trial.middle()); g.fx(Kind.CIRCLE, g.mob.position(), g.mob.position(), 3, 1, 18, true); }
            if (t == 20) {
                double a = Math.atan2(g.enemy.getZ() - g.mob.getZ(), g.enemy.getX() - g.mob.getX()) + Math.PI / 2;
                for (int i = 0; i < 2; i++) g.arm(g.boss.trial.middle(), a + i * Math.PI, -.055 * g.side, 17, .5, 8, 92, false);
            }
            if (t > 20 && t < 104 && t % 12 == 0) g.sound(CombatSounds.SWING_HEAVY.get(), 1.6f, .6f);
            if (t > 30 && t < 100 && t % 20 == 0) erupt(g, ahead(g, g.enemy, 8), 2, 20, 6);
            return t < 124;
        }
    }.reaches().stubborn();

    /** The last harvest: the whole field is reaped, and only the ring of straw stays. */
    private static final BossArt HARVEST = new BossArt("ultima_colheita", 0, 99, 0, 0, 2, 3) {
        @Override void begin(MasterGoal g) {
            g.mob.setPos(g.boss.trial.middle());
            g.pose("erguer", 0, 20, 60);
            g.sound(CombatSounds.SCARECROW.get(), 4, .4f);
            g.fx(Kind.RISE, g.mob.position(), g.mob.position(), 12, 1, 24, false);
        }
        @Override boolean run(MasterGoal g, int t) {
            Vec3 mid = g.boss.trial.middle();
            g.mob.setDeltaMovement(Vec3.ZERO);
            int[] reap = {30, 88, 142};
            for (int w = 0; w < 3; w++) {
                int warn = 46 - w * 7;
                if (t == reap[w]) {
                    List<Vec3> safe = new ArrayList<>();
                    for (ServerPlayer p : g.boss.prey()) {
                        Vec3 d = p.position().subtract(mid).multiply(1, 0, 1);
                        double a = d.lengthSqr() < 1 ? 0 : Math.atan2(d.z, d.x);
                        safe.add(mid.add(dir(a + (g.roll(2) * 2 - 1) * (1.1 + .25 * w)).scale(9 + g.roll(4))));
                    }
                    g.pose("colher", w % 2, warn, warn + 12);
                    g.reap(safe, 2.5 - .25 * w, warn, 16);
                    g.sound(CombatSounds.SCARECROW.get(), 3, .5f + .08f * w);
                }
                if (t == reap[w] + warn) g.sound(CombatSounds.HARVEST_WAVE.get(), 4, .5f);
                if (w > 0 && t > reap[w] + 4 && t < reap[w] + warn - 8 && t % 7 == 0) crow(g, t / 7);
            }
            if (t == 196) { g.pose("girar", 0, 10, 130); for (int i = 0; i < 3; i++) g.arm(mid, i * Math.TAU / 3 + .5, .05, 17, .5, 9, 110, false); }
            if (t > 200 && t < 300 && t % 16 == 0) for (ServerPlayer p : g.boss.prey()) erupt(g, ahead(g, p, 6), 2, 20, 7);
            return t < 318;
        }
    }.stubborn();

    /** Crows, and the field that wants to be fed. */
    private static void sky(MasterGoal g) {
        for (ServerPlayer p : g.boss.prey()) {
            erupt(g, ahead(g, p, 9), 1.9, 24, 5);
            for (int i = 0; i < 2; i++) erupt(g, floor(g, p.position().add(dir(g.roll(63) / 10.).scale(4 + g.roll(6)))), 1.9, 28, 5);
        }
        if (g.roll(2) == 0) crow(g, g.roll(20));
    }

    static final Moves MOVES = new Moves(List.of(new Duel(FEINT), new Duel(FALL), REAPING, FURROWS, ROOTS, MOLE, SCYTHE, MURDER, HOPS, ROWS, FOG, MILL), HARVEST, EnxadaArts::sky);
}
