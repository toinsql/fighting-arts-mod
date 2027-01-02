package fightingarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.EnxadaAnimationTiming;
import fightingarts.FightingArts;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.Yoyo;
import fightingarts.client.AnimationRenderer.Pose;
import fightingarts.client.fx.Pen;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static fightingarts.Yoyo.*;
import static fightingarts.Yoyo.UP;
import static fightingarts.client.fx.Pen.*;
import static fightingarts.client.fx.Pen.ease;

/**
 * O yo-yo, a linha e o bastao. O yo-yo e um corpo redondo de verdade, com as duas tampas pintadas por tools/art/yoyo_mesh.py.
 * flight diz onde ele esta em cada instante de cada golpe. Parado, ele e um pendulo: cai, dorme na ponta da linha e sobe para a mao.
 * Perto da mao ele e desenhado junto com o corpo. Longe, quem desenha e YoyoStage.
 */
final class YoyoModel {
    private static final Minecraft MC = Minecraft.getInstance();
    static final ResourceLocation SHEET = texture("yoyo"), MOON_SHEET = texture("yoyo_lua");
    /** Raio do yo-yo e metade da largura, em blocos. E maior que um de verdade para se ler de longe. */
    static final double R = .17, W = .085;
    /** A volta da brincadeira parada, em ticks. Igual ao clipe idle em yoyo_poses.py: 3.2 segundos. */
    private static final int LAP = 64;

    /** A mao. Em primeira pessoa fica guardada vista da camera: x para a direita, y para cima, z para longe. */
    private record Grip(Vec3 at, boolean own, double time) {}

    private static final class Swing {
        Vec3 at, v = Vec3.ZERO;
        double time;
    }

    private static final Map<Integer, Grip[]> GRIPS = new HashMap<>();
    private static final Map<Integer, Swing> SWINGS = new HashMap<>();

    /** Leva um ponto do mundo para o espaco em que se esta desenhando. */
    interface Lens { Vec3 put(Vec3 world); }

    private YoyoModel() {}

    private static ResourceLocation texture(String name) { return ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/entity/" + name + ".png"); }

    static void forget() {
        GRIPS.clear();
        SWINGS.clear();
    }

    // ================================================================ A MALHA

    private static void spot(VertexConsumer out, Lens lens, Vec3 at, double u, double v, int color, int light, Vec3 n) {
        Vec3 p = lens.put(at);
        out.addVertex((float) p.x, (float) p.y, (float) p.z).setColor(color).setUv((float) u, (float) v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal((float) n.x, (float) n.y, (float) n.z);
    }

    private static final int SIDES = 16;

    /** As duas tampas com a beirada chanfrada. moon = a pintura grande. */
    static void caps(VertexConsumer out, Lens lens, Vec3 at, Vec3 axis, double roll, double r, double w, boolean awake, boolean moon, int light) {
        Vec3 n = axis.normalize(), x0 = side(n), y0 = n.cross(x0), x = turn(x0, y0, roll), y = n.cross(x);
        double cu = moon ? .5 : awake ? .375 : .125, cv = moon ? .5 : .25, su = moon ? .5 : .125, sv = moon ? .5 : .25;
        for (int s = -1; s <= 1; s += 2) {
            Vec3 m = n.scale(s), face = at.add(m.scale(w)), low = at.add(m.scale(w * .62));
            for (int i = 0; i < SIDES; i++) {
                double a = Math.TAU * i / SIDES, b = Math.TAU * (i + 1) / SIDES;
                Vec3 da = turn(x, y, a), db = turn(x, y, b);
                double ua = Math.cos(a) * su, va = Math.sin(a) * sv, ub = Math.cos(b) * su, vb = Math.sin(b) * sv, q = .86;
                // O meio do disco e um pouco fundo, como num yo-yo de verdade.
                Vec3 hub = face.subtract(m.scale(w * .18));
                spot(out, lens, hub, cu, cv, -1, light, m);
                spot(out, lens, face.add(da.scale(r * q)), cu + ua * q, cv + va * q, -1, light, m);
                spot(out, lens, face.add(db.scale(r * q)), cu + ub * q, cv + vb * q, -1, light, m);
                spot(out, lens, hub, cu, cv, -1, light, m);
                Vec3 na = m.add(da).normalize(), nb = m.add(db).normalize();
                spot(out, lens, face.add(da.scale(r * q)), cu + ua * q, cv + va * q, -1, light, na);
                spot(out, lens, low.add(da.scale(r)), cu + ua * .985, cv + va * .985, -1, light, na);
                spot(out, lens, low.add(db.scale(r)), cu + ub * .985, cv + vb * .985, -1, light, nb);
                spot(out, lens, face.add(db.scale(r * q)), cu + ub * q, cv + vb * q, -1, light, nb);
            }
        }
    }

    /** O aro de cada metade e o vao onde a linha mora. */
    static void rim(VertexConsumer out, Lens lens, Vec3 at, Vec3 axis, double roll, double r, double w, boolean awake, int light) {
        Vec3 n = axis.normalize(), x0 = side(n), y0 = n.cross(x0), x = turn(x0, y0, roll), y = n.cross(x);
        double top = awake ? 8 / 64.0 : 0, tall = 8 / 64.0;
        for (int s = -1; s <= 1; s += 2) {
            Vec3 m = n.scale(s), low = at.add(m.scale(w * .62)), lip = at.add(m.scale(w * .24)), deep = at.add(m.scale(w * .10));
            for (int i = 0; i < SIDES; i++) {
                double a = Math.TAU * i / SIDES, b = Math.TAU * (i + 1) / SIDES;
                Vec3 da = turn(x, y, a), db = turn(x, y, b);
                double ua = .5 + .5 * i / SIDES, ub = .5 + .5 * (i + 1) / SIDES;
                spot(out, lens, low.add(da.scale(r)), ua, top, -1, light, da);
                spot(out, lens, lip.add(da.scale(r)), ua, top + tall, -1, light, da);
                spot(out, lens, lip.add(db.scale(r)), ub, top + tall, -1, light, db);
                spot(out, lens, low.add(db.scale(r)), ub, top, -1, light, db);
                Vec3 in = m.scale(-1);
                spot(out, lens, lip.add(da.scale(r)), ua, top, 0xff9098a8, light, in);
                spot(out, lens, deep.add(da.scale(r * .30)), ua, top + .01, 0xff505868, light, in);
                spot(out, lens, deep.add(db.scale(r * .30)), ub, top + .01, 0xff505868, light, in);
                spot(out, lens, lip.add(db.scale(r)), ub, top, 0xff9098a8, light, in);
            }
        }
    }

    /** As tres laminas de vento da Ventania, em volta do aro. */
    static void blades(VertexConsumer out, Lens lens, Vec3 at, Vec3 axis, double roll, double r, double there, boolean awake) {
        Vec3 n = axis.normalize(), x0 = side(n), y0 = n.cross(x0);
        int color = (int) (235 * Math.clamp(there, 0, 1)) << 24 | (awake ? 0xffe9a8 : 0xd6f4ff);
        for (int i = 0; i < 3; i++) {
            double w = roll * .7 + i * Math.TAU / 3;
            Vec3 d = turn(x0, y0, w), e = n.cross(d), o = at.add(d.scale(r * .7));
            Vec3 a = o.subtract(e.scale(r * .15)), b = o.add(e.scale(r * 1.05));
            Vec3 far = d.scale(r * 1.7 * there).add(e.scale(-r * 1.1 * there));
            spot(out, lens, a, .5, 40 / 64.0, color, LightTexture.FULL_BRIGHT, n);
            spot(out, lens, a.add(far), 1, 40 / 64.0, color, LightTexture.FULL_BRIGHT, n);
            spot(out, lens, b.add(far), 1, 1, color, LightTexture.FULL_BRIGHT, n);
            spot(out, lens, b, .5, 1, color, LightTexture.FULL_BRIGHT, n);
        }
    }

    /** A linha: uma fita fina sempre de frente para quem olha. */
    static void cord(VertexConsumer out, Lens lens, Vec3 eye, Vec3[] path, double half, boolean awake, int light) {
        int color = awake ? 0xffffecb0 : 0xffffffff;
        Vec3 old = null;
        double u = 0;
        for (int i = 0; i + 1 < path.length; i++) {
            Vec3 a = path[i], b = path[i + 1], d = b.subtract(a);
            if (d.lengthSqr() < 1e-7) continue;
            // Longe ela engrossa um pouco, senao some entre os pixels.
            double wide = half * Math.max(1, a.distanceTo(eye) / 7);
            Vec3 s = d.cross(eye.subtract(a));
            s = (s.lengthSqr() < 1e-9 ? side(d.normalize()) : s.normalize()).scale(wide);
            if (old != null && s.dot(old) < 0) s = s.scale(-1);
            Vec3 w = old == null ? s : old, n = eye.subtract(a).normalize();
            double v = u + d.length() * 2;
            spot(out, lens, a.subtract(w), .5 + u % .25, 16 / 64.0, color, light, n);
            spot(out, lens, b.subtract(s), .5 + u % .25 + (v - u) % .25, 16 / 64.0, color, light, n);
            spot(out, lens, b.add(s), .5 + u % .25 + (v - u) % .25, 24 / 64.0, color, light, n);
            spot(out, lens, a.add(w), .5 + u % .25, 24 / 64.0, color, light, n);
            old = s;
            u = v;
        }
    }

    /** Um bastao com o meio em at. */
    static void rod(VertexConsumer out, Lens lens, Vec3 at, Vec3 way, double length, double half, double roll, int light) {
        Vec3 d = way.normalize(), x0 = side(d), y0 = d.cross(x0), a = at.subtract(d.scale(length / 2)), b = at.add(d.scale(length / 2));
        for (int i = 0; i < 4; i++) {
            Vec3 n = turn(x0, y0, roll + i * Math.PI / 2), t = d.cross(n), p = n.add(t).scale(half), q = n.subtract(t).scale(half);
            spot(out, lens, a.add(q), .5, 24 / 64.0, -1, light, n);
            spot(out, lens, b.add(q), 1, 24 / 64.0, -1, light, n);
            spot(out, lens, b.add(p), 1, 32 / 64.0, -1, light, n);
            spot(out, lens, a.add(p), .5, 32 / 64.0, -1, light, n);
        }
        for (int s = 0; s < 2; s++) {
            Vec3 o = s == 0 ? a : b, n = d.scale(s == 0 ? -1 : 1);
            for (int i = 0; i < 4; i++) {
                double w = roll + Math.PI / 4 + i * Math.PI / 2;
                spot(out, lens, o.add(turn(x0, y0, w).scale(half * 1.414)), .51 + (i == 1 || i == 2 ? .03 : 0), (i > 1 ? 30 : 26) / 64.0, -1, light, n);
            }
        }
    }

    /** O caminho da linha, da mao ao yo-yo. bow = para onde o meio dela fica para tras. */
    static Vec3[] line(Vec3 hand, Vec3 to, Vec3 bow) {
        double far = hand.distanceTo(to);
        int n = bow.lengthSqr() < 1e-4 ? 1 : Math.clamp((int) (far * 2.4), 4, 16);
        var out = new Vec3[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            out[i] = hand.lerp(to, t).add(bow.scale(4 * t * (1 - t)));
        }
        return out;
    }

    /** O yo-yo inteiro com a linha. */
    static void draw(MultiBufferSource buffers, Lens lens, Vec3 eye, Vec3 hand, Place p, double roll, double gale, boolean awake, int light) {
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET));
        double r = R * p.size, w = W * p.size;
        caps(out, lens, p.at, p.axis, roll, r, w, awake, false, light);
        rim(out, lens, p.at, p.axis, roll, r, w, awake, light);
        if (hand != null) cord(out, lens, eye, line(hand, p.at, p.bow), .011, awake, Math.max(light, 0x00a000a0));
        if (gale > .02) blades(buffers.getBuffer(RenderType.entityTranslucentEmissive(SHEET)), lens, p.at, p.axis, roll, r, gale, awake);
    }

    // ================================================================ ONDE ELE ESTA

    /** O que um lutador esta fazendo, jogador ou criatura. @param gale a acao comecou na Ventania */
    record Deed(int action, int combo, double start, boolean awake, boolean gale, Vec3 anchor) {}

    /** @param at onde, @param axis o eixo do disco, @param bow a barriga da linha, @param size tamanho, 1 = o da mao */
    record Place(Vec3 at, Vec3 axis, Vec3 bow, double size) {
        Place(Vec3 at, Vec3 axis) { this(at, axis, Vec3.ZERO, 1.25); }
    }

    static Deed deed(Entity e, double now) {
        var k = YoyoClient.state(e);
        if (k != null) return new Deed(k.action(), k.combo(), k.start(), YoyoClient.awake(e), YoyoClient.gale(e), k.anchor());
        return YoyoClient.mobBlow(e, now);
    }

    /** Ate onde da para ir sem atravessar parede. */
    private static Vec3 open(Entity e, Vec3 from, Vec3 to) {
        var hit = MC.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().add(from.subtract(to).normalize().scale(.12));
    }

    /** O yo-yo neste instante de uma acao, ou null quando ele fica perto da mao. Serve tambem para instantes que ja passaram: e dai que sai o rastro. */
    static Place flight(Entity e, Deed k, Vec3 hand, double now, float partial) {
        if (k == null) return null;
        double t = now - k.start;
        if (t < 0) return null;
        Vec3 eye = e.getEyePosition(partial), look = e.getViewVector(partial), s = side(look), up = s.cross(look), chest = eye.add(0, -.35, 0);
        int g = k.gale ? 1 : 0;
        return switch (k.action) {
            case BASIC -> {
                int n = Math.clamp(k.combo, 1, 3);
                double reach = BLOW_REACH[n][g] * .94;
                if (n == 3) {
                    if (t > 12.5) yield null;
                    if (t < 3.2) {
                        // A volta ao mundo: desce, passa por tras, por cima e sai pela frente.
                        double w = Math.PI * 1.5 * (1 - in(t / 3.2));
                        yield new Place(hand.add(look.scale(Math.cos(w) * 1.15)).add(up.scale(Math.sin(w) * 1.15)), s, Vec3.ZERO, 1.25);
                    }
                    double far = t < 9 ? 1.15 + (reach - 1.15) * out((t - 3.2) / 2.5) : reach * (1 - in((t - 9) / 3.5));
                    Vec3 from = hand.lerp(eye, ease((far - 1.15) / 3)), end = open(e, eye, from.add(look.scale(Math.max(.1, far))).add(up.scale(-.15)));
                    double back = ease((t - 10.5) / 2);
                    yield new Place(end.lerp(hand, back), s, up.scale(t > 6 && t < 9 ? .12 * Math.sin(t * 5) : 0), 1.35);
                }
                if (t > 9) yield null;
                int m = n == 2 ? -1 : 1;
                double w = m * (t < 2.4 ? 1.95 - .35 * in(t / 2.4) : t < 5.6 ? 1.6 - 3.1 * (t - 2.4) / 3.2 : -1.5 - .9 * out((t - 5.6) / 3.4));
                double far = t < 2.7 ? reach * (.25 + .75 * ease(t / 2.7)) : t < 5.4 ? reach : reach * (1 - in((t - 5.4) / 3.6)), mine = ease(t / 1.2) * (1 - ease((t - 6.5) / 2.5));
                Vec3 d = turn(look, s, w), at = chest.add(d.scale(far)).add(up.scale(-.25 + .55 * m * Math.sin(w) * .5));
                Vec3 lag = turn(look, s, w + m * .9).scale(far * .28 * Math.min(1, t / 2));
                yield new Place(hand.lerp(open(e, eye, at), mine), up.scale(.8).subtract(look.scale(.55)).add(s.scale(.2 * m)), lag.scale(t > 5.6 ? .4 : 1), 1.35);
            }
            case SLEEP -> new Place(YoyoClient.spot(e, now), look.scale(.45).add(s.scale(.9)), up.scale(.06 * Math.sin(t * 4.1)), 1.35);
            case RETURN -> {
                if (t > 8.5) yield null;
                double u = in(t / 7.5);
                yield new Place(YoyoClient.spot(e, now).lerp(hand, u).add(s.scale(Math.sin(Math.PI * u) * .9)), s, Vec3.ZERO, 1.35);
            }
            case SHIELD -> {
                double r = 1.02 * ease(t / SHIELD_FROM), w = -t * 1.9;
                Vec3 c = helix(eye, look, up, e == MC.player && SkillEffects.firstPerson());
                yield new Place(hand.lerp(c.add(turn(s, up, w).scale(r)), ease(t / 3)), look, turn(s, up, w + 1.2).scale(.12), 1.25);
            }
            case GUST -> {
                if (t > 6) yield null;
                Vec3 c = helix(eye, look, up, e == MC.player && SkillEffects.firstPerson());
                yield new Place(c.add(turn(s, up, -t * 1.5).scale(1.02 + (k.awake ? 1.4 * Math.sin(Math.PI * Math.min(1, t / 6)) : 0))).lerp(hand, in(t / 6)), look, Vec3.ZERO, 1.25);
            }
            case WALK -> {
                Vec3 spot = YoyoClient.spot(e, now).add(0, k.awake ? .62 : R * 1.3, 0), way = YoyoClient.heading(e);
                double u = in(t / WALK_FROM);
                yield new Place(t < WALK_FROM ? hand.lerp(spot, u).add(look.scale(.5 * Math.sin(Math.PI * u))) : spot, side(way), new Vec3(0, -.25 * u, 0), 1.3);
            }
            case UP -> {
                Vec3 spot = YoyoClient.spot(e, now).add(0, R * 1.3, 0);
                if (t > 15) yield null;
                double rise = 5.4 * out((t - UP_AT) / 3.5), home = ease((t - 8) / 6.5);
                yield new Place(spot.add(0, rise, 0).lerp(hand, home).add(0, 2.2 * Math.sin(Math.PI * home), 0), s, up.scale(-.3 * (1 - home) * ease((t - 4) / 2)), 1.35);
            }
            case LASSO -> {
                if (t < THROW_AT) {
                    Vec3 c = eye.add(0, .85, 0).add(look.scale(.15));
                    double r = .35 + .85 * ease(t / 4);
                    yield new Place(hand.lerp(c.add(polar(t * 1.35, r, .1)), ease(t / 2)), new Vec3(.2, 1, 0), polar(t * 1.35 - 1, .2, 0), 1.25);
                }
                Vec3 end = YoyoClient.thrown(e, eye.add(look.scale(LASSO_REACH[k.awake ? 1 : 0])));
                double u = (t - THROW_AT) / LASSO_TICKS, home = in((u - 1) / .9);
                if (home >= 1) yield null;
                yield new Place(hand.lerp(end, Math.min(1, u)).lerp(hand, home), look, up.scale(.3 * Math.sin(u * 9) * (1 - Math.min(1, u))), 1.35);
            }
            case HELD, HURL -> {
                Entity first = null;
                for (int id : YoyoClient.caught(e)) if (MC.level.getEntity(id) instanceof LivingEntity x) { first = x; break; }
                double home = k.action == HURL ? in((t - HURL_AT - 1) / 6) : 0;
                if (first == null || home >= 1) yield null;
                Vec3 c = first.getPosition(partial).add(0, first.getBbHeight() * .55, 0);
                double r = first.getBbWidth() * .5 + .28, w = now * .9;
                yield new Place(c.add(polar(w, r, .25 * Math.sin(now * .35))).lerp(hand, home), Pen.UP, new Vec3(0, -.03 * c.distanceTo(hand) * (1 - home), 0), 1.25);
            }
            case MOON -> {
                if (t < 12) yield new Place(t < 3 ? hand.add(0, -.5 * ease(t / 3), 0) : hand.add(0, -.5, 0).lerp(hand.add(look.x * 2, 32, look.z * 2), in((t - 3) / 8)), look, Vec3.ZERO, 1.25 + 1.6 * in((t - 3) / 8));
                if (t < MOON_BURST) yield null;
                double home = ease((t - MOON_BURST) / 9);
                if (home >= 1) yield null;
                Vec3 spot = YoyoClient.moon(e);
                yield spot == null ? null : new Place(spot.add(0, 1.6, 0).lerp(hand, home).add(0, 3.4 * Math.sin(Math.PI * home), 0), s, Vec3.ZERO, 3 - 1.7 * home);
            }
            case STORM -> {
                double home = ease((t - STORM_END - 3) / 7);
                if (home >= 1) yield null;
                double rise = ease((t - STORM_FROM) / (STORM_END - STORM_FROM)), r = .7 + 4.1 * ease((t - 4) / 8) * (1 - .55 * ease((t - STORM_END) / 3)), w = stormTurn(t);
                Vec3 feet = e.getPosition(partial);
                double lap = (w / Math.TAU) % 1;
                yield new Place(feet.add(polar(w, r, .5 + 1.1 * rise + .9 * lap * ease((t - 8) / 4) + 2.2 * ease((t - STORM_END) / 3))).lerp(hand, home), new Vec3(.1, 1, .1), polar(w - .9, r * .16, 0), 1.6);
            }
            case GRIFFIN -> t < 3 ? null : t < 12 ? new Place(hand.lerp(hand.add(0, 26, 0), in((t - 3) / 9)), look, Vec3.ZERO, 1.25) : null;
            case RIDE -> {
                double r = .75 * ease(t / 8);
                yield new Place(hand.add(0, .25, 0).add(polar(now * .95, r, .12 * Math.sin(now * .5))), new Vec3(.15, 1, .1), Vec3.ZERO, 1.25);
            }
            case HOOKED -> {
                double u = Math.clamp(t / Math.max(1, k.combo), 0, 1);
                Vec3 to = k.anchor;
                if (to.equals(Vec3.ZERO)) yield null;
                double w = now * .8;
                // Enrola na barra e fica rodando em volta dela.
                yield u < 1 ? new Place(hand.lerp(to, out(u)), s, up.scale(.5 * Math.sin(u * 8) * (1 - u)), 1.25) : new Place(to.add(0, .17 * Math.cos(w), 0).add(s.scale(.17 * Math.sin(w))), look, Vec3.ZERO, 1.1);
            }
            default -> null;
        };
    }

    /** O meio da helice. Em primeira pessoa fica um pouco mais longe, para caber na tela. */
    static Vec3 helix(Vec3 eye, Vec3 look, Vec3 up, boolean own) { return eye.add(look.scale(own ? 2.0 : 1.45)).add(up.scale(own ? -.12 : -.30)); }

    /** Quanto ele ja girou na tecla 6: comeca devagar e acelera. */
    static double stormTurn(double t) { return .035 * t * t * (t < 12 ? 1 : 0) + (t >= 12 ? .035 * 144 + .84 * (t - 12) : 0); }

    /** As brincadeiras das cenas. age em ticks. Devolve null quando o yo-yo esta na mao. */
    private static Place trick(Entity e, StyleState s, Vec3 hand, double now, float partial) {
        double t = now - s.phaseStart();
        Vec3 look = flat(e.getViewVector(partial)), x = side(look);
        if (s.phase().equals(StyleService.AWAKENING)) {
            double hit = timing("enter_mode_full").impact() * 20;
            Vec3 feet = e.getPosition(partial);
            if (t < 8 || t > hit + 16) return null;
            if (t < hit) {
                // Da voltas nele cada vez mais rapido, fechando o casulo.
                double u = (t - 8) / (hit - 8), w = 3 * u * 6 + 22 * u * u * u;
                return new Place(hand.lerp(feet.add(polar(w, 1.15 - .25 * u, .15 + 1.9 * (.5 - .5 * Math.cos(u * 15)))), ease((t - 8) / 5)), new Vec3(.2, 1, 0), polar(w - .8, .25, 0), 1.3);
            }
            double k = (t - hit) / 16;
            return new Place(hand.lerp(hand.add(0, 6, 0), Math.sin(Math.PI * out(k))), look, Vec3.ZERO, 1.5);
        }
        boolean simple = s.phase().equals(StyleService.SIMPLE_DRAWING), again = s.phase().equals("UPGRADING");
        if (!simple && !again && !s.phase().equals("DRAWING")) return null;
        if (simple) {
            if (t < 7 || t > 14) return null;
            return new Place(hand.add(0, -.95 * Math.sin(Math.PI * Math.pow((t - 7) / 7, .8)), 0), look, Vec3.ZERO, 1.1);
        }
        double throwAt = again ? 3 : 18, world = again ? 13 : 37, home = again ? 23 : 48;
        if (t < throwAt || t > home) return null;
        if (t < world) {
            // Cai, dorme, e balanca de um lado para o outro: o berco.
            double down = out((t - throwAt) / 4), rock = Math.sin((t - throwAt - 5) * (again ? .55 : .42)) * .55 * ease((t - throwAt - 5) / 4);
            return new Place(hand.add(turn(new Vec3(0, -1, 0), x, rock).scale(.92 * down)), look, Vec3.ZERO, 1.1);
        }
        // A volta ao mundo, e a linha encolhe na chegada.
        double u = (t - world) / (home - world), w = -Math.PI / 2 - Math.TAU * 1.25 * ease(u);
        return new Place(hand.add(turn(look, Pen.UP, w).scale(1.05 * (1 - in((u - .8) / .2)))), x, Vec3.ZERO, 1.2);
    }

    // ================================================================ PERTO DA MAO

    /** Quanto de linha esta solta, de 0 a 1: solta, cai acelerando, dorme, e um puxao traz de volta. */
    private static double slack(double now, boolean calm) {
        if (!calm) return .55;
        double u = now % LAP / LAP;
        return u < .30 ? 0 : u < .42 ? in((u - .30) / .12) : u < .68 ? 1 - .05 * Math.sin((u - .42) * 60) * (1 - (u - .42) / .26) : 1 - out((u - .68) / .16);
    }

    /** O pendulo: quem anda deixa o yo-yo para tras, quem para ve ele passar e voltar. */
    private static Vec3 hang(int id, Vec3 hand, double length, double now) {
        var s = SWINGS.computeIfAbsent(id, x -> new Swing());
        if (s.at == null || now - s.time > 20 || now < s.time || s.at.distanceTo(hand) > 6) {
            s.at = hand.add(0, -length, 0);
            s.v = Vec3.ZERO;
            s.time = now;
        }
        double left = Math.min(3, now - s.time);
        s.time = now;
        while (left > 1e-4) {
            double dt = Math.min(.25, left);
            left -= dt;
            s.v = s.v.add(0, -.055 * dt, 0).scale(Math.pow(.90, dt));
            Vec3 next = s.at.add(s.v.scale(dt)), out = next.subtract(hand);
            double far = out.length();
            if (far > length) {
                Vec3 fix = hand.add(out.scale(length / Math.max(1e-4, far)));
                s.v = s.v.add(fix.subtract(next).scale(.55 / dt)).scale(.995);
                if (s.v.length() > 1.5) s.v = s.v.normalize().scale(1.5);
                next = fix;
            }
            s.at = next;
        }
        return s.at;
    }

    /** O yo-yo parado: a mao, o pendulo e para onde ele mostra a tampa. */
    private static Place near(Entity e, Deed k, Vec3 hand, double now, float partial, boolean own) {
        boolean calm = (k == null || k.action == 0) && e.getDeltaMovement().horizontalDistance() < .03 && e.onGround();
        double length = (own ? .46 : .80) * slack(now, calm);
        Vec3 look = flat(e.getViewVector(partial)), x = side(look), axis = look.scale(.85).add(x.scale(own ? .25 : .5));
        // Na palma: um pouco para fora dos dedos, para aparecer.
        Vec3 palm = own ? hand.add(0, .015, 0) : hand.add(look.scale(.05)).add(0, -.10, 0);
        if (length < .05) {
            SWINGS.remove(e.getId());
            return new Place(palm, axis, Vec3.ZERO, own ? .8 : 1);
        }
        return new Place(hang(e.getId(), palm, length, now), axis, Vec3.ZERO, own ? .8 : 1);
    }

    private static double roll(Entity e, Deed k, double now) {
        boolean busy = k != null && k.action != 0;
        double u = now % LAP / LAP;
        return busy || u > .30 && u < .9 ? now * 1.7 : now * .12;
    }

    private static double gale(Entity e, double now) {
        var k = YoyoClient.state(e);
        return k == null ? 0 : ease((k.spin(now) - GALE + 6) / 12);
    }

    // ---------------------------------------------------------------- a mao

    private static void note(Entity e, int side, Vec3 at, boolean own, double now) { GRIPS.computeIfAbsent(e.getId(), x -> new Grip[2])[side] = new Grip(at, own, now); }

    /** A mao no mundo. side 0 = direita, 1 = esquerda. Sem desenho recente, um ponto perto do ombro. */
    static Vec3 hand(Entity e, int side, double now, float partial) {
        var all = GRIPS.get(e.getId());
        var g = all == null ? null : all[side];
        boolean own = e == MC.player && SkillEffects.firstPerson();
        if (g == null || Math.abs(now - g.time) > 3 || g.own != own) {
            Vec3 look = flat(e.getViewVector(partial));
            return e.getPosition(partial).add(0, e.getBbHeight() * .68, 0).add(side(look).scale(side == 0 ? .36 : -.36)).add(look.scale(.4));
        }
        if (!g.own) return g.at;
        var c = MC.gameRenderer.getMainCamera();
        return c.getPosition().add(new Vec3(c.getLeftVector()).scale(-g.at.x)).add(new Vec3(c.getUpVector()).scale(g.at.y)).add(new Vec3(c.getLookVector()).scale(g.at.z));
    }

    /** As armas estao na mao? Nas entradas e saidas quem diz e o relogio do clipe. */
    private static boolean drawn(StyleState s, double now) {
        if (s.phase().equals("OFF")) return false;
        String clip = s.phase().equals("ACTIVE") ? null : EnxadaAnimationTiming.transition(s.phase(), s.mode());
        var time = clip == null ? null : Yoyo.timing(clip);
        double t = (now - s.phaseStart()) / 20;
        return time == null || (time.sheath() >= 0 ? t < time.sheath() : time.draw() < 0 || t >= time.draw());
    }

    /** Onde ele esta se estiver longe da mao, com a linha e tudo. null = perto. */
    static Place away(Entity e, double now, float partial) {
        Vec3 hand = hand(e, 0, now, partial);
        var s = AnimationRenderer.STATES.get(e.getUUID());
        if (s != null && s.style() == StyleId.YOYO && !s.phase().equals("ACTIVE")) return s.phase().equals("OFF") || !drawn(s, now) ? null : trick(e, s, hand, now, partial);
        return flight(e, deed(e, now), hand, now, partial);
    }

    private static boolean sticks(Entity e) {
        var k = YoyoClient.state(e);
        // Pendurado, quem esta na mao e a linha.
        return k != null && k.sticks() && k.action() != HOOKED;
    }

    /** O bastao acabou de sair da mao e o outro ainda nao chegou. */
    private static boolean thrown(Deed k, double now) { return k != null && k.action == PLANT && now - k.start >= PLANT_AT && now - k.start < 6; }

    private static Matrix4f bone(PlayerModel<?> m, AbstractClientPlayer p, Pose frame, boolean left) {
        var pose = new PoseStack();
        (left ? m.leftArm : m.rightArm).translateAndRotate(pose);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.translate(SwordModel.slimHandOffset(p, left) / 16, 0, 0);
        return new Matrix4f(pose.last().pose()).mul(YoyoAnimation.inside(frame, left ? "left_item" : "right_item", left ? "left_arm" : "right_arm"));
    }

    private static Vec3 point(Matrix4f m, double x, double y, double z) {
        var v = m.transformPosition(new Vector3f((float) x, (float) y, (float) z));
        return new Vec3(v.x, v.y, v.z);
    }

    static void player(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, PlayerModel<?> m, StyleState s, float partial) {
        if (s.swords().size() != 1) return;
        double now = p.level().getGameTime() + (double) partial;
        boolean drawn = drawn(s, now), awake = s.mode() == StyleMode.AWAKENED;
        Pose frame = s.phase().equals("OFF") ? YoyoAnimation.rest() : YoyoAnimation.drawn(p);
        if (frame == null) return;
        var base = new Matrix4f(pose.last().pose());
        // Na tela do inventario o boneco e dezenas de vezes maior: la nao ha mundo nem pendulo.
        boolean shown = base.transformDirection(new Vector3f(1, 0, 0)).length() > 3;
        Vec3 eye = shown ? Vec3.ZERO : MC.gameRenderer.getMainCamera().getPosition();
        var right = bone(m, p, frame, false);
        Vec3 hand = eye.add(point(new Matrix4f(base).mul(right), 0, 0, 0));
        if (!shown) {
            note(p, 0, hand, false, now);
            note(p, 1, eye.add(point(new Matrix4f(base).mul(bone(m, p, frame, true)), 0, 0, 0)), false, now);
        }
        Lens local = w -> point(base, w.x, w.y, w.z);
        boolean sticks = drawn && sticks(p);
        var k = deed(p, now);
        if (!drawn || sticks && away(p, now, partial) == null) {
            // Preso no cinto, do lado esquerdo.
            var hip = new PoseStack();
            m.body.translateAndRotate(hip);
            Vec3 at = point(hip.last().pose(), 4.9 / 16, 11.2 / 16, -1.4 / 16), out = point(hip.last().pose(), 1, .55, -.35).subtract(point(hip.last().pose(), 0, .55, 0));
            draw(buffers, local, Vec3.ZERO, null, new Place(at, out, Vec3.ZERO, .78), .4, 0, awake, light);
        }
        if (!drawn) return;
        if (sticks && !thrown(k, now)) {
            double spin = k != null && k.action == SWAP ? (1 - ease((now - k.start) / 8)) * 12 : 0, grow = k != null && k.action == PLANT ? ease((now - k.start - 6) / 2) + (now - k.start < PLANT_AT ? 1 : 0) : 1;
            Vec3 o = point(right, 0, 0, 0), a = point(right, 0, Math.sin(spin), -Math.cos(spin)).subtract(o);
            rod(buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET)), local, o, a, BAR_LENGTH * .8 * grow, .038, .4, light);
        }
        if (sticks) return;
        if (shown) {
            Vec3 o = point(right, 0, 0, 0);
            draw(buffers, local, new Vec3(0, 0, -50), o, new Place(o.add(0, .42, 0), new Vec3(.4, 0, 1), Vec3.ZERO, 1), .5, 0, awake, light);
            return;
        }
        if (away(p, now, partial) != null) return;
        Vec3 from = eye;
        draw(buffers, w -> w.subtract(from), eye, hand, near(p, k, hand, now, partial, false), roll(p, k, now), gale(p, now), awake, light);
    }

    /** O yo-yo em primeira pessoa. As matrizes dizem onde estao os bracos. */
    static void hands(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p, StyleState s, Pose frame, Matrix4f right, Matrix4f left, float partial) {
        if (s.swords().size() != 1) return;
        double now = p.level().getGameTime() + (double) partial;
        boolean awake = s.mode() == StyleMode.AWAKENED;
        var camera = MC.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition(), ahead = new Vec3(camera.getLookVector()), up = new Vec3(camera.getUpVector()), across = new Vec3(camera.getLeftVector()).scale(-1);
        // A mao e desenhada com uma lente de 70 graus, o mundo com a do jogador. Isto poe a linha na mao nas duas.
        double lens = Math.tan(Math.toRadians(MC.options.fov().get() / 2.0)) / Math.tan(Math.toRadians(35));
        var base = new Matrix4f(pose.last().pose());
        Matrix4f fist = null;
        for (int hand = 0; hand < 2; hand++) {
            var arm = hand == 0 ? right : left;
            if (arm == null) continue;
            var at = new Matrix4f(base).mul(new Matrix4f(arm).translate(SwordModel.slimHandOffset(p, hand == 1) / 16, 0, 0).mul(YoyoAnimation.inside(frame, hand == 0 ? "right_item" : "left_item", hand == 0 ? "right_arm" : "left_arm")));
            if (hand == 0) fist = at;
            Vec3 w = point(at, 0, 0, 0);
            note(p, hand, new Vec3(w.dot(across) * lens, w.dot(up) * lens, w.dot(ahead)), true, now);
        }
        if (fist == null || !drawn(s, now)) return;
        var k = deed(p, now);
        if (sticks(p)) {
            if (thrown(k, now)) return;
            var at = fist;
            double spin = k != null && k.action == SWAP ? (1 - ease((now - k.start) / 8)) * 12 : 0;
            Vec3 o = point(at, 0, 0, 0), a = point(at, 0, Math.sin(spin), -Math.cos(spin)).subtract(o);
            rod(buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET)), w -> w, o, a, BAR_LENGTH * .62, .032, .4, light);
            return;
        }
        if (away(p, now, partial) != null) return;
        Vec3 hand = hand(p, 0, now, partial);
        draw(buffers, w -> {
            Vec3 r = w.subtract(eye);
            return across.scale(r.dot(across) / lens).add(up.scale(r.dot(up) / lens)).add(ahead.scale(r.dot(ahead)));
        }, eye, hand, near(p, k, hand, now, partial, true), roll(p, k, now), gale(p, now), awake, light);
    }

    /** O yo-yo na mao de uma criatura. */
    static void mob(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity actor, ModelPart[] parts, Pose frame, ItemStack stack) {
        float partial = MC.getTimer().getGameTimeDeltaPartialTick(false);
        double now = actor.level().getGameTime() + (double) partial;
        Vec3 eye = MC.gameRenderer.getMainCamera().getPosition();
        var at = new PoseStack();
        parts[2].translateAndRotate(at);
        at.mulPose(Axis.ZP.rotationDegrees(180));
        Vec3 hand = eye.add(point(new Matrix4f(pose.last().pose()).mul(new Matrix4f(at.last().pose()).mul(YoyoAnimation.inside(frame, "right_item", "right_arm"))), 0, 0, 0));
        note(actor, 0, hand, false, now);
        if (away(actor, now, partial) != null) return;
        draw(buffers, w -> w.subtract(eye), eye, hand, near(actor, null, hand, now, partial, false), now * 1.2, 0, false, light);
    }

    /** O rastro: onde ele estava, do mais antigo ao mais novo. */
    static Vec3[] trail(Entity e, double now, float partial, double back, int count) {
        var k = deed(e, now);
        Vec3 hand = hand(e, 0, now, partial);
        var out = new Vec3[count + 1];
        for (int i = 0; i <= count; i++) {
            var p = flight(e, k, hand, now - back * (1 - (double) i / count), partial);
            out[i] = p == null ? null : p.at;
        }
        return out;
    }
}
