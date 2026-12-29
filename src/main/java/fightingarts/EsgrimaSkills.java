package fightingarts;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Esgrima.*;

/** The state of one fencer on the server: the sheath, the notes on the enemies, the cuts in flight and the silence. */
public final class EsgrimaSkills {
    private static final Map<ServerPlayer, EsgrimaSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_esgrima_";
    private static final int NOTES = 5, NOTE_LIFE = 240, SHEATH_LIFE = 700, STICK_REACH = 40;

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    /** How many blows of this move have given energy back. A crowd must not pay for the dear skills. */
    private int repaid;
    private int queued;
    private long queuedUntil;
    private Vec3 anchor = Vec3.ZERO, aim = Vec3.ZERO;
    private Sheath sheath = Sheath.WORN;
    private Vec3 at = Vec3.ZERO, along = Vec3.ZERO;
    private long since;
    private long hush = -1;
    private boolean closing;
    private Vec3 hushAt = Vec3.ZERO;
    private final Set<UUID> done = new HashSet<>();
    private final Map<LivingEntity, Note> notes = new HashMap<>();
    /** Whom the fencer touched while the time stood still, and how often. */
    private final Map<LivingEntity, Integer> chosen = new HashMap<>();
    private final Map<LivingEntity, Long> bleeding = new HashMap<>();
    private final List<Wave> waves = new ArrayList<>();

    private final Map<LivingEntity, Chain> chains = new HashMap<>();

    /** The skills that hit somebody in one go, and how many of them stunned. */
    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    private record Note(int count, long until) {}

    private static final class Wave {
        Vec3 at;
        final Vec3 step, side;
        final double half;
        final boolean cold;
        final Set<UUID> hit = new HashSet<>();
        int life;

        Wave(Vec3 at, Vec3 step, double half, int life, boolean cold) {
            this.at = at;
            this.step = step;
            this.half = half;
            this.life = life;
            this.cold = cold;
            Vec3 across = step.cross(new Vec3(0, 1, 0));
            side = across.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : across.normalize();
        }
    }

    private EsgrimaSkills() {}

    private static EsgrimaSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new EsgrimaSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + move(key).id()); }

    private static void cooldown(ServerPlayer p, int key) {
        p.getPersistentData().putLong(PREFIX + move(key).id(), p.level().getGameTime() + move(key).cooldown());
    }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + move(i).id());
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.quiet(p);
        k.action = 0;
        k.sheath = Sheath.WORN;
        k.notes.clear();
        k.waves.clear();
        k.bleeding.clear();
        k.chains.clear();
        k.queued = 0;
        sync(p);
    }

    // ---------------------------------------------------------------- what others see
    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, sheath, at, along, since, hush, ready);
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher, of(p).snapshot(p)); }

    /** Tells somebody who arrives about the silences that already last. */
    static void greet(ServerPlayer p) {
        for (var field : SlowField.fields(false).values()) if (field.level() == p.level().dimension())
            PacketDistributor.sendToPlayer(p, new Area(field.owner(), field.center(), p.level().getGameTime(), field.end()));
    }

    static void fx(ServerPlayer p, Effect kind, LivingEntity target, int ticks, boolean awake, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(kind, p.getId(), target == null ? -1 : target.getId(),
                p.level().getGameTime(), ticks, awake, from, to));
    }

    private void fx(ServerPlayer p, Effect kind, LivingEntity target, int ticks, Vec3 from, Vec3 to) { fx(p, kind, target, ticks, awake, from, to); }

    static void sound(ServerPlayer p, Vec3 at, SoundEvent sound, float volume, float pitch) {
        p.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** The small metal sound of a guard that meets its sheath. */
    private static void click(ServerPlayer p, float pitch) {
        sound(p, p.position(), SoundEvents.CHAIN_PLACE, .75f, 1.7f * pitch);
        sound(p, p.position(), SoundEvents.NOTE_BLOCK_HAT.value(), .9f, 1.35f * pitch);
        sound(p, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .55f, 1.5f * pitch);
    }

    // ---------------------------------------------------------------- questions of the shared services
    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && (k.action > 0 && k.action < BASIC || k.action == DIVE || k.action == FINALE || k.action == RECALL);
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.action == 0 || k.action == LEAP || k.action == BASIC || k.action == CATCH || k.action == DIVE_LAND || k.open(p));
    }

    /** The running move may be left for another one. */
    private boolean open(ServerPlayer p) {
        return hush < 0 && (landed || fliesAlone(action)) && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    /** Only steps, no dash and no run, while the own silence lasts. */
    static boolean walksOnly(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && k.hush >= 0;
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        k.quiet(p);
        k.action = 0;
        k.sheath = Sheath.WORN;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        action = 0;
        combo = 0;
        sync(p);
    }

    // ---------------------------------------------------------------- keys
    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.ESGRIMA || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.ESGRIMA) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (!Mastery.check(p, StyleId.ESGRIMA, key)) return;
        if (k.hush >= 0) {
            if (key == HUSH && k.action != FINALE && k.action != HUSH) k.finish(p, now);
            return;
        }
        boolean recall = key == THROW && k.sheath != Sheath.WORN;
        if (k.action != 0 && k.action != CATCH && k.action != DIVE_LAND && !k.open(p)) {
            // A key that comes a little early waits for its moment.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (recall) {
            if (s.mode() != StyleMode.AWAKENED) {
                p.displayClientMessage(Component.translatable("fightingarts.esgrima.fetch"), true);
                return;
            }
            if (k.sheath != Sheath.DROPPED) return;
            CombatBuffer.clear(p);
            k.begin(p, s, RECALL, now);
            k.limit = 14;
            k.aim = k.at.subtract(p.position());
            sync(p);
            return;
        }
        if (now < ready(p, key) || key == LEAP && p.getAbilities().flying) return;
        LeapTrajectory.Plan leap = null;
        if (key == LEAP) {
            leap = LeapTrajectory.aim(p, p.position(), p.getEyePosition(), p.getLookAngle(), s.mode());
            if (leap == null) return;
        }
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        cooldown(p, key);
        k.limit = switch (key) {
            case THROW -> 13;
            case PIERCE -> 22;
            case CUT -> k.awake ? 23 : 16;
            case LEAP -> 160;
            case REQUIEM -> REQUIEM_TICKS;
            case LULLABY -> 44;
            default -> 17;
        };
        // A move that needs the sheath calls it back.
        if (key >= REQUIEM && k.sheath != Sheath.WORN) k.home(p, false);
        if (leap != null) {
            if (p.isFallFlying()) p.stopFallFlying();
            p.setOnGround(false);
            propel(p, leap.velocity());
            p.fallDistance = 0;
            k.fx(p, Effect.LAUNCH, null, 18, p.position(), leap.velocity());
            sound(p, p.position(), SoundEvents.BREEZE_JUMP, .6f, 1.35f);
        }
        if (key == PIERCE) {
            k.fx(p, Effect.CIRCLE, null, 14, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, .9f, k.awake ? .8f : 1.1f);
        }
        if (key == REQUIEM) k.fx(p, Effect.GIANT, null, REQUIEM_TICKS + 8, p.position(), Vec3.ZERO);
        if (key == HUSH) sound(p, p.position(), SoundEvents.BELL_RESONATE, .7f, 1.6f);
        sync(p);
        k.advance(p, now);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        action = key;
        start = now;
        last = -1;
        combo = 0;
        landed = false;
        repaid = 0;
        queued = 0;
        awake = s.mode() == StyleMode.AWAKENED;
        anchor = p.position();
        done.clear();
    }

    /** A blow of the combo, or the dive that ends a leap. */
    static void basic(ServerPlayer p, StyleState s) {
        var k = of(p);
        if (!canBasic(p)) return;
        long now = p.level().getGameTime();
        if (k.action == LEAP) {
            if (now - k.start < 7 || p.onGround()) return;
            k.begin(p, s, DIVE, now);
            k.limit = 60;
            k.aim = Vec3.directionFromRotation(0, p.getYRot());
            sound(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), .5f, 1.7f);
            sync(p);
            return;
        }
        k.begin(p, s, BASIC, now);
        k.combo = s.combo();
        k.limit = RECOVERY[k.combo];
        sync(p);
        k.advance(p, now);
    }

    // ---------------------------------------------------------------- every tick
    static void tick(ServerPlayer p, long now) {
        var k = of(p);
        if (k.action != 0 && k.action != FINALE && (CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p) || StyleDefense.guarding(p)
                || CombatConsumables.using(p))) k.end(p);
        k.advance(p, now);
        if (k.queued != 0) {
            int key = k.queued;
            if (now > k.queuedUntil) k.queued = 0;
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                input(p, key);
            }
        }
        k.sheath(p, now);
        k.silence(p, now);
        k.aftereffects(p, now);
        // The awakened run over water: the soul carries the body.
        if (k.awake && p.isSprinting() && !p.isInWater()) p.fallDistance = Math.min(p.fallDistance, 2);
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    private void advance(ServerPlayer p, long now) {
        if (action == 0 || last == now) return;
        last = now;
        int age = (int) (now - start);
        if (age >= limit) { end(p); return; }
        double power = power(p);
        switch (action) {
            case BASIC -> blow(p, age, power);
            case THROW -> {
                if (age == 5) {
                    Vec3 look = p.getLookAngle();
                    sheath = Sheath.FLYING;
                    since = now;
                    along = look;
                    at = p.getEyePosition().add(0, -.35, 0).add(look.scale(.8));
                    if (clip(p, p.getEyePosition(), at).getType() != HitResult.Type.MISS) at = p.getEyePosition();
                    done.clear();
                    sound(p, p.position(), SoundEvents.TRIDENT_THROW.value(), .8f, 1.35f);
                    sync(p);
                }
            }
            case PIERCE -> {
                if (age < 10) still(p);
                if (age == 11) pierce(p, power);
            }
            case CUT -> {
                if (age == 6 || awake && (age == 9 || age == 12)) cut(p, awake ? (age - 9) / 3 : 0, power);
            }
            case LEAP -> {
                p.fallDistance = 0;
                if (age > 2 && p.onGround()) {
                    fx(p, Effect.LANDING, null, 20, p.position(), Vec3.ZERO);
                    end(p);
                }
            }
            case DIVE -> {
                p.fallDistance = 0;
                if (age >= 2 && (p.onGround() || p.isInWater())) { crash(p, power); return; }
                if (age >= 2) propel(p, aim.scale(.42).add(0, -1.75, 0));
                else propel(p, p.getDeltaMovement().multiply(.3, 0, .3));
            }
            case RECALL -> recall(p, age, power);
            case REQUIEM -> requiem(p, age, power);
            case LULLABY -> lullaby(p, age);
            case HUSH -> {
                still(p);
                if (age == HUSH_AT) {
                    hush = now + HUSH_TICKS;
                    closing = false;
                    hushAt = p.position().add(0, 1, 0);
                    chosen.clear();
                    SlowField.open(new SlowField.Field(p.getUUID(), p.level().dimension(), hushAt, HUSH_RADIUS, hush + 60));
                    announce(p, now, hush + 60);
                    CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, p.getEyePosition().add(p.getLookAngle().scale(2)), p.getLookAngle());
                    fx(p, Effect.HUSH, null, 26, hushAt, Vec3.ZERO);
                    sound(p, hushAt, SoundEvents.BELL_BLOCK, 1.3f, .5f);
                    sound(p, hushAt, SoundEvents.BEACON_DEACTIVATE, 1.1f, .6f);
                    sync(p);
                }
            }
            case FINALE -> {
                still(p);
                if (age == 12) sound(p, p.position(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), .9f, .7f);
                if (age > 12 && age < 32 && age % 5 == 0) sound(p, p.position(), SoundEvents.GRINDSTONE_USE, .10f, 1.8f + age * .006f);
                if (age == FINALE_CLICK) shatter(p, now, power);
            }
            default -> {}
        }
    }

    private void blow(ServerPlayer p, int age, double power) {
        switch (combo) {
            case 1 -> {
                if (age == 0) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, 1.65f);
                if (age == 2) {
                    fx(p, Effect.THRUST, null, 9, Vec3.ZERO, Vec3.ZERO);
                    strike(p, BasicArea.Blow.RAPIER, 1, power * .85);
                }
            }
            case 2 -> {
                if (age == 1) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .55f, 1.35f);
                if (age == 2) fx(p, Effect.SWEEP, null, 9, Vec3.ZERO, Vec3.ZERO);
                if (age == 2 || age == 3 || age == 4) strike(p, BasicArea.Blow.SABRE, (age - 1) / 3.0, power * .95);
            }
            default -> {
                if (age == 2 || age == 5 || age == 7) {
                    int n = age == 2 ? 0 : age == 5 ? 1 : 2;
                    done.clear();
                    sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, 1.6f + n * .14f);
                    fx(p, Effect.FLURRY, null, 8, new Vec3(n, 0, 0), Vec3.ZERO);
                    strike(p, BasicArea.Blow.RAPIER, 1, power * .5);
                }
                if (age == CLICK && sheath == Sheath.WORN) {
                    click(p, 1);
                    fx(p, Effect.CLICK, null, 12, Vec3.ZERO, Vec3.ZERO);
                    if (hush < 0) open(p, power, 1);
                }
            }
        }
    }

    private void strike(ServerPlayer p, BasicArea.Blow blow, double progress, double damage) {
        for (var e : BasicArea.reached(p, blow, progress, done)) {
            done.add(e.getUUID());
            if (hit(p, e, damage, "basic")) note(p, e, 1);
        }
        BasicArea.smash(p, blow, progress, (float) damage, done);
    }

    // ---------------------------------------------------------------- notes: cuts that wait for the click
    private void note(ServerPlayer p, LivingEntity e, int count) {
        if (hush >= 0) return;
        long now = p.level().getGameTime();
        var old = notes.get(e);
        int sum = Math.min(NOTES, (old == null ? 0 : old.count) + count);
        notes.put(e, new Note(sum, now + NOTE_LIFE));
        fx(p, Effect.NOTE, e, NOTE_LIFE, new Vec3(sum, 0, 0), Vec3.ZERO);
        sound(p, e.position(), SoundEvents.NOTE_BLOCK_HARP.value(), .35f, (float) Math.pow(2, new int[]{0, 3, 5, 7, 10, 12}[sum] / 12.0 - .4));
    }

    /** The guard clicks and every waiting cut opens at once. */
    private void open(ServerPlayer p, double power, double force) {
        long now = p.level().getGameTime();
        notes.entrySet().removeIf(entry -> {
            var e = entry.getKey();
            if (!valid(p, e) || entry.getValue().until < now || p.distanceToSqr(e) > 32 * 32) return true;
            int count = entry.getValue().count;
            fx(p, Effect.SLIT, e, 12, Bodies.box(e).getCenter(), new Vec3(count, 0, 0));
            hit(p, e, power * NOTE_POWER * count * force, "notes");
            return true;
        });
    }

    // ---------------------------------------------------------------- the moves
    private void pierce(ServerPlayer p, double power) {
        Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(0, -.25, 0);
        double reach = awake ? 24 : 15, radius = awake ? 1.35 : 1.0;
        Vec3 to = clip(p, from, from.add(look.scale(reach))).getLocation();
        fx(p, Effect.PIERCE, null, 18, from, to);
        sound(p, p.position(), SoundEvents.WIND_CHARGE_BURST.value(), 1.1f, awake ? .7f : .95f);
        sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), .28f, 1.9f);
        CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, from.add(look.scale(2.5)), look);
        Bodies.smash(p, from, to, radius, (float) (power * PIERCE_POWER[awake ? 1 : 0]), null);
        for (var e : line(p, from, to, radius)) {
            if (!hit(p, e, power * PIERCE_POWER[awake ? 1 : 0], "pierce")) continue;
            note(p, e, 1);
            shove(e, look.multiply(1, 0, 1).normalize().scale(awake ? 1.2 : .9).add(0, .28, 0));
            if (awake) freeze(e, 60);
            else stun(p, e, 12, true);
        }
        p.push(-look.x * .28, .06, -look.z * .28);
        p.hurtMarked = true;
    }

    private void cut(ServerPlayer p, int turn, double power) {
        Vec3 look = Vec3.directionFromRotation(p.getXRot() * .85f, p.getYRot() + turn * 15);
        Vec3 from = p.getEyePosition().add(0, -.45, 0).add(look.scale(.7));
        if (clip(p, p.getEyePosition(), from).getType() != HitResult.Type.MISS) from = p.getEyePosition();
        var wave = new Wave(from, look.scale(1.7), awake ? 1.9 : 2.2, awake ? 13 : 11, awake);
        // Where it will die is known beforehand, so that everybody can draw the whole flight.
        Vec3 stop = clip(p, from, from.add(wave.step.scale(wave.life))).getLocation();
        waves.add(wave);
        fx(p, Effect.WAVE, null, wave.life, from, stop);
        sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1, .7f + turn * .08f);
        sound(p, p.position(), SoundEvents.BREEZE_SHOOT, .7f, 1.2f + turn * .1f);
    }

    private void crash(ServerPlayer p, double power) {
        fx(p, Effect.LANDING, null, 24, p.position(), new Vec3(1, 0, 0));
        sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND, .7f, 1.4f);
        for (var e : around(p, p.position(), 3.4)) if (hit(p, e, power * DIVE_POWER, "dive")) {
            note(p, e, 1);
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 13;
        sync(p);
    }

    /** The awakened way to a sheath that lies far away: one step that cuts, and the sheath is worn again. */
    private void recall(ServerPlayer p, int age, double power) {
        if (age != 2) return;
        Vec3 from = p.position(), way = at.subtract(from);
        if (way.length() > 28 || sheath != Sheath.DROPPED) { home(p, true); end(p); return; }
        glide(p, way);
        Vec3 to = p.position();
        fx(p, Effect.DASH, null, 14, from, to);
        sound(p, from, SoundEvents.ENDER_DRAGON_FLAP, .5f, 1.9f);
        sound(p, to, SoundEvents.PLAYER_ATTACK_SWEEP, .8f, 1.8f);
        for (var e : line(p, from.add(0, 1, 0), to.add(0, 1, 0), 1.35)) if (hit(p, e, power * RECALL_POWER, "recall")) note(p, e, 1);
        home(p, true);
        end(p);
    }

    /** A soul as high as a house stands up behind the fencer and does with its blade what the fencer does with the own one. */
    private void requiem(ServerPlayer p, int age, double power) {
        if (age == 5) sound(p, p.position(), SoundEvents.SOUL_ESCAPE.value(), 2, .55f);
        if (age == 8) sound(p, p.position(), SoundEvents.WARDEN_HEARTBEAT, 1.4f, .7f);
        for (int n = 0; n < 3; n++) {
            if (age == REQUIEM_AT[n] - 3) sound(p, p.position(), SoundEvents.ENDER_DRAGON_FLAP, 1.1f, .62f - n * .06f);
            if (age != REQUIEM_AT[n]) continue;
            Vec3 way = Vec3.directionFromRotation(0, p.getYRot()), from = p.position();
            done.clear();
            fx(p, Effect.REAP, null, 22, from, new Vec3(n, p.getYRot(), 0));
            if (n < 2) {
                sound(p, from, SoundEvents.TRIDENT_THUNDER.value(), .45f, 1.5f - n * .2f);
                sound(p, from, SoundEvents.PLAYER_ATTACK_SWEEP, 1.3f, .55f);
                for (var e : around(p, from, REQUIEM_REACH)) {
                    Vec3 to = Bodies.feet(e).subtract(from).multiply(1, 0, 1);
                    // Half a circle ahead, and whoever stands at the feet.
                    if (to.length() > 1.6 && to.normalize().dot(way) < -.05) continue;
                    if (!hit(p, e, power * REQUIEM_POWER[n], "requiem")) continue;
                    note(p, e, 1);
                    // The sweeps gather everybody on the line that the last blow will take.
                    Vec3 middle = from.add(way.scale(Math.clamp(to.dot(way), 2.5, 6))).subtract(e.position()).multiply(1, 0, 1);
                    shove(e, middle.scale(Math.min(.16, .55 / Math.max(.1, middle.length()))).add(0, .18, 0));
                    if (n == 0) stun(p, e, 20, true);
                }
            } else {
                sound(p, from, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2f, .8f);
                sound(p, from, SoundEvents.GLASS_BREAK, 1.1f, .5f);
                Vec3 chest = from.add(0, 1, 0), end = clip(p, chest, chest.add(way.scale(REQUIEM_LINE))).getLocation();
                CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, chest.add(way.scale(4)), way);
                for (var e : line(p, chest, end, 2)) {
                    if (!hit(p, e, power * REQUIEM_POWER[n], "requiem")) continue;
                    note(p, e, 1);
                    // Off the ground for a moment only: whoever is quick can go on from here.
                    if (e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) < 1) e.setDeltaMovement(Vec3.ZERO);
                    shove(e, way.scale(.22).add(0, .44, 0));
                    freeze(e, 80);
                }
            }
        }
    }

    private static final int[] TUNE = {0, 7, 10, 12, 10, 7, 3, 5, 7, 0};

    private void lullaby(ServerPlayer p, int age) {
        still(p);
        if (age >= 4 && age % 4 == 0 && age <= 40) {
            float pitch = (float) Math.pow(2, (TUNE[age / 4 - 1] - 9) / 12.0);
            sound(p, p.position(), SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.1f, pitch);
            sound(p, p.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), .4f, Math.min(2, pitch * 1.5f));
        }
        if (age != 12 && age != 22 && age != 32) return;
        fx(p, Effect.LULL, null, 24, p.position(), new Vec3(10, 0, 0));
        for (var e : around(p, p.position(), 10)) {
            if (age < 32) slow(e, 30, age == 12 ? 1 : 3);
            // Giants only get heavy eyes.
            else if (e.getMaxHealth() > 200) slow(e, 70, 3);
            else {
                stun(p, e, e instanceof ServerPlayer ? 34 : 70, false);
                note(p, e, 2);
                fx(p, Effect.NOTE, e, 70, new Vec3(-1, 0, 0), Vec3.ZERO);
            }
        }
        if (age == 32) for (var friend : p.level().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(10), f -> f == p || p.isAlliedTo(f)))
            friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, false, true));
    }

    // ---------------------------------------------------------------- the silence
    private void finish(ServerPlayer p, long now) {
        action = FINALE;
        combo = 0;
        start = now;
        last = -1;
        limit = 46;
        closing = true;
        hush = now + FINALE_CLICK;
        SlowField.open(new SlowField.Field(p.getUUID(), p.level().dimension(), hushAt, HUSH_RADIUS, hush + 20));
        announce(p, now, hush + 20);
        CombatBuffer.clear(p);
        sync(p);
    }

    private void silence(ServerPlayer p, long now) {
        if (hush < 0) return;
        if (p.isSprinting()) p.setSprinting(false);
        if (closing || now < hush || action != 0) return;
        finish(p, now);
    }

    /** The click. The time runs again and the chosen ones feel every cut as one. */
    private void shatter(ServerPlayer p, long now, double power) {
        Vec3 point = p.getEyePosition().add(p.getLookAngle().scale(2));
        var viewers = new HashSet<ServerPlayer>();
        viewers.add(p);
        for (ServerPlayer other : p.serverLevel().players()) if (other.distanceToSqr(hushAt) < (HUSH_RADIUS + 1) * (HUSH_RADIUS + 1) || chosen.containsKey(other)) viewers.add(other);
        Vec3 center = hushAt;
        quiet(p);
        CombatFeedback.share(p, viewers, CombatFeedback.Kind.SILENCE, point, p.getLookAngle());
        click(p, .7f);
        sound(p, center, SoundEvents.GLASS_BREAK, 1.2f, .55f);
        sound(p, center, SoundEvents.TRIDENT_THUNDER.value(), .7f, 1.5f);
        fx(p, Effect.BREAK, null, 30, center, Vec3.ZERO);
        for (var entry : Map.copyOf(chosen).entrySet()) {
            var e = entry.getKey();
            if (!valid(p, e) || p.distanceToSqr(e) > 80 * 80) continue;
            fx(p, Effect.SLIT, e, 18, Bodies.box(e).getCenter(), new Vec3(6, 0, 0));
            if (!hit(p, e, power * hushPower(entry.getValue()), "hush")) continue;
            int ticks = 160;
            stun(p, e, 20, true);
            bleeding.put(e, now + ticks);
            e.addEffect(new MobEffectInstance(Esgrima.BLEEDING, ticks, 0, false, false, true), p);
            e.addEffect(new MobEffectInstance(Esgrima.BLURRED, 110, 0, false, false, true), p);
        }
        chosen.clear();
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 3, false, false, true));
    }

    /** Gives the time back, whatever the reason. */
    private void quiet(ServerPlayer p) {
        hush = -1;
        closing = false;
        if (SlowField.close(p.getUUID())) announce(p, p.level().getGameTime(), -1);
    }

    private void announce(ServerPlayer p, long now, long until) {
        var area = new Area(p.getUUID(), hushAt, now, until);
        if (until < 0) PacketDistributor.sendToAllPlayers(area);
        else PacketDistributor.sendToPlayersInDimension(p.serverLevel(), area);
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) greet(p); }
    @SubscribeEvent public static void moved(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) greet(p); }
    @SubscribeEvent public static void again(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) greet(p); }
    /** A world that closes takes its silences along, for the single player who opens another one. */
    @SubscribeEvent public static void stopped(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { SlowField.fields(false).clear(); }

    /** Slowed miners dig slowly. */
    @SubscribeEvent public static void dig(PlayerEvent.BreakSpeed e) {
        if (SlowField.slowed(e.getEntity())) e.setNewSpeed(e.getNewSpeed() / SlowField.FACTOR);
    }

    // ---------------------------------------------------------------- the sheath
    private void sheath(ServerPlayer p, long now) {
        if (sheath == Sheath.WORN) return;
        long age = now - since;
        if (sheath == Sheath.FLYING) {
            Vec3 step = along.scale(1.55).add(0, -.012 * age, 0), next = at.add(step);
            if (!p.level().hasChunkAt(BlockPos.containing(next))) { home(p, false); return; }
            BlockHitResult wall = clip(p, at, next);
            Vec3 stop = wall.getLocation();
            LivingEntity first = null;
            double best = Double.MAX_VALUE;
            for (var e : line(p, at, stop, .55)) if (!done.contains(e.getUUID()) && at.distanceToSqr(e.position()) < best) {
                first = e;
                best = at.distanceToSqr(e.position());
            }
            if (first != null) {
                done.add(first.getUUID());
                stop = Bodies.box(first).getCenter();
                if (hit(p, first, power(p) * THROW_POWER[awake ? 1 : 0], "throw")) {
                    note(p, first, 1);
                    stun(p, first, awake ? 34 : 28, false);
                    if (awake) freeze(first, 60);
                }
                sound(p, stop, SoundEvents.PLAYER_ATTACK_KNOCKBACK, .9f, 1.3f);
            }
            at = stop;
            if (first != null || wall.getType() != HitResult.Type.MISS || age >= 13) drop(p, now);
            else sync(p);
            return;
        }
        if (age > SHEATH_LIFE || p.distanceToSqr(at) > 96 * 96) { home(p, false); return; }
        if (awake && age % 10 == 0) {
            for (var e : around(p, at, 3.6)) freeze(e, 25);
            fx(p, Effect.FROST, null, 14, at, new Vec3(3.6, 0, 0));
        }
        Vec3 gap = at.subtract(p.position());
        if (age > 6 && gap.horizontalDistanceSqr() < 1.9 && Math.abs(gap.y) < 2.2 && (action == 0 || action == BASIC || action == LEAP || action == DIVE_LAND)) home(p, true);
    }

    private void drop(ServerPlayer p, long now) {
        Vec3 from = at.subtract(along.scale(.3));
        var floor = clip(p, from, from.add(0, -STICK_REACH, 0));
        if (floor.getType() == HitResult.Type.MISS || floor.getDirection() != Direction.UP) { home(p, false); return; }
        at = floor.getLocation();
        sheath = Sheath.DROPPED;
        since = now;
        fx(p, Effect.STICK, null, 20, at, along);
        sound(p, at, SoundEvents.TRIDENT_HIT_GROUND, .9f, 1.3f);
        sync(p);
    }

    /** @param caught picked up by hand: the guard clicks, the waiting cuts open and the feet get light */
    private void home(ServerPlayer p, boolean caught) {
        if (sheath == Sheath.WORN) return;
        sheath = Sheath.WORN;
        since = p.level().getGameTime();
        if (caught) {
            click(p, 1.1f);
            fx(p, Effect.CATCH, null, 16, p.position(), Vec3.ZERO);
            open(p, power(p), awake ? 1.5 : 1.15);
            if (awake) for (var e : around(p, p.position(), 4.2)) freeze(e, 50);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false, true));
            if (action == 0 || action == BASIC && combo == 0) {
                action = CATCH;
                start = since;
                limit = 12;
            }
        } else sound(p, p.position(), SoundEvents.TRIDENT_RETURN, .8f, 1.3f);
        sync(p);
    }

    // ---------------------------------------------------------------- what goes on by itself
    private void aftereffects(ServerPlayer p, long now) {
        chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
        notes.entrySet().removeIf(n -> n.getValue().until < now || !valid(p, n.getKey()));
        waves.removeIf(wave -> {
            Vec3 next = wave.at.add(wave.step);
            if (!p.level().hasChunkAt(BlockPos.containing(next))) return true;
            BlockHitResult wall = clip(p, wave.at, next);
            Vec3 stop = wall.getLocation(), middle = wave.at.lerp(stop, .5), d = wave.step.normalize();
            double deep = wave.at.distanceTo(stop) / 2 + .9;
            for (var e : Bodies.near(p, new AABB(wave.at, stop).inflate(wave.half + 1), e -> valid(p, e) && !BasicArea.spared(p, e) && !wave.hit.contains(e.getUUID()))) {
                Vec3 to = Bodies.box(e).getCenter().subtract(middle);
                double wide = Bodies.box(e).getXsize() / 2;
                if (Math.abs(to.dot(d)) > deep + wide || Math.abs(to.dot(wave.side)) > wave.half + wide || Math.abs(to.y - d.y * to.dot(d)) > .8 + Bodies.box(e).getYsize() / 2
                        || clip(p, wave.at, Bodies.box(e).getCenter()).getType() != HitResult.Type.MISS) continue;
                wave.hit.add(e.getUUID());
                Vec3 before = e.getDeltaMovement();
                if (!hit(p, e, power(p) * CUT_POWER[wave.cold ? 1 : 0], "cut")) continue;
                note(p, e, 1);
                // The three cold ones hold their prey where the giant can still reach it.
                if (wave.cold && !Bodies.unshaken(e)) e.setDeltaMovement(before.multiply(.3, 1, .3));
                shove(e, d.multiply(1, 0, 1).normalize().scale(wave.cold ? .06 : .30).add(0, wave.cold ? .06 : .20, 0));
                if (!wave.cold) stun(p, e, 10, true);
                if (wave.cold) freeze(e, 60);
            }
            Bodies.smash(p, wave.at, stop, wave.half * .6, (float) (power(p) * CUT_POWER[wave.cold ? 1 : 0]), wave.hit);
            wave.at = stop;
            return --wave.life <= 0 || wall.getType() != HitResult.Type.MISS;
        });
        bleeding.entrySet().removeIf(entry -> {
            var e = entry.getKey();
            if (!valid(p, e) || now >= entry.getValue()) return true;
            if ((entry.getValue() - now) % 20 == 1) {
                var type = p.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(EnxadaSkills.PERIODIC_DAMAGE);
                var source = StyleDeathMessage.source(new DamageSource(type, p), "esgrima_bleed");
                int previous = e.invulnerableTime;
                e.invulnerableTime = 0;
                if (!StyleWeaponEffects.hurt(p, e, source, 3, List.of(), false, true)) e.invulnerableTime = previous;
                p.serverLevel().sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,
                        net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState()), e.getX(), e.getY(.6), e.getZ(), 5, .15, .2, .15, .02);
            }
            return false;
        });
    }

    /** What happens around the fighter while a mode begins. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 12) { click(p, .6f); k.fx(p, Effect.CLICK, null, 14, Vec3.ZERO, Vec3.ZERO); }
            if (age == 23) { k.fx(p, Effect.SOUL, null, 28, p.position(), Vec3.ZERO); sound(p, p.position(), SoundEvents.SOUL_ESCAPE.value(), 1.6f, .7f); }
            if (age == 26 || age == 34 || age == 42) sound(p, p.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1, (float) Math.pow(2, ((age - 26) / 8 * 3 - 9) / 12.0));
            if (age == 50) sound(p, p.position(), SoundEvents.WARDEN_HEARTBEAT, 1.6f, 1.3f);
            if (age == IMPACT) {
                k.fx(p, Effect.FROST, null, 40, p.position(), new Vec3(18, 1, 0));
                sound(p, p.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.2f, .7f);
                sound(p, p.position(), SoundEvents.GLASS_BREAK, 1, .6f);
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            return;
        }
        int draw = (int) Math.round(Math.max(0, timing(EnxadaAnimationTiming.transition(phase, mode)).draw()) * 20);
        if (phase.equals("DRAWING") && age == 6) sound(p, p.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), .8f, 1.1f);
        if (phase.equals("DRAWING") && age == 23) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, 1.7f);
        if (age == (phase.equals("UPGRADING") ? 10 : draw)) {
            k.fx(p, Effect.REVERENCE, null, 16, p.position(), Vec3.ZERO);
            sound(p, p.position(), SoundEvents.TRIDENT_RETURN, .7f, 1.8f);
            sound(p, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1.4f);
        }
    }

    static void goodbye(ServerPlayer p, StyleMode mode, long age) {
        int shut = (int) Math.round(timing(mode == StyleMode.SIMPLE ? "exit_mode_simple" : "exit_mode").sheath() * 20);
        if (age == shut) {
            click(p, 1);
            fx(p, Effect.CLICK, null, 12, false, Vec3.ZERO, Vec3.ZERO);
        }
    }

    // ---------------------------------------------------------------- helpers
    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    private static BlockHitResult clip(ServerPlayer p, Vec3 a, Vec3 b) {
        return p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    private static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 to, double radius) {
        return Bodies.near(p, new AABB(from, to).inflate(radius), e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            AABB box = Bodies.box(e).inflate(radius);
            return (box.contains(from) || box.clip(from, to).isPresent()) && clip(p, from, Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS;
        });
    }

    private static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius) {
        return Bodies.near(p, new AABB(center, center).inflate(radius, 3, radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && Bodies.feet(e).subtract(center).horizontalDistance() <= radius + Bodies.box(e).getXsize() / 2
                && clip(p, center.add(0, 1, 0), Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS);
    }

    private static void propel(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    private static void still(ServerPlayer p) {
        if (p.onGround()) p.setDeltaMovement(0, p.getDeltaMovement().y, 0);
    }

    /** Half a block at a time, over steps and up to the first wall. */
    private static void glide(ServerPlayer p, Vec3 way) {
        int n = Math.max(1, (int) Math.ceil(way.length() * 2));
        Vec3 part = way.scale(1.0 / n), pos = p.position();
        AABB box = p.getBoundingBox();
        for (int i = 0; i < n; i++) {
            Vec3 move = Entity.collideBoundingBox(p, part, box, p.level(), List.of());
            if (move.distanceToSqr(part) > 1e-5) {
                Vec3 up = Entity.collideBoundingBox(p, new Vec3(0, 1.05, 0), box, p.level(), List.of());
                Vec3 over = Entity.collideBoundingBox(p, part, box.move(up), p.level(), List.of());
                if (over.horizontalDistanceSqr() <= move.horizontalDistanceSqr() + 1e-5) break;
                move = up.add(over);
                move = move.add(Entity.collideBoundingBox(p, new Vec3(0, -1.05, 0), box.move(move), p.level(), List.of()));
            }
            if (!p.level().hasChunkAt(BlockPos.containing(pos.add(move))) || !p.level().getWorldBorder().isWithinBounds(BlockPos.containing(pos.add(move)))) break;
            pos = pos.add(move);
            box = box.move(move);
        }
        p.connection.teleport(pos.x, pos.y, pos.z, p.getYRot(), p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
    }

    private static void shove(LivingEntity e, Vec3 push) {
        double hold = 1 - Math.clamp(e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (hold <= 0 || Bodies.unshaken(e)) return;
        e.push(push.x * hold, push.y * hold, push.z * hold);
        e.hurtMarked = true;
    }

    private static void slow(LivingEntity e, int ticks, int level) { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false, true)); }

    private static void freeze(LivingEntity e, int ticks) {
        slow(e, ticks, 2);
        if (e.canFreeze()) e.setTicksFrozen(Math.max(e.getTicksFrozen(), Math.min(e.getTicksRequiredToFreeze() - 1, ticks * 2 + 40)));
    }

    /** The first stuns of a chain hold, later ones do not, so nobody is kept for ever. */
    private void stun(ServerPlayer p, LivingEntity e, int ticks, boolean moving) {
        var chain = chains.get(e);
        if (chain != null && ++chain.stuns > CHAIN_STUNS) return;
        if (moving) SantoryuSkills.stunWithMomentum(e, ticks);
        else SantoryuSkills.stun(e, ticks);
    }

    /** While the own silence lasts nobody feels anything yet: the blow only chooses. */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        if (hush >= 0) {
            chosen.merge(e, 1, Integer::sum);
            fx(p, Effect.NOTE, e, (int) Math.max(20, hush + 40 - p.level().getGameTime()), new Vec3(Math.min(NOTES, chosen.get(e)), 1, 0), Vec3.ZERO);
            sound(p, e.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), .5f, .7f + .12f * Math.min(6, chosen.get(e)));
            return true;
        }
        boolean skill = !id.equals("basic") && !id.equals("notes") && !id.equals("hush");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack sword = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(sword)), "esgrima_" + id);
        int old = e.invulnerableTime;
        e.invulnerableTime = 0;
        int energy = SantoryuSkills.energy(p);
        boolean ok = SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, !id.equals("basic"), List.of(sword));
        if (!ok) {
            e.invulnerableTime = old;
            return false;
        }
        if (id.equals("hush") || skill && ++repaid > REPAID_BLOWS) SantoryuSkills.spendEnergy(p, Math.max(0, SantoryuSkills.energy(p) - energy));
        if (!id.equals("notes")) landed = true;
        if (chain != null) {
            if (skill) chain.moves.add(id);
            chain.until = p.level().getGameTime() + CHAIN_TICKS;
        }
        return true;
    }

    /** What the tests look at. */
    static Map<LivingEntity, Integer> chosen(ServerPlayer p) { return Map.copyOf(of(p).chosen); }
    static Status peek(ServerPlayer p) { return of(p).snapshot(p); }
}
