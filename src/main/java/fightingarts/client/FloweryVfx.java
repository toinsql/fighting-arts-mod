package fightingarts.client;

import fightingarts.PaperEntity;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.PaperStage.Board;
import fightingarts.client.fx.FloweryFx;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Flowery.*;
import static fightingarts.client.PaperStage.pop;
import static fightingarts.client.fx.Pen.chance;
import static fightingarts.client.fx.Pen.ease;
import static fightingarts.client.fx.Pen.out;
import static fightingarts.client.fx.Pen.polar;

/** Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint e props = o que fica ligado o tempo todo. */
final class FloweryVfx {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int BRIGHT = LightTexture.FULL_BRIGHT;

    /** As petalas de um alvo, com o instante da ultima mudanca para a flor pular. */
    record Flower(Petals petals, double changed, int before) {}

    private static final Map<Integer, Flower> FLOWERS = new HashMap<>();
    /** Palcos que cairam antes da hora: quem e quando. */
    private static final Map<Integer, Double> FALLEN = new HashMap<>();
    /** A etiqueta mais nova de cada alvo. So ela aparece. */
    private static final Map<Integer, Long> TAGS = new HashMap<>();
    /** Ate quando as figuras do Elenco estao falando o nome delas: nessa hora os numeros calam. */
    private static double naming;
    private static ClientLevel level;

    private FloweryVfx() {}

    static void petals(Petals v) {
        world();
        if (MC.level == null) return;
        var old = FLOWERS.get(v.target());
        FLOWERS.put(v.target(), new Flower(v, MC.level.getGameTime(), old == null ? 0 : old.petals.count()));
    }

    static Flower flower(Entity e) { return e == null ? null : FLOWERS.get(e.getId()); }

    /** A flor mais cheia que o jogador plantou em alguem. */
    static Flower best(Player owner, double now) {
        Flower best = null;
        for (var f : FLOWERS.values()) if (f.petals.owner() == owner.getId() && f.petals.until() > now && f.petals.count() > (best == null ? 0 : best.petals.count())) best = f;
        return best;
    }

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        FLOWERS.clear();
        FALLEN.clear();
        TAGS.clear();
    }

    private static Vec3 flat(double yaw) { return Vec3.directionFromRotation(0, (float) yaw); }

    private static double yaw(Vec3 way) { return Math.toDegrees(Math.atan2(-way.x, way.z)); }

    // ---------------------------------------------------------------- pecas que voam
    /** Pedacos de papelao que saem de uma area, giram e caem. */
    private static void scraps(Board b, Vec3 o, Vec3 wide, Vec3 way, int count, double size, double t, double life, int light, long seed) {
        for (int i = 0; i < count; i++) {
            double own = life * (.65 + .35 * chance(seed, i)), age = t / own;
            if (age >= 1) continue;
            Vec3 at = o.add(wide.scale(chance(seed, i + 20) * 2 - 1)).add(0, 2.2 * (chance(seed, i + 40) - .3), 0)
                    .add(way.scale(1.8 * out(age) * (.4 + .8 * chance(seed, i + 60)))).add(polar(i * 2.4, .9 * out(age), 1.3 * age - 3.2 * age * age));
            double s = size * (.6 + .8 * chance(seed, i + 80)) * (1 - ease((age - .75) * 4));
            b.loose(Paper.scrap(i), at, i * 57 + t * 11, t * (9 + i % 5 * 4), i * 40 + t * 7, s, s, light, -1);
        }
    }

    /** Pessoa de papelao que voa com o pe na frente. */
    private static void flier(Board b, AbstractClientPlayer p, Vec3 at, Vec3 way, double scale, int tint, double tip) {
        b.at(at, yaw(way));
        b.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees((float) (Math.toDegrees(Math.asin(Math.clamp(way.normalize().y, -1, 1))) + tip)));
        PaperFigure.draw(b.pose(), b.buffers(), PaperFigure.Look.of(p, FloweryAnimation.raw("skill1").sampleOnce(.5), FloweryAnimation.RIG).flat(PaperFigure.Flat.SIDE).tint(tint).scale(scale), BRIGHT);
        b.pop();
    }

    static void start(Fx f) {
        world();
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() + f.n();
        boolean own = actor == MC.player && SkillEffects.firstPerson(), awake = f.awake();
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        Vec3 base = from.equals(Vec3.ZERO) ? here : from;
        double life = f.duration(), light = FxStage.light(base);
        int lit = PaperStage.light(base);
        var skin = actor instanceof AbstractClientPlayer p ? p : null;
        switch (f.kind()) {
            case SWING -> FxStage.play(here, life, (p, t) -> FloweryFx.swing(p, actor.getPosition(p.partial()).add(0, own ? 1.0 : 1.15, 0), actor.getViewVector(p.partial()), f.n(), awake, own, light, t, life, seed));
            case LIE -> {
                FxStage.play(from, life, (p, t) -> FloweryFx.lie(p, from, f.n(), light, t, life, seed));
                // O numero que ele grita e mentira. O de verdade e o pequeno que o jogo mostra.
                int target = (int) to.x;
                long turn = TAGS.merge(target, 1L, Long::sum);
                if (actor == MC.player && MC.level.getGameTime() > naming) PaperStage.play(20, (b, t) -> {
                    if (TAGS.getOrDefault(target, 0L) != turn) return;
                    double k = pop(t / 5) * (1 - ease((t - 14) / 6));
                    Vec3 at = from.add(b.eye().subtract(from).cross(Pen.UP).normalize().scale((f.n() % 2 == 0 ? -1 : 1) * .75)).add(0, .15 + .35 * out(t / 12), 0);
                    b.tag(Component.translatable("fightingarts.flowery.lie." + Math.clamp(f.n(), 1, PETALS)), at, (f.n() % 2 == 0 ? -8 : 8) + 3 * Math.sin(t * .9) * (1 - t / 20), .26 * k, 0xffffe9a8);
                });
            }
            case CASH -> {
                FxStage.play(from, life, (p, t) -> FloweryFx.cash(p, from, to, f.n(), light, t, life, seed));
                TAGS.replaceAll((k, v) -> v + 1);
                if (actor == MC.player) PaperStage.play(24, (b, t) -> b.tag(Component.translatable("fightingarts.flowery.truth"), from.add(0, 1.1 + .5 * out(t / 14), 0), -5 + 2 * Math.sin(t), (.30 + .03 * f.n()) * pop(t / 5) * (1 - ease((t - 17) / 6)), 0xffffffff));
            }
            case DROP -> {
                FxStage.play(from, life, (p, t) -> FloweryFx.drop(p, from, light, t, life, seed));
                // O duble que ninguem tocou cansa e cai de costas.
                if (f.n() == 1 && skin != null) PaperStage.play(16, (b, t) -> {
                    b.at(from.add(0, -1, 0), to.x);
                    b.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees((float) (88 * Pen.in(t / 9))));
                    PaperFigure.draw(b.pose(), b.buffers(), PaperFigure.Look.of(skin, FloweryAnimation.raw("idle").sample(0), FloweryAnimation.RIG).scale(1 - ease((t - 11) / 5)), lit);
                    b.pop();
                });
            }
            case KICK -> {
                switch (f.n()) {
                    case 0 -> FxStage.play(from, 16, (p, t) -> FloweryFx.launchKick(p, from, to, awake, light, t, seed));
                    case 1 -> FxStage.play(from, life, (p, t) -> FloweryFx.kickHit(p, from, to, awake, light, t, life, seed));
                    default -> {
                        Vec3 way = flat(to.x);
                        FxStage.play(from, life, (p, t) -> FloweryFx.tear(p, from.add(0, 1.3, 0), 1.3, light, t, life, seed));
                        PaperStage.play(24, (b, t) -> scraps(b, from.add(0, 1.3, 0), new Vec3(way.z, 0, -way.x).scale(.5), way, 16, .34, t, 24, lit, seed));
                    }
                }
            }
            case CLONE -> {
                Vec3 way = to.subtract(from).normalize();
                double far = from.distanceTo(to);
                if (skin != null) PaperStage.play(life, (b, t) -> {
                    double go = t < CLONE_RUN ? t / CLONE_RUN : 1 + .35 * out((t - CLONE_RUN) / 7), k = pop(t / 3) * (1 - ease((t - CLONE_RUN - 4) / 5));
                    Vec3 at = from.add(way.scale(far * go - .8)).add(0, -1.1 + (t > CLONE_RUN ? .5 * (t - CLONE_RUN) / 7 : 0), 0);
                    flier(b, skin, at, way, k, -1, t > CLONE_RUN ? -(t - CLONE_RUN) * 16 : 0);
                });
                FxStage.play(to, life, (p, t) -> FloweryFx.cameo(p, from, to, to.add(way.scale(2)), Ramp.GOLD, CLONE_RUN, light, t, life, seed));
            }
            case VANISH -> {
                FxStage.play(from, life, (p, t) -> FloweryFx.vanish(p, from, awake, t, life, seed));
                if (skin != null && !own) PaperStage.play(7, (b, t) -> {
                    // O corpo vira papel e se dobra no meio.
                    b.at(from, to.x);
                    b.pose().scale((float) Math.max(.02, 1 - ease(t / 6)), 1 + .12f * (float) Math.sin(Math.PI * t / 7), 1);
                    PaperFigure.draw(b.pose(), b.buffers(), PaperFigure.Look.of(skin, FloweryAnimation.raw("idle").sample(0), FloweryAnimation.RIG), lit);
                    b.pop();
                });
            }
            case BURST -> {
                FxStage.play(from, life, (p, t) -> FloweryFx.burst(p, from, 2.4, awake, light, t, life, seed));
                PaperStage.play(26, (b, t) -> scraps(b, from.add(0, 1, 0), new Vec3(.4, 0, .4), Vec3.ZERO, 18, .30, t, 26, lit, seed));
                if (skin != null) PaperStage.play(12, (b, t) -> {
                    // Metade para cada lado.
                    for (int s = -1; s <= 1; s += 2) {
                        b.at(from.add(flat(to.x + 90).scale(s * .9 * out(t / 9))).add(0, .5 * t / 9 - .02 * t * t, 0), to.x);
                        b.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) (s * -9 * t)));
                        float k = (float) (1 - ease((t - 5) / 7));
                        b.pose().scale(.5f * k, k, k);
                        PaperFigure.draw(b.pose(), b.buffers(), PaperFigure.Look.of(skin, FloweryAnimation.raw("idle").sample(0), FloweryAnimation.RIG), lit);
                        b.pop();
                    }
                });
            }
            case SWAP -> FxStage.play(from, life, (p, t) -> FloweryFx.swap(p, from, to, t, life, seed));
            case WALL_UP -> FxStage.play(from, life, (p, t) -> {
                p.ink(Ramp.DUSTY).place(light);
                p.dust(from, 2.4, 16, .5, t / 18, seed);
                FloweryFx.petals(p, from.add(0, 2.4, 0), Pen.UP, 10, 1.6, .09, awake, t - 2, 16, seed);
            });
            case WALL_FALL -> {
                Vec3 way = flat(to.x);
                PaperStage.play(life, (b, t) -> {
                    double lean = t < 3 ? -9 * Math.sin(t / 3 * Math.PI / 2) : t < FALL ? -9 + 98 * Math.pow((t - 3) / (FALL - 3), 2) : 89 - 11 * Math.abs(Math.sin((t - FALL) * .55)) * Math.max(0, 1 - (t - FALL) / 9);
                    double k = 1 - ease((t - life + 6) / 6);
                    b.stand(f.n() == 1 ? Paper.HOLED : Paper.WALL, from.add(0, .04, 0), to.x, lean, WALL_WIDE * k, WALL_HIGH, lit, -1);
                });
                Vec3 middle = from.add(way.scale(WALL_HIGH * .55));
                FxStage.play(middle, life, (p, t) -> FloweryFx.slam(p, middle, WALL_WIDE, light, t - FALL, life - FALL, seed));
                PaperStage.play(life, (b, t) -> { if (t > FALL) scraps(b, middle, new Vec3(1.6, 0, 1.6), Vec3.ZERO, 10, .26, t - FALL, life - FALL, lit, seed); });
            }
            case WALL_BREAK -> {
                Vec3 way = flat(to.x), side = new Vec3(-way.z, 0, way.x);
                FxStage.play(from, life, (p, t) -> FloweryFx.tear(p, from.add(0, 1.4, 0), 2.6, light, t, life, seed));
                PaperStage.play(28, (b, t) -> scraps(b, from.add(0, 1.4, 0), side.scale(2), way.scale(-.5), 34, .42, t, 28, lit, seed));
            }
            case LAUNCH -> FxStage.play(from, life, (p, t) -> FloweryFx.launch(p, from, awake, light, t, seed));
            case LANDING -> FxStage.play(from, life, (p, t) -> FloweryFx.landing(p, from, f.n() > 0, awake, light, t, life, seed));
            case CLOUD -> {
                FxStage.play(from, 18, (p, t) -> FloweryFx.launch(p, from.add(0, -.4, 0), awake, light, t, seed));
                PaperStage.play(life, (b, t) -> {
                    // Desce no barbante, afunda com o peso, a corda arrebenta e ela cai balancando.
                    double sink = .35 * Math.sin(Math.min(1, t / 7) * Math.PI), fall = Math.max(0, t - 9), y = -.55 - sink - .030 * fall * fall * .5;
                    double k = pop(t / 3) * (1 - ease((t - life + 7) / 7));
                    Vec3 at = from.add(.3 * Math.sin(fall * .3), y, 0);
                    b.stand(Paper.CLOUD, at.add(0, -.3, 0), yaw(to) + 180, 0, 2.3 * k, 1.25 * k * (1 - .25 * sink / .35), lit, -1);
                    if (t < 9) for (int s = -1; s <= 1; s += 2) b.string(at.add(new Vec3(-to.z, 0, to.x).scale(.6 * s)).add(0, .6, 0), at.add(new Vec3(-to.z, 0, to.x).scale(.6 * s)).add(0, 9, 0), lit);
                });
            }
            case CAMEO -> cameo(f, figure(actor), seed, light);
            case SIGN -> {
                FxStage.play(here, life, (p, t) -> FloweryFx.plate(p, actor.getPosition(p.partial()).add(0, 2.75, 0), f.n(), own, light, t, life, seed));
                if (f.n() >= 6) {
                    Vec3 o = here.add(0, 2.75, 0);
                    PaperStage.play(26, (b, t) -> scraps(b, o, new Vec3(.6, 0, .6), Vec3.ZERO, 14, .28, t, 26, lit, seed));
                    if (actor == MC.player && to.x > .05) PaperStage.play(26, (b, t) -> b.tag(Component.translatable("fightingarts.flowery.bill", String.format(java.util.Locale.ROOT, "%.0f", Math.ceil(to.x))),
                            MC.player.getEyePosition(b.partial()).add(MC.player.getViewVector(b.partial()).scale(2.4)).add(0, .1 + .2 * t / 26, 0), 4 * Math.sin(t * .8), .16 * pop(t / 5) * (1 - ease((t - 19) / 6)), 0xffff9a8a));
                }
            }
            case STAGE -> stage(f, actor, skin, seed);
            case PASS -> pass(f, skin, seed, light);
            case CURTAIN -> FALLEN.put(f.actor(), (double) f.start());
            case TROUPE -> troupe(f, actor, seed);
            case READY -> {
                FxStage.play(here, life, (p, t) -> FloweryFx.ready(p, actor.getPosition(p.partial()), f.n() > 0, t, life, seed));
                // Um cenario de bolso sobe atras dele, balanca e cai.
                if (f.n() > 0) PaperStage.play(44, (b, t) -> {
                    for (int i = -1; i <= 1; i++) {
                        scenery(b, Paper.FAR, here, to.x + 180 + i * 33, 5.4, 4.4, 3.5, t - Math.abs(i) * 1.5, t - 25 - Math.abs(i));
                        scenery(b, Paper.NEAR, here, to.x + 180 + 16 + i * 33, 4.7, 3.9, 1.9, t - 2 - Math.abs(i) * 1.5, t - 23 - Math.abs(i));
                    }
                    for (int s = -1; s <= 1; s += 2) scenery(b, Paper.CURTAIN, here, to.x + 180 + s * 50, 4.4, 1.9, 4.1, t, t - 27);
                });
            }
            case AWAKEN -> {
                var tones = PaperCast.troupe(f.n()).stream().map(PaperCast.Role::ramp).toArray(Ramp[]::new);
                FxStage.play(from, life, (p, t) -> FloweryFx.awaken(p, from, to.x, tones, light, t, life, seed));
            }
        }
    }

    // ---------------------------------------------------------------- elenco
    /** Uma figura corre para o alvo, bate nele com o golpe do estilo dela e sai do outro lado. */
    /** As figuras usam a cara do dono. As de uma criatura usam um rosto do proprio jogo. */
    private static net.minecraft.client.resources.PlayerSkin figure(Entity actor) {
        return actor instanceof AbstractClientPlayer p ? p.getSkin() : net.minecraft.client.resources.DefaultPlayerSkin.get(actor.getUUID());
    }

    private static void cameo(Fx f, net.minecraft.client.resources.PlayerSkin skin, long seed, double light) {
        int n = f.n() & 7;
        var role = PaperCast.troupe(f.n() >> 3).get(n);
        // Cada uma vem de um lado diferente, alternando esquerda e direita.
        double way = f.to().x + (n % 2 == 0 ? 90 : -90) + (chance(seed, 1) - .5) * 70;
        Vec3 go = flat(way), o = f.from(), from = o.subtract(go.scale(4.6)), to = o.add(go.scale(4.2)), off = flat(f.to().x).scale(-.55);
        double life = f.duration();
        naming = Math.max(naming, MC.level.getGameTime() + 7.0);
        FxStage.play(o, life, (p, t) -> FloweryFx.cameo(p, from, o, to, role.ramp(), CAST_RUN, light, t, life, seed));
        PaperStage.play(life, (b, t) -> {
            double x = t < CAST_RUN ? -4.6 + 3.6 * out(t / CAST_RUN) : -1 + 4.6 * ease((t - CAST_RUN) / (life - CAST_RUN));
            double hop = .35 * Math.sin(Math.PI * Math.clamp(t / CAST_RUN, 0, 1)), k = pop(t / 3) * (1 - ease((t - life + 5) / 5));
            Vec3 at = o.add(go.scale(x)).add(off).add(0, -1.05 + hop, 0);
            b.at(at, way);
            // Estica na corrida, espreme na batida.
            double push = t < CAST_RUN ? 1.16 : 1 - .18 * Math.max(0, 1 - Math.abs(t - CAST_RUN - 1) / 2);
            b.pose().scale(1, (float) (2 - push), (float) push);
            PaperFigure.draw(b.pose(), b.buffers(), PaperFigure.Look.of(skin, role.pose((t - CAST_RUN) * 1.1), role.rig()).tint(PaperStage.mix(role.color(), 0xffffffff, .25)).item(role.prop()).flat(PaperFigure.Flat.NONE).scale(1.08 * k), BRIGHT);
            b.pop();
            // Um nome por vez: ele some quando a proxima figura entra.
            b.tag(role.name(), at.add(0, 2.5, 0), n % 2 == 0 ? 6 : -6, .27 * pop(t / 3) * (1 - ease((t - CAST_STEP - 1) / 2)), 0xff000000 | role.color());
        });
    }

    /** Despertar: o elenco pendurado em barbantes gira em volta dele e entra, um de cada vez. */
    private static void troupe(Fx f, Entity actor, long seed) {
        var cast = PaperCast.troupe(f.n());
        double life = f.duration();
        Vec3 feet = f.from();
        var skin = figure(actor);
        FxStage.play(feet, life, (p, t) -> {
            for (int i = 0; i < cast.size(); i++) {
                var at = orbit(feet, i, cast.size(), t, life);
                FloweryFx.thread(p, at.add(0, .8, 0), feet.add(0, 1.15, 0), cast.get(i).ramp(), ease((t - 10 - i * 2) / 8) * (1 - ease((t - life + 3) / 3)), i);
            }
            FloweryFx.petals(p, feet.add(0, 1, 0), Pen.UP, 20, 1.6, .10, true, t % 20, 20, seed + (long) (t / 20));
        });
        PaperStage.play(life, (b, t) -> {
            int light = PaperStage.light(feet);
            for (int i = 0; i < cast.size(); i++) {
                var role = cast.get(i);
                double in = (t - 3 - i * 2.2) / 7, leave = ease((t - life + 1.5) / 1.5), k = .78 * (1 - .4 * ease((t - life + 11) / 9)) * (1 - leave);
                if (in <= 0 || k <= .02) continue;
                Vec3 at = orbit(feet, i, cast.size(), t, life).add(0, 5 * (1 - pop(in)), 0);
                double face = yaw(at.subtract(feet).multiply(1, 0, 1)) + 14 * Math.sin(t * .16 + i);
                b.at(at, face);
                PaperFigure.draw(b.pose(), b.buffers(), PaperFigure.Look.of(skin, role.pose(-3 + 1.5 * Math.sin(t * .2 + i)), role.rig()).tint(PaperStage.mix(role.color(), 0xffffffff, .25)).item(role.prop()).scale(k), BRIGHT);
                b.pop();
                if (leave < .5) b.string(at.add(0, 1.5, 0), at.add(0, 12, 0), light);
            }
        });
    }

    private static Vec3 orbit(Vec3 feet, int i, int count, double t, double life) {
        double near = .86 * ease((t - life + 13 - i * .4) / 10.5), turn = i * Math.TAU / count + .055 * t + .0014 * t * t;
        return feet.add(polar(turn, 2.7 * (1 - near) + .1, .45 + .22 * Math.sin(t * .17 + i * 1.7) + .5 * near));
    }

    // ---------------------------------------------------------------- palco
    private static void stage(Fx f, Entity actor, AbstractClientPlayer skin, long seed) {
        Vec3 feet = f.from();
        double yaw = f.to().x, life = f.duration(), light = FxStage.light(feet);
        int id = f.actor();
        FALLEN.remove(id);
        // Quando o cenario cai, sozinho ou porque quebraram o sol.
        java.util.function.DoubleUnaryOperator down = t -> FALLEN.containsKey(id) ? f.start() + t - FALLEN.get(id) : t - STAGE_DOWN;
        FxStage.play(feet, life, (p, t) -> FloweryFx.stage(p, feet, STAGE_RADIUS, out(t / 12), ease((down.applyAsDouble(t) - 2) / 12), light, t, seed));
        PaperStage.play(life, (b, t) -> {
            double d = down.applyAsDouble(t);
            if (d > 24) return;
            // Serras em meia lua atras, casas mais perto e mais baixas, e uma cortina de cada lado.
            for (int i = -2; i <= 2; i++) {
                scenery(b, Paper.FAR, feet, yaw + i * 34, STAGE_RADIUS + 1.6, 9.4, 4.6, t - 2 - Math.abs(i) * 1.6, d - Math.abs(i));
                scenery(b, Paper.NEAR, feet, yaw + 17 + i * 34, STAGE_RADIUS + .2, 8.6, 2.5, t - 5 - Math.abs(i) * 1.6, d - 2 - Math.abs(i));
            }
            for (int s = -1; s <= 1; s += 2) scenery(b, Paper.CURTAIN, feet, yaw + s * 50, STAGE_RADIUS - 1.2, 4.6, 8.8, t - 1, d - 3);
            sun(b, actor, feet, yaw, t, d);
        });
    }

    /** Uma peca grande do fundo: sobe do chao com um pulo e cai para dentro do palco. */
    private static void scenery(Board b, Paper p, Vec3 feet, double way, double far, double w, double h, double t, double down) {
        if (t <= 0) return;
        Vec3 at = feet.add(flat(way).scale(far));
        double up = pop(t / 8), sway = 1.4 * Math.sin(t * .11 + way), lean = down <= 0 ? sway : down < 3 ? -7 * down / 3 : down < 10 ? -7 + 95 * Math.pow((down - 3) / 7, 2) : 88;
        double k = 1 - ease((down - 15) / 8);
        b.stand(p, at, way + 180, lean, w * k, h * up, BRIGHT, -1);
    }

    /** O sol pendurado por duas cordas. Ele treme quando apanha. Tres golpes e a corda arrebenta. */
    private static void sun(Board b, Entity actor, Vec3 feet, double yaw, double t, double down) {
        double in = (t - 9) / 8;
        if (in <= 0) return;
        int hits = 0;
        for (var e : MC.level.getEntitiesOfClass(PaperEntity.class, new net.minecraft.world.phys.AABB(feet, feet).inflate(9))) if (e.kind() == PaperEntity.SUN && e.owner() == actor) hits = e.hits();
        boolean cut = FALLEN.containsKey(actor.getId()) || down > 0;
        double drop = cut ? Math.max(0, down) : 0, leave = t > OFF_AT && !cut ? 2.4 * ease((t - OFF_AT) / 6) : 0;
        Vec3 at = feet.add(flat(yaw).scale(5.5 + leave * 2.4)).add(0, 2.9 + 7 * (1 - pop(in)) + leave - .09 * drop * drop, 0);
        if (at.y < feet.y - 1) return;
        double roll = 5 * Math.sin(t * .2) + hits * 7 * Math.sin(t * .9) + drop * 9;
        b.loose(Paper.SUN, at, yaw + 180, 0, roll, 2.7, 2.7, BRIGHT, hits == 0 ? -1 : hits == 1 ? 0xffffe0d0 : 0xffffc0a8);
        Vec3 side = flat(yaw + 90);
        if (!cut) for (int s = -1; s <= 1; s += 2) b.string(at.add(side.scale(s * .8)).add(0, 1, 0), at.add(side.scale(s * .8)).add(0, 14, 0), BRIGHT);
    }

    /** O lutador, gigante, cruza o palco com o pe na frente. */
    private static void pass(Fx f, AbstractClientPlayer skin, long seed, double light) {
        int n = f.n();
        Vec3 way = flat(f.to().x + 90 + 45 * n), feet = f.from();
        double hitAt = 5, life = f.duration(), far = STAGE_RADIUS - 1;
        boolean last = n == STAGE_AT.length - 1;
        Vec3 from = feet.add(way.scale(-far)).add(0, last ? 5.5 : 3.4, 0), to = feet.add(way.scale(far)).add(0, last ? .8 : 3.4, 0), middle = feet.add(0, last ? 1.6 : -.2, 0);
        FxStage.play(feet, life, (p, t) -> FloweryFx.pass(p, from.add(0, 1, 0), middle.add(0, 1, 0), to.add(0, 1, 0), last, hitAt, light, t, life, seed));
        if (skin == null) return;
        var cast = PaperCast.troupe((int) (f.start() / 200));
        PaperStage.play(life, (b, t) -> {
            for (int g = 0; g < 4; g++) {
                double u = Math.clamp((t - g * .45) / (hitAt * 2), 0, 1.15);
                if (u <= 0 || u >= 1.14) continue;
                Vec3 at = from.lerp(middle, u).lerp(middle.lerp(to, u), u), ahead = from.lerp(middle, u + .03).lerp(middle.lerp(to, u + .03), u + .03).subtract(at);
                double k = (last ? 2.6 : 1.9) * (1 - .12 * g) * (1 - ease((u - .9) / .2));
                flier(b, skin, at, ahead, k, g == 0 ? PaperStage.mix(cast.get(n % 7).color(), 0xffffffff, .45) : cast.get((n + g) % 7).color(), 0);
            }
        });
    }

    // ---------------------------------------------------------------- o que fica ligado
    static void paint(Pen p, float partial) {
        world();
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.FLOWERY || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player)) actor(p, player, style, partial);
        }
        MobPresentation.awakened(StyleId.FLOWERY, (mob, style) -> {
            if (style.phase().equals("ACTIVE")) FloweryFx.aura(p, mob.getPosition(partial), FxStage.light(mob.position()), mob.getId());
        });
        if (FloweryClient.aiming()) aim(p, partial);
    }

    private static void actor(Pen p, Player player, StyleState style, float partial) {
        Vec3 feet = player.getPosition(partial);
        boolean inside = player == MC.player && SkillEffects.firstPerson(), awake = style.mode() == StyleMode.AWAKENED;
        boolean rising = style.phase().equals(StyleService.AWAKENING);
        if (rising && (p.now - style.phaseStart()) / 20 < timing("enter_mode_full").impact()) return;
        if (FloweryClient.gone(player)) return;
        if (awake && !inside && (rising || style.phase().equals("ACTIVE"))) FloweryFx.aura(p, feet, FxStage.light(feet), player.getId());
        var s = FloweryClient.state(player);
        if (s == null) return;
        if (s.action() == DIVE && !inside) FloweryFx.dive(p, feet.add(0, -.2, 0), player.getDeltaMovement().add(0, -1, 0), awake, player.getId());
        int from = s.action() == KICK ? KICK_FROM[awake ? 1 : 0] : s.action() == CAST_KICK ? KICK_FROM[2] : -1;
        if (from >= 0 && p.now - s.start() >= from) FloweryFx.flight(p, feet.add(0, 1, 0), new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo).lengthSqr() < .02 ? player.getViewVector(partial)
                : new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo), awake, inside, player.getId());
    }

    /** Arco do salto enquanto a tecla 4 esta apertada. */
    private static void aim(Pen p, float partial) {
        Vec3 start = MC.player.getPosition(partial);
        var plan = fightingarts.LeapTrajectory.aim(MC.player, start, start.add(0, MC.player.getEyeHeight(), 0), MC.player.getViewVector(partial), StyleClient.local().mode());
        if (plan != null) FloweryFx.aim(p, plan.path(), plan.landing());
    }

    /** Flor e vida de mentira em cima de quem tem petalas, e a placa em cima de quem a segura. */
    static void props(Board b) {
        world();
        FLOWERS.entrySet().removeIf(e -> e.getValue().petals.count() == 0 && b.now() - e.getValue().changed > 8 || b.now() > e.getValue().petals.until() + 20);
        for (var flower : FLOWERS.values()) {
            if (!(MC.level.getEntity(flower.petals.target()) instanceof LivingEntity e) || e == MC.player && SkillEffects.firstPerson() || b.far(e.position(), 40)) continue;
            int count = flower.petals.count() == 0 ? flower.before : flower.petals.count();
            double t = b.now() - flower.changed, hit = Math.max(0, 1 - t / 6), leave = flower.petals.count() == 0 ? ease(t / 6) : 0;
            double soon = flower.petals.until() - b.now() < 30 ? .5 + .5 * Math.abs(Math.sin(b.now() * .5)) : 1;
            Vec3 at = e.getPosition(b.partial()).add(0, e.getBbHeight() + .78, 0);
            double size = .48 * (1 + .55 * hit) * (1 - leave) * (.85 + .15 * soon);
            b.face(Paper.flower(count), at, 10 * Math.sin(b.now() * .12 + e.getId()) + 40 * hit, size, size, BRIGHT, -1);
            if (flower.petals.owner() == MC.player.getId() && leave == 0) bar(b, at.add(0, -.42, 0), e, count);
        }
        for (var player : MC.level.players()) {
            var s = FloweryClient.state(player);
            if (s == null || s.sign() <= b.now() || player == MC.player && SkillEffects.firstPerson() || FloweryClient.gone(player) || b.far(player.position(), 64)) continue;
            double left = s.sign() - b.now(), t = SIGN_LIFE - left, shake = s.hits() * 1.6 * Math.sin(b.now() * .8);
            Vec3 at = player.getPosition(b.partial()).add(0, 2.25 + .05 * Math.sin(b.now() * .14), 0);
            double k = pop(t / 6);
            // Pintada dos dois lados: quem bate e quem segura veem quantas rachaduras ela tem.
            for (int side = 0; side < 2; side++) b.stand(Paper.sign(s.hits()), at.add(flat(player.getViewYRot(b.partial()) + side * 180).scale(.03)), player.getViewYRot(b.partial()) + side * 180, (6 * Math.sin(b.now() * .1) + shake) * (1 - 2 * side), 1.55 * k, 1.0 * k, BRIGHT, left < 30 && (int) (b.now() / 4) % 2 == 0 ? 0xffffb0a0 : -1);
            for (int i = -1; i <= 1; i += 2) b.string(at.add(flat(player.getViewYRot(b.partial()) + 90).scale(i * .55)).add(0, .95, 0), at.add(flat(player.getViewYRot(b.partial()) + 90).scale(i * .35)).add(0, 8, 0), BRIGHT);
        }
    }

    private static final double SIGN_LIFE = 120;

    /** Vida: vermelho e de verdade, dourado e o pedaco que um golpe de verdade vai cobrar, escuro ja foi. */
    private static void bar(Board b, Vec3 at, LivingEntity e, int count) {
        double real = Math.clamp(e.getHealth() / Math.max(1, e.getMaxHealth()), 0, 1), fake = Math.min(real, Math.max(.05 * count, count * .35 * 7 / Math.max(1, e.getMaxHealth())));
        var c = MC.gameRenderer.getMainCamera();
        var pose = b.at(at, c.getYRot() + 180);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(c.getXRot()));
        var out = b.buffers().getBuffer(PaperStage.type());
        var m = new org.joml.Matrix4f();
        float w = 1.05f, h = .10f;
        double blink = .82 + .18 * Math.sin(b.now() * .5);
        PaperStage.box(pose, out, m, -w / 2 - .035f, -.035f, 0, w / 2 + .035f, h + .035f, .02f, BRIGHT, 0xfffaf4e4, 0xffb98c5a);
        PaperStage.box(pose, out, m, -w / 2, 0, -.01f, w / 2, h, 0, BRIGHT, 0xff3a2028, 0xff3a2028);
        float x = w / 2 - w * (float) (real - fake), y = w / 2 - w * (float) real;
        if (real - fake > .001) PaperStage.box(pose, out, m, x, 0, -.02f, w / 2, h, -.01f, BRIGHT, 0xffe22e34, 0xffe22e34);
        if (fake > .001) PaperStage.box(pose, out, m, y, 0, -.02f, x, h, -.01f, BRIGHT, PaperStage.mul(0xffffce40, 0xff000000 | (int) (255 * blink) * 0x10101), 0xffffce40);
        b.pop();
    }

}
