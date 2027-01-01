package fightingarts;

import fightingarts.FloweryTricks.Ground;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import static fightingarts.Flowery.*;

/**
 * A Fonte Escura, o segundo despertar do Flowery: ja desperto, ele enche a segunda barra e aperta V outra vez. Num raio de 24 blocos a luta vira uma luta por turnos. Na vez dele os inimigos
 * ficam dentro de uma caixa e so podem desviar, e cada tecla solta um padrao la dentro. Na vez deles a caixa abre, todo mundo
 * luta, e quem bater na fonte consegue fechar. Bicho que cairia na caixa vira recruta. O dono volta uma vez se morrer.
 */
public final class FloweryFountain {
    public static final double RADIUS = 24;
    /** Tempos em ticks: a vez dele, a vez deles, o respiro antes da primeira, e quantas vezes ele joga. */
    public static final int HIS_TICKS = 200, FREE_TICKS = 140, FIRST_TICKS = 40, ROUNDS = 6;
    /** Quantos golpes fecham a fonte, e quantos recrutas cabem no vaso. */
    public static final int SEAL = 12, RECRUITS = 6;
    public static final int HIS = 1, FREE = 2, CLOSED = 3;
    private static final int MOST = 12, TURN_ENERGY = 80, GAP = 10;
    private static final String SAVED = "fightingarts_flowery_recruits", OWNER = "fightingarts_recruit", HEART = "fightingarts_flowery_heart";
    private static final Map<UUID, FloweryFountain> OPEN = new HashMap<>();
    private static final Map<LivingEntity, FloweryFountain> BOXED = new HashMap<>();

    private final ServerPlayer owner;
    private final ServerLevel level;
    private final Vec3 at;
    private final long opened;
    private final Interaction heart;
    private final List<LivingEntity> captives = new ArrayList<>();
    private final List<Mob> recruits = new ArrayList<>();
    private final List<Play> plays = new ArrayList<>();
    private final Map<UUID, Long> punches = new HashMap<>();
    private final long[] ready = new long[8];
    private int phase = FREE, round, seal = SEAL, length = FIRST_TICKS;
    private long since, next;
    private boolean revived;
    private Ground box;

    /** Um padrao solto na caixa. */
    private static final class Play {
        final int key;
        final long seed, start;
        final Ground box;
        final Set<String> done = new HashSet<>();
        final int[] repaid = new int[1];

        Play(int key, long seed, long start, Ground box) {
            this.key = key;
            this.seed = seed;
            this.start = start;
            this.box = box;
        }
    }

    private FloweryFountain(ServerPlayer owner, Vec3 at) {
        this.owner = owner;
        this.at = at;
        level = owner.serverLevel();
        opened = since = level.getGameTime();
        heart = EntityType.INTERACTION.create(level);
        var tag = new CompoundTag();
        tag.putFloat("width", 3.2f);
        tag.putFloat("height", 5);
        tag.putBoolean("response", true);
        heart.load(tag);
        heart.setPos(at);
        heart.addTag(HEART);
        level.addFreshEntity(heart);
    }

    // ---------------------------------------------------------------- abrir e fechar
    static FloweryFountain of(LivingEntity p) { return p == null ? null : OPEN.get(p.getUUID()); }

    static boolean open(ServerPlayer p, Vec3 spot) {
        if (OPEN.containsKey(p.getUUID())) return false;
        var f = new FloweryFountain(p, spot);
        OPEN.put(p.getUUID(), f);
        PaperProps.sound(p, spot, SoundEvents.END_PORTAL_SPAWN, .8f, 1.3f);
        PaperProps.sound(p, spot, SoundEvents.WARDEN_EMERGE, .8f, 1.5f);
        f.unpack();
        f.sync();
        return true;
    }

    /** Onde ela nasce: na diagonal da frente, para ele ver a fonte e a caixa ao mesmo tempo. Com parede, tenta mais perto. */
    static Vec3 spot(ServerPlayer p) {
        for (double[] way : new double[][]{{38, 7}, {-38, 7}, {38, 4}, {-38, 4}, {180, 4}, {0, 3}, {180, 2.4}}) {
            Vec3 at = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + (float) way[0]).scale(way[1]));
            at = new Vec3(at.x, FloweryTricks.floor(p.serverLevel(), p.position(), at.x, at.z), at.z);
            if (Math.abs(at.y - p.getY()) < 2.1 && p.serverLevel().noCollision(new AABB(at, at).inflate(.3, 0, .3).expandTowards(0, 2, 0).move(0, .1, 0))) return at;
        }
        return p.position();
    }

    /** O estilo saiu, o tempo acabou ou fecharam a fonte. */
    static void close(ServerPlayer p) {
        var f = OPEN.remove(p.getUUID());
        if (f == null) return;
        f.free();
        f.pack();
        f.plays.clear();
        f.heart.discard();
        f.phase = CLOSED;
        f.since = f.level.getGameTime();
        f.length = 30;
        f.sync();
        PaperProps.sound(p, f.at, SoundEvents.BEACON_DEACTIVATE, 1.4f, .6f);
        PaperProps.sound(p, f.at, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1, .8f);
    }

    private void over() {
        close(owner);
        StyleService.finishFlowery(owner);
    }

    /** Conta para o cliente que tipo de vez e agora. */
    static int turn(LivingEntity p) { var f = of(p); return f == null ? 0 : f.phase; }

    // ---------------------------------------------------------------- quem entra na caixa
    /** So quem luta: jogadores que ele pode ferir e bichos que brigam. Ovelha nao vira alvo. */
    private boolean wanted(LivingEntity e) {
        if (e == null || e.isRemoved() || e.level() != level || !CombatTargets.valid(owner, e) || BasicArea.spared(owner, e) || e.isPassenger()) return false;
        if (e.position().subtract(at).horizontalDistance() > RADIUS || Math.abs(e.getY() - at.y) > 12 || MatterDomain.restricted(e)) return false;
        return e instanceof Player || e instanceof Enemy || e instanceof Mob m && m.getTarget() != null || e.getLastHurtByMob() == owner;
    }

    private List<LivingEntity> foes() {
        var all = level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RADIUS, 12, RADIUS), this::wanted);
        all.sort(Comparator.comparingDouble(e -> e.distanceToSqr(owner)));
        return all.size() > MOST ? new ArrayList<>(all.subList(0, MOST)) : all;
    }

    static boolean boxed(LivingEntity e) { return !BOXED.isEmpty() && e != null && BOXED.containsKey(e); }

    /** Este bicho luta pelo atacante. */
    static boolean ally(LivingEntity attacker, LivingEntity e) {
        return e instanceof Mob && !OPEN.isEmpty() && e.getPersistentData().hasUUID(OWNER) && attacker != null && e.getPersistentData().getUUID(OWNER).equals(attacker.getUUID());
    }

    private static UUID master(Entity e) { return e instanceof Mob && e.getPersistentData().hasUUID(OWNER) ? e.getPersistentData().getUUID(OWNER) : null; }

    /** O lugar mais liso perto do meio deles, com espaco do lado da fonte. */
    private Ground ground(List<LivingEntity> foes) {
        for (var e : foes) if (Bodies.unshaken(e)) return new Ground(level, new Vec3(e.getX(), FloweryTricks.floor(level, e.position(), e.getX(), e.getZ()), e.getZ()));
        Vec3 sum = Vec3.ZERO;
        for (var e : foes) sum = sum.add(e.position());
        sum = sum.scale(1.0 / foes.size());
        Ground best = null;
        double least = Double.MAX_VALUE;
        Vec3 ahead = Vec3.directionFromRotation(0, owner.getYRot()), side = new Vec3(-ahead.z, 0, ahead.x);
        for (int x = -12; x <= 12; x += 3) for (int z = -12; z <= 12; z += 3) {
            Vec3 m = new Vec3(Math.floor(sum.x + x) + .5, 0, Math.floor(sum.z + z) + .5);
            m = new Vec3(m.x, FloweryTricks.floor(level, sum, m.x, m.z), m.z);
            var g = new Ground(level, m);
            double near = m.subtract(at).horizontalDistance(), his = m.subtract(owner.position()).horizontalDistance();
            double score = g.rough() * 8 + Math.hypot(x, z) * .12 + Math.max(0, 8.5 - near) + Math.max(0, 8 - his) * .9 + (m.subtract(owner.position()).dot(ahead) < 2 ? 1.5 : 0) + Math.abs(m.subtract(owner.position()).dot(side)) * .16 + Math.max(0, near + 5 - RADIUS);
            if (score < least) { least = score; best = g; }
        }
        return best;
    }

    private void capture() {
        var foes = foes();
        if (foes.isEmpty()) return;
        box = ground(foes);
        int i = 0;
        for (var e : foes) {
            captives.add(e);
            BOXED.put(e, this);
            e.stopRiding();
            e.ejectPassengers();
            if (Bodies.unshaken(e)) continue;
            double w = i++ * 2.39996, r = foes.size() == 1 ? 0 : 1.1 + 1.9 * Math.sqrt((double) i / foes.size());
            Vec3 to = box.place(Math.cos(w) * r, .05, Math.sin(w) * r);
            level.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + 1, e.getZ(), 8, .3, .5, .3, .02);
            e.setDeltaMovement(Vec3.ZERO);
            if (e instanceof ServerPlayer p) p.connection.teleport(to.x, to.y, to.z, p.getYRot(), p.getXRot());
            else e.teleportTo(to.x, to.y, to.z);
            e.fallDistance = 0;
            if (e instanceof Mob m) still(m, true);
        }
        turn(HIS, HIS_TICKS);
        round++;
        next = since + 12;
        SantoryuSkills.refundEnergy(owner, TURN_ENERGY);
        PaperProps.sound(owner, box.middle, SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, .7f);
        PaperProps.sound(owner, box.middle, SoundEvents.IRON_TRAPDOOR_CLOSE, 1.2f, .7f);
        for (var e : captives) if (e instanceof ServerPlayer p) p.displayClientMessage(Component.translatable("message.fightingarts.flowery.dodge"), true);
    }

    /** Dentro da caixa quem manda no passo do bicho e a caixa: ele so foge. */
    private static void still(Mob m, boolean on) {
        for (var flag : new Goal.Flag[]{Goal.Flag.MOVE, Goal.Flag.JUMP}) {
            m.goalSelector.setControlFlag(flag, !on);
        }
        m.getNavigation().stop();
    }

    private void free() {
        for (var e : captives) {
            BOXED.remove(e);
            if (e instanceof Mob m && !m.isRemoved()) still(m, false);
        }
        captives.clear();
        box = null;
    }

    private void turn(int phase, int length) {
        this.phase = phase;
        this.length = length;
        since = level.getGameTime();
        sync();
    }

    // ---------------------------------------------------------------- a tecla na vez dele
    /** Solta um padrao. Devolve true quando a tecla era daqui, mesmo que nao tenha dado. */
    static boolean trick(ServerPlayer p, int key) {
        var f = of(p);
        if (f == null || f.phase != HIS || key < 1 || key > 7) return false;
        long now = f.level.getGameTime();
        if (now < f.next || now < f.ready[key] || now - f.since > HIS_TICKS - 8 || !SantoryuSkills.spendEnergy(p, FloweryTricks.COST[key])) return true;
        f.next = now + GAP;
        f.ready[key] = now + FloweryTricks.WAIT[key];
        var play = new Play(key, p.getRandom().nextInt(1 << 20), now + 2, f.box);
        f.plays.add(play);
        f.cast(play, now);
        return true;
    }

    private void cast(Play play, long now) {
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 128, new Fx(Effect.TRICK, owner.getId(), play.start, FloweryTricks.LENGTH[play.key] + 8, true, play.key, play.box.middle, new Vec3(play.seed, 0, 0)));
        FlowerySkills.conduct(owner, play.key);
        PaperProps.sound(owner, owner.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .8f, .8f + .06f * play.key);
        PaperProps.sound(owner, play.box.middle, SoundEvents.NOTE_BLOCK_BELL.value(), 1, (float) Math.pow(2, (new int[]{0, 0, 2, 4, 5, 7, 9, 12}[play.key] - 6) / 12.0));
        // A vez nao acaba com um padrao no meio.
        length = (int) Math.max(length, play.start - since + FloweryTricks.LENGTH[play.key]);
        sync();
    }

    private void run(Play play, int t) {
        if (t < 0) return;
        cue(play, t);
        var live = FloweryTricks.live(play.key, play.seed, t);
        if (live.isEmpty()) return;
        for (var e : List.copyOf(captives)) {
            if (!e.isAlive() || e.isRemoved()) continue;
            double x = e.getX() - play.box.middle.x, z = e.getZ() - play.box.middle.z, above = e.getY() - play.box.at(x, z);
            for (var d : live) {
                if (!d.touches(x, z, e.getBbWidth() / 2, above) || !play.done.add(d.wave() + ":" + e.getId())) continue;
                boolean blast = d.wave() == 99;
                boolean hurt = FlowerySkills.hit(owner, e, blast ? FloweryTricks.BLAST : FloweryTricks.POWER[play.key], "box", play.repaid);
                PacketDistributor.sendToPlayersNear(level, null, e.getX(), e.getY(), e.getZ(), 64, new Fx(Effect.STUNG, owner.getId(), level.getGameTime(), 14, true, play.key, e.getBoundingBox().getCenter(), new Vec3(hurt ? 1 : 0, 0, 0)));
                PaperProps.sound(owner, e.position(), SoundEvents.PLAYER_ATTACK_CRIT, .8f, 1.2f);
                if (hurt && !Bodies.unshaken(e)) e.setDeltaMovement(e.getDeltaMovement().multiply(.3, 1, .3));
                if (blast && hurt) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false));
            }
        }
    }

    /** Os sons de cada onda. */
    private void cue(Play play, int t) {
        Vec3 m = play.box.middle;
        switch (play.key) {
            case 1 -> { for (int i = 0; i < FloweryTricks.LANE_AT.length; i++) if (t == FloweryTricks.LANE_AT[i]) PaperProps.sound(owner, m, SoundEvents.BREEZE_SHOOT, .7f, .9f + .07f * i); }
            case 2 -> { for (int a : FloweryTricks.STALK_AT) if (t == a) PaperProps.sound(owner, m, SoundEvents.BAMBOO_WOOD_HIT, 1.4f, .7f); }
            case 3 -> { if (t >= FloweryTricks.SWEEP_AT[0] && t < 62 && t % 5 == 0) PaperProps.sound(owner, m, SoundEvents.SWEET_BERRY_BUSH_BREAK, .9f, .6f + .004f * t); }
            case 4 -> { if (t % 5 == 0 && t < 48) PaperProps.sound(owner, m, SoundEvents.TRIDENT_THROW.value(), .5f, 1.7f); }
            case 5 -> { if (t >= 12 && t < 50 && t % 4 == 0) PaperProps.sound(owner, m, SoundEvents.AMETHYST_BLOCK_CHIME, .8f, 1 + .01f * t); }
            case 6 -> { for (int a : FloweryTricks.PUNCH_AT) if (t == a) { PaperProps.sound(owner, m, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 1); } }
            default -> {
                for (int i = 0; i < 7; i++) if (t == FloweryTricks.RING_AT + i * FloweryTricks.RING_STEP) PaperProps.sound(owner, m, SoundEvents.NOTE_BLOCK_BELL.value(), 1.2f, (float) Math.pow(2, (new int[]{0, 2, 4, 5, 7, 9, 11}[i] - 5) / 12.0));
                if (t == FloweryTricks.BLAST_AT - 18) PaperProps.sound(owner, m, SoundEvents.BEACON_ACTIVATE, 1.4f, 1.6f);
                if (t == FloweryTricks.BLAST_AT) {
                    PaperProps.sound(owner, m, SoundEvents.TOTEM_USE, 1, 1.2f);
                    PaperProps.sound(owner, m, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.5f, .7f);
                    CombatFeedback.signature(owner, CombatFeedback.Kind.CROSS, m.add(0, 1.2, 0), new Vec3(1, 0, 0));
                }
            }
        }
    }

    /** Sair do servidor guarda os recrutas antes de o jogador ser salvo. */
    @SubscribeEvent
    public static void logout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) close(p);
    }

    // ---------------------------------------------------------------- relogio
    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (OPEN.isEmpty()) return;
        for (var f : List.copyOf(OPEN.values())) f.tick();
    }

    private void tick() {
        long now = level.getGameTime(), age = now - since;
        if (owner.isRemoved() || !owner.isAlive() || owner.level() != level || owner.position().subtract(at).horizontalDistance() > RADIUS + 16) { over(); return; }
        if (age % 20 == 0) sync();
        plays.removeIf(play -> now - play.start > FloweryTricks.LENGTH[play.key]);
        for (var play : List.copyOf(plays)) run(play, (int) (now - play.start));
        if (phase == HIS) {
            captives.removeIf(e -> {
                if (e.isAlive() && !e.isRemoved() && e.level() == level && CombatTargets.valid(owner, e)) return false;
                BOXED.remove(e);
                return true;
            });
            for (var e : captives) hold(e, now);
            if (age >= length || captives.isEmpty() && plays.isEmpty()) {
                boolean nobody = captives.isEmpty();
                free();
                PaperProps.sound(owner, at, SoundEvents.IRON_TRAPDOOR_OPEN, 1.2f, .8f);
                turn(FREE, nobody ? 60 : FREE_TICKS);
            }
        } else if (age >= length) {
            if (round >= ROUNDS) { over(); return; }
            if (now % 5 == 0 && !FlowerySkills.busy(owner)) capture();
        }
        army(now);
    }

    /** Ninguem sai da caixa. Bicho foge para um canto novo de tempos em tempos. */
    private void hold(LivingEntity e, long now) {
        if (Bodies.unshaken(e)) return;
        double side = FloweryTricks.HALF - e.getBbWidth() / 2 - .05, x = e.getX() - box.middle.x, z = e.getZ() - box.middle.z;
        double cx = Math.clamp(x, -side, side), cz = Math.clamp(z, -side, side), low = box.at(cx, cz);
        boolean out = Math.abs(cx - x) > .01 || Math.abs(cz - z) > .01, high = e.getY() > low + 4 || e.getY() < low - 2.5;
        if (e instanceof ServerPlayer p) {
            // O cliente ja segura o jogador. Aqui so quem escapou mesmo.
            if (Math.abs(cx - x) > .7 || Math.abs(cz - z) > .7 || high) p.connection.teleport(box.middle.x + cx, high ? low + .05 : p.getY(), box.middle.z + cz, p.getYRot(), p.getXRot());
            if (p.isFallFlying()) p.stopFallFlying();
        } else if (out || high) e.setPos(box.middle.x + cx, high ? low + .05 : e.getY(), box.middle.z + cz);
        e.fallDistance = 0;
        if (e instanceof Creeper c) c.setSwellDir(-1);
        if (e instanceof Mob m && !m.isNoAi()) {
            // O jogo religa os passos do bicho a cada cinco ticks, entao isto repete.
            still(m, true);
            int i = (int) ((now + e.getId() * 7L) / 16) + e.getId() * 31;
            Vec3 to = box.place((FloweryTricks.chance(opened, i) - .5) * 2 * (side - .4), 0, (FloweryTricks.chance(opened, i + 5000) - .5) * 2 * (side - .4));
            m.getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.15);
        }
    }

    // ---------------------------------------------------------------- bater na fonte
    /** Alguem bateu perto da fonte olhando para ela. Vale qualquer golpe de qualquer estilo. */
    static void punch(ServerPlayer p) {
        for (var f : OPEN.values()) {
            if (p == f.owner || p.level() != f.level || boxed(p) || p.isAlliedTo(f.owner)) continue;
            Vec3 to = f.at.subtract(p.position()).multiply(1, 0, 1);
            if (to.length() < 5 && Math.abs(p.getY() - f.at.y) < 4 && (to.length() < 1.4 || to.normalize().dot(p.getLookAngle().multiply(1, 0, 1).normalize()) > .6)) { f.crack(p); return; }
        }
    }

    private void crack(ServerPlayer p) {
        long now = level.getGameTime();
        if (phase != FREE || round == 0 || now < punches.getOrDefault(p.getUUID(), 0L)) return;
        punches.put(p.getUUID(), now + 7);
        seal--;
        Vec3 hit = at.add(0, 1.3, 0).add(p.position().subtract(at).multiply(1, 0, 1).normalize().scale(1.4));
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 64, new Fx(Effect.STUNG, owner.getId(), now, 14, true, 0, hit, new Vec3(1, 0, 0)));
        PaperProps.sound(owner, at, SoundEvents.GLASS_BREAK, 1, .7f + .05f * (SEAL - seal));
        sync();
        if (seal > 0) return;
        PaperProps.sound(owner, at, SoundEvents.SHIELD_BREAK, 1.2f, .7f);
        owner.displayClientMessage(Component.translatable("message.fightingarts.flowery.sealed", p.getDisplayName()), true);
        SantoryuSkills.spendEnergy(owner, SantoryuSkills.energy(owner));
        over();
        SantoryuSkills.stun(owner, 50);
    }

    /** So para testes: um golpe de outra pessoa na fonte deste dono. */
    static void debugCrack(ServerPlayer p) {
        var f = of(p);
        if (f == null) return;
        if (f.phase != FREE) { f.free(); f.round = Math.max(1, f.round); f.turn(FREE, FREE_TICKS); }
        f.punches.clear();
        f.crack(p);
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof Interaction) || !event.getTarget().getTags().contains(HEART)) return;
        event.setCanceled(true);
        if (event.getEntity() instanceof ServerPlayer p) punch(p);
    }

    /** Se o servidor caiu com uma fonte aberta, o que sobrou dela some ao carregar. */
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        var e = event.getEntity();
        if (event.getLevel().isClientSide) return;
        if (event.loadedFromDisk() && (e.getTags().contains(HEART) || master(e) != null)) { event.setCanceled(true); return; }
        if (!event.loadedFromDisk() && e instanceof Projectile shot && shot.getOwner() instanceof LivingEntity from && boxed(from)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void blink(EntityTeleportEvent.EnderEntity event) { if (boxed(event.getEntityLiving())) event.setCanceled(true); }

    // ---------------------------------------------------------------- recrutas
    private boolean recruitable(LivingEntity e) {
        return e instanceof Mob m && !(e instanceof PaperEntity) && !Bodies.unshaken(e) && e.getMaxHealth() <= 120 && recruits.size() < RECRUITS && !owner.isCrouching()
                && m.getPassengers().isEmpty() && !e.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES);
    }

    private void recruit(Mob m) {
        BOXED.remove(m);
        captives.remove(m);
        still(m, false);
        m.setHealth(m.getMaxHealth());
        enlist(m);
        double w = recruits.size() * 1.05 + 2;
        Vec3 to = at.add(Math.cos(w) * 3.4, 0, Math.sin(w) * 3.4);
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 96, new Fx(Effect.RECRUIT, m.getId(), level.getGameTime(), 30, true, recruits.size() - 1, m.position(), to));
        m.teleportTo(to.x, FloweryTricks.floor(level, at, to.x, to.z) + .05, to.z);
        PaperProps.sound(owner, to, SoundEvents.PLAYER_LEVELUP, .8f, 1.5f);
        PaperProps.sound(owner, to, SoundEvents.CAVE_VINES_PICK_BERRIES, 1, 1.2f);
        owner.displayClientMessage(Component.translatable("message.fightingarts.flowery.recruit", m.getDisplayName(), recruits.size(), RECRUITS), true);
        sync();
    }

    private void enlist(Mob m) {
        m.getPersistentData().putUUID(OWNER, owner.getUUID());
        m.setTarget(null);
        m.setLastHurtByMob(null);
        m.clearFire();
        m.removeAllEffects();
        m.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 300, 0, false, false));
        m.setPersistenceRequired();
        recruits.add(m);
    }

    private void army(long now) {
        if (recruits.removeIf(m -> !m.isAlive() || m.isRemoved())) sync();
        if (now % 10 != 0) return;
        for (int i = 0; i < recruits.size(); i++) {
            var m = recruits.get(i);
            m.clearFire();
            if (phase == HIS && box != null) {
                // Na vez dele os recrutas ficam em volta da caixa, olhando.
                m.setTarget(null);
                double w = i * Math.TAU / Math.max(1, recruits.size()) + now * .004;
                Vec3 to = box.place(Math.cos(w) * 7, 0, Math.sin(w) * 7);
                if (m.distanceToSqr(to) > 4) m.getNavigation().moveTo(to.x, to.y, to.z, 1.3);
                else {
                    m.getLookControl().setLookAt(box.middle);
                    if (m.onGround() && m.getRandom().nextInt(4) == 0) m.getJumpControl().jump();
                }
                continue;
            }
            var old = m.getTarget();
            if (old != null && wanted(old)) continue;
            LivingEntity best = null;
            double least = RADIUS * RADIUS;
            for (var e : foes()) { double far = e.distanceToSqr(m); if (far < least) { least = far; best = e; } }
            m.setTarget(best);
            if (best == null && m.distanceToSqr(owner) > 49) m.getNavigation().moveTo(owner, 1.2);
        }
    }

    /** Os recrutas guardados no vaso saem com a fonte. */
    private void unpack() {
        var list = owner.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList(SAVED, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && recruits.size() < RECRUITS; i++) {
            double w = i * 1.05 + 2;
            Vec3 to = at.add(Math.cos(w) * 3.4, 0, Math.sin(w) * 3.4);
            Entity e = EntityType.loadEntityRecursive(list.getCompound(i).copy(), level, x -> x);
            if (!(e instanceof Mob m)) continue;
            m.setUUID(UUID.randomUUID());
            m.moveTo(to.x, FloweryTricks.floor(level, at, to.x, to.z) + .05, to.z, owner.getYRot(), 0);
            m.setHealth(m.getMaxHealth());
            enlist(m);
            level.addFreshEntity(m);
            PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 96, new Fx(Effect.RECRUIT, m.getId(), level.getGameTime() + 6 + i * 3, 30, true, i, at.add(0, 1, 0), to));
        }
    }

    private void pack() {
        var list = new ListTag();
        for (var m : recruits) {
            if (!m.isAlive() || m.isRemoved()) continue;
            m.getPersistentData().remove(OWNER);
            m.setTarget(null);
            m.removeAllEffects();
            var tag = new CompoundTag();
            if (m.save(tag)) {
                for (String gone : new String[]{"UUID", "Passengers", "leash", "Brain"}) tag.remove(gone);
                list.add(tag);
            }
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, m.getX(), m.getY() + 1, m.getZ(), 14, .3, .6, .3, .02);
            m.discard();
        }
        recruits.clear();
        var keep = owner.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        keep.put(SAVED, list);
        owner.getPersistentData().put(Player.PERSISTED_NBT_TAG, keep);
    }

    @SubscribeEvent
    public static void aim(LivingChangeTargetEvent event) {
        UUID mine = master(event.getEntity());
        if (mine == null) return;
        var to = event.getNewAboutToBeSetTarget();
        if (to != null && (to.getUUID().equals(mine) || mine.equals(master(to)))) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void incoming(LivingIncomingDamageEvent event) {
        if (OPEN.isEmpty() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var from = event.getSource().getEntity();
        // Quem esta na caixa so desvia.
        if (from instanceof LivingEntity l && boxed(l)) { event.setCanceled(true); return; }
        UUID hisMaster = master(from), mine = master(event.getEntity());
        if (hisMaster != null) {
            if (event.getEntity().getUUID().equals(hisMaster) || hisMaster.equals(mine)) { event.setCanceled(true); return; }
            event.setAmount(event.getAmount() * 1.5f);
        }
        if (mine != null) {
            if (from != null && from.getUUID().equals(mine)) { event.setCanceled(true); return; }
            event.setAmount(event.getAmount() * .6f);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void death(LivingDeathEvent event) {
        if (OPEN.isEmpty() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        var e = event.getEntity();
        if (e instanceof ServerPlayer p) {
            var f = of(p);
            if (f == null || f.revived) return;
            event.setCanceled(true);
            f.again(p);
            return;
        }
        var f = BOXED.get(e);
        if (f == null || !f.recruitable(e)) return;
        event.setCanceled(true);
        f.recruit((Mob) e);
    }

    /** A luta nao acaba na primeira derrota: ele volta do lado da fonte. */
    private void again(ServerPlayer p) {
        revived = true;
        p.setHealth(p.getMaxHealth() * .6f);
        p.clearFire();
        p.removeEffect(MobEffects.POISON);
        p.removeEffect(MobEffects.WITHER);
        p.fallDistance = 0;
        Vec3 to = at.add(p.position().subtract(at).multiply(1, 0, 1).normalize().scale(2.6));
        p.connection.teleport(to.x, FloweryTricks.floor(level, at, to.x, to.z) + .05, to.z, p.getYRot(), p.getXRot());
        FlowerySkills.shelter(p, 50);
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 128, new Fx(Effect.AGAIN, p.getId(), level.getGameTime(), 44, true, 0, to, Vec3.ZERO));
        PaperProps.sound(p, to, SoundEvents.TOTEM_USE, 1, 1.5f);
        PaperProps.sound(p, to, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2f, 1.6f);
        p.displayClientMessage(Component.translatable("message.fightingarts.flowery.again"), true);
        sync();
    }

    // ---------------------------------------------------------------- rede
    public static Consumer<State> state = s -> {};

    /**
     * Tudo que o cliente precisa para desenhar a fonte.
     * @param phase HIS, FREE ou CLOSED, desde since, por length ticks @param round quantas vezes ele ja jogou
     * @param captives quem esta na caixa @param recruits quem luta por ele @param revived ja gastou a volta
     */
    public record State(UUID owner, int actor, int phase, int round, int seal, boolean revived, long opened, long since, int length, Vec3 at, Vec3 box, int[] captives, int[] recruits, long[] ready) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "flowery_fountain"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of((b, s) -> {
            b.writeUUID(s.owner);
            b.writeInt(s.actor);
            b.writeByte(s.phase);
            b.writeByte(s.round);
            b.writeByte(s.seal);
            b.writeBoolean(s.revived);
            b.writeLong(s.opened);
            b.writeLong(s.since);
            b.writeVarInt(s.length);
            b.writeVec3(s.at);
            b.writeVec3(s.box);
            b.writeVarIntArray(s.captives);
            b.writeVarIntArray(s.recruits);
            b.writeLongArray(s.ready);
        }, b -> new State(b.readUUID(), b.readInt(), b.readByte(), b.readByte(), b.readByte(), b.readBoolean(), b.readLong(), b.readLong(), b.readVarInt(), b.readVec3(), b.readVec3(), b.readVarIntArray(), b.readVarIntArray(), b.readLongArray(null, 8)));
        public Type<State> type() { return TYPE; }
    }

    private State snapshot() {
        return new State(owner.getUUID(), owner.getId(), phase, round, seal, revived, opened, since, length, at, box == null ? at : box.middle,
                captives.stream().mapToInt(Entity::getId).toArray(), recruits.stream().mapToInt(Entity::getId).toArray(), ready.clone());
    }

    private void sync() {
        var s = snapshot();
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 128, s);
        if (owner.level() != level || owner.distanceToSqr(at) > 128 * 128) PacketDistributor.sendToPlayer(owner, s);
    }

    static void register(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToClient(State.TYPE, State.CODEC, (v, ctx) -> ctx.enqueueWork(() -> state.accept(v)));
    }

    /** O que os testes olham. */
    static State peek(ServerPlayer p) { var f = of(p); return f == null ? null : f.snapshot(); }

    static void forget(ServerPlayer p) {
        var keep = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        keep.remove(SAVED);
    }
}
