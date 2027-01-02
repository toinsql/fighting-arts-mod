package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import fightingarts.FloweryGarden;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.AnimationRenderer.Pose;
import fightingarts.client.PaperStage.Board;
import fightingarts.client.fx.FloweryFx;
import fightingarts.client.fx.Pen;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import static fightingarts.Flowery.*;
import static fightingarts.client.PaperStage.pop;
import static fightingarts.client.fx.Pen.chance;
import static fightingarts.client.fx.Pen.ease;
import static fightingarts.client.fx.Pen.out;
import static fightingarts.client.fx.Pen.polar;

/**
 * Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint e props = o que fica ligado o tempo todo.
 * O brilho sai de FloweryFx, as formas de cor lisa saem de Flora.
 */
final class FloweryVfx {
    private static final Minecraft MC = Minecraft.getInstance();
    /** Bambuzais cujo azul ja quebrou: lugar e quando. */
    private static final Map<Vec3, Double> BROKEN = new HashMap<>();
    private static ClientLevel level;

    private FloweryVfx() {}

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        BROKEN.clear();
        TRAIL.clear();
    }

    private static Vec3 flat(double yaw) { return Vec3.directionFromRotation(0, (float) yaw); }

    private static double yaw(Vec3 way) { return Math.toDegrees(Math.atan2(-way.x, way.z)); }

    private static Vec3 side(Vec3 look) { return new Vec3(-look.z, 0, look.x); }

    static void start(Fx f) {
        world();
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor());
        if (actor == null) return;
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() + f.n();
        boolean own = actor == MC.player && SkillEffects.firstPerson(), awake = f.awake();
        Vec3 from = f.from(), to = f.to(), here = actor.position();
        Vec3 base = from.equals(Vec3.ZERO) ? here : from;
        double life = f.duration(), light = FxStage.light(base), late = Math.max(0, f.start() - MC.level.getGameTime());
        var skin = actor instanceof AbstractClientPlayer p ? p : null;
        switch (f.kind()) {
            case PLUNGE -> FloweryDark.plunge(f, actor);
            // The flower of the masters throws shadows of whoever plays against it.
            case TRICK -> FloweryDark.trick(f, skin == null && MC.player instanceof AbstractClientPlayer me ? me : skin);
            case STUNG -> FloweryDark.stung(f);
            case RECRUIT -> FloweryDark.recruit(f, actor);
            case AGAIN -> FloweryDark.again(f, actor);
            case SWING -> FxStage.play(here, life, (p, t) -> FloweryFx.swing(p, actor.getPosition(p.partial()).add(0, own ? 1.0 : 1.1, 0), actor.getViewVector(p.partial()), f.n(), awake, own, t, life, seed));
            case PRESS -> FxStage.play(here, life, (p, t) -> FloweryFx.press(p, own ? actor.getEyePosition(p.partial()).add(actor.getViewVector(p.partial()).scale(2.6)) : actor.getPosition(p.partial()).add(0, 1, 0), f.n(), own, t, life, seed));
            case DASH -> {
                FxStage.play(from, late, 16, (p, t) -> FloweryFx.dash(p, from, to, f.n(), awake, light, t, seed));
                shadows(skin, from, to, f.n(), awake, own, late);
            }
            case CLASH -> FxStage.play(from, life, (p, t) -> FloweryFx.clash(p, from, to, f.n(), awake, own, light, t, life, seed));
            case FEINT -> {
                Vec3 way = to.subtract(from.add(0, 1, 0));
                double far = Math.min(12, way.length());
                Vec3 d = way.normalize();
                // A sombra vai sozinha e se desfaz no alvo.
                if (skin != null) PaperStage.play(life, (b, t) -> {
                    for (int i = 0; i < 4; i++) {
                        double u = Math.min(1, (t - i * .7) / 5);
                        if (u <= 0 || own && from.add(d.scale(far * u)).add(0, 1, 0).distanceTo(b.eye()) < 1.6) continue;
                        Flora.shadow(b, skin, "skill1", .9, from.add(d.scale(far * u)), d, 0, 1, Flora.alpha(i == 0 ? Flora.BLUE : Flora.DEEP, (.85 - .2 * i) * (1 - ease((t - 5) / 6))));
                    }
                });
            }
            case FALL -> FxStage.play(from, life, (p, t) -> FloweryFx.fall(p, actor.getPosition(p.partial()).add(0, 1, 0), to, t, life, seed));
            case BAMBOO -> grove(f, light, seed);
            case BLUE -> {
                BROKEN.put(from, (double) MC.level.getGameTime());
                Vec3 look = flat(to.x);
                for (int row = 0; row < BAMBOO_ROWS; row++) {
                    Vec3 at = ground(from.add(look.scale(BAMBOO_FAR + row * BAMBOO_GAP)).add(side(look).scale((f.n() - 2) * BAMBOO_SPREAD)));
                    int r = row;
                    FxStage.play(at, row * .6, life, (p, t) -> FloweryFx.shatter(p, at, 2.4, t, life, seed + r));
                }
            }
            case THORNS -> thorns(f, light, seed);
            case VINE -> {
                FxStage.play(from, life, (p, t) -> FloweryFx.vine(p, from, VINE_RADIUS, VINE_HIGH, t, life, seed));
                PaperStage.play(life, (b, t) -> vine(b, from, t, life, seed));
            }
            case LAUNCH -> FxStage.play(from, life, (p, t) -> FloweryFx.launch(p, from, awake, light, t, seed));
            case LANDING -> FxStage.play(from, life, (p, t) -> FloweryFx.landing(p, from, f.n(), awake, light, t, life, seed));
            case PAD -> {
                FxStage.play(from, 16, (p, t) -> FloweryFx.pad(p, from.add(0, -.2, 0), f.n(), awake, t, seed));
                PaperStage.play(life, (b, t) -> {
                    // Afunda com o peso, joga ele para cima, balanca e cai girando.
                    double sink = t < 2 ? .42 * out(t / 2) : .42 * Math.exp(-(t - 2) * .28) * Math.cos((t - 2) * 1.1), fall = Math.max(0, t - 14), k = pop(t / 2.5) * (1 - ease((t - life + 7) / 7));
                    b.at(from.add(0, -.12 - sink - .012 * fall * fall, 0), yaw(to));
                    Flora.of(b).turn(Axis.YP, f.n() * 40 + fall * 6).turn(Axis.XP, fall * 2.2).line(.035).scale(k).pad(1.0 + .22 * f.n(), awake ? Flora.SEVEN[(3 + f.n()) % 7] : Flora.LEAF);
                    b.pop();
                });
            }
            case FRIENDS -> PaperStage.play(life, (b, t) -> {
                for (int n = 0; n < 6; n++) {
                    // Cada uma espera atras dele ate a vez dela.
                    double go = FRIEND_AT[n] - 6 - t;
                    if (go <= 0) continue;
                    Vec3 back = actor.getPosition(b.partial()), at = back.add(waiting(n, to.x, b.now()));
                    if (own && at.distanceTo(b.eye()) < 1.1) continue;
                    friend(b, n, at, to.x, .34 * pop((t - n * 1.2) / 5), b.now());
                }
            });
            case ACT -> act(f, actor, light, seed);
            case COPIES -> {
                if (skin != null) PaperStage.play(COPY_AT[3] - COPY_RUN + 1, (b, t) -> {
                    Vec3 feet = actor.getPosition(b.partial());
                    for (int n = 0; n < 4; n++) {
                        if (t > COPY_AT[n] - COPY_RUN) continue;
                        // Abrem girando brancas, param nos cantos e ficam azuis.
                        double spin = (1 - out(t / 12)) * 540, open = out(t / 11);
                        Vec3 goal = FloweryGarden.corner(from, flat(to.x), n), off = goal.subtract(from).scale(open);
                        double w = Math.toRadians(spin), c = Math.cos(w), s = Math.sin(w);
                        Vec3 at = (t < 12 ? feet.lerp(from, t / 12) : from).add(off.x * c - off.z * s, 0, off.x * s + off.z * c);
                        int color = t < 13 ? Flora.WHITE : PaperStage.mix(Flora.WHITE, Flora.BLUE, ease((t - 13) / 2));
                        Flora.shadow(b, skin, t < 13 ? "idle" : "skill1", t < 13 ? t / 20 : .25 + .02 * (t - 13), at, flat(to.x + spin), 0, .4 + .6 * open, color);
                    }
                });
                FxStage.play(from, 16, (p, t) -> FloweryFx.press(p, from.add(0, 1, 0), 6, own, t, 16, seed));
            }
            case COPY -> {
                Vec3 way = to.subtract(from);
                if (skin != null) PaperStage.play(life, (b, t) -> {
                    for (int i = 0; i < 4; i++) {
                        double u = (t - i * .6) / COPY_RUN, k = 1 - ease((t - COPY_RUN - 1) / 6);
                        if (u <= 0 || k <= 0) continue;
                        Vec3 at = from.add(way.scale(Math.min(u, 1.5) * .96)).add(0, -1 + Math.max(0, u - 1) * .5, 0);
                        Flora.shadow(b, skin, "skill1", .9, at, way, 0, 1, Flora.alpha(i == 0 ? t < 1.5 ? Flora.WHITE : Flora.BLUE : Flora.DEEP, (1 - .22 * i) * k));
                    }
                });
                FxStage.play(to, life, (p, t) -> FloweryFx.copy(p, from, to, f.n(), COPY_RUN, t, life, seed));
            }
            case FAN -> fan(f, skin, light, seed);
            case LAST -> last(f, actor, own, seed);
            case PASS -> pass(f, skin, light, seed);
            case ORBIT -> orbit(f, actor, seed);
            case OMEGA -> FxStage.play(here, life, (p, t) -> FloweryFx.press(p, own ? actor.getEyePosition(p.partial()).add(actor.getViewVector(p.partial()).scale(3)) : actor.getPosition(p.partial()).add(0, 1, 0), 7, own, t, 16, seed));
            case READY -> {
                FxStage.play(here, life, (p, t) -> FloweryFx.ready(p, actor.getPosition(p.partial()), f.n() > 0, t, life, seed));
                if (f.n() > 0) PaperStage.play(life, (b, t) -> lane(b, here, to.x, t, life, seed));
            }
            case AWAKEN -> {
                FxStage.play(from, life, (p, t) -> FloweryFx.awaken(p, from, to.x, light, t, life, seed));
                // Sete ecos dele, um de cada cor, que crescem e somem.
                if (skin != null) PaperStage.play(26, (b, t) -> {
                    for (int i = 0; i < 7; i++) {
                        double age = (t - i * 1.3) / 15;
                        if (age <= 0 || age >= 1) continue;
                        Flora.shadow(b, skin, "enter_mode_full", 2.62 + t / 20, actor.getPosition(b.partial()).add(b.eye().subtract(from).multiply(1, 0, 1).normalize().scale(-.15 * (i + 1))), flat(actor.getYRot()), 0, 1 + 1.5 * out(age), Flora.alpha(Flora.SEVEN[i], .7 * (1 - ease(age))));
                    }
                });
            }
        }
    }

    // ---------------------------------------------------------------- Jarona
    /** A fila de sombras: uma copia azul a cada passo do voo, cada vez mais escura, que some de tras para a frente. */
    private static void shadows(AbstractClientPlayer skin, Vec3 from, Vec3 way, int n, boolean awake, boolean own, double late) {
        if (skin == null) return;
        int main = awake ? Flora.SEVEN[n % 7] : Flora.BLUE, dark = awake ? Flora.shade(main, .42) : Flora.DEEP;
        PaperStage.play(20 + late, (b, all) -> {
            double t = all - late, far = Math.min(FLIGHT, t) * 1.35;
            // O corpo de verdade pode parar antes: as sombras nao passam dele.
            double body = skin.getPosition(b.partial()).subtract(from).dot(way);
            var k = FloweryClient.state(skin);
            boolean flying = k != null && k.action() == JARONA && k.combo() == n;
            for (int i = 0; i < 10; i++) {
                double d = .5 + i * 1.05, seen = t - d / 1.35;
                if (seen < 0 || d > far || flying && d > body - .7) continue;
                double fade = 1 - ease((seen - 2) / 9);
                Vec3 at = from.add(way.scale(d));
                if (own && at.add(0, 1, 0).distanceTo(b.eye()) < 2.4) continue;
                Flora.shadow(b, skin, "skill1", .9, at, way, 0, .97, Flora.alpha(PaperStage.mix(dark, main, Math.min(1, i / 7.0)), .8 * fade));
            }
        });
    }

    // ---------------------------------------------------------------- bambuzal
    private static Vec3 ground(Vec3 at) {
        if (MC.level == null) return at;
        for (int i = 2; i > -3; i--) {
            var pos = net.minecraft.core.BlockPos.containing(at.x, at.y + i - .5, at.z);
            var shape = MC.level.getBlockState(pos).getCollisionShape(MC.level, pos);
            if (!shape.isEmpty()) return new Vec3(at.x, pos.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), at.z);
        }
        return at;
    }

    private static void grove(Fx f, double light, long seed) {
        Vec3 base = f.from(), look = flat(f.to().x), side = side(look);
        int rows = BAMBOO_ROWS, columns = BAMBOO_COLUMNS;
        Vec3[] at = new Vec3[rows * columns];
        for (int i = 0; i < at.length; i++) {
            Vec3 o = base.add(look.scale(BAMBOO_FAR + i / columns * BAMBOO_GAP)).add(side.scale((i % columns - 2) * BAMBOO_SPREAD));
            at[i] = ground(o.add(look.scale((chance(seed, i) - .5) * .3)).add(side.scale((chance(seed, i + 40) - .5) * .25)));
        }
        for (int row = 0; row < rows; row++) {
            Vec3 middle = ground(base.add(look.scale(BAMBOO_FAR + row * BAMBOO_GAP)));
            FxStage.play(middle, row * BAMBOO_STEP, 16, (p, t) -> FloweryFx.sprout(p, middle, 2.4, light, t, seed));
        }
        double life = f.duration(), born = f.start();
        BROKEN.entrySet().removeIf(e -> born - e.getValue() > 200 || e.getKey().equals(base));
        PaperStage.play(life, (b, t) -> {
            if (b.far(base, 64)) return;
            Double broken = BROKEN.get(base);
            double gone = broken == null ? -1 : born + t - broken;
            var flora = Flora.of(b).line(.03);
            for (int i = 0; i < at.length; i++) {
                int row = i / columns, column = i % columns;
                boolean blue = column == f.n();
                double age = t - row * BAMBOO_STEP - Math.abs(column - f.n()) * .25;
                if (age <= 0 || gone >= 0 && blue) continue;
                // Sobe passando do ponto. No fim encolhe. Quando o azul quebra, o resto tomba para os lados.
                double high = (2.2 + .9 * chance(seed, i + 80)) * pop(age / 4.5) * (1 - ease((t - life + 8) / 8)), lean = 3 * Math.sin(b.now() * .07 + i) + 9 * Math.exp(-age * .22) * Math.sin(age * .9);
                if (gone >= 0) {
                    lean += (column < f.n() ? 1 : -1) * 88 * Pen.in((gone - row * .6) / 8);
                    high *= 1 - ease((gone - 9) / 7);
                }
                if (high < .05) continue;
                b.at(at[i], f.to().x);
                flora.bamboo(high, blue ? .105 : .09, blue ? PaperStage.mix(Flora.BLUE, 0xff8fb4ff, .5 + .5 * Math.sin(b.now() * .3)) : f.awake() && (i * 7 + row) % 3 == 0 ? PaperStage.mix(Flora.WHITE, Flora.SEVEN[i % 7], .45) : Flora.WHITE, lean);
                b.pop();
            }
        });
    }

    // ---------------------------------------------------------------- espinhos
    /** Um cipo grosso com espinhos, entre pontos. */
    static void bramble(Board b, Flora flora, Vec3[] path, double thick, double grow, int color, long seed) {
        for (int i = 0; i + 1 < path.length; i++) {
            if ((double) i / (path.length - 1) > grow) break;
            Vec3 way = path[i + 1].subtract(path[i]);
            double long0 = way.length(), flatLong = way.horizontalDistance();
            b.at(path[i], yaw(way));
            flora.turn(Axis.XP, -Math.toDegrees(Math.atan2(flatLong, way.y)));
            double r = thick * (1 - .45 * i / (path.length - 1.0));
            flora.prism(r, r * .94, 0, long0 * 1.06, 5, color);
            for (int s = 0; s < 2; s++) flora.push().go(0, long0 * (.3 + .4 * s), 0).turn(Axis.YP, 137 * (i * 2 + s) + seed % 90).turn(Axis.ZP, 74).prism(r * .62, 0, r * .5, r * .5 + .17 + thick, 4, Flora.WHITE).pop();
            b.pop();
        }
    }

    private static void thorns(Fx f, double light, long seed) {
        Vec3 from = f.from(), to = f.to(), way = to.subtract(from).multiply(1, 0, 1).normalize(), side = side(way);
        double life = f.duration();
        for (int i = 0; i < 3; i++) {
            Vec3 at = from.add(side.scale((i - 1) * 2));
            FxStage.play(at, 16, (p, t) -> FloweryFx.sprout(p, at, 1.5, light, t, seed));
        }
        FxStage.play(from.lerp(to, .5), life, (p, t) -> {
            double k = ease(Math.min(1, t / THORNS_RUN));
            Vec3 o = from.lerp(to, k);
            if (t > THORNS_RUN + 9) return;
            p.ink(fightingarts.client.fx.Ramp.DUSTY).place(light);
            for (int i = 0; i < 5; i++) p.dust(o.add(side.scale((i - 2) * 1.2)), .9, 3, .3, (t * .09 + i * .2) % 1, seed + i);
        });
        PaperStage.play(life, (b, t) -> {
            double k = ease(Math.min(1, t / THORNS_RUN)), grow = pop(t / 5), down = ease((t - THORNS_RUN - 8) / 10);
            if (down >= 1) return;
            Vec3 o = from.lerp(to, k);
            var flora = Flora.of(b).line(.03);
            // Cinco arcos que se cruzam, inclinados para onde andam.
            for (int i = 0; i < 6; i++) {
                double x = (i - 2.5) * THORNS_WIDE / 6.4, high = (2.2 + .5 * chance(seed, i)) * grow * (1 - down), reach = 1.5 + .5 * chance(seed, i + 9);
                Vec3[] path = new Vec3[8];
                for (int j = 0; j < path.length; j++) {
                    double u = j / 7.0, bend = Math.sin(Math.PI * u);
                    path[j] = o.add(side.scale(x + (i % 2 == 0 ? 1 : -1) * reach * (u - .5) * 1.5)).add(0, high * bend - .1, 0).add(way.scale((.5 + .35 * Math.sin(t * .6 + i)) * bend * (.4 + .6 * Math.min(1, t / 6)) + .12 * Math.sin(j * 1.7 + i + t * .4)));
                }
                bramble(b, flora, path, .11, 1.1, i % 2 == 0 ? Flora.VINE : Flora.LEAF, seed + i * 31L);
            }
            for (int i = 0; i < 5; i++) {
                b.at(o.add(side.scale((i - 2) * 1.15)).add(way.scale(.35)).add(0, (1.0 + .7 * (i % 2)) * grow * (1 - down), 0), yaw(way));
                flora.line(.02).flower(.20 * grow * (1 - down), 5, t * 5 + i * 30, 0xffff5f8a, Flora.WHITE).line(.03);
                b.pop();
            }
        });
    }

    private static void vine(Board b, Vec3 feet, double t, double life, long seed) {
        double grow = out(t / 16), down = ease((t - life + 12) / 12);
        var flora = Flora.of(b).line(.035);
        for (int arm = 0; arm < 3; arm++) {
            int m = 26;
            Vec3[] path = new Vec3[m];
            for (int j = 0; j < m; j++) {
                double u = (double) j / (m - 1), w = arm * Math.TAU / 3 + u * 7.6 + t * .10, r = VINE_RADIUS * (.82 - .46 * u) * (1 - .5 * down);
                path[j] = feet.add(polar(w, r, (VINE_HIGH + 2.2) * u * (1 - down) - .1));
            }
            bramble(b, flora, path, .15 * (1 - .7 * down), grow, arm == 0 ? Flora.VINE : Flora.LEAF, seed + arm * 17L);
            for (int j = 3; j < m * grow - 1; j += 4) {
                Vec3 away = path[j].subtract(feet).multiply(1, 0, 1);
                b.at(path[j].add(away.normalize().scale(.16)), yaw(away));
                flora.line(.02).flower(.26 * pop((grow * m - j) / 3) * (1 - down), 6, t * 4 + j * 20, Flora.SEVEN[(j / 4 + arm * 2) % 7], Flora.WHITE).line(.035);
                b.pop();
            }
        }
    }

    // ---------------------------------------------------------------- amigos
    private static Vec3 waiting(int n, double yaw, double now) {
        double w = Math.toRadians(yaw + 180 + (n - 2.5) * 34);
        return new Vec3(-Math.sin(w) * 1.5, 1.55 + .42 * Math.cos((n - 2.5) * .6) + .08 * Math.sin(now * .16 + n), Math.cos(w) * 1.5);
    }

    /** Uma flor amiga de frente para yaw. Cada uma tem um numero de petalas, e nenhuma tem rosto. */
    static void friend(Board b, int n, Vec3 at, double yaw, double size, double now) {
        if (size < .02) return;
        // Como desenho de jogo 2D: a flor sempre olha para quem assiste, so virada um pouco para o alvo.
        double see = yaw(b.eye().subtract(at));
        b.at(at, see + Math.clamp(net.minecraft.util.Mth.wrapDegrees(yaw - see), -28, 28));
        var flora = Flora.of(b).line(.03);
        flora.turn(Axis.ZP, 8 * Math.sin(now * .2 + n)).flower(size, new int[]{6, 5, 8, 5, 7, 6}[n], now * 1.5, Flora.FRIEND[n], n == 4 ? 0xffff8f38 : Flora.WHITE);
        flora.push().go(0, -size * .9, .02).prism(.035, .03, -size * 1.4, 0, 5, Flora.LEAF);
        for (int s = -1; s <= 1; s += 2) flora.push().go(0, -size * .9, 0).turn(Axis.ZP, s * (72 + 14 * Math.sin(now * .3 + n))).blade(size * .22, size * .9, Flora.LEAF).pop();
        flora.pop();
        b.pop();
    }

    private static void act(Fx f, Entity actor, double light, long seed) {
        Vec3 stand = f.from(), at = f.to(), way = at.subtract(stand), d = way.lengthSqr() < .01 ? new Vec3(0, 0, 1) : way.normalize();
        int n = f.n();
        double life = f.duration();
        boolean own = actor == MC.player;
        FxStage.play(at, life, (p, t) -> FloweryFx.act(p, n, stand, at, light, t, life, seed));
        PaperStage.play(life, (b, t) -> {
            // A flor pula do lugar dela ate perto do alvo, ataca e murcha.
            Vec3 home = actor.getPosition(b.partial()).add(waiting(n, own ? MC.player.getViewYRot(b.partial()) : actor.getYRot(), b.now()));
            double go = out(t / 5), leave = ease((t - life + 6) / 6);
            Vec3 o = home.lerp(stand, go).add(0, .9 * Math.sin(Math.PI * go), 0);
            double hop = n == 2 ? .5 * Math.max(0, Math.sin((t - 4) * 1.05)) : 0;
            if (n != 5) friend(b, n, o.add(d.scale(hop)), yaw(way), (.42 + .10 * Math.max(0, 1 - Math.abs(t - 6) / 2)) * (1 - leave), b.now());
            switch (n) {
                case 0 -> {
                    // Palavras de verdade voam da flor e batem uma depois da outra.
                    for (int i = 0; i < 4; i++) {
                        double u = (t - 2.2 - i * 1.1) / 4, gone = ease((u - 1) * 1.2);
                        if (u <= 0 || gone >= 1) continue;
                        Vec3 side = d.cross(Pen.UP).normalize();
                        Vec3 w = stand.lerp(at, Math.min(1, u)).add(side.scale((i - 1.5) * .55 * Math.sin(Math.PI * Math.min(1, u * .8)))).add(0, .5 * Math.sin(Math.PI * Math.min(1, u)) + (i % 2) * .3 - Math.max(0, u - 1) * .8, 0);
                        Flora.word(b, Component.translatable("fightingarts.flowery.word." + Math.floorMod(seed / 7 + i * 3L, 8)), w, -14 + 9 * i + Math.max(0, u - 1) * 60, .34 * pop(u * 3) * (1 - gone), i % 2 == 0 ? 0xffffffff : 0xffd9b8ff);
                    }
                }
                case 1 -> {
                    for (int i = 0; i < 3; i++) {
                        double u = (t - 3 - i * 2) / 3, gone = ease((u - 1) / 2.2);
                        if (u <= 0 || gone >= 1) continue;
                        Vec3 a = stand.add(new Vec3(-d.z, 0, d.x).scale((i - 1) * .7)).add(0, .5 - .2 * i, 0), k = a.lerp(at, Math.min(1.12, u)), q = at.subtract(a);
                        b.at(k, yaw(q));
                        knife(Flora.of(b).line(.02).turn(Axis.XP, -Math.toDegrees(Math.atan2(q.horizontalDistance(), q.y))).scale(1 - gone));
                        b.pop();
                    }
                }
                case 2 -> {
                    // Duas luvas grandes: esquerda, direita e o gancho.
                    Vec3 side = new Vec3(-d.z, 0, d.x);
                    for (int s = 0; s < 2; s++) {
                        double hit = s == 0 ? 6 : 9, k = Math.max(0, 1 - Math.abs(t - hit) / (t < hit ? 2.5 : 3));
                        Vec3 rest = stand.add(side.scale(s == 0 ? -.7 : .7)).add(0, -.1, 0), g = rest.lerp(at.subtract(d.scale(.35)), k);
                        if (s == 1 && t > 9.5) {
                            double u = ease((t - 9.5) / 2.5);
                            g = rest.add(0, -.6, 0).lerp(at.subtract(d.scale(.3)).add(0, 1.3, 0), u * u);
                        }
                        b.at(g, yaw(way));
                        glove(Flora.of(b).line(.035).scale((1 + .35 * k) * pop((t - 2) / 3) * (1 - leave)));
                        b.pop();
                    }
                }
                case 4 -> {
                    // A flor amarela estica e atira a azul como bala.
                    double u = (t - 3.5) / 2.5;
                    if (u > 0 && u < 1.05) {
                        b.at(stand.lerp(at, u), yaw(way));
                        Flora.of(b).line(.03).turn(Axis.ZP, t * 70).flower(.30, 6, 0, Flora.FRIEND[5], Flora.WHITE);
                        b.pop();
                    }
                }
                case 5 -> {
                    // A azul vira borboletas, elas fecham no alvo e estouram.
                    for (int i = 0; i < 9; i++) {
                        double k = t < 9 ? 1.5 + 1.2 * out(t / 5) - 2.4 * ease((t - 4) / 5) : .3 + 3.4 * out((t - 9) / 9), w = i * Math.TAU / 9 + t * .22;
                        double gone = ease((t - life + 9) / 9);
                        Vec3 p = at.add(polar(w, Math.max(.2, k), .35 * Math.sin(t * .5 + i * 2) + (t > 9 ? (t - 9) * .09 : .2)));
                        b.at(p, Math.toDegrees(w) + (t < 9 ? 0 : 90));
                        butterfly(Flora.of(b).line(.016), .30 * pop(t / 3) * (1 - gone), t + i * 1.3, i % 3 == 0 ? Flora.WHITE : i % 3 == 1 ? Flora.FRIEND[5] : 0xff8fb4ff);
                        b.pop();
                    }
                }
                default -> {}
            }
        });
    }

    static void knife(Flora f) {
        f.push().go(0, -.35, 0).prism(.045, .045, -.18, 0, 5, 0xff8a5a3c).pop();
        f.push().go(0, -.35, 0).box(-.09, 0, -.03, .09, .05, .03, Flora.GOLD).pop();
        f.push().go(0, -.30, 0).pose().scale(1, 1, .35f);
        f.prism(.085, .0, 0, .72, 4, 0xffd8f6ff).pop();
    }

    private static void glove(Flora f) {
        f.ball(.27, .25, .29, 0xffff6a2e);
        f.push().go(-.20, .08, -.06).ball(.10, .11, .15, 6, 4, 0xffff8f38).pop();
        f.push().go(0, -.02, .30).turn(Axis.XP, 90).prism(.17, .19, -.06, .14, 7, Flora.WHITE).pop();
    }

    /** Um punho de luva fechado, visto de cima: raio de quase um bloco. */
    static void fist(Flora f, int color) {
        // Costas da mao quadradas, quatro dedos dobrados na frente e o polegar cruzado por cima deles.
        f.box(-.80, -.55, -.48, .80, .52, .66, color);
        for (int i = 0; i < 4; i++) f.push().go(-.60 + .40 * i, -.38, -.50).box(-.19, -.42, -.30, .19, .40, .34, Flora.shade(color, i % 2 == 0 ? 1.14 : 1.06)).pop();
        f.push().go(-.36, .14, -.84).turn(Axis.ZP, -76).box(-.19, -.46, -.12, .19, .46, .16, Flora.shade(color, 1.24)).pop();
        f.push().go(0, .50, .08).box(-.56, 0, -.46, .56, .30, .48, Flora.WHITE).box(-.66, .30, -.56, .66, .52, .58, Flora.WHITE).pop();
    }

    private static void butterfly(Flora f, double size, double t, int color) {
        if (size < .02) return;
        double flap = 62 * Math.sin(t * 1.25);
        for (int s = -1; s <= 1; s += 2) {
            f.push().turn(Axis.YP, s * (20 + flap)).turn(Axis.ZP, s * -58).blade(size * .42, size, color).pop();
            f.push().turn(Axis.YP, s * (20 + flap)).turn(Axis.ZP, s * -118).blade(size * .32, size * .7, Flora.shade(color, .82)).pop();
        }
        f.push().go(0, -size * .3, 0).prism(size * .05, size * .05, 0, size * .7, 4, Flora.INK).pop();
    }

    // ---------------------------------------------------------------- copias
    /** A ultima copia para do outro lado e solta fileiras de petalas brancas em leque. */
    private static void fan(Fx f, AbstractClientPlayer skin, double light, long seed) {
        Vec3 from = f.from(), d = f.to();
        double life = f.duration();
        FxStage.play(from, life, (p, t) -> {
            FloweryFx.star(p, from, 1.8, .3, t / 8);
            FloweryFx.petals(p, from, d, 26, 6, .11, false, t, life, seed);
        });
        PaperStage.play(life, (b, t) -> {
            if (skin != null) Flora.shadow(b, skin, "skill5", .62 + t / 40, from.add(0, -1, 0), d, 0, 1, Flora.alpha(Flora.WHITE, 1 - ease((t - 7) / 7)));
            var flora = Flora.of(b).line(.03);
            for (int wave = 0; wave < 3; wave++) for (int i = -4; i <= 4; i++) {
                double u = (t - wave * 2.2) / 11;
                if (u <= 0 || u >= 1) continue;
                double w = Math.toRadians(yaw(d) + i * 9.5 + (wave % 2) * 4), far = .8 + FAN_FAR * out(u) * .98, k = Math.min(1, u * 6) * (1 - ease((u - .75) * 4));
                Vec3 way = new Vec3(-Math.sin(w), 0, Math.cos(w));
                // Cada petala e um crescente em pe, de costas para onde vai.
                b.at(from.add(way.scale(far)).add(0, -.1 + .12 * Math.sin(i + t), 0), Math.toDegrees(w));
                for (int s = -1; s <= 1; s += 2) flora.push().turn(Axis.YP, s * 34).go(s * -.05, 0, 0).turn(Axis.ZP, s * -90).blade(.16 * k, .62 * k, Flora.WHITE).pop();
                b.pop();
            }
        });
    }

    // ---------------------------------------------------------------- Ultima Jarona
    /** O ceu de cada passagem. */
    static final Vec3[] SKY = {new Vec3(.98, .46, .20), new Vec3(.96, .34, .52), new Vec3(.58, .26, .86), new Vec3(.16, .30, .92), new Vec3(.10, .70, .78), new Vec3(.16, .78, .40), new Vec3(1, .86, .36)};

    /** Quantas batidas ja foram neste tick da skill, de -1 (so o por do sol) a 6. */
    static int clashes(double t) {
        int n = -1;
        for (int at : LAST_AT) if (t >= at) n++;
        return n;
    }

    private static void last(Fx f, Entity actor, boolean own, long seed) {
        Vec3 o = f.from();
        double life = f.duration();
        FxStage.play(o, LAST_AT[6], (p, t) -> {
            double power = t < OFF_AT ? ease(t / 8) : t < LAST_WHITE ? .35 : ease((t - LAST_WHITE) / 3);
            FloweryFx.gather(p, o.add(0, 1.1, 0), LAST_RADIUS, power, seed);
        });
        PaperStage.play(life, (b, t) -> {
            var k = actor instanceof Player p ? FloweryClient.state(p) : null;
            // Caiu antes do fim: o ceu vai embora com ele.
            if (k != null && t > 3 && k.action() != LAST && k.action() != RETURN) return;
            double gone = ease((t - life + 12) / 12);
            // Planetas com anel, um a cada batida, e estrelas de quatro pontas no ceu.
            for (int i = 0; i < 6; i++) {
                double age = t - LAST_AT[i];
                if (age <= 0) continue;
                double w = Math.toRadians(f.to().x + 25 + i * 61), far = 30 + 7 * (i % 3), size = (2.2 + 1.1 * (i % 3)) * pop(age / 9) * (1 - gone);
                if (size < .05) continue;
                b.at(o.add(-Math.sin(w) * far, 13 + 4 * (i * 2 % 5), Math.cos(w) * far), 0);
                var flora = Flora.of(b).line(.16).turn(Axis.ZP, 18 + 12 * (i % 3)).turn(Axis.YP, t * (1 + i % 2));
                flora.ball(size, size, size, 12, 7, Flora.SEVEN[(i * 3 + 1) % 7]);
                if (i % 2 == 0) flora.line(0).ring(size * 1.45, size * 1.95, 28, Flora.SEVEN[(i * 3 + 4) % 7]).ring(size * 2.05, size * 2.2, 28, Flora.WHITE);
                b.pop();
            }
            for (int i = 0; i < 40; i++) {
                double w = i * 2.39996, far = 42, up = 6 + 30 * chance(seed, i), blink = .5 + .5 * Math.sin(t * .25 + i * 1.7), grow = ease((t - 6 - i * .4) / 8) * (1 - gone);
                Vec3 at = o.add(polar(w, far * (.75 + .25 * chance(seed, i + 50)), up));
                double s = (.35 + .5 * chance(seed, i + 90)) * (.55 + .45 * blink) * grow;
                if (s < .03) continue;
                b.at(at, yaw(b.eye().subtract(at)));
                var flora = Flora.of(b).line(0);
                for (int q = 0; q < 4; q++) flora.push().turn(Axis.ZP, q * 90).blade(s * .16, s * (q % 2 == 0 ? 1.5 : 1), Flora.WHITE).pop();
                b.pop();
            }
            // A setima: ele para no alto, todo branco, antes de descer.
            if (t > LAST_WHITE - 5 && t < LAST_AT[6] - 4 && actor instanceof AbstractClientPlayer p) {
                Vec3 at = perch(f);
                Flora.shadow(b, p, "skill1", .25 + .02 * (t - LAST_WHITE), at, o.subtract(at).multiply(1, 0, 1), 0, 1.25, t < LAST_WHITE ? Flora.BLUE : Flora.WHITE);
            }
        });
    }

    private static double turn(Fx last) { return last.to().x + 90 + 51.4 * 18; }

    private static Vec3 perch(Fx last) { return last.from().add(flat(turn(last)).scale(-11)).add(0, 6.5, 0); }

    private static void pass(Fx f, AbstractClientPlayer skin, double light, long seed) {
        int n = f.n() % 8;
        boolean perfect = f.n() >= 8;
        Vec3 o = f.from(), way = flat(f.to().x), a = n == 6 ? o.add(way.scale(-11)).add(0, 7.5, 0) : o.add(way.scale(-15)).add(0, 4 + n % 3, 0), z = o.add(way.scale(15)).add(0, n == 6 ? 2 : 5 - n % 3, 0), middle = o.add(0, -.6, 0);
        double life = f.duration();
        FxStage.play(o, life, (p, t) -> FloweryFx.pass(p, a, middle.add(0, 1.6, 0), z, n, perfect, LAST_RADIUS, 5, light, t, life, seed));
        if (skin == null) return;
        PaperStage.play(20, (b, t) -> {
            for (int i = 0; i < (n == 6 ? 8 : 6); i++) {
                double u = (t - i * .55) / 10;
                if (u <= 0 || u >= 1) continue;
                Vec3 at = a.lerp(middle, u).lerp(middle.lerp(z, u), u), ahead = a.lerp(middle, u + .05).lerp(middle.lerp(z, u + .05), u + .05).subtract(at);
                int color = i == 0 ? Flora.WHITE : n == 6 ? Flora.SEVEN[(i - 1) % 7] : Flora.shade(Flora.SEVEN[n], 1 - .11 * i);
                Flora.shadow(b, skin, "skill1", .9, at, ahead, 0, n == 6 ? 1.5 : 1.25, Flora.alpha(color, 1 - .1 * i));
            }
        });
    }

    // ---------------------------------------------------------------- entrada e despertar
    /** A faixa preta da luta: fundo, duas linhas verdes e listras cinza que correm. Abre de uma linha so. */
    private static void lane(Board b, Vec3 feet, double yaw, double t, double life, long seed) {
        double open = pop(t / 6) * (1 - ease((t - life + 7) / 7)), wide = 9 * out(t / 7), high = 3.5 * open;
        if (high < .03) return;
        b.at(feet, yaw);
        var flora = Flora.of(b).line(0).shaded(false);
        double y0 = 1.45 - high / 2, y1 = 1.45 + high / 2, z = 1.9;
        flora.box(-wide, y0, z, wide, y1, z + .06, 0xff050508);
        for (int i = 0; i < 22; i++) {
            double x = -wide + ((i / 22.0 * 2 * wide + t * .42) % (2 * wide));
            flora.box(x - .025, y0 + .12 * open, z - .012, x + .025, y1 - .12 * open, z, 0xff3c3f48);
        }
        for (double y : new double[]{y0, y1 - .10}) flora.box(-wide, y, z - .05, wide, y + .10, z + .07, 0xff35e05a);
        // O leque de linhas que gira atras dele quando abre.
        double spin = ease(t / 12);
        if (spin < 1) for (int i = 0; i < 14; i++) flora.push().go(0, 1.45, z - .03).turn(Axis.ZP, i * 360 / 14.0 + t * 9).box(-.02, .5, -.01, .02, .5 + high * .5 * (1 - spin), 0, 0xff35e05a).pop();
        b.pop();
        // No chao a mesma faixa passa por baixo dele.
        b.at(feet.add(0, .03, 0), yaw);
        flora.box(-wide, 0, -1.2 * open, wide, .01, 1.9, 0xff050508);
        flora.box(-wide, 0, -1.3 * open, wide, .03, -1.2 * open, 0xff35e05a);
        b.pop();
    }

    private static void orbit(Fx f, Entity actor, long seed) {
        double life = f.duration();
        PaperStage.play(life, (b, t) -> {
            Vec3 feet = actor.getPosition(b.partial());
            for (int n = 0; n < 6; n++) {
                double age = t - n * 3.2;
                if (age <= 0 || t > 32) continue;
                // Entram em orbita, aceleram e fecham nele antes do branco.
                double close = ease((t - 23) / 8), w = n * Math.TAU / 6 + .0042 * t * t + t * .06, r = (1.9 - 1.7 * close) * out(age / 7), y = 1.25 + .45 * Math.sin(w * 2 + n) * (1 - close) + .25 * ease(t / 24);
                Vec3 at = feet.add(polar(w, r, y));
                friend(b, n, at, yaw(at.subtract(feet).multiply(1, 0, 1)), .40 * pop(age / 5) * (1 - .6 * close), b.now());
                for (int i = 1; i < 6; i++) {
                    Vec3 tail = feet.add(polar(w - i * (.10 + .008 * t), r, y - .03 * i));
                    b.at(tail, yaw(b.eye().subtract(tail)));
                    Flora.of(b).line(0).ball(.085 - .012 * i, .085 - .012 * i, .02, 6, 3, Flora.FRIEND[n]);
                    b.pop();
                }
            }
        });
    }

    /** Quanto a tela do proprio jogador esta branca no despertar, de 0 a 1. */
    static double blank(Player p, double now) {
        var s = p == null ? null : AnimationRenderer.STATES.get(p.getUUID());
        if (s == null || s.style() != StyleId.FLOWERY || !s.phase().equals(StyleService.AWAKENING)) return 0;
        double t = now - s.phaseStart(), hit = timing("enter_mode_full").impact() * 20;
        return ease((t - 32.5) / 2.5) * (t < hit ? 1 : 1 - ease((t - hit) / 5));
    }

    /** O branco cobre o mundo inteiro e so a sombra preta dele sobra. Depois do nivel, antes dos brilhos. */
    static void white(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || MC.player == null || MC.level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = MC.level.getGameTime() + (double) partial, k = blank(MC.player, now);
        if (k <= .004) return;
        var camera = event.getCamera();
        Vec3 look = new Vec3(camera.getLookVector()), up = new Vec3(camera.getUpVector()), left = new Vec3(camera.getLeftVector());
        var mesh = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int white = Flora.alpha(Flora.WHITE, k);
        for (int[] q : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
            Vec3 v = look.add(left.scale(q[0] * 4)).add(up.scale(q[1] * 4));
            mesh.addVertex((float) v.x, (float) v.y, (float) v.z).setColor(white);
        }
        Pose frame = FloweryAnimation.drawn(MC.player);
        if (frame != null && !SkillEffects.firstPerson()) {
            Vec3 at = MC.player.getPosition(partial).subtract(camera.getPosition());
            var pose = new PoseStack();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - net.minecraft.util.Mth.rotLerp(partial, MC.player.yBodyRotO, MC.player.yBodyRot)));
            double t = now - AnimationRenderer.STATES.get(MC.player.getUUID()).phaseStart() - timing("enter_mode_full").impact() * 20;
            Flora.shadow(pose, mesh, Flora.thin(MC.player), frame, FloweryAnimation.RIG, 1.06, Flora.alpha(t < 0 ? 0xff050509 : Flora.rainbow(t / 2), k));
        }
        // Neste estagio o giro da camera ja saiu da pilha: sem ele o branco so cobriria a tela olhando para o norte.
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix().set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh.buildOrThrow());
        view.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    // ---------------------------------------------------------------- o que fica ligado
    private record Echo(Vec3 at, float yaw, Pose pose, double tick) {}

    /** Os ultimos lugares de quem esta desperto: o rastro colorido. */
    private static final Map<Player, Deque<Echo>> TRAIL = new WeakHashMap<>();

    /** Uma vez por tick. */
    static void remember() {
        world();
        if (MC.level == null) return;
        for (var p : MC.level.players()) {
            var s = AnimationRenderer.STATES.get(p.getUUID());
            if (s == null || s.style() != StyleId.FLOWERY || s.mode() != StyleMode.AWAKENED || !s.phase().equals("ACTIVE")) { TRAIL.remove(p); continue; }
            var trail = TRAIL.computeIfAbsent(p, x -> new ArrayDeque<>());
            Pose pose = FloweryAnimation.drawn(p);
            if (pose != null) trail.addFirst(new Echo(p.position(), p.yBodyRot, pose, MC.level.getGameTime()));
            while (trail.size() > 9) trail.removeLast();
        }
    }

    static void props(Board b) {
        world();
        for (var e : TRAIL.entrySet()) {
            var p = e.getKey();
            if (p == MC.player && SkillEffects.firstPerson() || FloweryClient.gone(p) || p.isInvisible() || b.far(p.position(), 48) || !(p instanceof AbstractClientPlayer skin)) continue;
            Vec3 body = p.getPosition(b.partial());
            int i = 0;
            for (var echo : e.getValue()) {
                double age = b.now() - echo.tick, far = echo.at.distanceTo(body);
                if (++i % 2 == 1 || far < .35 || far > 9) continue;
                b.at(echo.at, echo.yaw);
                Flora.shadow(b.pose(), b.buffers().getBuffer(Flora.type()), Flora.thin(skin), echo.pose, FloweryAnimation.RIG, .97, Flora.alpha(Flora.SEVEN[Math.floorMod((long) echo.tick / 2, 7)], .42 * (1 - age / 9)));
                b.pop();
            }
        }
    }

    static void paint(Pen p, float partial) {
        world();
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.FLOWERY || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player)) actor(p, player, style, partial);
        }
        MobPresentation.awakened(StyleId.FLOWERY, (mob, style) -> {
            if (style.phase().equals("ACTIVE")) FloweryFx.aura(p, mob.getPosition(partial), mob.getId());
        });
        FloweryDark.paint(p);
        if (FloweryClient.aiming()) aim(p, partial);
    }

    private static void actor(Pen p, Player player, StyleState style, float partial) {
        Vec3 feet = player.getPosition(partial);
        boolean inside = player == MC.player && SkillEffects.firstPerson(), awake = style.mode() == StyleMode.AWAKENED;
        boolean rising = style.phase().equals(StyleService.AWAKENING);
        if (rising && (p.now - style.phaseStart()) / 20 < timing("enter_mode_full").impact() || FloweryClient.gone(player)) return;
        if (awake && !inside && (rising || style.phase().equals("ACTIVE"))) FloweryFx.aura(p, feet, player.getId());
        var s = FloweryClient.state(player);
        if (s == null) return;
        if (s.action() == DIVE && !inside) FloweryFx.dive(p, feet.add(0, -.2, 0), player.getDeltaMovement().add(0, -1, 0), awake, player.getId());
        int[] white = s.action() == JARONA ? s.white() : null;
        if (white != null && p.now - s.start() >= white[1]) {
            Vec3 way = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
            FloweryFx.flight(p, feet.add(0, 1, 0), way.lengthSqr() < .02 ? player.getViewVector(partial) : way, awake ? FloweryFx.seven(s.combo()) : fightingarts.client.fx.Ramp.GUARD, inside, player.getId());
        }
    }

    /** Arco do salto enquanto a tecla 4 esta apertada. */
    private static void aim(Pen p, float partial) {
        Vec3 start = MC.player.getPosition(partial);
        var plan = fightingarts.LeapTrajectory.aim(MC.player, start, start.add(0, MC.player.getEyeHeight(), 0), MC.player.getViewVector(partial), StyleClient.local().mode());
        if (plan != null) FloweryFx.aim(p, plan.path(), plan.landing());
    }
}
