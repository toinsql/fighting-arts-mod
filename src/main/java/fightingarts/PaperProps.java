package fightingarts;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import static fightingarts.Flowery.*;

/** O que o Flowery deixa no mundo, seja ele jogador ou criatura: petalas nos alvos, paredes, dubles e o sol do palco. So no servidor. */
public final class PaperProps {
    private static final class Mark {
        LivingEntity owner;
        int count;
        long until;
    }

    /** Uma parede inteira. */
    static final class Wall {
        final LivingEntity owner;
        final List<PaperEntity> pieces = new ArrayList<>();
        final Vec3 base, look;
        final boolean awake;
        final long until;
        /** Quem ja levou a queda de uma parede deste mesmo lance. */
        final Set<UUID> crushed;
        final Map<LivingEntity, Integer> stuck = new WeakHashMap<>();
        long fall = -1;
        boolean hole;

        Wall(LivingEntity owner, Vec3 base, Vec3 look, boolean awake, long until, Set<UUID> crushed) {
            this.owner = owner;
            this.base = base;
            this.look = look;
            this.awake = awake;
            this.until = until;
            this.crushed = crushed;
        }

        boolean standing() { return fall < 0; }

        float yaw() { return (float) Math.toDegrees(Math.atan2(-look.x, look.z)); }
    }

    private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();
    private static final List<Wall> WALLS = new ArrayList<>();
    private static final List<PaperEntity> BODIES = new ArrayList<>();
    /** Quem apanhou de cada duble que anda, e quando ele pode bater de novo. */
    private static final Map<PaperEntity, Long> SWING = new WeakHashMap<>();

    private PaperProps() {}

    // ---------------------------------------------------------------- ferramentas
    static void fx(LivingEntity owner, Effect kind, int ticks, boolean awake, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(owner, new Fx(kind, owner.getId(), owner.level().getGameTime(), ticks, awake, n, from, to));
    }

    static void sound(LivingEntity owner, Vec3 at, SoundEvent sound, float volume, float pitch) {
        owner.level().playSound(null, at.x, at.y, at.z, sound, owner instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE, volume, pitch);
    }

    /** O som de papelao: batida seca com um estalo por cima. */
    static void board(LivingEntity owner, Vec3 at, float volume, float pitch) {
        sound(owner, at, SoundEvents.BAMBOO_WOOD_BREAK, volume, pitch * .8f);
        sound(owner, at, SoundEvents.BOOK_PAGE_TURN, volume, pitch * .7f);
    }

    /** Em quem isto pode bater. */
    static boolean foe(LivingEntity owner, LivingEntity e) {
        if (e == null || e == owner || !e.isAlive() || e.level() != owner.level() || e instanceof PaperEntity paper && paper.owner() == owner) return false;
        if (owner instanceof ServerPlayer p) return CombatTargets.valid(p, e) && !BasicArea.spared(p, e);
        if (!(owner instanceof Mob mob) || mob.isAlliedTo(e)) return false;
        return e == mob.getTarget() || e instanceof Player && mob.canAttack(e);
    }

    static boolean open(LivingEntity owner, Vec3 from, LivingEntity e) {
        return owner.level().clip(new ClipContext(from, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS;
    }

    static List<LivingEntity> around(LivingEntity owner, Vec3 center, double radius) {
        return owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 3, radius), e -> foe(owner, e)
                && e.position().subtract(center).horizontalDistance() <= radius + e.getBbWidth() / 2 && open(owner, center.add(0, 1, 0), e));
    }

    static void shove(LivingEntity e, Vec3 push) {
        double hold = 1 - Math.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (hold <= 0 || Bodies.unshaken(e)) return;
        e.push(push.x * hold, push.y * hold, push.z * hold);
        e.hurtMarked = true;
    }

    private static void stun(LivingEntity owner, LivingEntity e, int ticks) {
        if (Bodies.unshaken(e)) return;
        if (owner instanceof ServerPlayer p) FlowerySkills.stun(p, e, ticks);
        else SantoryuSkills.stunWithMomentum(e, ticks);
    }

    /** Um golpe de qualquer peca ou do proprio lutador. */
    private static boolean strike(LivingEntity owner, LivingEntity e, double times, String id) {
        if (owner instanceof ServerPlayer p) return FlowerySkills.hit(p, e, times, id);
        int old = e.invulnerableTime;
        e.invulnerableTime = 0;
        if (Bodies.hurt(e, owner.damageSources().mobAttack(owner), (float) (times * 4 * MobStyles.DAMAGE.get()))) return true;
        e.invulnerableTime = old;
        return false;
    }

    // ---------------------------------------------------------------- petalas
    static int petals(LivingEntity owner, LivingEntity e) {
        var mark = MARKS.get(e);
        return mark == null || mark.owner != owner ? 0 : mark.count;
    }

    private static void tell(LivingEntity e, Mark mark) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(e, new Petals(e.getId(), mark.owner.getId(), mark.count, mark.until));
    }

    /** Um golpe de mentira: pouco dano e petalas. */
    static boolean lie(LivingEntity owner, LivingEntity e, double times, String id, int petals) {
        if (!foe(owner, e) || !strike(owner, e, times, id)) return false;
        if (!e.isAlive() || e instanceof PaperEntity) return true;
        plant(owner, e, petals);
        return true;
    }

    static void plant(LivingEntity owner, LivingEntity e, int petals) {
        long now = owner.level().getGameTime();
        var mark = MARKS.get(e);
        if (mark == null || mark.owner != owner) {
            mark = new Mark();
            mark.owner = owner;
            MARKS.put(e, mark);
        }
        mark.count = Math.min(PETALS, mark.count + petals);
        mark.until = now + PETAL_TICKS;
        tell(e, mark);
        fx(owner, Effect.LIE, 18, false, mark.count, e.position().add(0, e.getBbHeight(), 0), new Vec3(e.getId(), 0, 0));
        sound(owner, e.position(), SoundEvents.AMETHYST_BLOCK_CHIME, .8f, .9f + .14f * mark.count);
    }

    /** Um golpe de verdade: cobra todas as petalas deste alvo. */
    static boolean truth(LivingEntity owner, LivingEntity e, double times, String id) {
        if (!foe(owner, e)) return false;
        int count = petals(owner, e);
        Vec3 chest = e.getBoundingBox().getCenter();
        if (!strike(owner, e, times + count * PETAL, id)) return false;
        if (owner instanceof ServerPlayer p) FlowerySkills.honest(p, times + count * PETAL);
        if (count > 0) {
            var mark = MARKS.remove(e);
            mark.count = 0;
            tell(e, mark);
            fx(owner, Effect.CASH, 24, false, count, chest, owner.getLookAngle());
            sound(owner, chest, SoundEvents.PLAYER_ATTACK_CRIT, 1, .7f);
            sound(owner, chest, SoundEvents.AMETHYST_CLUSTER_BREAK, 1, .7f + .1f * count);
        }
        return true;
    }

    /** O golpe de verdade de uma criatura ja deu o dano: aqui so as petalas saem. */
    static void collect(LivingEntity owner, LivingEntity e) {
        int count = petals(owner, e);
        if (count == 0) return;
        var mark = MARKS.remove(e);
        mark.count = 0;
        tell(e, mark);
        fx(owner, Effect.CASH, 24, false, count, e.getBoundingBox().getCenter(), owner.getLookAngle());
        sound(owner, e.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1, .7f);
    }

    private static void drop(LivingEntity e) {
        var mark = MARKS.remove(e);
        if (mark == null || mark.count == 0) return;
        mark.count = 0;
        if (mark.owner.isRemoved()) return;
        tell(e, mark);
        fx(mark.owner, Effect.DROP, 20, false, 0, e.getBoundingBox().getCenter(), Vec3.ZERO);
    }

    /** As petalas caem todas quando um golpe de verdade e aparado. */
    static void dropAll(LivingEntity owner) {
        for (var e : List.copyOf(MARKS.keySet())) if (MARKS.get(e).owner == owner) drop(e);
    }

    /** E caem as de quem conseguiu machucar o dono. */
    @SubscribeEvent
    public static void hurt(LivingDamageEvent.Post event) {
        if (event.getNewDamage() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity by)) return;
        var mark = MARKS.get(by);
        if (mark != null && mark.owner == event.getEntity()) drop(by);
    }

    // ---------------------------------------------------------------- duble
    static PaperEntity spawnDouble(LivingEntity owner, Vec3 at, float yaw, boolean walks) {
        var paper = PaperEntity.spawn(owner, PaperEntity.DOUBLE, 0, at, yaw, walks, owner.level().getGameTime() + DOUBLE_TICKS);
        BODIES.add(paper);
        for (Mob mob : owner.level().getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(24), m -> m.getTarget() == owner)) mob.setTarget(paper);
        return paper;
    }

    static List<PaperEntity> doubles(LivingEntity owner) {
        return BODIES.stream().filter(b -> b.owner() == owner && b.kind() == PaperEntity.DOUBLE && b.isAlive()).toList();
    }

    static PaperEntity spawnSun(LivingEntity owner, Vec3 at, long until) {
        var paper = PaperEntity.spawn(owner, PaperEntity.SUN, 0, at, owner.getYRot(), true, until);
        BODIES.add(paper);
        return paper;
    }

    /** Alguem bateu numa peca. */
    static boolean struck(PaperEntity paper, LivingEntity by) {
        var owner = paper.owner();
        if (owner == null) { paper.discard(); return true; }
        switch (paper.kind()) {
            case PaperEntity.WALL -> {
                for (var wall : WALLS) if (wall.pieces.contains(paper)) shatter(wall);
            }
            case PaperEntity.SUN -> {
                paper.hit();
                board(owner, paper.position(), 1, .8f + .2f * paper.hits());
                if (paper.hits() >= SUN_HITS) {
                    paper.discard();
                    if (owner instanceof ServerPlayer p) FlowerySkills.collapse(p);
                }
            }
            default -> burst(paper, by);
        }
        return true;
    }

    /** O duble estoura em quem bateu nele e em quem estava junto. */
    private static void burst(PaperEntity paper, LivingEntity by) {
        var owner = paper.owner();
        Vec3 at = paper.position();
        retire(paper);
        fx(owner, Effect.BURST, 22, paper.awake(), 0, at, new Vec3(paper.getYRot(), 0, 0));
        sound(owner, at, SoundEvents.FIREWORK_ROCKET_BLAST, .9f, 1.3f);
        board(owner, at, 1, 1.2f);
        var caught = new ArrayList<>(around(owner, at, BURST_RADIUS));
        if (by != null && !caught.contains(by) && by.distanceToSqr(at) < 49 && foe(owner, by)) caught.add(by);
        for (var e : caught) {
            if (!lie(owner, e, BURST_POWER, "2", 2)) continue;
            shove(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.34).add(0, .05, 0));
            stun(owner, e, 14);
        }
    }

    private static void retire(PaperEntity paper) {
        var owner = paper.owner();
        paper.discard();
        BODIES.remove(paper);
        if (owner == null || !owner.isAlive()) return;
        for (Mob mob : paper.level().getEntitiesOfClass(Mob.class, paper.getBoundingBox().inflate(32), m -> m.getTarget() == paper)) if (mob.canAttack(owner)) mob.setTarget(owner);
    }

    /** O duble desperto anda ate alguem e bate de mentira. */
    private static void walk(PaperEntity paper, long now) {
        var owner = paper.owner();
        LivingEntity near = null;
        double best = 11 * 11;
        for (var e : owner.level().getEntitiesOfClass(LivingEntity.class, paper.getBoundingBox().inflate(11, 4, 11), e -> foe(owner, e) && !(e instanceof PaperEntity)))
            if (e.distanceToSqr(paper) < best) { best = e.distanceToSqr(paper); near = e; }
        long ready = SWING.getOrDefault(paper, now);
        if (near == null) { if (now >= ready) paper.act(0); return; }
        Vec3 way = near.position().subtract(paper.position()).multiply(1, 0, 1);
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
        paper.setYRot(yaw);
        paper.setYBodyRot(yaw);
        paper.setYHeadRot(yaw);
        double gap = way.length() - near.getBbWidth() / 2;
        // O golpe acerta 3 ticks depois do comeco, como o do lutador.
        if (ready - now == 13 && gap < 2.7 && paper.act() >= 2) lie(owner, near, WALK_POWER, "2", 1);
        if (now < ready) return;
        if (gap > 1.7) {
            paper.act(1);
            way = way.normalize().scale(.24);
            paper.setDeltaMovement(way.x, paper.getDeltaMovement().y, way.z);
            paper.hasImpulse = true;
        } else {
            paper.act(paper.act() == 2 ? 3 : 2);
            SWING.put(paper, now + 16);
            sound(owner, paper.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, 1.5f);
        }
    }

    // ---------------------------------------------------------------- parede
    /** Um lugar no chao perto deste, sem bloco no caminho. */
    static Vec3 floor(LivingEntity owner, Vec3 at) {
        var level = owner.level();
        if (!level.hasChunkAt(BlockPos.containing(at))) return null;
        Vec3 chest = owner.position().add(0, 1.2, 0), over = at.add(0, 1.4, 0);
        if (level.clip(new ClipContext(chest, over, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() != HitResult.Type.MISS) return null;
        var floor = level.clip(new ClipContext(over, at.add(0, -4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return floor.getType() == HitResult.Type.MISS ? null : new Vec3(at.x, floor.getLocation().y, at.z);
    }

    static boolean build(LivingEntity owner, Vec3 look, boolean awake) {
        Vec3 flat = look.multiply(1, 0, 1).normalize(), side = new Vec3(-flat.z, 0, flat.x);
        long now = owner.level().getGameTime();
        var crushed = new HashSet<UUID>();
        boolean any = false;
        for (var old : WALLS) if (old.owner == owner && old.standing()) shatter(old);
        for (int n = 0; n < (awake ? 3 : 1); n++) {
            Vec3 base = floor(owner, owner.position().add(flat.scale(WALL_FAR + WALL_STEP * n)));
            if (base == null && n == 0) base = floor(owner, owner.position().add(flat.scale(1.5)));
            if (base == null) break;
            any = true;
            var wall = new Wall(owner, base, flat, awake, now + WALL_TICKS, crushed);
            for (int i = 0; i < PaperEntity.PIECES; i++)
                wall.pieces.add(PaperEntity.spawn(owner, PaperEntity.WALL, i - PaperEntity.PIECES / 2, base.add(side.scale((i - PaperEntity.PIECES / 2) * WALL_WIDE / PaperEntity.PIECES)), wall.yaw(), awake, wall.until));
            WALLS.add(wall);
            fx(owner, Effect.WALL_UP, 20, awake, n, base, new Vec3(wall.yaw(), 0, 0));
            board(owner, base, 1, .7f + .12f * n);
            // Quem estava no lugar dela sai para o lado em que ja estava.
            for (var e : owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(base, base).inflate(3.4, 3, 3.4), e -> foe(owner, e))) {
                Vec3 to = e.position().subtract(wall.base);
                double deep = to.dot(flat);
                if (Math.abs(deep) > .8 + e.getBbWidth() / 2 || Math.abs(to.dot(side)) > WALL_WIDE / 2) continue;
                shove(e, flat.scale(deep >= 0 ? .42 : -.42).add(0, .18, 0));
            }
        }
        return any;
    }

    static boolean walled(LivingEntity owner) {
        for (var wall : WALLS) if (wall.owner == owner && wall.standing()) return true;
        return false;
    }

    /** As paredes em pe do dono caem para a frente, uma empurrando a outra. */
    static void topple(LivingEntity owner) {
        long at = owner.level().getGameTime();
        for (var wall : WALLS) if (wall.owner == owner && wall.standing()) {
            topple(wall, at, false);
            at += DOMINO;
        }
    }

    private static void topple(Wall wall, long at, boolean hole) {
        wall.fall = at;
        wall.hole = hole;
    }

    /** A voadora fura a propria parede. Ela cai logo depois, e leva as outras junto. */
    static boolean pierce(LivingEntity owner, Vec3 from, Vec3 way) {
        for (var wall : WALLS) {
            if (wall.owner != owner || !wall.standing()) continue;
            Vec3 to = wall.base.subtract(from);
            double deep = to.dot(wall.look) / Math.max(.2, Math.abs(way.dot(wall.look))), side = Math.abs(to.dot(new Vec3(-wall.look.z, 0, wall.look.x)));
            if (way.dot(wall.look) < .2 || deep < -.3 || deep > 1.5 || side > WALL_WIDE / 2) continue;
            long now = owner.level().getGameTime();
            topple(wall, now + 4, true);
            long next = now + 4 + DOMINO;
            for (var other : WALLS) if (other.owner == owner && other.standing()) { topple(other, next, false); next += DOMINO; }
            fx(owner, Effect.KICK, 20, wall.awake, 2, wall.base, new Vec3(wall.yaw(), 0, 0));
            board(owner, wall.base, 1.3f, .9f);
            sound(owner, wall.base, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, .5f, 1.5f);
            return true;
        }
        return false;
    }

    private static void shatter(Wall wall) {
        if (wall.pieces.isEmpty()) return;
        clear(wall);
        wall.fall = Long.MAX_VALUE;
        fx(wall.owner, Effect.WALL_BREAK, 22, wall.awake, 0, wall.base, new Vec3(wall.yaw(), 0, 0));
        board(wall.owner, wall.base, 1.2f, 1.1f);
        sound(wall.owner, wall.base, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, .5f, 1.3f);
    }

    private static void clear(Wall wall) {
        wall.pieces.forEach(PaperEntity::discard);
        wall.pieces.clear();
    }

    /** @return se a parede acabou */
    private static boolean stand(Wall wall, long now) {
        if (wall.owner.isRemoved() || !wall.owner.isAlive()) { clear(wall); return true; }
        if (wall.fall == Long.MAX_VALUE) return true;
        if (wall.standing()) {
            if (now >= wall.until) topple(wall, now, false);
            else {
                // Uma criatura presa nela acaba rasgando o papelao.
                for (var e : wall.owner.level().getEntitiesOfClass(Mob.class, new AABB(wall.base, wall.base).inflate(3, 3, 3), m -> m.getTarget() == wall.owner && foe(wall.owner, m) && !SantoryuSkills.stunned(m))) {
                    Vec3 to = e.position().subtract(wall.base);
                    if (Math.abs(to.dot(wall.look)) > 1.3 + e.getBbWidth() / 2 || Math.abs(to.dot(new Vec3(-wall.look.z, 0, wall.look.x))) > WALL_WIDE / 2 + .3) { wall.stuck.remove(e); continue; }
                    if (wall.stuck.merge(e, 1, Integer::sum) < 30) continue;
                    e.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    shatter(wall);
                    return true;
                }
                return false;
            }
        }
        if (now < wall.fall) return false;
        if (!wall.pieces.isEmpty()) {
            clear(wall);
            fx(wall.owner, Effect.WALL_FALL, FALL + 22, wall.awake, wall.hole ? 1 : 0, wall.base, new Vec3(wall.yaw(), 0, 0));
            sound(wall.owner, wall.base, SoundEvents.BAMBOO_WOOD_DOOR_CLOSE, 1, .5f);
        }
        if (now < wall.fall + FALL) return false;
        Vec3 side = new Vec3(-wall.look.z, 0, wall.look.x), middle = wall.base.add(wall.look.scale(WALL_HIGH / 2));
        sound(wall.owner, middle, SoundEvents.MACE_SMASH_GROUND, .8f, 1.3f);
        board(wall.owner, middle, 1.4f, .6f);
        for (var e : wall.owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(middle, middle).inflate(3.4, 2, 3.4), e -> foe(wall.owner, e))) {
            Vec3 to = e.position().subtract(wall.base);
            double deep = to.dot(wall.look), wide = e.getBbWidth() / 2;
            if (deep < -.2 - wide || deep > WALL_HIGH + .3 + wide || Math.abs(to.dot(side)) > WALL_WIDE / 2 + wide || to.y > 2.4 || !wall.crushed.add(e.getUUID())) continue;
            if (!strike(wall.owner, e, WALL_POWER[wall.awake ? 1 : 0], "3")) continue;
            e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
            e.hurtMarked = true;
            stun(wall.owner, e, 20);
        }
        return true;
    }

    // ---------------------------------------------------------------- relogio
    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (!MARKS.isEmpty()) for (var e : List.copyOf(MARKS.keySet())) {
            var mark = MARKS.get(e);
            if (e.isRemoved() || !e.isAlive() || mark.owner.isRemoved() || !mark.owner.isAlive() || mark.owner.level() != e.level()) { mark.count = 0; if (!e.isRemoved()) tell(e, mark); MARKS.remove(e); }
            else if (e.level().getGameTime() >= mark.until) drop(e);
        }
        if (!WALLS.isEmpty()) {
            var ended = new ArrayList<Wall>();
            for (var wall : List.copyOf(WALLS)) if (stand(wall, wall.owner.level().getGameTime())) ended.add(wall);
            WALLS.removeAll(ended);
        }
        if (!BODIES.isEmpty()) for (Iterator<PaperEntity> it = List.copyOf(BODIES).iterator(); it.hasNext(); ) {
            var paper = it.next();
            var owner = paper.owner();
            long now = paper.level().getGameTime();
            if (paper.isRemoved() || owner == null || owner.isRemoved() || !owner.isAlive()) { if (!paper.isRemoved()) paper.discard(); BODIES.remove(paper); }
            else if (now >= paper.until) {
                if (paper.kind() == PaperEntity.DOUBLE) fx(owner, Effect.DROP, 20, false, 1, paper.position().add(0, 1, 0), new Vec3(paper.getYRot(), 0, 0));
                retire(paper);
            } else if (paper.kind() == PaperEntity.DOUBLE && paper.awake() && now - paper.birth() > 8) walk(paper, now);
        }
    }

    /** O estilo saiu, ou o lutador morreu. */
    static void dismiss(LivingEntity owner) {
        for (var wall : WALLS) if (wall.owner == owner && !wall.pieces.isEmpty()) shatter(wall);
        for (var paper : List.copyOf(BODIES)) if (paper.owner() == owner) retire(paper);
        dropAll(owner);
    }

    /** Quem procura o lutador sumido acha o boneco. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void target(LivingChangeTargetEvent event) {
        if (!(event.getNewAboutToBeSetTarget() instanceof ServerPlayer p) || !FlowerySkills.gone(p)) return;
        var doubles = doubles(p);
        if (!doubles.isEmpty() && event.getEntity() != doubles.getFirst()) event.setNewAboutToBeSetTarget(doubles.getFirst());
    }
}
