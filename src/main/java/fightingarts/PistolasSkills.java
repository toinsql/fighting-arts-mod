package fightingarts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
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
import static fightingarts.Pistolas.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end. O que acontece depois que o tiro
 * saiu (bomba que estoura, cobra que aperta) entra em later() e segue sozinho.
 */
public final class PistolasSkills {
    private static final Map<ServerPlayer, PistolasSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_pistolas_";

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int repaid, queued;
    private long queuedUntil;
    private final Map<LivingEntity, Chain> chains = new HashMap<>();
    private final List<Later> later = new ArrayList<>();

    /** Balas na direita, na esquerda e quantas das proximas sao Presa. */
    private final int[] rounds = {ROUNDS, ROUNDS, 0};
    /** Ate quando o segundo aperto da 2 vale, quem ela marcou e as moedas no ar. */
    private long answer;
    private final Map<LivingEntity, Long> marks = new LinkedHashMap<>();
    private final List<Vec3> coins = new ArrayList<>();
    /** Quantas vezes cada um ja levou bala do leque que esta saindo. */
    private final Map<UUID, Integer> pelted = new HashMap<>();
    /** soft: o coice amacia esta queda. flew: a maquina dele ja disse que saiu do chao, e com internet ruim isso demora. */
    private boolean released, soft, flew;
    private int recoils;
    private long aloft;
    private List<LivingEntity> prey = List.of();
    private Serpent serpent;

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    private record Later(long at, Runnable run) {}

    /** A Boiuna disparada: um corpo que atravessa o campo e leva junto quem encontra. */
    private static final class Serpent {
        final Vec3 from, to;
        final long start;
        final Set<LivingEntity> caught = new HashSet<>();

        Serpent(Vec3 from, Vec3 to, long start) {
            this.from = from;
            this.to = to;
            this.start = start;
        }

        Vec3 head(double t) { return from.lerp(to, ease(t / FLIGHT)); }
    }

    private PistolasSkills() {}

    // ================================================================ AS BALAS

    /**
     * Um tiro. Acerta o primeiro corpo da linha, ou todos quando atravessa.
     * @param n qual arma e o que a bala tem de especial (RIGHT, LEFT, BOTH, FANGED, SMALL)
     */
    private List<LivingEntity> bullet(ServerPlayer p, int n, Vec3 dir, double power, String id, boolean pierce, int most) {
        Vec3 eye = p.getEyePosition(), end = clip(p, eye, eye.add(dir.scale(RANGE))).getLocation();
        boolean fang = (n & FANGED) != 0;
        var met = ray(p, eye, end, .32);
        if (most > 0) met.removeIf(e -> pelted.getOrDefault(e.getUUID(), 0) >= most);
        if (!pierce && !fang && met.size() > 1) met = new ArrayList<>(met.subList(0, 1));
        if (!pierce && !fang && !met.isEmpty()) end = entry(met.getFirst(), eye, end);
        fx(p, Effect.BULLET, 8, n, eye, end, -1);
        var struck = new ArrayList<LivingEntity>();
        for (var e : met) {
            double far = Math.max(0, Bodies.box(e).getCenter().distanceTo(eye) - e.getBbWidth() / 2);
            pelted.merge(e.getUUID(), 1, Integer::sum);
            if (!hit(p, e, power * reach(far) * (fang ? FANG : 1), id)) continue;
            struck.add(e);
            if (far < CLOSE) {
                shove(e, dir.multiply(1, 0, 1).normalize().scale(.28).add(0, .08, 0));
                sound(p, e.position(), CombatSounds.KNOCK, .8f, 1.2f);
            }
        }
        if (fang && !struck.isEmpty()) bounce(p, struck.getLast(), met, power * FANG * FANG_BOUNCE, id);
        return struck;
    }

    /** A Presa nao para no alvo: pula para o inimigo mais perto. */
    private void bounce(ServerPlayer p, LivingEntity from, List<LivingEntity> known, double power, String id) {
        Vec3 at = Bodies.box(from).getCenter();
        around(p, from.position(), FANG_LEAP).stream().filter(e -> !known.contains(e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).ifPresent(next -> {
            fx(p, Effect.HOPS, 12, 0, at, Bodies.box(next).getCenter(), next.getId());
            later(p, HOP, () -> {
                if (!valid(p, next)) return;
                hit(p, next, power, id);
                sound(p, next.position(), CombatSounds.GUN_RICOCHET, .9f, 1.15f);
            });
        });
    }

    private void bang(ServerPlayer p, java.util.function.Supplier<SoundEvent> voice, float volume, float pitch) {
        sound(p, p.getEyePosition(), voice, volume, pitch + (p.getRandom().nextFloat() - .5f) * .05f);
    }

    /** Gasta uma bala de cada arma que atira e diz se alguma delas era Presa. */
    private int spend(int hands) {
        int special = 0;
        for (int i = 0; i < 2; i++) {
            if ((hands & 1 << i) == 0) continue;
            rounds[i]--;
            if (rounds[2] > 0) {
                rounds[2]--;
                special = FANGED;
            }
        }
        return special;
    }

    // ================================================================ AS SKILLS

    /** Clique: direita, esquerda, as duas. */
    private void blow(ServerPlayer p, int age, double power) {
        if (age != BLOW_AT[combo]) return;
        int n = combo | spend(combo);
        pelted.clear();
        bullet(p, n, p.getLookAngle(), power * BLOW_POWER[combo], "basic", false, 0);
        bang(p, combo == 3 ? CombatSounds.GUN_BOTH : CombatSounds.GUN_SHOT, 1.6f, combo == 2 ? 1.07f : 1);
        if ((n & FANGED) != 0) bang(p, CombatSounds.GUN_FANG, 1, 1);
        sync(p);
    }

    /** Tecla 1: os dois canos viram um. Desperta: um feixe que segue a mira e estoura no fim. */
    private void shot(ServerPlayer p, int age, double power) {
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        if (age < (awake ? BEAM_END : SHOT_AT)) still(p);
        if (age == 0) {
            fx(p, Effect.CHARGE, awake ? BEAM_FROM : SHOT_AT, BOTH, Vec3.ZERO, Vec3.ZERO, -1);
            sound(p, p.position(), CombatSounds.GUN_CHARGE, 1.2f, awake ? .86f : 1.1f);
        }
        if (!awake) {
            if (age != SHOT_AT) return;
            Vec3 end = clip(p, eye, eye.add(look.scale(SHOT_RANGE))).getLocation();
            fx(p, Effect.DOUBLE, 20, BOTH, eye, end, -1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, eye.add(look.scale(2.5)), look);
            bang(p, CombatSounds.GUN_HEAVY, 2.5f, 1);
            var met = ray(p, eye, end, SHOT_WIDE);
            for (var e : met) if (hit(p, e, power * SHOT_POWER, "1")) {
                shove(e, look.multiply(1, 0, 1).normalize().scale(.95).add(0, .30, 0));
                stun(p, e, 12, true);
            }
            fx(p, Effect.BLAST, 22, 0, end, new Vec3(BLAST_RADIUS, 0, 0), -1);
            sound(p, end, CombatSounds.GUN_BURST, 1.5f, 1.1f);
            for (var e : around(p, end.subtract(look.scale(.4)).add(0, -.6, 0), BLAST_RADIUS)) if (!met.contains(e)) hit(p, e, power * SHOT_SPLASH, "1");
            return;
        }
        if (age == BEAM_FROM) {
            fx(p, Effect.BEAM, BEAM_END - BEAM_FROM, BOTH, eye, look, -1);
            sound(p, p.position(), CombatSounds.GUN_BEAM, 3, 1);
        }
        Vec3 end = clip(p, eye, eye.add(look.scale(SHOT_RANGE))).getLocation();
        if (age >= BEAM_FROM && age <= BEAM_TO && (age - BEAM_FROM) % BEAM_STEP == 0) for (var e : ray(p, eye, end, SHOT_WIDE * 1.3)) {
            if (!hit(p, e, power * BEAM_POWER[(age - BEAM_FROM) / BEAM_STEP], "1")) continue;
            gather(e, e.position());
            if (age == BEAM_FROM) stun(p, e, BEAM_END - BEAM_FROM + 2, true);
        }
        if (age != BEAM_END) return;
        // O estouro nasce em quem esta no caminho, ou onde o feixe acaba.
        var met = ray(p, eye, end, SHOT_WIDE * 1.3);
        Vec3 at = met.isEmpty() ? end.subtract(look.scale(.4)) : Bodies.box(met.getFirst()).getCenter();
        fx(p, Effect.BLAST, 34, 1, at, new Vec3(BEAM_RADIUS, 0, 0), -1);
        CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, at, look);
        sound(p, at, CombatSounds.GUN_BURST, 4, .82f);
        for (var e : around(p, at.add(0, -.6, 0), BEAM_RADIUS)) if (hit(p, e, power * BEAM_BLAST, "1")) {
            shove(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.7).add(look.multiply(1, 0, 1).scale(.5)).add(0, .48, 0));
            stun(p, e, 16, true);
        }
    }

    /** Tecla 2, primeiro aperto: o leque que marca. Desperta: tres camadas, uma delas em pe, e tres moedas para o alto. */
    private void fan(ServerPlayer p, int age, double power) {
        if (age == 0) pelted.clear();
        if (awake && age == 2) toss(p);
        int layer = awake ? (age - FAN_AT[0]) / 5 : 0, step = awake ? (age - FAN_AT[0]) % 5 : -1;
        if (awake) {
            if (age < FAN_AT[0] || layer > 2) return;
            if (layer < 2) pellet(p, layer == 0 ? RIGHT : LEFT, (layer == 0 ? 1 : -1) * (22 - 11 * step), -4 * layer, power);
            else for (int to : new int[]{1, -1}) pellet(p, to > 0 ? RIGHT : LEFT, 0, to * (1.5 + 4.5 * step), power);
            bang(p, CombatSounds.GUN_SHOT, 1.2f, 1.06f + .03f * step);
        } else {
            for (int i = 0; i < FAN_AT.length; i++) if (age == FAN_AT[i]) {
                pellet(p, RIGHT, 22 - 11 * i, 0, power);
                bang(p, CombatSounds.GUN_SHOT, 1.3f, 1 + .03f * i);
            }
        }
        if (age == (awake ? 18 : FAN_AT[4])) {
            answer = p.level().getGameTime() + ANSWER_TICKS;
            sync(p);
        }
    }

    private void pellet(ServerPlayer p, int hand, double turn, double lift, double power) {
        Vec3 dir = Vec3.directionFromRotation((float) (p.getXRot() + lift), (float) (p.getYRot() + turn));
        for (var e : bullet(p, hand, dir, power * FAN_POWER[awake ? 1 : 0], "2", false, awake ? 4 : FAN_MAX)) {
            slow(e, 20, 1);
            boolean first = marks.put(e, p.level().getGameTime() + MARK_TICKS) == null;
            if (first) {
                stun(p, e, 12, true);
                fx(p, Effect.MARK, MARK_TICKS, 0, Vec3.ZERO, Vec3.ZERO, e.getId());
                sound(p, e.position(), CombatSounds.SNAKE_MARK, .9f, 1);
            }
        }
    }

    private void toss(ServerPlayer p) {
        coins.clear();
        Vec3 way = Vec3.directionFromRotation(0, p.getYRot()), across = new Vec3(-way.z, 0, way.x), eye = p.getEyePosition();
        for (int i = 0; i < COINS; i++) {
            Vec3 up = eye.add(way.scale(4.5)).add(across.scale((i - 1) * 2.1)).add(0, 4.6 + (i == 1 ? .7 : 0), 0);
            coins.add(clip(p, eye, up).getLocation().subtract(0, .2, 0));
        }
        for (int i = 0; i < COINS; i++) fx(p, Effect.COINS, ANSWER_TICKS + 20, i, eye, coins.get(i), -1);
        sound(p, p.position(), CombatSounds.COIN_TOSS, 1.3f, 1);
    }

    /** Tecla 2, segundo aperto: a outra arma resolve. Uma bala que pula de marca em marca, ou as moedas que viram chuva. */
    private void answer(ServerPlayer p, int age, double power) {
        if (awake) {
            for (int i = 0; i < COINS; i++) if (age == COIN_AT[i] && i < coins.size()) coin(p, coins.get(i), i, power);
            return;
        }
        if (age != ANSWER_AT) return;
        bang(p, CombatSounds.GUN_SHOT, 1.8f, .9f);
        var left = new ArrayList<LivingEntity>();
        for (var e : marks.keySet()) if (valid(p, e) && e.distanceTo(p) < RANGE + 8) left.add(e);
        if (left.isEmpty()) {
            pelted.clear();
            bullet(p, LEFT, p.getLookAngle(), power * ANSWER_POWER, "2", false, 0);
            return;
        }
        // Com uma marca so, a bala volta e acerta a mesma outra vez.
        boolean alone = left.size() == 1;
        Vec3 at = p.getEyePosition();
        for (int i = 0; i < HOPS && !left.isEmpty(); i++) {
            Vec3 here = at;
            var next = left.stream().min(Comparator.comparingDouble(e -> e.position().distanceToSqr(here))).get();
            left.remove(next);
            Vec3 to = Bodies.box(next).getCenter();
            hop(p, next, here, to, i, power * ANSWER_POWER * Math.pow(ANSWER_LESS, i));
            at = to;
        }
        if (alone) {
            var only = marks.keySet().iterator().next();
            Vec3 side = at.add(p.getLookAngle().scale(2.2)).add(0, 1.1, 0);
            fx(p, Effect.HOPS, 12, 1 | 64, at, clip(p, at, side).getLocation(), -1);
            hop(p, only, clip(p, at, side).getLocation(), at, 2, power * ANSWER_POWER * .5);
        }
        marks.clear();
    }

    private void hop(ServerPlayer p, LivingEntity e, Vec3 from, Vec3 to, int i, double damage) {
        fx(p, Effect.HOPS, 12 + i * HOP, i, from, to, e.getId());
        later(p, i * HOP + 1, () -> {
            if (!valid(p, e)) return;
            sound(p, e.position(), CombatSounds.GUN_RICOCHET, 1.2f, .94f + .06f * i);
            if (hit(p, e, damage, "2")) {
                shove(e, to.subtract(from).multiply(1, 0, 1).normalize().scale(.3).add(0, .22, 0));
                stun(p, e, 12, true);
            }
        });
    }

    /** A bala acerta a moeda e vira quatro, que caem em pe em cima de quem esta embaixo. */
    private void coin(ServerPlayer p, Vec3 at, int i, double power) {
        bang(p, i == 2 ? CombatSounds.GUN_BOTH : CombatSounds.GUN_SHOT, 1.6f, 1.1f);
        sound(p, at, CombatSounds.COIN_HIT, 2, 1 + .06f * i);
        fx(p, Effect.COIN, 16, i == 0 ? RIGHT : i == 1 ? LEFT : BOTH, p.getEyePosition(), at, -1);
        var under = around(p, at.subtract(0, 4, 0), 9, 9);
        under.sort(Comparator.comparingDouble(e -> (marks.containsKey(e) ? 0 : 400) + e.position().distanceToSqr(at)));
        for (int j = 0; j < 4; j++) {
            // Um alvo sozinho leva no maximo duas de cada moeda. As outras furam o chao em volta.
            LivingEntity e = j < Math.min(4, under.size() * 2) ? under.get(j % under.size()) : null;
            double w = j * 1.7 + i * 2.1, r = 1.4 + .8 * j;
            Vec3 over = e == null ? at.add(Math.cos(w) * r, 2.5, Math.sin(w) * r) : Bodies.box(e).getCenter().add(Math.cos(w) * .3, 7, Math.sin(w) * .3);
            Vec3 floor = clip(p, over, over.subtract(0, 16, 0)).getLocation();
            fx(p, Effect.DROP, 14, j, at, e == null ? floor : Bodies.box(e).getCenter(), e == null ? -1 : e.getId());
            if (e != null) later(p, 4 + j, () -> {
                if (!valid(p, e)) return;
                if (hit(p, e, power * COIN_POWER, "2")) stun(p, e, 10, false);
                sound(p, e.position(), CombatSounds.GUN_RICOCHET, .9f, 1.3f);
            });
        }
    }

    /** Tecla 3: segura e a direita cospe bala. Desperta: as duas, e as balas atravessam. */
    private void uzi(ServerPlayer p, int age, double power) {
        p.setSprinting(false);
        if (age == 0) {
            fx(p, Effect.MUZZLE, 8, awake ? BOTH : RIGHT, Vec3.ZERO, Vec3.ZERO, -1);
            sound(p, p.position(), CombatSounds.UZI_TURN, 1.2f, 1);
        }
        if (age >= UZI_FROM && age <= UZI_TO && (age - UZI_FROM) % UZI_EVERY == 0) {
            double loose = 1.1 + Math.min(1.6, age * .03);
            for (int hand = RIGHT; hand <= (awake ? LEFT : RIGHT); hand++) {
                Vec3 dir = Vec3.directionFromRotation((float) (p.getXRot() + (p.getRandom().nextDouble() - .5) * 2 * loose), (float) (p.getYRot() + (p.getRandom().nextDouble() - .5) * 2 * loose));
                for (var e : bullet(p, hand | SMALL, dir, power * UZI_POWER[awake ? 1 : 0], "3", awake, 0)) {
                    slow(e, 10, 1);
                    if (e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) e.setDeltaMovement(e.getDeltaMovement().multiply(.3, 1, .3));
                }
            }
            bang(p, CombatSounds.GUN_UZI, 1.2f, 1 + age * .0015f);
        }
        if (age < UZI_TO && !(released && age >= UZI_FROM + 4)) return;
        action = COOL;
        start = p.level().getGameTime();
        last = start;
        limit = awake ? 16 : 12;
        sync(p);
        sound(p, p.position(), CombatSounds.GUN_COOL, 1.2f, awake ? .85f : 1);
    }

    /** O cano quente solta tudo de uma vez: o bafo da cobra. */
    private void cool(ServerPlayer p, int age, double power) {
        if (!awake || age != STEAM_AT) return;
        Vec3 look = p.getLookAngle();
        fx(p, Effect.STEAM, 24, 0, p.getEyePosition(), look, -1);
        sound(p, p.position(), CombatSounds.SNAKE_HISS, 2, .9f);
        for (var e : cone(p, STEAM_RANGE, .5)) if (hit(p, e, power * STEAM_POWER, "3")) {
            shove(e, look.multiply(1, 0, 1).normalize().scale(1.15).add(0, .34, 0));
            stun(p, e, 12, true);
        }
    }

    /** Tecla 4: o tiro vai para um lado e ele vai para o outro. */
    private void recoil(ServerPlayer p, int age, double power) {
        if (age == RECOIL_AT) {
            Vec3 look = p.getLookAngle();
            double force = awake ? 1.5 : 1.25;
            fx(p, Effect.RECOIL, 24, BOTH, p.getEyePosition(), look, -1);
            bang(p, CombatSounds.GUN_RECOIL, 2, 1 + .08f * recoils);
            for (var e : cone(p, RECOIL_RANGE, .62)) if (hit(p, e, power * RECOIL_POWER, "4")) {
                shove(e, look.multiply(1, 0, 1).normalize().scale(.9).add(0, .32, 0));
                stun(p, e, 10, true);
            }
            if (p.isFallFlying()) p.stopFallFlying();
            p.setOnGround(false);
            propel(p, new Vec3(-look.x * force, Math.clamp(-look.y * force, .44, awake ? 1.15 : .98), -look.z * force));
            for (int i = 0; i < 2; i++) rounds[i] = Math.min(ROUNDS, rounds[i] + 2);
            soft = true;
            flew = false;
            aloft = p.level().getGameTime();
            sync(p);
        }
        if (age > RECOIL_AT + 3 && grounded(p)) touch(p);
    }

    private boolean grounded(ServerPlayer p) { return p.isInWater() || p.onGround() && (flew || p.level().getGameTime() - aloft > 16); }

    private void touch(ServerPlayer p) {
        fx(p, Effect.LANDING, 20, 0, p.position(), Vec3.ZERO, -1);
        sound(p, p.position(), CombatSounds.LAND, 1, 1.1f);
        boolean high = p.level().getGameTime() - aloft > 14;
        soft = false;
        recoils = 0;
        if (!high) { end(p); return; }
        action = LAND;
        start = last = p.level().getGameTime();
        limit = 7;
        sync(p);
    }

    private boolean again(ServerPlayer p) { return soft && recoils > 0 && recoils < RECOILS[awake ? 1 : 0] && !p.onGround(); }

    /** Tecla 5: seis tiros, seis poses. Cada bala procura o seu alvo, fica presa nele e estoura quando ele ja esta de costas. */
    private void vipers(ServerPlayer p, int age, double power) {
        long now = p.level().getGameTime();
        if (age == 0) {
            Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
            var all = new ArrayList<>(around(p, p.position(), RANGE, 14));
            all.removeIf(e -> Bodies.box(e).getCenter().subtract(eye).normalize().dot(look) < .45);
            all.sort(Comparator.comparingDouble(e -> -Bodies.box(e).getCenter().subtract(eye).normalize().dot(look) + e.distanceTo(p) * .004));
            prey = List.copyOf(all.subList(0, Math.min(6, all.size())));
        }
        for (int i = 0; i < VIPER_AT.length; i++) {
            if (age != VIPER_AT[i]) continue;
            int n = i, hand = i == 5 ? BOTH : i % 2 == 0 ? RIGHT : LEFT;
            var alive = prey.stream().filter(e -> valid(p, e)).toList();
            LivingEntity e = alive.isEmpty() ? null : alive.get(i % alive.size());
            Vec3 eye = p.getEyePosition(), spot = e == null ? clip(p, eye, eye.add(p.getLookAngle().yRot((i - 2.5f) * .12f).scale(18))).getLocation() : Bodies.box(e).getCenter();
            int flight = (int) Math.clamp(spot.distanceTo(eye) / 1.9, 4, 12);
            fx(p, Effect.VIPER, flight, hand | i << 4, eye, spot, e == null ? -1 : e.getId());
            bang(p, CombatSounds.VIPER_SHOT, 1.6f, .94f + .04f * i);
            int fuse = BURST_AT + n * BURST_STEP - age;
            later(p, flight, () -> {
                boolean on = e != null && valid(p, e);
                if (on && hit(p, e, power * VIPER_POWER, "5")) slow(e, 40, 1);
                fx(p, Effect.STUCK, fuse - flight, n, spot, Vec3.ZERO, on ? e.getId() : -1);
                sound(p, on ? e.position() : spot, CombatSounds.VIPER_STICK, 1, 1 + .05f * n);
            });
            later(p, fuse, () -> {
                Vec3 at = e != null && e.level() == p.level() && !e.isRemoved() ? Bodies.box(e).getCenter() : spot;
                fx(p, Effect.BURST, 24, n, at, new Vec3(BURST_RADIUS, 0, 0), -1);
                sound(p, at, CombatSounds.GUN_BURST, 2, 1.18f - .05f * n);
                var near = around(p, at.subtract(0, .9, 0), BURST_RADIUS);
                if (n == 0 && !near.isEmpty()) CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, at, new Vec3(0, 1, 0));
                for (var x : near) {
                    if (!hit(p, x, power * BURST_POWER, "5")) continue;
                    if (n == 0) stun(p, x, 16, true);
                    // As primeiras seguram. A ultima joga longe.
                    if (n < 5) gather(x, x.position());
                    else shove(x, x.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.8).add(0, .5, 0));
                }
            });
        }
    }

    /** Tecla 6: uma bala grande com cinco cobras em volta. Cada cobra acha alguem, morde, se enrola e aperta. */
    private void brood(ServerPlayer p, int age, double power) {
        if (age < BROOD_AT + 3) still(p);
        if (age == 0) {
            fx(p, Effect.MAW, BROOD_AT + 4, 0, Vec3.ZERO, Vec3.ZERO, -1);
            sound(p, p.position(), CombatSounds.SNAKE_HISS, 1.6f, 1.05f);
        }
        if (age != BROOD_AT) return;
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition(), end = clip(p, eye, eye.add(look.scale(BROOD_RANGE))).getLocation();
        CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, eye.add(look.scale(2.5)), look);
        bang(p, CombatSounds.GUN_HEAVY, 3, .88f);
        sound(p, p.position(), CombatSounds.SNAKE_RUSH, 2, 1);
        var met = ray(p, eye, end, 1);
        for (var e : met) if (hit(p, e, power * BROOD_POWER, "6")) gather(e, e.position());
        var bitten = new ArrayList<>(met);
        for (var e : around(p, met.isEmpty() ? end.subtract(0, 1, 0) : met.getFirst().position(), SNAKE_LEAP)) if (!bitten.contains(e)) bitten.add(e);
        int count = Math.min(SNAKES, bitten.size());
        fx(p, Effect.BROOD, 20, SNAKES - count, eye, end, -1);
        int hold = SQUEEZE_AT - BROOD_AT - BITE_AFTER;
        for (int i = 0; i < count; i++) {
            var e = bitten.get(i);
            int n = i;
            fx(p, Effect.COIL, SQUEEZE_AT - BROOD_AT + 10, i, eye, Bodies.box(e).getCenter(), e.getId());
            later(p, BITE_AFTER, () -> {
                if (!valid(p, e) || !hit(p, e, power * BITE_POWER, "6")) return;
                e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                e.hurtMarked = true;
                stun(p, e, e instanceof ServerPlayer ? 20 : hold + 4, false);
                sound(p, e.position(), CombatSounds.SNAKE_BITE, 1.2f, 1 + .05f * n);
            });
            later(p, SQUEEZE_AT - BROOD_AT + n, () -> {
                if (!valid(p, e)) return;
                fx(p, Effect.SQUEEZE, 16, n, Bodies.box(e).getCenter(), Vec3.ZERO, e.getId());
                sound(p, e.position(), CombatSounds.SNAKE_SQUEEZE, 1.6f, 1 + .04f * n);
                if (hit(p, e, power * SQUEEZE_POWER, "6")) shove(e, new Vec3(0, .34, 0));
            });
        }
    }

    /** Tecla 7: a Boiuna sobe enrolada nele, a cabeca abre em cima do ombro e vira canhao. O que ela dispara e ela mesma. */
    private void boiuna(ServerPlayer p, int age) {
        if (age < CANNON_AT + 5) still(p);
        if (age == 0) {
            fx(p, Effect.TOSS, 26, 0, p.position(), Vec3.ZERO, -1);
            sound(p, p.position(), CombatSounds.GUN_SPIN, 1.4f, .8f);
        }
        if (age == RISE_AT) {
            fx(p, Effect.SERPENT, CANNON_AT - RISE_AT, 0, p.position(), Vec3.ZERO, -1);
            sound(p, p.position(), CombatSounds.BOIUNA_RISE, 4, 1);
        }
        if (age == CHARGE_AT) sound(p, p.position(), CombatSounds.BOIUNA_CHARGE, 4, 1);
        if (age != CANNON_AT) return;
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        var wall = clip(p, eye, eye.add(look.scale(BOIUNA_RANGE)));
        Vec3 end = wall.getLocation().subtract(look.scale(wall.getType() == HitResult.Type.MISS ? 0 : 1.6));
        // Ela acaba no chao: e la que se enrola para o bote.
        Vec3 floor = clip(p, end, end.subtract(0, 14, 0)).getLocation();
        serpent = new Serpent(eye.add(look.scale(1.2)), floor.add(0, 1, 0), p.level().getGameTime());
        fx(p, Effect.CANNON, FLIGHT + 8, 0, serpent.from, serpent.to, -1);
        fx(p, Effect.JAWS, 60, 0, floor, look, -1);
        CombatFeedback.frame(p, CombatFeedback.Kind.DRAGON, eye.add(look.scale(3)), look);
        bang(p, CombatSounds.BOIUNA_FIRE, 5, 1);
    }

    /** Leva a cobra adiante. Ela segue mesmo que ele ja esteja fazendo outra coisa. */
    private void slither(ServerPlayer p, long now) {
        int t = (int) (now - serpent.start);
        if (t < 1) return;
        double power = power(p);
        Vec3 head = serpent.head(Math.min(t, FLIGHT)), floor = serpent.to.subtract(0, 1, 0);
        if (t <= FLIGHT) {
            for (var e : ray(p, serpent.head(t - 1), head, BOIUNA_WIDE)) if (!serpent.caught.contains(e) && hit(p, e, power * DRAG_POWER, "7")) {
                serpent.caught.add(e);
                stun(p, e, JAWS_AT - CANNON_AT - t + 4, true);
            }
        }
        if (t < JAWS_AT - CANNON_AT) for (var e : serpent.caught) {
            if (!valid(p, e) || Bodies.unshaken(e) || e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) continue;
            // Quem foi pego vai na boca dela ate o fim do caminho.
            Vec3 way = (t < FLIGHT ? serpent.head(t + 1.5) : floor.add(0, .3, 0)).subtract(e.position().add(0, e.getBbHeight() * .5, 0));
            e.setDeltaMovement(way.length() > 2.6 ? way.normalize().scale(2.6) : way.scale(.7));
            e.fallDistance = 0;
            e.hurtMarked = true;
        }
        if (t == FLIGHT) sound(p, floor, CombatSounds.SNAKE_COIL, 3, .7f);
        if (t < JAWS_AT - CANNON_AT) return;
        serpent = null;
        sound(p, floor, CombatSounds.BOIUNA_BITE, 5, 1);
        CombatFeedback.signature(p, CombatFeedback.Kind.DRAGON, floor.add(0, 1, 0), new Vec3(0, -1, 0));
        for (var e : around(p, floor, JAWS_RADIUS)) if (hit(p, e, power * JAWS_POWER, "7")) {
            shove(e, e.position().subtract(floor).multiply(1, 0, 1).normalize().scale(.5).add(0, .75, 0));
            stun(p, e, 20, true);
        }
    }

    // ================================================================ O TAMBOR

    private void reload(ServerPlayer p, long now) {
        begin(StyleService.current(p), RELOAD, now);
        limit = RELOAD_TICKS;
        fx(p, Effect.MAGS, 24, 0, Vec3.ZERO, Vec3.ZERO, -1);
        sound(p, p.position(), CombatSounds.MAG_OUT, 1, 1);
        sync(p);
    }

    private void reloading(ServerPlayer p, int age) {
        if (age == 6) sound(p, p.position(), CombatSounds.GUN_SPIN, .9f, 1);
        if (age == GLINT[awake ? 1 : 0][0] && combo == 0) sound(p, p.position(), CombatSounds.RELOAD_CUE, .9f, 1);
        if (age != LOADED_AT) return;
        rounds[0] = rounds[1] = ROUNDS;
        fx(p, Effect.LOADED, 14, 0, Vec3.ZERO, Vec3.ZERO, -1);
        sound(p, p.position(), CombatSounds.MAG_IN, 1.2f, 1);
        sync(p);
    }

    /** Clique no meio da recarga. Na hora do brilho ela acaba ali mesmo, e as proximas balas sao Presa. Fora da hora ele perde a chance. */
    private void rhythm(ServerPlayer p) {
        long now = p.level().getGameTime();
        int age = (int) (now - start);
        if (age < DEAF || combo != 0) return;
        int[] glint = GLINT[awake ? 1 : 0];
        if (age < glint[0] || age > glint[1]) {
            combo = 1;
            sound(p, p.position(), CombatSounds.GUN_EMPTY, 1, .8f);
            sync(p);
            return;
        }
        rounds[0] = rounds[1] = ROUNDS;
        rounds[2] = FANGS[awake ? 1 : 0];
        begin(StyleService.current(p), PERFECT, now);
        limit = 15;
        fx(p, Effect.LOADED, 20, 1, Vec3.ZERO, Vec3.ZERO, -1);
        sound(p, p.position(), CombatSounds.RELOAD_PERFECT, 1.5f, 1);
        sync(p);
    }

    private boolean empty() { return rounds[0] <= 0 && rounds[1] <= 0; }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 9) k.fx(p, Effect.SHED, IMPACT - 9, 0, p.position(), Vec3.ZERO, -1);
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 44, 0, p.position(), new Vec3(9, 0, 0), -1);
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            if (age == 69) sound(p, p.position(), CombatSounds.GUN_SPIN, 1, 1);
            if (age == 73) sound(p, p.position(), CombatSounds.SLIDE_RACK, 1.4f, .9f);
            return;
        }
        if (phase.equals("UPGRADING")) {
            if (age == 5) sound(p, p.position(), CombatSounds.GUN_SPIN, 1, 1);
            if (age == 21) ready(k, p);
            return;
        }
        double draw = timing(EnxadaAnimationTiming.transition(phase, mode)).draw();
        if (age == Math.round(Math.max(.1, draw) * 20)) sound(p, p.position(), CombatSounds.HOLSTER, 1.1f, 1.1f);
        if (phase.equals(StyleService.SIMPLE_DRAWING)) {
            if (age == 8) sound(p, p.position(), CombatSounds.GUN_SPIN, .9f, 1.1f);
        } else {
            if (age == 34) sound(p, p.position(), CombatSounds.GUN_SPIN, 1.1f, .95f);
            if (age == 50) ready(k, p);
        }
    }

    private static void ready(PistolasSkills k, ServerPlayer p) {
        k.fx(p, Effect.READY, 18, 0, p.position(), Vec3.ZERO, -1);
        sound(p, p.position(), CombatSounds.SLIDE_RACK, 1.4f, 1);
    }

    // ================================================================ O MOTOR

    private static PistolasSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new PistolasSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.action = k.queued = k.recoils = 0;
        k.answer = 0;
        k.soft = false;
        k.serpent = null;
        k.chains.clear();
        k.later.clear();
        k.marks.clear();
        k.coins.clear();
        k.rounds[0] = k.rounds[1] = ROUNDS;
        k.rounds[2] = 0;
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long now = p.level().getGameTime();
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        // O que esta de graca aparece pronto na HUD.
        if (answer >= now) ready[RICOCHET] = 0;
        if (again(p)) ready[RECOIL] = 0;
        return new Status(p.getUUID(), action, combo, start, ready, rounds.clone());
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher, of(p).snapshot(p)); }

    /** Manda um desenho para todos que veem o jogador. Vec3.ZERO em from quer dizer "siga o jogador". */
    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to, int target) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(kind, p.getId(), p.level().getGameTime(), Math.max(1, ticks), awake, n, from, to, target));
    }

    private static void sound(ServerPlayer p, Vec3 at, java.util.function.Supplier<SoundEvent> sound, float volume, float pitch) {
        CombatSounds.play(p, at, sound, volume, pitch);
    }

    private void later(ServerPlayer p, int ticks, Runnable run) { later.add(new Later(p.level().getGameTime() + ticks, run)); }

    /** Uma skill ocupa o corpo. Recarregar, atirar e cair nao contam: dali ele ainda pode guardar as armas ou se esquivar. */
    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && (k.action > 0 && k.action < BASIC && k.action != RECOIL || k.action == ANSWER);
    }

    /** Todo clique passa por aqui, entao e aqui que a recarga escuta o ritmo. */
    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        if (CombatConsumables.using(p)) return false;
        if (k.action == RELOAD && p.level().getGameTime() - k.start < LOADED_AT) {
            k.rhythm(p);
            return false;
        }
        return k.action == 0 || k.action == BASIC || k.action == LAND || k.action == RELOAD || k.action == PERFECT || k.action == COOL || k.open(p);
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) {
        return (landed || fliesAlone(action)) && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        k.action = 0;
        k.later.clear();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        boolean shot = action == BASIC;
        action = combo = 0;
        if (shot && empty()) reload(p, p.level().getGameTime());
        else sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.PISTOLAS) return;
        var k = of(p);
        if (key == RELEASE) {
            k.released = true;
            if (k.queued == UZI) k.queued = 0;
            return;
        }
        if (key != RELOAD && !enabled(s.mode(), key)) return;
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.PISTOLAS) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (key == RELOAD) {
            if (k.action == RELOAD) k.rhythm(p);
            else if ((k.action == 0 || k.action == LAND || k.action == COOL) && (k.rounds[0] < ROUNDS || k.rounds[1] < ROUNDS)) k.reload(p, now);
            return;
        }
        if (key == UZI) k.released = false;
        if (k.action != 0 && k.action != LAND && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        boolean second = key == RICOCHET && k.answer >= now, again = key == RECOIL && k.again(p);
        if (!second && !again) {
            if (now < ready(p, key) || key == RECOIL && p.getAbilities().flying) return;
            if (!Mastery.mayUse(p, StyleId.PISTOLAS, key)) return;
            if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
            Mastery.used(p, StyleId.PISTOLAS, key);
            p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        }
        CombatBuffer.clear(p);
        k.begin(s, second ? ANSWER : key, now);
        k.limit = second ? (k.awake ? 24 : 14) : TICKS[key][k.awake ? 1 : 0];
        if (second) k.answer = 0;
        if (key == RECOIL) k.combo = k.recoils = again ? k.recoils + 1 : 1;
        sync(p);
        k.advance(p, now);
    }

    private void begin(StyleState s, int key, long now) {
        action = key;
        start = now;
        last = -1;
        combo = repaid = queued = 0;
        landed = false;
        awake = s.mode() == StyleMode.AWAKENED;
    }

    static void basic(ServerPlayer p, StyleState s) {
        var k = of(p);
        if (!canBasic(p)) return;
        long now = p.level().getGameTime();
        if (k.empty()) {
            sound(p, p.position(), CombatSounds.GUN_EMPTY, 1, 1);
            k.reload(p, now);
            return;
        }
        k.begin(s, BASIC, now);
        // Uma arma vazia passa a vez para a outra.
        int want = s.combo();
        k.combo = k.rounds[0] <= 0 ? LEFT : k.rounds[1] <= 0 ? RIGHT : want;
        k.limit = RECOVERY[k.combo];
        sync(p);
        k.advance(p, now);
    }

    static void tick(ServerPlayer p, long now) {
        var k = of(p);
        if (k.action != 0 && (CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p))) {
            k.action = k.combo = 0;
            sync(p);
        }
        k.advance(p, now);
        if (k.queued != 0) {
            int key = k.queued;
            if (now > k.queuedUntil) k.queued = 0;
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                boolean let = k.released;
                input(p, key);
                if (key == UZI) k.released = let;
            }
        }
        for (var run : List.copyOf(k.later)) if (run.at <= now) {
            k.later.remove(run);
            run.run.run();
        }
        if (k.serpent != null) k.slither(p, now);
        // O tiro que o jogou para cima tambem amacia a queda, mesmo que no ar ele ja esteja atirando.
        if (k.soft) {
            p.fallDistance = 0;
            k.flew |= now - k.aloft > 1 && !p.onGround();
            if (k.action != RECOIL && now - k.aloft > 4 && k.grounded(p)) {
                k.soft = false;
                k.recoils = 0;
                sync(p);
            }
        }
        if (k.answer != 0 && k.answer < now) {
            k.answer = 0;
            sync(p);
        }
        k.marks.entrySet().removeIf(m -> m.getValue() < now || !valid(p, m.getKey()));
        k.chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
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
            case SHOT -> shot(p, age, power);
            case RICOCHET -> fan(p, age, power);
            case ANSWER -> answer(p, age, power);
            case UZI -> uzi(p, age, power);
            case COOL -> cool(p, age, power);
            case RECOIL -> recoil(p, age, power);
            case VIPERS -> vipers(p, age, power);
            case BROOD -> brood(p, age, power);
            case BOIUNA -> boiuna(p, age);
            case RELOAD -> reloading(p, age);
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

    /** Quem esta numa linha grossa, do mais perto ao mais longe. A linha ja deve acabar na parede. */
    private static List<LivingEntity> ray(ServerPlayer p, Vec3 from, Vec3 to, double radius) {
        var met = new ArrayList<>(Bodies.along(p, from, to, radius, e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            AABB box = Bodies.box(e).inflate(radius);
            return box.contains(from) || box.clip(from, to).isPresent();
        }));
        met.sort(Comparator.comparingDouble(e -> Bodies.box(e).getCenter().distanceToSqr(from)));
        return met;
    }

    /** Onde a linha entra no corpo. */
    private static Vec3 entry(LivingEntity e, Vec3 from, Vec3 to) {
        AABB box = Bodies.box(e);
        return box.contains(from) ? from : box.clip(from, to).or(() -> box.inflate(.32).clip(from, to)).orElse(box.getCenter());
    }

    /** Quem esta em volta de um ponto, sem parede no meio. */
    private static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius) { return around(p, center, radius, 3); }

    private static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius, double high) {
        return new ArrayList<>(Bodies.near(p, new AABB(center, center).inflate(radius, high, radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && Bodies.feet(e).subtract(center).horizontalDistance() <= radius + e.getBbWidth() / 2
                && clip(p, center.add(0, 1, 0), Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS));
    }

    /** Quem esta na frente, dentro de um cone. tight = cosseno da metade do angulo. */
    private static List<LivingEntity> cone(ServerPlayer p, double range, double tight) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        var all = new ArrayList<>(Bodies.near(p, new AABB(eye, eye).inflate(range), e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            Vec3 way = Bodies.box(e).getCenter().subtract(eye);
            return way.length() <= range + e.getBbWidth() / 2 && (way.length() < 1.6 || way.normalize().dot(look) >= tight) && clip(p, eye, Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS;
        }));
        return all;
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
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.pistolas_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "pistolas_" + id);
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
