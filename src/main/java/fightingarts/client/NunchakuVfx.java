package fightingarts.client;

import fightingarts.GhostEntity;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.NunchakuFx;
import fightingarts.client.fx.Pen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Nunchaku.*;

/** Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint = o que fica ligado o tempo todo. */
final class NunchakuVfx {
    private static final Minecraft MC = Minecraft.getInstance();

    private NunchakuVfx() {}

    static void start(Fx f) {
        if (MC.level == null) return;
        if (f.kind() == Effect.WORM) { NunchakuWorm.move(f); return; }
        Entity actor = MC.level.getEntity(f.actor());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() + f.n();
        boolean own = actor == MC.player && SkillEffects.firstPerson(), awake = f.awake();
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        int n = f.n();
        double life = f.duration(), light = FxStage.light(from.equals(Vec3.ZERO) ? here : from);
        // p desenha, t = ticks desde o comeco do efeito.
        switch (f.kind()) {
            case SWING -> FxStage.play(here, life, (p, t) -> NunchakuFx.swing(p, actor.getPosition(p.partial()).add(0, own ? 1.0 : 1.15, 0), actor.getViewVector(p.partial()), n, awake, own, t, life, seed));
            case MILL -> FxStage.play(here, life, (p, t) -> NunchakuFx.mill(p, actor.getPosition(p.partial()), actor.getViewVector(p.partial()), n, awake, own, light, t, life, seed));
            case DISC -> FxStage.play(from, life + 8, (p, t) -> NunchakuFx.disc(p, from, to, DISC_SPEED, DISC_FROM, DISC_TO, DISC_LIFE, n, awake, light, t, seed));
            case DEFLECT -> FxStage.play(from, life, (p, t) -> NunchakuFx.deflect(p, from, to, t, seed));
            case CYCLONE -> FxStage.play(from, life + 2, (p, t) -> NunchakuFx.cyclone(p, actor.getPosition(p.partial()), to.x, awake, own, light, t, life - 6, seed));
            case DRAG -> FxStage.play(from, life, (p, t) -> NunchakuFx.drag(p, from, to.x, n, light, t, life, seed));
            case THROW -> FxStage.play(from, life, (p, t) -> NunchakuFx.hurl(p, from, to.x, awake, light, t, life, seed));
            case STRIKE -> FxStage.play(from, life, (p, t) -> NunchakuFx.strike(p, from, awake, light, t, life, seed));
            case STOMP -> {
                FxStage.play(from, life, (p, t) -> NunchakuFx.stomp(p, from, to.x, RING_SPEED, awake, light, t, life, seed));
                if (awake && n == 0) for (int i = 0; i < ECHO_STOMPS.length; i++) stomper(actor, from, i, ECHO_STOMPS[i] - STOMP_AT, seed);
            }
            case FOOT -> FxStage.play(from, life, (p, t) -> NunchakuFx.foot(p, from, to, FOOT_RADIUS, n, light, t, life, seed));
            case LAUNCH -> FxStage.play(from, life, (p, t) -> NunchakuFx.launch(p, from, awake, light, t, seed));
            case LANDING -> FxStage.play(from, life + 4, (p, t) -> NunchakuFx.landing(p, from, n > 0, 3.2, RING_SPEED, awake, light, t, life + 4, seed));
            case PORTAL -> FxStage.play(from, n == 0 ? 30 : life, (p, t) -> NunchakuFx.portal(p, from, n == 0 ? 1.5 : 1.7, light, t, n == 0 ? 30 : life, seed));
            case CRASH -> FxStage.play(from, life, (p, t) -> NunchakuFx.crash(p, from, to.x, light, t, life, seed));
            case VANISH -> FxStage.play(from, life, (p, t) -> NunchakuFx.vanish(p, from, light, t, life, seed));
            case POP -> FxStage.play(from, life, (p, t) -> NunchakuFx.pop(p, from, n > 0, light, t, life, seed));
            case LINK -> FxStage.play(from, life, (p, t) -> NunchakuFx.last(p, from, to, LINK_JOIN, LINK_CRASH, own, light, t, life, seed));
            case LINK_CRASH -> FxStage.play(from, life, (p, t) -> NunchakuFx.lastCrash(p, from, to, LINK_BLAST, light, t, life, seed));
            case ECHO -> FxStage.play(from, life, (p, t) -> {
                // Ele nasce um pouco atras, bate no tick 3 e se desfaz passando pelo alvo.
                Vec3 way = Pen.flat(to.subtract(from)), at = from.add(way.scale(-.7 + .9 * Pen.out(t / 4)));
                NunchakuGhost.of(n == 2 ? "hit3" : n == 1 ? "hit2" : "hit1", n == 2 ? .05 + t * .05 : t * .035, at, way).draw(p, true, .9 * Math.min(1, (t + 1) / 2), Pen.ease((t - 5) / 9), seed);
                NunchakuFx.echo(p, from, to, n, t, 3, life, seed);
            });
            case GATHER -> FxStage.play(from, life, (p, t) -> {
                NunchakuFx.gather(p, actor.getPosition(p.partial()), to.x, t, life, seed);
                peel(p, actor, t, life, seed);
            });
            case READY -> FxStage.play(here, life, (p, t) -> NunchakuFx.ready(p, actor.getPosition(p.partial()), t, life, seed));
            case AWAKEN -> FxStage.play(from, life, (p, t) -> NunchakuFx.awaken(p, from, to.x, light, t, life, seed));
            default -> {}
        }
    }

    /** Um fantasma salta do corpo do jogador e pisa em volta do lugar onde o pe vai cair. Os lugares sao os do servidor. */
    private static void stomper(Entity actor, Vec3 from, int n, int hit, long seed) {
        Vec3 ahead = Vec3.directionFromRotation(0, actor.getYRot()), foot = from.add(ahead.scale(FOOT_AHEAD));
        double angle = Math.atan2(ahead.z, ahead.x) + (n == 0 ? -1.35 : n == 1 ? 1.35 : 0);
        Vec3 spot = floor(foot.add(Math.cos(angle) * 3.4, 0, Math.sin(angle) * 3.4), foot), way = foot.subtract(spot);
        double strike = timing("skill3").impact(), stomp = STOMP_AT / 20.0;
        FxStage.play(spot, Math.max(0, hit - 6), 20, (p, t) -> {
            double k = Math.clamp(t / 6, 0, 1);
            Vec3 at = from.lerp(spot, Pen.ease(k)).add(0, 2.4 * Math.sin(Math.PI * k), 0);
            NunchakuGhost.of("skill3", stomp - .3 + Math.min(.55, t * .05), at, way).draw(p, true, .92, Pen.ease((t - 10) / 9), seed + n);
        });
    }

    private static Vec3 floor(Vec3 at, Vec3 other) {
        var hit = MC.level.clip(new ClipContext(at.add(0, 1.5, 0), at.add(0, -4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MC.player));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? new Vec3(at.x, other.y, at.z) : hit.getLocation();
    }

    /** Despertar: quatro fantasmas se soltam do corpo, giram em volta e no fim se jogam todos para dentro. */
    private static void peel(Pen p, Entity actor, double t, double life, long seed) {
        Vec3 feet = actor.getPosition(p.partial());
        for (int i = 0; i < 4; i++) {
            double born = 8 + i * 5, age = t - born;
            if (age < 0) continue;
            double in = Pen.in(Pen.span(t, life - 5, life)), out = Pen.out(age / 9), w = Math.toRadians(actor.getYRot()) + i * Math.TAU / 4 + .7 + Math.max(0, t - 26) * (.03 + .0016 * (t - 26));
            Vec3 d = Pen.polar(w, 1, 0), at = feet.add(d.scale(2.0 * out * (1 - in)));
            NunchakuGhost.of("idle", (t + i * 7) / 20 % 2, at, d.scale(-1)).draw(p, true, .85 * Math.min(1, age / 4), .12 + .5 * (1 - out), seed + i);
        }
    }

    static void paint(Pen p, float partial) {
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.NUNCHAKU || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player) && !NunchakuClient.gone(player)) actor(p, player, style, partial);
        }
        NunchakuWorm.paint(p, partial);
        for (var e : MC.level.entitiesForRendering())
            if (e instanceof GhostEntity g && g.owner() == MC.player && g.distanceToSqr(p.eye) > 2.2) NunchakuFx.mark(p, g.getPosition(partial).add(0, g.getBbHeight(), 0), g.getId());
    }

    private static void actor(Pen p, Player player, StyleState style, float partial) {
        Vec3 feet = player.getPosition(partial);
        boolean inside = player == MC.player && SkillEffects.firstPerson(), awake = style.mode() == StyleMode.AWAKENED;
        boolean rising = style.phase().equals(StyleService.AWAKENING);
        if (rising && (p.now - style.phaseStart()) / 20 < timing("enter_mode_full").impact()) return;
        if (awake && !inside && (rising || style.phase().equals("ACTIVE"))) NunchakuFx.aura(p, feet, FxStage.light(feet), player.getId());
        var s = NunchakuClient.state(player);
        if (s == null) return;
        if (!inside) NunchakuFx.echoes(p, feet, s.echoes(), awake, 0, player.getId());
        if (s.action() == DIVE && !inside) NunchakuFx.dive(p, feet.add(0, -.2, 0), player.getDeltaMovement().add(0, -1, 0), awake, player.getId());
        if (s.action() != LEAP) return;
        double age = p.now - s.start();
        if (age < 3) return;
        NunchakuFx.rotor(p, feet.add(0, inside ? player.getEyeHeight() + .3 : 2.35, 0), floor(feet, feet.add(0, -9, 0)).y, awake, inside, FxStage.light(feet), age, player.getId());
    }
}
