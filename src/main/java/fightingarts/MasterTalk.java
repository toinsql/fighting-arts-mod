package fightingarts;

import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What a master says. The words come from the data, the order of the talk is the same for all. */
public final class MasterTalk {
    private static final class Talk {
        final StyleMaster master;
        final Deque<String> lines = new ArrayDeque<>();
        List<MasterNetwork.Choice> end = List.of();
        final Map<String, Runnable> acts = new HashMap<>();
        Runnable after;
        int wait;
        boolean silent;
        Talk(StyleMaster master) { this.master = master; }
    }

    private static final Map<UUID, Talk> TALKS = new HashMap<>();
    private static final int BOW = 34, GIVE = 46, DEMO = 74;

    private MasterTalk() {}

    static boolean talking(ServerPlayer player) { return TALKS.containsKey(player.getUUID()); }

    static void open(ServerPlayer player, StyleMaster master) {
        StyleId style = master.style();
        if (!Masters.exists(style)) {
            player.displayClientMessage(Component.translatable("message.fightingarts.master.silent"), true);
            return;
        }
        if (talking(player) || MasterTrial.of(player) != null) return;
        if (MasterTrial.at(master) != null) {
            player.displayClientMessage(Component.translatable("message.fightingarts.master.busy"), true);
            return;
        }
        StyleState state = StyleService.current(player);
        if (state != null && !state.phase().equals("ACTIVE") && !state.phase().equals("OFF")) return;
        Talk talk = new Talk(master);
        TALKS.put(player.getUUID(), talk);
        master.talking(player);
        player.setDeltaMovement(0, player.getDeltaMovement().y, 0);
        talk.silent = true;
        talk.wait = BOW;
        MasterNetwork.scene(MasterNetwork.Scene.Kind.BOW, master, player, BOW, ItemStack.EMPTY, master.position());
        talk.after = () -> home(player, talk);
    }

    private static String any(ServerPlayer player, List<String> lines) { return lines.isEmpty() ? "..." : lines.get(player.getRandom().nextInt(lines.size())); }

    /** The first page of every talk. */
    private static void home(ServerPlayer player, Talk talk) {
        StyleId style = talk.master.style();
        Masters.Master who = Masters.of(style);
        Masters.Mission active = Mastery.active(player, style), next = Mastery.next(player, style);
        if (active != null && Mastery.ready(player, active)) { reward(player, talk, active); return; }
        List<MasterNetwork.Choice> choices = new ArrayList<>();
        talk.acts.clear();
        String line;
        if (active != null) {
            line = active.remind().isEmpty() ? any(player, who.between()) : active.remind();
            if (active.trial() != null) add(talk, choices, "fight", Component.translatable(active.bossFight() ? "gui.fightingarts.master.say.duel" : "gui.fightingarts.master.say.trial"),
                    active.icon(), () -> fight(player, talk, active, false));
            add(talk, choices, "again", Component.translatable("gui.fightingarts.master.say.again"), Items.WRITABLE_BOOK, () -> speak(player, talk, active.offer(), () -> home(player, talk)));
        } else if (next != null) {
            boolean first = Masters.missions(style).getFirst() == next;
            line = any(player, first ? who.greeting() : who.between());
            add(talk, choices, "learn", Component.translatable(first ? "gui.fightingarts.master.say.first" : "gui.fightingarts.master.say.next"), next.icon(), () -> offer(player, talk, next));
        } else {
            line = any(player, who.mastered());
            for (Masters.Mission m : Masters.missions(style)) if (m.bossFight())
                add(talk, choices, "re_" + m.id(), Component.translatable("gui.fightingarts.master.say.rematch", m.name()), m.icon(), () -> fight(player, talk, m, true));
        }
        int n = 0;
        for (Masters.Story story : who.stories()) {
            if (choices.size() >= 5) break;
            add(talk, choices, "story" + n++, Component.translatable(story.ask()), Items.PAPER, () -> speak(player, talk, story.lines(), () -> home(player, talk)));
        }
        add(talk, choices, "fim", Component.translatable("gui.fightingarts.master.say.bye"), Items.OAK_DOOR, () -> close(player));
        say(player, talk, line, choices);
    }

    private static void add(Talk talk, List<MasterNetwork.Choice> choices, String id, Component label, Item icon, Runnable act) {
        choices.add(new MasterNetwork.Choice(id, label, new ItemStack(icon)));
        talk.acts.put(id, act);
    }

    private static void offer(ServerPlayer player, Talk talk, Masters.Mission m) {
        List<MasterNetwork.Choice> choices = new ArrayList<>();
        talk.acts.clear();
        add(talk, choices, "yes", Component.translatable("gui.fightingarts.master.say.accept"), m.icon(), () -> {
            Mastery.accept(player, m);
            if (Mastery.ready(player, m)) home(player, talk);
            else if (m.trial() != null && m.objectives().stream().allMatch(o -> o.type().equals("trial"))) home(player, talk);
            else close(player);
        });
        add(talk, choices, "no", Component.translatable("gui.fightingarts.master.say.later"), Items.OAK_DOOR, () -> close(player));
        pages(player, talk, m.offer(), choices);
    }

    /** Lines one after the other, and the answers only under the last. */
    private static void pages(ServerPlayer player, Talk talk, List<String> lines, List<MasterNetwork.Choice> end) {
        talk.lines.clear();
        talk.lines.addAll(lines.isEmpty() ? List.of("...") : lines);
        talk.end = end;
        page(player, talk);
    }

    private static void page(ServerPlayer player, Talk talk) {
        String line = talk.lines.poll();
        if (line == null) return;
        talk.acts.remove("next");
        if (talk.lines.isEmpty()) { say(player, talk, line, talk.end); return; }
        talk.acts.put("next", () -> page(player, talk));
        say(player, talk, line, List.of(new MasterNetwork.Choice("next", Component.translatable("gui.fightingarts.master.say.more"), new ItemStack(Items.FEATHER))));
    }

    private static void speak(ServerPlayer player, Talk talk, List<String> lines, Runnable then) {
        talk.acts.clear();
        talk.acts.put("then", then);
        pages(player, talk, lines, List.of(new MasterNetwork.Choice("then", Component.translatable("gui.fightingarts.master.say.understood"), new ItemStack(Items.FEATHER))));
    }

    private static void say(ServerPlayer player, Talk talk, String line, List<MasterNetwork.Choice> choices) {
        Masters.Master who = Masters.of(talk.master.style());
        MasterNetwork.send(player, new MasterNetwork.Say(talk.master.getId(), Component.translatable(who.name()), Component.translatable(who.title()),
                Component.translatable(line, player.getDisplayName()), who.voice(), List.copyOf(choices)));
    }

    private static void fight(ServerPlayer player, Talk talk, Masters.Mission m, boolean rematch) {
        StyleId style = talk.master.style();
        if (!StyleService.validKit(player, style) || StyleService.equippedStyle(player) != style) {
            speak(player, talk, List.of("gui.fightingarts.master.say.unarmed"), () -> close(player));
            return;
        }
        StyleMaster master = talk.master;
        close(player);
        MasterTrial.begin(player, master, m, rematch);
    }

    /** Words, then the hand-over between two people, then the technique is shown once. */
    private static void reward(ServerPlayer player, Talk talk, Masters.Mission m) {
        speak(player, talk, m.complete(), () -> {
            MasterNetwork.send(player, MasterNetwork.Say.end());
            talk.silent = true;
            talk.wait = GIVE;
            MasterNetwork.scene(MasterNetwork.Scene.Kind.GIVE, talk.master, player, GIVE, new ItemStack(m.icon()), talk.master.position());
            talk.after = () -> {
                Mastery.finish(player, m);
                if (m.demo().isEmpty()) { close(player); return; }
                talk.wait = DEMO;
                talk.silent = true;
                MasterNetwork.scene(MasterNetwork.Scene.Kind.DEMO, talk.master, player, DEMO, ItemStack.EMPTY, talk.master.position());
                MasterDemo.show(talk.master, m.demo());
                talk.after = () -> close(player);
            };
        });
    }

    static boolean offers(ServerPlayer player, String id) {
        Talk talk = TALKS.get(player.getUUID());
        return talk != null && !talk.silent && talk.acts.containsKey(id);
    }

    static void pick(ServerPlayer player, String id) {
        Talk talk = TALKS.get(player.getUUID());
        if (talk == null || talk.silent) return;
        if (id.equals("fim")) { close(player); return; }
        Runnable act = talk.acts.get(id);
        if (act != null) act.run();
    }

    static void close(ServerPlayer player) {
        Talk talk = TALKS.remove(player.getUUID());
        if (talk == null) return;
        talk.master.talking(null);
        MasterNetwork.send(player, MasterNetwork.Say.end());
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Talk talk = TALKS.get(player.getUUID());
        if (talk == null) return;
        if (!player.isAlive() || talk.master.isRemoved() || talk.master.level() != player.level() || player.distanceTo(talk.master) > 9) {
            close(player);
            return;
        }
        if (talk.silent && --talk.wait <= 0) {
            talk.silent = false;
            Runnable after = talk.after;
            talk.after = null;
            if (after != null) after.run();
        }
    }

    /** What a master shows after a lesson never harms anybody. */
    @SubscribeEvent public static void shown(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) { if (e.getSource().getEntity() instanceof StyleMaster || e.getSource().getDirectEntity() instanceof StyleMaster) e.setCanceled(true); }
    @SubscribeEvent public static void hurt(LivingDamageEvent.Post e) { if (e.getNewDamage() > 0 && e.getEntity() instanceof ServerPlayer p) close(p); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) close(p); }
}
