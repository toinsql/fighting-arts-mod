package fightingarts;

import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import static fightingarts.MobStyles.*;

/** Keeps target selection with the host. One interruptible action at a time, including defense. */
final class FighterGoal extends Goal {
    final Mob mob;
    final StyleId style;
    final ServerLevel level;
    final Map<String, Long> ready = new HashMap<>();
    LivingEntity enemy;
    MobTechnique cast;
    Vec3 aim;
    int energy = 200, charge, pulses, side = 1, blocks, combo;
    long hitAt, guardStart, guardUntil, parryUntil, dashUntil, opening, awakeUntil, recover, guardReady,
            dashReady, focus, giant, marked, lastHit, nextThink;
    String last = "";
    boolean waking;
    String action = "idle";

    FighterGoal(Mob mob, StyleId style) {
        this.mob = mob;
        this.style = style;
        level = (ServerLevel)mob.level();
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public boolean canUse() {
        LivingEntity t = mob.getTarget();
        return ENABLED.get() && mob.isAlive() && !mob.isNoAi() && !mob.isPassenger()
                && t != null && t.isAlive() && t.level() == level && mob.canAttack(t) && !mob.isAlliedTo(t)
                && mob.distanceToSqr(t) < 32 * 32 && !CombatRestrictions.blocksCombatActions(mob);
    }

    @Override public void start() {
        enemy = mob.getTarget();
        mob.getNavigation().stop();
        side = mob.getRandom().nextBoolean() ? 1 : -1;
    }

    @Override public void stop() {
        cast = null;
        enemy = null;
        waking = false;
        guardUntil = dashUntil = opening = marked = 0;
        combo = blocks = 0;
        action = "idle";
        mob.getNavigation().stop();
        mob.setAggressive(false);
    }

    @Override public void tick() {
        if (!canUse()) { stop(); return; }
        if (enemy != mob.getTarget()) { stop(); start(); }
        long now = level.getGameTime();
        double d = mob.distanceTo(enemy);
        mob.getLookControl().setLookAt(enemy, 45, 45);
        mob.lookAt(enemy, 40, 30);
        mob.setYBodyRot(mob.getYRot());
        if (now >= guardUntil && cast == null) {
            int regen = REGEN.get();
            energy = Math.min(200, energy + (int)((now % 20 + 1) * regen / 20 - now % 20 * regen / 20));
        }
        if (StyleDefense.disarmed(mob)) {
            guardUntil = 0;
            cast = null;
            waking = false;
            action = "disarmed";
            if (d < 4) walk(-.65f, .4f);
            return;
        }
        if (awakeUntil > now && now % 4 == 0) fx(mob.position(), 4);
        if (waking) {
            fx(mob.position().add(0, .8, 0), 8);
            if (now >= hitAt) {
                waking = false;
                charge = 0;
                energy = 200;
                awakeUntil = now + DURATION.get();
                sound(SoundEvents.TOTEM_USE, 1.5f);
                ring(mob.position(), 2.2);
            }
            return;
        }
        if (cast != null) {
            if (now >= hitAt) impact(now);
            else if (now % 2 == 0) fx(mob.getEyePosition().add(mob.getLookAngle().scale(.65)), 3);
            return;
        }
        if (now < dashUntil || now < guardUntil) return;
        if (cast == null && mob.isAggressive()) mob.setAggressive(false);
        if (!mob.hasLineOfSight(enemy)) {
            if (now % 10 == 0) mob.getNavigation().moveTo(enemy, 1.05);
            return;
        }
        if (now < recover) {
            if (d < 4 && mob.onGround()) walk(style == StyleId.HIGHWOOD ? -.85f : -.32f, .68f);
            return;
        }
        if (now < nextThink) return;
        nextThink = now + 2;
        var other = opponent(enemy);
        boolean attacking = other != null && other.enemy == mob && other.cast != null
                && other.hitAt - now <= 6 && other.cast.range() + 1 >= d;
        boolean shield = enemy.isBlocking() || other != null && other.guardUntil > now
                || enemy instanceof ServerPlayer p && StyleDefense.guarding(p);
        boolean threat = attacking || (enemy.swinging && d < 4)
                || enemy instanceof ServerPlayer player && d < 12 && telegraph(player)
                && player.getLookAngle().dot(direction().reverse()) > .6
                || enemy.isUsingItem() && d > 4 && enemy.getLookAngle().dot(direction().reverse()) > .8;
        if (!threat && now % 4 < 2) threat = !level.getEntitiesOfClass(Projectile.class,
                mob.getBoundingBox().inflate(4), p -> p.getOwner() != mob
                && p.getDeltaMovement().dot(mob.getEyePosition().subtract(p.position())) > .5).isEmpty();
        boolean punish = opening > now || StyleDefense.disarmed(enemy) || SantoryuSkills.stunned(enemy)
                || other != null && other.recover > now + 3;
        boolean awake = awakeUntil > now;
        var decision = new Decision(mob, enemy, style, energy, awake);
        var scores = decision.scores;
        double hp = mob.getHealth() / mob.getMaxHealth();
        if (!awake && charge >= CHARGE.get() && mob.onGround() && d <= 15
                && (hp <= HEALTH.get() || punish || enemy.getHealth() < enemy.getMaxHealth() * .35)
                && (!threat || punish)) scores.put("awaken", 150.);
        if (now >= guardReady && energy >= StyleDefense.ENERGY_COST && !punish && (threat || d < 3.6)) {
            double chance = DEFENSE.get() * (threat ? 1 : .17);
            if (mob.getRandom().nextDouble() < chance) scores.put("guard", threat ? 120. : 58.);
        }
        if (now >= dashReady && energy >= 15 && mob.onGround() && (threat || shield || blocks >= 2 || d < 3 || d > 6))
            scores.put("dash", threat ? 99. : shield || blocks >= 2 ? 82. : energy < 45 ? 65. : 19.);
        int mask = MASK.get(style).get();
        for (var move : MobTechnique.kit(style)) {
            if (move.ultimate() && !awake || move.slot() > 0 && (mask & (1 << (move.slot()-1))) == 0
                    || energy < move.cost() || d > move.range() || ready.getOrDefault(move.id(), 0L) > now) continue;
            double score = move.slot() == 0 ? 28 : 40 + mob.getRandom().nextInt(22);
            if (move.ultimate()) score += 26;
            if (move.id().equals(last)) score -= 12;
            if (energy - move.cost() < 35 && !punish && !move.ultimate()) score -= 29;
            if (shield || blocks >= 2) score -= 22;
            if (move.slot() == 0 && combo == 2 && now - lastHit < 30) score += 30;
            if (punish) score += move.windup() <= 6 ? 32 : 5;
            if (damage(move,now) >= enemy.getHealth()) score += 25 - move.windup();
            score += switch (move.effect()) {
                case RUSH, LEAP, PULL -> d > 3.5 ? 26 : -27;
                case RECALL -> d < 4 && !punish ? 35 : -95;
                case BREAK, PIERCE -> shield || blocks >= 2 ? 65 : 0;
                case ROOT, POOL, FIELD, DOMAIN, RAIN -> enemy.getDeltaMovement().horizontalDistance() < .12 ? 14 : -10;
                case STUN, THROW, PUSH -> punish ? 20 : 3;
                case MARK, FOCUS, GIANT -> hp > .25 && d > 3 ? 18 : -18;
                default -> 0;
            };
            scores.put(move.id(), score);
        }
        var legal = Set.copyOf(scores.keySet());
        NeoForge.EVENT_BUS.post(decision);
        if (!canUse() || mob.getTarget() != enemy || opponent(mob) != this) return;
        String choice = scores.entrySet().stream().filter(e -> legal.contains(e.getKey()) && e.getValue() > 0)
                .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("move");
        action = choice;
        mob.getNavigation().stop();
        switch (choice) {
            case "awaken" -> { waking = true; hitAt = now + 12; }
            case "guard" -> {
                boolean precise = attacking && mob.getRandom().nextDouble() < PARRY.get();
                long start = precise ? other.hitAt - 1 : now;
                guardStart = Math.max(start, now);
                guardUntil = guardStart + 9;
                parryUntil = guardStart + 2;
                guardReady = now + 22;
                mob.swing(InteractionHand.OFF_HAND);
                fx(mob.getEyePosition(), 5);
            }
            case "dash" -> {
                side = -side;
                Vec3 dir = direction();
                Vec3 evade = dir.yRot(side * 1.57f).add(dir.scale(d < 4 ? -.8 : .45)).normalize();
                if (impulse(evade, .94, .13)) {
                    dashUntil = now + 5;
                    energy -= 15;
                    sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f);
                    fx(mob.position(), 14);
                }
                dashReady = now + DASH.get();
            }
            case "move" -> {
                double ideal = style == StyleId.HIGHWOOD ? 9 : energy < 35 || shield ? 4.5 : 2.1;
                if (d > ideal + 1.5) mob.getNavigation().moveTo(enemy, 1.16);
                else walk(d < ideal ? -.55f : .35f, .8f);
                nextThink = now + 4;
            }
            default -> {
                cast = MobTechnique.kit(style).stream().filter(t -> t.id().equals(choice)).findFirst().orElseThrow();
                hitAt = now + cast.windup();
                aim = enemy.getBoundingBox().getCenter().add(enemy.getDeltaMovement().scale(Math.min(4, cast.windup())));
                energy -= cast.cost();
                ready.put(choice, now + cast.cooldown());
                last = choice;
                pulses = 0;
                mob.setAggressive(true);
                if (cast.effect() == MobTechnique.Effect.LEAP) impulse(direction(), .5, .4);
                if (cast.windup() >= 9) ring(enemy.position(), 1.25);
            }
        }
    }

    private static boolean telegraph(ServerPlayer player) {
        if (!StyleService.inAttackMode(player)) return false;
        return switch (StyleService.current(player).style()) {
            case KUNGFU -> KungFuSkills.busy(player);
            case SANTORYU -> SantoryuSkills.busy(player);
            case HIGHWOOD -> HighwoodSkills.busy(player);
            case ESGRIMA -> EsgrimaSkills.busy(player);
            case MATERIA -> MatterSkills.busy(player);
            case ENXADA -> EnxadaSkills.busy(player);
        };
    }

    private Vec3 direction() { return enemy.position().subtract(mob.position()).multiply(1,0,1).normalize(); }

    private void walk(float forward, float sideways) {
        mob.getMoveControl().strafe(forward, sideways * side);
    }

    private boolean impulse(Vec3 dir, double speed, double lift) {
        Vec3 step = dir.scale(speed);
        for (int i = 1; i <= 3; i++) {
            var box = mob.getBoundingBox().move(step.scale(i));
            if (!level.noCollision(mob, box) || !level.getWorldBorder().isWithinBounds(box)
                    || level.noCollision(mob, box.move(0,-1.2,0))) return false;
        }
        mob.setDeltaMovement(step.x, lift, step.z);
        mob.hasImpulse = true;
        return true;
    }

    void defend(LivingIncomingDamageEvent event) {
        long now = level.getGameTime();
        if (event.getAmount() <= 0 || StyleDefense.disarmed(mob)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == mob
                || !StyleDefense.fromFront(mob, event.getSource())) return;
        if (dashUntil > now) { event.setCanceled(true); return; }
        if (now < guardStart || guardUntil <= now || energy < StyleDefense.ENERGY_COST) return;
        energy -= StyleDefense.ENERGY_COST;
        event.setCanceled(true);
        boolean parry = now < parryUntil;
        sound(SoundEvents.SHIELD_BLOCK, parry ? 1.65f : 1);
        level.sendParticles(ParticleTypes.CRIT, mob.getX(), mob.getEyeY(), mob.getZ(), 18,.4,.3,.4,.15);
        action = parry ? "parry" : "block";
        if (parry) {
            StyleDefense.disarm(attacker, now);
            guardUntil = parryUntil = 0;
            if (attacker == enemy) opening = now + StyleDefense.DISARM_TICKS;
            charge += 2;
            ring(mob.position().add(0,1,0), 1.3);
        }
    }

    private void impact(long now) {
        var move = cast;
        var effect = move.effect();
        double d = mob.distanceTo(enemy);
        mob.swing(InteractionHand.MAIN_HAND);
        mob.setAggressive(false);
        boolean visible = mob.hasLineOfSight(enemy);
        boolean area = switch (effect) {
            case FIELD, POOL, DOMAIN, RAIN, MIST, BURROW -> true;
            default -> false;
        };
        if (effect == MobTechnique.Effect.SWEEP || effect == MobTechnique.Effect.SPIN) ring(mob.position().add(0,.65,0), Math.min(3, d));
        boolean connects = visible && d <= move.range() + .45 && (d <= 3 && !area
                || enemy.getBoundingBox().inflate(area ? 3 : focus > now ? 2 : 1.15).contains(aim));
        if (visible) {
            Vec3 point = area ? aim : connects ? enemy.getBoundingBox().getCenter() : aim;
            Vec3 start = mob.getEyePosition();
            int count = Math.min(22, (int)(start.distanceTo(point)*2));
            for (int i=0;i<count;i++) fx(start.lerp(point,(double)i/count),1);
            if (area) ring(point.add(0,-.8,0), 2.7);
            switch (effect) {
                case RECALL -> impulse(direction().reverse(), 1.12, .28);
                case FOCUS -> focus = now + 160;
                case GIANT -> giant = now + 160;
                case MARK -> marked = now + 300;
                case RUSH, BREAK -> { if (d > 3) impulse(direction(), .78,.1); }
                default -> {}
            }
        }
        boolean arrow = style == StyleId.HIGHWOOD && move.damage() > 0;
        if (arrow && visible) shoot(move, now);
        if (!arrow && connects && move.damage() > 0) {
            if (effect == MobTechnique.Effect.BREAK && enemy instanceof Mob target) {
                var defender = opponent(target);
                if (defender != null && defender.parryUntil <= now) defender.guardUntil = 0;
            }
            float amount = damage(move, now);
            if (move.slot() == 0 && combo == 2 && now - lastHit <= 35) amount *= 1.5f;
            if (Bodies.hurt(enemy, mob.damageSources().mobAttack(mob), amount)) {
                confirm(now, move.slot() == 0);
                sound(SoundEvents.PLAYER_ATTACK_STRONG, 1.1f);
                Vec3 center = enemy.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.SWEEP_ATTACK,center.x,center.y,center.z,1,0,0,0,0);
                if (!Bodies.unshaken(enemy)) applyEffect(effect, now);
            } else blocks++;
        }
        int repeats = switch (effect) {
            case FLURRY, SPIN, RAIN, DRAGON, POOL, FIELD, RAVEN -> 2;
            case BOUNCE, BLEED, MIST, DOMAIN -> 1;
            default -> 0;
        };
        if (connects && pulses++ < repeats && !StyleDefense.disarmed(mob)) {
            hitAt = now + 11;
            if (!area && effect != MobTechnique.Effect.BOUNCE) aim = enemy.getBoundingBox().getCenter();
            return;
        }
        recover = now + (move.slot() == 0 ? 6 : move.windup() >= 10 ? 13 : 8);
        cast = null;
    }

    private float damage(MobTechnique move, long now) {
        double power = (awakeUntil > now ? 1.2 : 1) * (giant > now ? 1.45 : 1)
                * (marked > now ? 1.3 : 1) * (opening > now ? 1.25 : 1);
        return (float)(move.damage() * power * DAMAGE.get());
    }

    void confirm(long now, boolean basic) {
        blocks = 0;
        combo = now - lastHit > 35 ? 1 : (combo + 1) % 3;
        lastHit = now;
        opening = 0;
        charge++;
        energy = Math.min(200, energy + (basic ? 6 : 3));
    }

    private void shoot(MobTechnique move, long now) {
        int spread = move.effect() == MobTechnique.Effect.FAN ? awakeUntil > now ? 3 : 1 : 0;
        for (int i = -spread; i <= spread; i++) {
            Arrow arrow = new Arrow(level, mob, new ItemStack(Items.ARROW), null);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            Vec3 v = aim.subtract(arrow.position()).yRot(i * .12f);
            float speed = move.effect() == MobTechnique.Effect.PIERCE ? 3.6f : 2.2f;
            double time = v.length() / speed;
            arrow.shoot(v.x, v.y + .025 * time * time, v.z, speed, .3f);
            arrow.setBaseDamage(damage(move,now) / speed);
            if (move.effect() == MobTechnique.Effect.ELEMENT) arrow.igniteForSeconds(5);
            arrow.getPersistentData().putBoolean("fightingarts_shot", true);
            level.addFreshEntity(arrow);
        }
        sound(SoundEvents.ARROW_SHOOT, 1.2f);
    }

    private void applyEffect(MobTechnique.Effect effect, long now) {
        switch (effect) {
            case THROW -> { enemy.push(0,.55,0); SantoryuSkills.stunWithMomentum(enemy, 15); }
            case STUN, SLEEP, ROOT, DOMAIN, BURROW -> SantoryuSkills.stun(enemy,
                    effect == MobTechnique.Effect.SLEEP ? 30 : 13);
            case PULL, PUSH, BREAK -> {
                Vec3 v = direction().scale(effect == MobTechnique.Effect.PULL ? -.85 : 1.05);
                enemy.push(v.x,.22,v.z);
                enemy.hurtMarked = true;
            }
            case SILENCE -> StyleDefense.disarm(enemy, now);
            case ELEMENT, SPARK -> enemy.igniteForSeconds(3);
            case POOL, FIELD, MIST, BLEED -> enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40,1),mob);
            default -> {}
        }
    }

    private void sound(SoundEvent sound, float pitch) {
        level.playSound(null, mob, sound, SoundSource.HOSTILE, .75f, pitch);
    }

    private void fx(Vec3 pos, int count) {
        SimpleParticleType type = switch (style) {
            case KUNGFU -> ParticleTypes.SOUL_FIRE_FLAME;
            case SANTORYU -> ParticleTypes.WITCH;
            case ENXADA -> ParticleTypes.COMPOSTER;
            case MATERIA -> ParticleTypes.FLAME;
            case HIGHWOOD -> ParticleTypes.HAPPY_VILLAGER;
            case ESGRIMA -> ParticleTypes.ELECTRIC_SPARK;
        };
        level.sendParticles(type,pos.x,pos.y,pos.z,count,.13,.15,.13,.025);
    }

    private void ring(Vec3 pos, double radius) {
        for (int i=0;i<18;i++) {
            double angle = i * Math.PI / 9;
            fx(pos.add(radius*Math.cos(angle),.2,radius*Math.sin(angle)),1);
        }
    }
}
