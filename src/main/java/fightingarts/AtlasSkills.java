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
import static fightingarts.Atlas.*;

/**
 * As skills no servidor. So este arquivo decide quem apanha e quanto. Caminho de uma tecla: input (pode?) -> begin (comeca)
 * -> advance (roda uma vez por tick e chama a skill com age = ticks desde o comeco) -> end.
 */
public abstract class AtlasSkills extends SchoolCombat {
    private static final Map<ServerPlayer, AtlasSkills> ACTIVE = new WeakHashMap<>();
    private static final String PREFIX = "fightingarts_atlas_";

    final School kit;
    AtlasSkills(School school) { kit=school; }
    @Override void sign(ServerPlayer p,int shape,int duration,Vec3 a,Vec3 b) {
        fx(p,Effect.SIGN,duration,shape,a,b);
    }
    @Override SchoolScore score() { return kit.score(); }
    @Override SoundEvent accent() {
        return switch(kit.number()) {
            case 9 -> SoundEvents.WOOD_HIT;
            case 10 -> SoundEvents.BELL_BLOCK;
            case 12 -> SoundEvents.CHAIN_HIT;
            case 13 -> SoundEvents.PLAYER_ATTACK_SWEEP;
            case 14 -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case 15 -> SoundEvents.SHIELD_BLOCK;
            case 17 -> SoundEvents.TRIDENT_HIT;
            case 19 -> SoundEvents.ARROW_SHOOT;
            case 21 -> SoundEvents.CHAIN_PLACE;
            case 22 -> SoundEvents.TRIDENT_HIT_GROUND;
            case 24 -> SoundEvents.TRIDENT_RIPTIDE_1.value();
            case 25 -> SoundEvents.WOOD_HIT;
            case 27 -> SoundEvents.SOUL_ESCAPE.value();
            case 29 -> SoundEvents.WARDEN_HEARTBEAT;
            case 31 -> SoundEvents.BELL_RESONATE;
            case 34 -> SoundEvents.GRINDSTONE_USE;
            case 35 -> SoundEvents.MACE_SMASH_GROUND;
            case 37 -> SoundEvents.MACE_SMASH_AIR;
            case 38 -> SoundEvents.BREEZE_SHOOT;
            case 39 -> SoundEvents.AMETHYST_BLOCK_RESONATE;
            case 40 -> SoundEvents.AMETHYST_BLOCK_HIT;
            case 45 -> SoundEvents.CROSSBOW_LOADING_START.value();
            default -> SoundEvents.TRIDENT_RETURN;
        };
    }

    // TECHNIQUES
    static AtlasSkills create(School s) {
        return switch(s.number()) {
            // FACTORY
            case 9 -> new Form9(s);
            case 10 -> new Form10(s);
            case 12 -> new Form12(s);
            case 13 -> new Form13(s);
            case 14 -> new Form14(s);
            case 15 -> new Form15(s);
            case 17 -> new Form17(s);
            case 19 -> new Form19(s);
            case 21 -> new Form21(s);
            case 22 -> new Form22(s);
            case 24 -> new Form24(s);
            case 25 -> new Form25(s);
            case 27 -> new Form27(s);
            case 29 -> new Form29(s);
            case 31 -> new Form31(s);
            case 34 -> new Form34(s);
            case 35 -> new Form35(s);
            case 37 -> new Form37(s);
            case 38 -> new Form38(s);
            case 39 -> new Form39(s);
            case 40 -> new Form40(s);
            case 45 -> new Form45(s);
            default -> throw new IllegalArgumentException(s.name());
        };
    }

    Vec3 origin,center,anchor;
    int meter, taps;
    long expiry, lastTap, nextSpecial;
    boolean held;
    int charge;
    long pressedAt,releasedAt;
    private final Map<UUID,Double> spent=new HashMap<>();

    // Advance the authoritative timeline, including the two animation tracks.
    // Leave eight ticks of warning and never resolve a second contact.
    void release(ServerPlayer p) {
        long now=p.level().getGameTime(), age=now-start;
        if(action!=7 || age<12 || age>=kit.impact()-8) return;
        start=now-kit.impact()+9;
        sync(p);
    }
    boolean repeat(ServerPlayer p,int key,long now) { return false; }
    boolean intercept(ServerPlayer owner, LivingEntity victim) { return false; }
    boolean breakAt(ServerPlayer owner,java.util.function.Predicate<Vec3> touches) {
        if(anchor==null || !touches.test(anchor)) return false;
        anchor=null;
        return true;
    }
    @net.neoforged.bus.api.SubscribeEvent
    static void cover(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if(event.getEntity().level().isClientSide || event.getAmount()<=0 || event.isCanceled() ||
                !(event.getSource().getEntity() instanceof LivingEntity)) return;
        for(var entry:ACTIVE.entrySet()) {
            ServerPlayer owner=entry.getKey();
            LivingEntity victim=event.getEntity();
            if(owner.level()==victim.level() && owner.isAlive() && !owner.isRemoved() &&
                    (owner==victim || owner.isAlliedTo(victim)) && entry.getValue().intercept(owner,victim)) {
                event.setCanceled(true);
                sound(owner,pos(victim),SoundEvents.SHIELD_BLOCK,1,.74f);
                return;
            }
        }
    }
    @net.neoforged.bus.api.SubscribeEvent
    static void heal(net.neoforged.neoforge.event.entity.living.LivingHealEvent event) {
        if(event.getEntity() instanceof ServerPlayer p && ACTIVE.get(p) instanceof Form10 f &&
                !event.isCanceled() && p.level().getGameTime()<f.fasting) {
            f.savedHeal=Math.min(8,f.savedHeal+Math.max(0,event.getAmount()));
            event.setCanceled(true);
        }
    }
    static boolean smash(ServerPlayer attacker,AABB area,java.util.function.Predicate<AABB> test) {
        boolean broken=false;
        for(var entry:ACTIVE.entrySet()) {
            var owner=entry.getKey();
            if(owner==attacker || owner.level()!=attacker.level() || !valid(attacker,owner) || !attacker.canHarmPlayer(owner)) continue;
            var form=entry.getValue();
            broken |= form.breakAt(owner,at->{
                AABB box=new AABB(at,at).inflate(.48);
                if(!area.intersects(box) || !test.test(box) || !form.visible(attacker,at,32)) return false;
                form.sign(owner,69,10,at,forward(owner));
                return true;
            });
        }
        return broken;
    }
    List<net.minecraft.world.entity.projectile.AbstractArrow> arrows(ServerPlayer p,Vec3 spot,double r) {
        return p.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class,
                new AABB(spot,spot).inflate(r),e->e.getOwner()!=p && e.getDeltaMovement().lengthSqr()>.01 &&
                e.position().distanceTo(spot)<r && visible(p,e.position(),18));
    }
    void redirect(ServerPlayer p,net.minecraft.world.entity.projectile.AbstractArrow arrow,Vec3 direction) {
        Vec3 speed=direction.normalize().scale(Math.clamp(arrow.getDeltaMovement().length(),.65,2.4));
        arrow.setDeltaMovement(speed);
        arrow.hurtMarked=true;
        trace(p,arrow.position(),arrow.position().add(speed));
    }
    void control(ServerPlayer p,int key,int age) {
        if(key==9) {
            if(held) { releasedAt=p.level().getGameTime(); charge=(int)Math.clamp(releasedAt-pressedAt,0,80); }
            held=false; return;
        }
        if(key==8 && !held) { held=true; pressedAt=p.level().getGameTime(); }
        if(action==7 && age>=3 && age<kit.impact() && age-lastTap>=5) {
            lastTap=age;
            command(p,age);
        }
    }
    void special(ServerPlayer p) {}
    void order(ServerPlayer p,int key) {}
    void command(ServerPlayer p,int age) { taps=Math.min(3,taps+1); }
    @Override void stage(ServerPlayer p,int ticks) {
        origin=chest(p);
        center=point(p,Math.min(5,score().beats(7,0,true).getFirst().reach()));

        taps=0;
        lastTap=-5;
        sign(p,70,ticks,center,locked);
    }
    LivingEntity first(ServerPlayer p,double reach) {
        return line(p,chest(p),point(p,reach),.75).stream().min(java.util.Comparator.comparingDouble(e->e.distanceToSqr(p))).orElse(null);
    }
    void zone(ServerPlayer p,Vec3 at,double r,int life) { sign(p,50,life,at,new Vec3(r,0,0)); }
    List<LivingEntity> burst(ServerPlayer p,Vec3 at,double r,double damage) {
        zone(p,at,r,12);
        return disk(p,at,r,damage);
    }
    void trace(ServerPlayer p,Vec3 a,Vec3 b) { sign(p,40,9,a,b); }
    @Override void drawBeat(ServerPlayer p,Vec3 a,Vec3 b) {
        if(beat==null || action==0) trace(p,a,b);
        else super.drawBeat(p,a,b);
    }
    @Override void prepare(ServerPlayer p,int age) {
        if(action==7 && age==kit.impact()-8) sign(p,75,16,center,locked);
    }
    @Override void beginMove(ServerPlayer p,long now) { beat=null; }
    @Override void passive(ServerPlayer p,long now) {
        if(anchor!=null && (now>=expiry || anchor.distanceToSqr(p.position())>400)) anchor=null;
        if(anchor!=null && now%6==0) sign(p,51,7,anchor,forward(p));
    }
    void place(ServerPlayer p,Vec3 pos,int life) { anchor=pos; expiry=p.level().getGameTime()+life; sign(p,51,8,pos,forward(p)); }
    static Vec3 pos(LivingEntity e) { return Bodies.box(e).getCenter(); }
    void buff(LivingEntity p,net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> type,int ticks,int rank) {
        p.addEffect(new MobEffectInstance(type,ticks,rank,false,false,true));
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

    static AtlasSkills of(ServerPlayer p) { return ACTIVE.computeIfAbsent(p, x -> create(school(StyleService.current(p)))); }

    private static long ready(ServerPlayer p, int key) { return p.getPersistentData().getLong(PREFIX + key); }

    static void reset(ServerPlayer p) {
        for (int i = 1; i <= 7; i++) p.getPersistentData().remove(PREFIX + i);
        var k = ACTIVE.get(p);
        if (k == null) return;
        ACTIVE.remove(p);
        sync(p);
    }

    @Override boolean plantFeet() {
        return switch(kit.number()) {
            case 10,17,21,31,35,45 -> true;
            default -> false;
        };
    }
    abstract int gauge();
    private int displayed;
    private Status snapshot(ServerPlayer p) {
        long[] ready = new long[8];
        ready[0]=displayed=gauge();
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
        return (landed || fliesAlone(action)) && p.level().getGameTime() - start >= score().release(action, combo, awake);
    }

    static void leave(ServerPlayer p) {
        var k = ACTIVE.remove(p);
        if (k == null) return;
        k.action = 0;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, k.snapshot(p));
    }

    void end(ServerPlayer p) {
        action = combo = 0;
        sync(p);
    }

    static void input(ServerPlayer p, int key) {
        StyleState s = StyleService.current(p);
        if (s == null || s.style() != StyleId.ATLAS || !s.phase().equals("ACTIVE")) return;
        var k = of(p);
        long now = p.level().getGameTime();
        if (!StyleService.canAct(p, StyleId.ATLAS) || StyleDefense.disarmed(p) || StyleDefense.guarding(p) || CombatConsumables.using(p)
                || p.containerMenu != p.inventoryMenu || SlowField.slowed(p)) return;
        if(key==10 && (k.action==0 || k.action==7) && now>=k.nextSpecial) { k.nextSpecial=now+6; k.special(p); return; }
        if(k.action==7 && key>=1 && key<=3) { if(now>=k.nextSpecial) { k.nextSpecial=now+5; k.order(p,key); } return; }
        if(key==7 && k.action==7) { k.release(p); return; }
        if(key>=1 && key<=6 && enabled(s.mode(),key) && (now<ready(p,key) || k.action==7) && now>=k.nextSpecial &&
                k.repeat(p,key,now)) { k.nextSpecial=now+6; return; }
        if(key==8 || key==9) { k.control(p,key,(int)(now-k.start)); return; }
        if(!enabled(s.mode(),key)) return;
        if (k.action != 0 && k.action != DIVE_LAND && !k.open(p)) {
            // Tecla apertada um pouco antes espera a vez.
            k.queued = key;
            k.queuedUntil = now + QUEUE_TICKS;
            return;
        }
        if (now < ready(p, key) || key == LEAP && p.getAbilities().flying) return;
        if (s.mode() == StyleMode.SIMPLE ? !SantoryuSkills.spendStyleCharge(p, now) : !SantoryuSkills.spendEnergy(p, k.kit.moves()[key-1].energy())) return;
        CombatBuffer.clear(p);
        k.begin(p, s, key, now);
        p.getPersistentData().putLong(PREFIX + key, now + k.kit.moves()[key-1].cooldown());
        k.limit = key == LEAP ? k.flight() : k.score().beats(key,0,k.awake).getLast().length();
        if (key == LEAP) {
            if (p.isFallFlying()) p.stopFallFlying();
            k.launch(p);
            sound(p,p.position(),k.accent(),.65f,1.25f);
        }
        sync(p);
        k.advance(p, now);
    }

    private void begin(ServerPlayer p, StyleState s, int key, long now) {
        resetGuard();
        spent.clear();
        if(key!=BASIC || now-releasedAt>3) charge=0;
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
        if(k.held && now-k.pressedAt==6 && k.kit.number()==9) sound(p,chest(p),SoundEvents.TRIDENT_RETURN,.8f,1);
        if(k.held && now-k.pressedAt==13 && k.kit.number()==9) sound(p,chest(p),SoundEvents.TRIDENT_RETURN,.8f,1.75f);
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
        if(!CombatRestrictions.blocksCombatActions(p) && !StyleDefense.disarmed(p)) k.passive(p, now);
        if(k.displayed!=k.gauge()) sync(p);
    }

    static double power(ServerPlayer p) { double base=SantoryuSkills.swordDamage(p, StyleWeapons.of(p).getItem(0)); return of(p).kit.number()==45?Math.max(base,6):base; }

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

    int flight() { return 22; }
    void launch(ServerPlayer p) { p.fallDistance=0; aim=chest(p); jump(p); sign(p,40,10,aim,aim.add(p.getDeltaMovement().scale(4))); }
    abstract void jump(ServerPlayer p);
    void follow(ServerPlayer p) { aim=chest(p); propel(p,p.getLookAngle().scale(.95)); }
    void travel(ServerPlayer p,int age,double power) {
        p.fallDistance=0;
        if(action==DIVE && age==3) {
            Vec3 b=point(p,2);
            sign(p,40,8,aim,b);
            cut(p,aim,b,1,power*1.65);
        }
        if(age>4 && (p.onGround() || p.isInWater())) settle(p);
    }

    private void settle(ServerPlayer p) {
        action = DIVE_LAND;
        start = p.level().getGameTime();
        limit = 10;
        sync(p);
    }

    /**
     * O unico jeito de dar dano. id vira a mensagem de morte death.attack.fightingarts.atlas_ID, nos dois arquivos de idioma.
     * Devolve false quando o golpe foi defendido ou nao valeu: nesse caso nao empurre nem atordoe.
     */
    @Override boolean hit(ServerPlayer p, LivingEntity e, double damage, String id) {
        if (!valid(p, e)) return false;
        boolean skill = !id.equals("basic");
        var chain = skill ? chains.computeIfAbsent(e, x -> new Chain()) : chains.get(e);
        if (skill) damage *= chainShare(chain.moves.size() - (chain.moves.contains(id) ? 1 : 0));
        if(action==7) {
            double cap=e instanceof ServerPlayer ? .45*e.getMaxHealth() : 9*power(p);
            damage=Math.min(damage,cap-spent.getOrDefault(e.getUUID(),0.0));
            if(damage<=.001) return false;
        }
        ItemStack weapon = StyleWeapons.of(p).getItem(0);
        var source = StyleDeathMessage.source(StyleWeaponEffects.source(p.damageSources().playerAttack(p), List.of(weapon)), "atlas" + kit.number() + "_" + id);
        int old = e.invulnerableTime, energy = SantoryuSkills.energy(p);
        e.invulnerableTime = 0;
        if (!SantoryuSkills.hitWithWeapon(p, e, source, (float) damage, skill, List.of(weapon))) {
            e.invulnerableTime = old;
            return false;
        }
        // Um grupo de inimigos nao paga a skill inteira de volta.
        if (skill && ++repaid > REPAID_BLOWS) SantoryuSkills.spendEnergy(p, Math.max(0, SantoryuSkills.energy(p) - energy));
        if(action==7) spent.merge(e.getUUID(),damage,Double::sum);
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
