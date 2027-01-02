package fightingarts;

import java.util.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import static fightingarts.MasterStage.*;

/** The whole way of one style on the server: every talk, every mission, every lock, both duels and a defeat. */
final class MasterCheck {
    private static List<String> tokens;
    private static final Set<String> KNOWN = new TreeSet<>();
    private static int seenPhases;
    private static boolean broken;

    static void install() { MasterStage.install("MasterCheck", MasterCheck::script); }

    private static Set<String> known() {
        return ask(p -> { Set<String> s = new TreeSet<>(); for (String t : tokens) if (Mastery.knows(p, STYLE, t)) s.add(t); return s; });
    }

    private static List<String> names(Masters.Objective o) {
        List<String> all = new ArrayList<>();
        var t = o.data().get("target");
        if (t != null && t.isJsonArray()) t.getAsJsonArray().forEach(e -> all.add(e.getAsString()));
        else if (t != null) all.add(t.getAsString());
        return all;
    }

    /** Says yes to everything the master asks, in the order a person reads. */
    private static void nod() {
        me(p -> {
            if (!MasterTalk.talking(p)) return;
            for (String id : new String[]{"fight", "yes", "next", "then", "learn"}) if (MasterTalk.offers(p, id)) { MasterTalk.pick(p, id); return; }
        });
    }

    private static void script() {
        // Every part of the style that exists, once each.
        List<String> all = new ArrayList<>();
        for (Masters.Mission m : Masters.missions(STYLE)) all.addAll(m.unlock());
        tokens = all;
        check(new HashSet<>(all).size() == all.size(), "nothing is taught twice: " + all);
        for (String t : List.of("simple", "common", "awakened", "guard")) check(all.contains(t), "somebody teaches " + t);
        for (int i = 1; i <= (STYLE == StyleId.ENXADA ? 8 : STYLE == StyleId.KUNGFU ? 6 : 7); i++) check(all.contains("skill" + i), "somebody teaches skill" + i);
        check(battle(0).unlock().equals(List.of("awakened")), "the duel opens the awakening and nothing else");
        check(battle(1).unlock().equals(List.of(STYLE == StyleId.KUNGFU ? "skill6" : "skill7")), "the full strength opens the last technique");
        for (Masters.Mission m : Masters.missions(STYLE)) for (Masters.Objective o : m.objectives()) for (String t : names(o)) {
            if (t.startsWith("@")) continue;
            var id = net.minecraft.resources.ResourceLocation.parse(t.startsWith("#") ? t.substring(1) : t);
            if (!net.neoforged.fml.ModList.get().isLoaded(id.getNamespace())) continue;
            var types = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE;
            check(t.startsWith("#") ? types.getTag(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id)).isPresent() : types.containsKey(id), m.id() + " looks for something that does not exist: " + t);
        }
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
            check(known().containsAll(tokens), "everything is known: " + known());
            me(p -> {
                check(Mastery.mastered(p, STYLE), "mastered");
                check(Mastery.next(p, STYLE) == null, "no mission is left");
                var saved = p.saveWithoutId(new net.minecraft.nbt.CompoundTag()).toString();
                check(saved.contains(Masters.missions(STYLE).getLast().id()) && saved.contains(tokens.getLast()), "the way is saved with the player");
            });
        });
        defeat();
    }

    private static void mission(Masters.Mission m) {
        step(m.id() + " talk", () -> me(p -> {
            check(Mastery.next(p, STYLE) == m, "the next mission is " + m.id() + " and not " + Mastery.next(p, STYLE).id());
            StyleMaster who = master(p);
            p.setHealth(p.getMaxHealth());
            strays(p);
            p.teleportTo(p.serverLevel(), who.getX(), who.getY(), who.getZ() + 2.5, 180, 0);
            MasterTalk.open(p, who);
            check(MasterTalk.talking(p), "the talk of " + m.id() + " opens");
        }), () -> { nod(); me(MasterCheck::strays); return ask(p -> Mastery.active(p, STYLE) == m || Mastery.done(p, STYLE, m.id())); }, 600);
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

    /** The flat world has slimes, and the night brings more. A made dojo in a real world has none: nobody spawns in it. */
    private static void strays(net.minecraft.server.level.ServerPlayer p) {
        for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60), m -> m instanceof net.minecraft.world.entity.monster.Enemy && !(m instanceof StyleBoss) && !(m instanceof StyleDisciple))) m.discard();
    }

    private static StyleMaster near(net.minecraft.server.level.ServerPlayer p) {
        StyleMaster who = master(p);
        p.teleportTo(p.serverLevel(), who.getX(), who.getY(), who.getZ() + 2.5, 180, 0);
        return who;
    }

    /** Goals that need hands are counted by the same doors that the game uses; fights are fought. */
    private static final Set<String> carried = new java.util.HashSet<>();
    private static boolean work(Masters.Mission m) {
        return ask(p -> {
            if (Mastery.done(p, STYLE, m.id()) || Mastery.active(p, STYLE) != null && Mastery.ready(p, Mastery.active(p, STYLE)) && MasterTrial.of(p) == null) return true;
            p.setHealth(p.getMaxHealth());
            for (Masters.Objective o : m.objectives()) if (!Set.of("trial", "kit", "bring").contains(o.type())) Mastery.advance(p, o.type(), 1);
            // What the master asks for is carried here.
            for (Masters.Objective o : m.objectives()) if (o.type().equals("bring") && Mastery.active(p, STYLE) == m && carried.add(m.id() + o.text()))
                for (int left = o.count(); left > 0; left -= 16)
                    p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                            net.minecraft.resources.ResourceLocation.parse(o.data().get("item").getAsString())), Math.min(16, left)));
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
            for (Mob foe : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60), e -> !(e instanceof StyleMaster) && !(e instanceof TrainingDummy) && !(e instanceof net.minecraft.world.entity.animal.Bee)
                    && e.getAttributes().hasAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)))
                if (foe.isAlive()) foe.hurt(p.damageSources().playerAttack(p), 900);
            return false;
        });
    }

    private static void defeat() {
        run("phases", () -> check((seenPhases & 0b1110) == 0b1110 && broken, "the duels showed three phases and a broken stance: " + seenPhases + " " + broken));
        step("rematch", () -> me(p -> MasterTalk.open(p, near(p))), () -> {
            me(p -> { if (MasterTalk.offers(p, "re_" + battle(0).id())) MasterTalk.pick(p, "re_" + battle(0).id()); });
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
            check(Mastery.knows(p, STYLE, tokens.getLast()), "a defeat takes nothing away");
        }));
    }
}
