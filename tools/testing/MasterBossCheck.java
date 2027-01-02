package fightingarts;

import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import static fightingarts.MasterStage.*;

/** A real duel with hands on the keys. MasterBossCheck_full fights the full strength. */
final class MasterBossCheck {
    private static final boolean FULL = "full".equals(System.getenv("FA_STYLE"));
    /** FA_QUICK=1 plays at full speed with a picture now and then, for work on the fight itself. */
    private static final boolean QUICK = System.getenv("FA_QUICK") != null;
    private static final TreeMap<String, Integer> SEEN = new TreeMap<>();
    private static int phases, touched;
    private static float life = -1;

    private static long wokeAt, wakeTook = -1, stillFrom, longest;
    private static net.minecraft.world.phys.Vec3 spot = net.minecraft.world.phys.Vec3.ZERO;
    private static String doing = "", stillest = "";

    /** The awakening is short even if the master loses its prey in the middle, and nothing leaves it standing. */
    private static void lively(StyleBoss b, MasterGoal m, long now) {
        if (m == null) return;
        if (m.waking) {
            if (wokeAt == 0) wokeAt = now;
            if (now - wokeAt < 6) b.setTarget(null);
            MC.execute(() -> Qa.photo("despertar_" + (now - wokeAt)));
        } else if (wokeAt > 0 && wakeTook < 0) {
            wakeTook = now - wokeAt;
            MC.execute(() -> Qa.photo("despertar_fim"));
        }
        String does = m.clip + m.began;
        if (b.state() != StyleBoss.FIGHTING || !does.equals(doing) || now < m.ends || b.position().distanceTo(spot) > .1 || !m.artName().isEmpty()) {
            doing = does; spot = b.position(); stillFrom = now;
        } else if (now - stillFrom > longest) { longest = now - stillFrom; stillest = m.clip; }
    }

    static void install() { MasterStage.install("MasterBossCheck", MasterBossCheck::script); }

    private static void script() {
        String mission = FULL ? "tres_mares" : "duelo", film = FULL ? "mestre-forca-total" : "mestre-duelo";
        rate(40);
        build(FULL ? 13300 : 11600);
        run("dress", () -> {
            Mastery.BOSS_HEALTH.set(FULL ? .5 : .55);
            me(p -> {
                kit(p);
                p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);
                p.setHealth(40);
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
                Mastery.skipTo(p, STYLE, mission);
                check(Mastery.accept(p, Mastery.next(p, STYLE)), "the mission starts");
                p.teleportTo(p.serverLevel(), .5, -60, 6, 180, 0);
                StyleService.toggle(p, StyleMode.COMMON);
            });
        });
        step("ready", () -> {}, () -> ask(p -> StyleService.current(p) != null && StyleService.current(p).phase().equals("ACTIVE")), 400);
        pause(20);
        step("duel", () -> {
            rate(QUICK ? 20 : 3);
            MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            if (!QUICK) Qa.record(film, 2000);
            hands = MasterStage::fight;
            me(p -> check(MasterTrial.begin(p, master(p), Mastery.active(p, STYLE), false), "the trial begins"));
        }, () -> ask(p -> {
            if (QUICK && p.level().getGameTime() % 25 == 0) { long t = p.level().getGameTime(); MC.execute(() -> Qa.photo(film + "_" + t)); }
            StyleBoss b = boss(p);
            if (b != null) {
                phases |= 1 << b.phase();
                MasterGoal m = b.mind();
                lively(b, m, p.level().getGameTime());
                if (m != null) SEEN.merge(m.artName().isEmpty() ? m.action : "art:" + m.artName(), 1, Integer::sum);
                if (life >= 0 && p.getHealth() < life) touched++;
                // Nobody falls in the film, but every wound stays visible for a while.
                if (p.getHealth() < 9) p.setHealth(26);
                life = p.getHealth();
            }
            return b != null && b.state() == StyleBoss.YIELDED || Mastery.ready(p, Mastery.active(p, STYLE));
        }), 1850);
        pause(110);
        run("cut", () -> { hands = null; Qa.cut(); rate(60); });
        run("verdict", () -> {
            System.out.println("FA-MASTER moves " + SEEN + " phases " + Integer.toBinaryString(phases) + " wounds " + touched);
            check(ask(p -> Mastery.ready(p, Mastery.active(p, STYLE))), "the victory counts");
            check(SEEN.keySet().stream().filter(s -> s.startsWith("art:")).count() >= (FULL ? 5 : 3), "the master uses its great moves: " + SEEN);
            check(SEEN.keySet().stream().filter(s -> !s.startsWith("art:")).count() >= 5, "and the style of a player: " + SEEN);
            System.out.println("FA-MASTER awakening " + wakeTook + " ticks, longest stand " + longest + " in " + stillest);
            check(wakeTook > 0 && wakeTook <= 15, "the awakening is short: " + wakeTook);
            check(longest <= 45, "the master never stands still: " + longest + " in " + stillest);
            check(touched >= 4, "the master is a danger");
            check((phases & 4) != 0 && (!FULL || (phases & 8) != 0), "every phase came: " + phases);
        });
    }
}
