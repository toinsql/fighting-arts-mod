package fightingarts.client;

import fightingarts.Esgrima;
import fightingarts.SlowField;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.Cell;
import fightingarts.client.fx.EsgrimaFx;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Esgrima.*;

/** Decides what each move of the fencer looks like. The shapes live in {@link EsgrimaFx}. */
final class EsgrimaVfx {
    private static final Minecraft MC = Minecraft.getInstance();
    /** Notes around the enemies. There is one set for every fencer and enemy. */
    private static final Map<Long, Fx> NOTES = new HashMap<>();

    private EsgrimaVfx() {}

    static void clear() { NOTES.clear(); }

    private static long key(Fx f) { return (long) f.actor() << 32 | f.target() & 0xffffffffL; }

    private static float partial() { return MC.getTimer().getGameTimeDeltaPartialTick(false); }

    private static Vec3 hand(Entity actor, boolean own, float partial) {
        Vec3 look = actor.getViewVector(partial), right = Pen.side(look);
        return own ? actor.getEyePosition(partial).add(right.scale(.26)).add(0, -.24, 0).add(look.scale(.55))
                : actor.getPosition(partial).add(0, 1.25, 0).add(right.scale(.22)).add(look.scale(.45));
    }

    static void start(Fx f) {
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor()), target = MC.level.getEntity(f.target());
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal();
        boolean own = actor == MC.player && SkillEffects.firstPerson(), cold = f.awake();
        Vec3 from = f.from(), to = f.to();
        double life = f.duration();
        if (f.kind() == Effect.NOTE) {
            NOTES.put(key(f), f);
            return;
        }
        if (f.kind() == Effect.SLIT) NOTES.remove(key(f));
        if (actor == null && switch (f.kind()) { case THRUST, SWEEP, FLURRY, CLICK, CIRCLE, SOUL, CATCH, REVERENCE, GIANT -> true; default -> false; }) return;
        Vec3 here = actor == null ? from : actor.position();
        double light = FxStage.light(from.equals(Vec3.ZERO) ? here : from);
        switch (f.kind()) {
            case THRUST, FLURRY -> {
                // The needle stays where it was thrust, only the first ticks follow the hand.
                double lean = f.kind() == Effect.FLURRY ? (from.x - 1) * .16 : 0;
                Vec3 hand = hand(actor, own, partial()), look = actor.getViewVector(partial());
                Vec3 off = Pen.side(look).scale(lean).add(0, f.kind() == Effect.FLURRY ? .10 * Math.sin(from.x * 2.4) : 0, 0);
                FxStage.play(here, life, (p, t) -> EsgrimaFx.thrust(p, hand.add(off), look.add(off.scale(.35)), own ? 3.1 : 3.4, f.kind() == Effect.FLURRY ? .8 : 1.05, cold, own, t, life, seed));
            }
            case SWEEP -> {
                Vec3 eye = actor.getEyePosition(partial()).add(0, own ? -.42 : -.30, 0), look = actor.getViewVector(partial());
                FxStage.play(here, life, (p, t) -> EsgrimaFx.sweep(p, eye, look, cold, t, life, seed));
            }
            case CLICK -> FxStage.play(here, life, (p, t) -> {
                Vec3 feet = actor.getPosition(p.partial());
                Vec3 right = Vec3.directionFromRotation(0, actor.getYRot() + 90);
                EsgrimaFx.click(p, feet.add(right.scale(-.32)).add(0, .85, 0), feet, own ? .8 : 1, cold, t, life, seed);
            });
            case CIRCLE -> FxStage.play(here, life, (p, t) -> {
                Vec3 look = actor.getViewVector(p.partial());
                EsgrimaFx.circle(p, actor.getEyePosition(p.partial()).add(0, -.25, 0).add(look.scale(own ? 2.9 : 1.9)), look, cold, t, life, seed);
            });
            case PIERCE -> FxStage.play(from, life + 6, (p, t) -> EsgrimaFx.pierce(p, from, to, cold, own, light, t, life + 6, seed));
            case WAVE -> FxStage.play(from.lerp(to, .5), life + 24, (p, t) -> EsgrimaFx.wave(p, from, to, cold, light, t, life + 6, seed));
            case LAUNCH -> FxStage.play(from, life, (p, t) -> EsgrimaFx.launch(p, from, to, cold, light, t, seed));
            case LANDING -> FxStage.play(from, life, (p, t) -> EsgrimaFx.landing(p, from, to.x > 0, cold, light, t, seed));
            case DASH -> FxStage.play(from.lerp(to, .5), life + 10, (p, t) -> EsgrimaFx.dash(p, from, to, cold, light, t, life + 10, seed));
            case SLIT -> {
                double size = target == null ? .9 : Math.clamp(target.getBbWidth() * .75 + target.getBbHeight() * .25, .7, 2.6);
                int count = Math.max(1, (int) to.x);
                Vec3 at = target == null ? from : target.getBoundingBox().getCenter();
                FxStage.play(at, life, (p, t) -> EsgrimaFx.slit(p, at, size, count, count >= 6, cold, t, life, seed));
            }
            case LULL -> FxStage.play(from, life, (p, t) -> EsgrimaFx.lull(p, from, to.x, light, t, life, seed));
            case FROST -> FxStage.play(from, life, (p, t) -> EsgrimaFx.frost(p, from, to.x, to.y > 0, light, t, life, seed));
            case CATCH -> FxStage.play(here, life, (p, t) -> EsgrimaFx.caught(p, actor.getPosition(p.partial()), cold, t, life, seed));
            case STICK -> FxStage.play(from, life, (p, t) -> EsgrimaFx.stick(p, from, cold, light, t, seed));
            case REVERENCE -> FxStage.play(here, life, (p, t) -> {
                Vec3 feet = actor.getPosition(p.partial()), look = Vec3.directionFromRotation(0, actor.getYRot());
                EsgrimaFx.reverence(p, feet, feet.add(look.scale(.45)).add(look.cross(new Vec3(0, 1, 0)).scale(.85)).add(0, .55, 0), t, life, seed);
            });
            case GIANT -> FxStage.play(here, life, (p, t) -> EsgrimaGiant.draw(p, actor, t, life, own, seed));
            case REAP -> FxStage.play(from, life, (p, t) -> EsgrimaFx.reap(p, from, Vec3.directionFromRotation(0, (float) to.y), (int) to.x, REQUIEM_REACH, REQUIEM_LINE, light, t, seed));
            case HUSH -> FxStage.play(from, life, (p, t) -> EsgrimaFx.hush(p, from, HUSH_RADIUS, t, life, seed));
            case BREAK -> {
                NOTES.values().removeIf(n -> n.actor() == f.actor());
                FxStage.play(from, life, (p, t) -> EsgrimaFx.shatter(p, from, HUSH_RADIUS, t, life, seed));
            }
            default -> {}
        }
    }

    static void paint(Pen p, float partial) {
        MobPresentation.awakened(StyleId.ESGRIMA, (mob, style) -> {
            if (mob.distanceToSqr(p.eye) > 72 * 72) return;
            Vec3 feet = mob.getPosition(partial);
            if (style.phase().equals(StyleService.AWAKENING)) awakening(p, mob, feet, style);
            else EsgrimaFx.aura(p, feet, FxStage.light(feet), mob.getId());
        });
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.ESGRIMA || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            actor(p, player, style, EsgrimaClient.state(player), partial);
        }
        NOTES.values().removeIf(f -> p.now - f.start() >= f.duration());
        for (Fx f : NOTES.values()) {
            Entity target = MC.level.getEntity(f.target());
            if (target == null || !target.isAlive() || target.distanceToSqr(p.eye) > 48 * 48 || target == MC.player && SkillEffects.firstPerson()) continue;
            float smooth = SlowView.partial(target, partial);
            Vec3 feet = target.getPosition(smooth);
            double age = p.now - f.start();
            if (f.from().x < 0) EsgrimaFx.sleep(p, feet.add(0, target.getBbHeight(), 0), age, f.duration());
            else EsgrimaFx.notes(p, feet, target.getBbWidth(), target.getBbHeight(), (int) f.from().x, f.from().y > 0, f.awake(), age, f.duration(), f.target());
        }
        for (var field : SlowField.fields(true).values()) {
            if (field.level() != MC.level.dimension()) continue;
            Long start = EsgrimaClient.OPENED.get(field.owner());
            EsgrimaFx.silence(p, field.center(), field.radius(), p.now - (start == null ? 0 : start), field.end() - p.now, FxStage.light(field.center()), field.owner().getLeastSignificantBits());
        }
        if (EsgrimaClient.aiming()) aim(p, partial);
    }

    private static void awakening(Pen p, Entity actor, Vec3 feet, StyleState style) {
        double t = (p.now - style.phaseStart()) / 20;
        EsgrimaFx.soul(p, feet, t, timing("enter_mode_full").draw(), actor.getId());
        if (t > timing("enter_mode_full").impact()) EsgrimaFx.aura(p, feet, FxStage.light(feet), actor.getId());
    }

    private static void actor(Pen p, Player player, StyleState style, Status s, float partial) {
        Vec3 feet = player.getPosition(partial);
        boolean inside = player == MC.player && SkillEffects.firstPerson(), cold = style.mode() == StyleMode.AWAKENED;
        if (player.isInvisibleTo(MC.player)) return;
        if (style.phase().equals(StyleService.AWAKENING)) {
            awakening(p, player, feet, style);
            return;
        }
        if (s == null || !style.phase().equals("ACTIVE")) return;
        if (cold && !inside) EsgrimaFx.aura(p, feet, FxStage.light(feet), player.getId());
        if (cold && !Double.isNaN(EsgrimaClient.water(player))) EsgrimaFx.ripples(p, feet, p.now, player.getId());
        if (s.action() == DIVE && !inside) EsgrimaFx.dive(p, feet.add(0, -.2, 0), player.getDeltaMovement().add(0, -1, 0), cold, p.now, player.getId());
        if (player.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED) && player.isSprinting() && !inside)
            EsgrimaFx.rush(p, feet, player.getPosition(1).subtract(player.getPosition(0)), p.now, player.getId());
        if (s.sheath() == Sheath.FLYING) {
            var at = EsgrimaClient.sheathAt(player, partial);
            if (at != null) EsgrimaFx.trail(p, at, s.along(), cold, p.now, player.getId());
        }
        if (s.sheath() == Sheath.DROPPED && player == MC.player) EsgrimaFx.beacon(p, s.at(), s.at().distanceTo(feet), cold);
    }

    private static void aim(Pen p, float partial) {
        Vec3 start = MC.player.getPosition(partial);
        var plan = fightingarts.LeapTrajectory.aim(MC.player, start, start.add(0, MC.player.getEyeHeight(), 0), MC.player.getViewVector(partial), StyleClient.local().mode());
        if (plan == null) return;
        var path = plan.path();
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1).add(0, .12, 0), b = path.get(i).add(0, .12, 0);
            double near = Math.clamp((a.distanceTo(p.eye) - 1.4) / 1.6, 0, 1);
            if (near <= 0) continue;
            p.ink(Ramp.THUNDER, .85 * near).seed(i);
            p.streak(a.lerp(b, .15), a.lerp(b, .75), Math.min(.075, .02 + a.distanceTo(p.eye) * .003));
            if ((i + (int) (p.now * .22)) % 6 == 0) {
                p.ink(Ramp.WHITE, near);
                p.board(Cell.NOTE, i & 3, a.lerp(b, p.now * .22 % 1), .15, 0);
            }
        }
        p.ink(Ramp.THUNDER).place(.97).shade(-.2).seed(3);
        p.floor(Cell.SEAL_STAVE, 0, plan.landing(), 1.05 + .06 * Math.sin(p.now * .3), p.now * .05);
        p.ink(Ramp.THUNDER);
        p.shaft(plan.landing(), plan.landing().add(0, 1.5, 0), .05);
    }
}
