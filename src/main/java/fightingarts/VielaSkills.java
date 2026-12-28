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
import static fightingarts.Viela.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class VielaSkills extends SchoolCombat {
    private static final Map<ServerPlayer, VielaSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_viela_";

    private VielaSkills() {}

    @Override void sign(ServerPlayer p, int shape, int duration, Vec3 a, Vec3 b) {
        fx(p, Effect.SIGN, duration, shape, a, b);
    }

    @Override SchoolScore score() { return SCORE; }
    @Override SoundEvent accent() { return SoundEvents.FIREWORK_ROCKET_BLAST; }

    private record Mine(Vec3 at,long expires) {}
    private final List<Mine> mines=new ArrayList<>();
    private Vec3 salvo, sight;
    private void plant(ServerPlayer p,Vec3 at) {
        if (!visible(p,at,12)) return;
        mines.removeIf(m->m.at.distanceToSqr(at)<.8);
        if (mines.size()==4) mines.removeFirst();
        mines.add(new Mine(at,p.level().getGameTime()+180));
        sign(p,70,10,at,forward(p));
    }
    @Override void passive(ServerPlayer p,long now) {
        mines.removeIf(m->m.expires<=now || m.at.distanceToSqr(chest(p))>400);
        if (now%6==0) {
            Vec3 prev=null;
            for (var m:mines) {
                sign(p,70,7,m.at,forward(p));
                if (prev!=null && linked(p,prev,m.at)) sign(p,71,7,prev,m.at);
                prev=m.at;
            }
        }
    }
    private boolean linked(ServerPlayer p,Vec3 a,Vec3 b) {
        return a.distanceToSqr(b)<36 && clip(p,a,b).getType()==HitResult.Type.MISS;
    }
    @Override void stage(ServerPlayer p,int ticks) {
        salvo=chest(p);
        sign(p,90,76,salvo,locked);
        sight=point(p,3);
    }
    @Override void prepare(ServerPlayer p,int age) {
        if (action!=7 || age>61) return;
        int impact=age<=27?27:age<=43?43:61;
        if (age==impact-9) {
            // Low aim keeps the rolling barrage. Shift manually places this shot.
            double reach=impact==27?3:impact==43?4:5;
            sight=p.isShiftKeyDown()?point(p,12):point(p,reach);
            Vec3 bow=locked.multiply(1,0,1).normalize();
            if (bow.lengthSqr()<.01) bow=new Vec3(0,0,1);
            Vec3 gun=salvo.add(bow.scale(7.46)).add(bow.cross(new Vec3(0,1,0)).scale((reach-4)*1.86)).add(0,2,0);
            sign(p,91,9,gun,sight);
            sound(p,gun,SoundEvents.FIREWORK_ROCKET_BLAST,1.25f,.62f);
        }
    }
    private void ignite(ServerPlayer p,Vec3 at,double radius,double damage) {
        List<Vec3> trail=new ArrayList<>();
        trail.add(at);
        for (int i=0;i<trail.size();i++) {
            Vec3 center=trail.get(i);
            sign(p,73,13,center,new Vec3(radius,0,0));
            for (var e:disk(p,center,radius,damage)) shove(e,forward(p).scale(.22).add(0,.41,0));
            for (var it=mines.iterator();it.hasNext();) {
                Vec3 next=it.next().at;
                if (linked(p,center,next) && visible(p,next,20)) {
                    if (next.distanceToSqr(center)>.04) {
                        trail.add(next);
                        sign(p,74,8,center,next);
                    }
                    it.remove();
                }
            }
        }
    }
    @Override void strike(ServerPlayer p,SchoolScore.Beat beat,Vec3 a,Vec3 b,double damage) {
        if (action==7) {
            b=sight;
            if (!visible(p,b,15)) return;
            sign(p,92,16,b,forward(p));
            ignite(p,b,beat.width(),damage);
        } else if (beat.gesture()=='E') {
            if (action==3 && !mines.isEmpty() && visible(p,mines.getFirst().at,14)) b=mines.getFirst().at;
            ignite(p,b,beat.width(),damage);
            if (action==3) propel(p,forward(p).scale(-.78).add(0,.26,0));
        } else {
            for (var e:cut(p,a,b,beat.width(),damage)) {
                if (action==2) slow(e,22,0);
                if (action==5) shove(e,new Vec3(0,.58,0));
                if (action==10 && combo==3) plant(p,Bodies.box(e).getCenter());
            }
            if (action==1 || action==2 || action==6) plant(p,b);
            if (action==6) sign(p,74,7,a,b);
        }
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

    static VielaSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new VielaSkills()); }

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
        if (s == null || s.style() != StyleId.VIELA || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.VIELA) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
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
            sound(p,p.position(),SoundEvents.FIREWORK_ROCKET_BLAST,.75f,1.1f);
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
        aim=forward(p);
        plant(p,chest(p));
        sign(p,73,11,p.position(),new Vec3(1.4,0,0));
        p.setOnGround(false);
        propel(p,aim.scale(-.48).add(0,.86,0));
    }

    private void follow(ServerPlayer p) {
        aim=chest(p);
        Vec3 dir=p.getLookAngle();
        propel(p,dir.scale(1.16).add(0,.18,0));
        sign(p,74,8,aim,aim.add(dir.scale(-2)));
    }

    private void travel(ServerPlayer p,int age,double power) {
        p.fallDistance = 0;
        if (action==DIVE && age==3) ignite(p,aim,2.9,power*DIVE_POWER);
        if (age>4 && (p.onGround() || p.isInWater())) settle(p);
    }

    private void settle(ServerPlayer p) {
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 10;
        sync(p);
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.viela_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    @Override boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "viela_" + id);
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
