package fightingarts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Development only: the time of every drawing of the same fight, to compare two versions on one machine. */
final class PesoCheck {
    private static final String[] STYLES = {"santoryu", "kungfu"};
    private static final String[] PARTS = {"parado", "comum", "desperto"};
    private static int style = -1, part, beat;
    private static long began, last;
    private static volatile boolean fight, end;
    private static volatile int ask;
    private static final List<Long> FRAMES = new ArrayList<>();

    private PesoCheck() {}

    static void install() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(PesoCheck::server);
        bus.addListener(PesoCheck::client);
        bus.addListener(PesoCheck::frame);
    }

    private static void frame(RenderFrameEvent.Post e) {
        var mc = Minecraft.getInstance();
        long now = System.nanoTime();
        if (mc.level == null || mc.player == null || end) return;
        if (began == 0) { began = now; return; }
        long age = (now - began) / 1_000_000;
        if (style < 0) { if (age > 60_000) next(now); return; }
        if (last != 0 && age > 6000) FRAMES.add(now - last);
        last = now;
        if (age < (part == 0 ? 16_000 : 36_000)) return;
        Collections.sort(FRAMES);
        double sum = 0;
        for (long f : FRAMES) sum += f / 1e6;
        int n = FRAMES.size();
        System.out.printf(Locale.ROOT, "FA-PESO %s %s: %.1f fps, quadro medio %.1f ms, mediana %.1f, p95 %.1f, pior %.0f, tick %.1f ms%n", STYLES[style], PARTS[part], n * 1000 / sum, sum / n,
                FRAMES.get(n / 2) / 1e6, FRAMES.get(n * 95 / 100) / 1e6, FRAMES.get(n - 1) / 1e6, mc.getSingleplayerServer().getCurrentSmoothedTickTime());
        next(now);
    }

    private static void next(long now) {
        if (style < 0) { style = 0; part = 0; }
        else if (++part == PARTS.length) { part = 0; style++; }
        FRAMES.clear();
        began = now;
        last = 0;
        beat = 0;
        if (style == STYLES.length) { end = true; System.out.println("FA-REVIEW PASS peso"); return; }
        fight = part > 0;
        ask = 1 + part;
    }

    private static void server(ServerTickEvent.Post e) {
        var players = e.getServer().getPlayerList().getPlayers();
        if (players.isEmpty() || style < 0 || end) return;
        ServerPlayer p = players.getFirst();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        if (p.position().horizontalDistance() > 6) p.connection.teleport(0, -60, 0, 0, 5);
        int a = ask;
        ask = 0;
        if (a == 1) {
            p.serverLevel().setDayTime(6000);
            for (var x : p.serverLevel().getAllEntities()) if (x != null && !(x instanceof ServerPlayer)) x.discard();
            p.getInventory().clearContent();
            p.getInventory().selected = 8;
            var kit = StyleWeapons.of(p);
            kit.clearContent();
            e.getServer().tell(new net.minecraft.server.TickTask(0, () -> {}));
            if (STYLES[style].equals("santoryu")) for (int i = 0; i < 3; i++) kit.setItem(i, new ItemStack(Items.IRON_SWORD));
            else kit.setItem(0, new ItemStack(KungFu.SCROLL.get()));
            for (int i = 0; i < 6; i++) {
                var mob = EntityType.HUSK.create(p.serverLevel());
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
                mob.setHealth(1000);
                mob.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0);
                mob.moveTo((i % 3 - 1) * 1.6, -60, 3 + i / 3 * 1.5, 180, 0);
                p.serverLevel().addFreshEntity(mob);
            }
            p.connection.teleport(0, -60, 0, 0, 5);
        }
        if (a == 2 || a == 1 && !StyleService.inAttackMode(p)) want = StyleMode.COMMON;
        if (a == 3) want = StyleMode.AWAKENED;
        if (e.getServer().getTickCount() % 20 == 0) {
            var s = StyleService.current(p);
            if (want != null && (s == null || s.phase().equals("ACTIVE") && s.mode() != want)) {
                if (want == StyleMode.AWAKENED) SantoryuSkills.debugFillAwakening(p);
                StyleService.toggle(p, want);
            }
            if (e.getServer().getTickCount() % 100 == 0) SantoryuSkills.debugReset(p);
        }
    }

    private static StyleMode want;

    private static void client(ClientTickEvent.Pre e) {
        var mc = Minecraft.getInstance();
        if (end) { mc.stop(); return; }
        if (mc.player == null) return;
        mc.options.pauseOnLostFocus = false;
        if (mc.screen != null) mc.setScreen(null);
        for (KeyMapping k : mc.options.keyMappings) if (k.isDown()) k.setDown(false);
        if (!fight) return;
        mc.player.setYRot(0);
        mc.player.setXRot(8);
        beat++;
        if (beat % 5 == 0) tap(mc.options.keyAttack);
        if (beat % 30 == 0) tap(mc.options.keyHotbarSlots[beat / 30 % 3]);
    }

    private static void tap(KeyMapping k) { k.setDown(true); KeyMapping.click(k.getKey()); }
}
