package fightingarts;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * The fighter of every style, with the head of a master. It keeps the moves, energy and defence of {@link FighterGoal} and adds
 * what a good player does: it walks around its prey instead of standing still, remembers how it defends itself, holds a
 * blow back until the dodge is over, lies with its shoulders, punishes a meal, lets itself be hit sometimes and frees
 * itself when it was too often. The great moves are {@link BossArt}.
 */
final class MasterGoal extends FighterGoal {
    static final ResourceKey<DamageType> RED = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "master_unstoppable"));

    /** What the prey tends to do. Each goes from 0 to 1 and fades. */
    static final class Habits {
        double guard, dash, flee, greed;
        int parried;
        void mark(double g, double d) {
            guard += (g - guard) * .22;
            dash += (d - dash) * .22;
        }
    }

    final StyleBoss boss;
    final Habits habits = new Habits();
    private final List<BossArt> arts;
    private final Map<String, Long> rested = new HashMap<>();
    private final List<Flying> flying = new ArrayList<>();
    private final List<Later> later = new ArrayList<>();
    private BossArt art;
    private BossArt forced;
    private String before = "";
    private int age;
    private long nextArt, turnSide, startled, freeAt;
    private int taken;
    private long takenAt;
    private boolean caught, turned;
    /** The body keeps the direction it chose, so that a blow can be stepped around. */
    boolean locked;
    double worth = 22;
    Vec3 mark = Vec3.ZERO, heading = Vec3.ZERO;
    int beat;
    final Set<UUID> struck = new HashSet<>();
    private final Map<UUID, Long> sore = new HashMap<>();

    private record Later(long at, Runnable act) {}

    private static final class Flying {
        Vec3 at;
        final Vec3 way;
        final double half;
        final float damage;
        int left;
        final Set<UUID> met = new HashSet<>();
        Flying(Vec3 at, Vec3 way, double half, float damage, int left) { this.at = at; this.way = way; this.half = half; this.damage = damage; this.left = left; }
    }

    MasterGoal(StyleBoss boss, StyleId style) {
        super(boss, style);
        this.boss = boss;
        arts = BossArts.of(style);
        nextArt = level.getGameTime() + 60;
        // The awakening belongs to this fight and not to the whole life of the body.
        spent = false;
    }

    // ------------------------------------------------------------------ the values of a master

    @Override double damage() { return boss.power() * (boss.form() == 0 ? 1.4 : 1.65) * (boss.phase() > 1 ? 1.12 : 1); }
    @Override int charges() { return 1; }
    @Override int awakeTicks() { return 12000; }
    @Override int reaction() { return 2; }
    @Override double defense() {
        double tired = Math.min(.2, taken * .04);
        return (boss.form() == 0 ? .6 : .66) - tired;
    }
    @Override double precision() { return .24 + .1 * boss.phase() + .06 * boss.form(); }
    @Override double awakeBelow() { return 0; }
    @Override int dashRest() { return 22; }
    @Override int chainLength() { return 3 + boss.form() + mob.getRandom().nextInt(boss.phase() + 2); }
    @Override int breather() { return (hot() ? 4 : 7) + mob.getRandom().nextInt(hot() ? 5 : 9); }
    /** The duel after its awakening, and the whole fight at full strength. */
    boolean hot() { return boss.form() == 1 || boss.phase() > 1; }
    @Override double extra() { return (mob.getBbWidth() - .6) / 2 + (mob.getScale() - 1) * 1.15; }
    @Override boolean helpless() { return false; }

    @Override public boolean canUse() {
        var t = mob.getTarget();
        return mob.isAlive() && boss.state() != StyleBoss.WAITING && t != null && t.isAlive() && t.level() == level
                && t instanceof ServerPlayer p && boss.trial != null && boss.trial.fights(p);
    }

    @Override public void tick() {
        float yaw = mob.getYRot();
        if (boss.state() == StyleBoss.BROKEN || boss.state() == StyleBoss.YIELDED || boss.state() == StyleBoss.RISING || boss.state() == StyleBoss.TURNING) {
            mob.getNavigation().stop();
            mob.setDeltaMovement(mob.getDeltaMovement().multiply(.3, 1, .3));
            return;
        }
        super.tick();
        if (locked && art != null) {
            mob.setYRot(yaw);
            mob.setYBodyRot(yaw);
            mob.setYHeadRot(yaw);
        }
    }

    // ------------------------------------------------------------------ thinking

    @Override boolean art(long now, double d) {
        if (now % 2 == 0) energy = Math.min(SantoryuSkills.MAX_ENERGY, energy + (awakeUntil > now ? 2 : 1));
        if (now - takenAt > 50) taken = 0;
        boolean far = d > 9;
        habits.flee += ((far ? 1 : 0) - habits.flee) * .01;
        if (art != null) {
            age++;
            boolean on = false;
            try {
                on = art.run(this, age);
            } finally {
                if (!on) finishArt(now);
            }
            return true;
        }
        if (forced != null && cast == null && now >= dashUntil) {
            begin(forced, now);
            forced = null;
            return true;
        }
        if (cast != null || now < recover || flight != null || now < guardUntil || now < dashUntil) return false;
        boolean eating = enemy.isUsingItem() && enemy.getUseItem().getUseAnimation() != net.minecraft.world.item.UseAnim.BLOCK
                || enemy instanceof ServerPlayer p && CombatConsumables.using(p);
        // Nobody reacts at once: a meal is seen after some ticks.
        if (eating) { if (startled == 0) startled = now + 5 + mob.getRandom().nextInt(6); } else startled = 0;
        boolean greedy = startled > 0 && now >= startled;
        if (now >= nextArt || greedy) {
            BossArt next = choose(now, d, greedy);
            if (next != null) {
                if (greedy) habits.greed = Math.min(1, habits.greed + .3);
                begin(next, now);
                return true;
            }
            nextArt = Math.max(nextArt, now + 10);
        }
        // Between two thoughts a fighter never stands still.
        if (now < nextThink || now < pressureUntil) stalk(now, d);
        return false;
    }

    private BossArt choose(long now, double d, boolean greedy) {
        List<BossArt> legal = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        double sum = 0;
        for (BossArt a : arts) {
            if (!a.fits(boss.form(), boss.phase()) || d < a.min || d > a.max || rested.getOrDefault(a.id, 0L) > now) continue;
            double w = a.weight;
            if (a.id.equals(before)) w *= .15;
            if (a.breaks) w *= 1 + 1.8 * habits.guard;
            if (a.slow) w *= 1 + 1.2 * habits.dash;
            if (a.reaches) w *= 1 + 2 * habits.flee + (greedy ? 4 : 0);
            else if (greedy) continue;
            legal.add(a);
            weights.add(w);
            sum += w;
        }
        double at = mob.getRandom().nextDouble() * sum;
        for (int i = 0; i < legal.size(); i++) if ((at -= weights.get(i)) <= 0) return legal.get(i);
        return null;
    }

    private void begin(BossArt next, long now) {
        art = next;
        age = 0;
        beat = 0;
        locked = false;
        worth = 30;
        struck.clear();
        mob.getNavigation().stop();
        mark = enemy.position();
        heading = towards(enemy.position());
        action = next.id;
        art.begin(this);
    }

    private void finishArt(long now) {
        if (art == null) return;
        before = art.id;
        if (boss.state() == StyleBoss.LAST_STAND) {
            art = null;
            locked = false;
            spentAll();
            return;
        }
        rested.put(art.id, now + art.rest);
        art = null;
        locked = false;
        worth = 22;
        mob.setNoGravity(false);
        double pace = boss.form() == 1 ? boss.phase() > 1 ? .5 : .65 : boss.phase() > 1 ? .65 : .85;
        nextArt = now + (long) ((38 + mob.getRandom().nextInt(44)) * pace);
        // Sometimes the next great move grows out of the last one.
        if (hot() && mob.getRandom().nextDouble() < .16 + .12 * boss.form() * boss.phase()) nextArt = now + 4;
        recover = now + 3 + mob.getRandom().nextInt(5);
        nextThink = now + 4;
        action = "idle";
        combo = 0;
    }

    /** Circles just outside the reach, in and out, and changes the side like somebody who thinks. */
    private void stalk(long now, double d) {
        if (!mob.onGround()) return;
        if (now >= turnSide) {
            if (turnSide != 0 && mob.getRandom().nextInt(3) > 0) side = -side;
            turnSide = now + 16 + mob.getRandom().nextInt(34);
        }
        double want = now < pressureUntil ? 5.2 : 3.1 + 1.5 * Math.sin(now * .07);
        Vec3 to = towards(enemy.position());
        Vec3 way = new Vec3(-to.z, 0, to.x).scale(side).add(to.scale(Math.clamp((d - want) * .55, -1, 1.6)));
        glide(way.normalize(), d > 8 ? .3 : .17);
        if (d > 7 && now % 20 == 0 && mob.getRandom().nextInt(3) == 0) side = -side;
    }

    @Override void weigh(MobStyles.Decision decision, double d, boolean threat, boolean shield, boolean punish) {
        var s = decision.scores;
        // The awakening comes with the second phase and the last technique with the last stand, never by chance.
        s.remove("awaken");
        s.put("tres_mares", -1.);
        for (var move : MobTechnique.kit(style)) {
            Double score = s.get(move.id());
            if (score == null || score <= 0) continue;
            double v = score;
            if (move.effect() == MobTechnique.Effect.BREAK || move.effect() == MobTechnique.Effect.PIERCE) v += 34 * habits.guard;
            if (move.slot() == 0) v += 14 - 18 * habits.guard;
            if (habits.flee > .3 && (move.effect() == MobTechnique.Effect.RUSH || move.effect() == MobTechnique.Effect.LEAP)) v += 20;
            v += mob.getRandom().nextInt(16);
            s.put(move.id(), v);
        }
        // Too many blows in a row: out of there.
        if (taken >= 4 && s.containsKey("dash")) s.put("dash", 130.);
    }

    @Override int windup(MobTechnique move, int ticks) {
        caught = false;
        worth = move.slot() == 0 ? 20 : 30;
        boolean big = boss.form() == 1;
        int held = move.slot() == 0 ? ticks + (big ? 4 : 2) : ticks < 8 ? ticks + (big ? 6 : 4) : ticks;
        // Against somebody who always answers at the same moment the blade waits at the top.
        double late = .08 + .3 * Math.max(habits.dash, habits.guard * .8);
        if (move.slot() <= 3 && ticks < 12 && mob.getRandom().nextDouble() < late) held += 6 + mob.getRandom().nextInt(6);
        if (move.damage() > 0) glint(held, false);
        return held;
    }

    @Override void holding(long now) {
        if (cast == null || now >= hitAt) return;
        double d = mob.distanceTo(enemy) - extra();
        if (cast.slot() == 0 && d > 1.7 && hitAt - now <= 7) glide(towards(enemy.position()), .24);
        if (caught || !(enemy instanceof ServerPlayer player)) return;
        long safe = CombatDash.safe(player);
        if (safe > 4 && hitAt - now <= safe) {
            caught = true;
            habits.mark(habits.guard, 1);
            // Reading the dodge takes skill, and even a master fails at it.
            if (mob.getRandom().nextDouble() < (boss.form() == 0 ? .45 : .6)) {
                int more = (int) (safe + 2 - (hitAt - now));
                hitAt += more;
                recover += more;
                animate(clip, began, hitAt, recover);
            }
        }
    }

    @Override void resolved(MobTechnique move, boolean met, boolean hurt) {
        if (enemy instanceof ServerPlayer player && met)
            habits.mark(!hurt && StyleDefense.guarding(player) ? 1 : 0, !hurt && CombatDash.safe(player) > 0 ? 1 : 0);
        if (boss.form() == 1 && boss.phase() >= 2 && move.slot() == 0) phantom(9);
    }

    // ------------------------------------------------------------------ what happens to it

    void touched(ServerPlayer by) {
        long now = level.getGameTime();
        if (now - takenAt > 30) taken = 0;
        taken++;
        takenAt = now;
        // A good row of blows deserves its end, but then the master gets away.
        if (art != null || now <= freeAt || boss.state() != StyleBoss.FIGHTING || waking) return;
        boolean answer = taken >= 3 && mob.getRandom().nextDouble() < (hot() ? .5 : .34);
        if (answer || taken >= 5) {
            freeAt = now + (hot() ? 50 : 80);
            forced = answer ? BossArts.RIPOSTE : BossArts.ESCAPE;
            cast = null;
            recover = now;
        }
    }

    double parryWorth() { return worth; }
    /** The great move that runs now, or nothing. */
    String artName() { return art == null ? "" : art.id; }

    void turnedAway(ServerPlayer by) {
        habits.parried++;
        long now = level.getGameTime();
        opening = 0;
        if (boss.broken()) return;
        if (art != null && !art.stubborn) finishArt(now);
        cast = null;
        flight = null;
        animate("parried", now, now + 1, now + 18);
        recover = now + 20;
        glide(towards(by.position()).scale(-1), .5);
    }

    void knelt(long now, int ticks) {
        cast = null;
        flight = null;
        art = null;
        forced = null;
        locked = false;
        flying.clear();
        later.clear();
        guardUntil = dashUntil = 0;
        mob.setNoGravity(false);
        animate("kneel", now, now + 6, now + ticks);
        recover = now + ticks;
    }

    void stoodUp(long now) {
        animate("idle", now, now, now);
        recover = now + 4;
        taken = 0;
        nextArt = now + 6;
    }

    /** Ticks until the power bursts out, and until the master fights on. */
    static final int BURST = 12, BURST_END = 22;
    private long lively, stand;
    private Vec3 stood = Vec3.ZERO;
    private long stoodClip;

    void gather(long now, int burst, int end) { animate("despertar", now, now + burst, now + end); }

    /** The second phase begins: this is where the style awakens, in one short burst instead of the long entry of a player. */
    void turned(long now) {
        if (turned) return;
        turned = true;
        art = null;
        cast = null;
        flight = null;
        forced = null;
        locked = false;
        guardUntil = dashUntil = focus = 0;
        mob.setNoGravity(false);
        spent = true;
        waking = true;
        hitAt = now + BURST;
        gather(now, BURST, BURST_END);
        fx(MasterNetwork.Fx.Kind.RISE, mob.position(), mob.position(), 6, 1, BURST, false);
    }

    /** From now on awake, for as long as the fight lasts. */
    void awake(long now) {
        spent = turned = true;
        hitAt = now;
        burst(now);
    }

    /** The awakening ends by the clock of the body, whether there is somebody to look at or not. */
    private void burst(long now) {
        waking = false;
        energy = SantoryuSkills.MAX_ENERGY;
        awakeUntil = now + awakeTicks();
        action = "idle";
        animate("despertar", began, hitAt, hitAt + BURST_END - BURST);
        recover = ends - 2;
        nextArt = recover;
        nextThink = recover;
        StyleVoices.awakened(mob, style);
        fx(MasterNetwork.Fx.Kind.QUAKE, mob.position(), mob.position(), 1, 1, 14, false);
        // Whoever stands close is blown back, without a wound.
        for (ServerPlayer p : boss.prey()) {
            Vec3 away = p.position().subtract(mob.position()).multiply(1, 0, 1);
            if (away.length() > 5 + extra()) continue;
            away = away.lengthSqr() < 1e-4 ? boss.flat() : away.normalize();
            p.setDeltaMovement(away.x * .9, .3, away.z * .9);
            p.hurtMarked = true;
        }
    }

    @Override void meters(long now) {
        if (boss.form() == 1 && awakeUntil > now && awakeUntil < now + 400) awakeUntil = now + awakeTicks();
        if (!waking) super.meters(now);
    }

    /** Nothing may leave the master standing: a move that never ends is thrown away. */
    private void unstick(long now) {
        if (boss.state() == StyleBoss.LAST_STAND) {
            if (stand == 0) stand = now;
            else if (now - stand > 600) { stand = 0; art = null; forced = null; locked = false; mob.setNoGravity(false); spentAll(); }
            return;
        }
        stand = 0;
        if (boss.state() != StyleBoss.FIGHTING || waking || began != stoodClip || now < ends || mob.position().distanceToSqr(stood) > .01 || art != null && age < 200) {
            lively = now;
            stood = mob.position();
            stoodClip = began;
        } else if (now - lively > 40) {
            lively = now;
            art = null;
            cast = null;
            flight = null;
            locked = false;
            guardUntil = dashUntil = focus = 0;
            mob.setNoGravity(false);
            action = "idle";
            animate("idle", now, now, now);
            recover = nextArt = nextThink = now;
        }
    }

    void lastStand(long now) {
        knelt(now, 1);
        if (waking) awakeUntil = now + awakeTicks();
        waking = false;
        forced = BossArts.last(style);
        recover = now;
        mob.invulnerableTime = 0;
    }

    /** The prey stood the last technique: nothing is left but the last blow. */
    void spentAll() {
        boss.state(StyleBoss.FIGHTING);
        boss.shatter(20 * 30);
    }

    @Override void defend(LivingIncomingDamageEvent event) {
        if (!boss.acting()) return;
        boolean was = event.isCanceled();
        super.defend(event);
        if (!was && event.isCanceled() && dashUntil <= level.getGameTime()) boss.strain(event.getAmount() * .35);
    }

    // ------------------------------------------------------------------ tools of the arts

    Vec3 towards(Vec3 at) {
        Vec3 v = at.subtract(mob.position()).multiply(1, 0, 1);
        return v.lengthSqr() < 1e-4 ? boss.flat() : v.normalize();
    }

    Vec3 flat() { return boss.flat(); }
    double gap() { return Math.max(0, mob.distanceTo(enemy) - extra()); }
    long now() { return level.getGameTime(); }
    int roll(int n) { return mob.getRandom().nextInt(n); }

    /** Walks without leaving the sand. */
    void glide(Vec3 way, double speed) {
        if (boss.trial != null) way = boss.trial.inside(mob.position(), way);
        Vec3 v = mob.getDeltaMovement();
        mob.setDeltaMovement(v.x * .45 + way.x * speed * .62, v.y, v.z * .45 + way.z * speed * .62);
        mob.hasImpulse = true;
    }

    void pose(String action, int step, int contactIn, int endIn) {
        combo = step;
        animate(action, now(), now() + contactIn, now() + endIn);
    }

    void glint(int ticks, boolean red) {
        fx(MasterNetwork.Fx.Kind.GLINT, mob.position(), mob.position(), 1, 1, ticks, red);
    }

    void fx(MasterNetwork.Fx.Kind kind, Vec3 from, Vec3 to, double size, double width, int ticks, boolean red) {
        MasterNetwork.fx(level, new MasterNetwork.Fx(kind, style, mob.getId(), from, to, (float) size, (float) width, ticks, red));
    }

    void sound(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level.playSound(null, mob.getX(), mob.getY() + 1, mob.getZ(), sound, net.minecraft.sounds.SoundSource.HOSTILE, volume, pitch);
    }

    DamageSource source(boolean red, Vec3 from) {
        var types = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(types.getHolderOrThrow(red ? RED : net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK), null, mob, from);
    }

    /** @return whether the blow was taken */
    boolean hit(ServerPlayer player, double damage, boolean red, Vec3 from) {
        // Lightning, a phantom and the blade at the same moment count as one blow.
        long now = now();
        if (now - sore.getOrDefault(player.getUUID(), -99L) < 6) return false;
        player.invulnerableTime = 0;
        boolean taken = player.hurt(source(red, from), (float) (damage * damage()));
        if (!red) habits.mark(!taken && StyleDefense.guarding(player) ? 1 : 0, !taken && CombatDash.safe(player) > 0 ? 1 : 0);
        if (taken) {
            sore.put(player.getUUID(), now);
            level.playSound(null, player.blockPosition(), CombatSounds.hit(style, damage >= 9), net.minecraft.sounds.SoundSource.HOSTILE, 1.2f, .9f);
            CombatFeedback.mob(mob, style, CombatFeedback.Kind.HEAVY, player.getBoundingBox().getCenter(), player.position().subtract(from).normalize());
        }
        return taken;
    }

    /** A swing before the body. */
    int cut(double reach, double degrees, double damage, boolean red) {
        int n = 0;
        Vec3 look = flat();
        for (ServerPlayer p : boss.prey()) {
            Vec3 to = p.position().subtract(mob.position());
            double d = to.horizontalDistance() - extra();
            if (d > reach || to.y > mob.getBbHeight() + .6 || to.y < -2.2) continue;
            if (d > .9 && look.dot(to.multiply(1, 0, 1).normalize()) < Math.cos(Math.toRadians(degrees / 2))) continue;
            if (hit(p, damage, red, mob.position().add(0, 1, 0))) n++;
            if (boss.broken() || art == null) break;
        }
        return n;
    }

    /** Everybody on this spot. low blows pass below a jump. */
    void disc(Vec3 at, double radius, double damage, boolean red, double high) {
        for (ServerPlayer p : boss.prey())
            if (p.position().subtract(at).horizontalDistance() <= radius + .3 && p.getY() - at.y < high && p.getY() - at.y > -3) hit(p, damage, red, at.add(0, 1, 0));
    }

    /** Everybody whose feet stand in the lane. */
    void lane(Vec3 from, Vec3 to, double half, double damage, boolean red) {
        Vec3 way = to.subtract(from).multiply(1, 0, 1);
        double length = way.length();
        Vec3 dir = way.normalize();
        for (ServerPlayer p : boss.prey()) {
            Vec3 d = p.position().subtract(from);
            double along = d.x * dir.x + d.z * dir.z, aside = Math.abs(d.x * -dir.z + d.z * dir.x);
            if (along < -.8 || along > length + .8 || aside > half + .3 || Math.abs(d.y) > 4) continue;
            hit(p, damage, red, p.position().subtract(dir.scale(2)).add(0, 1, 0));
        }
    }

    /** A crescent that flies over the floor. It may be turned away, stepped around or jumped over late. */
    void crescent(Vec3 from, Vec3 way, double speed, double half, double damage, int ticks) {
        flying.add(new Flying(from, way.normalize().scale(speed), half, (float) damage, ticks));
        fx(MasterNetwork.Fx.Kind.CRESCENT, from, way.normalize().scale(speed), half, 1, ticks, false);
    }

    /** A ring runs over the floor. Jump, or dash through it. */
    void shock(Vec3 at, double radius, double speed, double damage) {
        int ticks = (int) Math.ceil(radius / speed);
        fx(MasterNetwork.Fx.Kind.SHOCK, at, at, radius, 1, ticks, true);
        Set<UUID> met = new HashSet<>();
        for (int i = 1; i <= ticks; i++) {
            double r = i * speed;
            later(i, () -> {
                for (ServerPlayer p : boss.prey()) {
                    double d = p.position().subtract(at).horizontalDistance();
                    if (Math.abs(d - r) > .55 || p.getY() > at.y + .55 || p.getY() < at.y - 2.5 || !met.add(p.getUUID())) continue;
                    hit(p, damage, true, at.add(0, .5, 0));
                }
            });
        }
    }

    void bolt(Vec3 at, int wait, double radius, double damage) {
        fx(MasterNetwork.Fx.Kind.CIRCLE, at, at, radius, 1, wait, true);
        later(wait, () -> {
            fx(MasterNetwork.Fx.Kind.BOLT, at, at, radius, 1, 12, true);
            level.playSound(null, at.x, at.y, at.z, net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT, net.minecraft.sounds.SoundSource.HOSTILE, 1.3f, 1.1f);
            disc(at, radius, damage, true, 4);
        });
    }

    /** One of the blades that nobody holds strikes after the real one, from the other side. */
    void phantom(int wait) {
        if (!(enemy instanceof ServerPlayer player)) return;
        Vec3 from = enemy.position().subtract(mob.position()).multiply(1, 0, 1).normalize().yRot((float) Math.toRadians(70 + roll(110)) * (roll(2) == 0 ? 1 : -1));
        later(wait - 7, () -> fx(MasterNetwork.Fx.Kind.PHANTOM, player.position().add(from.scale(2.6)), player.position().subtract(from.scale(1.2)), 1, 1, 7, false));
        Vec3 spot = player.position();
        later(wait, () -> {
            if (boss.acting() && player.position().distanceTo(spot) < 2.3) hit(player, 3.2, false, spot.add(from.scale(2.6)).add(0, 1, 0));
        });
    }

    void later(int ticks, Runnable act) { later.add(new Later(now() + Math.max(0, ticks), act)); }

    /** Runs also while the master kneels or wakes. */
    void hazards(long now) {
        if (waking && now >= hitAt) burst(now);
        unstick(now);
        // The client forgets a pose that nobody repeats.
        if (now - lastSync >= 5) sync();
        List<Later> due = new ArrayList<>();
        later.removeIf(l -> { if (l.at > now) return false; due.add(l); return true; });
        if (boss.state() != StyleBoss.YIELDED) for (Later l : due) l.act.run();
        flying.removeIf(f -> {
            Vec3 to = f.at.add(f.way);
            Vec3 dir = f.way.normalize(), side = new Vec3(-dir.z, 0, dir.x);
            for (ServerPlayer p : boss.prey()) {
                Vec3 d = p.position().subtract(f.at);
                double along = d.dot(dir), aside = Math.abs(d.dot(side));
                if (along < -.5 || along > f.way.length() + .5 || aside > f.half + .25 || p.getY() > f.at.y + 1.5 || p.getY() < f.at.y - 2.5 || !f.met.add(p.getUUID())) continue;
                worth = 16;
                hit(p, f.damage, false, f.at.subtract(dir).add(0, 1, 0));
            }
            f.at = to;
            return --f.left <= 0;
        });
        if (boss.form() == 1 && boss.phase() >= 2 && boss.state() == StyleBoss.FIGHTING && !waking && now % 38 == 0) BossArts.weather(this);
    }
}
