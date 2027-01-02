package fightingarts.client;

import fightingarts.Boxe;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleState;
import fightingarts.client.fx.BoxeFx;
import fightingarts.client.fx.Pen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Boxe.*;
import static fightingarts.client.fx.Pen.ease;

/** Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint = o que fica ligado o tempo todo. */
final class BoxeVfx {
    private static final Minecraft MC = Minecraft.getInstance();
    /** Bolas de fogo que ja estouraram, pelo numero que o servidor deu. */
    private static final Map<Integer, Double> ENDED = new HashMap<>();
    private static ClientLevel level;

    private BoxeVfx() {}

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        ENDED.clear();
        FISTS.clear();
    }

    static void start(Fx f) {
        world();
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() + f.n();
        boolean own = actor == MC.player && SkillEffects.firstPerson(), awake = f.awake();
        int n = f.n(), key = f.actor() * 16384 + n;
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        double life = f.duration(), light = FxStage.light(from.equals(Vec3.ZERO) ? here : from);
        // p desenha, t = ticks desde o comeco do efeito.
        switch (f.kind()) {
            case SWING -> FxStage.play(here, life, (p, t) -> BoxeFx.swing(p, chest(actor, p, own), actor.getViewVector(p.partial()), n, awake, own, t, life, seed));
            case CONTACT -> FxStage.play(from, life + 6, (p, t) -> BoxeFx.contact(p, from, to, n % 8, n >= 8 || awake, own, light, t, life + 6, seed));
            case RISE -> FxStage.play(from, life, (p, t) -> BoxeFx.rise(p, from, actor.getPosition(p.partial()), to, awake, n > 0, own, light, t, life, seed));
            case LAND -> FxStage.play(from, life, (p, t) -> BoxeFx.land(p, from, n > 0, awake, light, t, life, seed));
            case GATLING -> FxStage.play(here, life, (p, t) -> BoxeFx.jab(p, chest(actor, p, own), actor.getViewVector(p.partial()), n, awake, own, t, life, seed));
            case STRAIGHT, SMASH -> FxStage.play(from, life + 4, (p, t) -> BoxeFx.straight(p, from, to, awake || n > 0, own, light, t, life + 4, seed));
            case BOLT -> FxStage.play(from.lerp(to, .5), life + 8, (p, t) -> BoxeFx.bolt(p, from, to, BOLT_SPEED, n == 9, own, light, t, seed));
            case GRAB -> FxStage.play(from, life, (p, t) -> BoxeFx.grab(p, from, own, t, life, seed));
            case KNEE -> FxStage.play(from, life, (p, t) -> BoxeFx.knee(p, from, to, n, awake, own, light, t, life, seed));
            case PALM -> FxStage.play(from.add(to.scale(PALM_FAR / 2)), life, (p, t) -> BoxeFx.palm(p, from, to, PALM_FAR, own, light, t, life, seed));
            case DASH -> FxStage.play(from, life, (p, t) -> BoxeFx.dash(p, from, actor.getPosition(p.partial()), to, awake, own, light, t, life, seed));
            case TRAIL -> FxStage.play(from, life, (p, t) -> BoxeFx.patch(p, from, 1.0, light, t, life, seed));
            case GAZELLE -> FxStage.play(from, life, (p, t) -> BoxeFx.hook(p, own ? chest(actor, p, true) : from, to, awake, own, light, t, life, seed));
            case CUP -> FxStage.play(here, life, (p, t) -> BoxeFx.cup(p, hands(actor, p.partial(), own), awake, n > 0, own, t, life, seed));
            case WAVE -> {
                ENDED.remove(key);
                FxStage.play(from.add(to.scale(life / 2)), life + 12, (p, t) -> {
                    Double end = ENDED.get(key);
                    double stop = end == null ? life : Math.min(life, end - f.start());
                    BoxeFx.hadouken(p, from, to, stop, own, light, t, seed);
                });
            }
            case BOOM -> {
                end(key);
                FxStage.play(from, life, (p, t) -> BoxeFx.boom(p, from, to.x, to.z > 0, light, t, life, seed));
            }
            case WIND -> FxStage.play(here, life, (p, t) -> BoxeFx.wind(p, actor.getPosition(p.partial()), actor.getEyePosition(p.partial()), actor.getViewVector(p.partial()), n, awake, own, light, t, life, seed));
            case CRACK -> FxStage.play(from, life + 3, (p, t) -> BoxeFx.crack(p, from, to, own, t, life, seed));
            case BREAK -> FxStage.play(from.lerp(to, .5), life, (p, t) -> BoxeFx.shatter(p, from, to, QUAKE_NEAR, own, light, t, life, seed));
            case BALL -> {
                ENDED.remove(key);
                // A mesma conta de quique do servidor, guardada tick a tick para desenhar liso.
                var path = new ArrayList<Vec3>();
                Vec3 at = from, go = to;
                path.add(at);
                for (int i = 0; i < life; i++) {
                    var next = Boxe.bounce(MC.level, actor, at, go);
                    path.add(at = next[0]);
                    go = next[1];
                }
                FxStage.play(from, life, (p, t) -> { if (!ENDED.containsKey(key)) BoxeFx.cinder(p, path, t, seed); });
            }
            case POP -> {
                end(key);
                FxStage.play(from, life, (p, t) -> BoxeFx.pop(p, from, BALL_RADIUS, light, t, life, seed));
            }
            case HEAT -> FxStage.play(from, life, (p, t) -> BoxeFx.heat(p, from, to.x, light, t, life, seed));
            case KNEEL -> FxStage.play(from, life + 6, (p, t) -> BoxeFx.kneel(p, from, to, own, light, t, life, seed));
            case WINGS -> FxStage.play(from, life, (p, t) -> BoxeFx.wings(p, from, to, own, light, t, life, seed));
            case BIRD -> FxStage.play(from.lerp(to, .5), life + 3, (p, t) -> BoxeFx.bird(p, from, to, n, light, t, life, seed));
            case SEIZE -> FxStage.play(from, life, (p, t) -> BoxeFx.contact(p, from, to, 3, true, own, light, t, life, seed));
            case CRASH -> FxStage.play(from, life, (p, t) -> BoxeFx.crash(p, from, to.x, light, t, life, seed));
            case REBIRTH -> FxStage.play(from, life, (p, t) -> BoxeFx.rebirth(p, actor.getPosition(p.partial()), Pen.flat(actor.getViewVector(p.partial())), to.x, own, light, t, life, seed));
            case FULL -> FxStage.play(here, life, (p, t) -> BoxeFx.full(p, fists(actor, p.partial(), own), own, t, life, seed));
            case GLOVES -> FxStage.play(here, life, (p, t) -> BoxeFx.gloves(p, fists(actor, p.partial(), own), own, t, life, seed));
            case GATHER -> FxStage.play(from, life, (p, t) -> BoxeFx.gather(p, actor.getPosition(p.partial()), to.x, light, t, life, seed));
            case KINDLE -> FxStage.play(here, life, (p, t) -> BoxeFx.kindle(p, fists(actor, p.partial(), own), n, t, life, seed));
            case AWAKEN -> FxStage.play(from, life, (p, t) -> BoxeFx.awaken(p, from, Pen.flat(actor.getViewVector(p.partial())), to.x * .5, light, t, life, seed));
        }
    }

    private static void end(int key) {
        if (ENDED.size() > 256) ENDED.clear();
        ENDED.put(key, (double) MC.level.getGameTime());
    }

    private static Vec3 chest(Entity actor, Pen p, boolean own) { return actor.getEyePosition(p.partial()).add(0, own ? -.24 : -.32, 0); }

    /** O meio das duas maos no Hadouken. Em primeira pessoa elas ficam embaixo e a direita da tela. */
    private static Vec3 hands(Entity actor, float partial, boolean own) {
        if (!own) {
            var f = fists(actor, partial, false);
            return f[0].lerp(f[1], .5).add(actor.getViewVector(partial).multiply(1, 0, 1).scale(.10));
        }
        Vec3 look = actor.getViewVector(partial), side = Pen.side(look), up = side.cross(look);
        return actor.getEyePosition(partial).add(look.scale(1.05)).add(side.scale(.52)).add(up.scale(-.40));
    }

    /** Os dois punhos no mundo: o lugar em que BoxeModel os desenhou, ou um palpite. */
    private static Vec3[] fists(Entity actor, float partial, boolean own) {
        double now = MC.level.getGameTime() + (double) partial;
        var list = FISTS.get(actor.getId());
        if (!own && list != null && !list.isEmpty() && Math.abs(now - list.getLast().at) < 2) {
            var spot = list.getLast().spot;
            return new Vec3[]{spot[0][1], spot[1][1]};
        }
        Vec3 look = own ? actor.getViewVector(partial) : Pen.flat(actor.getViewVector(partial)), side = Pen.side(look);
        Vec3 o = actor.getEyePosition(partial).add(look.scale(own ? .85 : .45)).add(0, own ? -.42 : -.45, 0);
        return new Vec3[]{o.add(side.scale(own ? .42 : .25)), o.subtract(side.scale(own ? .42 : .25))};
    }

    // ---------------------------------------------------------------- o que fica ligado
    static void paint(Pen p, float partial) {
        world();
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.BOXE || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player)) actor(p, player, style, partial);
        }
    }

    private static void actor(Pen p, AbstractClientPlayer player, StyleState style, float partial) {
        boolean inside = player == MC.player && SkillEffects.firstPerson();
        var s = BoxeClient.state(player);
        Vec3 feet = player.getPosition(partial);
        double light = FxStage.light(feet);
        if (s != null && s.rebirth() > p.now) BoxeFx.blessing(p, feet, inside, ease((s.rebirth() - p.now) / 20), player.getId());
        if (inside) return;
        double burn = BoxeModel.burn(player, style, p.now);
        var list = FISTS.get(player.getId());
        if (list == null || list.isEmpty() || p.now - list.getLast().at > 1.5) return;
        var last = list.getLast();
        if (burn > .5) {
            for (int i = 0; i < 2; i++) BoxeFx.fist(p, last.spot[i][0], last.spot[i][1], (burn - .5) * 2, light, player.getId() * 13L + i);
            if (style.mode() == StyleMode.AWAKENED && style.phase().equals("ACTIVE")) BoxeFx.aura(p, feet, light, player.getId());
        }
        boolean acting = s != null && s.action() != 0 || !style.phase().equals("ACTIVE");
        if (acting) for (int i = 0; i < 2; i++) trail(p, list, i, burn > .5, player.getId() * 17L + i);
    }

    /** Pulso e punho dos dois bracos no mundo, num quadro. */
    private record Step(double at, Vec3[][] spot) {}

    private static final Map<Integer, ArrayList<Step>> FISTS = new HashMap<>();
    private static final double TRAIL = 2.9;

    /** BoxeModel avisa onde cada punho foi desenhado de verdade. */
    static void step(AbstractClientPlayer p, double now, Vec3[][] spot) {
        if (FISTS.size() > 64) FISTS.clear();
        var list = FISTS.computeIfAbsent(p.getId(), x -> new ArrayList<>());
        if (!list.isEmpty()) {
            var last = list.getLast();
            if (now < last.at || now - last.at > 4 || last.spot[0][0].distanceToSqr(spot[0][0]) > 16) list.clear();
            else if (now - last.at < .02) list.removeLast();
        }
        list.add(new Step(now, spot));
        list.removeIf(s -> now - s.at > TRAIL);
    }

    private static void trail(Pen p, List<Step> list, int side, boolean fire, long seed) {
        int n = list.size();
        if (n < 2) return;
        double far = 0;
        for (int i = 1; i < n; i++) far += list.get(i).spot[side][1].distanceTo(list.get(i - 1).spot[side][1]);
        double span = Math.max(.5, list.getLast().at - list.getFirst().at), power = ease((far / span - .24) / .4);
        if (power <= .02) return;
        int cuts = Math.clamp(24 / n, 1, 8);
        var path = new ArrayList<Vec3>();
        var ages = new ArrayList<Double>();
        for (int i = 1; i < n; i++) for (int c = i == 1 ? 0 : 1; c <= cuts; c++) {
            double u = (double) c / cuts;
            Step a = list.get(i - 1), b = list.get(i), before = list.get(Math.max(0, i - 2)), after = list.get(Math.min(n - 1, i + 1));
            path.add(curve(before.spot[side][1], a.spot[side][1], b.spot[side][1], after.spot[side][1], u));
            ages.add((p.now - a.at - (b.at - a.at) * u) / TRAIL);
        }
        BoxeFx.trail(p, path, ages.stream().mapToDouble(Double::doubleValue).toArray(), fire, power, seed);
    }

    private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        return b.scale(2).add(c.subtract(a).scale(t)).add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(t * t))
                .add(b.scale(3).subtract(a).subtract(c.scale(3)).add(d).scale(t * t * t)).scale(.5);
    }
}
