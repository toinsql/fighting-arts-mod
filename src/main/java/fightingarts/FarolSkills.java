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
import static fightingarts.Farol.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class FarolSkills extends SchoolCombat {
    private static final Map<ServerPlayer, FarolSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_farol_";

    private FarolSkills() {}

    @Override void sign(ServerPlayer p, int shape, int duration, Vec3 a, Vec3 b) {
        fx(p, Effect.SIGN, duration, shape, a, b);
    }

    @Override SchoolScore score() { return SCORE; }
    @Override SoundEvent accent() { return SoundEvents.SHIELD_BLOCK; }

    private Vec3 mirror, pane, normal;
    private long lightUntil, paneUntil;
    private int facets;
    void light(ServerPlayer p) {
        facets=Math.min(3,facets+1);
        lightUntil=p.level().getGameTime()+140;
        sign(p,40+facets,14,chest(p),forward(p));
    }
    @Override void counter(ServerPlayer p,LivingEntity attacker) {
        light(p);
        if (attacker!=null && attacker.distanceTo(p)<4) shove(attacker,forward(p).scale(.4));
    }
    @Override void passive(ServerPlayer p,long now) {
        if (now>=lightUntil) facets=0;
        if (facets>0 && now%8==0) sign(p,40+facets,9,chest(p),forward(p));
        if (pane==null || now>=paneUntil || pane.distanceToSqr(chest(p))>225) return;
        if (now%5==0) sign(p,44,6,pane,normal);
        for (var arrow:p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.Arrow.class,
                new AABB(pane,pane).inflate(5))) {
            Vec3 v=arrow.getDeltaMovement();
            double closing=v.dot(normal);
            if (arrow.getOwner()==p || closing>=-.05) continue;
            Vec3 delta=arrow.position().subtract(pane);
            double t=-delta.dot(normal)/closing;
            if (t<0 || t>1 || delta.add(v.scale(t)).lengthSqr()>4) continue;
            arrow.setDeltaMovement(v.subtract(normal.scale(2*closing)));
            arrow.setOwner(p);
            arrow.hurtMarked=true;
            light(p);
            sound(p,pane,SoundEvents.SHIELD_BLOCK,.9f,1.65f);
        }
    }
    @Override void stage(ServerPlayer p,int ticks) {
        sign(p,45,ticks,chest(p),point(p,10));
        sign(p,84,ticks+15,chest(p),point(p,10));
        brace(p,28);
    }
    @Override void prepare(ServerPlayer p,int age) {
        if (action==7 && age>0 && age<47 && age%12==0)
            sound(p,chest(p),SoundEvents.AMETHYST_BLOCK_CHIME,.87f,.8f+age*.021f);
        if (age==0 && (action==3 || action==6)) brace(p,action==3?11:16);
    }
    @Override void strike(ServerPlayer p,SchoolScore.Beat beat,Vec3 a,Vec3 b,double damage) {
        if (action==6) {
            pane=point(p,2.4);
            normal=forward(p);
            paneUntil=p.level().getGameTime()+120;
            for (var e:disk(p,pane,2.7,damage)) shove(e,normal.scale(.85));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,45,0,false,false,true));
            return;
        }
        if (action==2 || action==7) {
            int count=facets;
            facets=0;
            if (action==2 && count>0) b=point(p,12);
            boolean shelter=action==7 && p.isShiftKeyDown();
            if (shelter) {
                // Spend the captured light on shelter instead of secondary rays.
                sign(p,85,28,a,forward(p));
                for (var ally:p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(5))) {
                    if (ally!=p && (!p.isAlliedTo(ally) || !Bodies.sees(p,ally))) continue;
                    ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,100+40*count,count,false,false,true));
                }
                count=0;
            }
            cut(p,a,b,beat.width(),damage*(1+.10*count));
            if (action==7 && !shelter && start+47<paneUntil && visible(p,pane,15)) {
                Vec3 beamEnd=clip(p,pane,b).getLocation();
                sign(p,47,18,pane,beamEnd);
                cut(p,pane,beamEnd,1.3,damage);
                pane=null;
            }
            Vec3 dir=b.subtract(a).normalize();
            for (int i=1;i<=count;i++) {
                Vec3 ray=dir.yRot((i%2==0?1:-1)*.32f*((i+1)/2));
                Vec3 tip=clip(p,a,a.add(ray.scale(10))).getLocation();
                sign(p,46,13,a,tip);
                cut(p,a,tip,.48,damage*.7);
            }
            if (action==7) sign(p,47,21,a,b);
            return;
        }
        if (action==5) {
            if (beat.gesture()=='B') { mirror=b; sign(p,48,14,a,b); }
            else { b=a; a=mirror; if (!visible(p,a,10)) return; }
        }
        for (var e:cut(p,a,b,beat.width(),damage)) {
            if (beat.gesture()=='B') { stun(p,e,8,true); shove(e,forward(p).scale(.23)); }
            if (action==5 && beat.gesture()=='H') gather(e,b);
            if (action==3 && facets>0) slow(e,42,2);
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

    static FarolSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new FarolSkills()); }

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
        if (s == null || s.style() != StyleId.FAROL || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.FAROL) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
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
            sound(p,p.position(),SoundEvents.SHIELD_BLOCK,.75f,1.1f);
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
        brace(p,19);
        propel(p,aim.scale(.54));
    }

    private void follow(ServerPlayer p) {
        propel(p,aim.scale(-.32).add(0,.22,0));
    }

    private void travel(ServerPlayer p,int age,double power) {
        p.fallDistance = 0;
        if (action==LEAP) {
            aim=aim.lerp(forward(p),.17).normalize();
            if (age>=20 || p.horizontalCollision) { settle(p); return; }
            propel(p,aim.scale(.55).add(0,p.getDeltaMovement().y,0));
            if (age%3==0) sign(p,49,4,chest(p).add(aim),aim);
        } else if (age==3) {
            Vec3 b=point(p,3.6);
            sign(p,46,11,chest(p),b);
            for (var e:cut(p,chest(p),b,.92,power*DIVE_POWER)) shove(e,aim.scale(1.1).add(0,.23,0));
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
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.farol_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    @Override boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "farol_" + id);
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
