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
import static fightingarts.Neve.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public final class NeveSkills extends SchoolCombat {
    private static final Map<ServerPlayer, NeveSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_neve_";

    private NeveSkills() {}

    @Override void sign(ServerPlayer p, int shape, int duration, Vec3 a, Vec3 b) {
        fx(p, Effect.SIGN, duration, shape, a, b);
    }

    @Override SchoolScore score() { return SCORE; }
    @Override SoundEvent accent() { return SoundEvents.AMETHYST_BLOCK_CHIME; }

    private record Stroke(Vec3 from,Vec3 to,long expires) {}
    private final List<Stroke> strokes=new ArrayList<>();
    private boolean parried, precise;
    private int calm;
    private final List<Vec3> brush=new ArrayList<>();
    private Vec3 previous, anchor;
    @Override void passive(ServerPlayer p,long now) {
        strokes.removeIf(s->now>=s.expires || s.from.distanceToSqr(chest(p))>324);
        if (action==0 && p.onGround() && previous!=null && previous.distanceToSqr(p.position())<.0025) {
            if (calm<20 && ++calm==20) sound(p,chest(p),accent(),.65f,1.95f);
        } else calm=0;
        previous=p.position();
        if (now%8==0) {
            for (var s:strokes) sign(p,60,9,s.from,s.to);
            if (calm==20) sign(p,61,9,chest(p),forward(p));
        }
    }
    @Override void beginMove(ServerPlayer p,long now) {
        precise=calm==20;
        calm=0;
    }
    @Override void stage(ServerPlayer p,int ticks) {
        brush.clear();
        brush.add(chest(p));
        sign(p,62,ticks,chest(p),point(p,12));
        sign(p,89,ticks+16,chest(p),point(p,12));
        for (var s:strokes) sign(p,64,ticks,s.from,s.to);
    }
    @Override void prepare(ServerPlayer p,int age) {
        if (age==0 && action==3) { parried=false; brace(p,7); }
        if (action==6) still(p);
        if (action==7 && age<=45 && age%5==0) {
            Vec3 tip=point(p,age==0?12:8);
            Vec3 last=brush.getLast();
            if (tip.distanceToSqr(last)<.36 || clip(p,last,tip).getType()!=HitResult.Type.MISS) return;
            brush.add(tip);
            sign(p,64,54-age,last,tip);
            sound(p,tip,accent(),.5f,.74f+age*.018f);
        }
    }
    @Override void counter(ServerPlayer p,LivingEntity attacker) { parried=true; }
    private void write(ServerPlayer p,Vec3 a,Vec3 b) {
        if (strokes.size()==3) strokes.removeFirst();
        strokes.add(new Stroke(a,b,p.level().getGameTime()+120));
        sign(p,60,10,a,b);
    }
    @Override void strike(ServerPlayer p,SchoolScore.Beat beat,Vec3 a,Vec3 b,double damage) {
        if (action==3 && parried) { b=point(p,6); damage*=1.25; }
        if (action==5) propel(p,forward(p).scale(1.1).add(0,.08,0));
        if (precise && (action==1 || action==10)) b=point(p,beat.reach()+3);
        if (action==6 || action==7) {
            for (var s:strokes) if (visible(p,s.from,18)) {
                Vec3 tip=clip(p,s.from,s.to).getLocation();
                sign(p,63,13,s.from,tip);
                for (var e:cut(p,s.from,tip,1,damage)) stun(p,e,13,false);
            }
            strokes.clear();
            if (action==7) {
                if (p.isShiftKeyDown()) brush.add(a);
                for (int i=1;i<brush.size();i++) {
                    Vec3 from=brush.get(i-1);
                    if (!visible(p,from,16)) continue;
                    Vec3 to=clip(p,from,brush.get(i)).getLocation();
                    sign(p,63,20,from,to);
                    cut(p,from,to,i==1?beat.width():.75,damage);
                }
                brush.clear();
                return;
            }
        }
        for (var e:cut(p,a,b,beat.width(),damage)) {
            if (precise || parried && action==3) slow(e,30,3);
        }
        if (action==1 || action==2 || action==5 || action==10 && combo==1) write(p,a,b);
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

    static NeveSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new NeveSkills()); }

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
        if (s == null || s.style() != StyleId.NEVE || !enabled(s.mode(), key)) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.NEVE) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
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
            sound(p,p.position(),SoundEvents.AMETHYST_BLOCK_CHIME,.75f,1.1f);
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
        anchor=chest(p);
        aim=forward(p).scale(-1);
        propel(p,aim.scale(1.28).add(0,.18,0));
        sign(p,65,20,anchor,aim);
    }

    private void follow(ServerPlayer p) {
        if (visible(p,anchor,9)) {
            Vec3 dst=anchor.add(0,-1.05,0);
            Vec3 delta=dst.subtract(p.position());
            if (p.level().noCollision(p,p.getBoundingBox().expandTowards(delta))) {
                Vec3 old=chest(p);
                p.connection.teleport(dst.x,dst.y,dst.z,p.getYRot(),p.getXRot());
                anchor=old;
                propel(p,Vec3.ZERO);
            }
        }
    }

    private void travel(ServerPlayer p,int age,double power) {
        p.fallDistance = 0;
        if (action==LEAP) {
            if (age==5) propel(p,new Vec3(0,p.getDeltaMovement().y,0));
            if (age>=20) { write(p,chest(p),anchor); settle(p); }
        } else if (age==3) {
            Vec3 end=clip(p,chest(p),anchor).getLocation();
            sign(p,63,10,chest(p),end);
            cut(p,chest(p),end,.9,power*DIVE_POWER);
            write(p,chest(p),end);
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
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.neve_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    @Override boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "neve_" + id);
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
