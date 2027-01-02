package fightingarts;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * One fight on the sand: sparring, waves or the master in person. It keeps the players, the foes and the place together
 * and always cleans up, whoever wins.
 */
public final class MasterTrial {
    private static final List<MasterTrial> ALL = new ArrayList<>();
    static final double RADIUS = 18;
    private static final int ARRIVE = 84, ARRIVE_FULL = 108, VICTORY = 96;

    private final ServerLevel level;
    private final Vec3 middle;
    private boolean burning;
    final StyleMaster master;
    final Masters.Mission mission;
    private final JsonObject rules;
    private final String kind;
    private final Map<UUID, Integer> outside = new LinkedHashMap<>();
    private final List<Mob> foes = new ArrayList<>();
    private StyleBoss boss;
    private int wave = -1, pause, age, over = -1, limit;
    private boolean won, ended;
    /** Who was woken by this fight and not by own strength. */
    private final Set<UUID> lent = new HashSet<>();
    /** A fight for its own sake, after everything was learnt. */
    private final boolean rematch;

    private MasterTrial(ServerPlayer player, StyleMaster master, Masters.Mission mission, boolean rematch) {
        level = player.serverLevel();
        this.master = master;
        this.mission = mission;
        this.rematch = rematch;
        rules = mission.trial();
        kind = GsonHelper.getAsString(rules, "kind", "waves");
        middle = master.arena != null ? Vec3.atBottomCenterOf(master.arena) : master.position().add(Vec3.directionFromRotation(0, master.homeYaw).scale(11));
        outside.put(player.getUUID(), 0);
        // Whoever stands by helps, and the master takes that into account.
        for (ServerPlayer p : level.players())
            if (p != player && !p.isSpectator() && !p.isCreative() && p.position().distanceTo(middle) < RADIUS + 6 && of(p) == null) outside.put(p.getUUID(), 0);
        limit = GsonHelper.getAsInt(rules, "time", 0) * 20;
    }

    static MasterTrial of(ServerPlayer player) {
        for (MasterTrial t : ALL) if (!t.ended && t.outside.containsKey(player.getUUID())) return t;
        return null;
    }

    static MasterTrial at(StyleMaster master) {
        for (MasterTrial t : ALL) if (!t.ended && t.master == master) return t;
        return null;
    }

    static boolean begin(ServerPlayer player, StyleMaster master, Masters.Mission mission, boolean rematch) {
        if (mission.trial() == null || of(player) != null || at(master) != null) return false;
        MasterTrial t = new MasterTrial(player, master, mission, rematch);
        ALL.add(t);
        t.open();
        return true;
    }

    // ------------------------------------------------------------------ the place

    boolean fights(ServerPlayer p) { return !ended && over < 0 && outside.containsKey(p.getUUID()) && p.isAlive() && !p.isSpectator() && p.level() == level; }

    List<ServerPlayer> fighters() {
        List<ServerPlayer> all = new ArrayList<>();
        for (UUID id : outside.keySet()) if (level.getPlayerByUUID(id) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator()) all.add(p);
        return all;
    }

    Vec3 middle() { return middle; }
    double floor() { return middle.y; }
    StyleBoss boss() { return boss; }

    Vec3 clamp(Vec3 at) {
        Vec3 d = at.subtract(middle).multiply(1, 0, 1);
        double r = d.length();
        return r <= RADIUS - 1.5 ? at : middle.add(d.scale((RADIUS - 1.5) / r)).add(0, at.y - middle.y, 0);
    }

    /** Turns a step that would leave the sand back to the middle. */
    Vec3 inside(Vec3 at, Vec3 way) {
        Vec3 d = at.subtract(middle).multiply(1, 0, 1);
        double r = d.length();
        if (r < RADIUS - 2.5) return way;
        Vec3 out = d.scale(1 / r);
        double along = way.dot(out);
        return along <= 0 ? way : way.subtract(out.scale(along * 1.6));
    }

    // ------------------------------------------------------------------ its course

    private void open() {
        for (ServerPlayer p : fighters()) {
            p.removeEffect(MobEffects.BLINDNESS);
            // The entrance of a master needs no title above it.
            if (!kind.equals("boss")) MasterNetwork.banner(p, Component.translatable("gui.fightingarts.master.trial"), mission.name(), mission.icon(), 4);
        }
        level.playSound(null, BlockPos.containing(middle), SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 2, .7f);
        switch (kind) {
            case "boss" -> callMaster();
            case "spar" -> {
                int n = GsonHelper.getAsInt(rules, "count", 1);
                for (int i = 0; i < n; i++) disciple(0, i, n, true);
            }
            default -> pause = 50;
        }
    }

    private void callMaster() {
        List<ServerPlayer> all = fighters();
        boss = MasterContent.BOSS.get().create(level);
        if (boss == null) { close(); return; }
        int form = GsonHelper.getAsInt(rules, "form", 0);
        ServerPlayer first = all.getFirst();
        Vec3 d = first.position().subtract(middle).multiply(1, 0, 1);
        Vec3 away = d.lengthSqr() < .1 ? new Vec3(0, 0, 1) : d.normalize();
        Vec3 at = middle.subtract(away.scale(6));
        float yaw = (float) Math.toDegrees(Math.atan2(away.z, away.x)) - 90;
        boss.trial = this;
        boss.moveTo(at.x, at.y, at.z, yaw, 0);
        boss.setYBodyRot(yaw);
        boss.setYHeadRot(yaw);
        boss.prepare(Masters.of(master.style()), form, all.size());
        level.addFreshEntity(boss);
        boss.setTarget(first);
        master.away(true);
        MasterNetwork.puff(level, master.position(), 14, .3);
        // Everybody steps back to a fair distance and sees the master come.
        for (int i = 0; i < all.size(); i++) {
            ServerPlayer p = all.get(i);
            Vec3 stand = middle.add(away.yRot(i * .35f).scale(7));
            p.teleportTo(level, stand.x, stand.y, stand.z, yaw + 180, 0);
            MasterNetwork.scene(MasterNetwork.Scene.Kind.ARRIVE, boss, p, form == 1 ? ARRIVE_FULL : ARRIVE, new ItemStack(mission.icon()), middle);
        }
        pause = form == 1 ? ARRIVE_FULL : ARRIVE;
    }

    /** The edge of the sand burns higher with every step of the fight. */
    void heat(int level) {
        burning = true;
        MasterNetwork.fx(this.level, new MasterNetwork.Fx(MasterNetwork.Fx.Kind.ARENA, master.style(), boss.getId(), middle, middle, (float) RADIUS, level, 20, false));
    }

    /** The second life of the master: everybody takes a breath, and the players wake as well. */
    void turn() {
        Vec3 flat = boss.flat();
        List<ServerPlayer> all = fighters();
        boss.moveTo(middle.x - flat.x * 4, middle.y, middle.z - flat.z * 4, boss.getYRot(), 0);
        boss.setDeltaMovement(Vec3.ZERO);
        for (int i = 0; i < all.size(); i++) {
            ServerPlayer p = all.get(i);
            Vec3 stand = middle.add(flat.yRot(i * .35f).scale(4.5));
            p.teleportTo(level, stand.x, stand.y, stand.z, boss.getYRot() + 180, 0);
            p.setDeltaMovement(Vec3.ZERO);
            p.invulnerableTime = StyleBoss.TURN_TICKS + 10;
            p.clearFire();
            MasterNetwork.scene(MasterNetwork.Scene.Kind.AWAKEN, boss, p, StyleBoss.TURN_TICKS, new ItemStack(mission.icon()), middle);
        }
        turnedAt = age;
    }

    private int turnedAt = -1;

    private void wake() {
        if (boss.form() != 1 || turnedAt < 0) return;
        int t = age - turnedAt;
        if (t == StyleBoss.TURN_PLAYER) for (ServerPlayer p : fighters()) {
            // Two whole lives of the master: the second is met with a whole life, too.
            p.setHealth(p.getMaxHealth());
            MasterNetwork.fx(level, new MasterNetwork.Fx(MasterNetwork.Fx.Kind.RISE, StyleService.equippedStyle(p), p.getId(), p.position(), p.position(), 5, 1, 8, false));
            level.playSound(null, p.blockPosition(), CombatSounds.DRAGON_WAKE.get(), SoundSource.PLAYERS, 2, 1.25f);
        }
        if (t >= StyleBoss.TURN_PLAYER) for (ServerPlayer p : fighters()) {
            StyleState now = StyleService.current(p);
            if (now != null && now.mode() == StyleMode.AWAKENED && !lent.contains(p.getUUID())) continue;
            if ((now == null || now.mode() != StyleMode.AWAKENED) && StyleService.empower(p)) lent.add(p.getUUID());
        }
    }

    private Mob disciple(int rank, int i, int n, boolean spar) {
        StyleDisciple d = MasterContent.DISCIPLE.get().create(level);
        if (d == null) return null;
        Vec3 at = round(i, n, spar ? 5 : 9);
        d.moveTo(at.x, at.y, at.z, 0, 0);
        d.dress(master.style(), rank);
        d.sparring = spar;
        return enter(d);
    }

    private Vec3 round(int i, int n, double r) {
        double a = Math.TAU * i / Math.max(1, n) + wave * .7;
        return middle.add(Math.cos(a) * r, 0, Math.sin(a) * r);
    }

    private Mob enter(Mob mob) {
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        foes.add(mob);
        MasterNetwork.puff(level, mob.position(), 10, .3);
        aim(mob);
        return mob;
    }

    private void aim(Mob mob) {
        LivingEntity now = mob.getTarget();
        if (now instanceof ServerPlayer p && fights(p)) return;
        fighters().stream().min(Comparator.comparingDouble(mob::distanceToSqr)).ifPresent(mob::setTarget);
    }

    private void nextWave() {
        JsonArray waves = GsonHelper.getAsJsonArray(rules, "waves", new JsonArray());
        wave++;
        if (wave >= waves.size()) { win(); return; }
        List<JsonObject> groups = new ArrayList<>();
        JsonElement now = waves.get(wave);
        if (now.isJsonArray()) for (JsonElement e : now.getAsJsonArray()) groups.add(e.getAsJsonObject());
        else groups.add(now.getAsJsonObject());
        int total = 0, i = 0, more = fighters().size() - 1;
        for (JsonObject g : groups) total += GsonHelper.getAsInt(g, "count", 1) + more;
        for (JsonObject g : groups) for (int n = GsonHelper.getAsInt(g, "count", 1) + more; n > 0; n--, i++) {
            String id = GsonHelper.getAsString(g, "entity");
            if (id.equals("disciple") || id.equals("fightingarts:style_disciple")) { disciple(GsonHelper.getAsInt(g, "rank", 0), i, total, false); continue; }
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id)).orElse(null);
            if (type == null || !(type.create(level) instanceof Mob mob)) continue;
            Vec3 at = round(i, total, 10);
            mob.moveTo(at.x, at.y, at.z, 0, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            // The sun is no part of the trial.
            if (mob.isInvertedHealAndHarm())
                mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            if (g.has("health")) {
                mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(g.get("health").getAsDouble());
                mob.setHealth(mob.getMaxHealth());
            }
            if (g.has("scale") && mob.getAttribute(Attributes.SCALE) != null) mob.getAttribute(Attributes.SCALE).setBaseValue(g.get("scale").getAsDouble());
            StyleId style = g.has("style") ? Masters.style(g.get("style").getAsString()) : null;
            MobStyles.assign(mob, style);
            mob.getPersistentData().putBoolean("fightingarts_trial", true);
            enter(mob);
        }
        level.playSound(null, BlockPos.containing(middle), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.NEUTRAL, 3, .6f);
    }

    /** All other goals of the mission are met: sparring ends here. */
    static void fulfilled(ServerPlayer player, Masters.Mission m) {
        MasterTrial t = of(player);
        if (t != null && t.mission == m && t.kind.equals("spar")) t.win();
    }

    void bossFell() {
        for (ServerPlayer p : fighters()) {
            p.invulnerableTime = 40;
            // A step back, so that nobody stands inside the one who kneels.
            Vec3 d = p.position().subtract(boss.position()).multiply(1, 0, 1);
            double far = 1.6 + boss.getBbWidth();
            if (d.length() < far) {
                Vec3 to = boss.position().add((d.lengthSqr() < .01 ? boss.flat() : d.normalize()).scale(far));
                p.teleportTo(level, to.x, Math.max(p.getY(), middle.y), to.z, p.getYRot(), 0);
            }
            MasterNetwork.scene(MasterNetwork.Scene.Kind.VICTORY, boss, p, VICTORY, new ItemStack(mission.icon()), middle);
        }
        win();
    }

    private void win() {
        if (over >= 0) return;
        won = true;
        over = boss == null ? 20 : VICTORY;
        for (ServerPlayer p : fighters()) {
            p.removeEffect(MobEffects.BLINDNESS);
            if (!rematch) Mastery.won(p, mission.style(), mission.id());
            MasterNetwork.banner(p, Component.translatable("gui.fightingarts.master.won"), mission.name(), mission.icon(), 5);
        }
        level.playSound(null, BlockPos.containing(middle), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 3, .8f);
    }

    void leave(ServerPlayer player, boolean fallen) {
        if (outside.remove(player.getUUID()) == null) return;
        if (lent.remove(player.getUUID())) StyleService.calm(player);
        player.removeEffect(MobEffects.BLINDNESS);
        player.setNoGravity(false);
        MasterNetwork.banner(player, Component.translatable(fallen ? "gui.fightingarts.master.fell" : "gui.fightingarts.master.left"), mission.name(), mission.icon(), 6);
        Masters.Master m = Masters.of(mission.style());
        if (fallen && m != null && !m.defeat().isEmpty())
            player.sendSystemMessage(Component.literal("<").append(Component.translatable(m.name())).append("> ")
                    .append(Component.translatable(m.defeat().get(player.getRandom().nextInt(m.defeat().size())))));
        // Never in the middle of the blow that ended it: the next tick clears the sand.
    }

    private void close() {
        if (ended) return;
        ended = true;
        for (Mob foe : foes) if (!foe.isRemoved()) { MasterNetwork.puff(level, foe.position(), 8, .3); foe.discard(); }
        if (boss != null && !boss.isRemoved()) { MasterNetwork.puff(level, boss.position(), 24, .6); boss.discard(); }
        master.away(false);
        for (ServerPlayer p : fighters()) {
            p.removeEffect(MobEffects.BLINDNESS);
            if (lent.remove(p.getUUID())) StyleService.calm(p);
        }
    }

    /** The burning edge holds both of them on the sand. Who is far outside (a pearl, a command) falls under the other rule. */
    private void edge(LivingEntity who) {
        Vec3 d = who.position().subtract(middle).multiply(1, 0, 1);
        double r = d.length(), deep = r - (RADIUS - 1);
        if (deep <= 0 || deep > 6 && who != boss) return;
        Vec3 in = d.scale(-1 / r), move = who.getDeltaMovement();
        double out = Math.max(0, -move.dot(in));
        if (deep > 1) {
            Vec3 to = middle.add(d.scale(RADIUS / r));
            if (who instanceof ServerPlayer p) p.teleportTo(level, to.x, p.getY(), to.z, p.getYRot(), p.getXRot());
            else who.setPos(to.x, who.getY(), to.z);
        }
        who.setDeltaMovement(move.add(in.scale(out + .22)));
        who.hurtMarked = true;
    }

    private void tick() {
        age++;
        if (master.isRemoved() && master.getRemovalReason() == Entity.RemovalReason.KILLED) { close(); return; }
        if (outside.isEmpty() && over < 0) { close(); return; }
        if (over >= 0) {
            if (over-- == 0) {
                List<ServerPlayer> all = fighters();
                close();
                // The master goes on with the talk by itself.
                if (won && !rematch && boss != null && !all.isEmpty()) MasterTalk.open(all.getFirst(), master);
            }
            return;
        }
        for (UUID id : List.copyOf(outside.keySet())) {
            ServerPlayer p = level.getPlayerByUUID(id) instanceof ServerPlayer here ? here : null;
            if (p == null) {
                outside.remove(id);
                if (outside.isEmpty()) { close(); return; }
                continue;
            }
            if (p.position().distanceTo(middle) <= RADIUS + 7) { outside.put(id, 0); continue; }
            int away = outside.merge(id, 1, Integer::sum);
            if (away % 20 == 1) p.displayClientMessage(Component.translatable("message.fightingarts.master.return", 6 - away / 20), true);
            if (away > 120) { leave(p, false); if (ended) return; }
        }
        if (GsonHelper.getAsBoolean(rules, "blind", false) && age % 20 == 1)
            for (ServerPlayer p : fighters()) p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false, false));
        if (kind.equals("boss")) {
            if (pause > 0 && --pause == 0) {
                boss.state(StyleBoss.FIGHTING);
                if (boss.form() == 1) heat(1);
            }
            if (pause == 46 && boss.form() == 1) boss.rise();
            wake();
            if (boss.isRemoved()) { close(); return; }
            if (burning && (boss.acting() || boss.broken())) { edge(boss); fighters().forEach(this::edge); }
            if (boss.getTarget() == null || !(boss.getTarget() instanceof ServerPlayer p) || !fights(p) || age % 240 == 0) {
                List<ServerPlayer> all = fighters();
                if (!all.isEmpty()) boss.setTarget(all.get(level.random.nextInt(all.size())));
            }
            return;
        }
        foes.removeIf(f -> f.isRemoved() || !f.isAlive());
        for (Mob f : foes) {
            if (age % 10 == 0) aim(f);
            if (f.position().distanceTo(middle) > RADIUS + 9) f.moveTo(middle.x, middle.y, middle.z);
        }
        if (kind.equals("spar")) {
            // A lesson in defence needs somebody who strikes: the disciple never runs out of breath, and seldom steps away.
            if (age % 10 == 0) for (Mob f : foes) if (MobStyles.opponent(f) instanceof FighterGoal mind) {
                mind.energy = SantoryuSkills.MAX_ENERGY;
                mind.blocks = 0;
                mind.dashReady = Math.max(mind.dashReady, age % 120 < 100 ? level.getGameTime() + 11 : 0);
            }
            return;
        }
        if (pause > 0) { if (--pause == 0) nextWave(); return; }
        if (limit > 0 && age > limit) {
            for (ServerPlayer p : List.copyOf(fighters())) leave(p, false);
            return;
        }
        int waves = GsonHelper.getAsJsonArray(rules, "waves", new JsonArray()).size();
        if (foes.isEmpty()) {
            if (wave + 1 >= waves) win();
            else pause = 40;
        } else if (age % 20 == 0) for (ServerPlayer p : fighters())
            p.displayClientMessage(limit > 0 ? Component.translatable("message.fightingarts.master.wave_time", wave + 1, waves, foes.size(), (limit - age) / 20)
                    : Component.translatable("message.fightingarts.master.wave", wave + 1, waves, foes.size()), true);
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        for (MasterTrial t : List.copyOf(ALL)) if (!t.ended) t.tick();
        ALL.removeIf(t -> t.ended);
    }

    private record Sore(long since, float sum) {}
    private static final Map<UUID, Sore> SORE = new HashMap<>();

    /**
     * Hard, but never over at once: within half a second a master takes at most this share of a whole life, whatever the
     * armour is. Three mistakes end a fight, and at full strength the third needs no great blow.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void measure(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getEntity() instanceof StyleBoss boss)) return;
        long now = player.level().getGameTime();
        Sore old = SORE.get(player.getUUID());
        if (old == null || now - old.since > 10 || now < old.since) old = new Sore(now, 0);
        float most = player.getMaxHealth() * (boss.form() == 0 ? .4f : .48f);
        float dealt = Math.min(event.getNewDamage(), Math.max(0, most - old.sum));
        SORE.put(player.getUUID(), new Sore(old.since, old.sum + dealt));
        event.setNewDamage(dealt);
    }

    /** A dojo is a school: who falls gets up again, outside. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void fall(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MasterTrial t = of(player);
        if (t == null) return;
        if (!Mastery.SPARE.get() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { t.leave(player, true); return; }
        event.setCanceled(true);
        player.setHealth(Math.max(1, player.getMaxHealth() / 2));
        player.clearFire();
        player.fallDistance = 0;
        player.invulnerableTime = 60;
        StyleMaster master = t.master;
        t.leave(player, true);
        Vec3 at = master.position().add(Vec3.directionFromRotation(0, master.homeYaw).scale(2.5));
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, master.homeYaw + 180, 0);
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean("fightingarts_trial")) event.setCanceled(true);
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p && of(p) instanceof MasterTrial t) t.leave(p, false); }
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p && of(p) instanceof MasterTrial t) t.leave(p, false); }
    @SubscribeEvent public static void stopped(ServerStoppedEvent e) { ALL.clear(); SORE.clear(); }

    /** Whether the dummies of a dojo stay where they are. */
    static boolean keeps(Entity thing) { return thing.getPersistentData().getBoolean("fightingarts_dojo"); }
}
