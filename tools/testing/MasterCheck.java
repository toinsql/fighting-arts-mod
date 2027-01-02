package fightingarts;

import java.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import static fightingarts.MasterStage.*;

/** The whole way of one style on the server: every talk, every mission, every lock, both duels and a defeat. */
final class MasterCheck {
    private static final List<String> TOKENS = List.of("simple", "common", "awakened", "guard", "skill1", "skill2", "skill3", "skill4", "skill5", "skill6", "skill7");
    private static final Set<String> KNOWN = new TreeSet<>();
    private static int seenPhases;
    private static boolean broken;

    static void install() { MasterStage.install("MasterCheck", MasterCheck::script); }

    private static Set<String> known() {
        return ask(p -> { Set<String> s = new TreeSet<>(); for (String t : TOKENS) if (Mastery.knows(p, STYLE, t)) s.add(t); return s; });
    }

    /** Says yes to everything the master asks, in the order a person reads. */
    private static void nod() {
        me(p -> {
            if (!MasterTalk.talking(p)) return;
            for (String id : new String[]{"fight", "yes", "next", "then", "learn"}) if (MasterTalk.offers(p, id)) { MasterTalk.pick(p, id); return; }
        });
    }

    private static void script() {
        rate(100);
        build(6000);
        run("place", () -> me(p -> {
            check(p.serverLevel().getEntitiesOfClass(TrainingDummy.class, p.getBoundingBox().inflate(90)).size() == 5, "five dummies");
            var level = p.serverLevel();
            for (int x = -17; x <= 17; x++) for (int z = -17; z <= 17; z++) {
                if (x * x + z * z > 17 * 17) continue;
                var at = MIDDLE.offset(x, 0, z);
                check(!level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty(), "floor of the arena at " + at);
                for (int y = 0; y < 6; y++) check(level.getBlockState(at.above(y)).getCollisionShape(level, at.above(y)).isEmpty(), "room above the arena at " + at.above(y));
            }
            check(DojoBook.nearest(level, STYLE, p.blockPosition()) != null, "the letter finds the dojo");
            kit(p);
        }));
        pause(10);
        run("closed", () -> {
            check(known().isEmpty(), "nothing is known before the first lesson: " + known());
            me(p -> { StyleService.toggle(p, StyleMode.SIMPLE); check(StyleService.current(p) == null || !StyleService.current(p).phase().equals("ACTIVE") && StyleService.current(p).phaseStart() < p.level().getGameTime(), "the style stays shut"); });
        });
        for (Masters.Mission m : ask(p -> Masters.missions(STYLE))) mission(m);
        run("end", () -> {
            check(known().containsAll(TOKENS), "everything is known: " + known());
            me(p -> {
                check(Mastery.mastered(p, STYLE), "mastered");
                check(Mastery.next(p, STYLE) == null, "no mission is left");
                var saved = p.saveWithoutId(new net.minecraft.nbt.CompoundTag()).toString();
                check(saved.contains("mestre_das_tres") && saved.contains("skill7"), "the way is saved with the player");
            });
        });
        defeat();
    }

    private static void mission(Masters.Mission m) {
        step(m.id() + " talk", () -> me(p -> {
            check(Mastery.next(p, STYLE) == m, "the next mission is " + m.id() + " and not " + Mastery.next(p, STYLE).id());
            StyleMaster who = master(p);
            p.setHealth(p.getMaxHealth());
            p.teleportTo(p.serverLevel(), who.getX(), who.getY(), who.getZ() + 2.5, 180, 0);
            MasterTalk.open(p, who);
            check(MasterTalk.talking(p), "the talk of " + m.id() + " opens");
        }), () -> { nod(); return ask(p -> Mastery.active(p, STYLE) == m || Mastery.done(p, STYLE, m.id())); }, 600);
        step(m.id() + " work", () -> {}, () -> { nod(); return work(m); }, 3000);
        step(m.id() + " reward", () -> {}, () -> {
            nod();
            return ask(p -> {
                if (Mastery.done(p, STYLE, m.id())) return !MasterTalk.talking(p);
                if (!MasterTalk.talking(p) && MasterTrial.of(p) == null) MasterTalk.open(p, near(p));
                return false;
            });
        }, 1500);
        run(m.id() + " locks", () -> {
            KNOWN.addAll(m.unlock());
            check(known().equals(KNOWN), m.id() + " opens " + m.unlock() + " and nothing else, known " + known());
            check(!(m.unlock().contains("awakened") && m.unlock().size() > 1), "the awakening comes alone");
            check(m.unlock().size() <= 1, "one part of the style for each mission");
            System.out.println("FA-MASTER learnt " + m.unlock() + " from " + m.id());
        });
    }

    private static StyleMaster near(net.minecraft.server.level.ServerPlayer p) {
        StyleMaster who = master(p);
        p.teleportTo(p.serverLevel(), who.getX(), who.getY(), who.getZ() + 2.5, 180, 0);
        return who;
    }

    /** Goals that need hands are counted by the same doors that the game uses; fights are fought. */
    private static boolean work(Masters.Mission m) {
        return ask(p -> {
            if (Mastery.done(p, STYLE, m.id()) || Mastery.active(p, STYLE) != null && Mastery.ready(p, Mastery.active(p, STYLE)) && MasterTrial.of(p) == null) return true;
            p.setHealth(p.getMaxHealth());
            for (Masters.Objective o : m.objectives()) if (!Set.of("trial", "kit", "bring").contains(o.type())) Mastery.advance(p, o.type(), 1);
            MasterTrial trial = MasterTrial.of(p);
            if (trial == null) {
                if (m.trial() != null && !MasterTalk.talking(p) && !Mastery.ready(p, m)) MasterTalk.open(p, near(p));
                return false;
            }
            StyleBoss boss = trial.boss();
            if (boss != null) {
                seenPhases |= 1 << boss.phase();
                broken |= boss.broken();
                if (boss.state() == StyleBoss.YIELDED) return false;
                boss.invulnerableTime = 0;
                float before = boss.getHealth();
                if (p.tickCount % 3 == 0) boss.hurt(p.damageSources().playerAttack(p), 500);
                check(before - boss.getHealth() <= boss.getMaxHealth() * .0901f, "no blow takes more than its share");
                return false;
            }
            for (Mob foe : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60), e -> !(e instanceof StyleMaster) && !(e instanceof TrainingDummy)
                    && e.getAttributes().hasAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)))
                if (foe.isAlive()) foe.hurt(p.damageSources().playerAttack(p), 900);
            return false;
        });
    }

    private static void defeat() {
        run("phases", () -> check((seenPhases & 0b1110) == 0b1110 && broken, "the duels showed three phases and a broken stance: " + seenPhases + " " + broken));
        step("rematch", () -> me(p -> MasterTalk.open(p, near(p))), () -> {
            me(p -> { if (MasterTalk.offers(p, "re_duelo")) MasterTalk.pick(p, "re_duelo"); });
            return ask(p -> boss(p) != null && boss(p).acting());
        }, 400);
        step("fall", () -> me(p -> { p.invulnerableTime = 0; 
            p.setHealth(p.getMaxHealth());
            p.hurt(p.damageSources().mobAttack((LivingEntity) boss(p)), 9000);
            check(MasterTrial.of(p) != null && p.getHealth() > p.getMaxHealth() * .5f, "no single blow ends the fight: " + p.getHealth());
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().magic(), 9000); }),
                () -> ask(p -> p.isAlive() && MasterTrial.of(p) == null && !master(p).away()), 100);
        run("spared", () -> me(p -> {
            check(p.getHealth() > 1, "who falls in a trial gets up again");
            check(p.serverLevel().getEntitiesOfClass(StyleBoss.class, p.getBoundingBox().inflate(90)).isEmpty(), "the fight is cleaned up");
            check(Mastery.knows(p, STYLE, "skill7"), "a defeat takes nothing away");
        }));
    }
}
