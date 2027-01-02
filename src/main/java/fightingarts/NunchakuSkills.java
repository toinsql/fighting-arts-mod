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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Nunchaku.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class NunchakuSkills {
    private static final Map<ServerPlayer, NunchakuSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_nunchaku_";

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int repaid, queued;
    private long queuedUntil;
    private Vec3 aim = Vec3.ZERO;
    /** Fantasmas guardados pelos cliques, e ate que tick o jogador esta sumido ou cai sem dano. */
    private int echoes;
    private long gone, soft;
    /** Quem este golpe ja acertou. Limpe com done.clear() quando a skill tem mais de um golpe. */
    private final Set<UUID> done = new HashSet<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();
    /** Quem gira no ciclone ou foi puxado pela roda, com o angulo de cada um. */
    private final Map<LivingEntity, Double> caught = new HashMap<>();
    private final List<Disc> discs = new ArrayList<>();
    private final List<Ring> rings = new ArrayList<>();
    private final List<Echo> ghosts = new ArrayList<>();
    private Worm worm;

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    /** O corte circular que se solta do moinho e cresce no caminho. */
    private static final class Disc {
        Vec3 at;
        final Vec3 step;
        final Set<UUID> hit = new HashSet<>();
        int age;

        Disc(Vec3 at, Vec3 step) {
            this.at = at;
            this.step = step;
        }
    }

    /** Um anel de impacto que corre pelo chao. Quem pula na hora certa escapa. */
    private record Ring(Vec3 center, double max, double power, long start, Vec3 pull, Set<UUID> hit) {}

    /** Um eco que ainda vai repetir o golpe. */
    private record Echo(LivingEntity target, Vec3 from, long at, int n) {}

    private static final class Worm {
        final long start;
        final boolean awake;
        LivingEntity prey;
        Vec3 at, way, portal;
        boolean held, over;
        /** Ticks pulados quando uma parede obriga a subir antes. */
        int skip;

        Worm(long start, boolean awake) {
            this.start = start;
            this.awake = awake;
        }
    }

    private NunchakuSkills() {}

    // ================================================================ AS SKILLS. Mexa aqui.

    /** Clique: direita, esquerda e um de cima. Curto e muito rapido. Cada um que acerta guarda um eco. */
    private void blow(ServerPlayer p, int age, double power) {
        if (age == 0) sound(p, p.position(), CombatSounds.CHUCK_SWING, 1, combo == 3 ? .88f : .98f + combo * .05f);
        if (age == BLOW_AT[combo] - 1) fx(p, Effect.SWING, 9, combo, Vec3.ZERO, Vec3.ZERO);
        if (age < BLOW_AT[combo] || age > BLOW_AT[combo] + 1) return;
        var area = combo == 1 ? BasicArea.Blow.NUNCHAKU_1 : combo == 2 ? BasicArea.Blow.NUNCHAKU_2 : BasicArea.Blow.NUNCHAKU_3;
        for (var e : BasicArea.reached(p, area, (age - BLOW_AT[combo] + 1) / 2.0, done)) {
            boolean first = done.isEmpty();
            done.add(e.getUUID());
            if (!hit(p, e, power * BLOW_POWER[combo], "basic")) continue;
            // Na base comum o ultimo golpe joga longe. Aqui o alcance e curto: o alvo recua so um pouco, para a proxima skill pegar.
            if (combo == 3) {
                CombatSlide.stop(e);
                CombatSlide.push(e, e.position().subtract(p.position()), .2, .14);
            }
            if (first) gain(p);
        }
    }

    /** Tecla 1: o moinho. Roda enquanto a tecla fica apertada: direita, frente, esquerda, frente. */
    private void mill(ServerPlayer p, int age, double power) {
        int quarter = age / MILL_STEP, phase = quarter % 4;
        boolean ahead = phase % 2 == 1;
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot()), right = new Vec3(-flat.z, 0, flat.x);
        if (ahead) deflect(p);
        if (age % MILL_STEP == 0) {
            // A tecla solta so vale depois de meia volta, e a energia acaba com o giro.
            if (age >= limit - 1 || age >= MILL_MIN && aim.y < 0 || age > 0 && !SantoryuSkills.spendEnergy(p, MILL_COST)) { settle(p); return; }
            done.clear();
            fx(p, Effect.MILL, MILL_STEP + 5, phase, Vec3.ZERO, Vec3.ZERO);
            sound(p, p.position(), CombatSounds.CHUCK_MILL, 1, (ahead ? 1.06f : .96f) + .004f * age);
            if (awake) {
                Vec3 look = Vec3.directionFromRotation(p.getXRot() * .8f, p.getYRot() + (phase == 0 ? 32 : phase == 2 ? -32 : 0));
                Vec3 from = p.getEyePosition().add(0, -.45, 0).add(look.scale(.6));
                if (clip(p, p.getEyePosition(), from).getType() != HitResult.Type.MISS) from = p.getEyePosition();
                discs.add(new Disc(from, look.scale(DISC_SPEED)));
                fx(p, Effect.DISC, DISC_LIFE, phase, from, clip(p, from, from.add(look.scale(DISC_SPEED * DISC_LIFE))).getLocation());
                sound(p, p.position(), CombatSounds.CHUCK_DISC, .8f, .96f + .03f * phase);
            }
        }
        if (age % MILL_STEP != 2) return;
        Vec3 center = p.position().add(ahead ? flat.scale(1.5) : right.scale(phase == 0 ? 1.1 : -1.1).add(flat.scale(.7)));
        for (var e : around(p, center, 1.9)) {
            if (!done.add(e.getUUID()) || !hit(p, e, power * MILL_POWER, "1")) continue;
            // O giro prende quem esta na frente. Sem isso o primeiro quarto empurraria o alvo para fora.
            gather(e, p.position().add(flat.scale(1.7)));
            if (quarter == 0 || quarter == 5) stun(p, e, 12, true);
        }
    }

    /** Solta a tecla 1: o ultimo giro vira floreio. */
    private void settle(ServerPlayer p) {
        p.getPersistentData().putLong(PREFIX + MILL, p.level().getGameTime() + move(MILL).cooldown());
        action = MILL_END;
        start = p.level().getGameTime();
        limit = 11;
        sync(p);
    }

    /** Flecha, bola de fogo ou tridente que bate no moinho volta para onde o jogador olha. */
    private void deflect(ServerPlayer p) {
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        for (var shot : p.level().getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(3), s -> s.getOwner() != p && !(s.getOwner() != null && s.getOwner().isAlliedTo(p)))) {
            Vec3 to = shot.getBoundingBox().getCenter().subtract(eye);
            if (to.length() > 3 || to.normalize().dot(look) < .35 || shot.getDeltaMovement().dot(look) >= 0) continue;
            shot.deflect(ProjectileDeflection.AIM_DEFLECT, p, p, true);
            fx(p, Effect.DEFLECT, 10, 0, shot.position(), look);
            sound(p, shot.position(), CombatSounds.CHUCK_HIT, 1, 1.3f);
        }
    }

    /** Tecla 2: gira em torno de si e leva junto todo mundo que encostar. Desperto: tres tombos no chao, cada vez mais para o centro. */
    private void cyclone(ServerPlayer p, int age, double power) {
        int a = awake ? 1 : 0, out = CYCLONE_OUT[a];
        double radius = CYCLONE_RADIUS[a];
        p.fallDistance = 0;
        if (age == 0) {
            fx(p, Effect.CYCLONE, out + 6, 0, p.position(), new Vec3(radius, 0, 0));
            sound(p, p.position(), CombatSounds.CHUCK_CYCLONE, 1.5f, awake ? .94f : 1);
        }
        if (age < CYCLONE_IN || age > out) return;
        if (age < out) for (var e : around(p, p.position(), radius)) if (caught.size() < 12 && !caught.containsKey(e)) {
            Vec3 to = e.position().subtract(p.position());
            caught.put(e, Math.atan2(to.z, to.x));
            stun(p, e, 14, true);
        }
        caught.keySet().removeIf(e -> !valid(p, e) || e.distanceTo(p) > radius + 4);
        int drag = 0;
        if (awake) while (drag < DRAG_AT.length - 1 && age > DRAG_AT[drag]) drag++;
        if (age < out) for (var spin : caught.entrySet()) {
            var e = spin.getKey();
            double angle = spin.getValue() + (awake ? .46 : .42), reach, high;
            spin.setValue(angle);
            if (awake) {
                // Sobe rodando e desaba mais perto do centro a cada vez.
                int before = drag == 0 ? CYCLONE_IN : DRAG_AT[drag - 1];
                double k = Math.clamp((double) (age - before) / (DRAG_AT[drag] - before), 0, 1);
                if (age > DRAG_AT[2]) k = (double) (age - DRAG_AT[2]) / (out - DRAG_AT[2]);
                reach = Math.max(1.3, radius * (age > DRAG_AT[2] ? .30 : .74 - .22 * (drag + k - 1)));
                high = age > DRAG_AT[2] ? 1.6 * k : 1.9 * Math.sin(Math.PI * Math.min(1, k * .98)) ;
            } else {
                reach = 1.9 + e.getBbWidth() * .4;
                high = .45 + .25 * Math.sin(age * .5 + angle);
            }
            Vec3 base = p.position().add(Math.cos(angle) * reach, 0, Math.sin(angle) * reach);
            KungFuSkills.place(e, new Vec3(base.x, p.getY() + high, base.z));
        }
        if (awake) {
            for (int n = 0; n < DRAG_AT.length; n++) if (age == DRAG_AT[n]) {
                fx(p, Effect.DRAG, 18, n, p.position(), new Vec3(radius, 0, 0));
                sound(p, p.position(), CombatSounds.CHUCK_SLAM, 1.5f, .94f + .06f * n);
                // So o ultimo tombo escurece a tela: tres claroes seguidos escondiam o proprio ciclone.
                if (n == DRAG_AT.length - 1) CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, p.position().add(0, .4, 0), p.getLookAngle());
                for (var e : List.copyOf(caught.keySet())) {
                    hit(p, e, power * DRAG_POWER, "2");
                    SantoryuSkills.stunWithMomentum(e, 11);
                }
            }
        } else for (int at : CYCLONE_AT) if (age == at) for (var e : List.copyOf(caught.keySet())) {
            hit(p, e, power * CYCLONE_POWER, "2");
            SantoryuSkills.stunWithMomentum(e, 7);
        }
        if (age != out) return;
        fx(p, Effect.THROW, 20, 0, p.position(), new Vec3(radius, 0, 0));
        sound(p, p.position(), CombatSounds.CHUCK_THROW, 1.5f, awake ? .92f : 1);
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
        for (var e : List.copyOf(caught.keySet())) {
            if (!hit(p, e, power * (awake ? DRAG_END : CYCLONE_END), "2")) continue;
            Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize();
            e.setDeltaMovement(Vec3.ZERO);
            shove(e, away.scale(awake ? 1.9 : 1.5).add(0, .55, 0));
            SantoryuSkills.stunWithMomentum(e, 12);
        }
        caught.clear();
    }

    /** Tecla 3: o nunchaku bate no chao e o pe abre um anel. Desperto: os fantasmas pisam junto e no fim vem o pe gigante. */
    private void stomp(ServerPlayer p, int age, double power) {
        int a = awake ? 1 : 0;
        still(p);
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
        if (age == 0) {
            sound(p, p.position(), CombatSounds.CHUCK_SWING, 1, .8f);
            aim = flat;
        }
        if (age == STRIKE_AT) {
            Vec3 at = p.position().add(flat.scale(1.7));
            fx(p, Effect.STRIKE, 16, 0, at, flat);
            sound(p, at, CombatSounds.CHUCK_SLAM, 1, 1.15f);
            for (var e : around(p, at, 1.9)) if (hit(p, e, power * STRIKE_POWER[a], "3")) gather(e, at);
        }
        Vec3 foot = p.position().add(aim.scale(FOOT_AHEAD));
        if (age == STOMP_AT) {
            stampede(p, p.position(), STOMP_RADIUS, STOMP_POWER[a], awake ? foot : null, 0);
            sound(p, p.position(), CombatSounds.CHUCK_STOMP, 1.5f, 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, p.position().add(0, .3, 0), p.getLookAngle());
        }
        if (!awake) return;
        for (int n = 0; n < ECHO_STOMPS.length; n++) if (age == ECHO_STOMPS[n]) {
            // Um triangulo em volta do lugar onde o pe vai cair: cada anel empurra todo mundo para dentro.
            double angle = Math.atan2(aim.z, aim.x) + (n == 0 ? -1.35 : n == 1 ? 1.35 : 0);
            Vec3 spot = ground(p, foot.add(Math.cos(angle) * 3.4, 0, Math.sin(angle) * 3.4));
            if (spot == null) spot = foot;
            stampede(p, spot, ECHO_STOMP_RADIUS, ECHO_STOMP_POWER, foot, n + 1);
            sound(p, spot, CombatSounds.CHUCK_STOMP, 1, 1.12f + .07f * n);
        }
        if (age == FOOT_AT - 15) {
            fx(p, Effect.FOOT, 46, 15, foot, aim);
            sound(p, foot, CombatSounds.GIANT_FALL, 2, 1);
        }
        if (age != FOOT_AT) return;
        sound(p, foot, CombatSounds.GIANT_STOMP, 3, 1);
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, foot.add(0, 1, 0), p.getLookAngle());
        for (var e : around(p, foot, FOOT_RADIUS)) if (hit(p, e, power * FOOT_POWER, "3")) {
            e.setDeltaMovement(Vec3.ZERO);
            shove(e, new Vec3(0, .62, 0));
            SantoryuSkills.stunWithMomentum(e, 18);
        }
    }

    private void stampede(ServerPlayer p, Vec3 at, double max, double power, Vec3 pull, int n) {
        rings.add(new Ring(at, max, power, p.level().getGameTime(), pull, new HashSet<>()));
        fx(p, Effect.STOMP, 24, n, at, new Vec3(max, 0, 0));
    }

    /** Tecla 5: chama a minhoca. Depois do portal ela se vira sozinha, e vai para onde o jogador olha. */
    private void summon(ServerPlayer p, int age) {
        if (age == 0) {
            worm = new Worm(p.level().getGameTime(), awake);
            worm.prey = target(p, WORM_REACH);
            sound(p, p.position(), CombatSounds.CHUCK_SWING, 1, .82f);
        }
        if (age == PORTAL_AT) {
            Vec3 at = p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(1.7));
            fx(p, Effect.STRIKE, 14, 1, at, p.getLookAngle());
            sound(p, at, CombatSounds.CHUCK_SLAM, .8f, 1.2f);
        }
    }

    /** Tecla 6: some e deixa clones no lugar. */
    private void split(ServerPlayer p, int age) {
        if (age == 0) sound(p, p.position(), CombatSounds.CHUCK_RATTLE, 1, 1);
        if (age != VANISH_AT) return;
        long now = p.level().getGameTime();
        var made = new ArrayList<GhostEntity>();
        for (int i = 0; i < GHOSTS; i++) {
            double angle = Math.toRadians(p.getYRot()) + Math.PI / 4 + i * Math.TAU / 3;
            Vec3 at = i == 0 ? p.position() : ground(p, p.position().add(Math.cos(angle) * 1.8, 0, Math.sin(angle) * 1.8));
            made.add(GhostEntity.spawn(p, at == null ? p.position() : at, i * Math.TAU / GHOSTS, now + GHOST_LIFE));
        }
        gone = now + VANISH;
        fx(p, Effect.VANISH, 24, 0, p.position(), p.getLookAngle());
        sound(p, p.position(), CombatSounds.GHOST_OUT, 1.5f, 1);
        // Quem estava atras do jogador passa a perseguir um dos falsos.
        int i = 0;
        for (Mob mob : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p)) mob.setTarget(made.get(i++ % made.size()));
        sync(p);
    }

    /** Tecla 7: duas minhocas mordem as pontas de uma corrente e viram um nunchaku do tamanho de uma casa. */
    private void link(ServerPlayer p, int age, double power) {
        still(p);
        Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
        if (age == 0) {
            aim = flat;
            sound(p, p.position(), CombatSounds.CHUCK_CYCLONE, 1, .8f);
            fx(p, Effect.LINK, LINK_LIFE, 0, p.position(), flat);
        }
        if (age == LINK_PORTAL) sound(p, p.position(), CombatSounds.PORTAL_OPEN, 2, .9f);
        if (age == LINK_PORTAL + 4) sound(p, p.position(), CombatSounds.WORM_ROAR, 2, 1.06f);
        if (age == LINK_JOIN) {
            sound(p, p.position(), CombatSounds.LINK_JOIN, 2, 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, p.position().add(0, 5, 0), new Vec3(0, 1, 0));
        }
        Vec3 spot = p.position().add(aim.scale(LINK_AHEAD));
        for (int n = 0; n < LINK_SWEEP.length; n++) if (age == LINK_SWEEP[n]) {
            sound(p, p.position(), CombatSounds.LINK_SWEEP, 2, .92f + .08f * n);
            for (var e : around(p, p.position(), LINK_RADIUS)) {
                if (!hit(p, e, power * SWEEP_POWER, "7")) continue;
                caught.put(e, 0.0);
                SantoryuSkills.stunWithMomentum(e, 11);
            }
        }
        // Entre uma volta e outra a roda arrasta todo mundo para onde vai cair.
        if (age > LINK_SWEEP[0] && age < LINK_CRASH) {
            caught.keySet().removeIf(e -> !valid(p, e));
            for (var e : caught.keySet()) {
                Vec3 way = spot.subtract(e.position()).multiply(1, 0, 1);
                if (way.length() < 1.6 || e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1 || Bodies.unshaken(e)) continue;
                Vec3 step = way.normalize().scale(Math.min(.30, way.length() * .12));
                e.setDeltaMovement(step.x, e.getDeltaMovement().y, step.z);
                e.hurtMarked = true;
            }
        }
        if (age != LINK_CRASH) return;
        caught.clear();
        fx(p, Effect.LINK_CRASH, 50, 0, spot, aim);
        sound(p, spot, CombatSounds.LINK_CRASH, 4, 1);
        CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, spot.add(0, 1, 0), aim);
        var struck = new HashSet<>(around(p, spot, LINK_BLAST));
        struck.addAll(line(p, p.position().add(0, .9, 0), p.position().add(aim.scale(LINK_AHEAD * 2.1)).add(0, .9, 0), 1.6));
        for (var e : struck) if (hit(p, e, power * LINK_POWER, "7")) {
            e.setDeltaMovement(Vec3.ZERO);
            shove(e, e.position().subtract(spot).multiply(1, 0, 1).normalize().scale(.55).add(0, .85, 0));
            SantoryuSkills.stunWithMomentum(e, 18);
        }
    }

    // ---------------------------------------------------------------- ecos
    private void gain(ServerPlayer p) {
        if (echoes >= ECHOES) return;
        echoes++;
        sound(p, p.position(), CombatSounds.ECHO_STORE, .6f, .9f + .12f * echoes);
        sync(p);
    }

    /** O primeiro contato de uma skill solta todos os ecos: cada um repete o golpe de outro lado do alvo. */
    private void release(ServerPlayer p, LivingEntity e) {
        int n = echoes;
        echoes = 0;
        long now = p.level().getGameTime();
        Vec3 to = e.position().subtract(p.position());
        double angle = Math.atan2(to.z, to.x);
        for (int i = 0; i < n; i++) ghosts.add(new Echo(e, polar(angle + (i == 0 ? 1.25 : i == 1 ? -1.25 : 0), 1.7), now + 3 + 3 * i, i));
        sync(p);
    }

    private static Vec3 polar(double angle, double r) { return new Vec3(Math.cos(angle) * r, 0, Math.sin(angle) * r); }

    /** O golpe fraquinho de um clone. */
    static void ghostBlow(ServerPlayer p, GhostEntity ghost, LivingEntity foe) {
        var k = of(p);
        sound(p, ghost.position(), CombatSounds.CHUCK_SWING, .6f, 1.1f);
        k.hit(p, foe, power(p) * GHOST_POWER, "6");
    }

    /** Um clone se desfez. Se foi um inimigo que caiu na mentira, o dono ganha um eco. */
    static void popped(ServerPlayer p, GhostEntity ghost, boolean fooled) {
        var k = of(p);
        k.fx(p, Effect.POP, 22, fooled ? 1 : 0, ghost.position(), Vec3.directionFromRotation(0, ghost.getYRot()));
        sound(p, ghost.position(), CombatSounds.GHOST_POP, 1, fooled ? 1 : .86f);
        if (fooled) k.gain(p);
    }

    static boolean gone(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && p.level().getGameTime() < k.gone;
    }

    /** Ouvintes do jogo: apanhar custa um eco, e ninguem mira em quem esta sumido. */
    static void listen() {
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> {
            if (e.getNewDamage() <= 0 || !(e.getEntity() instanceof ServerPlayer p)) return;
            var k = ACTIVE.get(p);
            if (k == null || k.echoes == 0) return;
            k.echoes--;
            sync(p);
        });
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            if (!(e.getNewAboutToBeSetTarget() instanceof ServerPlayer p) || !gone(p)) return;
            p.level().getEntitiesOfClass(GhostEntity.class, p.getBoundingBox().inflate(24), g -> g.owner() == p).stream().findFirst().ifPresent(e::setNewAboutToBeSetTarget);
        });
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 8) {
                k.fx(p, Effect.GATHER, IMPACT - 8, 0, p.position(), new Vec3(6, 0, 0));
                sound(p, p.position(), CombatSounds.CHUCK_RATTLE, 1, .8f);
            }
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 44, 0, p.position(), new Vec3(9, 0, 0));
                CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            if (age == 73) sound(p, p.position(), CombatSounds.CHUCK_HIT, 1, .9f);
            return;
        }
        double draw = timing(EnxadaAnimationTiming.transition(phase, mode)).draw();
        if (age == Math.round(Math.max(.5, draw) * 20)) {
            k.fx(p, Effect.READY, 16, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), CombatSounds.CHUCK_RATTLE, 1, 1);
        }
        // O floreio da entrada: cada troca de lado estala.
        if (mode == StyleMode.COMMON && (phase.equals("DRAWING") && (age == 23 || age == 29 || age == 40) || phase.equals("UPGRADING") && (age == 2 || age == 8 || age == 14)))
            sound(p, p.position(), CombatSounds.CHUCK_MILL, .8f, 1 + age * .004f);
        if (mode == StyleMode.COMMON && (phase.equals("DRAWING") && age == 45 || phase.equals("UPGRADING") && age == 19)) sound(p, p.position(), CombatSounds.CHUCK_HIT, .8f, .9f);
    }

    // ================================================================ O MOTOR. So mexa se a skill pedir uma regra nova.

    private static NunchakuSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new NunchakuSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.action = k.queued = k.echoes = 0;
        k.gone = k.soft = 0;
        k.clear(p);
        sync(p);
    }

    /** Tudo que a skill deixou no ar. */
    private void clear(ServerPlayer p) {
        chains.clear();
        caught.clear();
        discs.clear();
        rings.clear();
        ghosts.clear();
        worm = null;
        for (var g : p.level().getEntitiesOfClass(GhostEntity.class, p.getBoundingBox().inflate(64), g -> g.owner() == p)) g.discard();
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, ready, echoes, gone);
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

    /** Voando, a energia e as cargas nao voltam sozinhas: senao o gasto por segundo seria menor do que o escrito. */
    static boolean draining(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && k.action == LEAP;
    }

    /** No ar e ja parado: a tecla 4 desce, o clique mergulha. */
    private boolean flying(long now) { return action == LEAP && now - start >= RISE; }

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
        k.action = k.echoes = 0;
        k.gone = 0;
        k.clear(p);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        caught.clear();
        action = combo = 0;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.NUNCHAKU) return;
        var k = of(p);
        // A tecla 1 foi solta: o giro acaba no proximo quarto.
        if (key == -MILL) {
            if (k.action == MILL) k.aim = new Vec3(0, -1, 0);
            else if (k.queued == MILL) k.queued = 0;
            return;
        }
        if (!enabled(s.mode(), key)) return;
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.NUNCHAKU) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        boolean flying = k.flying(now);
        if (flying && key == LEAP) {
            k.soft = now + 80;
            k.end(p);
            return;
        }
        // Do helicoptero saem as skills que funcionam no ar. As de chao viram o mergulho.
        if (flying && (key == STOMP || key == LINK)) { basic(p, s); return; }
        if (k.action != 0 && k.action != DIVE_LAND && !flying && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (now < ready(p, key) || key == LEAP && p.getAbilities().flying) return;
        if (!Mastery.mayUse(p, StyleId.NUNCHAKU, key)) return;
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        Mastery.used(p, StyleId.NUNCHAKU, key);
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = TICKS[key][k.awake ? 1 : 0];
        if (flying) k.soft = now + 80;
        if (key == LEAP) {
            if (p.isFallFlying()) p.stopFallFlying();
            p.setOnGround(false);
            propel(p, new Vec3(p.getDeltaMovement().x, LIFT, p.getDeltaMovement().z));
            p.fallDistance = 0;
            k.fx(p, Effect.LAUNCH, 18, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), CombatSounds.CHUCK_COPTER, 1.5f, 1);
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
        gone = 0;
        aim = Vec3.ZERO;
        caught.clear();
        awake = s.mode() == StyleMode.AWAKENED;
        done.clear();
    }

    /** Clique: golpe do combo, ou o mergulho quando esta no salto. */
    static void basic(ServerPlayer p, StyleState s) {
        var k = of(p);
        if (!canBasic(p)) return;
        long now = p.level().getGameTime();
        if (k.action == LEAP) {
            if (now - k.start < RISE || p.onGround()) return;
            k.begin(p, s, DIVE, now);
            k.limit = 60;
            k.aim = Vec3.directionFromRotation(0, p.getYRot());
            sound(p, p.position(), CombatSounds.DIVE, 1, 1);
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
            else if (k.action == 0 || k.flying(now) || k.open(p)) {
                k.queued = 0;
                input(p, key);
            }
        }
        k.chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
        if (p.onGround()) k.soft = 0;
        else if (k.soft > now) p.fallDistance = 0;
        k.fly(p, now);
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
            case MILL -> mill(p, age, power);
            case CYCLONE -> cyclone(p, age, power);
            case STOMP -> stomp(p, age, power);
            case WORM -> summon(p, age);
            case CLONES -> split(p, age);
            case LINK -> link(p, age, power);
            case LEAP -> {
                p.fallDistance = 0;
                CombatSlide.aloft(p);
                // Quem voa e o cliente. Sem isto o servidor soma a queda dos ticks parados no ar e "encosta" no chao 2 s depois.
                p.setDeltaMovement(p.getDeltaMovement().multiply(1, 0, 1));
                soft = now + 80;
                if (age % 20 == 12) sound(p, p.position(), CombatSounds.CHUCK_COPTER, 1, 1.02f);
                // Fica no ar enquanto puder pagar. Sem energia ele desce sem dano, igual a quem aperta 4.
                if (age > RISE + 2 && p.onGround() || !hoverPaid(p, age, now)) end(p);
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

    /** Cobra o voo deste tick. A tecla ja pagou o primeiro segundo, ou a primeira carga no Simples. */
    private boolean hoverPaid(ServerPlayer p, int age, long now) {
        var s = StyleService.current(p);
        if (s != null && s.mode() == StyleMode.SIMPLE) {
            SantoryuSkills.holdStyleCharges(p, now);
            return age == 0 || age % HOVER_CHARGE != 0 || SantoryuSkills.spendStyleCharge(p, now);
        }
        return age < 20 || age % HOVER_TOLL != 0 || SantoryuSkills.spendEnergy(p, 1);
    }

    private void crash(ServerPlayer p, double power) {
        fx(p, Effect.LANDING, 24, 1, p.position(), Vec3.ZERO);
        sound(p, p.position(), CombatSounds.CHUCK_STOMP, 1.5f, 1.06f);
        CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, p.position().add(0, .3, 0), p.getLookAngle());
        for (var e : around(p, p.position(), 3.2)) if (hit(p, e, power * DIVE_POWER, "dive")) {
            e.setDeltaMovement(Vec3.ZERO);
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .46, 0));
            stun(p, e, 14, true);
        }
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 13;
        sync(p);
    }

    /** O que continua depois que a acao acaba: discos, aneis, ecos e a minhoca. */
    private void fly(ServerPlayer p, long now) {
        double power = power(p);
        discs.removeIf(d -> {
            Vec3 next = d.at.add(d.step);
            if (!p.level().hasChunkAt(BlockPos.containing(next))) return true;
            var wall = clip(p, d.at, next);
            d.at = wall.getLocation();
            double r = DISC_FROM + (DISC_TO - DISC_FROM) * ++d.age / DISC_LIFE;
            for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(d.at, d.at).inflate(r + 1, 1.4, r + 1), e -> valid(p, e) && !BasicArea.spared(p, e) && !d.hit.contains(e.getUUID())
                    && e.getBoundingBox().getCenter().subtract(d.at).horizontalDistance() <= r + e.getBbWidth() / 2 && clip(p, d.at, e.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS)) {
                d.hit.add(e.getUUID());
                // De perto o disco nao tira o alvo de dentro do moinho. De longe ele empurra.
                if (hit(p, e, power * DISC_POWER, "1") && action == MILL && e.distanceTo(p) < 3.6) gather(e, p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(1.7)));
            }
            return d.age >= DISC_LIFE || wall.getType() != HitResult.Type.MISS;
        });
        rings.removeIf(ring -> {
            double r = .9 + RING_SPEED * (now - ring.start);
            for (var e : around(p, ring.center, Math.min(r, ring.max))) {
                // Quem esta no ar quando o anel passa nao leva nada.
                if (e.getY() > ring.center.y + .75 || e.getY() < ring.center.y - 1.5 || !ring.hit.add(e.getUUID()) || !hit(p, e, power * ring.power, "3")) continue;
                if (ring.pull != null) {
                    gather(e, ring.pull);
                    SantoryuSkills.stunWithMomentum(e, 8);
                } else {
                    e.setDeltaMovement(Vec3.ZERO);
                    shove(e, e.position().subtract(ring.center).multiply(1, 0, 1).normalize().scale(.18).add(0, .44, 0));
                    stun(p, e, 14, true);
                }
            }
            return r >= ring.max;
        });
        if (!ghosts.isEmpty()) for (var echo : List.copyOf(ghosts)) {
            if (echo.at - 3 == now && valid(p, echo.target)) fx(p, Effect.ECHO, 16, echo.n, echo.target.position().add(echo.from), echo.target.position());
            if (echo.at > now) continue;
            ghosts.remove(echo);
            if (!valid(p, echo.target) || echo.target.distanceTo(p) > 16) continue;
            sound(p, echo.target.position(), CombatSounds.ECHO_STRIKE, .8f, .94f + .08f * echo.n);
            Vec3 before = echo.target.getDeltaMovement();
            if (hit(p, echo.target, power * ECHO_POWER, "echo")) {
                echo.target.setDeltaMovement(before);
                echo.target.hurtMarked = true;
            }
        }
        if (worm != null) crawl(p, worm, now, power);
    }

    /** A minhoca, um tick por vez. */
    private void crawl(ServerPlayer p, Worm w, long now, double power) {
        int age = (int) (now - w.start) + w.skip;
        if (age >= WORM_LIFE) { worm = null; return; }
        if (w.prey != null && (!valid(p, w.prey) || w.prey.distanceTo(p) > 40)) {
            w.prey = null;
            w.held = false;
        }
        if (age < PORTAL_AT) return;
        if (age == PORTAL_AT) {
            Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
            w.way = flat;
            w.portal = ground(p, w.prey != null ? w.prey.position() : p.position().add(flat.scale(5)));
            if (w.portal == null) w.portal = p.position().add(flat.scale(1.5));
            w.at = w.portal.add(0, -2.4, 0);
            fx(p, Effect.PORTAL, WORM_LIFE - age, 0, w.portal, flat);
            sound(p, w.portal, CombatSounds.PORTAL_OPEN, 1.5f, 1);
        }
        if (age > CRASH_AT) return;
        if (age < BITE_AT) w.at = w.portal.add(0, -2.4 + 3.6 * Math.pow((age - PORTAL_AT + 1.0) / (BITE_AT - PORTAL_AT), 2), 0);
        if (age == PORTAL_AT + 2) sound(p, w.portal, CombatSounds.WORM_ROAR, 2, 1);
        if (age == BITE_AT) {
            // O portal avisa: quem saiu de cima dele a tempo escapa da boca.
            LivingEntity near = null;
            for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(w.portal, w.portal).inflate(2.2, 3, 2.2), e -> valid(p, e) && !BasicArea.spared(p, e)))
                if (near == null || e == w.prey || near != w.prey && e.distanceToSqr(w.portal) < near.distanceToSqr(w.portal)) near = e;
            w.prey = near;
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, w.portal.add(0, 1.4, 0), new Vec3(0, 1, 0));
            sound(p, w.portal, CombatSounds.WORM_BITE, 1.5f, 1);
            if (near != null && hit(p, near, power * BITE_POWER, "5")) w.held = !Bodies.unshaken(near);
        }
        if (age > BITE_AT && age < CLIMB_AT) {
            // Ela vira para onde o jogador olha, sem nunca dar meia volta de uma vez.
            Vec3 want = Vec3.directionFromRotation(0, p.getYRot());
            double turn = Math.atan2(w.way.x * want.z - w.way.z * want.x, w.way.dot(want)), step = Math.clamp(turn, -.14, .14);
            w.way = new Vec3(w.way.x * Math.cos(step) - w.way.z * Math.sin(step), 0, w.way.x * Math.sin(step) + w.way.z * Math.cos(step));
            Vec3 next = w.at.add(w.way.scale(WORM_SPEED)), floor = floor(p, next);
            if (floor == null || clip(p, w.at, next.add(w.way.scale(.9))).getType() != HitResult.Type.MISS) w.skip += CLIMB_AT - age;
            else w.at = new Vec3(next.x, w.at.y + (floor.y + 1.3 + 1.5 * Math.abs(Math.sin((age - BITE_AT) * Math.PI / 8)) - w.at.y) * .5, next.z);
            for (int at : CHOMP_AT) if (age == at && w.held) {
                sound(p, w.at, CombatSounds.WORM_BITE, 1, 1.15f);
                hit(p, w.prey, power * CHOMP_POWER, "5");
            }
        } else if (age >= CLIMB_AT && age < CRASH_AT) {
            if (w.portal.y > -1e5 && !w.over) {
                // Daqui ate o tombo o caminho ja e certo: sobe em arco e cai logo a frente.
                w.over = true;
                Vec3 down = floor(p, w.at.add(w.way.scale(2.6)));
                if (down == null || clip(p, w.at, w.at.add(w.way.scale(3))).getType() != HitResult.Type.MISS) down = floor(p, w.at);
                w.portal = down == null ? w.at.add(0, -1.3, 0) : down;
                fx(p, Effect.PORTAL, WORM_LIFE - age, 1, w.portal, w.way);
                sound(p, w.at, CombatSounds.WORM_ROAR, 1.5f, 1.15f);
            }
            double k = (age - CLIMB_AT + 1.0) / (CRASH_AT - CLIMB_AT);
            Vec3 over = new Vec3(w.portal.x, w.portal.y, w.portal.z);
            double high = k < .6 ? 5.2 * Math.sin(k / .6 * Math.PI / 2) : 5.2 * (1 - Math.pow((k - .6) / .4, 2));
            w.at = new Vec3(w.at.x + (over.x - w.at.x) * .34, over.y + Math.max(.4, high), w.at.z + (over.z - w.at.z) * .34);
        }
        if (w.held && age > BITE_AT && age < CRASH_AT) {
            KungFuSkills.place(w.prey, w.at.subtract(0, w.prey.getBbHeight() * .5, 0));
            SantoryuSkills.stunWithMomentum(w.prey, 4);
            if (w.prey.position().distanceTo(w.at) > 5) w.held = false;
        }
        if (age == CRASH_AT) {
            fx(p, Effect.CRASH, 30, 0, w.portal, new Vec3(CRASH_RADIUS, 0, 0));
            sound(p, w.portal, CombatSounds.WORM_CRASH, 2.5f, 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, w.portal.add(0, .6, 0), new Vec3(0, -1, 0));
            if (w.held) KungFuSkills.place(w.prey, w.portal.add(0, .05, 0));
            var near = around(p, w.portal, CRASH_RADIUS);
            if (w.held && !near.contains(w.prey)) near.add(w.prey);
            for (var e : near) {
                boolean main = w.held && e == w.prey;
                if (!hit(p, e, power * (main ? CRASH_POWER : CRASH_POWER * .45), "5")) continue;
                e.setDeltaMovement(Vec3.ZERO);
                shove(e, e.position().subtract(w.portal).multiply(1, 0, 1).normalize().scale(main ? 0 : .5).add(0, .5, 0));
                SantoryuSkills.stunWithMomentum(e, 18);
            }
            w.held = false;
        }
        fx(p, Effect.WORM, age, w.held ? w.prey.getId() + 1 : 0, w.at, w.way);
    }

    // ================================================================ FERRAMENTAS para escrever skills

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    /** O chao embaixo de um ponto, se der para chegar la em linha reta a partir do jogador. */
    private static Vec3 ground(ServerPlayer p, Vec3 at) { return PaperProps.floor(p, at); }

    /** O chao embaixo de um ponto qualquer, sem olhar o caminho. */
    private static Vec3 floor(ServerPlayer p, Vec3 at) {
        if (!p.level().hasChunkAt(BlockPos.containing(at))) return null;
        var down = clip(p, at.add(0, 1.2, 0), at.add(0, -7, 0));
        return down.getType() == HitResult.Type.MISS || down.isInside() ? null : down.getLocation();
    }

    /** Quem esta mais perto da mira. */
    private static LivingEntity target(ServerPlayer p, double reach) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double score = .86;
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), e -> valid(p, e) && !BasicArea.spared(p, e) && e.distanceTo(p) <= reach)) {
            double dot = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (dot <= score || clip(p, eye, e.getBoundingBox().getCenter()).getType() != HitResult.Type.MISS) continue;
            score = dot;
            best = e;
        }
        return best;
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
        // O escorregao de um clique anterior nao briga com este empurrao.
        CombatSlide.stop(e);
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
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.nunchaku_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic") && !id.equals("6") && !id.equals("echo");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "nunchaku_" + id);
        int old = e.invulnerableTime, energy = SantoryuSkills.energy(p);
        e.invulnerableTime = 0;
        // So o clique e golpe basico. Um eco ou um clone contado assim ganharia o empurrao do ultimo golpe do combo.
        if (!SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, !id.equals("basic"), List.of(weapon))) {
            e.invulnerableTime = old;
            return false;
        }
        // Um grupo de inimigos nao paga a skill inteira de volta.
        if (skill && ++repaid > REPAID_BLOWS) SantoryuSkills.spendEnergy(p, Math.max(0, SantoryuSkills.energy(p) - energy));
        landed = true;
        if (echoes > 0 && (id.equals("1") || id.equals("2") || id.equals("3") || id.equals("dive"))) release(p, e);
        if (chain != null) {
            if (skill) chain.moves.add(id);
            chain.until = p.level().getGameTime() + CHAIN_TICKS;
        }
        return true;
    }

    /** O que os testes olham. */
    static Status peek(ServerPlayer p) { return of(p).snapshot(p); }
}
