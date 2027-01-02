package fightingarts;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * What a player has learnt. Each part of a style is its own token: simple, common, awakened, guard and skill1 to skill7.
 * Styles without a master, and worlds where the config says so, stay open as they always were.
 */
public final class Mastery {
    private static final ModConfigSpec.Builder CONFIG = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue REQUIRED = CONFIG.comment("Styles that have a master must be learnt from that master, mission by mission.")
            .define("learnFromMasters", true);
    static final ModConfigSpec.DoubleValue BOSS_HEALTH = CONFIG.defineInRange("bossHealth", 1., .1, 20);
    static final ModConfigSpec.DoubleValue BOSS_DAMAGE = CONFIG.defineInRange("bossDamage", 1., .1, 20);
    static final ModConfigSpec.BooleanValue SPARE = CONFIG.comment("Falling in a trial of a master ends the trial instead of killing the player.")
            .define("spareTheFallen", true);
    static final ModConfigSpec SPEC = CONFIG.build();

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, FightingArts.MOD_ID);
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("mastery",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());

    /** The older fixtures test the techniques themselves and do not go to school first. */
    static boolean open;
    /** What the server told this client. */
    public static CompoundTag client = new CompoundTag();

    /** Every hit of one action, for blows that must meet several enemies at once. */
    private record Swing(long tick, Set<UUID> met, Set<Integer> paid) {}
    private static final Map<UUID, Swing> SWINGS = new HashMap<>();

    private Mastery() {}

    static void register(IEventBus bus) { ATTACHMENTS.register(bus); }

    // ------------------------------------------------------------------ what is known

    private static CompoundTag root(Player player) { return player.getData(DATA); }

    private static CompoundTag page(Player player, StyleId style) {
        CompoundTag all = root(player);
        if (!all.contains(style.id(), Tag.TAG_COMPOUND)) all.put(style.id(), new CompoundTag());
        return all.getCompound(style.id());
    }

    private static boolean has(CompoundTag page, String list, String value) {
        for (Tag t : page.getList(list, Tag.TAG_STRING)) if (t.getAsString().equals(value)) return true;
        return false;
    }

    private static void add(CompoundTag page, String list, String value) {
        if (has(page, list, value)) return;
        ListTag all = page.getList(list, Tag.TAG_STRING);
        all.add(StringTag.valueOf(value));
        page.put(list, all);
    }

    /** Whether this master still has the say over this style. */
    static boolean taught(Player player, StyleId style) {
        return !open && REQUIRED.get() && Masters.exists(style) && !player.isCreative() && !player.isSpectator();
    }

    public static boolean knows(Player player, StyleId style, String token) {
        return !taught(player, style) || has(page(player, style), "unlocked", token);
    }

    public static boolean done(Player player, StyleId style, String mission) { return has(page(player, style), "done", mission); }
    public static boolean mastered(Player player, StyleId style) { return page(player, style).getBoolean("mastered"); }

    /** Client side of knows, for the hud. */
    public static boolean shown(StyleId style, String token) {
        if (!client.contains(style.id(), Tag.TAG_COMPOUND) || !client.getBoolean("taught")) return true;
        return has(client.getCompound(style.id()), "unlocked", token);
    }

    private static String token(StyleMode mode) { return mode.name().toLowerCase(Locale.ROOT); }

    static boolean mayEnter(ServerPlayer player, StyleId style, StyleMode mode) {
        return knows(player, style, token(mode)) || refuse(player, style, token(mode));
    }

    static boolean mayUse(ServerPlayer player, StyleId style, int skill) {
        return knows(player, style, "skill" + skill) || refuse(player, style, "skill" + skill);
    }

    /** Parts that only one style has: the sphere of Matter, the fists of Kung Fu, the fountain of Flowery. */
    static boolean may(ServerPlayer player, StyleId style, String token) {
        return knows(player, style, token) || refuse(player, style, token);
    }

    static boolean mayGuard(ServerPlayer player) {
        StyleState state = StyleService.current(player);
        return state == null || knows(player, state.style(), "guard") || refuse(player, state.style(), "guard");
    }

    private static boolean refuse(ServerPlayer player, StyleId style, String token) {
        Masters.Mission teaches = null;
        for (Masters.Mission m : Masters.missions(style)) if (m.unlock().contains(token)) { teaches = m; break; }
        Masters.Master master = Masters.of(style);
        player.displayClientMessage(teaches == null ? Component.translatable("message.fightingarts.master.unknown", master.name())
                : Component.translatable("message.fightingarts.master.locked", master.name(), teaches.name()), true);
        return false;
    }

    // ------------------------------------------------------------------ the missions

    static Masters.Mission next(Player player, StyleId style) {
        CompoundTag page = page(player, style);
        for (Masters.Mission m : Masters.missions(style)) if (!has(page, "done", m.id())) return m;
        return null;
    }

    /** The mission that was accepted, or null. */
    static Masters.Mission active(Player player, StyleId style) {
        CompoundTag page = page(player, style);
        return page.getString("mission").isEmpty() ? null : Masters.mission(style, page.getString("mission"));
    }

    static int count(Player player, StyleId style, int objective) {
        int[] all = page(player, style).getIntArray("counts");
        return objective < all.length ? all[objective] : 0;
    }

    static boolean ready(ServerPlayer player, Masters.Mission m) {
        for (int i = 0; i < m.objectives().size(); i++) if (have(player, m, i) < m.objectives().get(i).count()) return false;
        return true;
    }

    /** Some goals are a state of the player and not a number that grows. */
    private static int have(ServerPlayer player, Masters.Mission m, int i) {
        Masters.Objective o = m.objectives().get(i);
        return switch (o.type()) {
            case "kit" -> StyleService.equippedStyle(player) == m.style() && StyleService.validKit(player, m.style()) ? o.count() : 0;
            case "bring" -> Math.min(o.count(), carried(player, o));
            default -> count(player, m.style(), i);
        };
    }

    private static boolean wanted(Masters.Objective o, ItemStack stack) {
        return !stack.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()
                .equals(o.data().get("item").getAsString());
    }

    private static int carried(ServerPlayer player, Masters.Objective o) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) if (wanted(o, stack)) n += stack.getCount();
        return n;
    }

    static boolean accept(ServerPlayer player, Masters.Mission m) {
        if (NeoForge.EVENT_BUS.post(new MasteryEvent.Start(player, m)).isCanceled()) return false;
        CompoundTag page = page(player, m.style());
        page.putString("mission", m.id());
        page.putIntArray("counts", new int[m.objectives().size()]);
        sync(player);
        MasterNetwork.banner(player, Component.translatable("gui.fightingarts.master.mission"), m.name(), m.icon(), 0);
        return true;
    }

    /** Public on purpose: an objective of a type this mod does not know is moved with this. */
    public static void advance(ServerPlayer player, String type, int amount) {
        each(player, (m, i, o) -> { if (o.type().equals(type)) step(player, m, i, amount); });
    }

    private interface Goal { void look(Masters.Mission m, int i, Masters.Objective o); }

    private static void each(ServerPlayer player, Goal goal) {
        for (StyleId style : StyleId.values()) {
            if (!root(player).contains(style.id())) continue;
            Masters.Mission m = active(player, style);
            if (m == null) continue;
            for (int i = 0; i < m.objectives().size(); i++) goal.look(m, i, m.objectives().get(i));
        }
    }

    private static void step(ServerPlayer player, Masters.Mission m, int i, int amount) {
        CompoundTag page = page(player, m.style());
        int[] all = Arrays.copyOf(page.getIntArray("counts"), m.objectives().size());
        int need = m.objectives().get(i).count();
        if (all[i] >= need || amount <= 0) return;
        var event = NeoForge.EVENT_BUS.post(new MasteryEvent.Progress(player, m, i, amount));
        if (event.isCanceled() || event.amount <= 0) return;
        boolean before = ready(player, m);
        all[i] = Math.min(need, all[i] + event.amount);
        page.putIntArray("counts", all);
        sync(player);
        if (!before && ready(player, m)) {
            MasterNetwork.banner(player, Component.translatable("gui.fightingarts.master.ready"),
                    Component.translatable("gui.fightingarts.master.return", Masters.of(m.style()).name()), m.icon(), 1);
            MasterTrial.fulfilled(player, m);
        }
    }

    private static void lose(ServerPlayer player, Masters.Mission m, int i) {
        CompoundTag page = page(player, m.style());
        int[] all = Arrays.copyOf(page.getIntArray("counts"), m.objectives().size());
        if (all[i] == 0 || all[i] >= m.objectives().get(i).count()) return;
        all[i] = 0;
        page.putIntArray("counts", all);
        sync(player);
    }

    /** The master gives what the mission promises. */
    static void finish(ServerPlayer player, Masters.Mission m) {
        for (Masters.Objective o : m.objectives()) if (o.type().equals("bring") && !o.flag("keep")) {
            int left = o.count();
            for (ItemStack stack : player.getInventory().items) if (left > 0 && wanted(o, stack)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
        CompoundTag page = page(player, m.style());
        page.putString("mission", "");
        page.putIntArray("counts", new int[0]);
        add(page, "done", m.id());
        for (String token : m.unlock()) add(page, "unlocked", token);
        player.giveExperiencePoints(m.xp());
        for (ItemStack item : m.items()) if (!player.getInventory().add(item.copy())) player.drop(item.copy(), false);
        NeoForge.EVENT_BUS.post(new MasteryEvent.Complete(player, m));
        if (next(player, m.style()) == null && !page.getBoolean("mastered")) {
            page.putBoolean("mastered", true);
            NeoForge.EVENT_BUS.post(new MasteryEvent.Mastered(player, m));
            MasterNetwork.banner(player, Component.translatable("gui.fightingarts.master.mastered"),
                    Component.translatable("gui.fightingarts.style." + m.style().id()), m.icon(), 3);
        } else for (String token : m.unlock())
            MasterNetwork.banner(player, Component.translatable("gui.fightingarts.master.learnt"), tokenName(m.style(), token), m.icon(), 2);
        sync(player);
    }

    static Component tokenName(StyleId style, String token) {
        return Component.translatable(token.startsWith("skill") ? "gui.fightingarts.master.skill." + style.id() + "." + token.substring(5)
                : "gui.fightingarts.master.token." + token);
    }

    // ------------------------------------------------------------------ what counts

    /** The key behind the name that a blow carries. */
    private static int slot(String tag) {
        if (tag.equals("kungfu_throw")) return 2;
        if (tag.equals("kungfu_rain")) return 6;
        return switch (tag.substring(tag.indexOf('_') + 1)) {
            case "basic" -> 0;
            case "1", "1b", "fists", "kicks", "fan", "throw", "recall" -> 1;
            case "2", "palm", "pierce", "blast", "ice", "shock", "smoke", "spider", "steam", "trail", "burn", "wind", "lightning" -> 2;
            case "3", "3b", "heel", "surge", "cut", "bounce" -> 3;
            case "4", "dive" -> 4;
            case "5", "drown", "pool", "requiem", "rain" -> 5;
            case "6", "dragons", "echo" -> 6;
            case "7", "7a", "rebirth", "supreme", "hush" -> 7;
            case "8" -> 8;
            default -> -1;
        };
    }

    /** A technique began. Some of them never strike anybody. */
    static void used(ServerPlayer player, StyleId style, int skill) {
        if (!root(player).contains(style.id())) return;
        StyleState state = StyleService.current(player);
        each(player, (m, i, o) -> {
            if (o.type().equals("use") && m.style() == style && (!o.data().has("skill") || o.number("skill", 0) == skill)
                    && (!o.flag("awakened") || state != null && state.mode() == StyleMode.AWAKENED)) step(player, m, i, 1);
        });
    }

    /** Every confirmed blow of a style comes through here. */
    static void struck(ServerPlayer player, LivingEntity target, DamageSource source, boolean basic, boolean ambient) {
        StyleState state = StyleService.current(player);
        if (state == null || ambient || !root(player).contains(state.style().id())) return;
        String tag = StyleDeathMessage.attack(source);
        int skill = basic || tag == null ? 0 : slot(tag);
        long now = player.level().getGameTime();
        Swing swing = SWINGS.get(player.getUUID());
        if (swing == null || now - swing.tick > 6) SWINGS.put(player.getUUID(), swing = new Swing(now, new HashSet<>(), new HashSet<>()));
        swing.met.add(target.getUUID());
        Swing all = swing;
        int which = skill;
        boolean air = !player.onGround() || state.fallingHitStart() >= 0 && now - state.fallingHitStart() < 12;
        boolean last = basic && state.combo() == (state.style() == StyleId.ENXADA || state.style() == StyleId.KUNGFU ? 2 : 3);
        each(player, (m, i, o) -> {
            if (m.style() != state.style() || !o.meets(target) || o.flag("awakened") && state.mode() != StyleMode.AWAKENED) return;
            switch (o.type()) {
                case "combo" -> { if (last && all.paid.add(i)) step(player, m, i, 1); }
                case "hit" -> {
                    if (o.data().has("skill") && o.number("skill", 0) != which || o.flag("basic") && !basic || o.flag("air") && !air) return;
                    int many = o.number("together", 1);
                    if (many > 1 ? all.met.size() >= many && all.paid.add(i) : true) step(player, m, i, 1);
                }
                default -> {}
            }
        });
    }

    /** kind is block, parry or dodge. */
    static void defended(ServerPlayer player, String kind, LivingEntity attacker) {
        each(player, (m, i, o) -> {
            StyleState state = StyleService.current(player);
            if (!o.type().equals(kind) || state == null || state.style() != m.style() || attacker != null && !o.meets(attacker)) return;
            step(player, m, i, 1);
        });
    }

    /** A trial in the arena was won. */
    static void won(ServerPlayer player, StyleId style, String mission) {
        Masters.Mission m = active(player, style);
        if (m == null || !m.id().equals(mission)) return;
        for (int i = 0; i < m.objectives().size(); i++) if (m.objectives().get(i).type().equals("trial")) step(player, m, i, 1);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void killed(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player) return;
        LivingEntity dead = event.getEntity();
        StyleState state = StyleService.current(player);
        each(player, (m, i, o) -> {
            if (!o.type().equals("kill") || !o.meets(dead) || state == null || state.style() != m.style()
                    || o.flag("awakened") && state.mode() != StyleMode.AWAKENED) return;
            step(player, m, i, 1);
        });
    }

    @SubscribeEvent
    public static void hurt(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getEntity() instanceof ServerPlayer player)
                || !(event.getSource().getEntity() instanceof LivingEntity)) return;
        each(player, (m, i, o) -> { if (o.flag("flawless")) lose(player, m, i); });
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 7) return;
        StyleState state = StyleService.current(player);
        each(player, (m, i, o) -> {
            if (o.type().equals("awaken") && state != null && state.style() == m.style() && state.mode() == StyleMode.AWAKENED
                    && state.phase().equals("ACTIVE")) step(player, m, i, 1);
            // The kit and things to bring change without an event.
            if (o.type().equals("kit") || o.type().equals("bring")) {
                int now = have(player, m, i);
                if (count(player, m.style(), i) != now) {
                    int[] all = Arrays.copyOf(page(player, m.style()).getIntArray("counts"), m.objectives().size());
                    all[i] = now;
                    page(player, m.style()).putIntArray("counts", all);
                    sync(player);
                    if (ready(player, m)) MasterNetwork.banner(player, Component.translatable("gui.fightingarts.master.ready"),
                            Component.translatable("gui.fightingarts.master.return", Masters.of(m.style()).name()), m.icon(), 1);
                }
            }
        });
    }

    // ------------------------------------------------------------------ to the client

    static void sync(ServerPlayer player) {
        if (player instanceof net.neoforged.neoforge.common.util.FakePlayer || player.connection == null) return;
        CompoundTag out = new CompoundTag();
        out.putBoolean("taught", !open && REQUIRED.get() && !player.isCreative());
        for (StyleId style : StyleId.values()) {
            if (!Masters.exists(style)) continue;
            CompoundTag page = page(player, style).copy();
            Masters.Mission m = active(player, style);
            if (m != null) {
                page.putString("title", m.title());
                page.putString("icon", net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(m.icon()).toString());
                page.putString("master", Masters.of(style).name());
                page.putBoolean("ready", ready(player, m));
                ListTag goals = new ListTag();
                for (int i = 0; i < m.objectives().size(); i++) {
                    CompoundTag goal = new CompoundTag();
                    goal.putString("text", m.objectives().get(i).text());
                    goal.putInt("have", have(player, m, i));
                    goal.putInt("need", m.objectives().get(i).count());
                    goals.add(goal);
                }
                page.put("goals", goals);
            }
            out.put(style.id(), page);
        }
        PacketDistributor.sendToPlayer(player, new MasterNetwork.Progress(out));
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) sync(p); }
    @SubscribeEvent public static void mode(PlayerEvent.PlayerChangeGameModeEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) p.server.execute(() -> sync(p));
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { SWINGS.remove(e.getEntity().getUUID()); }

    /** For commands and tests: every token, or nothing at all. */
    static void set(ServerPlayer player, StyleId style, boolean all) {
        root(player).put(style.id(), new CompoundTag());
        if (all) {
            CompoundTag page = page(player, style);
            for (Masters.Mission m : Masters.missions(style)) {
                add(page, "done", m.id());
                for (String token : m.unlock()) add(page, "unlocked", token);
            }
            page.putBoolean("mastered", true);
        }
        sync(player);
    }

    /** Everything up to this mission counts as done, and this one is next. */
    static void skipTo(ServerPlayer player, StyleId style, String mission) {
        set(player, style, false);
        CompoundTag page = page(player, style);
        for (Masters.Mission m : Masters.missions(style)) {
            if (m.id().equals(mission)) break;
            add(page, "done", m.id());
            for (String token : m.unlock()) add(page, "unlocked", token);
        }
        sync(player);
    }
}
