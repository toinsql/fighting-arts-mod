package fightingarts.client;

import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.PistolasFx;
import fightingarts.client.fx.Pen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Pistolas.*;

/** Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint = o que fica ligado o tempo todo. */
final class PistolasVfx {
    private static final Minecraft MC = Minecraft.getInstance();

    private PistolasVfx() {}

    static void start(Fx f) {
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() + f.n();
        boolean own = actor == MC.player && SkillEffects.firstPerson(), awake = f.awake();
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        double life = f.duration(), light = FxStage.light(from.equals(Vec3.ZERO) ? here : from);
        // p desenha, t = ticks desde o comeco do efeito.
        switch (f.kind()) {
            case SWING -> FxStage.play(here, life, (p, t) -> PistolasFx.swing(p, actor.getPosition(p.partial()).add(0, own ? 1.0 : 1.15, 0), actor.getViewVector(p.partial()), f.n(), awake, own, t, life, seed));
            case WAVE -> FxStage.play(from.lerp(to, .5), life + 24, (p, t) -> PistolasFx.wave(p, from, to, WAVE_WIDE, WAVE_SPEED, awake, light, t, life + 6, seed));
            case CHARGE -> FxStage.play(here, life, (p, t) -> {
                Vec3 look = actor.getViewVector(p.partial());
                PistolasFx.charge(p, actor.getEyePosition(p.partial()).add(0, -.25, 0).add(look.scale(own ? 2.9 : 1.9)), look, awake, t, life, seed);
            });
            case THRUST -> FxStage.play(from, life + 6, (p, t) -> PistolasFx.thrust(p, from, to, awake, own, light, t, life + 6, seed));
            case BLAST -> FxStage.play(from, life, (p, t) -> PistolasFx.blast(p, from, to.x, awake, light, t, life, seed));
            case LAUNCH -> FxStage.play(from, life, (p, t) -> PistolasFx.launch(p, from, awake, light, t, seed));
            case LANDING -> FxStage.play(from, life, (p, t) -> PistolasFx.landing(p, from, f.n() > 0, awake, light, t, life, seed));
            case FLURRY -> FxStage.play(from, life + 6, (p, t) -> PistolasFx.flurry(p, from, to, f.n(), light, t, life, seed));
            case CHANT -> FxStage.play(from, life, (p, t) -> PistolasFx.chant(p, from, to.x, t, life, seed));
            case GATHER -> FxStage.play(from, life, (p, t) -> PistolasFx.gather(p, actor.getPosition(p.partial()), to.x, t, life, seed));
            case FINISH -> FxStage.play(from, life, (p, t) -> PistolasFx.finish(p, from, to.x, light, t, life, seed));
            case READY -> FxStage.play(here, life, (p, t) -> PistolasFx.ready(p, actor.getPosition(p.partial()), t, life, seed));
            case AWAKEN -> FxStage.play(from, life, (p, t) -> PistolasFx.finish(p, from, to.x * .5, light, t, life, seed));
        }
    }

    static void paint(Pen p, float partial) {
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.PISTOLAS || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player)) actor(p, player, style, partial);
        }
        if (PistolasClient.aiming()) aim(p, partial);
    }

    private static void actor(Pen p, Player player, StyleState style, float partial) {
        Vec3 feet = player.getPosition(partial);
        boolean inside = player == MC.player && SkillEffects.firstPerson(), awake = style.mode() == StyleMode.AWAKENED;
        boolean rising = style.phase().equals(StyleService.AWAKENING);
        if (rising && (p.now - style.phaseStart()) / 20 < timing("enter_mode_full").impact()) return;
        if (awake && !inside && (rising || style.phase().equals("ACTIVE"))) PistolasFx.aura(p, feet, FxStage.light(feet), player.getId());
        var s = PistolasClient.state(player);
        if (s != null && s.action() == DIVE && !inside) PistolasFx.dive(p, feet.add(0, -.2, 0), player.getDeltaMovement().add(0, -1, 0), awake, player.getId());
    }

    /** Arco do salto enquanto a tecla 4 esta apertada. */
    private static void aim(Pen p, float partial) {
        Vec3 start = MC.player.getPosition(partial);
        var plan = fightingarts.LeapTrajectory.aim(MC.player, start, start.add(0, MC.player.getEyeHeight(), 0), MC.player.getViewVector(partial), StyleClient.local().mode());
        if (plan != null) PistolasFx.aim(p, plan.path(), plan.landing());
    }
}
