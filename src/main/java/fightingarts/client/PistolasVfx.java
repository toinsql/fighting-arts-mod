package fightingarts.client;

import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.PistolasFx;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Pistolas.*;

/** Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint = o que fica ligado o tempo todo. */
final class PistolasVfx {
    private static final Minecraft MC = Minecraft.getInstance();
    /** Quando cada moeda no ar levou o tiro, para ela sumir na hora. */
    private static final Map<Integer, Double> TAKEN = new HashMap<>();

    private PistolasVfx() {}

    /** O cano daquela mao agora: {lugar, direcao, lado}. Sem desenho recente, um ponto perto do ombro. */
    private static Vec3[] barrel(Entity actor, int hand, Pen p) {
        var b = PistolasModel.barrel(actor, hand, p.now);
        if (b != null) return new Vec3[]{b.at(), b.way(), b.side()};
        Vec3 look = actor.getViewVector(p.partial()), side = Pen.side(look);
        return new Vec3[]{actor.getEyePosition(p.partial()).add(look.scale(.9)).add(side.scale(hand == 0 ? .25 : -.25)).add(0, -.3, 0), look, side};
    }

    private static Vec3 middle(Entity actor, Pen p) { return barrel(actor, 0, p)[0].lerp(barrel(actor, 1, p)[0], .5); }

    private static Vec3[] guns(Entity actor, Pen p) { return new Vec3[]{barrel(actor, 0, p)[0], barrel(actor, 1, p)[0]}; }

    static void start(Fx f) {
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor()), target = f.target() < 0 ? null : MC.level.getEntity(f.target());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() * 3L + f.n();
        boolean own = actor == MC.player && SkillEffects.firstPerson(), awake = f.awake();
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        double life = f.duration(), light = FxStage.light(from.equals(Vec3.ZERO) ? here : from), floor = actor.getY();
        int n = f.n();
        switch (f.kind()) {
            case BULLET -> {
                boolean small = (n & SMALL) != 0, fang = (n & FANGED) != 0;
                PistolasModel.fired(actor, n & BOTH, f.start());
                for (int hand = 0; hand < 2; hand++) {
                    if ((n & 1 << hand) == 0) continue;
                    int h = hand;
                    // O lugar do cano e lido no primeiro quadro e guardado: o risco nao anda com a mao.
                    Vec3[][] gun = new Vec3[1][];
                    FxStage.play(here, small ? 8 : 16, (p, t) -> {
                        if (gun[0] == null) gun[0] = barrel(actor, h, p);
                        PistolasFx.tracer(p, gun[0][0], to, fang, small, awake, light, t, seed + h);
                        PistolasFx.flash(p, barrel(actor, h, p)[0], to.subtract(gun[0][0]), small ? .55 : .9, awake || fang, own, light, t, seed + h);
                    });
                    Vec3[] out = new Vec3[2];
                    FxStage.play(here, small ? 16 : 26, (p, t) -> {
                        if (out[0] == null) {
                            var g = barrel(actor, h, p);
                            out[0] = g[0].subtract(g[1].scale(.42)).add(0, .07, 0);
                            out[1] = Pen.flat(g[2].scale(h == 0 ? 1 : -1));
                        }
                        PistolasFx.casing(p, out[0], out[1], floor, light, t, small ? 16 : 26, seed + h * 7);
                    });
                }
            }
            case MUZZLE -> FxStage.play(here, life, (p, t) -> {
                for (int hand = 0; hand < 2; hand++) if ((n & 1 << hand) != 0) PistolasFx.loaded(p, new Vec3[]{barrel(actor, hand, p)[0]}, here, false, t, life, seed + hand);
            });
            case CHARGE -> FxStage.play(here, life, (p, t) -> PistolasFx.charge(p, middle(actor, p).add(own ? p.look.scale(1.1) : Vec3.ZERO), actor.getViewVector(p.partial()), awake, t, life, seed));
            case DOUBLE -> {
                PistolasModel.fired(actor, BOTH, f.start());
                Vec3[] at = new Vec3[1];
                FxStage.play(from, life, (p, t) -> {
                    if (at[0] == null) at[0] = middle(actor, p);
                    PistolasFx.twin(p, at[0], to, to.subtract(at[0]), awake, own, light, t, life, seed);
                });
            }
            case BEAM -> FxStage.play(here, life + 2, (p, t) -> {
                PistolasModel.fired(actor, BOTH, p.now);
                Vec3 eye = actor.getEyePosition(p.partial()), look = actor.getViewVector(p.partial());
                Vec3 end = MC.level.clip(new ClipContext(eye, eye.add(look.scale(SHOT_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, actor)).getLocation();
                PistolasFx.beam(p, middle(actor, p), end, own, light, t, life, seed);
            });
            case BLAST -> FxStage.play(from, life, (p, t) -> PistolasFx.blast(p, from, to.x, n > 0, awake, light, t, life, seed));
            case MARK -> {
                if (target != null) FxStage.play(target.position(), life, (p, t) -> {
                    if (target.isAlive()) PistolasFx.mark(p, target.getPosition(p.partial()).add(0, target.getBbHeight(), 0), awake, t, life, seed);
                });
            }
            case HOPS -> {
                int i = n & 15;
                boolean first = i == 0 && from.distanceTo(actor.getEyePosition()) < 1;
                if (first) PistolasModel.fired(actor, LEFT, f.start());
                Vec3[] a = new Vec3[1];
                FxStage.play(from, life, (p, t) -> {
                    if (a[0] == null) a[0] = first ? barrel(actor, 1, p)[0] : from;
                    if (first) PistolasFx.flash(p, a[0], to.subtract(a[0]), 1.1, awake, own, light, t, seed);
                    PistolasFx.hop(p, a[0], to, i, (n & 64) != 0, awake, t - i * HOP, seed);
                });
            }
            case COINS -> {
                int key = f.actor() * 4 + n;
                TAKEN.remove(key);
                FxStage.play(to, life, (p, t) -> {
                    if (!TAKEN.containsKey(key)) PistolasFx.coin(p, from, to, light, t, life, seed);
                });
            }
            case COIN -> {
                PistolasModel.fired(actor, n, f.start());
                TAKEN.put(f.actor() * 4 + (n == RIGHT ? 0 : n == LEFT ? 1 : 2), (double) f.start());
                for (int hand = 0; hand < 2; hand++) {
                    if ((n & 1 << hand) == 0) continue;
                    int h = hand;
                    Vec3[] a = new Vec3[1];
                    FxStage.play(to, life, (p, t) -> {
                        if (a[0] == null) a[0] = barrel(actor, h, p)[0];
                        PistolasFx.flash(p, a[0], to.subtract(a[0]), 1, true, own, light, t, seed + h);
                        PistolasFx.coinHit(p, a[0], to, t, life, seed);
                    });
                }
            }
            case DROP -> FxStage.play(to, life, (p, t) -> PistolasFx.rain(p, from, target == null ? to : target.getPosition(p.partial()).add(0, target.getBbHeight() * .5, 0), n, light, t, life, seed));
            case STEAM -> FxStage.play(from, life, (p, t) -> PistolasFx.steam(p, from.add(to.scale(.8)).add(0, -.3, 0), to, STEAM_RANGE, light, t, life, seed));
            case RECOIL -> {
                PistolasModel.fired(actor, BOTH, f.start());
                Vec3[] a = new Vec3[1];
                FxStage.play(from, life, (p, t) -> {
                    if (a[0] == null) a[0] = middle(actor, p);
                    PistolasFx.recoil(p, a[0], to, RECOIL_RANGE, awake, own, light, t, life, seed);
                });
            }
            case LANDING -> FxStage.play(from, life, (p, t) -> PistolasFx.landing(p, from, awake, light, t, life, seed));
            case VIPER -> {
                int hands = n & BOTH, hand = hands == LEFT ? 1 : 0;
                PistolasModel.fired(actor, hands, f.start());
                Vec3 look = actor.getLookAngle();
                Vec3[] a = new Vec3[1];
                FxStage.play(from, life + 8, (p, t) -> {
                    if (a[0] == null) a[0] = hands == BOTH ? middle(actor, p) : barrel(actor, hand, p)[0];
                    PistolasFx.flash(p, a[0], look, 1, true, own, light, t, seed);
                    PistolasFx.viper(p, a[0], target == null ? to : target.getPosition(p.partial()).add(0, target.getBbHeight() * .55, 0), look, hands, n >> 4, light, t, life, seed);
                });
            }
            case STUCK -> FxStage.play(from, life, (p, t) -> {
                if (target == null) PistolasFx.stuck(p, from, .1, .1, n, light, t, life, seed);
                else PistolasFx.stuck(p, target.getPosition(p.partial()).add(0, target.getBbHeight() * .5, 0), target.getBbWidth(), target.getBbHeight(), n, light, t, life, seed);
            });
            case BURST -> FxStage.play(from, life, (p, t) -> PistolasFx.blast(p, from, to.x, false, true, light, t, life, seed));
            case MAW -> FxStage.play(here, life, (p, t) -> {
                var g = guns(actor, p);
                PistolasFx.maw(p, g[0], g[1], actor.getViewVector(p.partial()), t, life, seed);
            });
            case BROOD -> {
                PistolasModel.fired(actor, BOTH, f.start());
                Vec3[] a = new Vec3[1];
                FxStage.play(from, life, (p, t) -> {
                    if (a[0] == null) a[0] = middle(actor, p);
                    PistolasFx.brood(p, a[0], to, n, own, light, t, life, seed);
                });
            }
            case COIL -> {
                if (target == null) return;
                Vec3 look = to.subtract(from).normalize();
                FxStage.play(target.position(), life, (p, t) -> PistolasFx.coil(p, from.add(look.scale(1.2)), target.getPosition(p.partial()), target.getBbWidth(), target.getBbHeight(), look, n,
                        BITE_AFTER, SQUEEZE_AT - BROOD_AT + n, light, t, life, seed));
            }
            case SQUEEZE -> FxStage.play(from, life, (p, t) -> PistolasFx.squeeze(p, target == null ? from : target.getPosition(p.partial()).add(0, target.getBbHeight() * .5, 0), target == null ? 1.8 : target.getBbHeight(), t, life, seed));
            case TOSS -> FxStage.play(from, life, (p, t) -> {
                PistolasFx.landing(p, from, true, light, t, life, seed);
                if (t > 8 && t < 22) PistolasFx.loaded(p, guns(actor, p), from, false, (t - 8) % 7, 8, seed);
            });
            case SERPENT -> FxStage.play(from, life, (p, t) -> PistolasFx.serpent(p, actor.getPosition(p.partial()), Pen.flat(actor.getViewVector(p.partial())), actor.getViewVector(p.partial()),
                    own, CHARGE_AT - RISE_AT, light, t, life, seed));
            case CANNON -> {
                PistolasModel.fired(actor, BOTH, f.start());
                FxStage.play(from.lerp(to, .3), life, (p, t) -> PistolasFx.cannon(p, from, to, own, FLIGHT, light, t, life, seed));
            }
            case JAWS -> FxStage.play(from, life, (p, t) -> PistolasFx.jaws(p, from, to, JAWS_RADIUS, FLIGHT - 3, JAWS_AT - CANNON_AT, light, t, life, seed));
            case EMPTY -> {}
            case MAGS -> {
                for (int hand = 0; hand < 2; hand++) {
                    int h = hand;
                    Vec3[] a = new Vec3[1];
                    FxStage.play(here, life + 8, (p, t) -> {
                        if (t < 4) return;
                        if (a[0] == null) {
                            var g = barrel(actor, h, p);
                            a[0] = g[0].subtract(g[1].scale(.66)).add(0, -.25, 0);
                        }
                        PistolasFx.mag(p, a[0], floor, h, light, t - 4, life + 4, seed + h);
                    });
                }
            }
            case LOADED -> FxStage.play(here, life, (p, t) -> PistolasFx.loaded(p, guns(actor, p), own ? p.eye.add(p.look.scale(4)).add(p.up.scale(1.75)).add(0, -1.35, 0) : actor.getPosition(p.partial()).add(0, 1.2, 0), n > 0, t, life, seed));
            case READY -> FxStage.play(here, life, (p, t) -> PistolasFx.ready(p, guns(actor, p), actor.getPosition(p.partial()), awake, light, t, life, seed));
            case SHED -> FxStage.play(here, life, (p, t) -> PistolasFx.shed(p, actor.getPosition(p.partial()), light, t, life, seed));
            case AWAKEN -> FxStage.play(from, life, (p, t) -> PistolasFx.awaken(p, from, p.look.multiply(1, 0, 1).normalize(), to.x, light, t, life, seed));
        }
    }

    static void paint(Pen p, float partial) {
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.PISTOLAS || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player)) actor(p, player, style, partial);
        }
    }

    private static void actor(Pen p, Player player, StyleState style, float partial) {
        Vec3 feet = player.getPosition(partial);
        boolean inside = player == MC.player && SkillEffects.firstPerson(), awake = style.mode() == StyleMode.AWAKENED;
        boolean rising = style.phase().equals(StyleService.AWAKENING);
        if (rising && (p.now - style.phaseStart()) / 20 < timing("enter_mode_full").impact()) return;
        double light = FxStage.light(feet);
        if (awake && !inside && (rising || style.phase().equals("ACTIVE"))) PistolasFx.aura(p, feet, light, player.getId());
        var s = PistolasClient.state(player);
        if (s == null || !style.phase().equals("ACTIVE")) return;
        double age = p.now - s.start();
        if (s.action() == UZI || s.action() == COOL) {
            double heat = s.action() == UZI ? Math.min(1, age / 40) : 1 - Math.min(1, age / 14);
            for (int hand = 0; hand < (awake ? 2 : 1); hand++) {
                var g = barrel(player, hand, p);
                PistolasFx.heat(p, g[0], g[1], heat, awake, light, player.getId() + hand);
            }
        }
        if (s.action() == RECOIL && age > RECOIL_AT && !inside && !player.onGround()) PistolasFx.trail(p, feet.add(0, 1, 0), player.getDeltaMovement(), awake, light, player.getId());
    }
}
