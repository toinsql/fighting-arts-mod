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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Quilha.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class QuilhaSkills {
    private static final Map<ServerPlayer, QuilhaSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_quilha_";

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int repaid, queued;
    private long queuedUntil;
    private Vec3 aim = Vec3.ZERO;
    /** Quem este golpe ja acertou. Limpe com done.clear() quando a skill tem mais de um golpe. */
    private final Set<UUID> done = new HashSet<>();
    private final List<Wave> waves = new ArrayList<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    /** Um corte que voa sozinho. */
    private static final class Wave {
        Vec3 at;
        final Vec3 step, side;
        final boolean awake;
        final Set<UUID> hit = new HashSet<>();
        int life;

        Wave(Vec3 at, Vec3 step, int life, boolean awake) {
            this.at = at;
            this.step = step;
            this.life = life;
            this.awake = awake;
            Vec3 across = step.cross(new Vec3(0, 1, 0));
            side = across.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : across.normalize();
        }
    }

    private QuilhaSkills() {}

    // ================================================================ AS SKILLS. Mexa aqui.

    /** Combo do clique: tres golpes. O alcance de cada um esta em BasicArea.Blow.QUILHA_1 a QUILHA_3. */
    private void blow(ServerPlayer p, int age, double power) {
        if (age == 0) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, combo == 3 ? .8f : 1.2f + combo * .1f);
        if (age == BLOW_AT[combo] - 1) fx(p, Effect.SWING, 9, combo, Vec3.ZERO, Vec3.ZERO);
        if (age < BLOW_AT[combo] || age > BLOW_AT[combo] + 2) return;
        var area = combo == 1 ? BasicArea.Blow.QUILHA_1 : combo == 2 ? BasicArea.Blow.QUILHA_2 : BasicArea.Blow.QUILHA_3;
        for (var e : BasicArea.reached(p, area, (age - BLOW_AT[combo] + 1) / 3.0, done)) {
            done.add(e.getUUID());
            hit(p, e, power * BLOW_POWER[combo], "basic");
        }
    }

    /** Tecla 1: um corte que voa. Desperta: tres em leque. */
    private void wave(ServerPlayer p, int age) {
        for (int n = 0; n < (awake ? 3 : 1); n++) {
            if (age != WAVE_AT[n]) continue;
            Vec3 look = Vec3.directionFromRotation(p.getXRot() * .85f, p.getYRot() + (awake ? (n - 1) * 15 : 0));
            Vec3 from = p.getEyePosition().add(0, -.45, 0).add(look.scale(.7));
            if (clip(p, p.getEyePosition(), from).getType() != HitResult.Type.MISS) from = p.getEyePosition();
            var wave = new Wave(from, look.scale(WAVE_SPEED), awake ? 13 : 11, awake);
            waves.add(wave);
            // O fim do voo ja e conhecido, entao o desenho recebe o caminho inteiro.
            fx(p, Effect.WAVE, wave.life, n, from, clip(p, from, from.add(wave.step.scale(wave.life))).getLocation());
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1, .7f + n * .08f);
            sound(p, p.position(), SoundEvents.BREEZE_SHOOT, .7f, 1.2f + n * .1f);
        }
    }

    /** Tecla 2: carrega meio segundo parado e atravessa tudo em linha reta. */
    private void thrust(ServerPlayer p, int age, double power) {
        if (age == 0) {
            fx(p, Effect.CHARGE, THRUST_AT + 3, 0, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, .9f, awake ? .8f : 1.1f);
        }
        if (age < THRUST_AT) still(p);
        if (age != THRUST_AT) return;
        Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(0, -.25, 0);
        Vec3 to = clip(p, from, from.add(look.scale(THRUST_REACH[awake ? 1 : 0]))).getLocation();
        fx(p, Effect.THRUST, 18, 0, from, to);
        sound(p, p.position(), SoundEvents.WIND_CHARGE_BURST.value(), 1.1f, awake ? .7f : .95f);
        sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), .28f, 1.9f);
        CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, from.add(look.scale(2.5)), look);
        for (var e : line(p, from, to, awake ? 1.35 : 1)) {
            if (!hit(p, e, power * THRUST_POWER[awake ? 1 : 0], "2")) continue;
            shove(e, look.multiply(1, 0, 1).normalize().scale(awake ? 1.2 : .9).add(0, .28, 0));
            stun(p, e, 12, true);
        }
    }

    /** Tecla 3: golpe no chao que pega todo mundo em volta e levanta. Desperto: um segundo estouro maior. */
    private void blast(ServerPlayer p, int age, double power) {
        boolean second = awake && age == BLAST_AT + 7;
        if (age != BLAST_AT && !second) return;
        double radius = BLAST_RADIUS * (second ? 1.5 : 1);
        done.clear();
        fx(p, Effect.BLAST, 24, second ? 1 : 0, p.position(), new Vec3(radius, 0, 0));
        sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND, .9f, second ? .8f : 1.2f);
        for (var e : around(p, p.position(), radius)) {
            if (!hit(p, e, power * BLAST_POWER[awake ? 1 : 0] * (awake ? .5 : 1), "3")) continue;
            // Vem outro estouro: quem apanhou do primeiro fica no lugar.
            if (awake && !second) gather(e, e.position());
            else shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.30).add(0, .42, 0));
            stun(p, e, 14, true);
        }
    }

    /** Tecla 5: rajada que anda com o jogador. O ultimo golpe joga longe. */
    private void flurry(ServerPlayer p, int age, double power) {
        for (int n = 0; n < FLURRY_AT.length; n++) {
            if (age != FLURRY_AT[n]) continue;
            boolean end = n == FLURRY_AT.length - 1;
            Vec3 way = Vec3.directionFromRotation(0, p.getYRot());
            done.clear();
            fx(p, Effect.FLURRY, 12, n, p.position(), way);
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1, .9f + n * .12f);
            if (end) CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, p.getEyePosition().add(way.scale(2)), way);
            for (var e : around(p, p.position().add(way.scale(2)), end ? 3.4 : 2.8)) {
                if (!hit(p, e, power * FLURRY_POWER[n], "5")) continue;
                // Os primeiros seguram o alvo na frente. Sem isso ele voa e os outros golpes erram.
                if (end) shove(e, way.scale(1.1).add(0, .36, 0));
                else gather(e, p.position().add(way.scale(2)));
                if (n == 0 || n == 2) stun(p, e, 16, true);
            }
        }
    }

    /** Tecla 6: apoio. Tres ondas deixam inimigos lentos. A ultima atordoa e cura voce e os aliados. */
    private void chant(ServerPlayer p, int age) {
        still(p);
        for (int n = 0; n < CHANT_AT.length; n++) {
            if (age != CHANT_AT[n]) continue;
            fx(p, Effect.CHANT, 24, n, p.position(), new Vec3(CHANT_RADIUS, 0, 0));
            sound(p, p.position(), SoundEvents.BELL_RESONATE, .7f, .9f + n * .2f);
            for (var e : around(p, p.position(), CHANT_RADIUS)) {
                if (n < 2 || e.getMaxHealth() > 200) slow(e, 40, 1 + n);
                else stun(p, e, e instanceof ServerPlayer ? 30 : 60, false);
            }
            if (n == 2) for (var friend : p.level().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(CHANT_RADIUS), f -> f == p || p.isAlliedTo(f)))
                friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, false, true));
        }
    }

    /** Tecla 7: a mais cara e a mais forte. Junta energia parado e estoura em volta. */
    private void finish(ServerPlayer p, int age, double power) {
        still(p);
        if (age == 0) {
            fx(p, Effect.GATHER, FINISH_AT, 0, p.position(), new Vec3(FINISH_RADIUS, 0, 0));
            sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1, 1.2f);
        }
        if (age != FINISH_AT) return;
        fx(p, Effect.FINISH, 34, 0, p.position(), new Vec3(FINISH_RADIUS, 0, 0));
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
        sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, .7f);
        sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), .8f, .9f);
        for (var e : around(p, p.position(), FINISH_RADIUS)) {
            if (!hit(p, e, power * FINISH_POWER, "7")) continue;
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.9).add(0, .55, 0));
            stun(p, e, 20, true);
        }
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 8) {
                k.fx(p, Effect.GATHER, IMPACT - 8, 1, p.position(), new Vec3(6, 0, 0));
                sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 1, .7f);
            }
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 40, 0, p.position(), new Vec3(18, 0, 0));
                sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), 1.2f, .7f);
                sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .8f);
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            return;
        }
        double draw = timing(EnxadaAnimationTiming.transition(phase, mode)).draw();
        if (age == Math.round(Math.max(.5, draw) * 20)) {
            k.fx(p, Effect.READY, 16, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), SoundEvents.TRIDENT_RETURN, .7f, 1.6f);
        }
    }

    // ================================================================ O MOTOR. So mexa se a skill pedir uma regra nova.

    private static QuilhaSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new QuilhaSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.action = k.queued = 0;
        k.waves.clear();
        k.chains.clear();
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, ready);
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher, of(p).snapshot(p)); }

    /** Manda um desenho para todos que veem o jogador. Vec3.ZERO em from quer dizer "siga o jogador". */
    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(kind, p.getId(), p.level().getGameTime(), ticks, awake, n, from, to));
    }

    private static void sound(ServerPlayer p, Vec3 at, SoundEvent sound, float volume, float pitch) {
        p.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && (k.action > 0 && k.action < BASIC || k.action == DIVE);
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.action == 0 || k.action == LEAP || k.action == BASIC || k.action == DIVE_LAND || k.open(p));
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) {
        return (landed || fliesAlone(action)) && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        k.action = 0;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        action = combo = 0;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.QUILHA || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.QUILHA) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (k.action != 0 && k.action != DIVE_LAND && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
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
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = TICKS[key][k.awake ? 1 : 0];
        if (leap != null) {
            if (p.isFallFlying()) p.stopFallFlying();
            p.setOnGround(false);
            propel(p, leap.velocity());
            p.fallDistance = 0;
            k.fx(p, Effect.LAUNCH, 18, 0, p.position(), leap.velocity());
            sound(p, p.position(), SoundEvents.BREEZE_JUMP, .6f, 1.35f);
        }
        sync(p);
        k.advance(p, now);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        action = key;
        start = now;
        last = -1;
        combo = repaid = queued = 0;
        landed = false;
        awake = s.mode() == StyleMode.AWAKENED;
        done.clear();
    }

    /** Clique: golpe do combo, ou o mergulho quando esta no salto. */
    static void basic(ServerPlayer p, StyleState s) {
        var k = of(p);
        if (!canBasic(p)) return;
        long now = p.level().getGameTime();
        if (k.action == LEAP) {
            if (now - k.start < 7 || p.onGround()) return;
            k.begin(p, s, DIVE, now);
            k.limit = 60;
            k.aim = Vec3.directionFromRotation(0, p.getYRot());
            sound(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), .5f, 1.5f);
            sync(p);
            return;
        }
        k.begin(p, s, BASIC, now);
        k.combo = s.combo();
        k.limit = RECOVERY[k.combo];
        sync(p);
        k.advance(p, now);
    }

    static void tick(ServerPlayer p, long now) {
        var k = of(p);
        if (k.action != 0 && (CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p))) k.end(p);
        k.advance(p, now);
        if (k.queued != 0) {
            int key = k.queued;
            if (now > k.queuedUntil) k.queued = 0;
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                input(p, key);
            }
        }
        k.chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
        k.fly(p);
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
            case WAVE -> wave(p, age);
            case THRUST -> thrust(p, age, power);
            case BLAST -> blast(p, age, power);
            case FLURRY -> flurry(p, age, power);
            case CHANT -> chant(p, age);
            case FINISH -> finish(p, age, power);
            case LEAP -> {
                p.fallDistance = 0;
                if (age > 2 && p.onGround()) {
                    fx(p, Effect.LANDING, 20, 0, p.position(), Vec3.ZERO);
                    end(p);
                }
            }
            case DIVE -> {
                p.fallDistance = 0;
                if (age >= 2 && (p.onGround() || p.isInWater())) { crash(p, power); return; }
                if (age >= 2) propel(p, aim.scale(.42).add(0, -1.75, 0));
                else propel(p, p.getDeltaMovement().multiply(.3, 0, .3));
            }
            default -> {}
        }
    }

    private void crash(ServerPlayer p, double power) {
        fx(p, Effect.LANDING, 24, 1, p.position(), Vec3.ZERO);
        sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND, .8f, 1.2f);
        for (var e : around(p, p.position(), 3.4)) if (hit(p, e, power * DIVE_POWER, "dive")) {
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 13;
        sync(p);
    }

    /** Leva os cortes voadores adiante, para no bloco e acerta cada alvo uma vez. */
    private void fly(ServerPlayer p) {
        waves.removeIf(wave -> {
            Vec3 next = wave.at.add(wave.step);
            if (!p.level().hasChunkAt(BlockPos.containing(next))) return true;
            BlockHitResult wall = clip(p, wave.at, next);
            Vec3 stop = wall.getLocation(), middle = wave.at.lerp(stop, .5), d = wave.step.normalize();
            double deep = wave.at.distanceTo(stop) / 2 + .9;
            for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(wave.at, stop).inflate(WAVE_WIDE + 1), e -> valid(p, e) && !BasicArea.spared(p, e) && !wave.hit.contains(e.getUUID()))) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(middle);
                double wide = e.getBbWidth() / 2;
                if (Math.abs(to.dot(d)) > deep + wide || Math.abs(to.dot(wave.side)) > WAVE_WIDE + wide || Math.abs(to.y - d.y * to.dot(d)) > .8 + e.getBbHeight() / 2
                        || clip(p, wave.at, e.getBoundingBox().getCenter()).getType() != HitResult.Type.MISS) continue;
                wave.hit.add(e.getUUID());
                if (!hit(p, e, power(p) * WAVE_POWER[wave.awake ? 1 : 0], "1")) continue;
                shove(e, d.multiply(1, 0, 1).normalize().scale(.30).add(0, .20, 0));
                stun(p, e, 10, true);
            }
            wave.at = stop;
            return --wave.life <= 0 || wall.getType() != HitResult.Type.MISS;
        });
    }

    // ================================================================ FERRAMENTAS para escrever skills

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    /** Primeiro bloco solido entre dois pontos. */
    private static BlockHitResult clip(ServerPlayer p, Vec3 a, Vec3 b) {
        return p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    /** Quem esta numa linha grossa, sem parede no meio. */
    private static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 to, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(radius), e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            AABB box = e.getBoundingBox().inflate(radius);
            return (box.contains(from) || box.clip(from, to).isPresent()) && clip(p, from, e.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS;
        });
    }

    /** Quem esta em volta de um ponto, sem parede no meio. */
    private static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 3, radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && e.position().subtract(center).horizontalDistance() <= radius + e.getBbWidth() / 2
                && clip(p, center.add(0, 1, 0), e.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS);
    }

    /** Muda a velocidade do proprio jogador e avisa o cliente dele. */
    private static void propel(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    private static void still(ServerPlayer p) { if (p.onGround()) p.setDeltaMovement(0, p.getDeltaMovement().y, 0); }

    /** Empurra respeitando a resistencia do alvo. */
    private static void shove(LivingEntity e, Vec3 push) {
        double hold = 1 - Math.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (hold <= 0) return;
        e.push(push.x * hold, push.y * hold, push.z * hold);
        e.hurtMarked = true;
    }

    /** Segura quem vai levar mais golpes: tira o empurrao do dano e puxa de leve para um lugar. */
    private static void gather(LivingEntity e, Vec3 spot) {
        if (e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) return;
        e.setDeltaMovement(Vec3.ZERO);
        Vec3 way = spot.subtract(e.position()).multiply(1, 0, 1);
        shove(e, way.scale(Math.min(.2, .5 / Math.max(.1, way.length()))).add(0, .06, 0));
    }

    private static void slow(LivingEntity e, int ticks, int level) { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false, true)); }

    /** Atordoa. So os dois primeiros de um combo seguram. moving = o corpo continua voando com o empurrao. */
    private void stun(ServerPlayer p, LivingEntity e, int ticks, boolean moving) {
        var chain = chains.get(e);
        if (chain != null && ++chain.stuns > CHAIN_STUNS) return;
        if (moving) SantoryuSkills.stunWithMomentum(e, ticks);
        else SantoryuSkills.stun(e, ticks);
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.quilha_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "quilha_" + id);
        int old = e.invulnerableTime, energy = SantoryuSkills.energy(p);
        e.invulnerableTime = 0;
        if (!SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, skill, List.of(weapon))) {
            e.invulnerableTime = old;
            return false;
        }
        // Um grupo de inimigos nao paga a skill inteira de volta.
        if (skill && ++repaid > REPAID_BLOWS) SantoryuSkills.spendEnergy(p, Math.max(0, SantoryuSkills.energy(p) - energy));
        landed = true;
        if (chain != null) {
            if (skill) chain.moves.add(id);
            chain.until = p.level().getGameTime() + CHAIN_TICKS;
        }
        return true;
    }

    /** O que os testes olham. */
    static Status peek(ServerPlayer p) { return of(p).snapshot(p); }
}
