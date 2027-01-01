package fightingarts;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Development only: a dedicated server and two connected games that fight each other with every style. */
@EventBusSubscriber(modid = FightingArts.MOD_ID)
final class Duo {
    static final String SIDE = System.getProperty("fa.duo", "");
    private static final StyleId[] STYLES = StyleId.values();
    private static final String[] PARTS = {"common", "awakened"};
    private static final int FIGHT = 200;
    private static int at = -1, part, t, entry, warm;
    private static final int[] hits = new int[2], inBox = new int[2];
    private static final float[] lost = new float[2];
    private static boolean done, opened;
    private static int problems;

    private Duo() {}

    static void kit(ServerPlayer p, StyleId style) {
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var kit = StyleWeapons.of(p);
        kit.clearContent();
        switch (style) {
            case SANTORYU -> { for (int i = 0; i < 3; i++) kit.setItem(i, new ItemStack(Items.IRON_SWORD)); }
            case ENXADA -> kit.setItem(0, new ItemStack(Items.IRON_HOE));
            case MATERIA -> { for (int i = 0; i < 2; i++) kit.setItem(i, new ItemStack(MatterItems.BLADE.get())); }
            case ESGRIMA -> kit.setItem(0, new ItemStack(Esgrima.CANE_SWORD.get()));
            case DIABLE -> kit.setItem(0, Diable.sample());
            case FLOWERY -> kit.setItem(0, Flowery.sample());
            case TEATRO -> kit.setItem(0, Teatro.sample());
            case SAQUE -> kit.setItem(0, Saque.sample());
            case KUNGFU -> kit.setItem(0, new ItemStack(KungFu.SCROLL.get()));
            case HIGHWOOD -> {
                kit.setItem(0, new ItemStack(Items.BOW));
                var bag = new ItemStack(Highwood.QUIVER.get());
                bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.ARROW, 64), new ItemStack(Items.ARROW, 64))));
                kit.setItem(1, bag);
            }
        }
    }

    private static boolean active(ServerPlayer p, StyleMode mode) {
        var s = StyleService.current(p);
        return s != null && s.phase().equals("ACTIVE") && s.mode() == mode;
    }

    private static void fail(String why) { problems++; System.out.println("FA-DUO FAIL " + why); }

    private static StyleId style(int who) { return STYLES[(at + who * 3) % STYLES.length]; }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post e) {
        if (!SIDE.equals("server") || done) return;
        var players = e.getServer().getPlayerList().getPlayers();
        if (players.size() < 2) {
            if (at >= 0) { fail("a player left at " + style(0) + " " + PARTS[part]); end(e.getServer()); }
            return;
        }
        ServerPlayer[] p = {e.getServer().getPlayerList().getPlayerByName("Ana"), e.getServer().getPlayerList().getPlayerByName("Bia")};
        if (at < 0) {
            if (++warm < 200) return;
            var w = p[0].serverLevel();
            w.setDayTime(6000);
            for (var x : p) x.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
            begin(p, 0);
            return;
        }
        t++;
        for (int i = 0; i < 2; i++) {
            p[i].setHealth(p[i].getMaxHealth());
            p[i].getFoodData().setFoodLevel(20);
            if (p[i].position().horizontalDistance() > 24 || p[i].getY() < -61 || p[i].getY() > -30) home(p[i], i);
        }
        StyleMode mode = part == 0 ? StyleMode.COMMON : StyleMode.AWAKENED;
        if (entry > 0) {
            if (active(p[0], mode) && active(p[1], mode)) { entry = 0; t = 0; return; }
            if (mode == StyleMode.AWAKENED && entry % 10 == 0) for (var x : p) if (active(x, StyleMode.COMMON)) { SantoryuSkills.debugFillAwakening(x); StyleService.toggle(x, StyleMode.AWAKENED); }
            if (++entry > 400) { fail(style(0) + "/" + style(1) + " never reached " + mode + ": " + StyleService.current(p[0]) + " " + StyleService.current(p[1])); entry = 0; t = 0; }
            return;
        }
        if (t % 60 == 0) for (var x : p) SantoryuSkills.debugReset(x);
        boolean flower = part == 1 && style(0) == StyleId.FLOWERY;
        if (flower && t == 20) opened = FloweryFountain.open(p[0], p[0].position().add(5, 0, 0));
        if (t < (flower ? 480 : FIGHT)) return;
        System.out.printf(Locale.ROOT, "FA-DUO %s x %s %s: Ana lost %.1f in %d hits, Bia lost %.1f in %d hits%n", style(0), style(1), PARTS[part], lost[0], hits[0], lost[1], hits[1]);
        if (hits[0] + hits[1] == 0) fail("nobody was hurt");
        if (flower) {
            System.out.println("FA-DUO fountain open " + opened + ", Ana hurt in her own turn " + inBox[0] + ", Bia hurt in the box " + inBox[1]);
            if (inBox[0] > 0) fail("who is in the box struck back");
            for (int i = 0; i < FloweryFountain.SEAL; i++) FloweryFountain.debugCrack(p[0]);
            System.out.println("FA-DUO fountain after the blows: turn " + FloweryFountain.turn(p[0]));
            if (FloweryFountain.turn(p[0]) != 0) fail("twelve blows do not close the fountain");
        }
        if (part == 0) {
            part = 1;
            clear();
            entry = 1;
            for (var x : p) { SantoryuSkills.debugFillAwakening(x); StyleService.toggle(x, StyleMode.AWAKENED); }
        } else if (at + 1 < STYLES.length) begin(p, at + 1);
        else { System.out.println(problems == 0 ? "FA-REVIEW PASS duo " + STYLES.length + " styles" : "FA-DUO total problems " + problems); end(e.getServer()); }
    }

    private static void clear() { t = 0; Arrays.fill(hits, 0); Arrays.fill(lost, 0); Arrays.fill(inBox, 0); }

    private static void home(ServerPlayer p, int who) { p.fallDistance = 0; p.connection.teleport(0, -60, who * 4, who * 180, 0); }

    private static void begin(ServerPlayer[] p, int n) {
        at = n;
        part = 0;
        clear();
        entry = 1;
        for (int i = 0; i < 2; i++) {
            if (StyleService.inAttackMode(p[i])) StyleWeapons.of(p[i]).clearContent();
        }
        var left = new java.util.ArrayList<net.minecraft.world.entity.Entity>();
        p[0].serverLevel().getAllEntities().forEach(left::add);
        for (var x : left) if (x != null && !(x instanceof ServerPlayer)) x.discard();
        p[0].server.tell(new net.minecraft.server.TickTask(p[0].server.getTickCount() + 30, () -> {
            for (int i = 0; i < 2; i++) { kit(p[i], style(i)); home(p[i], i); p[i].removeAllEffects(); }
        }));
        later = 60;
    }

    private static int later;

    @SubscribeEvent
    static void start(ServerTickEvent.Pre e) {
        if (!SIDE.equals("server") || done || later <= 0 || --later > 0) return;
        for (var x : e.getServer().getPlayerList().getPlayers()) if (!StyleService.inAttackMode(x)) StyleService.toggle(x, StyleMode.COMMON);
    }

    private static void end(net.minecraft.server.MinecraftServer server) { done = true; server.halt(false); }

    @SubscribeEvent
    static void out(PlayerEvent.PlayerLoggedOutEvent e) { if (SIDE.equals("server")) System.out.println("FA-DUO out " + e.getEntity().getScoreboardName()); }

    @SubscribeEvent
    static void hurt(LivingDamageEvent.Post e) {
        if (!SIDE.equals("server") || !(e.getEntity() instanceof ServerPlayer p) || !(e.getSource().getEntity() instanceof ServerPlayer)) return;
        int who = p.getScoreboardName().equals("Ana") ? 0 : 1;
        hits[who]++;
        lost[who] += e.getNewDamage();
        if (opened && p.server.getPlayerList().getPlayerByName("Ana") instanceof ServerPlayer ana && FloweryFountain.turn(ana) == FloweryFountain.HIS) inBox[who]++;
    }
}
