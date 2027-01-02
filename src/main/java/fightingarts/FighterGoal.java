package fightingarts;

import java.util.*;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;

import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import static fightingarts.MobStyles.*;

/** Keeps target selection with the host. One interruptible action at a time, including defense. */
class FighterGoal extends Goal {
    final Mob mob;
    final StyleId style;
    final ServerLevel level;
    final Map<Integer, Long> ready = new HashMap<>();
    LivingEntity enemy;
    MobTechnique cast;
    Vec3 aim;
    int energy = SantoryuSkills.MAX_ENERGY, charge, pulses, side = 1, blocks, combo;
    long hitAt, guardStart, guardUntil, parryUntil, dashUntil, opening, awakeUntil, recover, guardReady,
            dashReady, focus, giant, marked, lastHit, nextThink;
    String last = "";
    boolean waking, fist;
    String intent = "";
    boolean retreat;
    Vec3 anchor;
    private long switched, noteEnd, clickAt, bleedEnd;
    private int notes;
    private LivingEntity noteTarget, bleeding;
    String action = "idle";

    String clip = "idle";
    long began, contact, ends, lastSync, lastRegen;
    static final String AWAKENED_ONCE = "fightingarts_mob_awakening_spent";
    boolean spent;
    Vec3 lastSeen;
    long sightTick, pressureUntil;
    long reactAt;
    int chain;
    private long lastChoice;
    private long landingDeadline;
    MobBladeFlight flight;
    boolean empowered;
    int strike;

    // What a trained fighter does differently. The values here are those of every ordinary creature.
    double damage() { return DAMAGE.get(); }
    int charges() { return CHARGE.get(); }
    int awakeTicks() { return DURATION.get(); }
    int reaction() { return REACTION.get(); }
    double defense() { return DEFENSE.get(); }
    double precision() { return PARRY.get(); }
    double awakeBelow() { return HEALTH.get(); }
    int dashRest() { return DASH.get(); }
    int chainLength() { return 3; }
    int breather() { return 6+mob.getRandom().nextInt(6); }
    /** How much further a greater body reaches. */
    double extra() { return 0; }
    boolean helpless() { return StyleDefense.disarmed(mob); }
    /** @return whether an action of its own fills this tick */
    boolean art(long now, double d) { return false; }
    void weigh(Decision decision, double d, boolean threat, boolean shield, boolean punish) {}
    /** The ticks before the blow, and a chance to hold it back. */
    int windup(MobTechnique move, int ticks) { return ticks; }
    /** Once per tick before the blow lands. */
    void holding(long now) {}
    void resolved(MobTechnique move, boolean met, boolean hurt) {}

    void animate(String name, long start, long impact, long end) {
        clip = name;
        began = start;
        contact = impact;
        ends = end;
        empowered = awakeUntil > start;
        strike = combo;
        sync();
    }

    void detach() { animate("stop",0,0,0); }

    void sync() {
        lastSync = level.getGameTime();
        PacketDistributor.sendToPlayersTrackingEntity(mob, new MobFrame(mob.getId(), mob.getUUID(),
                style, clip, began, contact, ends, empowered, fist, strike, energy, charge, charges(),
                awakeUntil, awakeTicks(), lastSync,
                flight==null ? null : flight.point(0), flight==null ? null : flight.point(1)));
    }

    void meters(long now) {
        if (lastRegen == now) return;
        lastRegen = now;
        aftermath(now);
        if (flight != null) {
            if (!flight.tick(now,cast==null ? null : enemy)) flight=null;
            sync();
        }
        // An entry belongs to its caster. It must finish even if AI loses its target.
        if (waking) {
            if (style == StyleId.SAQUE) SaqueMob.awaken(mob,now-began);
            if (style == StyleId.TEATRO) TeatroMob.awaken(mob,now-began);
            if (style == StyleId.FLOWERY) FloweryMob.awaken(mob,now-began);
            if (style == StyleId.DIABLE) DiableMob.awaken(mob,now-began);
            if (now >= hitAt) {
                waking = false;
                energy = SantoryuSkills.MAX_ENERGY;
                awakeUntil = now + awakeTicks();
                action = "idle";
                animate(action,now,now,now);
                recover = now+1;
                StyleVoices.awakened(mob, style);
            } else if (now-lastSync>=5) sync();
            return;
        }
        if (landingDeadline>0) {
            if (now>=landingDeadline || now>began+2 && mob.onGround()) landingDeadline=0;
            else if (now+2>ends) {
                ends=now+2;
                recover=Math.max(recover,ends);
                sync();
            }
        }
        if (dashUntil == now && now > 0)
            CombatFeedback.mob(mob,style,CombatFeedback.Kind.DASH_END,mob.position(),mob.getDeltaMovement().normalize());
        if (now >= guardUntil && now >= focus && cast == null && !waking) {
            int rate = REGEN.get();
            int gain = rate == -1 ? (awakeUntil > now
                    ? (now % 20 % 7 == 0 ? 1 : 0) : (now % SantoryuSkills.PASSIVE_INTERVAL == 0 ? 1 : 0))
                    : MatterSkills.drainForTick(rate, now % 20);
            energy = Math.min(SantoryuSkills.MAX_ENERGY, energy + gain);
        }
        if (focus > now && (focus - now) % 2 == 0) {
            energy = Math.max(0,energy - 1);
            if (energy == 0) focus = 0;
        }
        if (enemy == null && now >= ends && now - lastSync >= 20) animate("rest",0,0,0);
        else if ((enemy != null || now < ends) && now - lastSync >= 5) sync();
    }

    void gainCharge(int count, long now) {
        if (!spent && !waking && now >= awakeUntil) charge = Math.min(charges(), charge + count);
    }

    FighterGoal(Mob mob, StyleId style) {
        this.mob = mob;
        spent = mob.getPersistentData().getBoolean(AWAKENED_ONCE);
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
        lastSeen = null;
        reactAt = level.getGameTime()+reaction()+mob.getRandom().nextInt(4);
        chain = 0;
        pressureUntil = 0;
        mob.getNavigation().stop();
        side = mob.getRandom().nextBoolean() ? 1 : -1;
    }

    @Override public void stop() {
        mob.setAggressive(false);
        clickAt=0;
        if (!waking && level.getGameTime() >= ends && enemy != null) animate("rest",0,0,0);
        cast = null;
        enemy = null;
        guardUntil = dashUntil = opening = marked = 0;
        intent = "";
        combo = blocks = 0;
        if (!waking) action = "idle";
        mob.getNavigation().stop();
    }

    @Override public void tick() {
        if (!canUse()) { stop(); return; }
        // Commit to a live target until the sequence finishes. Never retarget a pending hit.
        if (enemy != mob.getTarget() && (cast == null || enemy == null || !enemy.isAlive()
                || enemy.level()!=level || !mob.canAttack(enemy) || mob.isAlliedTo(enemy))) { stop(); start(); }
        long now = level.getGameTime();
        double d = mob.distanceTo(enemy)-extra();
        boolean visible = mob.hasLineOfSight(enemy);
        if (visible) {
            if (now-sightTick>10 && (lastSeen!=null || reactAt!=0 && now>reactAt)) reactAt=now+reaction();
            lastSeen = enemy.position();
            sightTick = now;
            mob.getLookControl().setLookAt(enemy, 25, 22);
            mob.lookAt(enemy, 24, 20);
            mob.setYBodyRot(mob.getYRot());
        }
        meters(now);
        if (waking) return;
        if (helpless()) {
            if (!action.equals("disarmed")) {
                clickAt=0;
                flight=null;
                landingDeadline=0;
                animate("idle",now,now,now);
            }
            guardUntil = 0;
            cast = null;
            mob.setAggressive(false);
            action = "disarmed";
            if (visible && d < 4) walk(-.65f, .4f);
            return;
        }
        if (art(now,d)) return;
        if (cast != null) {
            holding(now);
            prepare(now);
            int debit = cast.debit(style, now - began);
            if (cast.id().equals("chuva_punhos") && now >= hitAt && pulses > 0) debit += 5;
            if (energy < debit) {
                cast = null;
                mob.setAggressive(false);
                animate("idle",now,now,now);
                return;
            }
            energy -= debit;
            if (now >= hitAt && (!projectile() || flight==null || flight.resolved)) impact(now);

            return;
        }
        if (now < dashUntil || now < guardUntil || now < recover || flight!=null || landingDeadline>0) return;
        if (!visible) {
            if (lastSeen!=null && now-sightTick<=50 && now%10==0)
                mob.getNavigation().moveTo(lastSeen.x,lastSeen.y,lastSeen.z,1.05);
            else if (now-sightTick>50) mob.getNavigation().stop();
            return;
        }
        if (now < reactAt || now < nextThink) return;
        nextThink = now + 3 + mob.getRandom().nextInt(3);
        if (now < pressureUntil) {
            if (d<4) walk(-.4f,.65f);
            return;
        }
        var other = opponent(enemy);
        // Use visible telegraphs, never the opponent's scheduled impact or next decision.
        boolean facing = enemy.getLookAngle().dot(direction().reverse()) > .55;
        boolean attacking = facing && (enemy instanceof Mob attacker && attacker.isAggressive() && d<8
                || enemy.swinging && d<4 || enemy instanceof ServerPlayer player && playerSwing(player,now));
        boolean shield = enemy.isBlocking() || other != null && other.guardStart<=now && other.guardUntil > now
                || enemy instanceof ServerPlayer p && StyleDefense.guarding(p);
        boolean threat = attacking || (enemy.swinging && d < 4)
                || enemy.isUsingItem() && enemy.getUseItem().getItem() instanceof net.minecraft.world.item.ProjectileWeaponItem && d>4 && facing;
        if (!threat && now % 4 < 2) threat = !level.getEntitiesOfClass(Projectile.class,
                mob.getBoundingBox().inflate(4), p -> p.getOwner() != mob && mob.hasLineOfSight(p)
                && p.getDeltaMovement().dot(mob.getEyePosition().subtract(p.position())) > .5).isEmpty();
        boolean punish = opening > now || StyleDefense.disarmed(enemy) || SantoryuSkills.stunned(enemy)
                || enemy.hurtTime > 0 && !shield;
        boolean awake = awakeUntil > now;
        boolean exposed = energy < 45 || shield || threat;
        double ideal = FighterFootwork.spacing(style,fist,exposed,punish);
        boolean makeSpace = !punish && d < ideal - .55;
        var decision = new Decision(mob, enemy, style, energy, awake, fist);
        var scores = decision.scores;
        double hp = mob.getHealth() / mob.getMaxHealth();
        if (!spent && !awake && charge >= charges() && mob.onGround() && d <= 15
                && (hp <= awakeBelow() || punish || enemy.getHealth() < enemy.getMaxHealth() * .35)
                && (!threat || punish)) scores.put("awaken", 150.);
        if (now >= guardReady && energy >= StyleDefense.ENERGY_COST && !punish && (threat || d < 3.6)) {
            double chance = defense() * (threat ? 1 : .17);
            if (mob.getRandom().nextDouble() < chance) scores.put("guard", threat ? 120. : 58.);
        }
        if (now >= dashReady && energy >= 15 && mob.onGround() && (threat || shield || d < 3 || d > 6))
            scores.put("dash", threat ? 99. : shield ? 82. : energy < 45 ? 65. : 19.);
        int mask = MASK.get(style).get();
        for (var move : MobTechnique.kit(style)) {
            if (!move.allowed(style,awake) || !move.allowed(style,false) && now + move.duration(style,true,combo) > awakeUntil
                    || move.slot() > 0 && (mask & (1 << (move.slot()-1))) == 0
                    || energy < move.debit(style,0) || d > move.reach(style) || ready.getOrDefault(move.slot(), 0L) > now) continue;
            double score = move.slot() == 0 ? 34 : 40 + mob.getRandom().nextInt(22);
            if (move.slot()==0 && !shield && (energy<60 || combo>0 && now-lastHit<30)) score+=36;
            if (move.slot()>0 && energy-move.debit(style,0)<StyleDefense.ENERGY_COST
                    && !punish && enemy.getHealth()>move.damage()) score-=24;
            if (move.windup()>=10 && d>4 && enemy.getDeltaMovement().horizontalDistance()>.2 && !punish) score-=25;
            if (move.effect()==MobTechnique.Effect.LEAP && !mob.onGround() && mob.getDeltaMovement().y>0) continue;
            if (style==StyleId.MATERIA && move.slot()==0 && d>=3 && d<=5) score+=30;
            if (style==StyleId.ESGRIMA && move.id().equals("bainha") && d>4 && !shield) score+=20;
            if (move.ultimate()) score += 26;
            if (style == StyleId.ESGRIMA && notes > 0 && enemy == noteTarget && combo == 2 && move.slot()==0)
                score += 24 + notes*9;
            if (move.id().equals(last)) score -= 12;
            if (energy - move.debit(style,0) < 35 && !punish && !move.ultimate()) score -= 29;
            if (shield || blocks >= 2) score -= 22;
            if (punish) score += move.windup() <= 6 ? 32 : 5;
            if (move.damage() >= enemy.getHealth()) score += 25 - move.windup();
            score += switch (move.effect()) {
                case RUSH, LEAP, PULL -> d > 3.5 ? 26 : -27;
                case RECALL -> d < 4 && !punish ? 35 : -95;
                case BREAK, PIERCE -> shield || blocks >= 2 ? 65 : 0;
                case ROOT, POOL, FIELD, DOMAIN, RAIN -> enemy.getDeltaMovement().horizontalDistance() < .12 ? 14 : -10;
                case STUN, THROW, PUSH -> punish ? 20 : 3;
                case MARK, FOCUS, GIANT -> hp > .25 && d > 3 ? 18 : -18;
                default -> 0;
            };
            if (style == StyleId.SAQUE) score += switch (move.id()) {
                // Every opening is a place to appear in.
                case "iai" -> d > 3.4 ? 34 : -16;
                case "recuo" -> makeSpace ? 58 : d < 3 ? 12 : -20;
                case "pisada" -> d < 7 ? 16 : 0;
                case "viagem" -> threat || shield ? 40 : d > 6 ? 26 : -8;
                case "ziguezague" -> d > 3 ? 28 : 6;
                case "corte_rubro" -> d > 5 ? 30 : -30;
                default -> 0;
            };
            if (style == StyleId.FLOWERY) score += switch (move.id()) {
                // The kick likes the bamboo in between, and hates a raised guard.
                case "jarona" -> (FloweryGarden.planted(mob) ? 34 : 8) - (shield ? 40 : 0);
                case "bambuzal" -> d > 2 && d < 8 && !FloweryGarden.planted(mob) ? 24 : -30;
                case "espinheiro" -> d > 4 ? 30 : -6;
                case "amigos" -> d < 11 ? 30 : -10;
                default -> 0;
            };
            if (style == StyleId.TEATRO) {
                int petals = PaperProps.petals(mob,enemy);
                score += switch (move.id()) {
                    // The kick is worth what the lies left behind.
                    case "voadora" -> petals*13 - 10;
                    case "duble" -> threat || makeSpace ? 62 : d < 4 ? 8 : -24;
                    case "papelao" -> d > 2.5 && d < 7 && !PaperProps.walled(mob) ? 26 : -40;
                    case "elenco" -> d < 10 ? 30 : -10;
                    default -> 0;
                };
            }
            if (move.effect() == MobTechnique.Effect.LEAP) {
                if (makeSpace) score += 64;
                else if (Math.abs(d-ideal)<1.2) score -= 38;
            }
            if (move.effect() == MobTechnique.Effect.RUSH && makeSpace) score -= 75;
            if (move.windup() >= 15) {
                if (threat || !punish && d < 3) score -= 45;
                else if (punish || d > 6 || enemy.getDeltaMovement().horizontalDistance()<.05) score += 22;
            }
            if (style == StyleId.KUNGFU) {
                boolean switchNeeded = move.stanceBound() && move.fist()!=fist;
                if (switchNeeded && now < switched + 12 && switched != 0) continue;
                if (switchNeeded) score -= 7;
                score += switch (move.id()) {
                    case "palma" -> makeSpace || d < 1.7 ? 52 : -10;
                    case "onda" -> d > 4 ? 35 : -15;
                    case "chave" -> punish || shield ? 41 : -6;
                    case "calcanhar" -> punish || d < 2.8 ? 32 : 0;
                    case "poca" -> d < 4 || enemy.getDeltaMovement().horizontalDistance()<.08 ? 26 : -16;
                    case "afogamento" -> d > 5 ? 24 : -6;
                    default -> 0;
                };
                if (intent.equals(move.id())) score += 70;
            }
            scores.put(move.id(), score);
        }
        weigh(decision,d,threat,shield,punish);
        var legal = Set.copyOf(scores.keySet());
        NeoForge.EVENT_BUS.post(decision);
        if (!canUse() || mob.getTarget() != enemy || opponent(mob) != this) return;
        String choice = scores.entrySet().stream().filter(e -> legal.contains(e.getKey()) && e.getValue() > 0)
                .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("move");
        action = choice;
        mob.getNavigation().stop();
        switch (choice) {
            case "awaken" -> {
                spent = true;
                mob.getPersistentData().putBoolean(AWAKENED_ONCE,true);
                charge=0;
                waking = true;
                hitAt = now + MobTechnique.awakening(style);
                animate("awaken",now,hitAt,hitAt);
            }
            case "guard" -> {
                boolean precise = attacking && mob.getRandom().nextDouble() < precision();
                long start = precise ? now + mob.getRandom().nextInt(3) : now;
                if (start > now) { guardStart = start; } else guardStart = now;
                guardUntil = guardStart + 9;
                parryUntil = guardStart + (precise ? 2 : 0);
                guardReady = now + 22;
                animate("guard",now,guardStart,guardUntil);
            }
            case "dash" -> {
                side = -side;
                Vec3 path = FighterFootwork.route(mob,enemy,ideal,3.8,side,true);
                Vec3 evade = path.normalize();
                if (travel(path,.13)) {
                    dashUntil = now + 5;
                    energy -= 15;
                    animate("dash",now,now+2,dashUntil);
                    CombatFeedback.mob(mob,style,CombatFeedback.Kind.DASH_START,mob.position(),evade);
                    sound(CombatSounds.DASH.get(), 1);
                }
                dashReady = now + (path.lengthSqr()>0 ? dashRest() : 4);
            }
            case "move" -> {
                if (d > ideal + 1.5) mob.getNavigation().moveTo(enemy, 1.16);
                else walk(d < ideal ? -.55f : .35f, .8f);
                nextThink = now + 4;
            }
            default -> {
                var next = MobTechnique.kit(style).stream().filter(t -> t.id().equals(choice)).findFirst().orElseThrow();
                if (style == StyleId.KUNGFU && next.stanceBound() && next.fist()!=fist) {
                    // Change stance while idle. Recheck target, range and resources after the transition.
                    fist = next.fist();
                    switched = now;
                    combo = 0;
                    intent = choice;
                    action = fist ? "fists" : "kicks";
                    recover = now+4;
                    nextThink = recover;
                    animate(action,now,recover,recover);
                    sound(CombatSounds.SWING_LIGHT.get(),1);
                    return;
                }
                intent = "";
                if (now-lastChoice>45) chain=0;
                lastChoice=now;
                cast = next;
                retreat = makeSpace;
                anchor = null;
                int wait = cast.contactTick(style,combo);
                int held = windup(cast,wait);
                hitAt = now + held;
                aim = enemy.getBoundingBox().getCenter().add(enemy.getDeltaMovement().scale(Math.min(4, cast.windup())));
                energy -= cast.debit(style,0);
                ready.put(cast.slot(), now + cast.lockTicks(style));
                recover = now + held-wait + cast.duration(style,awake,combo);
                if (cast.airborne()) landingDeadline=now+(style==StyleId.KUNGFU ? (awake?80:60) : 160);
                flight=MobBladeFlight.begin(mob,style,choice,combo,aim,now);
                animate(choice, now, hitAt, recover);
                last = choice;
                pulses = 0;
                mob.setAggressive(true);
                if (cast.effect() == MobTechnique.Effect.LEAP) {
                    double landing = retreat ? Math.max(ideal,5.5) : 2.25;
                    travel(FighterFootwork.route(mob,enemy,landing,4.8,side,retreat),.36);
                }
                if (choice.equals("chave")) travel(FighterFootwork.route(mob,enemy,1.8,2,side,false),.25);
                MobEffectsBridge.start(mob,enemy,cast,now);
            }
        }
    }

    static boolean playerSwing(ServerPlayer player,long now) {
        var state=StyleService.current(player);
        return state!=null && state.combo()>0 && now-state.comboStart()<9;
    }

    Vec3 direction() { return enemy.position().subtract(mob.position()).multiply(1,0,1).normalize(); }

    void walk(float forward, float sideways) {
        mob.getMoveControl().strafe(forward, sideways * side);
    }

    private void prepare(long now) {
        long age = now-began;
        if (style == StyleId.SAQUE) SaqueMob.prepare(mob,enemy,cast,aim,hitAt-now,pulses);
        boolean seen = mob.hasLineOfSight(enemy);
        if (seen && pulses == 0 && (cast.id().equals("tres_mares") ? age <= SantoryuSkills.DRAGON_AIM_TICKS
                : now <= hitAt-3 && cast.windup() >= 10))
            aim = enemy.getBoundingBox().getCenter().add(enemy.getDeltaMovement().scale(Math.min(3,hitAt-now)));
        if (!seen) return;
        switch (cast.id()) {
            case "vendaval" -> {
                if (age == 13) PacketDistributor.sendToPlayersTrackingEntity(mob,new SantoryuSkills.Effect(
                        SantoryuSkills.WIND,mob.position(),direction(),mob.getId()));
                if (empowered && age >= 13 && age < 43 && mob.distanceTo(enemy)<10 && !Bodies.unshaken(enemy)) {
                    Vec3 pull = direction().scale(-.09);
                    enemy.push(pull.x,0,pull.z);
                }
            }
            case "chave" -> {
                if (age == 2 && mob.distanceTo(enemy) < 3.7 && !Bodies.unshaken(enemy)) anchor = enemy.position();
                if (anchor != null && mob.distanceTo(enemy)<5) {
                    double turn = KungFu.ease((age-2)/20.);
                    Vec3 center = anchor.add(0,Math.sin(turn*Math.PI)*1.25,0);
                    if (age < 22) {
                        pin(center.add(direction().scale(.44*turn+.68*Math.sin(2*Math.PI*turn))));
                        mob.move(MoverType.SELF,KungFu.grip(enemy,mob.getYRot()).subtract(mob.position()));
                        mob.setDeltaMovement(Vec3.ZERO);
                    } else {
                        mob.move(MoverType.SELF,center.subtract(direction().scale(1.08)).subtract(mob.position()));
                        pin(anchor);
                    }
                    aim = enemy.getBoundingBox().getCenter();
                }
            }
            case "dragoes" -> {
                if (age == 12 && mob.distanceTo(enemy)<=24 && !Bodies.unshaken(enemy)) anchor = enemy.position();
                if (anchor != null && mob.distanceTo(enemy)<30) {
                    pin(anchor.add(0,10*KungFu.ease((age-25)/10.),0));
                    aim = enemy.getBoundingBox().getCenter();
                }
            }
            case "cantiga" -> {
                if ((age==12 || age==22) && mob.distanceTo(enemy)<10)
                    enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,30,age==12?1:3),mob);
            }
            default -> {}
        }
    }

    private void pin(Vec3 point) {
        Vec3 delta = point.subtract(enemy.position());
        if (delta.lengthSqr()>16 || !level.getWorldBorder().isWithinBounds(enemy.getBoundingBox().move(delta))) return;
        enemy.move(MoverType.SELF,delta);
        enemy.setDeltaMovement(Vec3.ZERO);
        enemy.fallDistance = 0;
        enemy.hurtMarked = true;
        SantoryuSkills.stunWithMomentum(enemy,2);
    }

    boolean travel(Vec3 path, double lift) {
        if (path.lengthSqr() < .1) return false;
        Vec3 step = path.scale(lift > .2 ? .14 : .23);
        mob.setDeltaMovement(step.x,lift,step.z);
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
        sound((parry ? CombatSounds.PARRY : CombatSounds.GUARD).get(), 1);

        CombatFeedback.mob(mob,style,parry ? CombatFeedback.Kind.PARRY : CombatFeedback.Kind.BLOCK,
                mob.getEyePosition().add(mob.getLookAngle().scale(.5)), mob.getLookAngle());
        action = parry ? "parry" : "block";
        if (parry) {
            StyleDefense.disarm(attacker, now);
            guardUntil = parryUntil = 0;
            if (attacker == enemy) opening = now + StyleDefense.DISARM_TICKS;
            gainCharge(2, now);
            recover=now+5;
            animate("parry",now,now,recover);

        }
    }

    private boolean projectile() {
        return style==StyleId.ESGRIMA && cast.slot()==1
                || style==StyleId.MATERIA && (cast.slot()==0 || cast.slot()==2 || cast.slot()==4);
    }

    private void impact(long now) {
        var move = cast;
        var effect = move.effect();
        if (style == StyleId.SAQUE) SaqueMob.arrive(mob,enemy,move,aim,pulses,now);
        double d = mob.distanceTo(enemy)-extra();

        mob.setAggressive(false);
        boolean visible = mob.hasLineOfSight(enemy);
        boolean area = switch (effect) {
            case FIELD, POOL, DOMAIN, RAIN, MIST, BURROW, JAWS, CAST -> true;
            default -> false;
        };
        boolean connects = visible && d <= move.range() + .45 && (d <= 3 && !area
                || enemy.getBoundingBox().inflate((area ? 3 : focus > now ? 2 : 1.15)+extra()*.5).contains(aim));
        if (projectile()) connects=visible && flight!=null && flight.hit;
        if (visible) {
            Vec3 point = area ? aim : connects ? enemy.getBoundingBox().getCenter() : aim;
            MobEffectsBridge.impact(mob, enemy, style, move, empowered, point, now, pulses);
            switch (effect) {
                case RECALL -> travel(FighterFootwork.route(mob,enemy,style == StyleId.HIGHWOOD ? 10 : style == StyleId.PISTOLAS ? 9 : 6,5,side,false),style == StyleId.PISTOLAS ? .42 : .2);
                case FOCUS -> focus = now + 160;
                case GIANT -> giant = now + 160;
                case MARK -> marked = now + 300;
                case RUSH, BREAK -> {
                    if ((!projectile() || connects) && d > 3) travel(FighterFootwork.route(mob,enemy,2,Math.min(d-1.7,6),side,false),.1);
                }
                default -> {}
            }
        }
        if (effect == MobTechnique.Effect.LEAP && retreat) connects = false;
        if (move.id().equals("chave") && anchor == null && !Bodies.unshaken(enemy)) connects = false;
        if (visible && style == StyleId.HIGHWOOD && move.slot()!=4 && move.slot()!=6 && move.slot()!=7) {
            MobFlight.fire(this,move,aim,empowered,move.damage()*damage()*(empowered?1.2:1)*(marked>now?1.3:1));
            connects = move.slot()==5;
        } else if (connects && move.damage() > 0 && (effect != MobTechnique.Effect.SLEEP || pulses == 2)) {
            if (effect == MobTechnique.Effect.BREAK && enemy instanceof Mob target) {
                var defender = opponent(target);
                if (defender != null && defender.parryUntil <= now) defender.guardUntil = 0;
            }
            double power = (awakeUntil > now ? 1.2 : 1) * (giant > now ? 1.45 : 1)
                    * (marked > now ? 1.3 : 1) * (opening > now ? 1.25 : 1);
            float amount = (float)(move.damage() * power * damage());
            if (move.slot() == 0 && combo == 2 && now - lastHit <= 35) amount *= 1.5f;
            if (move.id().equals("dragoes") && pulses==0) amount *= 1.25f;
            // The cuts open when the blade is back in its sheath.
            if (move.id().equals("ziguezague") && pulses==4 || move.id().equals("boca") && pulses==1) amount *= 2.6f;
            if (style == StyleId.DIABLE && mob.getHealth() <= mob.getMaxHealth() * Diable.HELL_ON && !mob.isInWater()) amount *= (float) Diable.HELL;
            if (style == StyleId.TEATRO) amount *= (float)(1 + TeatroMob.toll(mob,enemy,move,strike,pulses));
            int previous = enemy.invulnerableTime;
            long guarded = StyleDefense.raised(enemy);
            if ((style==StyleId.KUNGFU || style==StyleId.SAQUE || style==StyleId.TEATRO || style==StyleId.PISTOLAS || style==StyleId.YOYO) && pulses>0) enemy.invulnerableTime=0;
            boolean hurt = Bodies.hurt(enemy, mob.damageSources().mobAttack(mob), amount);
            resolved(move,true,hurt);
            if (hurt) {
                int before = energy;
                reward(move.slot(),now);
                // Many small cuts of one skill do not pay for it, as with the players.
                if ((style==StyleId.SAQUE || style==StyleId.TEATRO || style==StyleId.PISTOLAS || style==StyleId.YOYO) && pulses>1) energy=before;
                if (style==StyleId.TEATRO) TeatroMob.landed(mob,enemy,move,strike,pulses);
                if (style==StyleId.ESGRIMA) {
                    if (enemy!=noteTarget || now>noteEnd) notes=0;
                    noteTarget=enemy;
                    notes=Math.min(5,notes+(effect==MobTechnique.Effect.SLEEP ? 2 : 1));
                    noteEnd=now+240;
                    PacketDistributor.sendToPlayersTrackingEntity(mob,new Esgrima.Fx(Esgrima.Effect.NOTE,
                            mob.getId(),enemy.getId(),now,240,empowered,new Vec3(notes,0,0),Vec3.ZERO));
                    if (move.slot()==0 && strike==2) clickAt=began+Esgrima.CLICK;
                }
                if (effect==MobTechnique.Effect.BLEED) {
                    bleeding=enemy;
                    bleedEnd=now+200;
                }
                if (!Bodies.unshaken(enemy)) applyEffect(effect, now);
            } else {
                enemy.invulnerableTime=previous;
                blocks++;
                if (style==StyleId.FLOWERY) FloweryMob.refused(mob,move,began,guarded);
            }
        } else if (move.damage() > 0) resolved(move,false,false);
        int interval = move.interval(pulses,empowered);
        if ((connects || move.id().equals("giro") || move.id().equals("barragem") || move.id().equals("alma") || move.id().equals("mini_uzi") || move.id().equals("helice") || style==StyleId.SAQUE || move.id().equals("elenco")) && interval > 0 && !StyleDefense.disarmed(mob)) {
            pulses++;
            hitAt = now + interval;
            ends = Math.max(ends,hitAt+2);
            recover = Math.max(recover,ends);
            sync();
            if (!area && effect != MobTechnique.Effect.BOUNCE) aim = enemy.getBoundingBox().getCenter();
            return;
        }
        if (style == StyleId.SAQUE) SaqueMob.leave(mob,enemy,move,now);
        recover = Math.max(ends,now+1);
        ends = recover;
        // Break sustained pressure after a short combo and make room for a response.
        if (++chain>=chainLength()) {
            pressureUntil=recover+breather();
            chain=0;
        }
        cast = null;
        sync();
    }

    void reward(int slot,long now) {
        blocks=0;
        combo=now-lastHit>35 ? 1 : (combo+1)%3;
        lastHit=now;
        opening=0;
        gainCharge(1,now);
        energy=Math.min(SantoryuSkills.MAX_ENERGY,energy+(slot==0
                ? SantoryuSkills.NORMAL_HIT_ENERGY : SantoryuSkills.SKILL_HIT_ENERGY));
        sound(CombatSounds.hit(style, false),1);
    }

    private boolean invalid(LivingEntity target,long expires,long now) {
        return !target.isAlive() || target.level()!=level || now>expires || mob.isAlliedTo(target);
    }

    private void aftermath(long now) {
        if (bleeding!=null) {
            if (invalid(bleeding,bleedEnd,now)) bleeding=null;
            else if ((bleedEnd-now)%20==0) {
                Bodies.hurt(bleeding,mob.damageSources().mobAttack(mob),2*(float)damage());
                PacketDistributor.sendToPlayersTrackingEntity(mob,new EnxadaNetwork.Effect(EnxadaNetwork.Visual.BLOOD,
                        mob.getId(),bleeding.getId(),now,8,bleeding.getBoundingBox().getCenter(),mob.getLookAngle(),2));
            }
        }
        if (noteTarget==null) return;
        if (invalid(noteTarget,noteEnd,now)) { noteTarget=null; notes=0; clickAt=0; return; }
        if (clickAt>0 && now>=clickAt) {
            clickAt=0;
            if (mob.distanceToSqr(noteTarget)>1024 || StyleDefense.disarmed(mob)) return;
            PacketDistributor.sendToPlayersTrackingEntity(mob,new Esgrima.Fx(Esgrima.Effect.SLIT,mob.getId(),
                    noteTarget.getId(),now,12,awakeUntil>now,noteTarget.getBoundingBox().getCenter(),new Vec3(notes,0,0)));
            Bodies.hurt(noteTarget,mob.damageSources().mobAttack(mob),
                    (float)(4*Esgrima.NOTE_POWER*notes*damage()));
            notes=0;
            noteTarget=null;
        }
    }

    private void applyEffect(MobTechnique.Effect effect, long now) {
        // The blow itself may have ended the fight.
        if (enemy == null) return;
        switch (effect) {
            case THROW -> SantoryuSkills.stunWithMomentum(enemy,empowered ? 40 : 30);
            case STUN, SLEEP, ROOT, DOMAIN, BURROW, JAWS, CLEAVE -> SantoryuSkills.stun(enemy,
                    cast.id().equals("calcanhar") ? 60 : effect == MobTechnique.Effect.SLEEP ? 30 : 13);
            case PULL, PUSH, BREAK -> {
                Vec3 v = direction().scale(effect == MobTechnique.Effect.PULL ? -.85 : 1.05);
                enemy.push(v.x,.22,v.z);
                enemy.hurtMarked = true;
            }
            case SILENCE -> StyleDefense.disarm(enemy, now);
            case ELEMENT, SPARK -> enemy.igniteForSeconds(3);
            case POOL, FIELD, MIST -> enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40,1),mob);
            default -> {}
        }
    }

    void sound(SoundEvent sound, float pitch) {
        level.playSound(null, mob, sound, SoundSource.HOSTILE, 1, pitch);
    }
}
