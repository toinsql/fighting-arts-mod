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
import static fightingarts.Sonda.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class SondaSkills extends SchoolCombat {
    private static final Map<ServerPlayer, SondaSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_sonda_";

    private SondaSkills() {}

    @Override void sign(ServerPlayer p, int shape, int duration, Vec3 a, Vec3 b) {
        fx(p, Effect.SIGN, duration, shape, a, b);
    }

    @Override SchoolScore score() { return SCORE; }
    @Override SoundEvent accent() { return SoundEvents.TRIDENT_RETURN; }

    private UUID hook;
    private long expiry;
    private Vec3 pool, pivot;
    private LivingEntity catchOf(ServerPlayer p) {
        if (hook == null || p.level().getGameTime() >= expiry) return null;
        var found = p.serverLevel().getEntity(hook);
        return found instanceof LivingEntity e && valid(p,e) && Bodies.sees(p,e)
                && e.distanceTo(p)<14 ? e : null;
    }
    @Override void passive(ServerPlayer p,long now) {
        if (now%3!=0 || hook==null) return;
        var e = catchOf(p);
        if (e==null) hook=null;
        else sign(p,20,4,chest(p),Bodies.box(e).getCenter());
    }
    @Override void stage(ServerPlayer p,int ticks) {
        var e=catchOf(p);
        pool=e==null ? point(p,4) : Bodies.box(e).getCenter();
        sign(p,21,ticks,pool,locked);
        sign(p,80,ticks+16,pool,locked);
        sound(p,pool,SoundEvents.TRIDENT_RIPTIDE_3.value(),1,.56f);
    }
    @Override void prepare(ServerPlayer p,int age) {
        if (action==7 && age>3 && age<43 && visible(p,pool,14)) {
            if (age==26) sound(p,pool,SoundEvents.TRIDENT_THUNDER.value(),1,.55f);
            if (age%3==0) for (var e:around(p,pool,4.6))
                if (Bodies.sees(p,e)) gather(e,pool);
        }
        if (action==5 && age>7 && age<19) {
            var e=catchOf(p);
            if (e!=null && e.distanceTo(p)>2.6) gather(e,point(p,2));
        }
    }
    @Override void strike(ServerPlayer p,SchoolScore.Beat beat,Vec3 a,Vec3 b,double damage) {
        var prey=catchOf(p);
        if (action==7) {
            sign(p,22,25,pool,locked);
            // Tilt the lance during the breach to aim the outgoing current.
            Vec3 jet=forward(p).scale(p.isShiftKeyDown()?.06:1.18).add(0,p.isShiftKeyDown()?1.32:.56,0);
            sign(p,81,16,pool,pool.add(jet.scale(5)));
            for (var e:disk(p,pool,3,damage)) shove(e,jet);
            hook=null;
            return;
        }
        if (action==6) {
            Vec3 center=prey==null ? a : Bodies.box(prey).getCenter();
            boolean inward=beat.gesture()=='L';
            sign(p,inward?23:24,12,center,forward(p));
            for (var e:disk(p,center,4,damage)) {
                if (inward) gather(e,center);
                else shove(e,Bodies.feet(e).subtract(center).multiply(1,0,1).normalize().scale(.85).add(0,.25,0));
            }
            return;
        }
        if (prey!=null && (action==2 || action==5 && beat.gesture()=='H')) b=Bodies.box(prey).getCenter();
        for (var e:cut(p,a,b,beat.width(),damage)) {
            if (action==1 || action==5 && beat.gesture()=='T' || action==10 && e.distanceTo(p)>3) {
                hook=e.getUUID();
                expiry=p.level().getGameTime()+80;
                if (e.distanceTo(p)>=4) stun(p,e,7,true);
            } else if (action==2 || action==5) {
                if (e==prey) {
                    shove(e,chest(p).subtract(b).normalize().scale(1.05).add(0,.22,0));
                    stun(p,e,12,true);
                    hook=null;
                } else gather(e,point(p,1.6));
            } else if (action==3) shove(e,new Vec3(0,beat.gesture()=='U'?.72:-1,0));
        }
        if (action==3 && beat.gesture()=='U') propel(p,forward(p).scale(-.52).add(0,.32,0));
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

    static SondaSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new SondaSkills()); }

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
        if (s == null || s.style() != StyleId.SONDA || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.SONDA) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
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
            sound(p,p.position(),SoundEvents.TRIDENT_RIPTIDE_1.value(),.75f,1.1f);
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
        var prey=catchOf(p);
        pivot=prey==null ? point(p,2).add(0,-.95,0) : Bodies.box(prey).getCenter();
        aim=prey==null ? forward(p) : side(p);
        sign(p,25,10,chest(p),pivot);
        p.setOnGround(false);
        propel(p,aim.scale(.64).add(0,.83,0));
    }

    private void follow(ServerPlayer p) {
        var e=catchOf(p);
        aim=e==null ? forward(p).add(0,-1.8,0).normalize()
                : Bodies.box(e).getCenter().subtract(chest(p)).normalize();
        if (aim.y>-.25) aim=aim.add(0,-1,0).normalize();
        sign(p,25,6,chest(p),chest(p).add(aim.scale(4)));
    }

    private void travel(ServerPlayer p,int age,double power) {
        p.fallDistance = 0;
        if (action==LEAP) {
            if (age>3 && p.onGround()) settle(p);
            return;
        }
        if (p.onGround() || p.isInWater() || age>=12) {
            sign(p,24,11,chest(p),aim);
            for (var e:disk(p,chest(p),2.6,power*DIVE_POWER)) stun(p,e,10,true);
            settle(p);
        } else propel(p,aim.scale(1.48));
    }

    private void settle(ServerPlayer p) {
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 10;
        sync(p);
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.sonda_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    @Override boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "sonda_" + id);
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
