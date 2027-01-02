package fightingarts.client;

import com.mojang.math.Axis;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.client.PaperStage.Board;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Yoyo.*;
import static fightingarts.client.fx.Pen.ease;
import static fightingarts.client.fx.Pen.in;
import static fightingarts.client.fx.Pen.out;
import static fightingarts.client.fx.Pen.polar;
import static fightingarts.client.fx.Pen.side;

/** O que e solido no mundo: o yo-yo longe da mao, as barras, a lua da tecla 5, o grifo e o filhote. Pega a luz do lugar e entra atras das coisas. */
final class YoyoStage {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final int WIND = 0xbfe8ff;

    /** O voo de um grifo: para onde ele olha, quanto tomba e em que ponto da batida esta. */
    private static final class Flight {
        double yaw, roll, pitch, beat, time = -99, power = 1;
    }

    /** Uma barra que se soltou e cai rodando. */
    record Loose(Vec3 at, Vec3 way, double born, boolean spins) {}

    /** O grifo que ja deixou o dono no chao e vai embora. */
    record Parting(Vec3 at, double yaw, double born, boolean awake) {}

    private static final Map<Integer, Flight> FLIGHTS = new HashMap<>();
    static final List<Loose> LOOSE = new ArrayList<>();
    static final List<Parting> PARTING = new ArrayList<>();

    private YoyoStage() {}

    static void install() { PaperStage.add(YoyoStage::paint); }

    static void forget() {
        FLIGHTS.clear();
        LOOSE.clear();
        PARTING.clear();
    }

    private static void paint(Board b) {
        for (var p : MC.level.players()) {
            var s = AnimationRenderer.STATES.get(p.getUUID());
            for (var bar : YoyoClient.bars(p.getUUID())) if (!b.far(bar.at(), 96)) bar(b, p, bar);
            if (s == null || s.style() != StyleId.YOYO || s.phase().equals("OFF") || b.far(p.position(), 96)) continue;
            boolean awake = s.mode() == StyleMode.AWAKENED;
            if (!p.isInvisibleTo(MC.player)) toy(b, p, awake);
            if (!s.phase().equals("ACTIVE")) continue;
            var k = YoyoModel.deed(p, b.now());
            if (k == null) continue;
            double t = b.now() - k.start();
            switch (k.action()) {
                case MOON -> moon(b, p, t);
                case WALK, UP -> { if (awake) cub(b, p, k.action() == UP, t); }
                case GRIFFIN -> arrive(b, p, t);
                case RIDE, PLUNGE -> ride(b, p, k, t);
                default -> FLIGHTS.remove(p.getId());
            }
        }
        for (var e : YoyoClient.fighters()) if (e.isAlive() && !b.far(e.position(), 64)) toy(b, e, false);
        LOOSE.removeIf(l -> b.now() - l.born > 22);
        for (var l : LOOSE) {
            double t = b.now() - l.born;
            var d = l.way.yRot((float) (t * .2)).lerp(side(l.way), .5 + .5 * Math.sin(t * (l.spins ? 1.1 : .5)));
            Vec3 at = l.at.add(l.way.scale(.35 + .07 * t)).add(0, .16 * t - .025 * t * t, 0);
            YoyoModel.rod(b.buffers().getBuffer(RenderType.entityCutoutNoCull(YoyoModel.SHEET)), w -> w.subtract(b.eye()), at, d, BAR_LENGTH, .05 * (1 - ease((t - 16) / 6)), t * .3, PaperStage.light(at));
        }
        PARTING.removeIf(x -> b.now() - x.born > 30);
        for (var x : PARTING) part(b, x);
    }

    // ---------------------------------------------------------------- o yo-yo longe

    private static void toy(Board b, LivingEntity e, boolean awake) {
        var place = YoyoModel.away(e, b.now(), b.partial());
        if (place == null || e == MC.player && SkillEffects.firstPerson() && place.at().distanceToSqr(b.eye()) < .8) return;
        Vec3 hand = YoyoModel.hand(e, 0, b.now(), b.partial());
        var k = YoyoClient.state(e);
        double gale = k == null ? 0 : ease((k.spin(b.now()) - GALE + 6) / 12);
        var deed = YoyoModel.deed(e, b.now());
        if (deed != null && deed.action() == MOON) gale = 0;
        YoyoModel.draw(b.buffers(), w -> w.subtract(b.eye()), b.eye(), hand, place, b.now() * 1.9, gale, awake, PaperStage.light(place.at()));
        if (deed == null) return;
        // Cada um no laco tem a sua volta de linha, e uma linha vai de um para o outro.
        if (deed.action() != HELD && deed.action() != HURL) return;
        double home = deed.action() == HURL ? in((b.now() - deed.start() - HURL_AT - 1) / 6) : 0;
        Vec3 last = null;
        var out = b.buffers().getBuffer(RenderType.entityCutoutNoCull(YoyoModel.SHEET));
        for (int id : YoyoClient.caught(e)) {
            if (!(MC.level.getEntity(id) instanceof LivingEntity x) || home > .15) continue;
            Vec3 c = x.getPosition(b.partial());
            double r = x.getBbWidth() * .62 + .04, tall = x.getBbHeight();
            var coil = new Vec3[41];
            for (int i = 0; i <= 40; i++) {
                double u = i / 40.0;
                coil[i] = c.add(polar(u * Math.TAU * 4 + b.now() * .08, r * (1 + .04 * Math.sin(b.now() * .9 + i)), tall * (.22 + .5 * u)));
            }
            YoyoModel.cord(out, w -> w.subtract(b.eye()), b.eye(), coil, .016, awake, LightTexture.FULL_BRIGHT);
            if (last != null) YoyoModel.cord(out, w -> w.subtract(b.eye()), b.eye(), YoyoModel.line(last, coil[20], new Vec3(0, -.05 * last.distanceTo(coil[20]), 0)), .014, awake, LightTexture.FULL_BRIGHT);
            last = coil[20];
        }
    }

    // ---------------------------------------------------------------- as barras

    private static void bar(Board b, Entity owner, fightingarts.Yoyo.Bar bar) {
        double t = b.now() - bar.lands();
        var out = b.buffers().getBuffer(RenderType.entityCutoutNoCull(YoyoModel.SHEET));
        if (t < 0) {
            double whole = bar.lands() - bar.born(), u = Math.clamp(1 + t / Math.max(.5, whole), 0, 1);
            Vec3 at = bar.from().lerp(bar.at(), u), way = bar.at().subtract(bar.from()).normalize();
            // Saindo da mao ela passa colada na camera e taparia a tela.
            if (owner == MC.player && SkillEffects.firstPerson() && at.distanceToSqr(b.eye()) < 2.6) return;
            // Voa rodando e endireita na hora de cravar.
            double spin = (1 - u) * whole * 1.1;
            Vec3 d = way.scale(Math.cos(spin)).add(side(way).cross(way).scale(Math.sin(spin)));
            YoyoModel.rod(out, w -> w.subtract(b.eye()), at, d, BAR_LENGTH * .9, .045, .4, PaperStage.light(at));
            return;
        }
        Vec3 way = bar.way(), across = side(way), over = way.cross(across);
        // Treme quando crava e verga para quem esta pendurado.
        double shake = .30 * Math.exp(-t / 3.2) * Math.sin(t * 2.4);
        Vec3 d = way.add(over.scale(shake));
        var k = YoyoClient.state(owner);
        if (k != null && k.action() == HOOKED && k.anchor().distanceToSqr(bar.tip()) < .01 && b.now() - k.start() >= k.combo()) {
            Vec3 pull = YoyoModel.hand(owner, 0, b.now(), b.partial()).subtract(bar.tip()).normalize();
            d = d.add(pull.scale(.10)).normalize();
        }
        d = d.normalize();
        YoyoModel.rod(out, w -> w.subtract(b.eye()), bar.at().add(d.scale(BAR_LENGTH / 2 - .12)), d, BAR_LENGTH + .1, .055, .785, PaperStage.light(bar.tip()));
    }

    // ---------------------------------------------------------------- a lua

    private static void moon(Board b, Entity p, double t) {
        Vec3 spot = YoyoClient.moon(p);
        if (spot == null || t < MOON_DROP - 6 || t > MOON_BURST + 1) return;
        double fall = in((t - (MOON_DROP - 6)) / (MOON_AT - MOON_DROP + 6)), grind = Math.max(0, t - MOON_AT), grow = .35 + .65 * ease((t - MOON_DROP + 6) / 7), r = 2.9 * grow * (1 + .06 * Math.exp(-grind / 3) * Math.sin(grind * 2));
        // Amassa quando bate no chao e volta: o peso dela.
        double dip = .5 * Math.exp(-grind / 2.5) * Math.cos(grind * 1.3) * (t > MOON_AT ? 1 : 0), swell = ease((t - MOON_BURST + 6) / 6) * .12 * Math.sin(t * 5);
        Vec3 from = p.getPosition(b.partial()), back = from.subtract(spot).multiply(1, 0, 1), face = back.lengthSqr() < .2 ? p.getLookAngle().multiply(-1, 0, -1) : back;
        Vec3 axis = face.normalize().yRot((float) (.35 + .25 * Math.sin(t * .16))), at = spot.add(0, r * .90 - dip + 38 * (1 - fall), 0);
        double turn = t < MOON_AT ? t * .3 : MOON_AT * .3 + grind * (.55 + .02 * grind);
        var caps = b.buffers().getBuffer(RenderType.entityCutoutNoCull(YoyoModel.MOON_SHEET));
        YoyoModel.caps(caps, w -> w.subtract(b.eye()), at, axis, turn, r * (1 + swell), r * .42, true, true, LightTexture.FULL_BRIGHT);
        var rest = b.buffers().getBuffer(RenderType.entityCutoutNoCull(YoyoModel.SHEET));
        YoyoModel.rim(rest, w -> w.subtract(b.eye()), at, axis, turn, r * (1 + swell), r * .42, true, LightTexture.FULL_BRIGHT);
        // A linha continua na mao dele: e ele quem segura a lua.
        Vec3 hand = YoyoModel.hand(p, 0, b.now(), b.partial());
        YoyoModel.cord(rest, w -> w.subtract(b.eye()), b.eye(), YoyoModel.line(hand, at, new Vec3(0, t < MOON_AT ? 1.5 : .25 * Math.sin(t * 3), 0)), .03, true, LightTexture.FULL_BRIGHT);
    }

    // ---------------------------------------------------------------- o grifo

    static double beat(Entity p) { return flight(p).beat; }

    static double yaw(Entity p) { return flight(p).yaw; }

    static double pitch(Entity p) { return flight(p).pitch; }

    static double roll(Entity p) { return flight(p).roll; }

    static double bank(Entity p) { return Math.clamp(flight(p).roll / 40, -1, 1); }

    private static Flight flight(Entity p) { return FLIGHTS.computeIfAbsent(p.getId(), x -> new Flight()); }

    /** Poe a origem dele num lugar, virado e tombado. size 1 = o de montar. */
    private static void place(Board b, Vec3 at, double yaw, double pitch, double roll, double size) {
        b.at(at, yaw);
        b.pose().mulPose(Axis.XP.rotationDegrees((float) pitch));
        b.pose().mulPose(Axis.ZP.rotationDegrees((float) roll));
        b.pose().scale((float) size, (float) size, (float) size);
    }

    /** O caminho da chegada: aparece alto na frente, da meia volta por fora e entra por baixo dele. u de 0 a 1. */
    static Vec3 approach(Vec3 seat, double heading, double u) {
        double w = Math.toRadians(heading + 20 + 160 * ease(u / .72)), r = 19 * (1 - ease((u - .12) / .88)), h = 15 * (1 - ease(u / .86)) - 1.5 * Math.sin(Math.PI * Math.clamp((u - .6) / .4, 0, 1));
        return seat.add(-Math.sin(w) * r, h, Math.cos(w) * r);
    }

    private static Vec3 seat(Entity p, float partial) { return p.getPosition(partial).add(0, .70, 0); }

    private static void arrive(Board b, Entity p, double t) {
        double u = (t - 7) / (MOUNT_AT - 7.0);
        if (u <= 0) return;
        u = Math.min(1, u);
        var f = flight(p);
        double heading = p.getViewYRot(b.partial());
        Vec3 seat = seat(p, b.partial()), at = approach(seat, heading, u), next = approach(seat, heading, Math.min(1, u + .03)), way = next.subtract(at);
        double yaw = u > .95 || way.horizontalDistance() < .02 ? heading : Math.toDegrees(Math.atan2(-way.x, way.z)), pitch = u > .95 ? 6 : Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
        yaw = heading + Mth.wrapDegrees(yaw - heading) * (1 - ease((u - .86) / .14));
        f.yaw = yaw;
        f.pitch = pitch;
        f.time = b.now();
        f.beat = t * .62;
        double spread = ease((u - .72) / .25);
        place(b, at, yaw, pitch * .8, -34 * Math.sin(Math.PI * Math.min(1, u * 1.3)) * (1 - spread), 1);
        YoyoGriffin.draw(b.pose(), b.buffers(), PaperStage.light(at), YoyoGriffin.dive(t * .4).mix(YoyoGriffin.fly(f.beat, 1, 0), .35 + .65 * spread), ease(u / .25), .55);
        b.pop();
    }

    private static void ride(Board b, AbstractClientPlayer p, YoyoModel.Deed k, double t) {
        var f = flight(p);
        float partial = b.partial();
        double dt = Math.clamp(b.now() - f.time, 0, 3);
        f.time = b.now();
        boolean dive = k.action() == PLUNGE;
        double heading = dive && k.anchor().horizontalDistance() > .05 ? Math.toDegrees(Math.atan2(-k.anchor().x, k.anchor().z)) : p.getViewYRot(partial);
        double climb = p.getDeltaMovement().y, swing = Mth.wrapDegrees(heading - f.yaw), ease = 1 - Math.pow(.72, dt);
        f.yaw += swing * ease;
        f.roll += (Math.clamp(-swing * 1.6, -46, 46) - f.roll) * (1 - Math.pow(.80, dt));
        double pitch = dive ? Math.toDegrees(Math.atan2(k.anchor().y, k.anchor().horizontalDistance())) : Math.clamp(-p.getViewXRot(partial) * .75, -52, 48);
        f.pitch += (pitch - f.pitch) * (1 - Math.pow(dive ? .5 : .78, dt));
        // Sobe batendo, desce planando.
        f.power += (Math.clamp(.62 + climb * 1.1, .14, 1) - f.power) * (1 - Math.pow(.86, dt));
        f.beat += dt * (.30 + .30 * f.power);
        boolean own = p == MC.player && SkillEffects.firstPerson();
        Vec3 at = seat(p, partial).add(0, .05 * Math.cos(f.beat) * f.power - (own ? .22 : 0), 0);
        place(b, at, f.yaw, f.pitch, f.roll, 1);
        var stance = YoyoGriffin.fly(f.beat, f.power, Math.clamp(f.roll / 40, -1, 1));
        if (!dive && t < 9) stance = YoyoGriffin.rear(t * .3).mix(stance, ease(t / 9));
        if (dive) stance = stance.mix(YoyoGriffin.dive(t * .5), ease(t / 4));
        YoyoGriffin.draw(b.pose(), b.buffers(), PaperStage.light(at), stance, 1, dive ? 1 : .5);
        b.pop();
    }

    /** Depois do mergulho ele empina, grita e se desfaz em vento. */
    private static void part(Board b, Parting x) {
        double t = b.now() - x.born, gone = ease((t - 16) / 12), up = ease(t / 5);
        Vec3 ahead = Vec3.directionFromRotation(0, (float) x.yaw);
        Vec3 at = x.at.add(ahead.scale(-1.5 * up)).add(0, .70 + .86 * up + 2.4 * gone * gone, 0);
        place(b, at, x.yaw, 10 * up, 0, 1 + .15 * gone);
        YoyoGriffin.draw(b.pose(), b.buffers(), PaperStage.light(at), YoyoGriffin.dive(0).mix(YoyoGriffin.rear(t * .32), out(t / 6)), 1 - gone, 1);
        b.pop();
    }

    /** O filhote da tecla 2: corre na frente, e no fim pula para o ceu. */
    private static void cub(Board b, Entity p, boolean leaps, double t) {
        var track = YoyoClient.track(p);
        if (track.isEmpty()) return;
        Vec3 spot = YoyoClient.spot(p, b.now()), way = YoyoClient.heading(p);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z)), there = leaps ? 1 - ease((t - 6) / 8) : ease((t - WALK_FROM + 2) / 3), size = .46;
        if (there <= .02) return;
        double hop = leaps ? 5 * out((t - UP_AT + 1) / 6) : .10 * Math.abs(Math.sin(t * 1.05));
        place(b, spot.add(0, 22.4 / 16 * size + hop, 0), yaw, leaps ? 62 * ease((t - 1) / 3) : 0, 0, size * (leaps ? 1 + .5 * ease(t / 8) : 1));
        var stance = leaps ? YoyoGriffin.run(t).mix(YoyoGriffin.fly(t * .9, 1, 0), ease(t / 3)) : YoyoGriffin.run(t * 1.05);
        YoyoGriffin.draw(b.pose(), b.buffers(), LightTexture.FULL_BRIGHT, stance, .86 * there, 1);
        b.pop();
    }

    /** A sombra de vento atras dele no despertar. */
    static void shade(Board b, Vec3 feet, double yaw, double t, double life) {
        double there = ease(t / 4) * (1 - ease((t - life * .45) / (life * .55))), size = 1.2 + .35 * out(t / 12);
        Vec3 ahead = Vec3.directionFromRotation(0, (float) yaw);
        place(b, feet.subtract(ahead.scale(3.2)).add(0, 1.3 + .9 * out(t / 14), 0), yaw, 8, 0, size);
        YoyoGriffin.ghost(b.pose(), b.buffers(), YoyoGriffin.dive(0).mix(YoyoGriffin.rear(t * .25), out(t / 9)), .85 * there, WIND);
        b.pop();
    }
}
