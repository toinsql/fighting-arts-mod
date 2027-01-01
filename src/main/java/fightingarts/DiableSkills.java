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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Diable.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class DiableSkills {
    private static final Map<ServerPlayer, DiableSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_diable_";
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int repaid, queued;
    private long queuedUntil;
    private Vec3 aim = Vec3.ZERO, spot = Vec3.ZERO;
    private LivingEntity mark;
    /** Ate quando ele esta fora de cena, ate quando nada o machuca, e ate quando o fogo e azul. */
    private long gone, safeUntil, blueUntil;
    /** Hell Memories: desde quando queima (0 = apagado) e quando pode acender de novo. */
    private long hell, hellWait;
    /** Quantos chutes no ar vieram antes do mergulho ou do Concasse. */
    private int climbed;
    /** Quem este golpe ja acertou. */
    private final Set<UUID> done = new HashSet<>();
    private final List<Slash> slashes = new ArrayList<>();
    private final List<Embers> embers = new ArrayList<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();
    private final Map<LivingEntity, Meat> grill = new HashMap<>();

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    /** Quanto um alvo ja cozinhou. */
    private static final class Meat {
        int level;
        long until, last = -99;
    }

    /** O chao em brasa do Concasse desperto. */
    private static final class Embers {
        final Vec3 at;
        long next;
        int left = EMBERS;

        Embers(Vec3 at, long next) {
            this.at = at;
            this.next = next;
        }
    }

    /** O corte de fogo do Flambage Shot, que voa sozinho. */
    private static final class Slash {
        Vec3 at;
        final Vec3 step, side;
        final Set<UUID> hit = new HashSet<>();
        int life = SLASH_TICKS;

        Slash(Vec3 at, Vec3 step) {
            this.at = at;
            this.step = step;
            Vec3 across = step.cross(UP);
            side = across.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : across.normalize();
        }
    }

    private DiableSkills() {}

    // ================================================================ AS SKILLS

    /** Clique: direita na barriga, a mesma direita no queixo, e o giro com a esquerda. */
    private void blow(ServerPlayer p, int age) {
        if (age == 0) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .55f, combo == 3 ? .8f : 1.05f + .2f * combo);
        if (combo == 3 && age == 2) {
            var close = lock(p, 5);
            double hop = close == null ? .30 : Math.clamp((close.position().subtract(p.position()).horizontalDistance() - 1.5) * .2, .04, .34);
            propel(p, flat(p).scale(hop).add(0, .12, 0));
        }
        if (age == BLOW_AT[combo] - 1) fx(p, Effect.SWING, 10, combo, Vec3.ZERO, Vec3.ZERO);
        if (age < BLOW_AT[combo] || age > BLOW_AT[combo] + 2) return;
        var area = combo == 1 ? BasicArea.Blow.DIABLE_1 : combo == 2 ? BasicArea.Blow.DIABLE_2 : BasicArea.Blow.DIABLE_3;
        for (var e : BasicArea.reached(p, area, (age - BLOW_AT[combo] + 1) / 3.0, done)) {
            done.add(e.getUUID());
            if (!strike(p, e, BLOW_POWER[combo], "basic", combo == 3)) continue;
            land(p, e, combo == 3 ? 1 : 0, flat(p));
            if (combo == 3) shove(e, flat(p).scale(.38).add(0, .14, 0));
        }
    }

    /**
     * Tecla 1. Arranca ate o alvo: direita no pescoco, esquerda nas costelas, mostra as costas e fecha com o Mouton Shot.
     * Desperta, o fim e o Flambage Shot: um salto, e a perna em brasa solta um corte de fogo que atravessa o campo.
     */
    private void mouton(ServerPlayer p, int age) {
        int[] at = MOUTON_AT[awake ? 1 : 0];
        if (age == 0) {
            mark = lock(p, MOUTON_DASH);
            aim = flat(p);
            fx(p, Effect.DASH, 14, 0, p.position(), aim);
            sound(p, p.position(), SoundEvents.BREEZE_SHOOT, .8f, 1.3f);
        }
        if (age >= 1 && age < at[0]) {
            double gap = mark != null && valid(p, mark) ? mark.position().subtract(p.position()).horizontalDistance() - 1.9 : 1.6;
            Vec3 way = mark != null && valid(p, mark) ? mark.position().subtract(p.position()).multiply(1, 0, 1).normalize() : flat(p);
            propel(p, way.scale(Math.clamp(gap / (at[0] - age + .5), 0, 1.35)).add(0, p.getDeltaMovement().y, 0));
        }
        if (age == at[0]) p.setDeltaMovement(p.getDeltaMovement().multiply(.2, 1, .2));
        for (int n = 0; n < 2; n++) if (age == at[n]) {
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .9f, 1.1f + .2f * n);
            for (var e : front(p, MOUTON_REACH, 62)) {
                if (!strike(p, e, MOUTON_JAB[awake ? 1 : 0], "1", false)) continue;
                land(p, e, 1, flat(p));
                hold(p, e, 2.0);
                if (n == 0) stun(p, e, 14, true);
            }
        }
        if (age == at[2] - 5) {
            sound(p, p.position(), SoundEvents.BREEZE_INHALE, .6f, 1.7f);
            if (awake) propel(p, new Vec3(0, .40, 0));
        }
        if (age != at[2]) return;
        Vec3 look = p.getLookAngle();
        done.clear();
        if (awake) {
            Vec3 eye = p.getEyePosition().add(0, -.35, 0), from = eye.add(look.scale(.6));
            if (clip(p, eye, from).getType() != HitResult.Type.MISS) from = eye;
            var slash = new Slash(from, look.scale(SLASH_SPEED));
            slashes.add(slash);
            landed = true;
            // O fim do voo ja e conhecido, entao o desenho recebe o caminho inteiro.
            fx(p, Effect.SLASH, SLASH_TICKS, 0, from, clip(p, from, from.add(slash.step.scale(slash.life))).getLocation());
            sound(p, p.position(), SoundEvents.BLAZE_SHOOT, 1, .8f);
            sound(p, p.position(), SoundEvents.FIRECHARGE_USE, .9f, .7f);
            return;
        }
        sound(p, p.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .7f);
        Vec3 way = flat(p);
        LivingEntity first = null;
        for (var e : front(p, MOUTON_REACH + .4, 55)) {
            if (!strike(p, e, MOUTON_POWER, "1", true)) continue;
            first = e;
            land(p, e, 2, way);
            shove(e, way.scale(1.35).add(0, .32, 0));
            stun(p, e, 16, true);
        }
        if (first != null) CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, first.getBoundingBox().getCenter(), way);
    }

    /** Tecla 2. Salta, cai em mortais cada vez mais rapidos e crava o calcanhar. Desperta, o chao fica em brasa. */
    private void concasse(ServerPlayer p, int age) {
        int a = awake ? 1 : 0;
        p.fallDistance = 0;
        if (age == 0 || spot == Vec3.ZERO) {
            mark = lock(p, 10);
            spot = ground(p, mark != null ? mark.position() : p.position().add(flat(p).scale(4)));
        }
        if (age == 0) sound(p, p.position(), SoundEvents.BREEZE_INHALE, .7f, 1.1f);
        if (age == CONCASSE_UP) {
            var plan = LeapTrajectory.solve(p.position(), new Vec3(spot.x, p.getY(), spot.z), p.getGravity(), CONCASSE_HIGH[a]);
            propel(p, plan.velocity());
            p.setOnGround(false);
            fx(p, Effect.LAUNCH, 18, 0, p.position(), plan.velocity());
            sound(p, p.position(), SoundEvents.BREEZE_JUMP, .8f, 1.1f);
        }
        if (age == Math.max(CONCASSE_UP, 4)) fx(p, Effect.FLIPS, 30, 0, Vec3.ZERO, new Vec3(CONCASSE_DOWN[a] - age, 0, 0));
        if (age > CONCASSE_UP && age < CONCASSE_DOWN[a] && age % 3 == 0) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, .8f + age * .06f);
        if (age < CONCASSE_DOWN[a]) return;
        if (age == CONCASSE_DOWN[a]) {
            if (mark != null && valid(p, mark) && mark.distanceTo(p) < 14) spot = ground(p, mark.position());
            sound(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_2.value(), .7f, 1.5f);
            if (awake) sound(p, p.position(), SoundEvents.BLAZE_SHOOT, .9f, .6f);
        }
        Vec3 way = spot.subtract(p.position());
        if (p.onGround() || p.isInWater() || way.y > -.25 && age > CONCASSE_DOWN[a] + 1 || age > CONCASSE_DOWN[a] + 26) { stomp(p); return; }
        propel(p, way.normalize().scale(1.9));
    }

    private void stomp(ServerPlayer p) {
        int a = awake ? 1 : 0;
        Vec3 at = p.position();
        propel(p, Vec3.ZERO);
        fx(p, Effect.STOMP, awake ? EMBERS * EMBER_STEP + 16 : 26, 0, at, new Vec3(CONCASSE_RADIUS[a], 0, 0));
        sound(p, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, awake ? .8f : 1.1f);
        if (awake) sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .6f, 1.4f);
        CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, at.add(0, .6, 0), new Vec3(0, -1, 0));
        for (var e : PaperProps.around(p, at, CONCASSE_RADIUS[a])) {
            if (!strike(p, e, CONCASSE_POWER[a] + CONCASSE_SKY * Math.min(4, climbed), "2", true)) continue;
            land(p, e, 2, new Vec3(0, -1, 0));
            shove(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.24).add(0, .46, 0));
            stun(p, e, 15, true);
        }
        if (awake) embers.add(new Embers(at, p.level().getGameTime() + EMBER_STEP));
        action = STOMP;
        combo = 0;
        start = p.level().getGameTime();
        limit = 16;
        sync(p);
    }

    /** Tecla 3. Tantos chutes que parecem um so. Desperta vira o Poele a Frire: Spectre, e o fogo vai mais longe que a perna. */
    private void hachis(ServerPlayer p, int age) {
        int a = awake ? 1 : 0;
        if (age == 0) {
            fx(p, Effect.HACHIS, HACHIS_END[a] + 8, HACHIS_KICKS[a], Vec3.ZERO, new Vec3(HACHIS_REACH[a], 0, 0));
            sound(p, p.position(), SoundEvents.BREEZE_INHALE, .6f, 1.5f);
        }
        if (age < HACHIS_END[a]) p.setDeltaMovement(p.getDeltaMovement().multiply(.6, 1, .6));
        int n = (age - HACHIS_AT) / HACHIS_STEP;
        if (age >= HACHIS_AT && (age - HACHIS_AT) % HACHIS_STEP == 0 && n < HACHIS_KICKS[a]) {
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .55f, 1.2f + .06f * n);
            if (awake && n % 3 == 0) sound(p, p.position(), SoundEvents.BLAZE_SHOOT, .5f, 1.4f);
            for (var e : front(p, HACHIS_REACH[a], 38)) {
                if (!strike(p, e, HACHIS_POWER[a], "3", false)) continue;
                land(p, e, 0, p.getLookAngle());
                gather(e, e.position());
                if (n % 4 == 0) stun(p, e, 10, true);
            }
        }
        if (age != HACHIS_END[a]) return;
        Vec3 way = flat(p);
        fx(p, Effect.SWING, 12, 4, Vec3.ZERO, Vec3.ZERO);
        sound(p, p.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .8f);
        for (var e : front(p, HACHIS_REACH[a], 45)) {
            if (!strike(p, e, HACHIS_LAST[a], "3", true)) continue;
            land(p, e, 2, way);
            shove(e, way.scale(.95).add(0, .30, 0));
            stun(p, e, 12, true);
        }
    }

    /** Tecla 5. De ponta-cabeca, as pernas viram helice e o fogo sobe num tornado que puxa todo mundo. */
    private void party(ServerPlayer p, int age) {
        p.fallDistance = 0;
        if (age == 0) {
            fx(p, Effect.PARTY, PARTY_END + 10, 0, Vec3.ZERO, new Vec3(PARTY_RADIUS, 0, 0));
            sound(p, p.position(), SoundEvents.BREEZE_INHALE, 1, .7f);
        }
        // Ele anda devagar com as maos para onde olha.
        if (age >= 6 && age < PARTY_END) {
            Vec3 drift = flat(p).scale(.11);
            propel(p, new Vec3(drift.x, Math.min(0, p.getDeltaMovement().y), drift.z));
        }
        if (age >= 6 && age % 6 == 0 && age < PARTY_END) {
            sound(p, p.position(), SoundEvents.BREEZE_WHIRL, .9f, .8f + age * .015f);
            sound(p, p.position(), SoundEvents.FIRE_AMBIENT, 1.2f, .9f + age * .01f);
        }
        if (age >= 5 && age < PARTY_END) for (var e : PaperProps.around(p, p.position(), PARTY_PULL)) {
            Vec3 in = p.position().subtract(e.position()).multiply(1, 0, 1);
            double far = in.length();
            if (far < .4) continue;
            // Puxa e faz girar em volta.
            Vec3 d = in.scale(1 / far);
            shove(e, d.scale(far > 2.4 ? .085 : -.03).add(d.cross(UP).scale(.07)).add(0, e.onGround() && far < PARTY_RADIUS ? .12 : .02, 0));
        }
        int n = (age - PARTY_AT) / PARTY_STEP;
        if (age >= PARTY_AT && (age - PARTY_AT) % PARTY_STEP == 0 && n < PARTY_KICKS) for (var e : PaperProps.around(p, p.position(), PARTY_RADIUS)) {
            if (!strike(p, e, PARTY_POWER, "5", false)) continue;
            land(p, e, 0, e.position().subtract(p.position()));
            e.setDeltaMovement(e.getDeltaMovement().multiply(.4, .5, .4));
            if (n % 3 == 0) stun(p, e, 12, true);
        }
        if (age != PARTY_END) return;
        fx(p, Effect.BOUQUET, 30, 0, p.position(), new Vec3(PARTY_RADIUS, 0, 0));
        sound(p, p.position(), SoundEvents.GENERIC_EXPLODE.value(), .9f, 1.2f);
        sound(p, p.position(), SoundEvents.FIRECHARGE_USE, 1, .6f);
        propel(p, new Vec3(0, .42, 0));
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), UP);
        for (var e : PaperProps.around(p, p.position(), PARTY_RADIUS + .6)) {
            if (!strike(p, e, PARTY_LAST, "5", true)) continue;
            land(p, e, 2, UP);
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.34).add(0, .78, 0));
            stun(p, e, 18, true);
        }
    }

    /** Tecla 6. Uma bicicleta de fogo: voa pedalando no peito do alvo, leva ele junto, vira de costas e marca com a grelha. */
    private void wheel(ServerPlayer p, int age) {
        p.fallDistance = 0;
        if (age == 0) {
            mark = lock(p, 9);
            aim = flat(p);
            sound(p, p.position(), SoundEvents.BREEZE_INHALE, .8f, 1.2f);
        }
        int end = WHEEL_AT + WHEEL_STEP * WHEEL_KICKS;
        if (age == WHEEL_UP) {
            if (mark != null && valid(p, mark)) aim = mark.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            if (aim.lengthSqr() < .1) aim = flat(p);
            fx(p, Effect.WHEEL, end - WHEEL_UP + 4, 0, Vec3.ZERO, aim);
            sound(p, p.position(), SoundEvents.BLAZE_SHOOT, 1, .9f);
        }
        if (age >= WHEEL_UP && age < end) propel(p, aim.scale(.58).add(0, age < WHEEL_UP + 3 ? .22 : .035, 0));
        else if (age >= end && age < GRILL_AT + 2) propel(p, new Vec3(0, .035, 0));
        int n = (age - WHEEL_AT) / WHEEL_STEP;
        if (age >= WHEEL_AT && age < end && (age - WHEEL_AT) % WHEEL_STEP == 0) {
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .8f, 1 + .07f * n);
            for (var e : near(p, p.position().add(0, .9, 0).add(aim.scale(1.7)), 2.1)) {
                if (!strike(p, e, WHEEL_POWER, "6", false)) continue;
                land(p, e, 0, aim);
                if (n % 3 == 0) stun(p, e, 12, true);
            }
        }
        // Quem ja levou uma pedalada vai junto, colado na sola.
        if (age >= WHEEL_AT && age < GRILL_AT) for (var e : near(p, p.position().add(0, .9, 0).add(aim.scale(1.8)), 2.6)) {
            if (!done.contains(e.getUUID())) continue;
            // Cada um no seu lugar na frente dele, longe o bastante para ele ver o que chuta.
            Vec3 to = e.position().subtract(p.position()), side = new Vec3(-aim.z, 0, aim.x);
            Vec3 want = p.position().add(aim.scale(2.5)).add(side.scale(Math.clamp(to.dot(side), -.9, .9))).add(0, .3, 0);
            carry(e, want.subtract(e.position()).scale(.5).add(age < end ? aim.scale(.58) : Vec3.ZERO));
        }
        if (age != GRILL_AT) return;
        sound(p, p.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .6f);
        sound(p, p.position(), SoundEvents.LAVA_EXTINGUISH, .9f, .9f);
        LivingEntity first = null;
        for (var e : near(p, p.position().add(0, .9, 0).add(aim.scale(2.0)), 2.5)) {
            if (!strike(p, e, GRILL_POWER, "6", true)) continue;
            first = e;
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(Effect.GRILL, e.getId(), p.level().getGameTime(), 44, tone(p), 0, e.getBoundingBox().getCenter().subtract(aim.scale(e.getBbWidth() * .55)), aim));
            land(p, e, 2, aim);
            shove(e, aim.scale(1.5).add(0, .30, 0));
            stun(p, e, 20, true);
        }
        if (first != null) CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, first.getBoundingBox().getCenter(), aim);
    }

    /** Tecla 7. O fogo fica azul, ele some, passa tres vezes levantando o alvo e aparece com o chute armado. */
    private void ifrit(ServerPlayer p, int age) {
        long now = p.level().getGameTime();
        p.fallDistance = 0;
        if (age == 0) {
            mark = lock(p, IFRIT_SEEK);
            fx(p, Effect.IGNITE, IFRIT_OFF + 6, 0, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.2f, 1.3f);
            sound(p, p.position(), SoundEvents.BREEZE_WHIRL, 1, .8f);
        }
        still(p);
        if (age == 13) {
            blueUntil = now + BLUE_TICKS + IFRIT_BACK;
            sound(p, p.position(), SoundEvents.SOUL_ESCAPE.value(), 2, .7f);
            sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), .7f, 1.5f);
            sync(p);
        }
        if (age == IFRIT_OFF - 1) {
            if (mark == null || !valid(p, mark) || mark.distanceTo(p) > IFRIT_SEEK + 4) mark = lock(p, IFRIT_SEEK);
            aim = mark != null ? mark.position().subtract(p.position()).multiply(1, 0, 1).normalize() : flat(p);
            if (aim.lengthSqr() < .1) aim = flat(p);
            spot = mark != null ? mark.getBoundingBox().getCenter() : clip(p, p.getEyePosition(), p.getEyePosition().add(aim.scale(7))).getLocation();
        }
        if (age == IFRIT_OFF) {
            gone = now + IFRIT_BACK - IFRIT_OFF;
            sound(p, p.position(), SoundEvents.BREEZE_SHOOT, 1.2f, 1.5f);
            sync(p);
        }
        if (age < IFRIT_OFF) return;
        safeUntil = now + 2;
        if (mark != null && valid(p, mark)) spot = mark.getBoundingBox().getCenter();
        for (int n = 0; n < PASS_AT.length; n++) {
            double w = Math.atan2(aim.z, aim.x) + 1.25 + n * 2.2;
            Vec3 way = new Vec3(Math.cos(w), 0, Math.sin(w));
            if (age == PASS_AT[n] - 3) {
                fx(p, Effect.PASS, 18, n, spot.subtract(way.scale(8)).add(0, .6, 0), spot.add(way.scale(8)).add(0, 1.4, 0));
                sound(p, spot, SoundEvents.BREEZE_SHOOT, 1, 1.1f + .15f * n);
            }
            if (age != PASS_AT[n]) continue;
            sound(p, spot, SoundEvents.PLAYER_ATTACK_CRIT, 1, .9f + .15f * n);
            for (var e : near(p, spot, 2.8)) {
                if (!strike(p, e, PASS_POWER, "7", false)) continue;
                land(p, e, 1, way);
                carry(e, new Vec3(0, n == 0 ? .52 : .30, 0));
                stun(p, e, 14, true);
            }
        }
        if (age != IFRIT_BACK) return;
        appear(p);
        gone = 0;
        action = BURST;
        combo = 0;
        start = now;
        last = -1;
        limit = BURST_TICKS;
        sync(p);
        sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), 1, 1.2f);
        burst(p, 0);
    }

    /** Aparece a dois passos do alvo, do lado de onde saiu. Se ali nao cabe, fica onde esta. */
    private void appear(ServerPlayer p) {
        if (mark == null) return;
        for (double back : new double[]{2.3, 1.7, 3}) for (double high : new double[]{-.9, -.4, .2}) {
            Vec3 at = spot.subtract(aim.scale(back)).add(0, high, 0);
            if (!p.level().hasChunkAt(BlockPos.containing(at)) || !p.level().noCollision(p, p.getBoundingBox().move(at.subtract(p.position())))
                    || clip(p, at.add(0, 1, 0), spot).getType() != HitResult.Type.MISS) continue;
            p.connection.teleport(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-aim.x, aim.z)), 0);
            return;
        }
    }

    private void burst(ServerPlayer p, int age) {
        p.fallDistance = 0;
        if (age <= BURST_AT + 7) {
            p.setDeltaMovement(Vec3.ZERO);
            propel(p, new Vec3(0, .02, 0));
            safeUntil = p.level().getGameTime() + 1;
        }
        if (age != BURST_AT) return;
        Vec3 from = p.position().add(0, 1.1, 0).add(aim.scale(.6)), to = clip(p, from, from.add(aim.scale(BURST_FAR))).getLocation();
        fx(p, Effect.BURST, 46, 0, from.add(aim.scale(1.2)), aim);
        sound(p, from, SoundEvents.GENERIC_EXPLODE.value(), 1.3f, .7f);
        sound(p, from, SoundEvents.TRIDENT_THUNDER.value(), 1.4f, .8f);
        sound(p, from, SoundEvents.WARDEN_SONIC_BOOM, .7f, 1.5f);
        CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, from.add(aim.scale(1.4)), aim);
        for (var e : line(p, from, to, BURST_WIDE)) {
            if (!strike(p, e, BURST_POWER, "7", true)) continue;
            shove(e, aim.scale(1.9).add(0, .42, 0));
            stun(p, e, 26, true);
        }
    }

    /** No ar, 4 outra vez: pisa no proprio ar e sai para onde olha. */
    private void sky(ServerPlayer p, long now) {
        int mode = StyleService.current(p).mode() == StyleMode.SIMPLE ? 0 : awake ? 2 : 1;
        if (combo >= SKY[mode] || now - start < SKY_WAIT || p.onGround() || p.isInWater()) return;
        if (mode > 0 && !SantoryuSkills.spendEnergy(p, SKY_ENERGY)) return;
        Vec3 look = p.getLookAngle();
        // Olhando para cima ele sobe como numa escada; olhando para a frente ele corre no ar.
        Vec3 way = new Vec3(look.x * .92, Math.clamp(.42 + look.y * .52, .16, .86), look.z * .92);
        fx(p, Effect.SKY, 20, combo, p.position().add(0, -.05, 0), way);
        propel(p, way);
        combo++;
        start = now;
        p.fallDistance = 0;
        sound(p, p.position(), SoundEvents.WIND_CHARGE_BURST.value(), .7f, 1.2f + .08f * combo);
        sound(p, p.position(), SoundEvents.BREEZE_JUMP, .6f, 1.3f + .06f * combo);
        sync(p);
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 8) k.fx(p, Effect.FRICTION, IMPACT - 8, 0, p.position(), Vec3.ZERO);
            // O raspar do sapato acelera junto com o giro.
            if (age >= 10 && age < IMPACT && (age < 26 ? age % 4 == 0 : age % 2 == 0)) sound(p, p.position(), SoundEvents.GRINDSTONE_USE, .35f, .8f + age * .022f);
            if (age >= 16 && age < IMPACT && age % 5 == 0) sound(p, p.position(), SoundEvents.BREEZE_WHIRL, .6f + age * .01f, .6f + age * .016f);
            if (age == 30) sound(p, p.position(), SoundEvents.FIRECHARGE_USE, 1.2f, .7f);
            if (age >= 30 && age < IMPACT && age % 6 == 0) sound(p, p.position(), SoundEvents.FIRE_AMBIENT, 1.6f, 1.1f);
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 50, 0, p.position(), new Vec3(8, 0, 0));
                sound(p, p.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.2f, .8f);
                sound(p, p.position(), SoundEvents.BLAZE_SHOOT, 1.3f, .5f);
                sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .9f);
                CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            return;
        }
        if (mode == StyleMode.SIMPLE && (age == 5 || age == 9)) sound(p, p.position(), SoundEvents.WOOD_HIT, .8f, 1.5f);
        double draw = timing(EnxadaAnimationTiming.transition(phase, mode)).draw();
        if (mode != StyleMode.SIMPLE && age == Math.round(Math.max(.5, draw) * 20)) {
            k.fx(p, Effect.READY, 22, 0, p.position(), flat(p));
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 1.3f);
            sound(p, p.position(), SoundEvents.WIND_CHARGE_BURST.value(), .6f, 1.3f);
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

    // ================================================================ O PONTO DA CARNE

    private boolean wet(ServerPlayer p) { return p.isInWater(); }

    /** Um golpe de fogo entrou. Devolve true quando a carne estava bem passada e o golpe e pesado: hora de servir. */
    private boolean cook(ServerPlayer p, LivingEntity e, boolean heavy) {
        long now = p.level().getGameTime();
        var meat = grill.computeIfAbsent(e, x -> new Meat());
        if (meat.level >= WELL_DONE && heavy) {
            grill.remove(e);
            cooked(p, e, 0);
            return true;
        }
        meat.until = now + COOK_TICKS;
        if (now - meat.last < COOK_WAIT) return false;
        meat.last = now;
        meat.level = Math.min(WELL_DONE, meat.level + 1);
        cooked(p, e, meat.level);
        sound(p, e.position(), SoundEvents.LAVA_EXTINGUISH, .35f, 1.2f + .2f * meat.level);
        if (meat.level == WELL_DONE) sound(p, e.position(), SoundEvents.NOTE_BLOCK_BELL.value(), .8f, 1.6f);
        return false;
    }

    private void cooked(ServerPlayer p, LivingEntity e, int level) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(Effect.COOK, e.getId(), p.level().getGameTime(), COOK_TICKS, tone(p), level, Vec3.ZERO, new Vec3(p.getId(), 0, 0)));
    }

    /** Bien Cuit: o alvo estoura e quem esta colado queima um pouco. */
    private void serve(ServerPlayer p, LivingEntity e) {
        Vec3 at = e.getBoundingBox().getCenter();
        fx(p, Effect.SERVED, 26, 0, at, new Vec3(BIEN_CUIT_RADIUS, 0, 0));
        sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .7f, 1.5f);
        sound(p, at, SoundEvents.NOTE_BLOCK_BELL.value(), 1, 2);
        for (var o : near(p, at, BIEN_CUIT_RADIUS)) hit(p, o, (o == e ? BIEN_CUIT : BIEN_CUIT_NEAR) * power(p), "cuit", true);
    }

    // ================================================================ HELL MEMORIES

    private static long hellReady(ServerPlayer p) { return p.getPersistentData().getLong(PREFIX + "hell"); }

    /** A passiva. Com pouca vida ele pega fogo inteiro; curado ou molhado, apaga. */
    private void memories(ServerPlayer p, long now) {
        double life = p.getHealth(), full = p.getMaxHealth();
        boolean on = p.isAlive() && !wet(p) && (hell != 0 ? life < full * HELL_OFF : life <= full * HELL_ON && now >= hellWait);
        if (on && hell != 0) {
            if ((now - hell) % 35 == 34) sound(p, p.position(), SoundEvents.FIRE_AMBIENT, .8f, 1.1f);
            return;
        }
        if (on == (hell != 0)) return;
        hell = on ? now : 0;
        if (on) {
            fx(p, Effect.HELL, 36, 0, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), SoundEvents.BLAZE_SHOOT, 1.2f, .55f);
            sound(p, p.position(), SoundEvents.FIRECHARGE_USE, 1, .7f);
        } else {
            hellWait = now + HELL_WAIT;
            sound(p, p.position(), SoundEvents.FIRE_EXTINGUISH, .6f, 1.1f);
        }
        sync(p);
    }

    /** O chute: o alvo inteiro vira uma bola de fogo, e quem esta colado queima junto. */
    private void inferno(ServerPlayer p, LivingEntity e) {
        p.getPersistentData().putLong(PREFIX + "hell", p.level().getGameTime() + HELL_TICKS);
        Vec3 at = e.getBoundingBox().getCenter();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(Effect.INFERNO, e.getId(), p.level().getGameTime(), 44, tone(p) == AZURE ? AZURE : FIRE, 0, at, new Vec3(HELL_RADIUS, 0, 0)));
        sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), 1, .7f);
        sound(p, at, SoundEvents.BLAZE_SHOOT, 1.3f, .5f);
        for (var o : near(p, at, HELL_RADIUS)) if (hit(p, o, (o == e ? HELL_KICK : HELL_NEAR) * power(p), "hell", false) && o == e) o.igniteForSeconds(HELL_BURN);
        sync(p);
    }

    // ================================================================ O MOTOR. So mexa se a skill pedir uma regra nova.

    private static DiableSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new DiableSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    private void clear(ServerPlayer p) {
        action = queued = combo = 0;
        gone = safeUntil = blueUntil = hell = 0;
        mark = null;
        slashes.clear();
        embers.clear();
        chains.clear();
        for (var e : grill.keySet()) if (e.isAlive()) cooked(p, e, 0);
        grill.clear();
    }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        p.getPersistentData().remove(PREFIX + "hell");
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.clear(p);
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, ready, blueUntil, hell, hellReady(p));
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher, of(p).snapshot(p)); }

    private int tone(ServerPlayer p) { return !awake ? PLAIN : p.level().getGameTime() < blueUntil ? AZURE : FIRE; }

    /** Manda um desenho para todos que veem o jogador. Vec3.ZERO em from quer dizer "siga o jogador". */
    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(kind, p.getId(), p.level().getGameTime(), ticks, tone(p), n, from, to));
    }

    /** O estalo do pe no alvo. how = 0 leve, 1 medio, 2 pesado. */
    private void land(ServerPlayer p, LivingEntity e, int how, Vec3 way) {
        Vec3 at = e.getBoundingBox().getCenter().add(0, e.getBbHeight() * .1, 0), back = p.getEyePosition().subtract(at).normalize();
        fx(p, Effect.IMPACT, 10 + 4 * how, how, at.add(back.scale(e.getBbWidth() * .45)), way);
        sound(p, at, how == 2 ? SoundEvents.MACE_SMASH_AIR : how == 1 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.PLAYER_ATTACK_STRONG, how == 0 ? .5f : .9f, how == 2 ? .8f : 1.1f);
        if (awake && how > 0) sound(p, at, SoundEvents.FIRECHARGE_USE, .5f, 1.3f);
    }

    private static void sound(ServerPlayer p, Vec3 at, SoundEvent sound, float volume, float pitch) {
        p.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, Math.clamp(pitch, .5f, 2));
    }

    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && (k.action > 0 && k.action < BASIC || k.action == DIVE || k.action == BURST);
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.action == 0 || k.action == LEAP || k.action == BASIC || k.action == DIVE_LAND || k.open(p)) && !gone(p);
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) { return landed && p.level().getGameTime() - start >= leaveAt(action, combo, awake); }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        k.clear(p);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        gone = 0;
        action = combo = 0;
        sync(p);
    }

    /** Longe do chao o bastante para o 4 virar chute no ar. */
    public static boolean airborne(net.minecraft.world.entity.player.Player p) {
        return !p.onGround() && !p.isInWater() && !p.getAbilities().flying && !p.isPassenger() && p.level().noCollision(p, p.getBoundingBox().move(0, -1.1, 0));
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.DIABLE || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.DIABLE) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (key == LEAP && k.action == LEAP) { k.sky(p, now); return; }
        // Do alto do Sky Walk o Concasse cai direto, e cada degrau pesa mais no calcanhar.
        boolean above = key == CONCASSE && k.action == LEAP && now - k.start >= 3 && airborne(p);
        if (k.action != 0 && k.action != DIVE_LAND && !above && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (now < ready(p, key) || key == LEAP && p.getAbilities().flying) return;
        boolean falling = key == LEAP && airborne(p);
        LeapTrajectory.Plan leap = null;
        if (key == LEAP && !falling) {
            leap = LeapTrajectory.aim(p, p.position(), p.getEyePosition(), p.getLookAngle(), s.mode());
            if (leap == null) return;
        }
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        CombatBuffer.clear(p);
        int kicks = above ? k.combo : 0;
        k.begin(p, s, key, now);
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = TICKS[key][k.awake ? 1 : 0];
        if (above) {
            k.climbed = kicks;
            k.start = now - 4;
            propel(p, new Vec3(0, .34, 0));
        }
        if (falling) {
            // Caindo, o primeiro aperto ja e um chute no ar.
            if (p.isFallFlying()) p.stopFallFlying();
            k.start = now - SKY_WAIT;
            k.sky(p, now);
        }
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
        combo = repaid = queued = climbed = 0;
        landed = false;
        mark = null;
        spot = Vec3.ZERO;
        awake = s.mode() == StyleMode.AWAKENED;
        done.clear();
    }

    /** Clique: golpe do combo, ou o chute que mergulha quando esta no ar. */
    static void basic(ServerPlayer p, StyleState s) {
        var k = of(p);
        if (!canBasic(p)) return;
        long now = p.level().getGameTime();
        if (k.action == LEAP) {
            if (now - k.start < (k.combo == 0 ? 7 : 3) || p.onGround()) return;
            int kicks = k.combo;
            k.begin(p, s, DIVE, now);
            k.combo = k.climbed = kicks;
            k.limit = 60;
            k.mark = k.lock(p, 34);
            k.aim = k.dive(p);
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

    /** Para onde o mergulho vai: no alvo que esta embaixo da mira, ou na diagonal para a frente. */
    private Vec3 dive(ServerPlayer p) {
        Vec3 way = mark != null && valid(p, mark) ? mark.position().subtract(p.position()) : Vec3.ZERO;
        if (way.y > -1.2 || way.horizontalDistance() > -way.y * 2.6) way = flat(p).scale(.5).add(0, -1, 0);
        return way.normalize();
    }

    static void tick(ServerPlayer p, long now) {
        var k = of(p);
        if (k.action != 0 && !gone(p) && (CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p))) k.end(p);
        k.memories(p, now);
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
        k.grill.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
        k.fly(p);
        k.embers.removeIf(b -> {
            if (now < b.next) return false;
            b.next = now + EMBER_STEP;
            for (var e : PaperProps.around(p, b.at, CONCASSE_RADIUS[1] * .8)) if (Math.abs(e.getY() - b.at.y) < 1.2) k.hit(p, e, EMBER_POWER * power(p), "2", false);
            sound(p, b.at, SoundEvents.FIRE_AMBIENT, 1, 1.2f);
            return --b.left <= 0;
        });
    }

    private void advance(ServerPlayer p, long now) {
        if (action == 0 || last == now) return;
        last = now;
        int age = (int) (now - start);
        if (age >= limit) { end(p); return; }
        switch (action) {
            case BASIC -> blow(p, age);
            case MOUTON -> mouton(p, age);
            case CONCASSE -> concasse(p, age);
            case HACHIS -> hachis(p, age);
            case PARTY -> party(p, age);
            case WHEEL -> wheel(p, age);
            case IFRIT -> ifrit(p, age);
            case BURST -> burst(p, age);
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
                if (age >= 2) propel(p, aim.scale(1.8));
                else propel(p, p.getDeltaMovement().multiply(.3, 0, .3));
            }
            default -> {}
        }
    }

    private void crash(ServerPlayer p) {
        fx(p, Effect.LANDING, 24, 1 + combo, p.position(), Vec3.ZERO);
        sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND, .8f, 1.2f);
        for (var e : PaperProps.around(p, p.position(), 3.2)) if (strike(p, e, DIVE_POWER + DIVE_SKY * Math.min(4, combo), "dive", true)) {
            land(p, e, 1, aim);
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        propel(p, aim.multiply(.35, 0, .35));
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 14;
        sync(p);
    }

    /** Leva os cortes de fogo adiante, para no bloco e acerta cada alvo uma vez. */
    private void fly(ServerPlayer p) {
        slashes.removeIf(s -> {
            Vec3 next = s.at.add(s.step);
            if (!p.level().hasChunkAt(BlockPos.containing(next))) return true;
            BlockHitResult wall = clip(p, s.at, next);
            Vec3 stop = wall.getLocation(), middle = s.at.lerp(stop, .5), d = s.step.normalize();
            double deep = s.at.distanceTo(stop) / 2 + .9;
            for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(s.at, stop).inflate(SLASH_WIDE + 1), e -> valid(p, e) && !BasicArea.spared(p, e) && !s.hit.contains(e.getUUID()))) {
                Vec3 to = e.getBoundingBox().getCenter().subtract(middle);
                double wide = e.getBbWidth() / 2;
                // O corte e inclinado: alto de um lado, baixo do outro.
                if (Math.abs(to.dot(d)) > deep + wide || Math.abs(to.dot(s.side)) > SLASH_WIDE + wide || Math.abs(to.y - d.y * to.dot(d)) > 1.3 + e.getBbHeight() / 2
                        || clip(p, s.at, e.getBoundingBox().getCenter()).getType() != HitResult.Type.MISS) continue;
                s.hit.add(e.getUUID());
                if (!strike(p, e, SLASH_POWER, "1", true)) continue;
                land(p, e, 2, d);
                shove(e, d.multiply(1, 0, 1).normalize().scale(.75).add(0, .30, 0));
                stun(p, e, 14, true);
            }
            s.at = stop;
            return --s.life <= 0 || wall.getType() != HitResult.Type.MISS;
        });
    }

    // ================================================================ FERRAMENTAS para escrever skills

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    private static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }

    /** Primeiro bloco solido entre dois pontos. */
    private static BlockHitResult clip(ServerPlayer p, Vec3 a, Vec3 b) {
        return p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    /** O chao embaixo de um ponto. */
    private static Vec3 ground(ServerPlayer p, Vec3 at) { return clip(p, at.add(0, .6, 0), at.add(0, -24, 0)).getLocation(); }

    /** Quem esta mais perto da mira, ate reach blocos. */
    private LivingEntity lock(ServerPlayer p, double reach) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double most = .74;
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

    /** Quem esta na frente do pe: ate reach blocos, dentro de tantos graus para cada lado. */
    private List<LivingEntity> front(ServerPlayer p, double reach, double degrees) {
        Vec3 eye = p.getEyePosition(), d = flat(p);
        double wide = Math.cos(Math.toRadians(degrees));
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach + 1, 1.2, reach + 1), e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            Vec3 to = e.position().subtract(p.position()).multiply(1, 0, 1);
            double far = to.length() - e.getBbWidth() / 2;
            return far <= reach && (to.length() < 1 || to.normalize().dot(d) >= wide) && PaperProps.open(p, eye, e);
        });
    }

    /** Quem encosta numa bola. */
    private static List<LivingEntity> near(ServerPlayer p, Vec3 at, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && e.getBoundingBox().distanceToSqr(at) <= radius * radius && PaperProps.open(p, at, e));
    }

    /** Quem esta numa linha grossa, sem parede no meio. */
    private static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 to, double radius) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(radius), e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            AABB box = e.getBoundingBox().inflate(radius);
            return (box.contains(from) || box.clip(from, to).isPresent()) && PaperProps.open(p, from, e);
        });
    }

    /** Muda a velocidade do proprio jogador e avisa o cliente dele. */
    private static void propel(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    private static void still(ServerPlayer p) { if (p.onGround()) p.setDeltaMovement(0, p.getDeltaMovement().y, 0); }

    private static void shove(LivingEntity e, Vec3 push) { PaperProps.shove(e, push); }

    /** Troca a velocidade do alvo, para ele ir junto. */
    private static void carry(LivingEntity e, Vec3 velocity) {
        if (e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) return;
        e.setDeltaMovement(Vec3.ZERO);
        shove(e, velocity);
    }

    /** Segura quem vai levar mais golpes: tira o empurrao do dano e puxa de leve para um lugar. */
    private static void gather(LivingEntity e, Vec3 spot) {
        Vec3 way = spot.subtract(e.position()).multiply(1, 0, 1);
        carry(e, way.scale(Math.min(.2, .5 / Math.max(.1, way.length()))).add(0, .06, 0));
    }

    /** Deixa o alvo a tantos blocos na frente, na altura do pe. */
    private static void hold(ServerPlayer p, LivingEntity e, double far) { gather(e, p.position().add(flat(p).scale(far))); }

    static void slow(LivingEntity e, int ticks, int level) { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false, true)); }

    /** Atordoa. So os primeiros de um combo seguram. moving = o corpo continua voando com o empurrao. */
    private void stun(ServerPlayer p, LivingEntity e, int ticks, boolean moving) {
        var chain = chains.get(e);
        if (chain != null && ++chain.stuns > CHAIN_STUNS) return;
        if (moving) SantoryuSkills.stunWithMomentum(e, ticks);
        else SantoryuSkills.stun(e, ticks);
    }

    /** Um chute. times = vezes o dano da perna. heavy = golpe que fecha, e serve a carne bem passada. */
    private boolean strike(ServerPlayer p, LivingEntity e, double times, String id, boolean heavy) {
        boolean fire = awake && !wet(p);
        double damage = times * power(p) * (awake ? wet(p) ? WET : p.level().getGameTime() < blueUntil ? BLUE : 1 : 1) * (hell != 0 ? HELL : 1);
        if (!hit(p, e, damage, id, true)) return false;
        done.add(e.getUUID());
        if (fire && e.isAlive() && cook(p, e, heavy)) serve(p, e);
        if (heavy && hell != 0 && p.level().getGameTime() >= hellReady(p)) inferno(p, e);
        return true;
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.diable_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe. own = foi a perna, e abre a troca de skill.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id, boolean own) {
        if (!valid(p, e)) return false;
        // O estouro do prato e o do Hell Memories vem de brinde: nao contam como mais uma skill no combo.
        boolean skill = !id.equals("basic"), extra = id.equals("cuit") || id.equals("hell");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill && !extra) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        var source = StyleDeathMessage.source(p.damageSources().playerAttack(p), "diable_" + id);
        int old = e.invulnerableTime, energy = SantoryuSkills.energy(p);
        e.invulnerableTime = 0;
        if (!SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, skill, List.of())) {
            e.invulnerableTime = old;
            return false;
        }
        // Um grupo de inimigos nao paga a skill inteira de volta.
        if (skill && ++repaid > REPAID_BLOWS) SantoryuSkills.spendEnergy(p, Math.max(0, SantoryuSkills.energy(p) - energy));
        landed |= own;
        if (chain != null) {
            if (skill && !extra) chain.moves.add(id);
            chain.until = p.level().getGameTime() + CHAIN_TICKS;
        }
        return true;
    }

    /** O que os testes olham. */
    static Status peek(ServerPlayer p) { return of(p).snapshot(p); }

    static int doneness(ServerPlayer p, LivingEntity e) {
        var meat = of(p).grill.get(e);
        return meat == null ? 0 : meat.level;
    }
}
