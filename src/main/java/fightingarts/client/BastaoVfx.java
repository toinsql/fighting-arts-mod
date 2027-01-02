package fightingarts.client;

import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.BastaoFx;
import fightingarts.client.fx.Pen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Bastao.*;

/** Liga cada aviso do servidor aos desenhos: as pedras em BastaoStage e as luzes em BastaoFx. paint = o que fica ligado o tempo todo. */
final class BastaoVfx {
    private static final Minecraft MC = Minecraft.getInstance();

    private BastaoVfx() {}

    private static Vec3 chest(Entity e, Pen p) { return e.getPosition(p.partial()).add(0, e.getBbHeight() * .55, 0); }

    static void start(Fx f) {
        if (MC.level == null) return;
        BastaoStage.add(f);
        Entity actor = MC.level.getEntity(f.actor());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() * 131L + f.n();
        boolean own = actor == MC.player && SkillEffects.firstPerson(), awake = f.awake();
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        int n = f.n();
        double life = f.duration(), light = FxStage.light(from.equals(Vec3.ZERO) ? here.add(0, .5, 0) : from.add(0, .5, 0));
        switch (f.kind()) {
            case SLAM -> FxStage.play(from, life, (p, t) -> BastaoFx.slam(p, from, to.x, awake, light, t, life, seed));
            case TAKE -> FxStage.play(from, life + 2, (p, t) -> {
                var line = BastaoModel.line(actor, p.now);
                BastaoFx.take(p, from, line == null ? chest(actor, p) : line.front(), awake, t, life + 2, seed);
            });
            case BREAK -> FxStage.play(here, life, (p, t) -> BastaoFx.shatter(p, chest(actor, p).add(own ? actor.getViewVector(p.partial()).scale(1.2) : Vec3.ZERO), awake, light, t, life, seed));
            case HEAVY -> FxStage.play(here, life, (p, t) -> {
                var line = BastaoModel.line(actor, p.now);
                Vec3 o = chest(actor, p);
                BastaoFx.heavy(p, actor.getPosition(p.partial()), line == null ? o.add(0, 1, 0) : line.front(), line == null ? o.add(0, -1, 0) : line.back(), awake, light, t, life, seed);
            });
            case PLANT -> FxStage.play(from, life, (p, t) -> BastaoFx.plant(p, from, awake, light, t, life, seed));
            case KICK -> {
                Vec3 look = actor.getLookAngle();
                FxStage.play(here, life + 6, (p, t) -> BastaoFx.kick(p, from, look, n, n == 9, awake, to.x, light, t, life, seed));
            }
            case PILLARS -> FxStage.play(from, life + 6, (p, t) -> BastaoFx.pillars(p, from, to.x, awake, light, t, life, seed));
            case SPAN -> FxStage.play(from, life, (p, t) -> {
                var k = BastaoClient.state(actor);
                if (k != null && !k.thrown() && t > 1.5) return;
                Vec3 a = BastaoStage.thrown(f, actor, t, p.partial())[0], b = BastaoStage.thrown(f, actor, t + .5, p.partial())[0];
                if (a.distanceToSqr(b) > 1e-4) BastaoFx.flying(p, a, b.subtract(a), awake, t, seed);
            });
            case BOUNCE -> FxStage.play(from, life, (p, t) -> BastaoFx.bounce(p, from, p.look.scale(-1).add(0, .4, 0), n > 0, awake, light, t, life, seed));
            case PIN -> {
                if (MC.level.getEntity(n) instanceof LivingEntity e) FxStage.play(from, life, (p, t) -> {
                    if (e.isAlive() && !BastaoStage.crushed(n, f.start())) BastaoFx.pin(p, e.getPosition(p.partial()), to.x, to.y, light, t, life, seed);
                });
            }
            case CRUSH -> {
                Entity e = MC.level.getEntity(n);
                FxStage.play(from, life + 4, (p, t) -> BastaoFx.crush(p, e != null && e.isAlive() && t < 2.6 ? e.getPosition(p.partial()) : from, to.x, to.y, light, t, life, seed));
            }
            case PILE -> FxStage.play(from, life, (p, t) -> BastaoFx.pile(p, from, to, PILE_RADIUS, awake, light, t, life, seed));
            case SINK -> {
                if (MC.level.getEntity(n) instanceof LivingEntity e) FxStage.play(from, life, (p, t) -> BastaoFx.sink(p, e.getPosition(p.partial()), e.getBbWidth(), light, t, life, seed));
            }
            case ERUPT -> FxStage.play(from, life, (p, t) -> BastaoFx.erupt(p, from, to.x, light, t, life, seed));
            case LAUNCH -> FxStage.play(from, life, (p, t) -> BastaoFx.launch(p, from, awake, light, t, life, seed));
            case LANDING -> FxStage.play(from, life, (p, t) -> BastaoFx.landing(p, from, DIVE_RADIUS, n > 0, awake, light, t, life, seed));
            case POP -> FxStage.play(from, life + 8, (p, t) -> BastaoFx.unearth(p, from, n > 0, awake, light, t, life, seed));
            case ROCK -> {
                double far = from.distanceTo(to), size = (n & 2) != 0 ? 1.65 : (n & 1) != 0 ? .5 : .82;
                if (far < .1) return;
                FxStage.play(from.lerp(to, .3), life + 12, (p, t) -> BastaoFx.rock(p, from, to.subtract(from), far, far / life, size, awake, light, t, Math.min(life, BastaoStage.gone(n >> 2) - f.start()), seed));
            }
            case BURST -> FxStage.play(from, life + 4, (p, t) -> BastaoFx.burst(p, from, to.x, (n & 2) != 0, awake, light, t, life, seed));
            case PLATES -> {}
            case WORK -> FxStage.play(from, life + 8, (p, t) -> BastaoFx.work(p, from, to, n, n == TOWER ? 1.5 : WALL_WIDE + .5, n == TOWER ? life - 14 : WALL_HIGH, light, t, life + 8, seed));
            case GATHER -> FxStage.play(here, life, (p, t) -> BastaoFx.gather(p, actor.getPosition(p.partial()), to.x, t, life, seed));
            case COLUMN -> FxStage.play(from, 44, (p, t) -> BastaoFx.column(p, from, to.x, light, t, 44, seed));
            case TOPPLE -> FxStage.play(from, life + 3, (p, t) -> BastaoFx.topple(p, from, to, to.length(), BastaoStage.lean(t), t, life, seed));
            case FALLEN -> FxStage.play(from.lerp(to, .6), life, (p, t) -> BastaoFx.fallen(p, from, to, COLUMN_TIP, own, light, t, life, seed));
            case READY -> FxStage.play(here, life, (p, t) -> {
                var line = BastaoModel.line(actor, p.now);
                if (line != null) BastaoFx.ready(p, line.front(), line.back(), awake, t, life, seed);
            });
            case TAP -> FxStage.play(from, life, (p, t) -> BastaoFx.tap(p, from, n > 0, awake, light, t, life, seed));
            case AWAKEN -> FxStage.play(from, life, (p, t) -> BastaoFx.awaken(p, from, to.x, light, t, life, seed));
        }
    }

    static void paint(Pen p, float partial) {
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.BASTAO || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player)) actor(p, player, style, partial);
        }
        trails(p);
        if (BastaoClient.aiming()) aim(p, partial);
    }

    private static void actor(Pen p, Player player, StyleState style, float partial) {
        Vec3 feet = player.getPosition(partial);
        boolean inside = player == MC.player && SkillEffects.firstPerson(), awake = style.mode() == StyleMode.AWAKENED;
        boolean rising = style.phase().equals(StyleService.AWAKENING);
        if (rising && (p.now - style.phaseStart()) / 20 < timing("enter_mode_full").impact()) return;
        if (awake && !inside && (rising || style.phase().equals("ACTIVE"))) BastaoFx.aura(p, feet, FxStage.light(feet), player.getId());
        var s = BastaoClient.state(player);
        if (s == null || !style.phase().equals("ACTIVE")) return;
        if (s.action() == DIVE && !inside) BastaoFx.dive(p, feet.add(0, -.2, 0), player.getDeltaMovement().add(0, -1, 0), awake, player.getId());
        if (player instanceof net.minecraft.client.player.AbstractClientPlayer actor && s.action() == LEAP && BastaoAnimation.gliding(actor, p.now))
            BastaoFx.glide(p, feet.add(0, inside ? 2.5 : 2.35, 0), 1.6, awake, inside, p.now - s.start() - 9, player.getId());
        var shield = BastaoStage.shield(player);
        if (shield != null) BastaoFx.shield(p, feet.add(0, inside ? .3 : player.getBbHeight() * .38, 0), inside ? 1.45 : player.getBbWidth() * .5 + .85, Pen.span(shield.start() + shield.duration() - p.now, 0, 8), player.getId());
    }

    /** O rastro de cada bastao. Entre dois quadros o caminho e um arco, e nao uma reta. */
    private static void trails(Pen p) {
        var all = BastaoModel.trails();
        all.values().removeIf(q -> q.isEmpty() || p.now - q.getLast().time() > 8 || p.now < q.getLast().time() - 8);
        all.forEach((id, lines) -> {
            List<Vec3[]> path = new ArrayList<>();
            List<Double> times = new ArrayList<>();
            BastaoModel.Line old = null;
            for (var l : lines) {
                if (p.now - l.time() > 5) continue;
                if (old != null) {
                    Vec3 a = old.front().subtract(old.back()), b = l.front().subtract(l.back());
                    double la = a.length(), lb = b.length(), turn = Math.acos(Math.clamp(a.dot(b) / Math.max(1e-6, la * lb), -1, 1));
                    int steps = turn > 2.6 ? 1 : Math.clamp((int) Math.ceil(turn / .16), 1, 14);
                    Vec3 o = old.front().lerp(old.back(), .5), q = l.front().lerp(l.back(), .5);
                    for (int i = 1; i < steps; i++) {
                        double k = (double) i / steps;
                        Vec3 d = a.scale(Math.sin((1 - k) * turn) / la).add(b.scale(Math.sin(k * turn) / lb)).normalize().scale((la + (lb - la) * k) / 2), m = o.lerp(q, k);
                        path.add(new Vec3[]{m.add(d), m.subtract(d)});
                        times.add(old.time() + (l.time() - old.time()) * k);
                    }
                }
                path.add(new Vec3[]{l.front(), l.back()});
                times.add(l.time());
                old = l;
            }
            Entity e = MC.level.getEntity(id < 0 ? -id - 1 : id);
            if (e == null) return;
            var style = AnimationRenderer.STATES.get(e.getUUID());
            boolean own = e == MC.player && SkillEffects.firstPerson() && id >= 0;
            BastaoFx.trail(p, path, times, style != null && style.mode() == StyleMode.AWAKENED, own ? .75 : 1, id);
        });
    }

    /** Arco do salto enquanto a tecla 4 esta apertada. */
    private static void aim(Pen p, float partial) {
        Vec3 start = MC.player.getPosition(partial);
        var mode = StyleClient.local().mode();
        var plan = fightingarts.LeapTrajectory.aim(MC.player, start, start.add(0, MC.player.getEyeHeight(), 0), MC.player.getViewVector(partial), mode);
        if (plan != null) BastaoFx.aim(p, plan.path(), plan.landing(), mode == StyleMode.AWAKENED);
    }
}
