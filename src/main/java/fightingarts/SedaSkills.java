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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import static fightingarts.Seda.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class SedaSkills extends SchoolCombat {
    private static final Map<ServerPlayer, SedaSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_seda_";

    private SedaSkills() {}

    @Override void sign(ServerPlayer p, int shape, int duration, Vec3 a, Vec3 b) {
        fx(p, Effect.SIGN, duration, shape, a, b);
    }

    /** Combo do clique: tres golpes. O alcance de cada um esta em BasicArea.Blow.SEDA_1 a SEDA_3. */
    private void blow(ServerPlayer p, int age, double power) {
        if (age == 0) sound(p, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, .5f, combo == 3 ? .8f : 1.2f + combo * .1f);
        if (age == BLOW_AT[combo] - 1) fx(p, Effect.SWING, 9, combo, Vec3.ZERO, Vec3.ZERO);
        if (age < BLOW_AT[combo] || age > BLOW_AT[combo] + 2) return;
        var area = combo == 1 ? BasicArea.Blow.SEDA_1 : combo == 2 ? BasicArea.Blow.SEDA_2 : BasicArea.Blow.SEDA_3;
        for (var e : BasicArea.reached(p, area, (age - BLOW_AT[combo] + 1) / 3.0, done)) {
            done.add(e.getUUID());
            if (hit(p, e, power * BLOW_POWER[combo], "basic")) contact(p,e,power);
        }
    }

    private Vec3 thread, tip;
    private long until;
    private boolean left;

    private void weave(ServerPlayer p, Vec3 center, boolean off, double size) {
        Vec3 axis = forward(p).yRot(1.5708f).add(0,off ? -.95 : .95,0).normalize();
        thread = clip(p,center,center.add(axis.scale(-size))).getLocation();
        tip = clip(p,center,center.add(axis.scale(size))).getLocation();
        left = off;
        until = p.level().getGameTime()+40;
        sign(p,off ? 6 : 5,40,thread,tip);
    }

    private boolean close(ServerPlayer p,Vec3 at,boolean off) {
        if (thread == null || left == off || p.level().getGameTime() > until) return false;
        Vec3 span = tip.subtract(thread), delta = at.subtract(thread);
        Vec3 near = thread.add(span.scale(Math.clamp(delta.dot(span)/Math.max(.01,span.lengthSqr()),0,1)));
        Vec3 axis = forward(p).yRot(1.5708f).add(0,off ? -.95 : .95,0).normalize();
        if (near.distanceTo(at) > 1.35 || Math.abs(axis.dot(span.normalize())) > .71) return false;
        thread = null;
        sign(p,8,10,near.subtract(axis),near.add(axis));
        sound(p,near,SoundEvents.SHEEP_SHEAR,1.3f,1.6f);
        return true;
    }

    @Override void contact(ServerPlayer p,LivingEntity e,double power) {
        Vec3 c = Bodies.box(e).getCenter();
        if (combo == 1) weave(p,c,false,1.8);
        if (combo == 2 && close(p,c,true)) stun(p,e,8,true);
        if (combo == 3) shove(e,forward(p).scale(.45));
    }

    @Override void counter(ServerPlayer p,LivingEntity e) {
        shove(e,side(p).scale(.65));
    }

    @Override void technique(ServerPlayer p,int age,double power) {
        Vec3 a = chest(p), d = forward(p);
        int i = awake ? 1 : 0;
        if (action >= 1 && action <= 7 && action != LEAP) {
            if (age == 0 && action == FINISH) {
                fx(p, Effect.GATHER, FINISH_AT, 0, p.position(), new Vec3(3,0,0));
                sound(p,p.position(),SoundEvents.BEACON_ACTIVATE,1,.8f);
            }
            if (age == 0 && (action == THRUST || action == BLAST)) fx(p, Effect.CHARGE, 9, 0, Vec3.ZERO, Vec3.ZERO);
            if (age == 5 && action == WAVE || age == 10 && action == THRUST || age == 9 && action == BLAST || age == 7 && action == FLURRY)
                fx(p, Effect.SWING, 9, action == THRUST ? 2 : action == BLAST ? 3 : 1, Vec3.ZERO, Vec3.ZERO);
            if (action == FINISH && age == FINISH_AT) {
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
                sound(p,p.position(),SoundEvents.MACE_SMASH_GROUND_HEAVY,1,.85f);
            }
        }
        switch (action) {
            case WAVE, THRUST -> {
                boolean off = action == THRUST;
                if (age != (off ? 11 : 6)) return;
                Vec3 c = point(p,2.4).add(0,awake && p.isShiftKeyDown() ? -.5 : 0,0);
                boolean crossed = close(p,c,off);
                double damage = (off ? THRUST_POWER : WAVE_POWER)[i];
                for (var e : cut(p,a,point(p,3.7),.92,power*(damage+(crossed ? 1.2 : 0))))
                    if (crossed) stun(p,e,9,true);
                if (!crossed && (!off || awake)) weave(p,c,off,2);
                if (awake && crossed) propel(p,side(p).scale(.67).add(0,.12,0));
            }
            case BLAST -> {
                if (age == 0) {
                    brace(p,awake && thread != null && start < until ? 18 : 9);
                    thread = null;
                }
                if (age == 10) cut(p,a,point(p,3),1.4,power*BLAST_POWER[i]);
            }
            case FLURRY -> {
                if (age != 8) return;
                weave(p,point(p,2.5),true,3.4);
                cut(p,thread,tip,.88,power*3.8);
            }
            case CHANT -> {
                if (age != 12) return;
                Vec3 b = thread != null && start < until ? thread.lerp(tip,.5) : a.subtract(d.scale(3));
                boolean stitch = close(p,b,!left);
                cut(p,a,b,1,power*(stitch ? 4.6 : 2.2));
                propel(p,side(p).scale(.6).add(0,.12,0));
            }
            case FINISH -> {
                if (age == 0) aim = d;
                if (age == 0 || age == 26) {
                    for (int n : new int[]{-1,1}) {
                        Vec3 x = aim.yRot(1.5708f).scale(n*3);
                        Vec3 b = a.subtract(x).add(0,-.8,0), c = a.add(aim.scale(7)).add(x).add(0,1.3,0);
                        if (age == 0) sign(p,7,26,b,c);
                        else {
                            done.clear();
                            cut(p,b,c,.9,power*FINISH_POWER*.5);
                        }
                    }
                }
            }
        }
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 8) {
                k.fx(p, Effect.GATHER, IMPACT - 8, 1, p.position(), new Vec3(6, 0, 0));
                sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 1, .7f);
            }
            if (age == IMPACT) {
                k.sign(p, 10, 40, chest(p), forward(p));
                k.fx(p, Effect.AWAKEN, 40, 0, p.position(), new Vec3(18, 0, 0));
                sound(p, p.position(), SoundEvents.TRIDENT_THUNDER.value(), 1.2f, .7f);
                sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .8f);
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
            }
            return;
        }
        double draw = timing(EnxadaAnimationTiming.transition(phase, mode)).draw();
        if (age == Math.round(Math.max(.5, draw) * 20)) {
            k.fx(p, Effect.READY, 16, 0, p.position(), Vec3.ZERO);
            sound(p, p.position(), SoundEvents.TRIDENT_RETURN, .7f, 1.6f);
        }
    }

    // ================================================================ O MOTOR. So mexa se a skill pedir uma regra nova.

    static SedaSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new SedaSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        k.action = k.queued = 0;
        ACTIVE.remove(p);
        k.chains.clear();
        sync(p);
    }

    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        for (int i = 1; i <= 7; i++) ready[i] = ready(p, i);
        return new Status(p.getUUID(), action, combo, start, ready);
    }

    static void sync(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, of(p).snapshot(p)); }

    static void track(ServerPlayer p, ServerPlayer watcher) { PacketDistributor.sendToPlayer(watcher, of(p).snapshot(p)); }

    /** Manda um desenho para todos que veem o jogador. Vec3.ZERO em from quer dizer "siga o jogador". */
    private void fx(ServerPlayer p, Effect kind, int ticks, int n, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Fx(kind, p.getId(), p.level().getGameTime(), ticks, awake, n, from, to));
    }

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
        k.action = 0;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    private void end(ServerPlayer p) {
        action = combo = 0;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.SEDA || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.SEDA) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (k.action != 0 && k.action != DIVE_LAND && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (now < ready(p, key) || key == LEAP && p.getAbilities().flying) return;
        LeapTrajectory.Plan leap = null;
        if (key == LEAP) {
            leap = LeapTrajectory.school(StyleId.SEDA, p, p.position(), p.getEyePosition(), p.getLookAngle(), s.mode());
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

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        action = key;
        start = now;
        last = -1;
        combo = repaid = queued = 0;
        landed = false;
        awake = s.mode() == StyleMode.AWAKENED;
        beginMove(p,now);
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
        if (k.queued != 0) {
            int key = k.queued;
            if (now > k.queuedUntil) k.queued = 0;
            else if (k.action == 0 || k.open(p)) {
                k.queued = 0;
                input(p, key);
            }
        }
        k.chains.entrySet().removeIf(c -> c.getValue().until < now || !valid(p, c.getKey()));
        k.passive(p, now);
    }

    private static double power(ServerPlayer p) { return SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); }

    private void advance(ServerPlayer p, long now) {
        if (action == 0 || last == now) return;
        last = now;
        int age = (int) (now - start);
        if (age >= limit) { end(p); return; }
        double power = power(p);
        if (action >= 1 && action <= 7 && action != LEAP) {
            if (age == 0 && action == FINISH) {
                fx(p, Effect.GATHER, FINISH_AT, 0, p.position(), new Vec3(3,0,0));
                sound(p,p.position(),SoundEvents.BEACON_ACTIVATE,1,.8f);
            }
            if (age == 0 && (action == THRUST || action == BLAST)) fx(p, Effect.CHARGE, 9, 0, Vec3.ZERO, Vec3.ZERO);
            if (age == 5 && action == WAVE || age == 10 && action == THRUST || age == 9 && action == BLAST || age == 7 && action == FLURRY)
                fx(p, Effect.SWING, 9, action == THRUST ? 2 : action == BLAST ? 3 : 1, Vec3.ZERO, Vec3.ZERO);
            if (action == FINISH && age == FINISH_AT) {
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), p.getLookAngle());
                sound(p,p.position(),SoundEvents.MACE_SMASH_GROUND_HEAVY,1,.85f);
            }
        }
        switch (action) {
            case BASIC -> blow(p, age, power);
            case WAVE, THRUST, BLAST, FLURRY, CHANT, FINISH -> technique(p, age, power);
            case LEAP -> {
                p.fallDistance = 0;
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
        sound(p, p.position(), SoundEvents.MACE_SMASH_GROUND, .8f, 1.2f);
        for (var e : around(p, p.position(), 3.4)) if (hit(p, e, power * DIVE_POWER, "dive")) {
            shove(e, e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(.22).add(0, .34, 0));
            stun(p, e, 14, true);
        }
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 13;
        sync(p);
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.seda_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    @Override boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(action == THRUST || action == BASIC && combo == 2 ? 1 : 0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "seda_" + id);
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
