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
/** Shared target and counter rules for the six weapon schools. All state belongs to one active kit. */
abstract class SchoolCombat {
    int action, combo, limit;
    long start, last = -1;
    boolean awake, landed;
    int repaid, queued;
    long queuedUntil;
    Vec3 aim = Vec3.ZERO;
    final Set<UUID> done = new HashSet<>();
    final Map<LivingEntity, Chain> chains = new HashMap<>();
    static final class Chain {
        final Set<String> moves = new HashSet<>();
        long until;
        int stuns;
    }

    abstract boolean hit(ServerPlayer p, LivingEntity e, double damage, String id);
    abstract void sign(ServerPlayer p, int shape, int duration, Vec3 a, Vec3 b);
    abstract SchoolScore score();
    abstract SoundEvent accent();
    abstract void strike(ServerPlayer p, SchoolScore.Beat beat, Vec3 origin, Vec3 end, double power);
    abstract void stage(ServerPlayer p,int ticks);

    // A persistent object cannot punch through a wall built after placement.
    boolean visible(ServerPlayer p,Vec3 at,double range) {
        return at != null && at.distanceToSqr(chest(p)) <= range*range
                && clip(p,chest(p),at).getType() == HitResult.Type.MISS;
    }

    List<LivingEntity> disk(ServerPlayer p,Vec3 at,double radius,double damage) {
        var victims = new ArrayList<LivingEntity>();
        if (!visible(p,at,20)) return victims;
        for (var e : around(p,at,radius)) {
            if (done.contains(e.getUUID()) || !Bodies.sees(p,e) ||
                    Math.abs(Bodies.box(e).getCenter().y-at.y)>3) continue;
            if (hit(p,e,damage,action==10 ? "basic" : action>=11 ? "dive" : Integer.toString(action))) {
                done.add(e.getUUID());
                victims.add(e);
            }
        }
        return victims;
    }

    void passive(ServerPlayer p, long now) {}
    void beginMove(ServerPlayer p, long now) {}
    void prepare(ServerPlayer p, int age) {}
    Vec3 locked;
    SchoolScore.Beat beat;

    boolean plantFeet() { return true; }

    void technique(ServerPlayer p, int age, double power) {
        var notes = score().beats(action,combo,awake);
        if (age == 0 && action == 7) {
            locked = p.getLookAngle();
            // Each contact warns for its own range and width. Negative shapes are
            // previews, leaving positive shape IDs exclusively for actual strikes.
            stage(p, notes.getFirst().tick());
            sound(p,p.position(),accent(),1,.55f);
        }
        if (action == 7 && plantFeet()) still(p);
        prepare(p,age);
        for (var note : notes) if (age == note.tick()) {
            beat = note;
            done.clear();
            Vec3 a = chest(p);
            Vec3 b = action == 7 ? clip(p,a,a.add(locked.scale(note.reach()))).getLocation() : point(p,note.reach());
            if (action == 7 && note == notes.getLast())
                CombatFeedback.frame(p, CombatFeedback.Kind.CROSS, p.getEyePosition(), locked);
            sound(p,a,accent(),action == 10 ? .38f : .85f,
                    (float)(action == 7 ? .7 : 1 + note.tick() % 5 * .095 + combo * .07));
            strike(p,note,a,b,power * note.damage());
        }
    }

    List<LivingEntity> strikeZone(ServerPlayer p, Vec3 a, Vec3 b, double damage) {
        double width = beat.width();
        if (beat.gesture() == 'E') {
            drawBeat(p,a,b);
            List<LivingEntity> result = new ArrayList<>();
            for (var e : around(p,b,width)) {
                if (Math.abs(Bodies.box(e).getCenter().y-b.y) > width+1 || !Bodies.sees(p,e)) continue;
                if (hit(p,e,damage,Integer.toString(action))) result.add(e);
            }
            return result;
        }
        return cut(p,a,b,width,damage);
    }

    private int encoded(SchoolScore.Beat note) {
        return (int)Math.round(note.width()*100) * 10000 + action * 100 + note.gesture();
    }

    void drawBeat(ServerPlayer p, Vec3 a, Vec3 b) {
        sign(p,encoded(beat), action == 7 ? 18 : action == 10 ? 6 : 10,a,b);
    }

    void counter(ServerPlayer p, LivingEntity attacker) {}

    void resetGuard() { until = 0; }
    private int guardKey;
    private long until;
    void brace(ServerPlayer p, int ticks) {
        guardKey = action;
        until = p.level().getGameTime() + ticks;
        sign(p, 9, ticks, p.position().add(0,1.1,0), forward(p));
    }

    private boolean intercept(ServerPlayer p, LivingEntity attacker) {
        if (action == 0 || guardKey != action || p.level().getGameTime() >= until
                || CombatRestrictions.blocksCombatActions(p) || StyleDefense.disarmed(p)) return false;
        until = 0;
        landed = true;
        counter(p, attacker);
        sound(p, p.position(), SoundEvents.SHIELD_BLOCK, .9f, 1.25f);
        return true;
    }

    static boolean defend(ServerPlayer p, LivingEntity attacker) {
        StyleState s = StyleService.current(p);
        if (s == null || !s.phase().equals("ACTIVE")) return false;
        SchoolCombat kit = switch (s.style()) {
            case SONDA -> SondaSkills.of(p);
            case QUILHA -> QuilhaSkills.of(p);
            case FAROL -> FarolSkills.of(p);
            case SEDA -> SedaSkills.of(p);
            case NEVE -> NeveSkills.of(p);
            case VIELA -> VielaSkills.of(p);
            case ATLAS -> AtlasSkills.of(p);
            default -> null;
        };
        return kit != null && kit.intercept(p, attacker);
    }

    static Vec3 forward(ServerPlayer p) { return Vec3.directionFromRotation(0, p.getYRot()); }
    static Vec3 side(ServerPlayer p) { return forward(p).yRot(p.isShiftKeyDown() ? -1.5708f : 1.5708f); }
    static Vec3 chest(ServerPlayer p) { return p.position().add(0, 1.05, 0); }
    static Vec3 point(ServerPlayer p, double range) {
        return clip(p, chest(p), chest(p).add(p.getLookAngle().scale(range))).getLocation();
    }

    List<LivingEntity> cut(ServerPlayer p, Vec3 a, Vec3 b, double width, double damage) {
        var struck = new ArrayList<LivingEntity>();
        if (a.distanceToSqr(b) < .01 || chest(p).distanceToSqr(a) > 400) return struck;
        if (action <= 10) drawBeat(p,a,b);
        for (var e : line(p,a,b,width)) {
            if (!Bodies.sees(p,e) || done.contains(e.getUUID()) || !hit(p,e,damage,action == 10 ? "basic" : action>=11 ? "dive" : Integer.toString(action))) continue;
            done.add(e.getUUID());
            struck.add(e);
        }
        Bodies.smash(p,a,b,width,(float)damage,done);
        return struck;
    }

    static void sound(ServerPlayer p, Vec3 at, SoundEvent sound, float volume, float pitch) {
        p.level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static boolean valid(ServerPlayer p, LivingEntity e) {
        return e != null && e.isAlive() && !e.isRemoved() && e.level() == p.level() && CombatTargets.valid(p, e);
    }

    /** Primeiro bloco solido entre dois pontos. */
    static BlockHitResult clip(ServerPlayer p, Vec3 a, Vec3 b) {
        return p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    /** Quem esta numa linha grossa, sem parede no meio. */
    static List<LivingEntity> line(ServerPlayer p, Vec3 from, Vec3 to, double radius) {
        return Bodies.near(p, new AABB(from, to).inflate(radius), e -> {
            if (!valid(p, e) || BasicArea.spared(p, e)) return false;
            AABB box = Bodies.box(e).inflate(radius);
            return (box.contains(from) || box.clip(from, to).isPresent()) && clip(p, from, Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS;
        });
    }

    /** Quem esta em volta de um ponto, sem parede no meio. */
    static List<LivingEntity> around(ServerPlayer p, Vec3 center, double radius) {
        return Bodies.near(p, new AABB(center, center).inflate(radius, 3, radius), e -> valid(p, e) && !BasicArea.spared(p, e)
                && Bodies.feet(e).subtract(center).horizontalDistance() <= radius + e.getBbWidth() / 2
                && clip(p, center.add(0, 1, 0), Bodies.box(e).getCenter()).getType() == HitResult.Type.MISS);
    }

    /** Muda a velocidade do proprio jogador e avisa o cliente dele. */
    static void propel(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hasImpulse = true;
        p.hurtMarked = true;
    }

    static void still(ServerPlayer p) { if (p.onGround()) p.setDeltaMovement(0, p.getDeltaMovement().y, 0); }

    /** Empurra respeitando a resistencia do alvo. */
    static void shove(LivingEntity e, Vec3 push) {
        if (Bodies.unshaken(e)) return;
        double hold = 1 - Math.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (hold <= 0) return;
        e.push(push.x * hold, push.y * hold, push.z * hold);
        e.hurtMarked = true;
    }

    /** Segura quem vai levar mais golpes: tira o empurrao do dano e puxa de leve para um lugar. */
    static void gather(LivingEntity e, Vec3 spot) {
        if (Bodies.unshaken(e) || e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1) return;
        e.setDeltaMovement(Vec3.ZERO);
        Vec3 way = spot.subtract(Bodies.feet(e)).multiply(1, 0, 1);
        shove(e, way.scale(Math.min(.2, .5 / Math.max(.1, way.length()))).add(0, .06, 0));
    }

    static void slow(LivingEntity e, int ticks, int level) { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false, true)); }

    /** Atordoa. So os dois primeiros de um combo seguram. moving = o corpo continua voando com o empurrao. */
    void stun(ServerPlayer p, LivingEntity e, int ticks, boolean moving) {
        if (Bodies.unshaken(e)) return;
        var chain = chains.get(e);
        if (chain != null && ++chain.stuns > 2) return;
        if (moving) SantoryuSkills.stunWithMomentum(e, ticks);
        else SantoryuSkills.stun(e, ticks);
    }

}
