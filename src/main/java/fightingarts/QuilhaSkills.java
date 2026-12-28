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
import static fightingarts.Quilha.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class QuilhaSkills extends SchoolCombat {
    private static final Map<ServerPlayer, QuilhaSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_quilha_";

    private QuilhaSkills() {}

    @Override void sign(ServerPlayer p, int shape, int duration, Vec3 a, Vec3 b) {
        fx(p, Effect.SIGN, duration, shape, a, b);
    }

    @Override SchoolScore score() { return SCORE; }
    @Override SoundEvent accent() { return SoundEvents.MACE_SMASH_GROUND; }

    private record Fault(Vec3 at,long until) {}
    private final List<Fault> faults=new ArrayList<>();
    private Vec3 epicenter, rail;
    private void split(ServerPlayer p,Vec3 at) {
        var ground=clip(p,at.add(0,.1,0),at.add(0,-3,0));
        if (ground.getType()==HitResult.Type.MISS) return;
        Vec3 spot=ground.getLocation().add(0,.18,0);
        faults.removeIf(f->f.at.distanceToSqr(spot)<1);
        if (faults.size()==3) faults.removeFirst();
        faults.add(new Fault(spot,p.level().getGameTime()+160));
        sign(p,30,10,spot,forward(p));
    }
    @Override void passive(ServerPlayer p,long now) {
        faults.removeIf(f->now>=f.until || f.at.distanceToSqr(p.position())>400);
        if (now%8==0) for (var f:faults) sign(p,30,9,f.at,forward(p));
    }
    @Override void stage(ServerPlayer p,int ticks) {
        epicenter=point(p,4);
        sign(p,31,ticks,epicenter,locked);
        sign(p,82,ticks+17,epicenter,locked);
        for (var f:faults) sign(p,34,ticks,f.at,epicenter);
    }
    @Override void prepare(ServerPlayer p,int age) {
        if (action==5 || action==6) still(p);
        if (action==7 && age<52 && age%10==0) {
            sound(p,epicenter,SoundEvents.MACE_SMASH_GROUND_HEAVY,.68f,.55f+.014f*age);
            if (age>=20) for (var e:around(p,epicenter,3.8))
                if (e.onGround() && Bodies.sees(p,e)) slow(e,9,1);
        }
    }
    private void erupt(ServerPlayer p,Vec3 at,double r,double power) {
        sign(p,32,18,at,new Vec3(r,0,0));
        for (var e:disk(p,at,r,power)) {
            if (action==7 && p.isShiftKeyDown()) stun(p,e,22,false);
            else shove(e,new Vec3(0,.88,0));
        }
    }
    @Override void strike(ServerPlayer p,SchoolScore.Beat beat,Vec3 a,Vec3 b,double damage) {
        if (action==7 || action==5) {
            if (action==7) {
                // Every fault becomes a spoke. Overlaps share one damage budget.
                for (var f:faults) if (visible(p,f.at,16) && visible(p,epicenter,16)) {
                    Vec3 root=f.at.add(0,.65,0);
                    Vec3 stop=clip(p,root,epicenter).getLocation();
                    sign(p,83,18,root,stop);
                    for (var e:cut(p,root,stop,1.16,damage)) {
                        if (p.isShiftKeyDown()) stun(p,e,22,false);
                        else shove(e,new Vec3(0,1.08,0));
                    }
                }
            }
            erupt(p,action==7 ? epicenter : chest(p),action==7?3.8:3.25,damage);
            for (var f:faults) erupt(p,f.at,2.35,damage*.8);
            faults.clear();
            return;
        }
        if (action==3) {
            sign(p,33,10,a,side(p));
            for (var e:disk(p,a,3.45,damage)) shove(e,side(p).scale(beat.gesture()=='L'?.69:-.69));
            return;
        }
        if (action==2 && !faults.isEmpty()) {
            var f=faults.removeLast();
            erupt(p,f.at,2.1,damage);
        }
        if (action==6) {
            Vec3 previous=a;
            sign(p,34,14,previous,b);
            if (visible(p,previous,12)) cut(p,previous,clip(p,previous,b).getLocation(),.92,damage);
            erupt(p,b,1.75,damage);
        } else for (var e:strikeZone(p,a,b,damage)) {
            if (action==2) shove(e,new Vec3(0,.56,0));
        }
        if (beat.gesture()=='D') split(p,b);
    }

    /** Sons e brilhos das cenas. DRAWING = X, UPGRADING = X vindo do Simples, AWAKENING = V. age em ticks. */
    static void scene(ServerPlayer p, String phase, StyleMode mode, long age) {
        var k = of(p);
        k.awake = mode == StyleMode.AWAKENED;
        if (phase.equals(StyleService.AWAKENING)) {
            if (age == 8) {
                k.sign(p,11,IMPACT - 8,chest(p),forward(p));
                sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 1, .7f);
            }
            if (age == IMPACT) {
                k.sign(p, 10, 40, chest(p), forward(p));
                sound(p,p.position(),k.accent(),1.3f,.58f);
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

    static QuilhaSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new QuilhaSkills()); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        ACTIVE.remove(p);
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
        if (s == null || s.style() != StyleId.QUILHA || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.QUILHA) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if (k.action != 0 && k.action != DIVE_LAND && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (now < ready(p, key) || key == LEAP && p.getAbilities().flying) return;
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = key == LEAP ? 48 : SCORE.beats(key,0,k.awake).getLast().length();
        if (key == LEAP) {
            if (p.isFallFlying()) p.stopFallFlying();
            k.launch(p);
            sound(p,p.position(),SoundEvents.MACE_SMASH_GROUND,.75f,1.1f);
        }
        sync(p);
        k.advance(p, now);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        resetGuard();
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
            if (now - k.start < 3) return;
            k.begin(p,s,DIVE,now);
            k.limit = 36;
            k.follow(p);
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
        switch (action) {
            case BASIC, WAVE, THRUST, BLAST, FLURRY, CHANT, FINISH -> technique(p,age,power);
            case LEAP, DIVE -> travel(p,age,power);
            default -> {}
        }
    }

    private void launch(ServerPlayer p) {
        p.fallDistance = 0;
        rail=chest(p);
        aim=forward(p);
        split(p,rail);
        propel(p,aim.scale(.72));
    }

    private void follow(ServerPlayer p) {
        propel(p,Vec3.ZERO);
        split(p,chest(p));
    }

    private void travel(ServerPlayer p,int age,double power) {
        p.fallDistance = 0;
        if (action==LEAP) {
            if (age>=16 || p.horizontalCollision || !p.onGround() && age>3) { settle(p); return; }
            propel(p,aim.scale(.64).add(0,Math.min(0,p.getDeltaMovement().y),0));
            if (age%4==0) split(p,chest(p));
            if (age%2==0) sign(p,34,7,rail,chest(p));
        } else if (age==3) {
            for (var f:faults) erupt(p,f.at,1.9,power*DIVE_POWER);
            faults.clear();
            erupt(p,chest(p),2,power*DIVE_POWER);
            settle(p);
        }
    }

    private void settle(ServerPlayer p) {
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 10;
        sync(p);
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.quilha_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    @Override boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "quilha_" + id);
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
