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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Saque.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class SaqueSkills {
    private static final Map<ServerPlayer, SaqueSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_saque_";
    private static final ResourceLocation FLOAT = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "saque_float");
    /** Quanto custa sumir da frente de um golpe durante a viagem. */
    private static final int DODGE_COST = 15;

    private int action, combo, limit;
    private long start, last = -1, safeUntil = Long.MIN_VALUE, calm;
    private boolean awake, landed, keen, leaving, simple;
    private int repaid, queued, tolls;
    private long queuedUntil;
    /** Lugares da skill atual: de onde saiu, onde chegou e para que lado. */
    private Vec3 from = Vec3.ZERO, to = Vec3.ZERO, way = Vec3.ZERO;
    private SaqueCut cut;
    /** Quem este golpe ja acertou. Limpe com done.clear() quando a skill tem mais de um golpe. */
    private final Set<UUID> done = new HashSet<>();
    private final List<LivingEntity> marked = new ArrayList<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    private SaqueSkills() {}

    // ================================================================ AS SKILLS

    /** Combo do clique: corta da esquerda para a direita, sobe na diagonal, e fecha em cruz. A espada volta para a bainha em cada um. */
    private void blow(ServerPlayer p, int age, double power) {
        if (age == 0) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .55f, 1.25f + combo * .12f);
        if (age == BLOW_AT[combo] - 1) fx(p, Effect.SWING, 9, combo, p.position(), p.getLookAngle());
        boolean cross = combo == 3 && age >= CROSS_AT;
        if (combo == 3 && age == CROSS_AT - 1) {
            done.clear();
            fx(p, Effect.SWING, 9, 4, p.position(), p.getLookAngle());
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .7f, 1.05f);
        }
        if (age == (combo == 3 ? CROSS_AT + 4 : BLOW_AT[combo] + 3)) click(p, .55f);
        int at = cross ? CROSS_AT : BLOW_AT[combo];
        if (age < at || age > at + 2) return;
        var area = combo == 1 ? BasicArea.Blow.SAQUE_1 : combo == 2 ? BasicArea.Blow.SAQUE_2 : cross ? BasicArea.Blow.SAQUE_4 : BasicArea.Blow.SAQUE_3;
        for (var e : BasicArea.reached(p, area, (age - at + 1) / 3.0, done)) {
            done.add(e.getUUID());
            hit(p, e, power * BLOW_POWER[combo], "basic");
        }
        BasicArea.smash(p, area, 1, (float) (power * BLOW_POWER[combo]), done);
    }

    /** Tecla 1: some e aparece cortando na frente do primeiro inimigo, ou no fim do caminho. Desperta: o corte aberto estoura no clique. */
    private void rush(ServerPlayer p, int age, double power) {
        if (age == 0) coil(p, 1.35f);
        if (age < RUSH_AT) still(p);
        if (age == RUSH_AT) {
            from = p.position();
            Vec3 look = p.getLookAngle();
            // No chao, olhar um pouco para baixo nao encurta o caminho.
            way = p.onGround() && look.y < .12 ? flat(p) : look;
            to = reach(p, from, way, RUSH_FAR[awake ? 1 : 0], true);
            blink(p, to, way, 6);
            propel(p, way.multiply(1, 0, 1).scale(.16));
            Vec3 chest = to.add(0, 1.05, 0).add(way.scale(1.4));
            fx(p, Effect.RIFT, RUSH_CLICK - RUSH_AT, 1, from.add(0, 1.05, 0), chest.add(way.scale(1.6)));
            sound(p, to, SoundEvents.PLAYER_ATTACK_CRIT, 1.2f, .75f);
            for (var e : union(line(p, from.add(0, 1, 0), chest, 1.15), front(p, to, way, 3.3))) {
                if (!hit(p, e, power * RUSH_POWER, "1")) continue;
                marked.add(e);
                if (awake) gather(e, e.position());
                else shove(e, way.multiply(1, 0, 1).scale(.34).add(0, .16, 0));
                stun(p, e, 12, !awake);
            }
            smash(p, from.add(0, 1, 0), chest, 1.15, power * RUSH_POWER);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, chest, way);
        }
        if (age == RUSH_CLICK) {
            click(p, 1);
            if (!awake) return;
            Vec3 at = to.add(0, 1.05, 0).add(way.scale(1.8));
            fx(p, Effect.BOOM, 26, 1, at, new Vec3(BOOM_WIDE, 0, 0));
            sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), 1.1f, 1.25f);
            sound(p, at, SoundEvents.WARDEN_SONIC_BOOM, .35f, 1.8f);
            done.clear();
            for (var e : around(p, at.add(0, -1.05, 0), BOOM_WIDE)) {
                if (!hit(p, e, power * BOOM_POWER, "1")) continue;
                shove(e, Bodies.feet(e).subtract(at).multiply(1, 0, 1).normalize().scale(.55).add(0, .42, 0));
                stun(p, e, 12, true);
            }
        }
    }

    /**
     * Tecla 2: corta na frente, pula para tras sem tomar dano e corta quem estava atras. Desperta: no lugar de onde ele saiu fica um
     * vulto que segura quem estava perto, e quatro formas fecham em volta: triangulo, quadrado, hexagono e circulo.
     */
    private void retreat(ServerPlayer p, int age, double power) {
        if (age == 0) {
            coil(p, 1.5f);
            safeUntil = p.level().getGameTime() + 10;
            way = flat(p);
            from = p.position();
        }
        if (age < BACK_AT) still(p);
        if (age == FRONT_AT) {
            fx(p, Effect.SWING, 10, 5, p.position(), way);
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .9f, 1.3f);
            for (var e : front(p, p.position(), way, 3.6)) {
                if (!hit(p, e, power * FRONT_POWER, "2")) continue;
                if (awake) gather(e, from);
                else shove(e, way.scale(.32).add(0, .14, 0));
                stun(p, e, 12, !awake);
            }
        }
        if (age == BACK_AT) {
            from = p.position();
            to = reach(p, from, way.scale(-1), RETREAT_FAR, false);
            if (awake) fx(p, Effect.DECOY, SHAPE_AT[3] - BACK_AT + 14, 0, from, way);
            blink(p, to.add(0, free(p, to.add(0, .7, 0)) ? .7 : 0, 0), way.scale(-1), 7);
            propel(p, way.scale(-.16).add(0, .18, 0));
        }
        if (age == BEHIND_AT) {
            Vec3 back = way.scale(-1);
            fx(p, Effect.SWING, 10, 6, p.position(), back);
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.05f);
            done.clear();
            for (var e : front(p, p.position().add(way.scale(.6)), back, 4)) {
                if (!hit(p, e, power * BEHIND_POWER, "2")) continue;
                shove(e, back.scale(.30).add(0, .20, 0));
                stun(p, e, 10, true);
            }
        }
        if (awake) for (int n = 0; n < SHAPE_AT.length; n++) {
            boolean closing = n == SHAPE_AT.length - 1;
            if (age == SHAPE_AT[n] - 2) for (var e : around(p, from, SHAPE_WIDE + .8)) gather(e, from);
            if (age != SHAPE_AT[n]) continue;
            done.clear();
            sound(p, from, closing ? SoundEvents.TRIDENT_THUNDER.value() : SoundEvents.PLAYER_ATTACK_SWEEP, closing ? .5f : .9f, closing ? 1.7f : 1.2f + n * .2f);
            for (var e : around(p, from, SHAPE_WIDE)) {
                if (!hit(p, e, power * SHAPE_POWER[n], "2")) continue;
                if (closing) shove(e, new Vec3(0, .55, 0));
                else gather(e, from);
                if (n == 0 || closing) stun(p, e, 14, closing);
            }
            if (closing) CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, from.add(0, 1, 0), way);
        }
        if (age == RETREAT_CLICK) click(p, 1);
    }

    /** Tecla 3: aparece la em cima e desce pisando. Desperta: tres pisadas, cada uma maior, e a ultima abre o chao. */
    private void stomp(ServerPlayer p, int age, double power) {
        if (age == 0) {
            coil(p, 1.1f);
            way = flat(p);
        }
        if (age < UP_AT) still(p);
        int blows = awake ? 3 : 1;
        for (int n = 0; n < blows; n++) {
            if (age == (n == 0 ? UP_AT : STOMP_AT[n - 1] + 3)) {
                from = p.position();
                double up = n == 2 ? UP_FAR + 2 : UP_FAR - n;
                to = reach(p, from, new Vec3(0, 1, 0), up, false);
                floats(p, true);
                blink(p, to, new Vec3(0, 1, 0), 6);
                propel(p, Vec3.ZERO);
            }
            if (age == STOMP_AT[n] - 1) {
                from = p.position();
                to = below(p, marked);
                floats(p, false);
                Vec3 down = to.subtract(from);
                blink(p, to, down.lengthSqr() < .01 ? new Vec3(0, -1, 0) : down.normalize(), 5);
                propel(p, new Vec3(0, -.2, 0));
            }
            if (age != STOMP_AT[n]) continue;
            boolean closing = n == blows - 1;
            double wide = STOMP_WIDE[awake ? n : 0];
            done.clear();
            Vec3 at = p.position();
            fx(p, Effect.SLAM, 30, awake ? n + 1 : 0, at, new Vec3(wide, 0, 0));
            sound(p, at, n == 2 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, 1.1f, 1.05f - n * .15f);
            sound(p, at, SoundEvents.GENERIC_EXPLODE.value(), .5f + n * .2f, 1.3f - n * .2f);
            if (closing) CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, at.add(0, .6, 0), new Vec3(0, -1, 0));
            for (var e : around(p, at, wide)) {
                if (!hit(p, e, power * (awake ? STOMP_POWER[n] : STOMP_SINGLE), "3")) continue;
                if (!marked.contains(e)) marked.add(e);
                if (closing) shove(e, Bodies.feet(e).subtract(at).multiply(1, 0, 1).normalize().scale(.26).add(0, .52, 0));
                else gather(e, at);
                stun(p, e, closing ? 14 : 12, closing);
            }
        }
        if (age == STOMP_AT[blows - 1] + 5) click(p, 1);
    }

    /**
     * Tecla 4: a viagem. O jogador voa reto para onde olha e o corpo vai aparecendo em volta desse caminho. Quem o corpo toca leva um
     * corte. Golpe que chega nele encontra so o vulto, e isso custa energia.
     */
    private void voyage(ServerPlayer p, int age, double power, long now) {
        if (age == 0) {
            floats(p, true);
            coil(p, .9f);
            sound(p, p.position(), SoundEvents.BREEZE_IDLE_AIR, 1, 1.4f);
            to = p.position();
        }
        p.fallDistance = 0;
        // O primeiro segundo ja foi pago na tecla.
        if (!simple && age >= 20 && age % 4 == 3 && !SantoryuSkills.spendEnergy(p, 1)) leaving = true;
        if (leaving && age >= VOYAGE_LEAST) {
            stopVoyage(p);
            return;
        }
        if (age % HOP != 1) return;
        int i = age / HOP;
        if (i % 2 == 0) done.clear();
        Vec3 look = p.getLookAngle(), last = to;
        to = beside(p.level(), p, p.position().add(look.scale(1.4)), turned(p.getYRot(), hop(seed(p), i)));
        sound(p, to, SoundEvents.PLAYER_ATTACK_SWEEP, .45f, 1.5f + (i % 3) * .12f);
        for (var e : line(p, last.add(0, 1, 0), to.add(0, 1, 0), 1.3)) {
            if (!hit(p, e, power * PASS_POWER, "4")) continue;
            fx(p, Effect.PASS, 8, i, Bodies.box(e).getCenter(), look);
            shove(e, look.multiply(1, 0, 1).scale(.12).add(0, .08, 0));
        }
    }

    /** O que os clientes usam para sortear os pontos da viagem. Igual nos dois lados. */
    private long seed(ServerPlayer p) { return start * 31 + p.getId(); }

    private void stopVoyage(ServerPlayer p) {
        Vec3 v = p.getLookAngle();
        propel(p, new Vec3(v.x * .3, Math.max(.08, v.y * .2), v.z * .3));
        fx(p, Effect.CLICK, 10, 0, p.position(), Vec3.ZERO);
        click(p, .8f);
        end(p);
    }

    /** O clique durante a viagem: aparece no inimigo da mira e corta. */
    private void exit(ServerPlayer p, int age, double power) {
        if (age == 0) {
            way = p.getLookAngle();
            from = p.position();
            to = reach(p, from, way, 6, true);
        }
        if (age == EXIT_AT) {
            blink(p, to, way, 5);
            propel(p, way.scale(.18).add(0, .06, 0));
            fx(p, Effect.RIFT, 7, 2, from.add(0, 1.05, 0), to.add(0, 1.05, 0).add(way.scale(2.4)));
            sound(p, to, SoundEvents.PLAYER_ATTACK_CRIT, 1.1f, .85f);
            for (var e : union(line(p, from.add(0, 1, 0), to.add(0, 1, 0).add(way.scale(1.5)), 1.2), front(p, to, way, 3.4))) {
                if (!hit(p, e, power * EXIT_POWER, "4")) continue;
                shove(e, way.multiply(1, 0, 1).scale(.32).add(0, .24, 0));
                stun(p, e, 12, true);
            }
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, to.add(0, 1, 0).add(way.scale(1.5)), way);
        }
        if (age == EXIT_AT + 6) click(p, .9f);
    }

    /** Tecla 5: seis cortes em zigue-zague num piscar, e os rasgos so abrem quando a espada fecha. */
    private void zigzag(ServerPlayer p, int age, double power) {
        if (age == 0) {
            coil(p, 1.0f);
            way = p.onGround() && p.getLookAngle().y < .12 ? flat(p) : p.getLookAngle();
        }
        if (age < ZIG_FROM || age > ZIG_FROM + 2) still(p);
        if (age == ZIG_FROM) {
            from = p.position();
            to = reach(p, from, way, ZIG_FAR, false);
            safeUntil = p.level().getGameTime() + ZIGS * ZIG_EVERY + 2;
            // O desenho parte do caminho inteiro, entao vai antes do teleporte.
            fx(p, Effect.ZIGZAG, ZIG_CLICK - ZIG_FROM, 0, from, to);
            place(p, to);
        }
        int n = (age - ZIG_FROM) / ZIG_EVERY;
        if (age >= ZIG_FROM && (age - ZIG_FROM) % ZIG_EVERY == 0 && n <= ZIGS) {
            done.clear();
            Vec3 a = zig(p.level(), p, from, to, n), b = zig(p.level(), p, from, to, n + 1);
            sound(p, b, SoundEvents.PLAYER_ATTACK_SWEEP, .8f, 1.1f + n * .12f);
            for (var e : line(p, a.add(0, 1, 0), b.add(0, 1, 0), 1.25)) {
                if (!hit(p, e, power * ZIG_POWER, "5")) continue;
                if (!marked.contains(e)) {
                    marked.add(e);
                    stun(p, e, 24, false);
                }
                gather(e, e.position());
            }
        }
        if (age != ZIG_CLICK) return;
        click(p, 1.2f);
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), way);
        sound(p, to, SoundEvents.TRIDENT_THUNDER.value(), .6f, 1.5f);
        sound(p, from.lerp(to, .5), SoundEvents.GENERIC_EXPLODE.value(), .7f, 1.4f);
        for (var e : marked) {
            if (!hit(p, e, power * ZIG_OPEN, "5")) continue;
            fx(p, Effect.STRUCK, 16, 5, Bodies.box(e).getCenter(), way);
            shove(e, new Vec3(0, .48, 0).add(way.multiply(1, 0, 1).scale(.2)));
            stun(p, e, 14, true);
        }
    }

    /** Tecla 6: uma boca abre no chao da mira, prende quem esta em cima e fecha. */
    private void fangs(ServerPlayer p, int age, double power) {
        still(p);
        if (age == 0) {
            coil(p, .8f);
            way = flat(p);
            to = ground(p, FANGS_FAR);
            fx(p, Effect.FANGS, BITE_AT + 30, 0, to, new Vec3(FANGS_WIDE, 0, 0));
            sound(p, to, SoundEvents.WARDEN_DIG, .8f, 1.6f);
        }
        if (age == FANGS_AT) {
            sound(p, to, SoundEvents.EVOKER_FANGS_ATTACK, 1.2f, .7f);
            for (var e : around(p, to, FANGS_WIDE)) {
                if (!hit(p, e, power * FANGS_POWER, "6")) continue;
                marked.add(e);
                stun(p, e, BITE_AT - FANGS_AT + 4, false);
                gather(e, to);
            }
        }
        if (age > FANGS_AT && age < BITE_AT && age % 3 == 0) for (var e : around(p, to, FANGS_WIDE + .4)) gather(e, to);
        if (age != BITE_AT) return;
        click(p, 1);
        sound(p, to, SoundEvents.EVOKER_FANGS_ATTACK, 1.5f, .5f);
        sound(p, to, SoundEvents.MACE_SMASH_GROUND, 1, .7f);
        CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, to.add(0, 1.2, 0), way);
        done.clear();
        for (var e : around(p, to, FANGS_WIDE)) {
            if (!hit(p, e, power * BITE_POWER, "6")) continue;
            shove(e, new Vec3(0, .62, 0));
            stun(p, e, 14, true);
        }
    }

    /** Tecla 7: sobe devagar e fica no ar em camera lenta enquanto o jogador risca o corte no circulo. */
    private void draw(ServerPlayer p, int age) {
        if (age == 0) {
            if (p.isPassenger()) p.stopRiding();
            floats(p, true);
            propel(p, p.getDeltaMovement().multiply(.15, 0, .15).add(0, .12, 0));
            fx(p, Effect.OPEN, 120, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, .9f, .55f);
            sound(p, p.position(), SoundEvents.WARDEN_HEARTBEAT, 1.4f, .8f);
        }
        p.fallDistance = 0;
        if (age % 20 == 10) sound(p, p.position(), SoundEvents.WARDEN_HEARTBEAT, 1.2f, .8f + age * .004f);
        if (age >= limit - 1) giveUp(p);
    }

    /** A linha foi riscada. Os dois pontos vem do circulo, de -1 a 1. */
    static void release(ServerPlayer p, float ax, float ay, float bx, float by) {
        var k = ACTIVE.get(p);
        if (k == null || k.action != CUT || !StyleService.canAct(p, StyleId.SAQUE)) return;
        Vec3[] fan = fan(p.getXRot(), p.getYRot(), ax, ay, bx, by);
        if (fan == null) return;
        long now = p.level().getGameTime();
        k.action = RELEASE;
        k.start = now;
        k.last = -1;
        k.limit = RELEASE_TICKS;
        k.done.clear();
        k.from = fan[0];
        k.to = fan[1];
        k.way = p.getLookAngle();
        sync(p);
        k.advance(p, now);
    }

    private void slice(ServerPlayer p, int age, double power) {
        p.fallDistance = 0;
        if (age == 0) sound(p, p.position(), SoundEvents.TRIDENT_RETURN, 1, 1.9f);
        if (age == CUT_AT) {
            Vec3 eye = p.getEyePosition().add(0, -.2, 0);
            cut = SaqueCut.begin(p, eye, from, to, CUT_CLICK - CUT_AT);
            var slice = new Slice(p.getId(), p.level().getGameTime(), eye, from, to, (float) cut.far, cut.scars());
            PacketDistributor.sendToPlayersNear(p.serverLevel(), null, eye.x, eye.y, eye.z, 160, slice);
            CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, p.getEyePosition().add(way.scale(3)), to.subtract(from).normalize());
            sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), 2, .55f);
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.5f, .5f);
            sound(p, p.position().add(way.scale(14)), SoundEvents.WARDEN_SONIC_BOOM, 1.6f, .7f);
        }
        if (cut == null) return;
        int run = age - CUT_AT;
        double near = run * SaqueCut.SPEED, far = Math.min(cut.far, near + SaqueCut.SPEED);
        if (near < cut.far) for (var e : Bodies.near(p, new AABB(cut.eye, cut.eye).inflate(far + 2), e -> valid(p, e) && !BasicArea.spared(p, e) && !done.contains(e.getUUID()) && cut.meets(Bodies.box(e), near, far))) {
            done.add(e.getUUID());
            if (!hit(p, e, power * CUT_POWER, "7")) continue;
            fx(p, Effect.STRUCK, 20, 7, Bodies.box(e).getCenter(), cut.n);
            gather(e, e.position());
            stun(p, e, CUT_CLICK - age + 6, false);
        }
        if (age == CUT_CLICK) {
            click(p, 1.6f);
            sound(p, p.position().add(way.scale(12)), SoundEvents.GENERIC_EXPLODE.value(), 2.2f, .5f);
            floats(p, false);
        }
    }

    /** Desistiu, demorou ou foi interrompido antes de cortar: a energia volta e a espera e curta. */
    private void giveUp(ServerPlayer p) {
        SantoryuSkills.refundEnergy(p, move(CUT).energy());
        p.getPersistentData().putLong(PREFIX + CUT, p.level().getGameTime() + 60);
        floats(p, false);
        action = LAND;
        start = p.level().getGameTime();
        last = -1;
        limit = 10;
        sync(p);
    }

    /** O que cai do corte machuca quem esta embaixo. */
    static void crush(ServerPlayer p, AABB area, double power) {
        var k = of(p);
        for (var e : Bodies.near(p, area, e -> valid(p, e) && !BasicArea.spared(p, e) && Bodies.box(e).intersects(area)))
            if (k.hit(p, e, power(p) * power, "rubble")) k.stun(p, e, 14, false);
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 8) {
                k.fx(p, Effect.GATHER, IMPACT - 8, 1, p.position(), new Vec3(6, 0, 0));
                sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 1, .5f);
            }
            if (age < IMPACT && age % 14 == 4) sound(p, p.position(), SoundEvents.WARDEN_HEARTBEAT, 1.5f, .7f + age * .008f);
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 44, 0, p.position(), new Vec3(18, 0, 0));
                k.click(p, 2);
                sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), 1.2f, .6f);
                sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .7f);
                CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, p.getEyePosition().add(p.getLookAngle().scale(2)), p.getLookAngle());
            }
            return;
        }
        double[] out = timing(EnxadaAnimationTiming.transition(phase, mode)).out();
        if (out.length == 0) return;
        if (age == Math.max(1, Math.round(out[0] * 20))) {
            k.fx(p, Effect.READY, 16, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), SoundEvents.TRIDENT_RETURN, .7f, 1.7f);
        }
        if (age == Math.round(out[1] * 20)) k.click(p, .8f);
    }

    /** O estalo da espada entrando na bainha. E a assinatura do estilo: o que ele cortou so abre agora. */
    private void click(ServerPlayer p, float weight) {
        sound(p, p.position(), SoundEvents.IRON_TRAPDOOR_CLOSE, .5f * weight, 1.9f);
        sound(p, p.position(), SoundEvents.AMETHYST_BLOCK_HIT, .8f * weight, 1.5f);
        if (weight >= 1) fx(p, Effect.CLICK, 12, 1, p.position(), Vec3.ZERO);
    }

    private void coil(ServerPlayer p, float pitch) {
        fx(p, Effect.COIL, 8, action, p.position(), p.getLookAngle());
        sound(p, p.position(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), .8f, pitch);
    }

    // ---------------------------------------------------------------- teleportes

    /** Direcao em que o jogador olha, sem subir nem descer. */
    private static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }

    /** Um passo visto de quem olha para yaw: x para a direita, y para cima, z para a frente. */
    public static Vec3 turned(float yaw, Vec3 step) {
        Vec3 ahead = Vec3.directionFromRotation(0, yaw);
        return new Vec3(-ahead.z * step.x + ahead.x * step.z, step.y, ahead.x * step.x + ahead.z * step.z);
    }

    private static boolean free(ServerPlayer p, Vec3 at) {
        return p.level().getWorldBorder().isWithinBounds(at.x, at.z) && p.level().hasChunkAt(BlockPos.containing(at))
                && p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at).deflate(1e-3));
    }

    /**
     * Ate onde da para aparecer indo para um lado. Ele anda em passos pequenos, sobe degraus e nunca atravessa parede.
     * @param meet para antes do primeiro inimigo do caminho
     */
    private static Vec3 reach(ServerPlayer p, Vec3 from, Vec3 way, double far, boolean meet) {
        LivingEntity first = null;
        if (meet) {
            Vec3 chest = from.add(0, 1, 0);
            for (var e : line(p, chest, chest.add(way.scale(far + 1)), .7))
                if (first == null || Bodies.box(e).getCenter().distanceToSqr(chest) < Bodies.box(first).getCenter().distanceToSqr(chest)) first = e;
        }
        Vec3 at = from;
        for (double s = .4; s <= far + 1e-6; s += .4) {
            Vec3 next = at.add(way.scale(.4));
            if (clip(p, at.add(0, 1, 0), next.add(0, 1, 0)).getType() != HitResult.Type.MISS) break;
            if (!free(p, next)) {
                double step = Math.abs(way.y) > .7 ? -1 : free(p, next.add(0, .55, 0)) ? .55 : free(p, next.add(0, 1.05, 0)) ? 1.05 : -1;
                if (step < 0) break;
                next = next.add(0, step, 0);
            }
            if (first != null) {
                double gap = Bodies.box(first).getCenter().subtract(next).multiply(1, 0, 1).length() - Bodies.box(first).getXsize() / 2;
                if (gap < 1.1 && s > .4 || gap < .5) break;
            }
            at = next;
        }
        return at;
    }

    /**
     * Onde a pisada cai: em cima do primeiro inimigo para o lado da mira, ou ate seis blocos para la se nao ha ninguem.
     *
     * @param held quem a pisada anterior pegou. As seguintes voltam nele
     */
    private static Vec3 below(ServerPlayer p, List<LivingEntity> held) {
        Vec3 at = p.position(), look = p.getLookAngle(), side = look.multiply(1, 0, 1);
        double far = look.y > -.05 ? 6 : Math.min(6, side.length() / -look.y * 7);
        side = side.lengthSqr() > 1e-4 ? side.normalize() : flat(p);
        LivingEntity prey = null;
        double best = Double.MAX_VALUE;
        for (var e : held.isEmpty() ? Bodies.near(p, p.getBoundingBox().inflate(8.5, 14, 8.5), e -> valid(p, e) && !BasicArea.spared(p, e)) : held) {
            if (!e.isAlive()) continue;
            Vec3 d = Bodies.feet(e).subtract(at).multiply(1, 0, 1);
            double along = d.dot(side), off = d.subtract(side.scale(along)).length(), size = d.length();
            if (held.isEmpty() ? along < -.8 || along > 7.5 || off > 1.6 : size > 10) continue;
            if (size < best) {
                best = size;
                prey = e;
            }
        }
        if (prey != null) {
            Vec3 d = Bodies.feet(prey).subtract(at).multiply(1, 0, 1);
            if (d.length() > .9) at = reach(p, at, d.normalize(), d.length() - .8, false);
        } else at = reach(p, at, side, far, true);
        var hit = clip(p, at.add(0, .1, 0), at.add(0, -26, 0));
        Vec3 down = new Vec3(at.x, hit.getLocation().y, at.z);
        // Uma quina ainda pode segurar o corpo.
        while (!free(p, down) && down.y < at.y) down = down.add(0, .25, 0);
        return down.y > at.y ? at : down;
    }

    /** O chao que a mira aponta. */
    private static Vec3 ground(ServerPlayer p, double far) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 at = clip(p, eye, eye.add(look.scale(far))).getLocation();
        for (var e : line(p, eye, at, .5)) if (Bodies.feet(e).distanceToSqr(eye) < at.distanceToSqr(eye)) at = Bodies.feet(e).add(0, .5, 0);
        Vec3 back = at.subtract(look.multiply(1, 0, 1).scale(.2)).add(0, .3, 0);
        return clip(p, back, back.add(0, -12, 0)).getLocation();
    }

    /** Muda o jogador de lugar sem mexer na mira dele. */
    private static void place(ServerPlayer p, Vec3 to) {
        if (p.isPassenger()) p.stopRiding();
        p.fallDistance = 0;
        p.connection.teleport(to.x, to.y, to.z, p.getYRot(), p.getXRot(), Set.of(RelativeMovement.Y_ROT, RelativeMovement.X_ROT));
        // Sem isto o servidor volta o corpo para o lugar antigo no fim do tick, ate o cliente responder.
        p.connection.resetPosition();
        p.fallDistance = 0;
    }

    /** @param soft em quantos ticks a camera do proprio jogador alcanca o corpo */
    private void blink(ServerPlayer p, Vec3 to, Vec3 way, int soft) {
        Vec3 from = p.position();
        place(p, to);
        fx(p, Effect.BLINK, 14, soft, from, to);
        sound(p, from, SoundEvents.ENDER_EYE_DEATH, .5f, 1.7f);
        sound(p, to, SoundEvents.BREEZE_SHOOT, .55f, 1.6f);
    }

    /** Sem peso: nao cai, e o servidor nao acha que ele esta voando sem poder. */
    private static void floats(ServerPlayer p, boolean on) {
        var gravity = p.getAttribute(Attributes.GRAVITY);
        if (gravity == null) return;
        gravity.removeModifier(FLOAT);
        if (on) gravity.addTransientModifier(new AttributeModifier(FLOAT, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Teleporte que nao apanha, e a viagem em que o golpe acha so o vulto. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void incoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var k = ACTIVE.get(p);
        if (k == null || k.action == 0) return;
        long now = p.level().getGameTime();
        if (now <= k.safeUntil) event.setCanceled(true);
        else if (k.action == VOYAGE && event.getSource().getEntity() != null && now - k.start >= HOP) {
            boolean paid = k.simple ? k.tolls < 1 : SantoryuSkills.spendEnergy(p, DODGE_COST);
            k.tolls++;
            if (!paid) {
                k.leaving = true;
                return;
            }
            event.setCanceled(true);
            // Uma rajada conta como um golpe so.
            k.safeUntil = now + 6;
            k.fx(p, Effect.DODGE, 14, k.tolls, p.position(), p.getLookAngle());
            sound(p, p.position(), SoundEvents.ENDER_EYE_DEATH, .9f, 1.3f);
        }
    }

    // ================================================================ O MOTOR. So mexa se a skill pedir uma regra nova.

    private static SaqueSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new SaqueSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.action = k.queued = 0;
        k.calm = 0;
        k.chains.clear();
        floats(p, false);
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, ready, calm, keen);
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
        return k != null && (k.action > 0 && k.action < BASIC || k.action == EXIT || k.action == RELEASE);
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.action == 0 || k.action == VOYAGE || k.action == BASIC || k.action == LAND || k.open(p));
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) {
        return landed && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        floats(p, false);
        k.action = 0;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        floats(p, false);
        action = combo = 0;
        keen = false;
        cut = null;
        calm = p.level().getGameTime() + CALM_TICKS;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        var k = of(p);
        if (key == LET_GO) {
            if (k.action == VOYAGE) k.leaving = true;
            return;
        }
        if (key == GIVE_UP) {
            if (k.action == CUT) k.giveUp(p);
            return;
        }
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.SAQUE || !enabled(s.mode(), key)) return;
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.SAQUE) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p) || k.action == VOYAGE || k.action == CUT || k.action == RELEASE) return;
        if (k.action != 0 && k.action != LAND && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (now < ready(p, key) || p.getAbilities().flying && (key == VOYAGE || key == CUT)) return;
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = k.simple ? SIMPLE_VOYAGE : TICKS[key][k.awake ? 1 : 0];
        if (p.isFallFlying()) p.stopFallFlying();
        sync(p);
        k.advance(p, now);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        keen = calm != 0 && now >= calm && (key == BASIC || key == RUSH);
        calm = 0;
        action = key;
        start = now;
        last = -1;
        combo = repaid = queued = tolls = 0;
        landed = leaving = false;
        cut = null;
        awake = s.mode() == StyleMode.AWAKENED;
        simple = s.mode() == StyleMode.SIMPLE;
        done.clear();
        marked.clear();
        floats(p, false);
        if (keen) fx(p, Effect.GLINT, 8, 1, p.position(), Vec3.ZERO);
    }

    /** Clique: golpe do combo, ou o corte de saida quando esta na viagem. */
    static void basic(ServerPlayer p, StyleState s) {
        var k = of(p);
        if (!canBasic(p)) return;
        long now = p.level().getGameTime();
        if (k.action == VOYAGE) {
            if (now - k.start < VOYAGE_LEAST) return;
            k.begin(p, s, EXIT, now);
            k.limit = EXIT_TICKS;
            sync(p);
            k.advance(p, now);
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
        if (k.action != 0 && (CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p))) {
            if (k.action == CUT) k.giveUp(p);
            k.end(p);
        }
        k.advance(p, now);
        if (k.queued != 0) {
            int key = k.queued;
            if (now > k.queuedUntil) k.queued = 0;
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                input(p, key);
            }
        }
        // A lamina descansou: o proximo golpe sai mais forte, e um brilho avisa.
        if (k.action == 0) {
            if (k.calm == 0) {
                k.calm = now + CALM_TICKS;
                sync(p);
            } else if (k.calm == now) k.fx(p, Effect.GLINT, 12, 0, p.position(), Vec3.ZERO);
        }
        k.chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    private void advance(ServerPlayer p, long now) {
        if (action == 0 || last == now) return;
        last = now;
        int age = (int) (now - start);
        if (age >= limit) {
            if (action == VOYAGE) stopVoyage(p);
            else end(p);
            return;
        }
        double power = power(p);
        if (keen) power *= KEEN;
        switch (action) {
            case BASIC -> blow(p, age, power);
            case RUSH -> rush(p, age, power);
            case RETREAT -> retreat(p, age, power);
            case STOMP -> stomp(p, age, power);
            case VOYAGE -> voyage(p, age, power, now);
            case EXIT -> exit(p, age, power);
            case ZIGZAG -> zigzag(p, age, power);
            case FANGS -> fangs(p, age, power);
            case CUT -> draw(p, age);
            case RELEASE -> slice(p, age, power);
            default -> {}
        }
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
        return Bodies.along(p, from, to, radius, e -> valid(p, e) && !BasicArea.spared(p, e)
                && clip(p, from, Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS);
    }

    /** Quem esta em volta de um ponto, sem parede no meio. */
    private static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius) {
        return Bodies.near(p, new AABB(center, center).inflate(radius, 3.2, radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && Bodies.box(e).getCenter().subtract(center).horizontalDistance() <= radius + Bodies.box(e).getXsize() / 2
                && clip(p, center.add(0, 1, 0), Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS);
    }

    /** Quem esta num leque aberto a partir de um lugar. */
    private static List<LivingEntity> front(ServerPlayer p, Vec3 at, Vec3 way, double radius) {
        Vec3 d = way.multiply(1, 0, 1).lengthSqr() < 1e-4 ? flat(p) : way.multiply(1, 0, 1).normalize();
        return around(p, at, radius).stream().filter(e -> {
            Vec3 to = Bodies.box(e).getCenter().subtract(at).multiply(1, 0, 1);
            double wide = Bodies.box(e).getXsize() / 2 + .5;
            return to.length() <= wide || to.dot(d) >= to.length() * .30 - wide * .5;
        }).toList();
    }

    private static List<LivingEntity> union(List<LivingEntity> a, List<LivingEntity> b) {
        var all = new java.util.LinkedHashSet<>(a);
        all.addAll(b);
        return new ArrayList<>(all);
    }

    /** Cristais e partes de chefe que nao sao criaturas. */
    private void smash(ServerPlayer p, Vec3 from, Vec3 to, double radius, double damage) { Bodies.smash(p, from, to, radius, (float) damage, done); }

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

    /** Atordoa. So os dois primeiros de um combo seguram. moving = o corpo continua voando com o empurrao. */
    private void stun(ServerPlayer p, LivingEntity e, int ticks, boolean moving) {
        var chain = chains.get(e);
        if (chain != null && ++chain.stuns > CHAIN_STUNS) return;
        if (moving) SantoryuSkills.stunWithMomentum(e, ticks);
        else SantoryuSkills.stun(e, ticks);
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.saque_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "saque_" + id);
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
