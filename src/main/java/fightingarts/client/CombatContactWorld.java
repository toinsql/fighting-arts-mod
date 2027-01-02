package fightingarts.client;

import fightingarts.CombatFeedback.Cue;
import fightingarts.CombatFeedback.Kind;
import fightingarts.CombatPresentationConfig;
import fightingarts.StyleId;
import fightingarts.client.fx.CombatFx;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class CombatContactWorld {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final double REACH = 40, NEAR = 1.5;
    private static final Map<UUID, DashTrace> DASHES = new HashMap<>();

    private CombatContactWorld() {}

    static void receive(Cue cue) {
        if (cue.kind() == Kind.DASH_START) {
            if (DASHES.size() >= 32) DASHES.clear();
            DASHES.put(cue.actor(), new DashTrace(cue));
            if (MC.player != null && cue.actor().equals(MC.player.getUUID())) rush(cue.style(), .95, 8, cue.sequence());
        } else if (cue.kind() == Kind.DASH_END) {
            var dash = DASHES.get(cue.actor());
            if (dash != null && cue.tick() >= dash.start.tick()) {
                dash.end = cue.point();
                dash.endTick = cue.tick() + 1;
                brake(dash, cue);
            }
        } else if (cue.kind() != Kind.PERIODIC && (!cue.kind().frame() || cue.kind().confirmedFrame())) {
            contact(cue);
        }
    }

    /** The last step of a sidestep leaves the mark of the braking foot. */
    private static void brake(DashTrace dash, Cue cue) {
        var player = MobPresentation.actor(cue.actor());
        Vec3 to = cue.point(), from = to.subtract(cue.direction().scale(Math.min(1.1, dash.start.point().distanceTo(to))));
        if (player == null || !player.onGround() || from.distanceToSqr(to) < .1) return;
        FxStage.play(to, CombatFx.SKID, (p, t) -> CombatFx.skid(p, from, to, .42, Ramp.AIR, dash.light, t, cue.sequence()));
    }

    /** Streaks of air at the edges of the own view, for every fast move. */
    static void rush(StyleId style, double force, double life, long seed) {
        FxStage.play(MC.player.position(), life, (p, t) -> {
            if (SkillEffects.firstPerson()) CombatFx.speed(p, ramp(style), force, t, life, seed);
        });
    }

    static void clear() {
        DASHES.clear();
    }

    static boolean lookingAtImpact(net.minecraft.client.Camera camera, Vec3 point) {
        return point.subtract(camera.getPosition()).normalize().dot(new Vec3(camera.getLookVector())) >= .74;
    }

    public static void applyDashPose(net.minecraft.client.model.PlayerModel<?> model,
                                     net.minecraft.client.player.AbstractClientPlayer player, float partial) {
        DashTrace dash = DASHES.get(player.getUUID());
        var style = AnimationRenderer.STATES.get(player.getUUID());
        if (dash == null || style == null || !style.phase().equals("ACTIVE")) return;
        stridePose(player,partial,model.body,model.leftLeg,model.rightLeg);
        model.leftPants.copyFrom(model.leftLeg);
        model.rightPants.copyFrom(model.rightLeg);
        model.jacket.zRot = model.body.zRot;
    }

    static void stridePose(net.minecraft.world.entity.LivingEntity player, float partial,
                           net.minecraft.client.model.geom.ModelPart body,
                           net.minecraft.client.model.geom.ModelPart leftLeg,
                           net.minecraft.client.model.geom.ModelPart rightLeg) {
        DashTrace dash = DASHES.get(player.getUUID());
        if (dash == null) return;
        double now = player.level().getGameTime() + partial;
        double age = now - dash.start.tick();
        double release = Math.max(0, dash.endTick - dash.start.tick());
        if (age < 0 || age >= release + 3) return;

        var facing = Vec3.directionFromRotation(0, player.yBodyRotO
                + net.minecraft.util.Mth.wrapDegrees(player.yBodyRot - player.yBodyRotO) * partial);
        double forward = dash.start.direction().dot(facing);
        double side = dash.start.direction().dot(new Vec3(facing.z, 0, -facing.x));
        boolean air = dash.start.value() > 0;
        var pose = stride(Math.min(age, release));
        float blend = smooth(age / .65) * (1 - smooth((age - release) / 3));
        float lead = pose.lead * (air ? 1.15f : 1);
        float trail = pose.trail * (air ? .74f : 1);
        boolean leftLeads = Math.abs(side) > .3 ? side > 0 : (dash.start.sequence() & 1) == 0;
        var leadLeg = leftLeads ? leftLeg : rightLeg;
        var trailLeg = leftLeads ? rightLeg : leftLeg;
        leadLeg.xRot = net.minecraft.util.Mth.lerp(blend, leadLeg.xRot, lead * (float)forward);
        trailLeg.xRot = net.minecraft.util.Mth.lerp(blend, trailLeg.xRot, trail * (float)forward);
        leadLeg.zRot = net.minecraft.util.Mth.lerp(blend, leadLeg.zRot, (float)side * pose.spread);
        trailLeg.zRot = net.minecraft.util.Mth.lerp(blend, trailLeg.zRot, (float)side * -pose.spread * .65f);
        double roll = Math.abs(side) > .3 ? side : leftLeads ? .42 : -.42;
        body.zRot += (float)(roll * pose.roll * blend);
    }

    // Push-off, extended stride, then the leading foot comes back under the torso.
    private static final Stride PUSH = new Stride(-.82f, .58f, .52f, -.23f);
    private static final Stride EXTEND = new Stride(-1.02f, .72f, .64f, -.29f);
    private static final Stride PLANT = new Stride(-.31f, .22f, .23f, -.09f);

    private static Stride stride(double tick) {
        return tick < 1.35 ? PUSH.mix(EXTEND, smooth(tick / 1.35))
                : EXTEND.mix(PLANT, smooth((tick - 1.35) / 2.65));
    }

    private static float smooth(double value) {
        float t = (float)Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private record Stride(float lead, float trail, float spread, float roll) {
        Stride mix(Stride next, float alpha) {
            return new Stride(net.minecraft.util.Mth.lerp(alpha, lead, next.lead),
                    net.minecraft.util.Mth.lerp(alpha, trail, next.trail),
                    net.minecraft.util.Mth.lerp(alpha, spread, next.spread),
                    net.minecraft.util.Mth.lerp(alpha, roll, next.roll));
        }
    }

    /** Sidesteps follow the player until the server says where they ended. */
    static void paint(Pen p, float partial) {
        DASHES.values().removeIf(dash -> p.now - dash.start.tick() > CombatFx.DASH);
        for (var dash : DASHES.values()) {
            var player = MobPresentation.actor(dash.start.actor());
            Vec3 from = dash.start.point();
            Vec3 to = dash.end != null ? dash.end : player == null ? from : player.getPosition(partial);
            if (p.eye.distanceToSqr(to) > REACH * REACH || player == MC.player && SkillEffects.firstPerson() && p.now - dash.start.tick() < 1) continue;
            CombatFx.dash(p, from, to, dash.start.direction(), dash.start.value() > 0, ramp(dash.start.style()), dash.light,
                    p.now - dash.start.tick(), dash.start.sequence());
        }
    }

    static Ramp ramp(StyleId style) {
        return switch (style) {
            case SANTORYU -> Ramp.WIND;
            case ENXADA -> Ramp.RUST;
            case MATERIA -> Ramp.PEARL;
            case KUNGFU -> Ramp.WATER;
            case HIGHWOOD -> Ramp.GOLD;
            case ESGRIMA -> Ramp.THUNDER;
            case NUNCHAKU -> Ramp.PEARL;
            case BOXE -> Ramp.FIRE;
            case PISTOLAS -> Ramp.GOLD;
            case BASTAO -> Ramp.GOLD;
            case YOYO -> Ramp.FOAM;
            case DIABLE -> Ramp.FIRE;
            case FLOWERY -> Ramp.GUARD;
            case TEATRO -> Ramp.GOLD;
            case SAQUE -> Ramp.DRAGON;
        };
    }

    private static void contact(Cue cue) {
        Vec3 at = cue.point(), dir = cue.direction();
        Ramp style = ramp(cue.style());
        long seed = cue.sequence();
        switch (cue.kind()) {
            case BLOCK -> FxStage.play(at, CombatFx.GUARD, (p, t) -> CombatFx.guard(p, away(p, at), dir, style, t, seed));
            case PARRY -> FxStage.play(at, CombatFx.PARRY, (p, t) -> CombatFx.parry(p, away(p, at), dir, style, t, seed));
            case COUNTER -> FxStage.play(at, CombatFx.COUNTER, (p, t) -> CombatFx.counter(p, away(p, at), dir, style, t, seed));
            case ANGEL_HIT, VENDAVAL_HIT -> {
                if (CombatPresentationConfig.PROFILE.get() != CombatPresentationConfig.Profile.OFF)
                    FxStage.play(at, CombatFx.COUNTER, (p, t) -> CombatFx.counter(p, away(p, at), dir, style, t, seed));
            }
            default -> {
                double weight = weight(cue);
                FxStage.play(at, CombatFx.HIT + 4 * weight, (p, t) ->
                        CombatFx.hit(p, away(p, at), dir, weight, SkillEffects.firstPerson() ? .74 : 1, style, t, seed));
            }
        }
    }

    static boolean isHit(Kind kind) {
        return kind == Kind.CONTACT || kind == Kind.HEAVY || kind == Kind.COUNTER;
    }

    /** How hard a blow was, 0 to 1. */
    static float strength(Cue cue) {
        float damage = (float) Math.clamp(cue.value() / 14, 0, 1);
        return switch (cue.kind()) {
            case COUNTER -> 1;
            case HEAVY -> Math.max(.62f, damage);
            default -> .12f + .55f * damage;
        };
    }

    private static double weight(Cue cue) {
        return cue.kind() == Kind.HEAVY ? Math.max(.75, strength(cue)) : strength(cue);
    }

    /** A clash right in front of the eyes is drawn a step further, so that it never fills the view. */
    private static Vec3 away(Pen p, Vec3 at) {
        if (!SkillEffects.firstPerson()) return at;
        Vec3 way = at.subtract(p.eye);
        double far = way.length();
        if (far >= NEAR) return at;
        Vec3 ahead = far < .3 ? p.look : way.scale(1 / far).add(p.look).normalize();
        return p.eye.add(ahead.scale(NEAR)).add(0, -.12, 0);
    }

    private static final class DashTrace {
        final Cue start;
        final double light;
        Vec3 end;
        long endTick;

        DashTrace(Cue start) {
            this.start = start;
            this.light = FxStage.light(start.point());
            this.endTick = start.tick() + fightingarts.CombatDash.DURATION;
        }
    }
}
