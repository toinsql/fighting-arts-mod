package fightingarts.client;

import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.DiableFx;
import fightingarts.client.fx.Pen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Diable.*;
import static fightingarts.client.fx.Pen.ease;

/** Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint = o que fica ligado o tempo todo. */
final class DiableVfx {
    private static final Minecraft MC = Minecraft.getInstance();

    /** O ponto da carne de cada alvo que esta no fogo. mine = quem cozinhou fui eu. */
    record Meat(int level, double start, double until, int tone, boolean mine) {}

    private static final Map<Integer, Meat> GRILL = new HashMap<>();
    private static ClientLevel level;

    private DiableVfx() {}

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        GRILL.clear();
        BURNING.clear();
    }

    static void start(Fx f) {
        world();
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() + f.n();
        boolean own = actor == MC.player && SkillEffects.firstPerson();
        int tone = f.tone(), n = f.n();
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        double life = f.duration(), light = FxStage.light(from.equals(Vec3.ZERO) ? here : from);
        // p desenha, t = ticks desde o comeco do efeito.
        switch (f.kind()) {
            case SWING -> FxStage.play(here, life, (p, t) -> DiableFx.swing(p, actor.getPosition(p.partial()).add(0, own ? 1.5 : 1.15, 0), actor.getViewVector(p.partial()), n, tone, own, t, life, seed));
            case DASH -> FxStage.play(from, life, (p, t) -> DiableFx.dash(p, from, actor.getPosition(p.partial()), to, tone, light, t, seed));
            case IMPACT -> FxStage.play(from, life, (p, t) -> DiableFx.impact(p, from, to, n, tone, own, light, t, life, seed));
            case SLASH -> FxStage.play(from.lerp(to, .5), life + 20, (p, t) -> DiableFx.slash(p, from, to, SLASH_WIDE, SLASH_SPEED, tone, light, t, life, seed));
            case FLIPS -> FxStage.play(here, to.x + 7, (p, t) -> { if (!own) DiableFx.flips(p, actor.getPosition(p.partial()).add(0, 1, 0), actor.getViewVector(p.partial()), tone, t, to.x, seed); });
            case STOMP -> FxStage.play(from, life, (p, t) -> DiableFx.stomp(p, from, to.x, tone, light, t, life, seed));
            case HACHIS -> {
                int a = tone == PLAIN ? 0 : 1;
                FxStage.play(here, life + 18, (p, t) -> DiableFx.hachis(p, actor.getPosition(p.partial()).add(0, own ? 1.35 : 1.15, 0), actor.getViewVector(p.partial()), to.x, DiableModel.kicks(a, t), HACHIS_AT, HACHIS_STEP, HACHIS_KICKS[a], tone, own, light, t, seed));
            }
            case LAUNCH -> FxStage.play(from, life, (p, t) -> DiableFx.launch(p, from, tone, light, t, seed));
            case LANDING -> FxStage.play(from, life, (p, t) -> DiableFx.landing(p, from, n > 0, tone, light, t, life, seed));
            case SKY -> FxStage.play(from, life, (p, t) -> DiableFx.sky(p, from, to, n, tone, t, life, seed));
            case PARTY -> FxStage.play(here, life, (p, t) -> DiableFx.party(p, actor.getPosition(p.partial()), to.x, tone, own, light, t, PARTY_END, seed));
            case BOUQUET -> FxStage.play(from, life, (p, t) -> DiableFx.bouquet(p, from, to.x, tone, light, t, life, seed));
            case WHEEL -> FxStage.play(here, life, (p, t) -> DiableFx.wheel(p, actor.getPosition(p.partial()).add(0, .95, 0), to, tone, own, t, life, seed));
            case GRILL -> {
                // A marca fica no corpo de quem levou, onde quer que ele va.
                Vec3 off = from.subtract(here);
                FxStage.play(from, life, (p, t) -> DiableFx.grill(p, actor.getPosition(p.partial()).add(off), to, tone, light, t, life, seed));
            }
            case IGNITE -> FxStage.play(here, life, (p, t) -> DiableFx.ignite(p, actor.getPosition(p.partial()), 13, light, t, life, seed));
            case PASS -> {
                FxStage.play(from.lerp(to, .5), life, (p, t) -> DiableFx.pass(p, from, to, n, light, t, life, seed));
                if (actor instanceof AbstractClientPlayer p) ghosts(p, from, to, n);
            }
            case BURST -> {
                var hit = MC.level.clip(new ClipContext(from, from.add(to.scale(BURST_FAR)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, actor));
                double far = Math.max(2, hit.getType() == HitResult.Type.MISS ? BURST_FAR - 1.5 : hit.getLocation().distanceTo(from));
                FxStage.play(from.add(to.scale(far * .5)), life, (p, t) -> DiableFx.burst(p, from, to, far, BURST_WIDE, light, t, life, seed));
            }
            case COOK -> {
                var old = GRILL.get(f.actor());
                if (n == 0) GRILL.remove(f.actor());
                else GRILL.put(f.actor(), new Meat(n, old == null ? f.start() : old.start, f.start() + life, tone, MC.player != null && (int) to.x == MC.player.getId()));
            }
            case SERVED -> FxStage.play(from, life, (p, t) -> DiableFx.served(p, from, to.x, tone, light, t, life, seed));
            case HELL -> FxStage.play(here, life, (p, t) -> DiableFx.hell(p, actor.getPosition(p.partial()), tone == AZURE ? AZURE : FIRE, own, light, t, life, seed));
            case INFERNO -> {
                // O fogo fica no corpo de quem levou, onde quer que ele va voando.
                double wide = actor.getBbWidth(), high = actor.getBbHeight();
                FxStage.play(from, life, (p, t) -> DiableFx.inferno(p, actor.getPosition(p.partial()).add(0, high / 2, 0), wide, high, to.x, tone, light, t, life, seed));
            }
            case FRICTION -> FxStage.play(from, life, (p, t) -> DiableFx.friction(p, from, light, t, life, seed));
            case READY -> FxStage.play(from, life, (p, t) -> DiableFx.ready(p, from, to, t, life, seed));
            case AWAKEN -> FxStage.play(from, life, (p, t) -> DiableFx.awaken(p, from, to.x, light, t, life, seed));
        }
    }

    /** Silhuetas azuis dele chutando no meio de cada passagem do Ifrit. */
    private static void ghosts(AbstractClientPlayer p, Vec3 from, Vec3 to, int n) {
        Vec3 way = to.subtract(from), d = way.normalize();
        PaperStage.play(13, (b, t) -> {
            for (int i = 0; i < 4; i++) {
                double u = Math.min(1, (t - i * .55) / 5);
                if (u <= 0) continue;
                Vec3 at = from.add(way.scale(Pen.out(u))).add(0, -1, 0);
                if (at.add(0, 1, 0).distanceTo(b.eye()) < 1.5) continue;
                double fade = (i == 0 ? .95 : .55 - .13 * i) * (1 - ease((t - 5) / 7));
                b.at(at, Math.toDegrees(Math.atan2(-d.x, d.z)));
                Flora.shadow(b.pose(), b.buffers().getBuffer(Flora.type()), Flora.thin(p), DiableAnimation.raw(n == 1 ? "skill7_hit" : "dive").sampleOnce(n == 1 ? .2 : .3), DiableAnimation.RIG, .95,
                        Flora.alpha(i == 0 ? 0xffe6f6ff : 0xff4d86ff, fade));
                b.pop();
            }
        });
    }

    static Meat meat(int id) { return GRILL.get(id); }

    /** O alvo mais bem passado que eu estou cozinhando, para a HUD. */
    static Meat mine(double now) {
        Meat best = null;
        for (var m : GRILL.values()) if (m.mine && m.until > now && (best == null || m.level > best.level || m.level == best.level && m.until > best.until)) best = m;
        return best;
    }

    static void paint(Pen p, float partial) {
        world();
        GRILL.entrySet().removeIf(e -> e.getValue().until < p.now || !(MC.level.getEntity(e.getKey()) instanceof LivingEntity l) || !l.isAlive());
        for (var e : GRILL.entrySet()) {
            var who = MC.level.getEntity(e.getKey());
            if (who == null || who.distanceToSqr(p.eye) > 48 * 48 || who == MC.player && SkillEffects.firstPerson()) continue;
            var m = e.getValue();
            DiableFx.cooked(p, who.getPosition(partial), Math.max(.5, who.getBbWidth()), who.getBbHeight(), m.level, ease((m.until - p.now) / 20), m.tone, FxStage.light(who.position()), e.getKey());
        }
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.DIABLE || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player) && !DiableClient.gone(player)) actor(p, player, style, partial);
        }
        BURNING.entrySet().removeIf(e -> Math.abs(p.now - e.getValue()) > 2);
        for (int id : BURNING.keySet()) {
            var who = MC.level.getEntity(id);
            if (who != null) DiableFx.aura(p, who.getPosition(partial), who.getBbWidth(), who.getBbHeight(), 1, FIRE, false, FxStage.light(who.position()), id * 31L);
        }
        if (DiableClient.aiming()) aim(p, partial);
    }

    /** Criaturas em chamas: quem desenha o corpo avisa, e o fogo solto sai aqui. */
    private static final Map<Integer, Double> BURNING = new HashMap<>();

    static void burning(Entity e, double now) { BURNING.put(e.getId(), now); }

    private static void actor(Pen p, AbstractClientPlayer player, StyleState style, float partial) {
        boolean inside = player == MC.player && SkillEffects.firstPerson();
        double hell = DiableClient.hell(player, p.now);
        if (hell > 0) DiableFx.aura(p, player.getPosition(partial), player.getBbWidth(), player.getBbHeight(), hell, DiableClient.tone(player, style, p.now) == AZURE ? AZURE : FIRE, inside, FxStage.light(player.position()), player.getId() * 31L);
        var s = DiableClient.state(player);
        int tone = DiableClient.tone(player, style, p.now);
        if (s != null && s.action() == DIVE || s != null && s.action() == CONCASSE && p.now - s.start() > CONCASSE_DOWN[tone == PLAIN ? 0 : 1]) {
            Vec3 fall = player.getDeltaMovement();
            if (fall.y > -.4) fall = Vec3.directionFromRotation(0, player.getYRot()).scale(.4).add(0, -1, 0);
            DiableFx.dive(p, player.getPosition(partial).add(0, inside ? -1.2 : .1, 0).add(fall.normalize().scale(.3)), fall, tone, inside, player.getId());
        }
        if (inside) return;
        var legs = LEGS.get(player.getId());
        if (legs == null || legs.isEmpty()) return;
        var last = legs.getLast();
        if (p.now - last.at > 1.5) return;
        double light = FxStage.light(player.position());
        for (int side = 0; side < 2; side++) {
            double burn = DiableModel.burn(player, style, s, side == 0, p.now);
            if (burn > 0) DiableFx.leg(p, last.spot[side][0], last.spot[side][2], burn, tone == PLAIN ? FIRE : tone, light, player.getId() * 13L + side);
            if (s == null || s.action() == 0 && !style.phase().equals(StyleService.AWAKENING)) continue;
            trail(p, legs, side, tone, player.getId() * 17L + side);
        }
    }

    // ---------------------------------------------------------------- por onde o pe passou
    /** Quadril, joelho e pe das duas pernas no mundo, num quadro. */
    private record Step(double at, Vec3[][] spot) {}

    private static final Map<Integer, ArrayList<Step>> LEGS = new HashMap<>();
    private static final double TRAIL = 3.2;

    /** DiableModel avisa onde cada perna foi desenhada de verdade. */
    static void step(AbstractClientPlayer p, double now, Vec3[][] spot) {
        if (LEGS.size() > 64) LEGS.clear();
        var list = LEGS.computeIfAbsent(p.getId(), x -> new ArrayList<>());
        if (!list.isEmpty()) {
            var last = list.getLast();
            if (now < last.at || now - last.at > 4 || last.spot[0][0].distanceToSqr(spot[0][0]) > 16) list.clear();
            else if (now - last.at < .02) list.removeLast();
        }
        list.add(new Step(now, spot));
        list.removeIf(s -> now - s.at > TRAIL);
    }

    private static void trail(Pen p, List<Step> legs, int side, int tone, long seed) {
        int n = legs.size();
        if (n < 2) return;
        double far = 0;
        for (int i = 1; i < n; i++) far += legs.get(i).spot[side][2].distanceTo(legs.get(i - 1).spot[side][2]);
        double span = Math.max(.5, legs.getLast().at - legs.getFirst().at), power = ease((far / span - .22) / .5);
        if (power <= .02) return;
        var path = new ArrayList<Vec3[]>();
        // Entre dois quadros o pe andou num arco, nao numa reta.
        int cuts = Math.clamp(24 / n, 1, 8);
        var ages = new ArrayList<Double>();
        for (int i = 1; i < n; i++) for (int c = i == 1 ? 0 : 1; c <= cuts; c++) {
            double u = (double) c / cuts;
            Step a = legs.get(i - 1), b = legs.get(i), before = legs.get(Math.max(0, i - 2)), after = legs.get(Math.min(n - 1, i + 1));
            path.add(new Vec3[]{curve(before.spot[side][1], a.spot[side][1], b.spot[side][1], after.spot[side][1], u), curve(before.spot[side][2], a.spot[side][2], b.spot[side][2], after.spot[side][2], u)});
            ages.add(p.now - a.at - (b.at - a.at) * u);
        }
        DiableFx.trail(p, path, ages.stream().mapToDouble(Double::doubleValue).toArray(), TRAIL, tone, power, seed);
    }

    private static Vec3 curve(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        return b.scale(2).add(c.subtract(a).scale(t)).add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(t * t))
                .add(b.scale(3).subtract(a).subtract(c.scale(3)).add(d).scale(t * t * t)).scale(.5);
    }

    /** Arco do salto enquanto a tecla 4 esta apertada. */
    private static void aim(Pen p, float partial) {
        Vec3 start = MC.player.getPosition(partial);
        var mode = StyleClient.local().mode();
        var plan = fightingarts.LeapTrajectory.aim(MC.player, start, start.add(0, MC.player.getEyeHeight(), 0), MC.player.getViewVector(partial), mode);
        if (plan != null) DiableFx.aim(p, plan.path(), plan.landing(), mode == StyleMode.AWAKENED ? FIRE : PLAIN);
    }
}
