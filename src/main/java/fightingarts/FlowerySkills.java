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
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end. O que fica em pe no mundo e as
 * petalas moram em PaperProps, que serve tambem para as criaturas.
 */
public final class FlowerySkills {
    private static final Map<ServerPlayer, FlowerySkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_flowery_";

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int repaid, queued;
    private long queuedUntil;
    private Vec3 aim = Vec3.ZERO, takeoff = Vec3.ZERO;
    /** Quem este golpe ja acertou. Limpe com done.clear() quando a skill tem mais de um golpe. */
    private final Set<UUID> done = new HashSet<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();

    /** Alvo que a skill escolheu no comeco, e o lugar dele quando some. */
    private LivingEntity mark;
    private Vec3 spot = Vec3.ZERO;
    private int seed;
    /** Ate quando ele esta sumido, e ate quando nada o machuca. */
    private long gone, safeUntil;
    /** A placa de vida infinita: ate quando vale, golpes guardados, dano evitado e dano de verdade dado nesse tempo. */
    private long sign, signHit;
    private int signHits;
    private double avoided, honest;
    private PaperEntity sun;

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    private FlowerySkills() {}

    // ================================================================ AS SKILLS

    /** Clique: martelo de mentira, espadona de mentira, soco de verdade. */
    private void blow(ServerPlayer p, int age) {
        if (age == 0) {
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, combo == 3 ? .8f : combo == 1 ? 1.0f : 1.3f);
            if (combo < 3) sound(p, p.position(), SoundEvents.BOOK_PAGE_TURN, .9f, 1.4f);
        }
        if (age == BLOW_AT[combo] - 1) fx(p, Effect.SWING, 10, combo, Vec3.ZERO, Vec3.ZERO);
        if (age < BLOW_AT[combo] || age > BLOW_AT[combo] + 2) return;
        var area = combo == 1 ? BasicArea.Blow.FLOWERY_1 : combo == 2 ? BasicArea.Blow.FLOWERY_2 : BasicArea.Blow.FLOWERY_3;
        for (var e : BasicArea.reached(p, area, (age - BLOW_AT[combo] + 1) / 3.0, done)) {
            done.add(e.getUUID());
            if (combo < 3) {
                if (PaperProps.lie(p, e, BLOW_POWER[combo], "basic", 1)) board(p, e.position(), .7f, combo == 1 ? .7f : 1.1f);
            } else cash(p, e, BLOW_POWER[3], "basic", 3);
        }
    }

    /** Golpe de verdade do proprio corpo. Com flor cheia a tela congela em preto e branco. */
    private boolean cash(ServerPlayer p, LivingEntity e, double times, String id, int frame) {
        int count = PaperProps.petals(p, e);
        if (!PaperProps.truth(p, e, times, id)) return false;
        if (count >= frame) CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, e.getBoundingBox().getCenter(), p.getLookAngle());
        return true;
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
            double score = near - far * .012 - (e instanceof PaperEntity ? .2 : 0);
            if (best == null || score > most) { best = e; most = score; }
        }
        return best;
    }

    private Vec3 chest() { return mark != null && mark.isAlive() && !mark.isRemoved() ? spot = mark.getBoundingBox().getCenter() : spot; }

    /**
     * Tecla 1, e o fim do Elenco: uma voadora de corpo inteiro. Passa pela propria parede e derruba ela. Desperta: tres clones chegam
     * antes, cada um de um lado, e deixam uma petala cada.
     */
    private void kick(ServerPlayer p, int age, String id, double times, int from) {
        if (age == 0) {
            mark = lock(p, 12);
            spot = mark == null ? p.getEyePosition().add(p.getLookAngle().scale(8)) : mark.getBoundingBox().getCenter();
            sound(p, p.position(), SoundEvents.BOOK_PAGE_TURN, 1, .8f);
        }
        if (awake && id.equals("1")) for (int n = 0; n < CLONE_AT.length; n++) {
            if (age == CLONE_AT[n] - CLONE_RUN) {
                Vec3 to = chest(), flat = to.subtract(p.getEyePosition()).multiply(1, 0, 1).normalize();
                double turn = Math.toRadians(n == 0 ? 75 : n == 1 ? -75 : 180);
                Vec3 side = new Vec3(flat.x * Math.cos(turn) - flat.z * Math.sin(turn), 0, flat.x * Math.sin(turn) + flat.z * Math.cos(turn));
                fx(p, Effect.CLONE, CLONE_RUN + 9, n, to.add(side.scale(6)).add(0, n == 2 ? 2.2 : .5, 0), to);
                sound(p, to, SoundEvents.BREEZE_SHOOT, .6f, 1.3f + .15f * n);
            }
            if (age == CLONE_AT[n]) for (var e : near(p, chest(), 1.6)) if (PaperProps.lie(p, e, CLONE_POWER, id, 1)) {
                gather(e, e.position());
                if (n == 0) stun(p, e, 16, true);
            }
        }
        if (age < from) { p.setDeltaMovement(p.getDeltaMovement().multiply(.5, 1, .5)); return; }
        if (age == from) {
            Vec3 way = chest().subtract(p.position().add(0, 1, 0));
            aim = way.lengthSqr() < .2 ? p.getLookAngle() : way.normalize();
            aim = new Vec3(aim.x, Math.clamp(aim.y, -.55, .45), aim.z).normalize();
            takeoff = p.position();
            fx(p, Effect.KICK, KICK_RUN + 12, 0, p.position(), aim);
            sound(p, p.position(), SoundEvents.BREEZE_JUMP, 1, .8f);
            sound(p, p.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, .7f);
        }
        if (age >= from + KICK_RUN) { land(p, false); return; }
        p.fallDistance = 0;
        var path = flight(p, age - from);
        for (var at : path) if (PaperProps.pierce(p, at, aim)) break;
        propel(p, aim.scale(KICK_SPEED).add(0, age == from ? .10 : .03, 0));
        List<LivingEntity> hit = new java.util.ArrayList<>();
        for (var at : path) if (hit.isEmpty()) hit.addAll(near(p, at.add(0, 1, 0).add(aim.scale(1.3)), 1.75));
        if (hit.isEmpty()) return;
        // O fim do Elenco cobra de todo mundo que o elenco juntou, e nao so de quem o pe encostou primeiro.
        if (id.equals("5")) for (var e : near(p, hit.getFirst().getBoundingBox().getCenter(), CAST_RADIUS)) if (!hit.contains(e)) hit.add(e);
        for (var e : hit) {
            if (!cash(p, e, times, id, 1)) continue;
            shove(e, aim.multiply(1, 0, 1).normalize().scale(id.equals("5") ? 1.25 : .95).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        fx(p, Effect.KICK, 24, 1, hit.getFirst().getBoundingBox().getCenter(), aim);
        sound(p, p.position(), SoundEvents.MACE_SMASH_AIR, 1, 1.1f);
        land(p, true);
    }

    /**
     * Por onde o pe passa neste tick. Quem anda e o jogo do jogador, e num PC fraco o corpo chega atrasado ao servidor. O caminho
     * vai do corpo ate onde o voo ja devia estar, sem passar por bloco.
     */
    private List<Vec3> flight(ServerPlayer p, int flown) {
        Vec3 body = p.position(), due = takeoff.add(aim.scale(KICK_SPEED * flown)), late = due.subtract(body), up = new Vec3(0, 1, 0);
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

    /** Ele quica para tras no alvo, da um mortal e cai em pe. */
    private void land(ServerPlayer p, boolean met) {
        propel(p, met ? aim.multiply(-.30, 0, -.30).add(0, .46, 0) : aim.multiply(.35, 0, .35).add(0, .12, 0));
        action = KICK_END;
        combo = met ? 1 : 0;
        start = p.level().getGameTime();
        limit = met ? 14 : 12;
        landed = met;
        sync(p);
    }

    /** Tecla 2: ele some e deixa um boneco de papelao no lugar. Quem bater no boneco leva o estouro. Desperto: dois, que andam e batem. */
    private void twin(ServerPlayer p, int age) {
        if (age != 0) return;
        long now = p.level().getGameTime();
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot()), side = new Vec3(-flat.z, 0, flat.x);
        for (var old : PaperProps.doubles(p)) old.until = now;
        gone = now + VANISH;
        safeUntil = now + 7;
        fx(p, Effect.VANISH, 18, 0, p.position(), new Vec3(p.getYRot(), 0, 0));
        sound(p, p.position(), SoundEvents.BOOK_PAGE_TURN, 1.2f, .7f);
        sound(p, p.position(), SoundEvents.ENDER_EYE_DEATH, .8f, 1.5f);
        if (!awake) PaperProps.spawnDouble(p, p.position(), p.getYRot(), false);
        else for (int s = -1; s <= 1; s += 2) {
            Vec3 at = PaperProps.floor(p, p.position().add(side.scale(s * 1.3)));
            PaperProps.spawnDouble(p, at == null ? p.position() : at, p.getYRot(), true);
        }
        propel(p, flat.scale(-.85).add(0, .16, 0));
    }

    /** Desperto, 2 outra vez: troca de lugar com o boneco mais perto da mira. */
    private boolean swap(ServerPlayer p) {
        PaperEntity best = null;
        double most = -2;
        for (var body : PaperProps.doubles(p)) {
            if (!body.awake() || p.level().getGameTime() - body.birth() < 10) continue;
            double near = body.getEyePosition().subtract(p.getEyePosition()).normalize().dot(p.getLookAngle());
            if (near > most) { most = near; best = body; }
        }
        if (best == null) return false;
        Vec3 mine = p.position(), its = best.position();
        if (!p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(its).deflate(.05))) return false;
        fx(p, Effect.SWAP, 16, 0, mine, its);
        p.connection.teleport(its.x, its.y, its.z, p.getYRot(), p.getXRot());
        best.moveTo(mine.x, mine.y, mine.z, p.getYRot(), 0);
        p.fallDistance = 0;
        safeUntil = p.level().getGameTime() + 3;
        sound(p, its, SoundEvents.PLAYER_TELEPORT, .7f, 1.5f);
        sound(p, its, SoundEvents.BOOK_PAGE_TURN, 1, 1.2f);
        return true;
    }

    /** Tecla 3: uma parede de papelao. Segura os inimigos e deixa o dono passar. 3 de novo derruba, a voadora tambem. */
    private void wall(ServerPlayer p, int age) {
        if (age != WALL_AT) return;
        PaperProps.build(p, Vec3.directionFromRotation(0, p.getYRot()), awake);
        sync(p);
    }

    /** Tecla 5: sete figuras, cada uma com o golpe de um estilo do mod, atravessam o alvo. Ele fecha com a voadora. */
    private void cast(ServerPlayer p, int age) {
        still(p);
        if (age == 0) {
            mark = lock(p, CAST_REACH);
            Vec3 ahead = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(6)).add(0, 1, 0);
            spot = mark == null ? ahead : mark.getBoundingBox().getCenter();
            seed = p.getRandom().nextInt(1 << 24);
            sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, 1.2f);
        }
        for (int n = 0; n < StyleCameo.TROUPE; n++) {
            if (age == CAST_FROM + n * CAST_STEP) {
                fx(p, Effect.CAMEO, CAST_RUN + 14, seed * 8 + n, chest(), new Vec3(p.getYRot(), 0, 0));
                sound(p, chest(), SoundEvents.BOOK_PAGE_TURN, 1.1f, .9f + n * .08f);
            }
            if (age != CAST_FROM + n * CAST_STEP + CAST_RUN) continue;
            Vec3 at = chest();
            boolean any = false;
            for (var e : near(p, at, CAST_RADIUS)) {
                if (!PaperProps.lie(p, e, CAST_POWER / StyleCameo.TROUPE, "5", 1)) continue;
                any = true;
                gather(e, at.add(0, -e.getBbHeight() / 2, 0));
                if (n % 2 == 0) stun(p, e, 14, true);
            }
            sound(p, at, any ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP, .9f, .9f + n * .09f);
        }
        if (age != CAST_END) return;
        action = CAST_KICK;
        start = p.level().getGameTime();
        last = start;
        limit = 24;
        sync(p);
        kick(p, 0, "5", CAST_FINAL, KICK_FROM[2]);
    }

    /** Tecla 6: uma placa de vida infinita. Ela guarda os golpes por seis segundos e no fim cobra metade, menos o que ele acertou de verdade. */
    private void raise(ServerPlayer p, int age) {
        if (age != SIGN_AT) return;
        sign = p.level().getGameTime() + SIGN_TICKS;
        signHits = 0;
        avoided = honest = 0;
        fx(p, Effect.SIGN, 24, 0, p.position(), Vec3.ZERO);
        sound(p, p.position(), SoundEvents.TOTEM_USE, .6f, 1.5f);
        sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, .8f);
        sync(p);
    }

    private double debt() { return Math.max(0, avoided * .5 - honest); }

    /** A conta chega. Ela nunca mata. */
    private void settle(ServerPlayer p, int how) {
        if (sign == 0) return;
        double debt = debt();
        sign = 0;
        fx(p, Effect.SIGN, 26, how, p.position(), new Vec3(debt, 0, 0));
        PaperProps.board(p, p.position(), 1.2f, .8f);
        if (debt > 0) {
            p.setHealth((float) Math.max(Math.min(1, p.getHealth()), p.getHealth() - debt));
            sound(p, p.position(), SoundEvents.PLAYER_HURT, 1, 1);
        } else sound(p, p.position(), SoundEvents.PLAYER_LEVELUP, .5f, 1.6f);
        signHits = 0;
        avoided = honest = 0;
        sync(p);
    }

    /** Dano de verdade dado com a placa de pe abate a conta. */
    static void honest(ServerPlayer p, double times) {
        var k = ACTIVE.get(p);
        if (k != null && k.sign > 0) k.honest += times * power(p);
    }

    /** Tecla 7: o mundo vira palco. Quatro voadoras cruzam tudo e a ultima cobra as petalas. Quebrar o sol derruba o cenario antes. */
    private void stage(ServerPlayer p, int age) {
        still(p);
        long now = p.level().getGameTime();
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
        if (age == 0) {
            spot = p.position();
            aim = flat;
            fx(p, Effect.STAGE, STAGE_TICKS + 20, 0, spot, new Vec3(p.getYRot(), 0, 0));
            sound(p, spot, SoundEvents.WOOL_FALL, 1.4f, .5f);
            sound(p, spot, SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, .7f);
        }
        if (age == 6) PaperProps.board(p, spot, 1.6f, .6f);
        if (age == SUN_AT) {
            sun = PaperProps.spawnSun(p, spot.add(aim.scale(5.5)).add(0, 1.7, 0), now + OFF_AT - SUN_AT + 4);
            sound(p, sun.position(), SoundEvents.CHAIN_PLACE, 1, .8f);
        }
        if (age < STAGE_AT[0] && age % 8 == 0) for (var e : PaperProps.around(p, spot, STAGE_RADIUS)) slow(e, 14, 1);
        if (age == OFF_AT) {
            gone = now + STAGE_AT[3] - OFF_AT + 4;
            sound(p, spot, SoundEvents.BREEZE_JUMP, 1.2f, .6f);
            sync(p);
        }
        if (age >= OFF_AT && age <= STAGE_AT[3] + 2) safeUntil = now + 1;
        for (int n = 0; n < STAGE_AT.length; n++) {
            if (age == STAGE_AT[n] - 5) fx(p, Effect.PASS, 18, n, spot, new Vec3(Math.toDegrees(Math.atan2(-aim.x, aim.z)), 0, 0));
            if (age != STAGE_AT[n]) continue;
            boolean end = n == STAGE_AT.length - 1;
            double turn = Math.toRadians(Math.toDegrees(Math.atan2(-aim.x, aim.z)) + 90 + 45 * n);
            Vec3 way = new Vec3(-Math.sin(turn), 0, Math.cos(turn));
            sound(p, spot, SoundEvents.MACE_SMASH_AIR, 1.2f, .8f + n * .1f);
            if (end) {
                CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, spot.add(0, 1.2, 0), way);
                sound(p, spot, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, .8f);
            }
            for (var e : PaperProps.around(p, spot, STAGE_RADIUS)) {
                if (end) {
                    if (!PaperProps.truth(p, e, STAGE_POWER[n], "7")) continue;
                    shove(e, way.scale(.8).add(0, .30, 0));
                    stun(p, e, 24, true);
                } else if (PaperProps.lie(p, e, STAGE_POWER[n], "7", 1)) {
                    gather(e, e.position().add(way.scale(.3)));
                    stun(p, e, 12, true);
                }
            }
        }
        if (age == STAGE_DOWN) PaperProps.board(p, spot, 1.8f, .5f);
        if (age != STAGE_TICKS - 1) return;
        action = BOW;
        start = now;
        limit = 30;
        landed = true;
        sync(p);
    }

    /** Quebraram o sol antes da hora: o cenario cai e o dono fica tonto. */
    static void collapse(ServerPlayer p) {
        var k = ACTIVE.get(p);
        if (k == null || k.action != STAGE) return;
        sound(p, k.spot, SoundEvents.ANVIL_LAND, .5f, .7f);
        k.end(p);
        SantoryuSkills.stun(p, 40);
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 2) k.seed = p.getRandom().nextInt(1 << 24);
            if (age == 3) k.fx(p, Effect.TROUPE, IMPACT - 1, k.seed, p.position(), new Vec3(p.getYRot(), 0, 0));
            for (int n = 0; n < StyleCameo.TROUPE; n++) if (age == 8 + n * 3) {
                sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 1, (float) Math.pow(2, (new int[]{0, 2, 4, 5, 7, 9, 11}[n % 7] - 6) / 12.0));
                sound(p, p.position(), SoundEvents.BOOK_PAGE_TURN, .8f, 1 + n * .07f);
            }
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 44, k.seed, p.position(), new Vec3(16, 0, 0));
                sound(p, p.position(), SoundEvents.TOTEM_USE, 1, .8f);
                sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 1);
                CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            return;
        }
        double draw = timing(EnxadaAnimationTiming.transition(phase, mode)).draw();
        if (age == Math.round(Math.max(.5, draw) * 20)) {
            k.fx(p, Effect.READY, 20, mode == StyleMode.COMMON ? 1 : 0, p.position(), new Vec3(p.getYRot(), 0, 0));
            sound(p, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), .9f, 1.5f);
            PaperProps.board(p, p.position(), .8f, 1.2f);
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
        if (k == null) return;
        long now = p.level().getGameTime();
        if (now <= k.safeUntil) { event.setCanceled(true); return; }
        if (k.sign <= now || event.getAmount() <= 0 || StyleDefense.guarding(p)) return;
        event.setCanceled(true);
        k.avoided += event.getAmount();
        // Uma rajada conta como um golpe so.
        if (now - k.signHit < 8 && k.signHits > 0) return;
        k.signHit = now;
        k.signHits++;
        PaperProps.board(p, p.position(), 1, 1 + .1f * k.signHits);
        if (k.signHits >= SIGN_HITS) k.settle(p, 6);
        else {
            k.fx(p, Effect.SIGN, 16, k.signHits, p.position(), Vec3.ZERO);
            sync(p);
        }
    }

    // ================================================================ O MOTOR. So mexa se a skill pedir uma regra nova.

    private static FlowerySkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new FlowerySkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.action = k.queued = 0;
        k.gone = k.safeUntil = k.sign = 0;
        k.signHits = 0;
        k.chains.clear();
        PaperProps.dismiss(p);
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        int props = (PaperProps.walled(p) ? 1 : 0) | (awake && !PaperProps.doubles(p).isEmpty() ? 2 : 0);
        return new Status(p.getUUID(), action, combo, start, ready, gone, sign, signHits, (float) debt(), props);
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
        return k != null && (k.action > 0 && k.action < BASIC || k.action == DIVE || k.action == CAST_KICK);
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.action == 0 || k.action == LEAP || k.action == BASIC || k.action == DIVE_LAND || k.action == BOW || k.open(p)) && !gone(p);
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) {
        return (landed || fliesAlone(action)) && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.settle(p, 7);
        k.strikeSet(p);
        ACTIVE.remove(p);
        k.action = 0;
        k.gone = 0;
        PaperProps.dismiss(p);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    /** O palco acabou antes da hora: o cenario cai. */
    private void strikeSet(ServerPlayer p) {
        if (action != STAGE) return;
        fx(p, Effect.CURTAIN, 30, 0, spot, new Vec3(p.getYRot(), 0, 0));
        PaperProps.board(p, spot, 1.8f, .5f);
        if (sun != null) sun.discard();
        gone = safeUntil = 0;
    }

    private void end(ServerPlayer p) {
        strikeSet(p);
        action = combo = 0;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.FLOWERY || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.FLOWERY) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        // Teclas que mudam o que ja esta no mundo nao gastam nada.
        if (key == WALL && PaperProps.walled(p)) {
            if (k.action == STAGE) return;
            PaperProps.topple(p);
            sound(p, p.position(), SoundEvents.NOTE_BLOCK_HAT.value(), 1, 1.4f);
            return;
        }
        if (key == DOUBLE && k.awake && k.action != STAGE && k.swap(p)) return;
        if (key == LEAP && k.action == LEAP && k.combo == 0) { k.cloud(p, now); return; }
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

    /** No ar, 4 outra vez: uma nuvem de papelao aparece debaixo do pe e ele pula nela. */
    private void cloud(ServerPlayer p, long now) {
        if (now - start < 6 || p.onGround()) return;
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
        combo = 1;
        start = now;
        fx(p, Effect.CLOUD, 34, 0, p.position(), flat);
        propel(p, flat.scale(.62).add(0, .92, 0));
        p.fallDistance = 0;
        sound(p, p.position(), SoundEvents.WOOL_PLACE, 1.2f, .8f);
        sound(p, p.position(), SoundEvents.BREEZE_JUMP, .7f, 1.5f);
        sync(p);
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
        if (k.sign > 0 && now >= k.sign) k.settle(p, 7);
        if (StyleDefense.disarmed(p)) PaperProps.dropAll(p);
        if (k.queued != 0) {
            int key = k.queued;
            if (now > k.queuedUntil) k.queued = 0;
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                input(p, key);
            }
        }
        k.chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
        int props = k.snapshot(p).props();
        if (props != k.told) { k.told = props; sync(p); }
    }

    /** O ultimo aviso do que esta em pe no mundo. */
    private int told;

    private void advance(ServerPlayer p, long now) {
        if (action == 0 || last == now) return;
        last = now;
        int age = (int) (now - start);
        if (age >= limit) { end(p); return; }
        switch (action) {
            case BASIC -> blow(p, age);
            case KICK -> kick(p, age, "1", KICK_POWER[awake ? 1 : 0], KICK_FROM[awake ? 1 : 0]);
            case CAST_KICK -> kick(p, age, "5", CAST_FINAL, KICK_FROM[2]);
            case DOUBLE -> twin(p, age);
            case WALL -> wall(p, age);
            case CAST -> cast(p, age);
            case SIGN -> raise(p, age);
            case STAGE -> stage(p, age);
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
        fx(p, Effect.LANDING, 24, 1, p.position(), Vec3.ZERO);
        sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND, .8f, 1.2f);
        for (var e : around(p, p.position(), 3.4)) if (cash(p, e, DIVE_POWER, "dive", 3)) {
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 13;
        sync(p);
    }

    // ================================================================ FERRAMENTAS para escrever skills

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    /** Quem esta em volta de um ponto, sem parede no meio. */
    private static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius) { return PaperProps.around(p, center, radius); }

    /** Muda a velocidade do proprio jogador e avisa o cliente dele. */
    private static void propel(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    private static void still(ServerPlayer p) { if (p.onGround()) p.setDeltaMovement(0, p.getDeltaMovement().y, 0); }

    private static void shove(LivingEntity e, Vec3 push) { PaperProps.shove(e, push); }

    private static void board(ServerPlayer p, Vec3 at, float volume, float pitch) { PaperProps.board(p, at, volume, pitch); }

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

    /** times = quantos socos. */
    static boolean hit(ServerPlayer p, LivingEntity e, double times, String id) { return of(p).hit(p, e, times * power(p), id, true); }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.flowery_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id, boolean raw) {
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
