package fightingarts.client;

import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.YoyoFx;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Yoyo.*;
import static fightingarts.client.fx.Pen.ease;
import static fightingarts.client.fx.Pen.side;

/** Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint = o que acompanha o lutador o tempo todo. */
final class YoyoVfx {
    private static final Minecraft MC = Minecraft.getInstance();

    private YoyoVfx() {}

    private static boolean own(Entity e) { return e == MC.player && SkillEffects.firstPerson(); }

    private static Vec3 hand(Entity e, Pen p) { return YoyoModel.hand(e, 0, p.now, p.partial()); }

    private static Vec3 open(Entity e, Vec3 from, Vec3 to) { return MC.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getLocation(); }

    static void start(Fx f) {
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor()), target = f.target() < 0 ? null : MC.level.getEntity(f.target());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() * 3L + f.n();
        boolean own = own(actor), awake = f.awake();
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        double life = f.duration(), light = FxStage.light(from.equals(Vec3.ZERO) ? here : from);
        int n = f.n();
        switch (f.kind()) {
            case SWING -> {
                if (n <= 4) return;
                FxStage.play(here, 2, 13, (p, t) -> {
                    Vec3 look = actor.getViewVector(p.partial());
                    YoyoFx.gust(p, actor.getEyePosition(p.partial()).add(0, own ? -.55 : -.35, 0), look, n - 4, BLOW_REACH[n - 4][1], awake, t, 11, seed);
                });
            }
            case BACK -> {
                Vec3[] at = {from.equals(Vec3.ZERO) ? null : from};
                FxStage.play(here, life, (p, t) -> {
                    if (at[0] == null) {
                        var place = YoyoModel.away(actor, p.now, p.partial());
                        at[0] = place == null ? hand(actor, p) : place.at();
                    }
                    YoyoFx.back(p, at[0], hand(actor, p), awake, t, life, seed);
                });
            }
            case SPARK -> FxStage.play(from, life, (p, t) -> YoyoFx.spark(p, from, to, awake, t, seed));
            case SPIN -> {
                // Criatura: a helice fica ligada pelo tempo do golpe. Jogador: quem desenha e actor(), enquanto a tecla estiver apertada.
                if (actor instanceof Player) return;
                FxStage.play(here, life, (p, t) -> {
                    Vec3 look = actor.getViewVector(p.partial()), eye = actor.getEyePosition(p.partial());
                    YoyoFx.helix(p, YoyoModel.helix(eye, look, side(look).cross(look), false), look, 0, awake, false, light, ease(t / 4), ease((t - life + 5) / 5), seed);
                });
            }
            case DEFLECT -> FxStage.play(from, life, (p, t) -> YoyoFx.deflect(p, from, to, awake, t, life, seed));
            case GUST -> FxStage.play(from, life, (p, t) -> YoyoFx.release(p, from, to, awake, t, life, seed));
            case TORNADO -> {
                // O mesmo passeio do servidor, passo a passo.
                Vec3[] at = {from, from};
                int[] step = {0};
                FxStage.play(from, life, (p, t) -> {
                    while (step[0] < Math.min(TORNADO_TICKS, (int) t)) {
                        step[0]++;
                        at[0] = at[1];
                        Vec3 next = at[1].add(to.scale(TORNADO_SPEED));
                        if (clear(actor, at[1].add(0, 1.2, 0), next.add(0, 1.2, 0))) at[1] = floor(actor, next);
                    }
                    Vec3 o = at[0].lerp(at[1], step[0] >= TORNADO_TICKS ? 1 : t - Math.floor(t));
                    YoyoFx.tornado(p, o, TORNADO_RADIUS, 5.2, true, light, ease(t / 5), ease((t - TORNADO_TICKS) / 10), seed);
                });
            }
            case UP -> FxStage.play(from, life, (p, t) -> YoyoFx.up(p, from, to.equals(Vec3.ZERO) ? actor.getLookAngle() : to, UP_RADIUS, awake, light, t, life, seed));
            case LASSO -> FxStage.play(from, life, (p, t) -> {
                Vec3 way = to.subtract(from);
                YoyoFx.cast(p, from, from.lerp(to, Math.min(1, t / LASSO_TICKS)), way.normalize(), awake, t, life, seed);
            });
            case CATCH -> {
                if (target != null) FxStage.play(target.position(), life, (p, t) -> {
                    if (target.isAlive() && YoyoClient.caught(actor).contains(target.getId()) && (t < 10 || held(actor)))
                        YoyoFx.wrap(p, target.getPosition(p.partial()), target.getBbWidth(), target.getBbHeight(), awake, t, life, seed);
                });
            }
            case TUG, HURL -> {
                if (target != null) FxStage.play(target.position(), life, (p, t) -> {
                    Vec3 c = target.getPosition(p.partial()).add(0, target.getBbHeight() * .5, 0);
                    YoyoFx.haul(p, c, f.kind() == Effect.HURL ? to : actor.getEyePosition(p.partial()).subtract(c), target.getBbWidth(), awake, light, t, life, seed);
                });
            }
            case BAR -> FxStage.play(from, life, (p, t) -> YoyoFx.stick(p, from, to, awake, light, t - n, seed));
            case DUD -> {
                if (n == 0) FxStage.play(to, life, (p, t) -> YoyoFx.dud(p, to, t - from.distanceTo(to) / BAR_FLIGHT, seed));
            }
            case HOOK -> FxStage.play(to, life, (p, t) -> YoyoFx.snap(p, to, awake, t - n, seed));
            case FLICK -> FxStage.play(from, life, (p, t) -> YoyoFx.flick(p, from, to, awake, light, t, life, seed));
            case KICK -> FxStage.play(from, life, (p, t) -> YoyoFx.kick(p, from, to, awake, t, life, seed));
            case LAUNCH -> FxStage.play(from, life, (p, t) -> YoyoFx.launch(p, from, awake, light, t, seed));
            case LANDING -> FxStage.play(from, life, (p, t) -> YoyoFx.landing(p, from, n > 0, awake, light, t, life, seed));
            case MOON -> FxStage.play(to, life, (p, t) -> YoyoFx.moon(p, hand(actor, p), to, MOON_RADIUS, MOON_PULL, MOON_AT, MOON_BURST, light, t, seed));
            case BURST -> FxStage.play(from, life, (p, t) -> YoyoFx.burst(p, from, to.x, n == 1, light, t, life, seed));
            case SWEEP -> FxStage.play(here, life, (p, t) -> YoyoFx.sweep(p, actor.getPosition(p.partial()), STORM_RADIUS, n, t, life, seed));
            case STORM -> FxStage.play(here, life, (p, t) -> YoyoFx.storm(p, actor.getPosition(p.partial()), STORM_RADIUS, ease((t - 2) / 9), ease(t / STORM_END), ease((t - STORM_END) / 9), own(actor), light, seed));
            case CALL -> FxStage.play(from, life, (p, t) -> YoyoFx.call(p, from, hand(actor, p), t, life, seed));
            case MOUNT -> FxStage.play(from, life, (p, t) -> YoyoFx.mount(p, from, own, light, t, life, seed));
            case FEATHER -> FxStage.play(from, life, (p, t) -> YoyoFx.feather(p, from, target == null ? to : target.getPosition(p.partial()).add(0, target.getBbHeight() * .5, 0), n, FEATHER_FLIGHT, target != null, light, t, life, seed));
            case CRASH -> {
                double yaw = actor.getYRot();
                FxStage.play(from, life, (p, t) -> YoyoFx.crash(p, from, yaw, to.x, light, t, life, seed));
            }
            case SWAP -> FxStage.play(here, life, (p, t) -> YoyoFx.swap(p, hand(actor, p), awake, t, seed));
            case GALE -> FxStage.play(here, life, (p, t) -> YoyoFx.gale(p, actor.getPosition(p.partial()), awake, own, t, life, seed));
            case READY -> FxStage.play(here, life, (p, t) -> YoyoFx.ready(p, actor.getPosition(p.partial()), hand(actor, p), t, life, seed));
            case COCOON -> FxStage.play(from, life, (p, t) -> YoyoFx.cocoon(p, from, t, life, seed));
            case AWAKEN -> {
                FxStage.play(from, life, (p, t) -> YoyoFx.awaken(p, from, to, light, t, life, seed));
                double yaw = Math.toDegrees(Math.atan2(-to.x, to.z));
                PaperStage.play(life, (b, t) -> YoyoStage.shade(b, from, yaw, t, life));
            }
            // YoyoModel e YoyoStage desenham estes: sao o proprio yo-yo e as barras.
            case NAP, DOG, DROPPED, PLUNGE -> {}
        }
    }

    private static boolean held(Entity e) {
        var k = YoyoClient.state(e);
        return k != null && (k.action() == HELD || k.action() == LASSO || k.action() == HURL);
    }

    private static boolean clear(Entity e, Vec3 a, Vec3 b) { return MC.level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS; }

    private static Vec3 floor(Entity e, Vec3 at) {
        var hit = MC.level.clip(new ClipContext(at.add(0, 1.25, 0), at.subtract(0, .7, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        return hit.getType() == HitResult.Type.MISS ? at.subtract(0, .7, 0) : hit.getLocation();
    }

    // ================================================================ O QUE ACOMPANHA O LUTADOR

    static void paint(Pen p, float partial) {
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.YOYO || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player)) actor(p, player, style, partial);
        }
        for (var e : YoyoClient.fighters()) if (e.distanceToSqr(p.eye) < 48 * 48) moving(p, e, YoyoModel.deed(e, p.now), partial);
        if (YoyoClient.aiming()) aim(p, partial);
        var bar = YoyoClient.wanted();
        if (bar != null && p.now > bar.lands()) YoyoFx.wanted(p, bar.tip(), bar.way(), YoyoClient.awake(MC.player));
    }

    /** O rastro de quem esta no meio de um golpe. */
    private static void moving(Pen p, LivingEntity e, YoyoModel.Deed k, float partial) {
        if (k == null || k.action() == 0) return;
        double t = p.now - k.start();
        Vec3 hand = hand(e, p);
        int seed = e.getId() * 13 + (int) (k.start() % 1000);
        switch (k.action()) {
            case BASIC -> {
                if (t < 1.5 || t > 14) return;
                boolean line = k.combo() == 3;
                // Na altura dos olhos o corte seria so um risco: em primeira pessoa ele deita para baixo e da para ver.
                Vec3 lean = hand.add(0, line ? -.6 : own(e) ? -2.4 : 0, 0);
                YoyoFx.trail(p, YoyoModel.trail(e, p.now, partial, line ? 2.6 : 3.4, 40), lean, line ? .10 : .28, .10, k.awake(), k.gale(), line && t > 9 ? ease((t - 9) / 3) : ease((t - 6) / 4), seed);
            }
            case RETURN -> YoyoFx.trail(p, YoyoModel.trail(e, p.now, partial, 2.6, 20), hand.add(0, 1, 0), .06, .10, k.awake(), k.gale(), ease((t - 6) / 3), seed);
            case GUST, UP, STORM, LASSO, RIDE -> {
                double deep = k.action() == STORM ? .22 : k.action() == LASSO && t < THROW_AT ? .4 : .05;
                double back = k.action() == STORM ? 4.2 : 2.6;
                // A roda em cima da cabeca e o arremesso sao dois cortes, e nao um so com quina.
                if (k.action() == LASSO && t >= THROW_AT) back = Math.min(back, t - THROW_AT);
                YoyoFx.trail(p, YoyoModel.trail(e, p.now, partial, back, 30), hand, deep, .10, k.awake(), false, .05, seed);
            }
            default -> {}
        }
    }

    private static void actor(Pen p, Player player, StyleState style, float partial) {
        Vec3 feet = player.getPosition(partial), look = player.getViewVector(partial), eye = player.getEyePosition(partial);
        boolean inside = own(player), awake = style.mode() == StyleMode.AWAKENED, rising = style.phase().equals(StyleService.AWAKENING);
        int seed = player.getId();
        if (rising && (p.now - style.phaseStart()) / 20 < timing("enter_mode_full").impact() + 1.2) return;
        var s = YoyoClient.state(player);
        int action = s == null ? 0 : s.action();
        boolean mounted = action == RIDE || action == PLUNGE;
        if (awake && !inside && !mounted && (rising || style.phase().equals("ACTIVE"))) {
            boolean fast = action == HOOKED || !player.onGround();
            YoyoFx.aura(p, feet, Vec3.directionFromRotation(0, player.yBodyRotO + (player.yBodyRot - player.yBodyRotO) * partial), fast ? 1 : 0, FxStage.light(feet), seed);
        }
        if (s == null || !style.phase().equals("ACTIVE")) return;
        var k = YoyoModel.deed(player, p.now);
        moving(p, player, k, partial);
        double t = p.now - s.start(), light = FxStage.light(feet), spin = s.spin(p.now) / SPIN_MAX;
        switch (action) {
            case SLEEP -> YoyoFx.hum(p, YoyoClient.spot(player, p.now), look.scale(.45).add(side(look).scale(.9)), spin, awake, ease(t / 3), seed);
            case SHIELD, GUST -> {
                Vec3 up = side(look).cross(look), c = YoyoModel.helix(eye, look, up, inside);
                boolean on = action == SHIELD;
                double cone = awake ? Math.max(1, open(player, eye, eye.add(look.scale(CONE_REACH))).distanceTo(eye) - 1.2) : 0;
                YoyoFx.helix(p, c, look, cone, awake, inside, light, on ? ease(t / SHIELD_FROM) : 1, on ? 0 : ease(t / 7), seed);
            }
            case WALK, UP -> {
                Vec3 spot = YoyoClient.spot(player, p.now);
                YoyoFx.track(p, List.copyOf(YoyoClient.track(player)), awake, FxStage.light(spot), action == UP ? ease(t / 14) : 0, seed);
                if (action == WALK && t > WALK_FROM || action == UP && t < UP_AT) YoyoFx.roll(p, spot, YoyoClient.heading(player), awake, light, seed);
            }
            case LASSO -> {
                if (t < THROW_AT) YoyoFx.loop(p, eye.add(0, .95, 0).add(look.scale(.15)), .35 + .85 * ease(t / 4), awake, t, seed);
                if (awake) {
                    Vec3 mouth = eye.add(0, -.25, 0);
                    YoyoFx.funnel(p, mouth, look, open(player, mouth, mouth.add(look.scale(LASSO_REACH[1]))).distanceTo(mouth), FUNNEL * .75, light, ease(t / 4), ease((t - THROW_AT - LASSO_TICKS) / 4), seed);
                }
            }
            case HOOKED -> {
                Vec3 v = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
                YoyoFx.rush(p, feet.add(0, .9, 0), v, awake, inside, seed);
            }
            case DIVE -> { if (!inside) YoyoFx.dive(p, feet.add(0, -.2, 0), player.getDeltaMovement().add(0, -1, 0), awake, seed); }
            case RIDE -> {
                Vec3 v = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
                if (!inside) YoyoFx.wings(p, feet.add(0, .7, 0), v, YoyoStage.beat(player), YoyoStage.bank(player), seed);
                YoyoFx.rush(p, feet.add(0, 1, 0), v, true, inside, seed);
            }
            case PLUNGE -> YoyoFx.plunge(p, feet.add(0, .5, 0), s.anchor().equals(Vec3.ZERO) ? look : s.anchor(), inside, t, seed);
            default -> {}
        }
    }

    /** Arco do salto enquanto a tecla 4 esta apertada. */
    private static void aim(Pen p, float partial) {
        Vec3 start = MC.player.getPosition(partial);
        var plan = fightingarts.LeapTrajectory.aim(MC.player, start, start.add(0, MC.player.getEyeHeight(), 0), MC.player.getViewVector(partial), StyleClient.local().mode());
        if (plan != null) YoyoFx.aim(p, plan.path(), plan.landing());
    }
}
