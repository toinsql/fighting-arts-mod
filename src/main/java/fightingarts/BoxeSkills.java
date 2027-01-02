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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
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
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Boxe.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class BoxeSkills {
    private static final Map<ServerPlayer, BoxeSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_boxe_";
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final ResourceLocation FIRM_ID = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "boxe_firm");
    /** Numero de cada bola de fogo, para o cliente saber qual acabou. */
    private static int serial;

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int repaid, queued;
    private long queuedUntil;
    private Vec3 aim = Vec3.ZERO;
    /** Quem este golpe ja acertou. Limpe com done.clear() quando a skill tem mais de um golpe. */
    private final Set<UUID> done = new HashSet<>();
    private final List<Ball> balls = new ArrayList<>();
    private final List<Bolt> bolts = new ArrayList<>();
    private final List<Cinder> cinders = new ArrayList<>();
    private final List<Ground> grounds = new ArrayList<>();
    private Bird bird;
    /** A cabeca que ele segura na tecla 3. */
    private LivingEntity mark;
    private Vec3 spot = Vec3.ZERO;
    /** Brasas acesas e ate quando. hot = a skill de agora gastou as cinco. lit = esta acao ja acendeu a sua. */
    private int embers;
    private long emberEnd, rebirth, safeUntil;
    /** Ate quando ele cai sem se machucar. */
    private long soft;
    private boolean hot, lit, lifting;
    /** Quem sobe junto com o Shoryuken. */
    private final List<LivingEntity> lifted = new ArrayList<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    /** O Hadouken. Arrasta quem pega; taken = quantas mordidas cada um ja levou. */
    private static final class Ball {
        Vec3 at;
        final Vec3 step;
        final int id;
        final double power;
        final boolean hot, awake;
        int life = WAVE_LIFE;
        final Map<LivingEntity, int[]> taken = new HashMap<>();

        Ball(Vec3 at, Vec3 step, int id, double power, boolean hot, boolean awake) {
            this.at = at;
            this.step = step;
            this.id = id;
            this.power = power;
            this.hot = hot;
            this.awake = awake;
        }
    }

    /** Um tiro da barragem desperta. Para no primeiro que encontra; o ultimo atravessa. */
    private static final class Bolt {
        Vec3 at;
        final Vec3 step;
        final boolean last;
        int life = (int) Math.ceil(BOLT_FAR / BOLT_SPEED);
        final Set<UUID> hit = new HashSet<>();

        Bolt(Vec3 at, Vec3 step, boolean last) {
            this.at = at;
            this.step = step;
            this.last = last;
        }
    }

    /** Uma brasa que quica. */
    private static final class Cinder {
        Vec3 at, go;
        final int id;
        int life = 46;

        Cinder(Vec3 at, Vec3 go, int id) {
            this.at = at;
            this.go = go;
            this.id = id;
        }
    }

    /** Um pedaco de chao que queima: o rastro da investida e o lugar quente do soco no ar. */
    private static final class Ground {
        final Vec3 at;
        final double radius, power;
        final String id;
        final long end;
        long next;
        final int step;

        Ground(Vec3 at, double radius, double power, String id, long now, int ticks, int step) {
            this.at = at;
            this.radius = radius;
            this.power = power;
            this.id = id;
            this.step = step;
            next = now + step;
            end = now + ticks;
        }
    }

    private static final class Bird {
        final Vec3 from, to;
        final long start;
        final boolean stuck;
        int out;
        final List<LivingEntity> held = new ArrayList<>();
        final Set<UUID> hit = new HashSet<>();

        Bird(Vec3 from, Vec3 to, int out, long start, boolean stuck) {
            this.from = from;
            this.to = to;
            this.out = out;
            this.start = start;
            this.stuck = stuck;
        }
    }

    private BoxeSkills() {}

    // ================================================================ AS SKILLS. Mexa aqui.

    /** Combo do clique: jab, cruzado e o soco pra cima. O alcance de cada um esta em BasicArea.Blow.BOXE_1 a BOXE_3. */
    private void blow(ServerPlayer p, int age, double power) {
        if (age == 0) sound(p, p.position(), combo == 3 ? CombatSounds.GLOVE_HEAVY : CombatSounds.GLOVE_SWING, 1, combo == 3 ? 1.06f : 1 + combo * .04f);
        if (age == BLOW_AT[combo] - 1) fx(p, Effect.SWING, 9, combo, Vec3.ZERO, Vec3.ZERO);
        if (age < BLOW_AT[combo] || age > BLOW_AT[combo] + 2) return;
        var area = combo == 1 ? BasicArea.Blow.BOXE_1 : combo == 2 ? BasicArea.Blow.BOXE_2 : BasicArea.Blow.BOXE_3;
        for (var e : BasicArea.reached(p, area, (age - BLOW_AT[combo] + 1) / 3.0, done)) {
            done.add(e.getUUID());
            if (!strike(p, e, BLOW_POWER[combo], "basic")) continue;
            land(p, e, combo == 3 ? 1 : 0, combo == 3 ? UP.add(flat(p).scale(.4)) : flat(p));
            // O terceiro tira o alvo do chao, um palmo: abre o Shoryuken.
            if (combo == 3) carry(e, flat(p).scale(.12).add(0, .42, 0));
        }
    }

    /** Tecla 1: Shoryuken. Nada o machuca enquanto sobe da base ate o primeiro golpe. O alvo sobe junto. Desperto, um pilar de fogo sobe atras. */
    private void rise(ServerPlayer p, int age) {
        int a = awake ? 1 : 0;
        long now = p.level().getGameTime();
        Vec3 d = flat(p);
        if (age == 0) {
            sound(p, p.position(), CombatSounds.GLOVE_HEAVY, 1, .9f);
            fx(p, Effect.WIND, RISE_AT, 1, Vec3.ZERO, Vec3.ZERO);
        }
        if (age < RISE_AT) { still(p); if (age >= 2) safeUntil = now + 2; }
        if (age == RISE_AT) {
            safeUntil = now + 3;
            spot = p.position();
            lifting = false;
            p.setOnGround(false);
            propel(p, d.scale(.13).add(0, RISE_LIFT[a], 0));
            fx(p, Effect.RISE, awake ? 34 : 26, hot ? 1 : 0, p.position(), d);
            sound(p, p.position(), awake ? CombatSounds.RISE_FIRE : CombatSounds.RISE, 1.5f, 1);
        }
        p.fallDistance = 0;
        // Num PC travado o servidor pode achar que ele ja pousou antes de a queda de verdade chegar.
        soft = now + 40;
        for (int n = 0; n < RISE_HITS[a].length; n++) {
            if (age != RISE_HITS[a][n]) continue;
            boolean first = n == 0, end = n == RISE_HITS[a].length - 1;
            done.clear();
            List<LivingEntity> who = first ? front(p, 2.5, 62) : near(p, p.position().add(0, 1.6, 0).add(d.scale(.9)), 2.3);
            for (var e : who) {
                if (!strike(p, e, RISE_POWER[a][n], "1")) continue;
                land(p, e, end ? 2 : 1, UP.add(d.scale(.3)));
                if (end) {
                    carry(e, d.scale(.42).add(0, .52, 0));
                    stun(p, e, 22, true);
                } else {
                    carry(e, d.scale(.10).add(0, Math.max(.1, p.getDeltaMovement().y), 0));
                    if (first) { lifted.add(e); stun(p, e, 16, true); }
                }
            }
            if (first && landed) CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, p.getEyePosition().add(d.scale(1.1)).add(0, .3, 0), UP.add(d.scale(.5)).normalize());
            if (end && landed) sound(p, p.position().add(0, 2, 0), CombatSounds.GLOVE_BOOM, 1.5f, 1.05f);
        }
        // Quem foi pego pelo primeiro golpe acompanha o punho ate o ultimo.
        int top = RISE_HITS[a][RISE_HITS[a].length - 1];
        if (age > RISE_AT && age < top) for (var e : lifted) if (valid(p, e)) {
            Vec3 to = p.position().add(d.scale(.95 + e.getBbWidth() / 2)).add(0, .55, 0).subtract(e.position());
            carry(e, new Vec3(to.x * .5, Math.clamp(to.y * .5 + p.getDeltaMovement().y, -.5, 1.3), to.z * .5));
        }
        if (age == top) lifted.clear();
        if (p.getAbilities().flying && age > 26) { end(p); return; }
        // Com a internet lenta o cliente demora para sair do chao: so conta como queda depois de ter subido.
        if (p.getY() > spot.y + .8) lifting = true;
        if (age > RISE_AT + 4 && (lifting || age > 26) && (p.onGround() || p.isInWater())) {
            fx(p, Effect.LAND, 18, landed ? 0 : 1, p.position(), Vec3.ZERO);
            sound(p, p.position(), CombatSounds.GLOVE_SWING, 1, .7f);
            action = RISE_LAND;
            start = now;
            last = now;
            limit = landed ? RISE_REST : RISE_WHIFF;
            sync(p);
        }
    }

    /** Tecla 2: barragem. Anda devagar e empurra a luta para a frente. Desperta, cada soco cospe um tiro de fogo. */
    private void gatling(ServerPlayer p, int age) {
        int a = awake ? 1 : 0;
        Vec3 d = flat(p), look = p.getLookAngle();
        for (int n = 0; n < GATLING_BLOWS; n++) {
            int at = GATLING_AT + n * GATLING_STEP;
            if (age == at - 1) fx(p, Effect.GATLING, 8, n, Vec3.ZERO, Vec3.ZERO);
            if (age != at) continue;
            sound(p, p.position(), CombatSounds.GLOVE_SWING, 1, .92f + .035f * n);
            if (awake) shoot(p, n, false);
            else for (var e : front(p, GATLING_REACH, 50)) {
                if (!strike(p, e, GATLING_POWER[0], "2")) continue;
                land(p, e, 0, d);
                hold(p, e, 1.9);
                if (n == 0) stun(p, e, GATLING_END - GATLING_AT + 2, true);
            }
        }
        if (age == GATLING_END - 7) sound(p, p.position(), CombatSounds.GLOVE_HEAVY, 1, .86f);
        if (age != GATLING_END) return;
        fx(p, Effect.STRAIGHT, 14, hot ? 1 : 0, p.getEyePosition().add(0, -.3, 0), look);
        sound(p, p.position(), CombatSounds.GLOVE_BOOM, 1.5f, 1);
        CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, p.getEyePosition().add(look.scale(2)), look);
        if (awake) { shoot(p, GATLING_BLOWS, true); return; }
        done.clear();
        for (var e : front(p, GATLING_REACH + .5, 50)) {
            if (!strike(p, e, GATLING_LAST[a], "2")) continue;
            land(p, e, 2, d);
            shove(e, d.scale(1.15).add(0, .34, 0));
            stun(p, e, 14, true);
        }
    }

    private void shoot(ServerPlayer p, int n, boolean end) {
        Vec3 look = p.getLookAngle(), side = look.cross(UP).normalize();
        Vec3 from = p.getEyePosition().add(0, -.35, 0).add(side.scale(end ? .1 : n % 2 == 1 ? .28 : -.28));
        // O tiro nasce no ombro e cruza a mira a uns sete blocos.
        Vec3 way = p.getEyePosition().add(look.scale(7)).subtract(from).normalize();
        bolts.add(new Bolt(from, way.scale(BOLT_SPEED), end));
        fx(p, Effect.BOLT, (int) Math.ceil(BOLT_FAR / BOLT_SPEED), end ? 9 : n, from, clip(p, from, from.add(way.scale(BOLT_FAR))).getLocation());
        sound(p, p.position(), CombatSounds.FIRE_BOLT, end ? 1.5f : 1, end ? .82f : .96f + .03f * n);
    }

    /** Tecla 3: segura a cabeca, puxa para baixo e sobe o joelho. Desperta: outro joelho, a mao aberta encosta no peito, e a Palma de Fogo. */
    private void knee(ServerPlayer p, int age) {
        still(p);
        int last = awake ? PALM_AT : KNEE_AT;
        Vec3 d = flat(p);
        if (age == 0) sound(p, p.position(), CombatSounds.GLOVE_SWING, 1, .8f);
        if (age == GRAB_AT) {
            mark = lock(p, GRAB_REACH);
            if (mark != null) {
                fx(p, Effect.GRAB, 8, 0, mark.getEyePosition(), d);
                sound(p, p.position(), CombatSounds.GRAB, 1, 1);
            } else if (!awake) limit = KNEE_AT + 12;
        }
        if (mark != null && !valid(p, mark)) mark = null;
        if (mark != null && age < last) {
            hold(p, mark, .62 + mark.getBbWidth() / 2);
            SantoryuSkills.stunWithMomentum(mark, 3);
        }
        if (age == KNEE_AT || awake && age == KNEE2_AT) {
            boolean second = age == KNEE2_AT;
            sound(p, p.position(), CombatSounds.GLOVE_HEAVY, 1, second ? 1.1f : 1);
            if (mark == null) return;
            done.clear();
            if (!strike(p, mark, awake ? KNEE_AWAKE : KNEE_POWER, "3")) { mark = null; return; }
            Vec3 face = mark.position().add(0, mark.getBbHeight() * .8, 0);
            fx(p, Effect.KNEE, 16, second ? 1 : 0, face, d);
            sound(p, face, CombatSounds.KNEE_CRACK, 1.5f, second ? 1.08f : 1);
            if (!second) CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, face, UP.add(d.scale(.6)).normalize());
            mark.addEffect(new MobEffectInstance(MobEffects.CONFUSION, DIZZY, 1, false, true, true));
            slow(mark, 60, 1);
            if (!awake) {
                shove(mark, d.scale(.13).add(0, .24, 0)); // perto: a barragem emenda
                stun(p, mark, KNEE_STUN, true);
                mark = null;
            } else if (!second) stun(p, mark, PALM_AT - KNEE_AT + 2, true);
        }
        if (!awake) return;
        if (age == PALM_AT - 4) {
            fx(p, Effect.WIND, 4, 3, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), CombatSounds.PALM_TOUCH, 1, 1);
        }
        if (age != PALM_AT) return;
        Vec3 from = p.getEyePosition().add(0, -.35, 0).add(d.scale(1.1)), to = clip(p, from, from.add(d.scale(PALM_FAR))).getLocation();
        fx(p, Effect.PALM, 30, hot ? 1 : 0, from, d);
        sound(p, from, CombatSounds.PALM_FIRE, 2, 1);
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, from, d);
        done.clear();
        for (var e : line(p, from.subtract(d.scale(.6)), to, 1.5)) {
            if (!strike(p, e, PALM_POWER, "3")) continue;
            land(p, e, 3, d);
            burn(p, e, 3);
            shove(e, d.scale(1.7).add(0, .36, 0));
            stun(p, e, 14, true);
        }
        mark = null;
    }

    /** Tecla 4: a investida em oito. Projetil passa por cima dele. Quem encosta leva o soco; o clique vira o gancho saltado. */
    private void dash(ServerPlayer p, int age) {
        int a = awake ? 1 : 0;
        if (age == 0) {
            aim = flat(p);
            fx(p, Effect.DASH, TICKS[DASH][a] + 4, 0, p.position(), aim);
            sound(p, p.position(), awake ? CombatSounds.DASH_FIRE : CombatSounds.DASH_LOW, 1, 1);
        }
        if (age < 1) return;
        p.fallDistance = 0;
        double near = Math.min(1, age / 2.0);
        propel(p, aim.scale(DASH_SPEED[a] * near).add(0, p.onGround() ? -.08 : Math.max(-.6, p.getDeltaMovement().y - .08), 0));
        if (awake && age % 2 == 1) {
            Vec3 floor = ground(p, p.position());
            if (floor.distanceTo(p.position()) < 2.5) {
                grounds.add(new Ground(floor, 1.1, TRAIL_POWER, "4", p.level().getGameTime(), TRAIL_TICKS, TRAIL_STEP));
                fx(p, Effect.TRAIL, TRAIL_TICKS, age, floor, aim);
            }
        }
        boolean met = age >= 3 && front(p, 1.5, 60).stream().anyMatch(e -> true);
        if (met || age >= TICKS[DASH][a] - 1) turn(p, SMASH, 19);
    }

    private void smash(ServerPlayer p, int age) {
        int a = awake ? 1 : 0;
        if (age == 0) {
            propel(p, aim.scale(.34).add(0, p.getDeltaMovement().y, 0));
            sound(p, p.position(), CombatSounds.GLOVE_HEAVY, 1, 1.05f);
        }
        if (age != SMASH_AT) return;
        p.setDeltaMovement(p.getDeltaMovement().multiply(.2, 1, .2));
        Vec3 from = p.getEyePosition().add(0, -.3, 0);
        fx(p, Effect.SMASH, 14, 0, from, aim);
        for (var e : front(p, 3, 62)) {
            if (!strike(p, e, SMASH_POWER[a], "4")) continue;
            land(p, e, 2, aim);
            if (awake) burn(p, e, 2);
            shove(e, aim.scale(1.0).add(0, .32, 0));
            stun(p, e, 15, true);
        }
        if (landed) {
            sound(p, from, CombatSounds.GLOVE_BOOM, 1.5f, 1.04f);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, from.add(aim.scale(1.6)), aim);
        }
    }

    /** O gancho saltado: os dois pes saem do chao e o alvo voa para o lado. */
    private void gazelle(ServerPlayer p, int age) {
        int a = awake ? 1 : 0;
        p.fallDistance = 0;
        if (age == 0) {
            aim = flat(p);
            p.setOnGround(false);
            propel(p, aim.scale(.62).add(0, .36, 0));
            sound(p, p.position(), CombatSounds.GLOVE_HEAVY, 1, 1.15f);
        }
        if (age != GAZELLE_AT) return;
        Vec3 from = p.getEyePosition().add(0, -.1, 0), side = aim.cross(UP).normalize();
        fx(p, Effect.GAZELLE, 14, 0, from, aim);
        for (var e : front(p, 3.1, 80)) {
            if (!strike(p, e, GAZELLE_POWER[a], "4")) continue;
            land(p, e, 2, side);
            if (awake) burn(p, e, 2);
            shove(e, side.scale(.75).add(aim.scale(.35)).add(0, .36, 0));
            stun(p, e, 18, true);
        }
        if (landed) {
            sound(p, from, CombatSounds.GLOVE_BOOM, 1.5f, 1.1f);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, from.add(aim.scale(1.5)), side);
        }
    }

    /** Tecla 5: Hadouken. O fogo junta entre as maos, no quadril, e sai com as duas palmas. */
    private void hadouken(ServerPlayer p, int age) {
        if (age < WAVE_AT + 4) still(p);
        if (age == 2) {
            fx(p, Effect.CUP, WAVE_AT - 2, hot ? 1 : 0, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), CombatSounds.HADOU_CHARGE, 1.5f, 1);
        }
        if (age != WAVE_AT) return;
        Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(0, -.35, 0).add(look.scale(1.5));
        if (clip(p, p.getEyePosition(), from).getType() != HitResult.Type.MISS) from = p.getEyePosition();
        int id = ++serial & 0x3fff;
        balls.add(new Ball(from, look.scale(WAVE_SPEED), id, heat(p), hot, awake));
        fx(p, Effect.WAVE, WAVE_LIFE, id, from, look.scale(WAVE_SPEED));
        sound(p, from, CombatSounds.HADOU, 3, hot ? .9f : 1);
        CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, from, look);
        propel(p, flat(p).scale(-.22).add(0, .02, 0));
    }

    /** Tecla 6: o soco bate no ar e o ar racha. Ele empurra, e a rachadura estoura. */
    private void quake(ServerPlayer p, int age) {
        still(p);
        if (age == 1) {
            fx(p, Effect.WIND, CRACK_AT - 1, 6, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), CombatSounds.HEAT_RISE, 1.5f, 1);
        }
        if (age == CRACK_AT) {
            aim = p.getLookAngle();
            spot = p.getEyePosition().add(0, -.3, 0).add(aim.scale(1.9));
            fx(p, Effect.CRACK, BREAK_AT - CRACK_AT, 0, spot, aim);
            sound(p, spot, CombatSounds.AIR_CRACK, 2, 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, spot, aim);
        }
        if (age != BREAK_AT) return;
        Vec3 from = p.getEyePosition().add(0, -.3, 0), to = clip(p, from, from.add(aim.scale(QUAKE_FAR))).getLocation(), d = flat(p);
        fx(p, Effect.BREAK, 34, hot ? 1 : 0, spot, to);
        sound(p, spot, CombatSounds.AIR_BREAK, 3, 1);
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, spot, aim);
        done.clear();
        var close = new HashSet<LivingEntity>(near(p, p.position().add(0, 1, 0).add(d.scale(1.4)), QUAKE_NEAR));
        var all = new HashSet<LivingEntity>(close);
        all.addAll(line(p, from, to, QUAKE_WIDE));
        for (var e : all) {
            if (!strike(p, e, QUAKE_POWER, "6")) continue;
            land(p, e, 3, aim);
            burn(p, e, 3);
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < .01 ? d : away.normalize();
            // Quem estava colado vai muito mais longe.
            shove(e, close.contains(e) ? away.scale(2.5).add(0, .52, 0) : d.scale(1.1).add(0, .32, 0));
            stun(p, e, 20, true);
        }
        long now = p.level().getGameTime();
        for (int i = 0; i < QUAKE_BALLS; i++) {
            double turn = (i - (QUAKE_BALLS - 1) / 2.0) * 13 + (p.getRandom().nextDouble() - .5) * 8;
            Vec3 go = Vec3.directionFromRotation(Math.clamp(p.getXRot(), -25, 25) - 14 - p.getRandom().nextFloat() * 16, (float) (p.getYRot() + turn)).scale(.52 + .26 * p.getRandom().nextDouble());
            int id = ++serial & 0x3fff;
            cinders.add(new Cinder(spot, go, id));
            fx(p, Effect.BALL, 46, id, spot, go);
        }
        Vec3 floor = ground(p, p.position().add(d.scale(2.6)));
        if (Math.abs(floor.y - p.getY()) < 4) {
            grounds.add(new Ground(floor, HEAT_RADIUS, HEAT_POWER, "6", now, HEAT_TICKS, 20));
            fx(p, Effect.HEAT, HEAT_TICKS, 0, floor, new Vec3(HEAT_RADIUS, 0, 0));
        }
    }

    /** Tecla 7: a Fenix. Nasce do chao atras dele, sai com o soco, agarra, sobe, e despenca quando ele puxa o punho. */
    private void phoenix(ServerPlayer p, int age) {
        still(p);
        long now = p.level().getGameTime();
        if (age == 7) {
            fx(p, Effect.KNEEL, WINGS_AT - 7, 0, p.position(), flat(p));
            sound(p, p.position(), CombatSounds.PHOENIX_KINDLE, 2, 1);
        }
        if (age == WINGS_AT) {
            fx(p, Effect.WINGS, BIRD_AT - WINGS_AT, 0, p.position(), flat(p));
            sound(p, p.position(), CombatSounds.PHOENIX_CRY, 3, 1);
        }
        if (age == BIRD_AT) {
            Vec3 look = Vec3.directionFromRotation(Math.clamp(p.getXRot(), -28, 14), p.getYRot());
            Vec3 from = p.getEyePosition().add(0, -.3, 0).add(look.scale(1.2)), to = clip(p, p.getEyePosition(), from.add(look.scale(BIRD_FAR))).getLocation().subtract(look.scale(.8));
            // Um alvo grande demais para levar para na frente dele.
            boolean stuck = false;
            for (var e : line(p, from, to, BIRD_WIDE * .7)) {
                if (!heavy(e) || e.distanceToSqr(from) > from.distanceToSqr(to)) continue;
                to = from.add(look.scale(Math.max(.5, e.getBoundingBox().getCenter().subtract(from).dot(look) - e.getBbWidth() * .4)));
                stuck = true;
            }
            bird = new Bird(from, to, Math.max(1, (int) Math.ceil(from.distanceTo(to) / BIRD_SPEED)), now, stuck);
            fx(p, Effect.BIRD, CRASH_AT - BIRD_AT, bird.out, from, to);
            sound(p, from, CombatSounds.PHOENIX_FLY, 4, 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, from, look);
            rebirth = now + REBIRTH_TICKS;
            sync(p);
        }
    }

    /** O voo continua sozinho, mesmo se ele for interrompido. */
    private void soar(ServerPlayer p, long now) {
        int t = (int) (now - bird.start);
        Vec3 at = Boxe.bird(bird.from, bird.to, t, bird.out), before = Boxe.bird(bird.from, bird.to, t - 1, bird.out);
        bird.held.removeIf(e -> !valid(p, e));
        if (t <= bird.out) for (var e : line(p, before, at.add(at.subtract(before).scale(.3)), BIRD_WIDE)) {
            if (!bird.hit.add(e.getUUID()) || !strike(p, e, BIRD_POWER, "7")) continue;
            land(p, e, 2, at.subtract(before).normalize());
            burn(p, e, 5);
            fx(p, Effect.SEIZE, 12, 0, e.getBoundingBox().getCenter(), at.subtract(before).normalize());
            sound(p, e.position(), CombatSounds.HIT_FIRE, 1.5f, .9f);
            if (!heavy(e)) bird.held.add(e);
        }
        int crash = CRASH_AT - BIRD_AT;
        if (t < crash) for (var e : bird.held) {
            Vec3 next = Boxe.bird(bird.from, bird.to, t + 1, bird.out).add(0, -1.1 - e.getBbHeight() / 2, 0);
            Vec3 go = next.subtract(e.position());
            carry(e, go.length() > 2.6 ? go.normalize().scale(2.6) : go);
            e.fallDistance = 0;
            SantoryuSkills.stunWithMomentum(e, 4);
        }
        if (t < crash) return;
        Vec3 floor = ground(p, bird.to.add(0, .4, 0));
        if (bird.to.y - floor.y > 7) floor = bird.to.add(0, -1, 0);
        fx(p, Effect.CRASH, 46, 0, floor, new Vec3(CRASH_RADIUS, 0, 0));
        sound(p, floor, CombatSounds.PHOENIX_CRASH, 5, 1);
        CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, floor.add(0, 1, 0), UP);
        var who = new HashSet<LivingEntity>(near(p, floor.add(0, 1, 0), CRASH_RADIUS));
        for (var e : bird.held) if (e.position().distanceTo(floor) < CRASH_RADIUS + 6) who.add(e);
        bird = null;
        for (var e : who) {
            if (!strike(p, e, CRASH_POWER, "7")) continue;
            land(p, e, 3, UP);
            burn(p, e, 5);
            Vec3 away = e.position().subtract(floor).multiply(1, 0, 1);
            shove(e, (away.lengthSqr() < .01 ? flat(p) : away.normalize()).scale(.85).add(0, .62, 0));
            stun(p, e, 24, true);
        }
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            // O som da carga e o do estouro saem de StyleVoices.
            if (age == 6) k.fx(p, Effect.GATHER, IMPACT - 6, 1, p.position(), new Vec3(6, 0, 0));
            if (age == 24 || age == 34) {
                k.fx(p, Effect.KINDLE, 18, age == 24 ? 0 : 1, p.position(), Vec3.ZERO);
                sound(p, p.position(), age == 24 ? CombatSounds.GLOVE_TAP : CombatSounds.KINDLE, 2, 1);
            }
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 46, 0, p.position(), new Vec3(18, 0, 0));
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            return;
        }
        if (phase.equals("SHEATHING")) return;
        // As luvas: cada batida de uma na outra solta uma lingua de fogo.
        int[] taps = phase.equals(StyleService.SIMPLE_DRAWING) ? new int[]{5, 9} : phase.equals("UPGRADING") ? new int[]{5} : new int[]{23};
        for (int tap : taps) if (age == tap) {
            k.fx(p, Effect.GLOVES, 16, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), CombatSounds.GLOVE_TAP, 1, 1);
        }
        int[] air = phase.equals(StyleService.SIMPLE_DRAWING) ? new int[0] : phase.equals("UPGRADING") ? new int[]{11, 15} : new int[]{30, 33, 40};
        for (int i = 0; i < air.length; i++) if (age == air[i]) {
            k.fx(p, Effect.SWING, 9, i + 1, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), i == 2 ? CombatSounds.GLOVE_HEAVY : CombatSounds.GLOVE_SWING, 1, 1 + i * .04f);
        }
    }

    /** Durante a base do Shoryuken, na explosao do renascer, e contra projeteis na investida. */
    @SubscribeEvent
    public static void incoming(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var k = ACTIVE.get(p);
        if (k == null) return;
        if (p.level().getGameTime() <= k.safeUntil || k.action == DASH && event.getSource().is(DamageTypeTags.IS_PROJECTILE)) event.setCanceled(true);
    }

    /** Num PC fraco a subida e a queda chegam juntas ao servidor, antes de a skill zerar a altura. Quem cai da propria skill nao se machuca. */
    @SubscribeEvent
    public static void fell(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var k = ACTIVE.get(p);
        if (k != null && (p.level().getGameTime() <= k.soft || k.action == PHOENIX)) event.setCanceled(true);
    }

    /** A Fenix nao deixa ele cair: uma vez, enquanto a chama dela esta acesa. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.isCanceled() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var k = ACTIVE.get(p);
        long now = p.level().getGameTime();
        if (k == null || k.rebirth <= now) return;
        event.setCanceled(true);
        k.rebirth = 0;
        k.safeUntil = now + 40;
        p.setHealth((float) (p.getMaxHealth() * REBIRTH_LIFE));
        p.clearFire();
        p.removeEffect(MobEffects.POISON);
        p.removeEffect(MobEffects.WITHER);
        p.fallDistance = 0;
        k.fx(p, Effect.REBIRTH, 44, 0, p.position(), new Vec3(REBIRTH_RADIUS, 0, 0));
        sound(p, p.position(), CombatSounds.REBIRTH, 4, 1);
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), UP);
        for (var e : near(p, p.position().add(0, 1, 0), REBIRTH_RADIUS)) {
            if (!k.hit(p, e, REBIRTH_POWER * k.heat(p), "rebirth")) continue;
            k.burn(p, e, 4);
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(1.5).add(0, .45, 0));
        }
        sync(p);
    }

    // ================================================================ O MOTOR. So mexa se a skill pedir uma regra nova.

    private static BoxeSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new BoxeSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    private void clear(ServerPlayer p) {
        action = queued = combo = embers = 0;
        emberEnd = rebirth = safeUntil = 0;
        hot = lit = false;
        mark = null;
        bird = null;
        balls.clear();
        bolts.clear();
        cinders.clear();
        grounds.clear();
        lifted.clear();
        chains.clear();
        firm(p, false);
    }

    /** Pe Firme: no meio de uma skill quase nada o tira do lugar. Na barragem ele anda devagar. */
    private void firm(ServerPlayer p, boolean on) {
        var hold = p.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        var walk = p.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean slow = on && action == GATLING;
        if (hold != null && hold.hasModifier(FIRM_ID) != on) {
            if (on) hold.addTransientModifier(new AttributeModifier(FIRM_ID, FIRM, AttributeModifier.Operation.ADD_VALUE));
            else hold.removeModifier(FIRM_ID);
        }
        if (walk != null && walk.hasModifier(FIRM_ID) != slow) {
            if (slow) walk.addTransientModifier(new AttributeModifier(FIRM_ID, SLOW_WALK, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            else walk.removeModifier(FIRM_ID);
        }
    }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.clear(p);
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, ready, embers, emberEnd, hot, rebirth);
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher, of(p).snapshot(p)); }

    /** Manda um desenho para todos que veem o jogador. Vec3.ZERO em from quer dizer "siga o jogador". */
    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(kind, p.getId(), p.level().getGameTime(), ticks, awake, n, from, to));
    }

    private static void sound(ServerPlayer p, Vec3 at, java.util.function.Supplier<SoundEvent> sound, float volume, float pitch) {
        CombatSounds.play(p, at, sound, volume, pitch);
    }

    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && (k.action > 0 && k.action < BASIC || k.action == SMASH || k.action == GAZELLE);
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.action == 0 || k.action == DASH || k.action == BASIC || k.open(p));
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) {
        return (landed || fliesAlone(action)) && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        k.clear(p);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        action = combo = 0;
        hot = false;
        mark = null;
        lifted.clear();
        firm(p, false);
        sync(p);
    }

    /** Uma acao vira outra sem gastar nada: a investida vira o soco ou o gancho. */
    private void turn(ServerPlayer p, int next, int ticks) {
        action = next;
        start = p.level().getGameTime();
        last = -1;
        limit = ticks;
        done.clear();
        sync(p);
        advance(p, start);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.BOXE || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.BOXE) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (k.action != 0 && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (now < ready(p, key)) return;
        if (!Mastery.mayUse(p, StyleId.BOXE, key)) return;
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        Mastery.used(p, StyleId.BOXE, key);
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = TICKS[key][k.awake ? 1 : 0];
        if (p.isFallFlying()) p.stopFallFlying();
        // Cinco brasas: esta skill sai em chamas. A investida e a Fenix nao gastam.
        if (k.embers >= EMBERS && key != DASH && key != PHOENIX) {
            k.hot = true;
            k.embers = 0;
        }
        k.firm(p, true);
        sync(p);
        k.advance(p, now);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        action = key;
        start = now;
        last = -1;
        combo = repaid = queued = 0;
        landed = hot = lit = false;
        awake = s.mode() == StyleMode.AWAKENED;
        mark = null;
        lifted.clear();
        done.clear();
    }

    /** Clique: golpe do combo, ou o gancho saltado quando esta no meio da investida. */
    static void basic(ServerPlayer p, StyleState s) {
        var k = of(p);
        if (!canBasic(p)) return;
        long now = p.level().getGameTime();
        if (k.action == DASH) {
            if (now - k.start >= 3) k.turn(p, GAZELLE, 21);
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
        if (k.embers > 0 && now >= k.emberEnd) {
            k.embers = 0;
            sync(p);
        }
        k.fly(p, now);
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    private void advance(ServerPlayer p, long now) {
        if (action == 0 || last == now) return;
        last = now;
        int age = (int) (now - start);
        if (age >= limit) { end(p); return; }
        switch (action) {
            case BASIC -> blow(p, age, 1);
            case RISE -> rise(p, age);
            case GATLING -> gatling(p, age);
            case KNEE -> knee(p, age);
            case DASH -> dash(p, age);
            case SMASH -> smash(p, age);
            case GAZELLE -> gazelle(p, age);
            case RISE_LAND -> still(p);
            case HADOUKEN -> hadouken(p, age);
            case QUAKE -> quake(p, age);
            case PHOENIX -> phoenix(p, age);
            default -> {}
        }
    }

    /** Tudo que ja saiu da mao dele e anda sozinho. */
    private void fly(ServerPlayer p, long now) {
        if (bird != null) soar(p, now);
        bolts.removeIf(b -> {
            Vec3 next = b.at.add(b.step);
            if (!p.level().hasChunkAt(BlockPos.containing(next))) return true;
            var wall = clip(p, b.at, next);
            Vec3 stop = wall.getLocation(), d = b.step.normalize();
            var who = line(p, b.at, stop, b.last ? 1.0 : .55);
            who.removeIf(e -> b.hit.contains(e.getUUID()));
            who.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p)));
            for (var e : who) {
                b.hit.add(e.getUUID());
                if (strike(p, e, b.last ? GATLING_LAST[1] : GATLING_POWER[1], "2")) {
                    land(p, e, b.last ? 3 : 0, d);
                    if (b.last) {
                        burn(p, e, 3);
                        shove(e, d.multiply(1, 0, 1).normalize().scale(1.2).add(0, .34, 0));
                        stun(p, e, 14, true);
                    } else {
                        carry(e, d.multiply(1, 0, 1).scale(.05).add(0, .04, 0));
                        var c = chains.get(e);
                        if (c == null || c.stuns == 0) stun(p, e, 20, true);
                    }
                }
                if (!b.last) {
                    fx(p, Effect.CONTACT, 10, 4, e.getBoundingBox().getCenter(), d);
                    return true;
                }
            }
            b.at = stop;
            return --b.life <= 0 || wall.getType() != HitResult.Type.MISS;
        });
        balls.removeIf(b -> {
            Vec3 next = b.at.add(b.step);
            if (!p.level().hasChunkAt(BlockPos.containing(next))) return true;
            var wall = clip(p, b.at, next);
            Vec3 stop = wall.getLocation();
            boolean over = --b.life <= 0 || wall.getType() != HitResult.Type.MISS;
            for (var e : line(p, b.at, stop, WAVE_WIDE)) {
                int[] n = b.taken.computeIfAbsent(e, x -> new int[]{0, 0});
                if (heavy(e)) { over = true; stop = b.at; break; }
                if (n[0] < WAVE_HITS && n[1] <= 0 && shot(p, e, WAVE_PULSE, b)) {
                    n[0]++;
                    n[1] = WAVE_STEP;
                    land(p, e, 0, b.step.normalize());
                    if (n[0] == 1) stun(p, e, WAVE_LIFE, true);
                }
            }
            b.at = stop;
            for (var c : b.taken.entrySet()) {
                c.getValue()[1]--;
                var e = c.getKey();
                // A bola leva junto quem pegou, um pouco a frente do centro.
                if (c.getValue()[0] > 0 && valid(p, e) && e.position().distanceTo(b.at) < 5)
                    carry(e, b.at.add(b.step.scale(1.2)).subtract(e.position().add(0, e.getBbHeight() / 2, 0)).scale(.85));
            }
            if (!over) return false;
            fx(p, Effect.BOOM, 32, b.id, b.at, new Vec3(WAVE_RADIUS, 0, b.hot ? 1 : 0));
            sound(p, b.at, CombatSounds.HADOU_BOOM, 3, b.hot ? .9f : 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, b.at, b.step.normalize());
            for (var e : near(p, b.at.subtract(b.step.normalize().scale(.2)), WAVE_RADIUS)) {
                int[] n = b.taken.getOrDefault(e, new int[2]);
                // O que faltou morder no caminho vem no estouro, para quem foi pego de perto da parede.
                double rest = b.taken.containsKey(e) ? WAVE_PULSE * (WAVE_HITS - n[0]) : 0;
                if (!shot(p, e, WAVE_BOOM + rest, b)) continue;
                land(p, e, 3, b.step.normalize());
                if (b.hot || b.awake) burn(p, e, 4);
                Vec3 away = e.position().subtract(b.at).multiply(1, 0, 1).normalize().add(b.step.normalize()).multiply(1, 0, 1);
                shove(e, away.normalize().scale(.95).add(0, .48, 0));
                stun(p, e, 20, true);
            }
            return true;
        });
        cinders.removeIf(c -> {
            if (!p.level().hasChunkAt(BlockPos.containing(c.at))) return true;
            var next = Boxe.bounce(p.level(), p, c.at, c.go);
            c.at = next[0];
            c.go = next[1];
            boolean met = c.life < 43 && !near(p, c.at, .8).isEmpty();
            if (--c.life > 0 && !met) return false;
            fx(p, Effect.POP, 14, c.id, c.at, Vec3.ZERO);
            sound(p, c.at, CombatSounds.CINDER_POP, 1, .9f + .2f * p.getRandom().nextFloat());
            for (var e : near(p, c.at, BALL_RADIUS)) if (strike(p, e, BALL_POWER, "6")) burn(p, e, 2);
            return true;
        });
        // Rastros encostados nao somam: cada alvo queima uma vez por vez.
        var burnt = new HashSet<UUID>();
        grounds.removeIf(g -> {
            if (now < g.next) return now >= g.end;
            g.next = now + g.step;
            for (var e : PaperProps.around(p, g.at, g.radius)) {
                if (Math.abs(e.getY() - g.at.y) > 1.6 || !burnt.add(e.getUUID() )) continue;
                if (hit(p, e, g.power * heat(p), g.id) && g.id.equals("6")) slow(e, 30, 1);
            }
            return now >= g.end;
        });
    }

    private boolean shot(ServerPlayer p, LivingEntity e, double times, Ball b) { return hit(p, e, times * b.power * (b.hot ? HOT : 1), "5"); }

    // ================================================================ FERRAMENTAS para escrever skills

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    /** Primeiro bloco solido entre dois pontos. */
    private static BlockHitResult clip(ServerPlayer p, Vec3 a, Vec3 b) {
        return p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    private static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }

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

    /** Quem esta na frente do punho: ate reach blocos, dentro de tantos graus para cada lado. */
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

    /** Chefes e quem nao sai do lugar. */
    private static boolean heavy(LivingEntity e) { return e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1 || e.getBbWidth() > 2.6; }

    /** Troca a velocidade do alvo, para ele ir junto. */
    private static void carry(LivingEntity e, Vec3 velocity) {
        if (heavy(e)) return;
        e.setDeltaMovement(Vec3.ZERO);
        shove(e, velocity);
    }

    /** Segura quem vai levar mais golpes: tira o empurrao do dano e puxa de leve para tantos blocos na frente. */
    private static void hold(ServerPlayer p, LivingEntity e, double far) {
        Vec3 way = p.position().add(flat(p).scale(far)).subtract(e.position()).multiply(1, 0, 1);
        carry(e, way.scale(Math.min(.3, .6 / Math.max(.1, way.length()))).add(0, e.onGround() ? .03 : -.12, 0));
    }

    /** O brilho do golpe no lugar certo do corpo. how: 0 leve, 1 medio, 2 pesado, 3 de fogo. */
    private void land(ServerPlayer p, LivingEntity e, int how, Vec3 way) {
        Vec3 eye = p.getEyePosition(), c = e.getBoundingBox().getCenter();
        Vec3 at = e.getBoundingBox().inflate(.05).clip(eye, c).orElse(c);
        fx(p, Effect.CONTACT, 12 + how * 2, how + (awake || hot ? 8 : 0), at, way);
    }

    private void burn(ServerPlayer p, LivingEntity e, int seconds) { if (!p.isInWater() && !e.isInWaterOrRain()) e.igniteForSeconds(seconds); }

    private static void slow(LivingEntity e, int ticks, int level) { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false, true)); }

    /** Atordoa. So os dois primeiros de um combo seguram. moving = o corpo continua voando com o empurrao. */
    private void stun(ServerPlayer p, LivingEntity e, int ticks, boolean moving) {
        var chain = chains.get(e);
        if (chain != null && ++chain.stuns > CHAIN_STUNS) return;
        if (moving) SantoryuSkills.stunWithMomentum(e, ticks);
        else SantoryuSkills.stun(e, ticks);
    }

    /** Dano da luva agora. Desperto dentro da agua o fogo perde forca. */
    private double heat(ServerPlayer p) { return power(p) * (awake && p.isInWater() ? WET : 1); }

    /** Um soco. times = vezes o dano da luva. Em chamas vale mais e deixa o alvo queimando. */
    private boolean strike(ServerPlayer p, LivingEntity e, double times, String id) {
        if (!hit(p, e, times * heat(p) * (hot && !id.equals("4") && !id.equals("7") ? HOT : 1), id)) return false;
        done.add(e.getUUID());
        if (hot) burn(p, e, BURN_SECONDS);
        // Cada acao acende uma brasa, e so uma, por mais golpes que tenha.
        if (!lit && !hot) {
            lit = true;
            emberEnd = p.level().getGameTime() + EMBER_TICKS;
            if (embers < EMBERS && ++embers == EMBERS) {
                fx(p, Effect.FULL, 24, 0, Vec3.ZERO, Vec3.ZERO);
                sound(p, p.position(), CombatSounds.EMBER_FULL, 1, 1);
            }
            sync(p);
        }
        return true;
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.boxe_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic"), extra = id.equals("rebirth");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill && !extra) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "boxe_" + id);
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
            if (skill && !extra) chain.moves.add(id);
            chain.until = p.level().getGameTime() + CHAIN_TICKS;
        }
        return true;
    }

    /** Para os testes: acende brasas. */
    static void debugEmbers(ServerPlayer p, int n) {
        var k = of(p);
        k.embers = n;
        k.emberEnd = p.level().getGameTime() + EMBER_TICKS;
        sync(p);
    }

    /** O que os testes olham. */
    static Status peek(ServerPlayer p) { return of(p).snapshot(p); }
}
