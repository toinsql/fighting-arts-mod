package fightingarts;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Flowery.*;

/**
 * As skills no servidor. So este arquivo e o FloweryGarden decidem quem apanha e quanto. Caminho de uma tecla: input (pode?) ->
 * begin (comeca) -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end. O que ele planta
 * (bambu, espinho, amigos, copias) mora em FloweryGarden, com relogio proprio.
 */
public final class FlowerySkills {
    private static final Map<ServerPlayer, FlowerySkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_flowery_";

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int queued;
    private final int[] repaid = new int[1];
    private long queuedUntil;
    private Vec3 aim = Vec3.ZERO, takeoff = Vec3.ZERO;
    /** Quem este golpe ja acertou. */
    private final Set<UUID> done = new HashSet<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();

    private LivingEntity mark;
    private Vec3 spot = Vec3.ZERO;
    /** Ate quando ele esta fora de cena na Ultima Jarona, e ate quando nada o machuca. */
    private long gone, safeUntil;
    /** No Branco: cores acesas, ate quando, e o que aconteceu nesta Jarona. */
    private int lit;
    /** A segunda barra, que abre a Fonte Escura. */
    private int dark;
    private long litUntil;
    private boolean pressed, feint, charged;

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    private FlowerySkills() {}

    // ================================================================ AS SKILLS

    /** Clique: chute de frente, chute girado e uma voadora curta. */
    private void blow(ServerPlayer p, int age) {
        if (age == 0) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .6f, combo == 3 ? .8f : .95f + .25f * combo);
        if (combo == 3 && age == 3) {
            Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
            // Com alguem colado o pulo e curto, para o pe chegar nele e nao a cabeca.
            var close = lock(p, 5);
            double hop = close == null ? .52 : Math.clamp((close.position().subtract(p.position()).horizontalDistance() - 1.4) * .2, .08, .52);
            propel(p, flat.scale(hop).add(0, .14, 0));
            sound(p, p.position(), SoundEvents.BREEZE_JUMP, .5f, 1.5f);
        }
        if (age == BLOW_AT[combo] - 1) fx(p, Effect.SWING, 10, combo, Vec3.ZERO, Vec3.ZERO);
        if (age < BLOW_AT[combo] || age > BLOW_AT[combo] + 2) return;
        var area = combo == 1 ? BasicArea.Blow.FLOWERY_1 : combo == 2 ? BasicArea.Blow.FLOWERY_2 : BasicArea.Blow.FLOWERY_3;
        for (var e : BasicArea.reached(p, area, (age - BLOW_AT[combo] + 1) / 3.0, done)) {
            done.add(e.getUUID());
            if (strike(p, e, BLOW_POWER[combo], "basic") && combo == 3) shove(e, p.getLookAngle().multiply(1, 0, 1).normalize().scale(.35).add(0, .12, 0));
        }
    }

    /** Quem esta mais perto da mira, ate reach blocos. */
    private LivingEntity lock(ServerPlayer p, double reach) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double most = .80;
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), e -> valid(p, e) && !BasicArea.spared(p, e) && PaperProps.open(p, eye, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double far = to.length(), near = to.normalize().dot(look);
            // De perto a mira e mais larga.
            if (far > reach + e.getBbWidth() || near < (far < 3 ? .3 : .80)) continue;
            double score = near - far * .012;
            if (best == null || score > most) { best = e; most = score; }
        }
        return best;
    }

    private Vec3 chest() { return mark != null && mark.isAlive() && !mark.isRemoved() ? spot = mark.getBoundingBox().getCenter() : spot; }

    private double omega() { return charged ? OMEGA : 1; }

    /** Golpe do proprio corpo. */
    private boolean strike(ServerPlayer p, LivingEntity e, double times, String id) { return hit(p, e, times * power(p), id, repaid, true); }

    /** Enche a segunda barra. So desperto, e so com a fonte fechada. */
    private void darken(ServerPlayer p, int by) {
        var s = StyleService.current(p);
        if (dark >= DARK_FULL || s == null || s.mode() != StyleMode.AWAKENED || FloweryFountain.of(p) != null) return;
        dark = Math.min(DARK_FULL, dark + by);
        if (dark == DARK_FULL) {
            sound(p, p.position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 1, .6f);
            sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, .6f);
        }
        sync(p);
    }

    static void debugFillDark(ServerPlayer p) { debugDark(p, DARK_FULL); }

    static void debugDark(ServerPlayer p, int amount) {
        of(p).dark = amount;
        sync(p);
    }

    /** V outra vez, ja desperto e com a segunda barra cheia: ele salta e crava a faca no chao. */
    static boolean plunge(ServerPlayer p) {
        var k = of(p);
        var s = StyleService.current(p);
        if (k.dark < DARK_FULL || s == null || s.mode() != StyleMode.AWAKENED || !p.onGround() || FloweryFountain.of(p) != null
                || k.action != 0 && k.action != CONDUCT && !k.open(p) && k.action != BASIC || !StyleService.canAct(p, StyleId.FLOWERY)) return false;
        long now = p.level().getGameTime();
        k.begin(p, s, PLUNGE, now);
        k.dark = 0;
        k.limit = PLUNGE_TICKS;
        k.safeUntil = now + PLUNGE_TICKS + 10;
        sync(p);
        k.advance(p, now);
        return true;
    }

    private void plunge(ServerPlayer p, int age) {
        p.fallDistance = 0;
        if (age == 0) {
            sound(p, p.position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 1, .5f);
            fx(p, Effect.PLUNGE, PLUNGE_TICKS + 20, 0, p.position(), new Vec3(p.getYRot(), FloweryFountain.spot(p), 0));
        }
        if (age == 7) sound(p, p.position(), SoundEvents.BREEZE_JUMP, 1, .7f);
        if (age == PLUNGE_AT - 6) sound(p, p.position(), SoundEvents.TRIDENT_THROW.value(), 1, .6f);
        if (age < PLUNGE_AT + 6) p.setDeltaMovement(0, Math.min(0, p.getDeltaMovement().y), 0);
        if (age == PLUNGE_AT) sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .6f);
        // A rachadura chega, a fonte nasce nas costas dele e joga ele para a frente.
        if (age == PLUNGE_AT + 5) FloweryFountain.open(p);
        if (age == PLUNGE_AT + 7) propel(p, Vec3.directionFromRotation(0, p.getYRot()).scale(.42).add(0, .30, 0));
    }

    /** Acende uma cor. */
    private void light(ServerPlayer p) {
        lit = Math.min(COLORS, lit + 1);
        darken(p, DARK_WHITE);
        litUntil = p.level().getGameTime() + COLOR_TICKS;
        fx(p, Effect.PRESS, 14, lit, Vec3.ZERO, Vec3.ZERO);
        // Um degrau da escala por cor.
        sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, (float) Math.pow(2, (new int[]{0, 2, 4, 5, 7, 9, 11}[lit - 1] - 5) / 12.0));
        if (lit == COLORS) sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, .8f, 1.6f);
    }

    /**
     * Tecla 1. Agacha azul, pisca branco, voa. Apertar no branco acende uma cor e emenda a proxima. Duas batidas rapidas na tecla
     * soltam uma sombra na frente: a finta. Se o alvo levanta a guarda no branco, ele cai.
     */
    private void jarona(ServerPlayer p, int age) {
        int beat = beat(combo, feint), from = TAKEOFF[beat];
        if (age == 0) {
            seek(p);
            if (!feint) sound(p, p.position(), SoundEvents.BREEZE_INHALE, .7f, 1.3f);
        }
        if (feint && age == 5) {
            // A sombra chega. Quem estava de guarda desce a guarda para ela.
            if (mark != null && valid(p, mark)) {
                if (StyleDefense.raised(mark) >= 0) { StyleDefense.drop(mark); SantoryuSkills.stun(mark, 8); }
                else slow(mark, 14, 2);
            }
            sound(p, chest(), SoundEvents.ENDER_EYE_DEATH, .6f, 1.7f);
        }
        if (age == WHITE_AT[beat]) sound(p, p.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, .5f, 1.7f);
        if (age < from) {
            // Nas emendadas ele ainda esta voltando do quique.
            if (combo == 0) p.setDeltaMovement(p.getDeltaMovement().multiply(.45, 1, .45));
            else p.fallDistance = 0;
            return;
        }
        if (age == from) {
            Vec3 way = chest().subtract(p.position().add(0, 1, 0));
            aim = way.lengthSqr() < .2 ? p.getLookAngle() : way.normalize();
            aim = new Vec3(aim.x, Math.clamp(aim.y, -.6, .5), aim.z).normalize();
            takeoff = p.position();
            fx(p, Effect.DASH, FLIGHT + 14, combo, p.position(), aim);
            sound(p, p.position(), SoundEvents.BREEZE_SHOOT, 1, .8f + .07f * combo);
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, .8f, .8f + .07f * combo);
        }
        p.fallDistance = 0;
        int flown = age - from;
        if (flown >= FLIGHT) { next(p, false); return; }
        var path = flight(p, flown);
        for (var at : path) if (FloweryGarden.pass(p, at)) {
            SantoryuSkills.refundEnergy(p, BLUE_ENERGY);
            light(p);
        }
        propel(p, aim.scale(FLIGHT_SPEED).add(0, flown == 0 ? .08 : .03, 0));
        List<LivingEntity> hit = List.of();
        for (var at : path) if (hit.isEmpty()) hit = near(p, at.add(0, 1, 0).add(aim.scale(1.1)), 1.7);
        if (hit.isEmpty()) return;
        long white = start + WHITE_AT[beat];
        boolean any = false, refused = false;
        double times = (combo == 0 ? JARONA_POWER[awake ? 1 : 0] : combo == COLORS - 1 ? JARONA_SEVENTH : JARONA_NEXT[awake ? 1 : 0]) * omega();
        for (var e : hit) {
            boolean guarded = StyleDefense.raised(e) >= white;
            if (!strike(p, e, times, "1")) { refused |= guarded; continue; }
            any = true;
            gather(e, e.position());
            // Pouco tempo preso: no branco seguinte ele ja pode se defender.
            stun(p, e, combo == 0 ? 9 : 7, true);
        }
        if (refused && !any) { tumble(p); return; }
        if (!any) { next(p, false); return; }
        fx(p, Effect.CLASH, 26, combo, hit.getFirst().getBoundingBox().getCenter(), aim);
        sound(p, p.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1, .8f + .08f * combo);
        sound(p, p.position(), SoundEvents.MACE_SMASH_AIR, .8f, 1 + .08f * combo);
        if (combo == COLORS - 1) CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, hit.getFirst().getBoundingBox().getCenter(), aim);
        next(p, true);
    }

    /** O alvo da proxima Jarona: o mesmo, ou quem estiver na mira. */
    private void seek(ServerPlayer p) {
        if (mark == null || !valid(p, mark) || mark.distanceTo(p) > 14) mark = lock(p, 14);
        spot = mark == null ? p.getEyePosition().add(p.getLookAngle().scale(9)) : mark.getBoundingBox().getCenter();
    }

    /** Uma Jarona acabou: ele quica para tras no alvo, e vem outra se apertou no branco. */
    private void next(ServerPlayer p, boolean hit) {
        boolean more = pressed && combo + 1 < JARONAS[awake ? 1 : 0] && SantoryuSkills.spendEnergy(p, JARONA_MORE);
        int n = combo;
        landed = hit;
        start = p.level().getGameTime();
        pressed = feint = false;
        last = start;
        if (more) {
            combo = n + 1;
            seek(p);
            propel(p, hit ? aim.multiply(-.40, 0, -.40).add(0, .30, 0) : aim.multiply(.10, 0, .10).add(0, .22, 0));
            sync(p);
            return;
        }
        action = SKID;
        combo = hit ? 1 : 0;
        limit = hit ? 12 : 13;
        propel(p, hit ? aim.multiply(-.32, 0, -.32).add(0, .36, 0) : aim.multiply(.45, 0, .45).add(0, .05, 0));
        sync(p);
    }

    /** Defenderam no branco. */
    private void tumble(ServerPlayer p) {
        fx(p, Effect.FALL, 24, 0, p.position().add(0, 1, 0), aim);
        sound(p, p.position(), SoundEvents.SHIELD_BREAK, .8f, 1.1f);
        propel(p, aim.multiply(-.5, 0, -.5).add(0, .36, 0));
        action = FALL;
        combo = 0;
        start = p.level().getGameTime();
        limit = 30;
        landed = false;
        SantoryuSkills.stunWithMomentum(p, 28);
        sync(p);
    }

    /** 1 apertado de novo no meio da Jarona, ou 7 no branco da setima passagem. */
    private void press(ServerPlayer p, int key, long now) {
        int age = (int) (now - start);
        if (action == LAST) {
            if (pressed || age < LAST_WHITE || age > LAST_AT[6] - 3 + GRACE) return;
            pressed = true;
            light(p);
            sync(p);
            return;
        }
        int beat = beat(combo, feint);
        if (age < WHITE_AT[beat]) {
            if (combo > 0 || feint || age < 1) return;
            feint = true;
            start = now;
            last = -1;
            fx(p, Effect.FEINT, 12, 0, p.position(), chest());
            sound(p, p.position(), SoundEvents.BREEZE_SHOOT, .6f, 1.6f);
            sync(p);
            return;
        }
        if (pressed || age > TAKEOFF[beat] + GRACE) return;
        pressed = true;
        light(p);
        sync(p);
    }

    /** Tecla 2. */
    private void bamboo(ServerPlayer p, int age) {
        if (age == 0) { mark = lock(p, 11); sound(p, p.position(), SoundEvents.BAMBOO_WOOD_HIT, 1, .7f); }
        if (age == BAMBOO_AT) FloweryGarden.bamboo(p, p.getLookAngle(), mark, awake, omega());
    }

    /** Tecla 3. */
    private void thorns(ServerPlayer p, int age) {
        if (age == 0) { mark = lock(p, THORNS_REACH); sound(p, p.position(), SoundEvents.CAVE_VINES_BREAK, 1, .7f); }
        if (age == THORNS_AT) FloweryGarden.thorns(p, p.getLookAngle(), mark, awake, omega());
    }

    /** Tecla 7: seis passagens pela area toda, e a setima sai do branco. O ceu troca de cor a cada batida. */
    private void last(ServerPlayer p, int age) {
        still(p);
        long now = p.level().getGameTime();
        if (age == 0) {
            spot = p.position();
            aim = Vec3.directionFromRotation(0, p.getYRot());
            fx(p, Effect.LAST, LAST_TICKS, 0, spot, new Vec3(p.getYRot(), 0, 0));
            sound(p, spot, SoundEvents.BEACON_ACTIVATE, 1.4f, .6f);
            sound(p, spot, SoundEvents.WARDEN_SONIC_CHARGE, .5f, 1.6f);
        }
        if (age < LAST_AT[0] && age % 8 == 0) for (var e : PaperProps.around(p, spot, LAST_RADIUS)) slow(e, 14, 1);
        if (age == OFF_AT) { gone = now + LAST_AT[6] - OFF_AT + 3; sync(p); }
        if (age >= OFF_AT && age <= LAST_AT[6] + 2) safeUntil = now + 1;
        if (age == LAST_WHITE) sound(p, spot, SoundEvents.EXPERIENCE_ORB_PICKUP, .8f, 1.7f);
        for (int n = 0; n < LAST_AT.length; n++) {
            double turn = Math.toRadians(Math.toDegrees(Math.atan2(-aim.x, aim.z)) + 90 + 51.4 * n * 3);
            if (age == LAST_AT[n] - 5) {
                fx(p, Effect.PASS, 26, n + (n == 6 && pressed ? 8 : 0), spot, new Vec3(Math.toDegrees(turn), 0, 0));
                sound(p, spot, SoundEvents.BREEZE_SHOOT, 1.3f, .7f + n * .08f);
            }
            if (age != LAST_AT[n]) continue;
            boolean end = n == 6;
            Vec3 way = new Vec3(-Math.sin(turn), 0, Math.cos(turn));
            sound(p, spot, SoundEvents.MACE_SMASH_AIR, 1.2f, .75f + n * .1f);
            sound(p, spot, SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, (float) Math.pow(2, (new int[]{0, 2, 4, 5, 7, 9, 12}[n] - 6) / 12.0));
            if (end) {
                CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, spot.add(0, 1.2, 0), way);
                sound(p, spot, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, .8f);
                sound(p, spot, SoundEvents.TOTEM_USE, .7f, 1.3f);
            }
            boolean any = false, refused = false;
            for (var e : PaperProps.around(p, spot, LAST_RADIUS)) {
                boolean guarded = StyleDefense.raised(e) >= start + LAST_WHITE;
                if (!strike(p, e, (end ? LAST_FINAL * (pressed ? LAST_PERFECT : 1) : LAST_POWER) * omega(), "7")) { refused |= guarded; continue; }
                any = true;
                if (end) {
                    shove(e, way.scale(.8).add(0, .34, 0));
                    stun(p, e, 24, true);
                } else {
                    gather(e, e.position().add(way.scale(.3)));
                    stun(p, e, 12, true);
                }
            }
            if (end && refused && !any) { gone = 0; aim = way; tumble(p); return; }
        }
        if (age != LAST_AT[6] + 4) return;
        action = RETURN;
        start = now;
        limit = 24;
        landed = true;
        sync(p);
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 3) k.fx(p, Effect.ORBIT, IMPACT - 3, 0, p.position(), new Vec3(p.getYRot(), 0, 0));
            for (int n = 0; n < 6; n++) if (age == 6 + n * 4) {
                sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, (float) Math.pow(2, (new int[]{0, 2, 4, 7, 9, 12}[n] - 6) / 12.0));
                sound(p, p.position(), SoundEvents.CAVE_VINES_PICK_BERRIES, .9f, .9f + n * .08f);
            }
            if (age == IMPACT - 16) sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.2f, 1.4f);
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 44, 0, p.position(), new Vec3(16, 0, 0));
                sound(p, p.position(), SoundEvents.TOTEM_USE, 1, .9f);
                sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 1);
                CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            return;
        }
        double draw = timing(EnxadaAnimationTiming.transition(phase, mode)).draw();
        if (age == Math.round(Math.max(.5, draw) * 20)) {
            k.fx(p, Effect.READY, mode == StyleMode.COMMON ? 46 : 20, mode == StyleMode.COMMON ? 1 : 0, p.position(), new Vec3(p.getYRot(), 0, 0));
            sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), .9f, 1.5f);
            sound(p, p.position(), SoundEvents.BREEZE_JUMP, .8f, 1.1f);
        }
    }

    static boolean gone(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && p.level().getGameTime() < k.gone;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void incoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var k = ACTIVE.get(p);
        if (k != null && p.level().getGameTime() <= k.safeUntil) event.setCanceled(true);
    }

    // ================================================================ O MOTOR. So mexa se a skill pedir uma regra nova.

    private static FlowerySkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new FlowerySkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.action = k.queued = k.lit = 0;
        k.gone = k.safeUntil = k.litUntil = 0;
        k.dark = 0;
        FloweryFountain.close(p);
        k.pressed = k.feint = k.charged = false;
        k.mark = null;
        k.chains.clear();
        FloweryGarden.dismiss(p);
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, ready, lit, litUntil, (pressed ? PRESSED : 0) | (feint ? FEINT : 0) | (charged ? CHARGED : 0), dark);
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher, of(p).snapshot(p)); }

    /** Manda um desenho para todos que veem o jogador. Vec3.ZERO em from quer dizer "siga o jogador". */
    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to) { FloweryGarden.fx(p, kind, ticks, awake, n, from, to); }

    private static void sound(ServerPlayer p, Vec3 at, SoundEvent sound, float volume, float pitch) {
        p.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && (k.action > 0 && k.action < BASIC || k.action == DIVE || k.action == FALL || k.action == PLUNGE);
    }

    /** Com a fonte aberta quem conta o tempo e ela. */
    static boolean holdsAwakening(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return FloweryFountain.of(p) != null || k != null && k.action == PLUNGE;
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.action == 0 || k.action == LEAP || k.action == BASIC || k.action == DIVE_LAND || k.action == CONDUCT || k.action == RETURN || k.open(p)) && !gone(p);
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) {
        return (landed || fliesAlone(action)) && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    /** Nada machuca ele por um tempo. */
    static void shelter(ServerPlayer p, int ticks) {
        var k = of(p);
        if (k.action != 0) k.end(p);
        k.safeUntil = p.level().getGameTime() + ticks;
    }

    /** O gesto de quem solta um padrao na caixa. */
    static void conduct(ServerPlayer p, int key) {
        var k = of(p);
        k.action = CONDUCT;
        k.combo = key;
        k.start = p.level().getGameTime();
        k.last = -1;
        k.limit = 12;
        k.queued = 0;
        k.landed = k.pressed = k.feint = k.charged = false;
        sync(p);
    }

    static void leave(ServerPlayer p) {
        FloweryFountain.close(p);
        var k = ACTIVE.get(p);
        if (k == null) return;
        ACTIVE.remove(p);
        k.action = k.lit = k.dark = 0;
        k.gone = 0;
        FloweryGarden.dismiss(p);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        if (action == LAST) gone = safeUntil = 0;
        action = combo = 0;
        pressed = feint = charged = false;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.FLOWERY || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.FLOWERY) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (FloweryFountain.trick(p, key)) return;
        // No meio da Jarona a tecla 1 e o aperto do branco. Na Ultima valem a 1 e a 7.
        if (k.action == JARONA && key == JARONA || k.action == LAST && (key == LAST || key == JARONA)) { k.press(p, key, now); return; }
        if (key == LEAP && k.action == LEAP) { k.pad(p, now); return; }
        if (k.action != 0 && k.action != DIVE_LAND && k.action != CONDUCT && !k.open(p)) {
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
        // As sete cores acesas: esta skill sai Omega e gasta todas.
        if (k.lit >= COLORS && key != LEAP) {
            k.lit = 0;
            k.charged = true;
            k.fx(p, Effect.OMEGA, 26, key, p.position(), Vec3.ZERO);
            sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1, 1.7f);
        }
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = key == JARONA ? 600 : TICKS[key][k.awake ? 1 : 0];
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

    /** No ar, 4 outra vez: uma folha de vitoria-regia aparece debaixo do pe e joga ele mais alto que a anterior. */
    private void pad(ServerPlayer p, long now) {
        if (combo >= PADS || now - start < (combo == 0 ? 6 : 8) || p.onGround()) return;
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
        fx(p, Effect.PAD, 34, combo, p.position(), flat);
        propel(p, flat.scale(.42).add(0, PAD_LIFT[combo], 0));
        combo++;
        start = now;
        p.fallDistance = 0;
        sound(p, p.position(), SoundEvents.BIG_DRIPLEAF_TILT_DOWN, 1.4f, .8f + .15f * combo);
        sound(p, p.position(), SoundEvents.SLIME_BLOCK_PLACE, .7f, .9f + .15f * combo);
        sync(p);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        action = key;
        start = now;
        last = -1;
        combo = queued = repaid[0] = 0;
        landed = pressed = feint = charged = false;
        mark = null;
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
            int pads = k.combo;
            k.begin(p, s, DIVE, now);
            k.combo = pads;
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
        if (k.action != 0 && k.action != FALL && (CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p))) k.end(p);
        k.advance(p, now);
        // As cores apagam uma por uma.
        if (k.lit > 0 && now >= k.litUntil) {
            k.lit--;
            k.litUntil = now + 30;
            sync(p);
        }
        if (k.queued != 0) {
            int key = k.queued;
            if (now > k.queuedUntil) k.queued = 0;
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                input(p, key);
            }
        }
        k.chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
    }

    private void advance(ServerPlayer p, long now) {
        if (action == 0 || last == now) return;
        last = now;
        int age = (int) (now - start);
        if (age >= limit) { end(p); return; }
        switch (action) {
            case BASIC -> blow(p, age);
            case PLUNGE -> plunge(p, age);
            case JARONA -> jarona(p, age);
            case BAMBOO -> bamboo(p, age);
            case THORNS -> thorns(p, age);
            case FRIENDS -> { if (age == 2) FloweryGarden.friends(p, p.getLookAngle(), lock(p, FRIENDS_REACH), omega()); }
            case COPIES -> { if (age == 2) FloweryGarden.copies(p, p.getLookAngle(), lock(p, 14), omega()); }
            case LAST -> last(p, age);
            case LEAP -> {
                p.fallDistance = 0;
                if (age > 2 && p.onGround()) {
                    fx(p, Effect.LANDING, 20, 0, p.position(), Vec3.ZERO);
                    end(p);
                }
            }
            case DIVE -> {
                p.fallDistance = 0;
                if (age >= 2 && (p.onGround() || p.isInWater())) { crash(p); return; }
                if (age >= 2) propel(p, aim.scale(.42).add(0, -1.75, 0));
                else propel(p, p.getDeltaMovement().multiply(.3, 0, .3));
            }
            default -> {}
        }
    }

    private void crash(ServerPlayer p) {
        fx(p, Effect.LANDING, 24, 1 + combo, p.position(), Vec3.ZERO);
        sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND, .8f, 1.2f);
        for (var e : PaperProps.around(p, p.position(), 3.4)) if (strike(p, e, DIVE_POWER + DIVE_PAD * combo, "dive")) {
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 13;
        sync(p);
    }

    // ================================================================ FERRAMENTAS para escrever skills

    /**
     * Por onde o pe passa neste tick. Quem anda e o jogo do jogador, e num PC fraco o corpo chega atrasado ao servidor. O caminho
     * vai do corpo ate onde o voo ja devia estar, sem passar por bloco.
     */
    private List<Vec3> flight(ServerPlayer p, int flown) {
        Vec3 body = p.position(), due = takeoff.add(aim.scale(FLIGHT_SPEED * flown)), late = due.subtract(body), up = new Vec3(0, 1, 0);
        double far = late.dot(aim);
        if (far <= 0) return List.of(body);
        var stop = p.level().clip(new net.minecraft.world.level.ClipContext(body.add(up), due.add(up), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (stop.getType() != net.minecraft.world.phys.HitResult.Type.MISS) late = stop.getLocation().subtract(up).subtract(body);
        int steps = (int) Math.ceil(late.length() / 1.2);
        var path = new java.util.ArrayList<Vec3>();
        for (int i = 0; i <= steps; i++) path.add(steps == 0 ? body : body.add(late.scale((double) i / steps)));
        return path;
    }

    /** Quem o pe encosta. */
    private static List<LivingEntity> near(ServerPlayer p, Vec3 at, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && e.getBoundingBox().distanceToSqr(at) <= radius * radius && PaperProps.open(p, p.getEyePosition(), e));
    }

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    /** Muda a velocidade do proprio jogador e avisa o cliente dele. */
    private static void propel(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    private static void still(ServerPlayer p) { if (p.onGround()) p.setDeltaMovement(0, p.getDeltaMovement().y, 0); }

    private static void shove(LivingEntity e, Vec3 push) { PaperProps.shove(e, push); }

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

    static void stun(ServerPlayer p, LivingEntity e, int ticks) { of(p).stun(p, e, ticks, true); }

    /** times = quantos chutes. Usado pelo que ele planta. */
    static boolean hit(ServerPlayer p, LivingEntity e, double times, String id, int[] repaid) { return of(p).hit(p, e, times * power(p), id, repaid, false); }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.flowery_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe. own = foi o proprio corpo.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id, int[] repaid, boolean own) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        var source = StyleDeathMessage.source(p.damageSources().playerAttack(p), "flowery_" + id);
        int old = e.invulnerableTime, energy = SantoryuSkills.energy(p);
        e.invulnerableTime = 0;
        if (!SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, skill, List.of())) {
            e.invulnerableTime = old;
            return false;
        }
        // Um grupo de inimigos nao paga a skill inteira de volta.
        if (skill && ++repaid[0] > REPAID_BLOWS) SantoryuSkills.spendEnergy(p, Math.max(0, SantoryuSkills.energy(p) - energy));
        landed |= own;
        darken(p, DARK_BLOW);
        if (chain != null) {
            if (skill) chain.moves.add(id);
            chain.until = p.level().getGameTime() + CHAIN_TICKS;
        }
        return true;
    }

    /** O que os testes olham. */
    static Status peek(ServerPlayer p) { return of(p).snapshot(p); }
}
