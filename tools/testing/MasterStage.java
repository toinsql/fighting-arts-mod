package fightingarts;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.CompletionException;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** What the checks of the masters share: steps one after the other, a dojo in the flat world, and hands that play. */
final class MasterStage {
    static final Minecraft MC = Minecraft.getInstance();
    static final BlockPos MIDDLE = new BlockPos(0, -60, 0);
    /** FA_STYLE is made of words: a style, full, floodborn or the name of a mission, as in enxada_full or enxada_floodborn. */
    private static final String WORDS = System.getenv("FA_STYLE") == null ? "" : System.getenv("FA_STYLE");
    static final StyleId STYLE = java.util.Arrays.stream(StyleId.values()).filter(s -> word(s.id())).findFirst().orElse(StyleId.SANTORYU);
    static final boolean FULL = word("full");
    /** What is left of the words without the style. */
    static final String REST = WORDS.equals(STYLE.id()) ? "" : WORDS.startsWith(STYLE.id() + "_") ? WORDS.substring(STYLE.id().length() + 1) : WORDS;

    private static boolean word(String w) { return ("_" + WORDS + "_").contains("_" + w + "_"); }

    /** The mission that leads to this battle of the master. */
    static Masters.Mission battle(int form) {
        for (Masters.Mission m : Masters.missions(STYLE))
            if (m.trial() != null && m.trial().get("kind").getAsString().equals("boss") && (m.trial().has("form") ? m.trial().get("form").getAsInt() : 0) == form) return m;
        throw new AssertionError("FA-MASTER no battle of form " + form);
    }

    private record Step(String name, Runnable start, BooleanSupplier done, int limit) {}
    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static Step now;
    private static int age, ready;
    private static String title;
    /** Runs every tick of the client, for hands on the keys. */
    static Runnable hands;

    private MasterStage() {}

    static void install(String name, Runnable script) {
        title = name;
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (MC.level == null || MC.player == null || MC.getSingleplayerServer() == null || title == null) return;
            // A welcome page of another mod would hold the whole server.
            if (MC.screen != null && !MC.screen.getClass().getSimpleName().equals("MasterTalkScreen")) {
                System.out.println("FA-MASTER closes " + MC.screen.getClass().getName());
                MC.setScreen(null);
            }
            if (ready++ < 30) return;
            if (ready == 31) script.run();
            if (hands != null) hands.run();
            if (now == null) {
                now = STEPS.poll();
                age = 0;
                if (now == null) {
                    System.out.println("FA-REVIEW PASS " + title);
                    title = null;
                    MC.stop();
                    return;
                }
                System.out.println("FA-MASTER step " + now.name);
                now.start.run();
            }
            if (now.done.getAsBoolean()) now = null;
            else if (++age > now.limit) throw new AssertionError("FA-MASTER timeout in " + now.name + " after " + age + " ticks; " + state());
        });
    }

    private static String state() {
        return ask(p -> "life " + p.getHealth() + " at " + p.position() + " style " + StyleService.current(p) + " paused " + MC.isPaused() + " trial " + (MasterTrial.of(p) != null)
                + " talk " + MasterTalk.talking(p) + " boss " + (boss(p) == null ? "none" : boss(p).state() + "/" + boss(p).phase() + "/" + boss(p).getHealth()));
    }

    static void step(String name, Runnable start, BooleanSupplier done, int limit) { STEPS.add(new Step(name, start, done, limit)); }
    static void run(String name, Runnable start) { step(name, start, () -> true, 1); }
    static void pause(int ticks) { int[] left = {ticks}; step("wait " + ticks, () -> {}, () -> --left[0] < 0, ticks + 5); }

    static void check(boolean fine, String what) { if (!fine) throw new AssertionError("FA-MASTER " + what); }

    /** Asks the server and waits for the answer. */
    static <T> T ask(Function<ServerPlayer, T> work) {
        var server = MC.getSingleplayerServer();
        try {
            return server.submit(() -> work.apply(server.getPlayerList().getPlayers().getFirst())).join();
        } catch (CompletionException e) {
            throw new AssertionError("FA-MASTER " + e.getCause(), e.getCause());
        }
    }

    static void me(java.util.function.Consumer<ServerPlayer> work) { ask(p -> { work.accept(p); return 0; }); }
    static void rate(int perSecond) { me(p -> p.server.tickRateManager().setTickRate(perSecond)); }

    static StyleBoss boss(ServerPlayer p) { MasterTrial t = MasterTrial.of(p); return t == null ? null : t.boss(); }

    static StyleMaster master(ServerPlayer p) {
        var all = p.serverLevel().getEntitiesOfClass(StyleMaster.class, p.getBoundingBox().inflate(90));
        check(all.size() == 1, "one master in the dojo, found " + all.size());
        return all.getFirst();
    }

    static void kit(ServerPlayer p) {
        var kit = StyleWeapons.of(p);
        switch (STYLE) {
            case SANTORYU -> { for (int i = 0; i < 3; i++) kit.setItem(i, new ItemStack(Items.DIAMOND_SWORD)); }
            case ENXADA -> kit.setItem(0, new ItemStack(Items.IRON_HOE));
            case MATERIA -> { kit.setItem(0, MatterItems.blade()); kit.setItem(1, MatterItems.blade()); }
            case KUNGFU -> kit.setItem(0, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("fightingarts", "kungfu_scroll"))));
            case HIGHWOOD -> {
                kit.setItem(0, new ItemStack(Items.BOW));
                var bag = new ItemStack(Highwood.QUIVER.get());
                for (int i = 0; i < 6; i++) HighwoodQuiver.insert(bag, new ItemStack(Items.ARROW, 64));
                kit.setItem(1, bag);
            }
            case ESGRIMA -> kit.setItem(0, new ItemStack(Esgrima.CANE_SWORD.get()));
            case SAQUE -> kit.setItem(0, Saque.sample());
            case TEATRO -> kit.setItem(0, Teatro.sample());
            case FLOWERY -> kit.setItem(0, Flowery.sample());
            case DIABLE -> kit.setItem(0, Diable.sample());
            case NUNCHAKU -> kit.setItem(0, Nunchaku.sample());
            case BOXE -> kit.setItem(0, Boxe.sample());
            case PISTOLAS -> kit.setItem(0, Pistolas.sample());
            case BASTAO -> kit.setItem(0, Bastao.sample());
            case YOYO -> kit.setItem(0, Yoyo.sample());
        }
        p.getInventory().selected = 8;
    }

    static void build(long time) {
        run("options", () -> {
            MC.options.renderDistance().set(8);
            MC.options.hideGui = false;
            Mastery.BOSS_HEALTH.set(1.);
        });
        step("dojo", () -> me(p -> {
            p.serverLevel().setDayTime(time);
            p.serverLevel().setWeatherParameters(99999, 0, false, false);
            StyleWeapons.of(p).clearContent();
            Dojo.place(p.serverLevel(), STYLE, MIDDLE);
            p.teleportTo(p.serverLevel(), .5, -60, 8, 180, 0);
        }), () -> ask(p -> !p.serverLevel().getEntitiesOfClass(StyleMaster.class, p.getBoundingBox().inflate(90)).isEmpty()), 200);
        pause(60);
    }

    // ------------------------------------------------------------------ hands

    static void tap(KeyMapping key) { KeyMapping.click(key.getKey()); }
    static void face(Vec3 to) {
        Vec3 d = to.subtract(MC.player.getEyePosition());
        MC.player.setYRot((float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90);
        MC.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    private static int dashed, skilled, guardHeld;

    /** Plays with the keys as a person would: comes near, strikes, raises the blades late, jumps and steps aside. */
    static void fight() {
        StyleBoss boss = null;
        for (var e : MC.level.entitiesForRendering()) if (e instanceof StyleBoss b && b.isAlive()) boss = b;
        var o = MC.options;
        if (boss == null || fightingarts.client.MasterClient.staged() || boss.state() == StyleBoss.YIELDED || boss.state() == StyleBoss.WAITING) {
            for (var k : new KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyUse, o.keyJump, o.keyAttack}) k.setDown(false);
            return;
        }
        face(boss.position().add(0, Math.min(boss.getBbHeight() * .55, 1.7), 0));
        long time = MC.level.getGameTime();
        double d = MC.player.distanceTo(boss) - boss.getBbWidth() / 2;
        // Reads the blade a little late, like eyes do.
        long[] blow = ask(p -> {
            StyleBoss b = boss(p);
            MasterGoal m = b == null ? null : b.mind();
            if (m == null) return new long[]{99, 0};
            long left = m.cast != null ? m.hitAt - b.level().getGameTime() : 99;
            return new long[]{left, m.artName().isEmpty() ? 0 : 1};
        });
        boolean archer = STYLE == StyleId.HIGHWOOD, gun = STYLE == StyleId.PISTOLAS, near = d < (archer || gun ? 9 : 2.4), soon = blow[0] >= 0 && blow[0] <= 4 && d < 6;
        o.keyUp.setDown(!near && !soon);
        KeyMapping raise = archer ? java.util.Arrays.stream(o.keyMappings).filter(k -> k.getName().endsWith("highwood_guard")).findFirst().orElseThrow() : o.keyUse;
        raise.setDown(soon || guardHeld-- > 0);
        if (soon) guardHeld = 2;
        if (archer) {
            // Draws, lets go, and takes the next arrow.
            long pull = time % 26;
            o.keyDown.setDown(!soon && d < 4);
            o.keyAttack.setDown(!soon && pull < 18);
            if (pull == 22) tap(o.keyAttack);
        }
        if (gun) o.keyDown.setDown(!soon && d < 4);
        o.keyJump.setDown(blow[1] == 1 && time % 24 < 2);
        o.keyLeft.setDown(blow[1] == 1 && time / 40 % 2 == 0);
        o.keyRight.setDown(blow[1] == 1 && time / 40 % 2 == 1);
        if (soon) return;
        if (blow[1] == 1 && ++dashed % 34 == 0) me(p -> CombatDash.request(p, 0, MC.level.getGameTime() / 40 % 2 == 0 ? 1 : -1));
        if (!archer && near && time % 4 == 0) tap(o.keyAttack);
        if (d < (archer || gun ? 12 : 7) && ++skilled % 70 == 0) tap(o.keyHotbarSlots[skilled / 70 % 3]);
    }

    static LivingEntity local() { return MC.player; }
}
