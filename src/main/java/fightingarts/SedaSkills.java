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

    @Override SchoolScore score() { return SCORE; }
    @Override SoundEvent accent() { return SoundEvents.PLAYER_ATTACK_SWEEP; }

    private Vec3 vertex, hinge, red, violet, center, origin, echoFrom, echoTo;
    private long expires;
    private double turn;
    @Override void passive(ServerPlayer p,long now) {
        if (now>=expires) { red=violet=null; return; }
        if (now%5==0) {
            if (red!=null) sign(p,50,6,red,chest(p));
            if (violet!=null) sign(p,51,6,violet,chest(p));
        }
    }
    @Override void stage(ServerPlayer p,int ticks) {
        center=point(p,3);
        Vec3 cross=side(p).scale(3);
        if (!visible(p,red,10)) red=center.add(cross);
        if (!visible(p,violet,10)) violet=center.subtract(cross);
        expires=start+60;
        vertex=chest(p);
        sign(p,52,56,red,violet);
        sign(p,88,68,red,violet);
    }
    @Override void prepare(ServerPlayer p,int age) {
        if (action==7 && age>0 && age<56 && age%6==0) {
            if (age<=24) vertex=point(p,1.35);
            sign(p,86,7,red,vertex);
            sign(p,87,7,violet,vertex);
        }
        if (action==2 && age==8) propel(p,side(p).scale(.52).add(0,.12,0));
        if (action==5 && age%5==2 && age<=18) {
            Vec3 lateral=side(p).scale(age<10?.34:-.34);
            propel(p,lateral.add(0,.08,0));
        }
    }
    @Override void strike(ServerPlayer p,SchoolScore.Beat note,Vec3 a,Vec3 b,double damage) {
        char hand=note.gesture();
        if (hand=='A' || hand=='X') {
            double off=SantoryuSkills.swordDamage(p,StyleWeapons.of(p).getItem(1))*note.damage();
            damage=hand=='A'?off:(damage+off)*.5;
        }
        if (action==2 && awake) {
            if (hand=='R') hinge=a.lerp(b,.6);
            else if (visible(p,hinge,6)) {
                Vec3 diagonal=hinge.subtract(a).normalize().scale(note.reach());
                b=clip(p,a,a.add(diagonal)).getLocation();
            }
        }
        if (action==6) {
            if (hand=='A') {
                echoFrom=a; echoTo=b;
                sign(p,53,14,a,b);
            } else {
                a=echoTo; b=echoFrom;
                if (!visible(p,a,12)) return;
            }
        }
        if (action==7) {
            if (hand=='X') {
                sign(p,54,17,red,violet);
                for (var e:disk(p,center,3,damage)) stun(p,e,11,false);
                // The X also closes the triangle laid down with both weapon hands.
                double area=orient(red,violet,vertex);
                if (Math.abs(area)>.1) for (var e:around(p,center,13)) {
                    Vec3 pos=Bodies.feet(e);
                    if (done.contains(e.getUUID()) || !Bodies.sees(p,e)) continue;
                    if (orient(red,violet,pos)*area>=0 && orient(violet,vertex,pos)*area>=0
                            && orient(vertex,red,pos)*area>=0 && hit(p,e,damage,"7")) {
                        done.add(e.getUUID());
                        stun(p,e,15,false);
                    }
                }
            } else {
                Vec3 blade=hand=='A'?red:violet;
                if (visible(p,blade,12)) {
                    cut(p,blade,clip(p,blade,center).getLocation(),1.1,damage);
                    cut(p,blade,clip(p,blade,vertex).getLocation(),.6,damage);
                }
            }
        }
        if (action==5) {
            sign(p,hand=='A'?50:51,7,a,b);
            for (var e:disk(p,a,3.8,damage)) gather(e,point(p,1.9));
        } else cut(p,a,b,note.width(),damage);
        if (hand=='X') {
            if (visible(p,red,12) && visible(p,violet,12)) {
                sign(p,54,11,red,violet);
                for (var e:cut(p,red,clip(p,red,violet).getLocation(),.72,damage)) stun(p,e,10,false);
            }
            red=violet=null;
        } else if (action!=7) {
            Vec3 offset=side(p).scale(hand=='A'?1.15:-1.15);
            Vec3 end=clip(p,a,b.add(offset)).getLocation();
            if (hand=='A') red=end; else violet=end;
            expires=start+70;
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

    static SedaSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> new SedaSkills()); }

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
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, move(key).energy())) return;
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        p.getPersistentData().putLong(PREFIX + key, now + move(key).cooldown());
        k.limit = key == LEAP ? 48 : SCORE.beats(key,0,k.awake).getLast().length();
        if (key == LEAP) {
            if (p.isFallFlying()) p.stopFallFlying();
            k.launch(p);
            sound(p,p.position(),SoundEvents.PLAYER_ATTACK_SWEEP,.75f,1.1f);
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

    private static double orient(Vec3 a,Vec3 b,Vec3 c) {
        return (b.x-a.x)*(c.z-a.z)-(b.z-a.z)*(c.x-a.x);
    }

    private void launch(ServerPlayer p) {
        p.fallDistance = 0;
        origin=chest(p);
        center=point(p,3);
        turn=p.isShiftKeyDown()?-1:1;
        aim=origin.subtract(center);
        if (aim.lengthSqr()<1) aim=forward(p).scale(-2);
        propel(p,side(p).scale(.62).add(0,.14,0));
    }

    private void follow(ServerPlayer p) {
        propel(p,origin.subtract(chest(p)).normalize().scale(.79));
    }

    private void travel(ServerPlayer p,int age,double power) {
        p.fallDistance = 0;
        if (action==LEAP) {
            if (age>=15) { settle(p); return; }
            Vec3 next=center.add(aim.yRot((float)(turn*(age+1)*Math.PI/15)));
            Vec3 velocity=next.subtract(chest(p)).multiply(1,0,1);
            propel(p,velocity.normalize().scale(Math.min(.82,velocity.length())).add(0,p.getDeltaMovement().y,0));
            if (age%3==0) sign(p,55,6,center,chest(p));
        } else if (age==3) {
            Vec3 tip=clip(p,chest(p),origin).getLocation();
            sign(p,54,13,chest(p),tip);
            cut(p,chest(p),tip,1,power*DIVE_POWER);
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
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.seda_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    @Override boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        var kit = StyleWeapons.of(p);
        char hand = action == DIVE || action == DIVE_LAND || beat == null ? 'R' : beat.gesture();
        List<ItemStack> weapons = hand == 'X' ? List.of(kit.getItem(0),kit.getItem(1))
                : List.of(kit.getItem(hand == 'A' ? 1 : 0));
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), weapons), "seda_" + id);
        int old = e.invulnerableTime, energy = SantoryuSkills.energy(p);
        e.invulnerableTime = 0;
        if (!SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, skill, weapons)) {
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
