package fightingarts.client;

import fightingarts.Highwood;
import fightingarts.HighwoodFlight;
import fightingarts.StyleId;
import fightingarts.StyleService;
import fightingarts.client.fx.Cell;
import fightingarts.client.fx.HighwoodFx;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Highwood.*;

/** Decides what each shot of the bow looks like. The shapes live in {@link HighwoodFx}. */
final class HighwoodVfx {
    private static final Minecraft MC = Minecraft.getInstance();

    /** Path of an arrow that is still on the string, and the walls it will touch. */
    record Preview(List<Vec3> path, List<Touch> touches, int mask) {}

    record Touch(Vec3 at, Vec3 normal, boolean rebound) {}

    static final List<Preview> PREVIEWS = new ArrayList<>();

    private HighwoodVfx() {}

    /** Effects that run on their own once they started. */
    static void start(Fx f) {
        if (MC.level == null) return;
        Vec3 a = f.from(), b = f.to();
        double light = FxStage.light(a), life = f.duration();
        long seed = f.start() * 31 + f.actor() * 7L + (long) (a.x * 13 + a.z * 29);
        int mask = f.target();
        switch (f.kind()) {
            case IMPACT -> {
                if (mask != 128 && (mask & HighwoodFx.LIGHTNING) != 0) StyleBolts.expect(a);
                if (mask == 128) FxStage.play(a, 20, (p, t) -> HighwoodFx.steam(p, a, light, t, 20, seed));
                else FxStage.play(a, life + 4, (p, t) -> HighwoodFx.impact(p, a, mask & 63, ((mask & 64) != 0 ? 1.75 : .95) * near(p, a), light, t, life + 4, seed));
            }
            case GUST -> FxStage.play(a, 26, (p, t) -> HighwoodFx.gust(p, a, b, mask, light, t, 24, seed));
            case ARC -> FxStage.play(a, life, (p, t) -> HighwoodFx.arc(p, a, b, t, life, seed));
            case SHOT -> FxStage.play(a, life + 3, (p, t) ->
                    HighwoodFx.flight(p, a, a.lerp(b, Math.min(1, t / life)), 0, 1, Math.max(0, t - life), 3.5, seed));
            case RAIN -> FxStage.play(b, life, (p, t) -> HighwoodFx.rain(p, a, b, mask, t, life, seed));
            case VOLLEY -> FxStage.play(b, 9, (p, t) -> HighwoodFx.flight(p, a, b, mask, .55 + .45 * near(p, b), t, 9, seed));
            case BURST -> FxStage.play(a, life + 2, (p, t) -> HighwoodFx.supreme(p, a, b, mask, light, t, life + 2, seed));
            case AFTERSHOCK -> FxStage.play(a, 26, (p, t) -> HighwoodFx.aftershock(p, a, TRAIL_RADIUS, mask, light, t, 26));
            case ICE -> FxStage.play(b, life, (p, t) -> HighwoodFx.icefall(p, a, b, t, life));
            default -> {}
        }
    }

    /** Something that breaks right at the feet of the archer is drawn smaller. */
    private static double near(Pen p, Vec3 at) {
        return .4 + .6 * ease(p.eye.distanceTo(at) / 4);
    }

    static void paint(Pen p, float partial) {
        for (var preview : PREVIEWS) preview(p, preview);
        PREVIEWS.clear();
        for (var entity : MC.level.entitiesForRendering())
            if (entity instanceof AbstractArrow arrow && arrow.getDeltaMovement().lengthSqr() > .05 && entity.distanceToSqr(p.eye) < 64 * 64
                    && (arrow.getOwner() instanceof Player owner && style(owner)
                        || arrow.getOwner() instanceof net.minecraft.world.entity.Mob mob
                        && MobPresentation.current(mob) != null && MobPresentation.current(mob).style()==StyleId.HIGHWOOD)) {
                Vec3 at = arrow.getPosition(partial), back = arrow.getDeltaMovement();
                double far = Math.min(1.9, back.length());
                p.ink(Ramp.GOLD, .9, .12).seed(arrow.getId());
                p.streak(at.subtract(back.normalize().scale(far + .7)), at, .05);
            }
        MobPresentation.awakened(StyleId.HIGHWOOD, (mob, style) -> {
            if (!style.phase().equals(StyleService.AWAKENING) || mob.distanceToSqr(p.eye) > 72 * 72) return;
            Vec3 feet = mob.getPosition(partial);
            awakening(p, mob, feet, (p.now - style.phaseStart()) / 20, FxStage.light(feet));
        });
        for (var player : MC.level.players()) {
            var s = AnimationRenderer.STATES.get(player.getUUID());
            if (s == null || s.style() != StyleId.HIGHWOOD || p.eye.distanceToSqr(player.position()) > 72 * 72) continue;
            Vec3 feet = player.getPosition(partial);
            double t = (p.now - s.phaseStart()) / 20, light = FxStage.light(feet);
            var watching = HighwoodClient.state(player);
            if (watching != null && watching.mark() > p.now && s.phase().equals("ACTIVE"))
                HighwoodFx.watch(p, feet, 600 - (watching.mark() - p.now), watching.mark() - p.now, player == MC.player && SkillEffects.firstPerson(), light);
            if (s.phase().equals(StyleService.AWAKENING)) awakening(p, player, feet, t, light);
            else if (s.phase().equals("DRAWING") || s.phase().equals("UPGRADING")) {
                double age = t - Highwood.seconds(s.phase(), s.mode());
                if (age > 0 && age < 1.65) {
                    HighwoodFx.bloom(p, feet, age * 20, 1 - ease(age / 1.65), light);
                    if (age < .5) {
                        p.ink(Ramp.GOLD).seed(4);
                        p.board(Cell.BURST_BIG, Pen.frame(Cell.BURST_BIG, age / .5), feet.add(0, 1.1, 0), 1.5, 0);
                    }
                }
            } else if (s.phase().equals("ACTIVE")) {
                var k = HighwoodClient.state(player);
                if (k != null && k.action() == 7)
                    HighwoodFx.charge(p, HighwoodFlight.origin(player), player.getLookAngle(), Math.clamp((p.now - k.start()) / 60, 0, 1),
                            player == MC.player && SkillEffects.firstPerson(), light);
            }
        }
    }

    private static boolean style(Player player) {
        var s = AnimationRenderer.STATES.get(player.getUUID());
        return s != null && s.style() == StyleId.HIGHWOOD && !s.phase().equals("OFF");
    }

    private static void awakening(Pen p, net.minecraft.world.entity.LivingEntity player, Vec3 feet, double t, double light) {
        Vec3 front = Vec3.directionFromRotation(0, player.yBodyRot), side = front.cross(Pen.UP);
        if (t < 5.7) HighwoodFx.bloom(p, feet, t * 20, Math.min(1, t * 2) * (1 - ease((t - 5.4) / .3)), light);
        if (t < 5.02 || t >= 7.9) return;
        double age = (t - 5.46) * 20;
        for (int i = 0; i < 6; i++) {
            Vec3 site = HighwoodVisuals.site(feet, front, side, i);
            if (age < 0) {
                Vec3 at = site.add(0, (5.46 - t) * 47, 0);
                p.ink(HighwoodFx.ramp(1 << i)).seed(i);
                p.shaft(at.add(0, 8, 0), at, .30);
                p.board(Cell.TWINKLE, 3, at, .6, 0);
            } else HighwoodFx.impact(p, site, 1 << i, 1.45, light, age, 46, i * 7);
        }
        if (age < 0 || age >= 20) return;
        for (int i = 0; i < 3; i++) {
            double own = (age - i * 2.5) / 14;
            if (own <= 0 || own >= 1) continue;
            p.ink(i == 1 ? Ramp.GOLD : Ramp.LEAFY, 1, ease(own) * .97).seed(i + 3);
            p.ring(feet.add(0, .3 + .5 * i, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .8 + 12 * Pen.out(own), 1.2 * (1 - own) + .05, .3);
        }
    }

    private static void preview(Pen p, Preview preview) {
        Ramp ramp = HighwoodFx.ramp(preview.mask);
        var path = preview.path;
        double far = 0;
        for (int i = 1; i < path.size(); i++) {
            Vec3 a = path.get(i - 1), b = path.get(i);
            far += a.distanceTo(b);
            double seen = a.distanceTo(p.eye), show = Math.clamp((seen - .6) / 1.2, 0, 1) * (1 - .55 * Math.min(1, far / 60));
            if (show <= .02) continue;
            // The dashes run towards the target.
            double run = (far * .5 - p.now * .16) % 1;
            if (run < 0) run++;
            if (run > .62) continue;
            p.ink(ramp, show).seed(i);
            p.streak(a, b, Math.min(.16, .012 + seen * .0036));
        }
        for (var touch : preview.touches) {
            Vec3 x = Math.abs(touch.normal.y) > .9 ? new Vec3(1, 0, 0) : Pen.side(touch.normal), y = touch.normal.cross(x);
            double r = touch.rebound ? .42 : .30;
            p.ink(ramp).seed(3);
            p.ring(touch.at, x, y, r + .03 * Math.sin(p.now * .3), .09);
            p.ink(ramp, .8, .3).seed(6);
            p.ring(touch.at, x, y, r * .45, .05);
        }
    }
}
