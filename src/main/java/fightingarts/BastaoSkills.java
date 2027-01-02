package fightingarts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Bastao.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 *
 * O que so este estilo tem e a Crosta: o terceiro golpe bate no chao e arranca de la um anel do proprio bloco. Cada anel
 * segura um golpe, e com tres aneis a proxima skill gasta todos, sai Pesada e faz o que aquele chao faz (BastaoGround).
 */
public final class BastaoSkills {
    private static final Map<ServerPlayer, BastaoSkills> ACTIVE = new WeakHashMap<>();
    /** Quem esta com o escudo de blocos da tecla 6. Aliados tambem. */
    private static final Map<LivingEntity, Plates> PLATED = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_bastao_";
    private static int rocks;

    private int action, combo, limit;
    private long start, last = -1;
    private boolean awake, landed;
    private int repaid, queued;
    private long queuedUntil;
    private Vec3 aim = Vec3.ZERO;
    /** Quem este golpe ja acertou. Limpe com done.clear() quando a skill tem mais de um golpe. */
    private final Set<UUID> done = new HashSet<>();
    private final Map<LivingEntity, Chain> chains = new HashMap<>();

    // A Crosta.
    private int layers;
    private BlockState earth = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
    private long crust;
    private boolean heavy;
    private final Set<UUID> weighed = new HashSet<>();
    // O que continua depois da tecla.
    private Disc disc;
    private final List<Rock> flying = new ArrayList<>();
    private LivingEntity mark;
    private Vec3 spot = Vec3.ZERO, heading = new Vec3(0, 0, 1);
    private double high;
    private Map<BlockPos, BlockState> plan = Map.of();
    private long soft;

    private static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    /** O bastao fora da mao: vai de um ponto a outro, e cada chegada decide o proximo. */
    private static final class Disc {
        Vec3 at;
        long arrives;
        LivingEntity goal;
        int leg, left;
        final Set<LivingEntity> met = new LinkedHashSet<>();
        boolean heavy, awake, home;
    }

    /** Um bloco voando. small = placa do escudo, big = o ultimo da Pedreira. */
    private record Rock(int id, Vec3 from, Vec3 step, double radius, double power, String move, boolean big, BlockState block, LivingEntity goal, long born, int life) {}

    private static final class Plates {
        int left;
        final long until;
        final BlockState block;

        Plates(int left, long until, BlockState block) {
            this.left = left;
            this.until = until;
            this.block = block;
        }
    }

    private BastaoSkills() {}

    // ================================================================ A CROSTA

    /** Arranca aneis do chao daquele lugar. */
    private void take(ServerPlayer p, Vec3 near, int count) {
        var floor = floor(p, near, 1.8, 3);
        if (floor == null) return;
        long now = p.level().getGameTime();
        BlockPos pos = floor.getBlockPos();
        earth = BastaoGround.look(p.level(), pos, p.level().getBlockState(pos));
        crust = now + CRUST_LIFE;
        int before = layers;
        layers = Math.min(CRUST, layers + count);
        for (int i = before; i < layers; i++) fx(p, Effect.TAKE, 9, i + 1, floor.getLocation(), Vec3.ZERO);
        if (layers > before) {
            sound(p, floor.getLocation(), CombatSounds.CRUST_TAKE, 1, .92f + .08f * layers);
            if (layers == CRUST) sound(p, p.position(), CombatSounds.CRUST_LOCK, 1, 1);
        }
        sync(p);
    }

    /** Com tres aneis a skill que comeca agora gasta todos. */
    private void weigh(ServerPlayer p) {
        heavy = layers >= CRUST;
        weighed.clear();
        if (!heavy) return;
        layers = 0;
        fx(p, Effect.HEAVY, 16, 0, Vec3.ZERO, Vec3.ZERO);
        sound(p, p.position(), CombatSounds.CRUST_HEAVY, 1, 1);
    }

    /** O que aquele chao faz com quem apanha de uma skill Pesada. */
    private void ground(ServerPlayer p, LivingEntity e) {
        switch (BastaoGround.of(earth)) {
            case STONE, DEEP -> {
                shove(e, new Vec3(0, .22, 0));
                stun(p, e, 10, true);
            }
            case SOIL -> {
                for (var friend : friends(p, FRIENDS)) friend.heal(2);
            }
            case SAND -> {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false, true));
                slow(e, 50, 1);
            }
            case ICE -> {
                slow(e, 70, 3);
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), 180));
            }
            case WOOD -> SantoryuSkills.refundEnergy(p, 12);
            case FIRE -> e.igniteForSeconds(4);
        }
    }

    /** Cada anel segura um golpe, e cada placa do escudo tambem. Montado na coluna, quase nada passa. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void incoming(LivingIncomingDamageEvent event) {
        var e = event.getEntity();
        if (e.level().isClientSide || event.isCanceled() || event.getAmount() <= 0 || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR) && event.getSource().getEntity() == null) return;
        var plates = PLATED.get(e);
        long now = e.level().getGameTime();
        if (plates != null && now < plates.until && plates.left > 0 && event.getAmount() >= 1) {
            event.setAmount((float) (event.getAmount() * PLATE_HOLD));
            plates.left--;
            show(e, plates);
            CombatSounds.play(e, e.position(), CombatSounds.CRUST_BREAK, 1, 1.1f);
            return;
        }
        if (!(e instanceof ServerPlayer p)) return;
        var k = ACTIVE.get(p);
        if (k == null) return;
        if (k.action == COLUMN && now - k.start >= DRIVE_AT && now - k.start <= FALL_AT + 4) event.setAmount(event.getAmount() * .4f);
        else if (k.layers > 0 && event.getAmount() >= 1) {
            event.setAmount((float) (event.getAmount() * CRUST_HOLD));
            k.fx(p, Effect.BREAK, 16, k.layers, Vec3.ZERO, Vec3.ZERO);
            k.layers--;
            sound(p, p.position(), CombatSounds.CRUST_BREAK, 1, 1);
            sync(p);
        }
    }

    private static void show(LivingEntity e, Plates plates) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(e, new Fx(Effect.PLATES, e.getId(), e.level().getGameTime(), (int) Math.max(0, plates.until - e.level().getGameTime()), true, plates.left, Block.getId(plates.block), Vec3.ZERO, Vec3.ZERO));
    }

    private static List<ServerPlayer> friends(ServerPlayer p, double reach) {
        return p.level().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(reach), f -> f.isAlive() && !f.isSpectator() && (f == p || p.isAlliedTo(f)));
    }

    // ================================================================ AS SKILLS

    /** Combo do clique: um lado, o outro, e o terceiro no chao, que arranca um anel. */
    private void blow(ServerPlayer p, int age, double power) {
        if (age == BLOW_AT[combo] - 2) sound(p, p.position(), CombatSounds.STAFF_SWING, 1, combo == 3 ? .86f : .96f + combo * .05f);
        if (combo < 3 && age == 6) sound(p, p.position(), CombatSounds.STAFF_SPIN, 1, 1);
        if (age < BLOW_AT[combo] || age > BLOW_AT[combo] + 2) return;
        if (combo == 3 && age == BLOW_AT[3]) {
            Vec3 tip = p.position().add(flat(p).scale(2.9));
            var floor = floor(p, tip, 1.8, 2.5);
            if (floor != null) {
                fx(p, Effect.SLAM, 20, 0, floor.getLocation(), new Vec3(1.7, 0, 0));
                sound(p, floor.getLocation(), CombatSounds.STAFF_SLAM, 1, 1);
                take(p, tip, awake ? 2 : 1);
            }
        }
        var area = combo == 1 ? BasicArea.Blow.BASTAO_1 : combo == 2 ? BasicArea.Blow.BASTAO_2 : BasicArea.Blow.BASTAO_3;
        for (var e : BasicArea.reached(p, area, (age - BLOW_AT[combo] + 1) / 3.0, done)) {
            done.add(e.getUUID());
            hit(p, e, power * BLOW_POWER[combo], "basic");
        }
    }

    /** Tecla 1: finca o bastao e chuta girando em volta dele. Desperta, cada volta levanta um anel de colunas mais longe. */
    private void pole(ServerPlayer p, int age, double power) {
        int w = awake ? 1 : 0;
        still(p);
        if (age == 1) sound(p, p.position(), CombatSounds.STAFF_SWING, 1, .9f);
        if (age == POLE_PLANT) {
            fx(p, Effect.PLANT, 20, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), CombatSounds.POLE_PLANT, 1, 1);
        }
        for (int n = 0; n < POLE_AT[w].length; n++) {
            if (age != POLE_AT[w][n]) continue;
            boolean end = n == POLE_AT[w].length - 1;
            double r = POLE_RADIUS[w][n];
            done.clear();
            fx(p, Effect.KICK, 11, end ? 9 : n, p.position(), new Vec3(Math.min(r, 3.8), 0, 0));
            sound(p, p.position(), CombatSounds.POLE_KICK, 1, .92f + .06f * n);
            if (awake) {
                fx(p, Effect.PILLARS, end ? 26 : 17, n, p.position(), new Vec3(r - .8, 1.5 + .45 * n, 7 + 4 * n));
                sound(p, p.position(), CombatSounds.STONE_RISE, 1, 1.06f - .06f * n);
            }
            if (end) CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.position().add(0, 1.2, 0), flat(p));
            for (var e : around(p, p.position(), r)) {
                if (!hit(p, e, power * POLE_POWER[w][n], "1")) continue;
                Vec3 out = away(p, e);
                // Quem esta na roda gira junto: o empurrao e de lado, e so o coice joga longe.
                if (end) fling(e, out.scale(1.05).add(0, .38, 0));
                else {
                    gather(e, p.position().add(out.scale(2.3)));
                    shove(e, new Vec3(out.z, 0, -out.x).scale(.34));
                    if (n == 0) stun(p, e, 18, true);
                }
            }
            if (end && !p.isShiftKeyDown()) propel(p, flat(p).scale(.62).add(0, .36, 0));
        }
    }

    /** Tecla 2: o bastao sai da mao e quica no chao. O resto e com fly(). */
    private void skip(ServerPlayer p, int age) {
        if (age == 1) sound(p, p.position(), CombatSounds.STAFF_SPIN, 1, 1.1f);
        if (age != SKIP_AT) return;
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), hand = eye.add(0, -.5, 0).add(look.scale(.9));
        disc = new Disc();
        disc.awake = awake;
        disc.heavy = heavy;
        disc.left = awake ? SKIP_MOST : 1;
        disc.goal = seek(p, SKIP_REACH, .90);
        Vec3 far = disc.goal == null ? p.position().add(flat(p).scale(4.5)) : p.position().lerp(disc.goal.position(), .58);
        var floor = floor(p, far, 2.5, 7);
        send(p, hand, floor == null ? eye.add(look.scale(5)) : floor.getLocation().add(0, .15, 0), 0, 2.1);
        sound(p, p.position(), CombatSounds.STAFF_THROW, 1, 1);
        sync(p);
    }

    private void send(ServerPlayer p, Vec3 from, Vec3 to, int leg, double speed) {
        var wall = clip(p, from, to);
        if (leg != 2 && wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        int ticks = Math.clamp((int) Math.ceil(from.distanceTo(to) / speed), 2, 26);
        disc.at = to;
        disc.leg = leg;
        disc.arrives = p.level().getGameTime() + ticks;
        fx(p, Effect.SPAN, ticks, leg, from, to);
    }

    /** O bastao chegou: no chao, num corpo ou na mao. */
    private void arrive(ServerPlayer p, double power) {
        long now = p.level().getGameTime();
        Vec3 at = disc.at;
        if (disc.leg == 2) { caught(p, now); return; }
        if (disc.leg == 0) {
            fx(p, Effect.BOUNCE, 14, 0, at, Vec3.ZERO);
            sound(p, at, CombatSounds.STAFF_BOUNCE, 1, 1);
            if (disc.goal == null || !valid(p, disc.goal)) disc.goal = around(p, at, 5).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
            if (disc.goal != null) send(p, at, middle(disc.goal), 1, 1.9);
            else send(p, at, p.getEyePosition(), 2, 1.7);
            return;
        }
        var e = disc.goal;
        disc.goal = null;
        if (e != null && valid(p, e) && middle(e).distanceTo(at) < 3.2) {
            disc.met.add(e);
            disc.left--;
            fx(p, Effect.BOUNCE, 14, 1, middle(e), Vec3.ZERO);
            sound(p, at, CombatSounds.STAFF_BOUNCE, 1, 1.06f + .07f * disc.met.size());
            boolean keep = heavy;
            heavy = disc.heavy;
            if (hit(p, e, power * (disc.awake ? SKIP_MANY : SKIP_POWER), "2")) {
                if (disc.awake) {
                    // A terra sobe pela perna e segura ate o bastao voltar.
                    gather(e, e.position());
                    if (e.getMaxHealth() > 200) slow(e, 60, 3);
                    else stun(p, e, e instanceof ServerPlayer ? 26 : 70, false);
                    fx(p, Effect.PIN, 80, e.getId(), e.position(), new Vec3(e.getBbWidth(), e.getBbHeight(), 0));
                    sound(p, e.position(), CombatSounds.EARTH_GRAB, 1, 1);
                } else {
                    fling(e, new Vec3(0, .30, 0));
                    stun(p, e, 10, true);
                }
            }
            heavy = keep;
        }
        if (disc.left > 0) {
            Vec3 from = at;
            var next = around(p, at.add(0, -.8, 0), SKIP_HOP).stream().filter(x -> !disc.met.contains(x)).min(Comparator.comparingDouble(x -> x.distanceToSqr(from))).orElse(null);
            if (next != null) {
                disc.goal = next;
                send(p, at, middle(next), 1, 2.1);
                return;
            }
        }
        send(p, at, p.getEyePosition(), 2, 1.7);
    }

    private void caught(ServerPlayer p, long now) {
        boolean crush = disc.awake && !disc.met.isEmpty();
        disc.home = true;
        p.getPersistentData().putLong(PREFIX + SKIP, now + move(SKIP).cooldown());
        sound(p, p.position(), CombatSounds.STAFF_CATCH, 1, 1);
        if (action == 0 || action == SKIP) {
            action = CATCH;
            start = now;
            last = -1;
            combo = crush ? 1 : 0;
            limit = crush ? 17 : 11;
            awake = crush;
            if (!crush) disc = null;
        } else disc = null;
        sync(p);
    }

    /** Desperto: a ponta bate no chao e a terra fecha em quem ficou preso. */
    private void crush(ServerPlayer p, int age, double power) {
        if (disc == null || age != CRUSH_AT) return;
        var held = List.copyOf(disc.met);
        heavy = disc.heavy;
        awake = true;
        disc = null;
        fx(p, Effect.TAP, 12, 0, p.position().add(flat(p).scale(.7)), Vec3.ZERO);
        sound(p, p.position(), CombatSounds.STAFF_TAP, 1, .9f);
        if (!held.isEmpty()) CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, middle(held.getFirst()), new Vec3(0, -1, 0));
        for (var e : held) {
            if (!valid(p, e) || e.distanceTo(p) > 40) continue;
            fx(p, Effect.CRUSH, 20, e.getId(), e.position(), new Vec3(e.getBbWidth(), e.getBbHeight(), 0));
            sound(p, e.position(), CombatSounds.EARTH_CRUSH, 1, 1);
            if (hit(p, e, power * CRUSH_POWER, "2")) fling(e, new Vec3(0, .45, 0));
        }
        heavy = false;
    }

    /** Tecla 3: salta por cima do alvo com o bastao fechado e abre ele para baixo. Desperta, enterra, e a terra devolve. */
    private void pile(ServerPlayer p, int age, double power) {
        p.fallDistance = 0;
        if (age == 0) {
            mark = seek(p, PILE_REACH, .80);
            var floor = floor(p, p.position().add(flat(p).scale(4)), 3, 8);
            spot = mark != null ? mark.position() : floor == null ? p.position().add(flat(p).scale(3)) : floor.getLocation();
            sound(p, p.position(), CombatSounds.STAFF_CLOSE, 1, 1);
        }
        if (age < PILE_JUMP) still(p);
        if (age == PILE_JUMP) {
            fx(p, Effect.LAUNCH, 18, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), CombatSounds.LEAP, 1, 1.05f);
        }
        if (age >= PILE_JUMP && age < PILE_AT) {
            if (mark != null && valid(p, mark) && mark.distanceTo(p) < PILE_REACH + 4) spot = mark.position();
            Vec3 top = spot.add(0, (mark == null ? 1.6 : Math.min(mark.getBbHeight(), 4)) + PILE_RISE, 0);
            double k = ease((age + 1.0 - PILE_JUMP) / (PILE_TOP - PILE_JUMP));
            high = Math.max(high, top.y);
            Vec3 goal = new Vec3(top.x, high, top.z);
            if (age < PILE_TOP) {
                Vec3 left = goal.subtract(p.position());
                double n = PILE_TOP - age;
                carry(p, new Vec3(left.x / n, left.y / n * (1 + .35 * (1 - k)), left.z / n));
            } else carry(p, goal.subtract(p.position()).scale(.5));
        }
        if (age == PILE_AT - 1) sound(p, p.position(), CombatSounds.STAFF_OPEN, 1, .9f);
        if (age == PILE_AT) {
            var floor = floor(p, p.position(), .2, 12);
            Vec3 at = floor == null ? spot : floor.getLocation();
            spot = at;
            fx(p, Effect.PILE, 26, 0, at, p.position());
            sound(p, at, CombatSounds.PILE_HIT, 1, 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHOP_FINISH, at.add(0, .8, 0), new Vec3(0, -1, 0));
            take(p, at, 1);
            var near = around(p, at, PILE_RADIUS);
            for (var e : near) {
                boolean main = e == mark || e.position().subtract(at).horizontalDistance() < .9 + e.getBbWidth() / 2;
                if (!hit(p, e, power * (main ? PILE_POWER[awake ? 1 : 0] : PILE_SIDE), "3")) continue;
                if (main) {
                    gather(e, at);
                    if (awake) {
                        stun(p, e, 15, false);
                        fx(p, Effect.SINK, PILE_ERUPT - PILE_AT, e.getId(), e.position(), Vec3.ZERO);
                    } else stun(p, e, 26, false);
                } else {
                    fling(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(awake ? .1 : .42).add(0, .26, 0));
                    stun(p, e, 12, true);
                }
            }
            if (awake) sound(p, at, CombatSounds.PILE_UNDER, 1, 1);
        }
        if (age > PILE_AT && age < (awake ? PILE_ERUPT : PILE_AT + 4)) carry(p, new Vec3(0, (high - p.getY()) * .5, 0));
        if (!awake && age == PILE_AT + 5) propel(p, flat(p).scale(.16).add(0, .22, 0));
        if (awake && age == PILE_ERUPT) {
            fx(p, Effect.ERUPT, 34, 0, spot, new Vec3(ERUPT_RADIUS, 0, 0));
            sound(p, spot, CombatSounds.ERUPT, 1, 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, spot.add(0, 1, 0), new Vec3(0, 1, 0));
            for (var e : around(p, spot, ERUPT_RADIUS)) {
                if (!hit(p, e, power * 2.1, "3b")) continue;
                fling(e, e.position().subtract(spot).multiply(1, 0, 1).scale(.05).add(0, .92, 0));
                stun(p, e, 16, true);
            }
            propel(p, flat(p).scale(-.30).add(0, .62, 0));
        }
        soft = p.level().getGameTime() + 60;
    }

    /** Tecla 5: cada pancada no chao faz um bloco pular, e o bastao rebate. O sexto e o grande. */
    private void quarry(ServerPlayer p, int age) {
        for (int n = 0; n < QUARRY_AT.length; n++) {
            boolean big = n == QUARRY_AT.length - 1;
            if (age == QUARRY_AT[n] - POP) {
                Vec3 feet = p.position().add(flat(p).scale(1.5)).add(side(p).scale(n % 2 == 0 ? .5 : -.5));
                var floor = floor(p, feet, 1.5, 3);
                earth = layers > 0 || heavy ? earth : BastaoGround.under(p.level(), feet);
                fx(p, Effect.POP, POP, big ? 1 : 0, floor == null ? feet : floor.getLocation(), Vec3.ZERO);
                sound(p, feet, big ? CombatSounds.BOULDER_POP : CombatSounds.BLOCK_POP, 1, .94f + .04f * n);
                if (n == 0 || big) sound(p, p.position(), CombatSounds.STAFF_TAP, 1, 1);
            }
            if (age != QUARRY_AT[n]) continue;
            Vec3 look = p.getLookAngle(), from = p.getEyePosition().add(0, -.45, 0).add(look.scale(1.5));
            if (clip(p, p.getEyePosition(), from).getType() != HitResult.Type.MISS) from = p.getEyePosition();
            hurl(p, from, look.scale(ROCK_SPEED * (big ? .9 : 1)), big ? BOULDER_RADIUS : ROCK_RADIUS, big ? BOULDER_POWER : ROCK_POWER, "5", big, null, (int) (ROCK_RANGE / ROCK_SPEED));
            sound(p, p.position(), CombatSounds.BLOCK_BAT, 1, big ? .8f : 1);
            if (big) CombatFeedback.frame(p, CombatFeedback.Kind.CHARGE, from.add(look), look);
        }
    }

    private void hurl(ServerPlayer p, Vec3 from, Vec3 step, double radius, double power, String move, boolean big, LivingEntity goal, int life) {
        var rock = new Rock(++rocks, from, step, radius, power * (heavy ? HEAVY : 1), move, big, earth, goal, p.level().getGameTime(), life);
        flying.add(rock);
        fx(p, Effect.ROCK, life, rock.id * 4 + (big ? 2 : goal != null ? 1 : 0), from, from.add(step.scale(life)));
    }

    /** Tecla 6: o que sobe depende de para onde ele olha. Agachado, o escudo. Olhando para baixo, a torre. Senao, o paredao. */
    private void build(ServerPlayer p, int age, double power) {
        long now = p.level().getGameTime();
        if (combo == SHIELD) {
            if (age == 1) sound(p, p.position(), CombatSounds.STAFF_SPIN, 1, .95f);
            if (age != SHIELD_AT) return;
            fx(p, Effect.TAP, 14, 1, p.position().add(flat(p).scale(.7)), Vec3.ZERO);
            sound(p, p.position(), CombatSounds.SHIELD_UP, 1, 1);
            for (var friend : friends(p, FRIENDS)) {
                var plates = new Plates(friend == p ? PLATES : PLATES_FRIEND, now + PLATES_LIFE, earth);
                PLATED.put(friend, plates);
                show(friend, plates);
            }
            return;
        }
        if (combo == WALL) {
            if (age < WALL_AT + 3) still(p);
            if (age == WALL_AT) {
                plan = wall(p);
                raise(p, RISE, WALL_HIGH);
                CombatFeedback.frame(p, CombatFeedback.Kind.CHOP, spot.add(0, 1, 0), new Vec3(0, -1, 0));
                sound(p, spot, CombatSounds.WALL_RISE, 1, 1);
                for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(spot, spot).inflate(5, 4, 5), x -> valid(p, x) && !BasicArea.spared(p, x))) {
                    Vec3 to = e.position().subtract(spot);
                    if (Math.abs(to.dot(heading)) > 1.5 + e.getBbWidth() / 2 || Math.abs(to.dot(new Vec3(heading.z, 0, -heading.x))) > WALL_WIDE + 1) continue;
                    if (hit(p, e, power * WALL_POWER, "6")) fling(e, heading.scale(1.05).add(0, .42, 0));
                }
            }
            if (age == WALL_AT + RISE) settle(p, now);
            return;
        }
        // A torre leva quem estiver em cima junto.
        if (age == 1) sound(p, p.position(), CombatSounds.STAFF_TAP, 1, .9f);
        if (age < TOWER_AT) still(p);
        if (age == TOWER_AT) {
            plan = tower(p);
            if (high < 2) { end(p); return; }
            raise(p, (int) high, (int) high);
            sound(p, spot, CombatSounds.TOWER_RISE, 1, 1);
        }
        int up = age - TOWER_AT;
        if (up >= 0 && up < high) for (var e : riders(p)) {
            double want = spot.y + up + 1;
            e.fallDistance = 0;
            if (e.getY() < want - 2.4) e.teleportTo(e.getX(), want, e.getZ());
            Vec3 in = spot.subtract(e.position()).multiply(1, 0, 1).scale(e == p ? .25 : .1);
            e.setDeltaMovement(in.x, 1 + Math.clamp((want - 1 - e.getY()) * .3, -.3, .5), in.z);
            e.hasImpulse = e.hurtMarked = true;
        }
        if (up == (int) high) {
            for (var e : riders(p)) {
                if (e.getY() < spot.y + high) e.teleportTo(e.getX(), spot.y + high + .05, e.getZ());
                e.setDeltaMovement(0, .06, 0);
                e.hurtMarked = true;
            }
            settle(p, now);
        }
        soft = now + 100;
    }

    private List<LivingEntity> riders(ServerPlayer p) {
        return p.level().getEntitiesOfClass(LivingEntity.class, new AABB(spot, spot).inflate(1.35, 0, 1.35).expandTowards(0, high + 2, 0), e -> e == p || e.isAlive() && !e.isSpectator() && !Bodies.unshaken(e));
    }

    /** Manda o desenho da obra subindo. */
    private void raise(ServerPlayer p, int ticks, int tall) {
        var cells = List.copyOf(plan.keySet());
        int[] blocks = cells.stream().mapToInt(c -> Block.getId(plan.get(c))).toArray();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Work(p.level().getGameTime(), ticks, false, tall, cells, blocks));
        fx(p, Effect.WORK, ticks + 14, combo, spot, heading);
    }

    private void settle(ServerPlayer p, long now) {
        BastaoWorks.build(p, plan, now + BUILD_LIFE);
        plan = Map.of();
    }

    /** O paredao a tres blocos, com a escada do lado do lutador. */
    private Map<BlockPos, BlockState> wall(ServerPlayer p) {
        Direction face = Direction.fromYRot(p.getYRot()), right = face.getClockWise();
        heading = Vec3.atLowerCornerOf(face.getNormal());
        BlockPos middle = p.blockPosition().relative(face, 3);
        var kind = BastaoGround.of(earth);
        var out = new LinkedHashMap<BlockPos, BlockState>();
        int level = base(p, middle, p.blockPosition().getY());
        spot = new Vec3(middle.getX() + .5, level, middle.getZ() + .5);
        for (int i = -WALL_WIDE; i <= WALL_WIDE; i++) {
            BlockPos foot = middle.relative(right, i);
            for (int y = base(p, foot, level); y < level + WALL_HIGH; y++) put(p, out, foot.atY(y), kind.brick(foot.atY(y)));
            // A escada: cada coluna um degrau mais alta, do lado de ca.
            int tall = i + WALL_WIDE;
            if (tall >= WALL_HIGH) continue;
            BlockPos near = foot.relative(face.getOpposite());
            for (int y = base(p, near, level); y < level + tall; y++) put(p, out, near.atY(y), kind.brick(near.atY(y)));
            put(p, out, near.atY(level + tall), kind.step(right));
        }
        return out;
    }

    /** Tres por tres debaixo dos pes, ate onde o ceu deixa. */
    private Map<BlockPos, BlockState> tower(ServerPlayer p) {
        BlockPos foot = p.blockPosition();
        int level = base(p, foot, foot.getY());
        spot = new Vec3(foot.getX() + .5, level, foot.getZ() + .5);
        heading = flat(p);
        high = TOWER_HIGH;
        for (int i = 0; i < 9; i++) {
            Vec3 at = new Vec3(p.getX() + (i % 3 - 1) * .3, level + 1.8, p.getZ() + (i / 3 - 1) * .3);
            var roof = clip(p, at, at.add(0, TOWER_HIGH + .2, 0));
            if (roof.getType() != HitResult.Type.MISS) high = Math.min(high, Math.floor(roof.getLocation().y - at.y));
        }
        var kind = BastaoGround.of(earth);
        var out = new LinkedHashMap<BlockPos, BlockState>();
        for (int y = 0; y < high; y++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos pos = new BlockPos(foot.getX() + x, level + y, foot.getZ() + z);
            put(p, out, pos, kind.brick(pos));
        }
        return out;
    }

    private static void put(ServerPlayer p, Map<BlockPos, BlockState> out, BlockPos pos, BlockState s) { if (BastaoWorks.free(p, pos)) out.put(pos.immutable(), s); }

    /** A altura do chao nessa coluna, perto de y. */
    private static int base(ServerPlayer p, BlockPos column, int y) {
        int at = y;
        for (int i = 0; i < 4 && !solid(p, column.atY(at - 1)); i++) at--;
        for (int i = 0; i < 3 && solid(p, column.atY(at)); i++) at++;
        return at;
    }

    private static boolean solid(ServerPlayer p, BlockPos pos) {
        BlockState s = p.level().getBlockState(pos);
        return !s.getCollisionShape(p.level(), pos).isEmpty();
    }

    /** Apertar 6 de novo com o escudo ligado: as placas que sobraram voam nos inimigos mais perto. */
    private void release(ServerPlayer p, Plates plates) {
        int n = plates.left;
        plates.left = 0;
        show(p, plates);
        PLATED.remove(p);
        earth = plates.block;
        heavy = false;
        awake = true;
        var foes = around(p, p.position(), 10);
        foes.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        sound(p, p.position(), CombatSounds.SHIELD_FIRE, 1, 1);
        for (int i = 0; i < n; i++) {
            double w = i * Math.TAU / n;
            Vec3 from = p.position().add(Math.cos(w) * 1.3, 1.1, Math.sin(w) * 1.3);
            var goal = foes.isEmpty() ? null : foes.get(i % foes.size());
            Vec3 dir = goal == null ? new Vec3(Math.cos(w), .05, Math.sin(w)) : middle(goal).subtract(from).normalize();
            hurl(p, from, dir.scale(1.2), .9, PLATE_POWER, "6", false, goal, 12);
        }
    }

    /** Tecla 7: o bastao cresce, leva ele la para cima e tomba na linha que ele escolher. */
    private void column(ServerPlayer p, int age, double power) {
        p.fallDistance = 0;
        long now = p.level().getGameTime();
        soft = now + 60;
        if (age < DRIVE_AT) still(p);
        if (age == 1) {
            fx(p, Effect.GATHER, DRIVE_AT + 2, 0, p.position(), new Vec3(6, 0, 0));
            sound(p, p.position(), CombatSounds.HELIX, 1, .8f);
        }
        if (age == DRIVE_AT) {
            spot = p.position();
            heading = flat(p);
            high = COLUMN_HIGH;
            for (int i = 0; i < 5; i++) {
                Vec3 at = spot.add(i == 1 ? .5 : i == 2 ? -.5 : 0, 1.9, i == 3 ? .5 : i == 4 ? -.5 : 0);
                var roof = clip(p, at, at.add(0, COLUMN_HIGH + .5, 0));
                if (roof.getType() != HitResult.Type.MISS) high = Math.min(high, roof.getLocation().y - at.y - .4);
            }
            high = Math.max(3, high);
            fx(p, Effect.COLUMN, 90, 0, spot, new Vec3(high, 0, 0));
            sound(p, spot, CombatSounds.COLUMN_GROW, 2, 1);
            CombatFeedback.frame(p, CombatFeedback.Kind.CHOP, spot, new Vec3(0, -1, 0));
            for (var e : around(p, spot, 3.2)) if (hit(p, e, power * .5, "7a")) fling(e, away(p, e).scale(.5).add(0, .5, 0));
        }
        if (age >= DRIVE_AT && age < FALL_AT) {
            Vec3 now_ = riding(age), next = riding(age + 1);
            carry(p, next.subtract(now_).add(now_.subtract(p.position()).scale(.22)));
        }
        if (age == GROW_TO) sound(p, p.position(), CombatSounds.CRUST_LOCK, 1, .8f);
        if (age < AIM_TO) heading = flat(p);
        if (age == AIM_TO) {
            fx(p, Effect.TOPPLE, FALL_AT - AIM_TO, 0, spot, heading.scale(high));
            sound(p, spot.add(heading.scale(high * .5)), CombatSounds.COLUMN_FALL, 2, 1);
        }
        if (age != FALL_AT) return;
        Vec3 tip = spot.add(heading.scale(high));
        fx(p, Effect.FALLEN, 46, 0, spot, tip);
        sound(p, tip, CombatSounds.COLUMN_HIT, 3, 1);
        CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), new Vec3(0, -1, 0));
        propel(p, Vec3.ZERO);
        Vec3 across = new Vec3(heading.z, 0, -heading.x);
        var box = new AABB(spot, tip).inflate(COLUMN_TIP + 1, 4, COLUMN_TIP + 1);
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, box, e -> valid(p, e) && !BasicArea.spared(p, e))) {
            Vec3 to = e.position().subtract(spot);
            double along = to.dot(heading), wide = Math.abs(to.dot(across)) - e.getBbWidth() / 2;
            boolean line = along > -1 && along < high + 1.5 && wide < COLUMN_WIDE, end = e.position().subtract(tip).horizontalDistance() < COLUMN_TIP + e.getBbWidth() / 2;
            if (!line && !end || !hit(p, e, power * COLUMN_POWER, "7")) continue;
            fling(e, across.scale(to.dot(across) >= 0 ? .55 : -.55).add(heading.scale(.25)).add(0, .62, 0));
            stun(p, e, 24, true);
        }
    }

    /** Onde o lutador esta em cada tick, em cima da coluna. */
    private Vec3 riding(double age) {
        if (age <= AIM_TO) return spot.add(0, high * ease((age - GROW_FROM) / (double) (GROW_TO - GROW_FROM)), 0);
        double k = Math.clamp((age - AIM_TO) / (FALL_AT - AIM_TO), 0, 1), w = Math.PI / 2 * k * k * (1.25 - .25 * k);
        return spot.add(heading.scale(high * Math.sin(w))).add(0, high * Math.cos(w) + .1, 0);
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (age == 1) k.earth = BastaoGround.under(p.level(), p.position());
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 7) sound(p, p.position(), CombatSounds.STAFF_CLOSE, 1, 1);
            if (age == 16) {
                sound(p, p.position(), CombatSounds.STAFF_TAP, 1, 1.3f);
                k.fx(p, Effect.TAP, 14, 0, p.position().add(flat(p).scale(.8)), Vec3.ZERO);
            }
            if (age == 30) k.fx(p, Effect.GATHER, IMPACT - 30, 1, p.position(), new Vec3(7, 0, 0));
            if (age == 50) sound(p, p.position(), CombatSounds.STAFF_OPEN, 2, .9f);
            if (age == IMPACT) {
                k.fx(p, Effect.AWAKEN, 50, 0, p.position(), new Vec3(8, 0, 0));
                CombatFeedback.signature(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), new Vec3(0, -1, 0));
                k.layers = 2;
                k.take(p, p.position(), 1);
            }
            if (age == 78) sound(p, p.position(), CombatSounds.STAFF_SPIN, 1, 1);
            return;
        }
        boolean fresh = phase.equals(StyleService.SIMPLE_DRAWING), up = phase.equals("UPGRADING");
        if (fresh) {
            if (age == 8) sound(p, p.position(), CombatSounds.STAFF_OPEN, 1, 1);
            if (age == 9) k.fx(p, Effect.READY, 14, 0, p.position(), Vec3.ZERO);
        } else if (up) {
            if (age == 4) sound(p, p.position(), CombatSounds.STAFF_SPIN, 1, 1);
            if (age == 17) k.stake(p);
        } else if (phase.equals("SHEATHING")) {
            if (age == (mode == StyleMode.SIMPLE ? 7 : 15)) sound(p, p.position(), CombatSounds.STAFF_CLOSE, 1, 1);
        } else {
            if (age == 13) sound(p, p.position(), CombatSounds.STAFF_TOSS, 1, 1);
            if (age == 26) sound(p, p.position(), CombatSounds.STAFF_CLICK, 1, 1);
            if (age == 29) sound(p, p.position(), CombatSounds.STAFF_OPEN, 1, 1.05f);
            if (age == 30) k.fx(p, Effect.READY, 14, 0, p.position(), Vec3.ZERO);
            if (age == 32) sound(p, p.position(), CombatSounds.STAFF_SPIN, 1, 1);
            if (age == 44) k.stake(p);
        }
    }

    private void stake(ServerPlayer p) {
        fx(p, Effect.TAP, 16, 1, p.position().add(side(p).scale(.75)).add(flat(p).scale(.3)), Vec3.ZERO);
        sound(p, p.position(), CombatSounds.STAFF_TAP, 1, 1);
    }

    // ================================================================ O MOTOR

    private static BastaoSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new BastaoSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.action = k.queued = k.layers = 0;
        k.disc = null;
        k.flying.clear();
        k.chains.clear();
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, ready, layers, BastaoGround.id(earth), crust, disc != null && !disc.home);
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher, of(p).snapshot(p)); }

    /** Manda um desenho para todos que veem o jogador. Vec3.ZERO em from quer dizer "siga o jogador". */
    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(kind, p.getId(), p.level().getGameTime(), ticks, awake, n, BastaoGround.id(earth), from, to));
    }

    private static void sound(ServerPlayer p, Vec3 at, java.util.function.Supplier<SoundEvent> sound, float volume, float pitch) {
        CombatSounds.play(p, at, sound, volume, pitch);
    }

    static boolean busy(ServerPlayer p) {
        var k = ACTIVE.get(p);
        return k != null && (k.action > 0 && k.action < BASIC || k.action == DIVE || k.disc != null);
    }

    static boolean canBasic(ServerPlayer p) {
        var k = of(p);
        return !CombatConsumables.using(p) && (k.disc == null || k.disc.home) && (k.action == 0 || k.action == LEAP || k.action == BASIC || k.action == DIVE_LAND || k.open(p));
    }

    /** A skill atual pode virar outra. */
    private boolean open(ServerPlayer p) {
        return (landed || fliesAlone(action)) && p.level().getGameTime() - start >= leaveAt(action, combo, awake);
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        k.action = k.layers = 0;
        k.disc = null;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        action = combo = 0;
        heavy = false;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.BASTAO || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.BASTAO) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        var plates = PLATED.get(p);
        if (key == BUILD && k.action == 0 && plates != null && plates.left > 0 && now < plates.until && p.isShiftKeyDown()) {
            k.release(p, plates);
            return;
        }
        // Planando, da para jogar o bastao ou descer de estaca.
        boolean air = k.action == LEAP && now - k.start > 7 && (key == SKIP || key == PILE || key == QUARRY);
        if (k.disc != null || k.action != 0 && k.action != DIVE_LAND && !air && !k.open(p)) {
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
        if (!Mastery.mayUse(p, StyleId.BASTAO, key)) return;
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        Mastery.used(p, StyleId.BASTAO, key);
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        if (key == POLE || key == SKIP || key == PILE || key == QUARRY || key == COLUMN) k.weigh(p);
        if (key == BUILD) {
            k.combo = p.isShiftKeyDown() ? SHIELD : p.getXRot() > 42 && p.onGround() ? TOWER : WALL;
            if (k.layers == 0) k.earth = BastaoGround.under(p.level(), p.position());
        } else if (k.layers == 0 && !k.heavy) k.earth = BastaoGround.under(p.level(), p.position());
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = TICKS[key][k.awake ? 1 : 0];
        if (leap != null) {
            if (p.isFallFlying()) p.stopFallFlying();
            p.setOnGround(false);
            propel(p, leap.velocity());
            p.fallDistance = 0;
            k.fx(p, Effect.LAUNCH, 18, 0, p.position(), leap.velocity());
            sound(p, p.position(), CombatSounds.VAULT, 1, 1);
        }
        sync(p);
        k.advance(p, now);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        action = key;
        start = now;
        last = -1;
        combo = repaid = queued = 0;
        landed = heavy = false;
        high = -1e9;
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
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                input(p, key);
            }
        }
        if (k.disc != null && !k.disc.home && now >= k.disc.arrives) k.arrive(p, power(p));
        if (k.disc != null && k.disc.home && k.action != CATCH) k.disc = null;
        if (k.layers > 0 && now > k.crust) {
            k.layers = 0;
            sync(p);
        }
        if (now < k.soft) p.fallDistance = 0;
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
            case POLE -> pole(p, age, power);
            case SKIP -> skip(p, age);
            case PILE -> pile(p, age, power);
            case QUARRY -> quarry(p, age);
            case BUILD -> build(p, age, power);
            case COLUMN -> column(p, age, power);
            case CATCH -> crush(p, age, power);
            case LEAP -> {
                p.fallDistance = 0;
                if (age > 14 && age % 9 == 0 && p.getDeltaMovement().y < 0) sound(p, p.position(), CombatSounds.HELIX, 1, 1);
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
        sound(p, p.position(), CombatSounds.STAFF_SLAM, 1, .9f);
        take(p, p.position().add(flat(p)), awake ? 2 : 1);
        for (var e : around(p, p.position(), DIVE_RADIUS)) if (hit(p, e, power * DIVE_POWER, "dive")) {
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 15;
        sync(p);
    }

    /** Leva os blocos voando adiante. Um corpo ou uma parede para cada um, e o estouro pega quem esta perto. */
    private void fly(ServerPlayer p) {
        long now = p.level().getGameTime();
        for (var rock : List.copyOf(flying)) {
            int age = (int) (now - rock.born);
            if (age <= 0) continue;
            Vec3 a = rock.from.add(rock.step.scale(age - 1)), b = a.add(rock.step);
            if (age > rock.life || !p.level().hasChunkAt(BlockPos.containing(b))) { flying.remove(rock); continue; }
            BlockHitResult wall = clip(p, a, b);
            Vec3 stop = wall.getLocation();
            double girth = rock.big ? 1.1 : .55;
            var met = line(p, a, stop, girth).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(a))).orElse(null);
            if (met == null && wall.getType() == HitResult.Type.MISS) continue;
            flying.remove(rock);
            burst(p, rock, met == null ? stop : a.lerp(stop, Math.clamp((middle(met).subtract(a)).dot(rock.step.normalize()) / Math.max(.1, a.distanceTo(stop)), 0, 1)));
        }
    }

    private void burst(ServerPlayer p, Rock rock, Vec3 at) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(Effect.BURST, p.getId(), p.level().getGameTime(), rock.big ? 26 : 16, true, rock.id * 4 + (rock.big ? 2 : 0), Block.getId(rock.block), at, new Vec3(rock.radius, 0, 0)));
        sound(p, at, rock.big ? CombatSounds.BOULDER_BURST : CombatSounds.BLOCK_BURST, 1, rock.big ? 1 : .95f + p.getRandom().nextFloat() * .1f);
        if (rock.big) CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, at, rock.step.normalize());
        Vec3 way = rock.step.multiply(1, 0, 1).normalize();
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(rock.radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && e.getBoundingBox().inflate(rock.radius * .6).contains(at))) {
            if (!hit(p, e, power(p) * rock.power, rock.move)) continue;
            if (rock.big) {
                fling(e, way.scale(.95).add(0, .45, 0));
                stun(p, e, 16, true);
            } else {
                // O alvo fica onde esta, senao os proximos erram.
                e.setDeltaMovement(Vec3.ZERO);
                shove(e, way.scale(.06).add(0, .05, 0));
                slow(e, 14, 1);
            }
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

    private static Vec3 flat(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }

    private static Vec3 side(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot() + 90); }

    private static Vec3 middle(LivingEntity e) { return Bodies.box(e).getCenter(); }

    private static Vec3 away(ServerPlayer p, LivingEntity e) {
        Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1);
        return d.lengthSqr() < 1e-4 ? flat(p) : d.normalize();
    }

    /** O chao perto de um ponto, ou null. */
    private static BlockHitResult floor(ServerPlayer p, Vec3 at, double up, double down) {
        var hit = clip(p, at.add(0, up, 0), at.add(0, -down, 0));
        return hit.getType() == HitResult.Type.MISS || hit.getDirection() != Direction.UP ? null : hit;
    }

    /** O inimigo mais perto da mira. narrow = cosseno do maior angulo aceito. */
    private static LivingEntity seek(ServerPlayer p, double reach, double narrow) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        LivingEntity best = null;
        double least = 1e9;
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), e -> valid(p, e) && !BasicArea.spared(p, e))) {
            Vec3 to = middle(e).subtract(eye);
            double far = to.length(), cos = to.normalize().dot(look), loose = Math.min(narrow, 1 - e.getBbWidth() * .6 / Math.max(1, far));
            if (far > reach + e.getBbWidth() || cos < loose || clip(p, eye, middle(e)).getType() != HitResult.Type.MISS) continue;
            double score = (1 - cos) * 30 + far * .35;
            if (score < least) { least = score; best = e; }
        }
        return best;
    }

    /** Leva o jogador pelo ar: a velocidade deste tick, sem gravidade. */
    private static void carry(ServerPlayer p, Vec3 step) {
        p.fallDistance = 0;
        propel(p, step);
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

    /** Joga para longe: esquece o empurrao do dano, senao os dois se somam e o corpo some no ceu. */
    private static void fling(LivingEntity e, Vec3 push) {
        if (e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1) e.setDeltaMovement(Vec3.ZERO);
        shove(e, push);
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
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.bastao_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    private boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        // "3" e "3b" sao duas batidas da mesma tecla: uma nao enfraquece a outra.
        String move = id.length() == 2 ? id.substring(0, 1) : id;
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (heavy && skill && !id.equals("5")) damage *= HEAVY;
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(move) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "bastao_" + id);
        int old = e.invulnerableTime, energy = SantoryuSkills.energy(p);
        e.invulnerableTime = 0;
        if (!SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, skill, List.of(weapon))) {
            e.invulnerableTime = old;
            return false;
        }
        // Um grupo de inimigos nao paga a skill inteira de volta.
        if (skill && ++repaid > REPAID_BLOWS) SantoryuSkills.spendEnergy(p, Math.max(0, SantoryuSkills.energy(p) - energy));
        landed = true;
        if (heavy && skill && weighed.add(e.getUUID())) ground(p, e);
        if (chain != null) {
            if (skill) chain.moves.add(move);
            chain.until = p.level().getGameTime() + CHAIN_TICKS;
        }
        return true;
    }

    /** Os testes enchem a Crosta sem ter que bater no chao tres vezes. */
    static void fill(ServerPlayer p) {
        var k = of(p);
        k.layers = CRUST - 1;
        k.take(p, p.position(), 1);
    }

    static int plates(LivingEntity e) {
        var plates = PLATED.get(e);
        return plates == null || e.level().getGameTime() >= plates.until ? 0 : plates.left;
    }

    /** O que os testes olham. */
    static Status peek(ServerPlayer p) { return of(p).snapshot(p); }
}
