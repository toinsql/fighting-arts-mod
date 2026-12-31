package fightingarts;

import com.mojang.authlib.GameProfile;
import fightingarts.client.EsgrimaClient;
import fightingarts.client.SlowView;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** The sheath, the costs, the blows and above all the silence: who crawls, who walks, who bleeds, and that it always ends. */
final class EsgrimaCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Vec3 BASE = new Vec3(411.5, 105, -290.5);
    private record Step(int after, String name, Consumer<ServerPlayer> act) {}
    private static final List<Step> STEPS = new ArrayList<>();
    private static volatile boolean ready, done, sawBlue, sawFree;
    private static ServerPlayer actor;
    private static int at, left;
    private static net.minecraft.world.entity.Mob target, other;
    private static float health;
    private static long mark;
    private static double height;
    private static UUID stranger;
    private static boolean reported;

    private static void then(int wait, String name, Consumer<ServerPlayer> act) { STEPS.add(new Step(wait, name, act)); }

    private static void require(boolean ok, String what) {
        if (!ok) throw new AssertionError("FA-ESGRIMA FAIL " + what);
    }

    private static void near(double expected, double actual, String what) {
        require(Math.abs(expected - actual) < .02, what + ": expected " + expected + " got " + actual);
    }

    /** Somebody who walks up and hits back. */
    /** Every blow of a route with its place, so that a lost one can be explained. */
    private static void traced(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (event.getEntity() == target && target instanceof net.minecraft.world.entity.monster.Husk)
            System.out.println(String.format(java.util.Locale.ROOT, "[QA] blow %d %s %.1f at %s", target.level().getGameTime() % 1000, event.getSource().getMsgId(), event.getNewDamage(), target.position().subtract(BASE)));
    }

    private static void rival(ServerPlayer p, double z) {
        fresh(p, z);
        target.discard();
        other.discard();
        var foe = EntityType.HUSK.create(p.serverLevel());
        foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        foe.setHealth(500);
        foe.setPos(BASE.add(0, 0, z));
        foe.setYRot(180);
        foe.setTarget(p);
        MobStyles.assign(foe, null); // one husk in eight is born with a style and would fight back
        p.serverLevel().addFreshEntity(foe);
        target = foe;
        health = 500;
        SantoryuSkills.debugReset(p);
    }

    private static void press(ServerPlayer p, int key) { EsgrimaSkills.input(p, key); }

    /** What a route took, in swords (the armour of the foe keeps a little), and that the other one is free again afterwards. */
    private static void route(ServerPlayer p, double least, String name) {
        double took = (health - target.getHealth()) / power(p);
        System.out.println(String.format(java.util.Locale.ROOT, "[QA] route %s: %.2f swords, %.1f damage, %d energy left, own health %.1f", name, took, took * power(p), SantoryuSkills.energy(p), p.getHealth()));
        System.out.println("[QA] foe at " + target.position().subtract(BASE) + " fencer at " + p.position().subtract(BASE) + " looks " + p.getYRot());
        require(took >= least * .95, name + " took " + took + " swords, at least " + least);
    }

    private static void home(ServerPlayer p) {
        p.connection.teleport(BASE.x, BASE.y, BASE.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
    }

    private static Cow cow(ServerPlayer p, double x, double z) {
        var cow = EntityType.COW.create(p.serverLevel());
        cow.setNoAi(true);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        cow.setHealth(500);
        cow.setPos(BASE.add(x, 0, z));
        p.serverLevel().addFreshEntity(cow);
        return cow;
    }

    private static void fresh(ServerPlayer p, double distance) {
        home(p);
        EsgrimaSkills.reset(p);
        SantoryuSkills.debugReset(p);
        p.removeAllEffects();
        if (target != null) target.discard();
        if (other != null) other.discard();
        target = cow(p, 0, distance);
        other = cow(p, 4.5, distance);
        health = 500;
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    private static void lost(double amount, String what) { near(amount, health - target.getHealth(), what); }

    private static void cost(ServerPlayer p, int key) {
        int before = SantoryuSkills.energy(p);
        EsgrimaSkills.input(p, key);
        require(before - SantoryuSkills.energy(p) == Esgrima.move(key).energy(), "cost of " + key + ": " + (before - SantoryuSkills.energy(p)));
    }

    static void install() {
        script();
        FixtureCommands.prepareAfterClearingKit(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            for (var b : BlockPos.betweenClosed(396, 104, -306, 428, 122, -262))
                p.level().setBlockAndUpdate(b, b.getY() == 104 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
            home(p);
            require(Esgrima.blade(new ItemStack(Esgrima.CANE_SWORD.get())), "the cane sword is a blade");
            require(Esgrima.blade(new ItemStack(Items.IRON_SWORD)), "a plain sword is light enough");
            require(!Esgrima.blade(new ItemStack(MatterItems.BLADE.get())) && !Esgrima.blade(new ItemStack(Items.IRON_AXE)), "no axe and no matter");
            var slots = StyleWeapons.of(p);
            require(new StyleWeaponSlot(p, 0).mayPlace(new ItemStack(Esgrima.CANE_SWORD.get())), "slot");
            slots.setItem(0, new ItemStack(Esgrima.CANE_SWORD.get()));
            require(StyleService.hasKit(p) && StyleService.equippedStyle(p) == StyleId.ESGRIMA, "one sword is the style");
            for (int i = 1; i < 3; i++) slots.setItem(i, new ItemStack(Items.IRON_SWORD));
            require(StyleService.equippedStyle(p) == StyleId.SANTORYU, "three swords stay Santoryu");
            for (int i = 1; i < 3; i++) slots.setItem(i, ItemStack.EMPTY);
            actor = p;
            left = 40;
        });
        NeoForge.EVENT_BUS.addListener(EsgrimaCheck::traced);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (actor == null || !ready || done) return;
            // A death or a dimension gives the player a new body.
            actor = e.getServer().getPlayerList().getPlayer(actor.getUUID());
            if (actor == null || --left > 0) return;
            Step step = STEPS.get(at);
            System.out.println("[QA] esgrima " + step.name);
            step.act.accept(actor);
            if (++at == STEPS.size()) done = true;
            else left = STEPS.get(at).after;
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (MC.player == null) return;
            MC.options.pauseOnLostFocus = false;
            if (MC.player.tickCount >= 10 && MC.screen == null) ready = true;
            if (MC.screen != null && !MC.player.isDeadOrDying()) MC.setScreen(null);
            if (SlowView.slowed()) sawBlue = true;
            if (EsgrimaClient.walksOnly() && !SlowView.slowed()) sawFree = true;
            if (done && !reported) {
                reported = true;
                require(sawFree, "the bearer is free on the client");
                require(sawBlue, "the client crawls in the silence of somebody else");
                System.out.println("FA-REVIEW PASS Esgrima " + STEPS.size() + " steps");
                MC.stop();
            }
        });
    }

    private static void script() {
        then(1, "simple mode", p -> StyleService.toggle(p, StyleMode.SIMPLE));
        then(40, "only the leap in simple mode", p -> {
            var s = StyleService.current(p);
            require(s.style() == StyleId.ESGRIMA && s.phase().equals("ACTIVE") && s.swords().size() == 1, "simple " + s);
            fresh(p, 2.2);
            EsgrimaSkills.input(p, Esgrima.PIERCE);
            require(!EsgrimaSkills.busy(p), "simple gate");
            StyleService.attack(p, false);
        });
        then(4, "first thrust", p -> lost(power(p) * .85, "thrust"));
        then(30, "common mode", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(60, "upgrade", p -> {
            require(StyleService.current(p).mode() == StyleMode.COMMON && StyleService.current(p).phase().equals("ACTIVE"), "common");
            fresh(p, 2.2);
            StyleService.attack(p, false);
        });
        then(10, "second blow", p -> StyleService.attack(p, false));
        then(11, "third blow", p -> { require(StyleService.current(p).combo() == 2, "second blow"); StyleService.attack(p, false); });
        then(11, "before the click", p -> lost(power(p) * (.85 + .95 + 1.5), "combo without the notes"));
        then(5, "the click opens the notes", p -> lost(power(p) * (.85 + .95 + 1.5 + Esgrima.NOTE_POWER * 5), "combo with the notes"));

        // ---- the sheath
        then(20, "throw", p -> { fresh(p, 7); cost(p, Esgrima.THROW); });
        then(16, "it hits and stays there", p -> {
            lost(power(p) * Esgrima.THROW_POWER[0], "throw");
            var s = EsgrimaSkills.peek(p);
            require(s.sheath() == Esgrima.Sheath.DROPPED && Math.abs(s.at().y - BASE.y) < .1, "on the ground " + s);
            EsgrimaSkills.input(p, Esgrima.THROW);
            require(EsgrimaSkills.peek(p).sheath() == Esgrima.Sheath.DROPPED, "no second throw");
        });
        then(60, "it waits for its owner", p -> {
            require(EsgrimaSkills.peek(p).sheath() == Esgrima.Sheath.DROPPED, "still there");
            health = target.getHealth();
            Vec3 at = EsgrimaSkills.peek(p).at();
            p.connection.teleport(at.x, BASE.y, at.z - .8, 0, 0);
        });
        then(4, "fetched", p -> {
            require(EsgrimaSkills.peek(p).sheath() == Esgrima.Sheath.WORN, "fetched");
            require(target.getHealth() < health, "the click of the return opens the note");
        });

        // ---- the other common moves
        then(20, "pierce", p -> { fresh(p, 5); cost(p, Esgrima.PIERCE); });
        then(10, "the circle waits", p -> lost(0, "too early"));
        then(4, "pierced", p -> { lost(power(p) * Esgrima.PIERCE_POWER[0], "pierce"); require(other.getHealth() == 500, "only the line"); });
        then(20, "cut", p -> { fresh(p, 9); cost(p, Esgrima.CUT); });
        then(18, "it flies far", p -> lost(power(p) * Esgrima.CUT_POWER[0], "cut"));
        then(20, "leap", p -> { fresh(p, 6); p.setXRot(-4); height = p.getY(); cost(p, Esgrima.LEAP); });
        then(12, "high", p -> { require(p.getY() > BASE.y + 5, "height " + (p.getY() - BASE.y)); StyleService.attack(p, false); });
        then(24, "landed on the point", p -> {
            require(p.onGround() && p.getY() < BASE.y + .1 && p.getHealth() == p.getMaxHealth(), "no fall damage " + p.position());
            require(!EsgrimaSkills.busy(p), "over");
        });

        // ---- chains of the common mode against somebody who fights back
        then(20, "miss", p -> { fresh(p, 5); target.discard(); other.discard(); cost(p, Esgrima.PIERCE); });
        then(15, "a miss cannot be left", p -> { press(p, Esgrima.CUT); require(EsgrimaSkills.peek(p).action() == Esgrima.PIERCE, "the miss runs to its end"); });
        then(9, "the early key waited", p -> require(EsgrimaSkills.peek(p).action() == Esgrima.CUT, "the key that waited"));
        then(30, "route a", p -> { rival(p, 2.3); StyleService.attack(p, false); });
        then(9, "a2", p -> StyleService.attack(p, false));
        then(3, "a3", p -> press(p, Esgrima.THROW));
        then(6, "a4", p -> press(p, Esgrima.PIERCE));
        then(18, "a end", p -> route(p, .85 + .95 + 1.8 + 4 * .88, "blow, blow, sheath, circle"));
        then(20, "route b", p -> { rival(p, 5); press(p, Esgrima.CUT); });
        then(4, "b2", p -> press(p, Esgrima.PIERCE));
        then(22, "b end", p -> route(p, 2.6 + 4 * .88, "mist, circle"));
        then(20, "b free", p -> require(!SantoryuSkills.stunned(target), "free again"));

        // ---- awakened
        then(10, "awakening", p -> { fresh(p, 3); SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(120, "requiem", p -> {
            require(StyleService.current(p).mode() == StyleMode.AWAKENED && StyleService.current(p).phase().equals("ACTIVE"), "awakened " + StyleService.current(p));
            fresh(p, 4);
            cost(p, Esgrima.REQUIEM);
        });
        then(11, "the giant lifts its blade", p -> lost(0, "not yet"));
        then(4, "first sweep", p -> { lost(power(p) * Esgrima.REQUIEM_POWER[0], "first sweep"); require(other.getHealth() < 500, "both are in the sweep"); });
        then(22, "all three", p -> {
            lost(power(p) * (Esgrima.REQUIEM_POWER[0] + Esgrima.REQUIEM_POWER[1] + Esgrima.REQUIEM_POWER[2]), "the giant");
            require(SantoryuSkills.energy(p) < 160, "a crowd does not pay for the giant: " + SantoryuSkills.energy(p));
        });

        // ---- awakened chains
        then(30, "route c", p -> { rival(p, 3); press(p, Esgrima.THROW); });
        then(5, "c2", p -> press(p, Esgrima.PIERCE));
        then(12, "c3", p -> press(p, Esgrima.THROW));
        then(14, "c end", p -> route(p, 2.6 + 5.5 * .88, "sheath, circle, back to the sheath"));
        then(30, "route d", p -> { rival(p, 4); press(p, Esgrima.CUT); });
        then(8, "d2", p -> press(p, Esgrima.REQUIEM));
        then(38, "d3", p -> press(p, Esgrima.PIERCE));
        then(22, "d end", p -> route(p, 1.8 + (2 + 2.2 + 4) * .88 + 5.5 * .76, "mist, giant, circle"));
        then(26, "d free", p -> require(!SantoryuSkills.stunned(target), "free again"));
        then(20, "lullaby", p -> { fresh(p, 4); target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(150); target.setHealth(150); cost(p, Esgrima.LULLABY); });
        then(36, "asleep", p -> require(SantoryuSkills.stunned(target) && !SantoryuSkills.stunned(other), "sleep, and giants only get slow"));

        // ---- the silence
        then(30, "hush", p -> { fresh(p, 2.4); cost(p, Esgrima.HUSH); });
        then(13, "who crawls", p -> {
            require(SlowField.slowed(target) && SlowField.slowed(other), "both inside");
            require(!SlowField.slowed(p) && EsgrimaSkills.walksOnly(p), "the bearer does not");
            var far = cow(p, 0, 26);
            require(!SlowField.slowed(far), "nobody outside");
            far.discard();
            mark = target.tickCount;
        });
        then(60, "one tick out of six", p -> {
            long lived = target.tickCount - mark;
            require(lived >= 9 && lived <= 11, "lived " + lived + " of 60 ticks");
            p.setSprinting(true);
            StyleService.attack(p, false);
        });
        then(8, "only chosen", p -> {
            require(!p.isSprinting(), "walks only");
            lost(0, "nothing is felt yet");
            require(EsgrimaSkills.chosen(p).containsKey(target) && !EsgrimaSkills.chosen(p).containsKey(other), "the bearer chooses");
        });
        then(4, "seventh key again", p -> EsgrimaSkills.input(p, Esgrima.HUSH));
        then(Esgrima.FINALE_CLICK - 2, "the sheath is not shut", p -> { lost(0, "too early"); require(SlowField.slowed(target), "still slow"); });
        then(5, "click", p -> {
            lost(power(p) * Esgrima.hushPower(1), "the finale for one blow");
            require(other.getHealth() == 500, "the other one feels nothing");
            require(target.hasEffect(Esgrima.BLEEDING) && target.hasEffect(Esgrima.BLURRED) && !other.hasEffect(Esgrima.BLURRED), "marks");
            require(!SlowField.slowed(target) && SlowField.fields(false).isEmpty(), "the time is back");
            require(p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED), "fast feet");
        });
        then(45, "bleeding", p -> require(health - target.getHealth() > power(p) * Esgrima.hushPower(1) + 5, "bleeds"));

        // It also ends by itself.
        then(80, "hush again", p -> { fresh(p, 2.4); EsgrimaSkills.input(p, Esgrima.HUSH); });
        then(40, "choose", p -> StyleService.attack(p, false));
        then(8, "chosen", p -> require(EsgrimaSkills.chosen(p).containsKey(target), "chosen in the second one"));
        then(Esgrima.HUSH_TICKS + Esgrima.FINALE_CLICK - 26, "ended alone", p -> {
            lost(power(p) * Esgrima.hushPower(1), "own end");
            require(SlowField.fields(false).isEmpty(), "own end");
        });

        // Two bearers at once.
        then(80, "two silences", p -> {
            fresh(p, 2.4);
            var guest = new FakePlayer(p.serverLevel(), new GameProfile(UUID.randomUUID(), "SecondBearer"));
            guest.setPos(BASE.add(2, 0, 0));
            stranger = guest.getUUID();
            SlowField.open(new SlowField.Field(stranger, p.level().dimension(), BASE.add(1, 1, 0), Esgrima.HUSH_RADIUS, p.level().getGameTime() + 400));
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new Esgrima.Area(stranger, BASE.add(1, 1, 0), p.level().getGameTime(), p.level().getGameTime() + 400));
            require(SlowField.slowed(p) && !SlowField.slowed(guest), "the first one is free, the second not yet");
            EsgrimaSkills.input(p, Esgrima.HUSH);
            require(!EsgrimaSkills.walksOnly(p) && !EsgrimaSkills.busy(p), "who crawls cannot answer");
            SlowField.close(stranger);
            EsgrimaSkills.input(p, Esgrima.HUSH);
        });
        then(13, "both free", p -> {
            SlowField.open(new SlowField.Field(stranger, p.level().dimension(), BASE.add(1, 1, 0), Esgrima.HUSH_RADIUS, p.level().getGameTime() + 400));
            require(!SlowField.slowed(p), "two bearers");
            require(SlowField.slowed(target), "the others crawl once");
            mark = target.tickCount;
        });
        then(60, "no double pace", p -> {
            long lived = target.tickCount - mark;
            require(lived >= 9 && lived <= 11, "lived " + lived + " of 60 ticks in two silences");
            EsgrimaSkills.input(p, Esgrima.HUSH);
        });
        then(Esgrima.FINALE_CLICK + 4, "the first to end crawls", p -> {
            require(SlowField.slowed(p), "in the silence that is left");
            SlowField.close(stranger);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new Esgrima.Area(stranger, BASE, p.level().getGameTime(), -1));
            require(!SlowField.slowed(p), "nobody is stuck");
        });

        // The ways to lose it.
        then(60, "leave the style", p -> { fresh(p, 2.4); EsgrimaSkills.input(p, Esgrima.HUSH); });
        then(20, "without the sword", p -> { require(!SlowField.fields(false).isEmpty(), "open"); StyleWeapons.of(p).setItem(0, ItemStack.EMPTY); });
        then(6, "closed", p -> {
            require(SlowField.fields(false).isEmpty() && !SlowField.slowed(target), "taken sword");
            StyleWeapons.of(p).setItem(0, new ItemStack(Esgrima.CANE_SWORD.get()));
        });
        then(20, "back", p -> StyleService.toggle(p, StyleMode.COMMON));
        then(100, "awakened again", p -> { SantoryuSkills.debugFillAwakening(p); StyleService.toggle(p, StyleMode.AWAKENED); });
        then(120, "hush and death", p -> {
            fresh(p, 2.4);
            p.level().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(true, p.getServer());
            p.level().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DO_IMMEDIATE_RESPAWN).set(true, p.getServer());
            EsgrimaSkills.input(p, Esgrima.HUSH);
        });
        then(20, "die", p -> { require(!SlowField.fields(false).isEmpty(), "open"); p.hurt(p.damageSources().genericKill(), 1000); });
        then(4, "death", p -> require(SlowField.fields(false).isEmpty() && !SlowField.slowed(target), "death closes it"));
        then(60, "alive", p -> require(p.isAlive() && !SlowField.slowed(p), "respawned"));
    }
}
