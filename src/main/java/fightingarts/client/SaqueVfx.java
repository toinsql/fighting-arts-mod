package fightingarts.client;

import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.SaqueFx;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Saque.*;

/** Liga cada aviso do servidor a um desenho. start = efeitos com comeco e fim. paint = o que fica ligado o tempo todo. */
final class SaqueVfx {
    private static final Minecraft MC = Minecraft.getInstance();

    private SaqueVfx() {}

    private static boolean own(Entity actor) { return actor == MC.player && SkillEffects.firstPerson(); }

    /** Lugar em que o corpo e visto, que nem sempre e o lugar do jogador. */
    private static Vec3 feet(Entity actor, float partial) {
        Vec3 at = actor.getPosition(partial);
        return actor instanceof AbstractClientPlayer p ? at.add(SaqueClient.body(p, partial)) : at;
    }

    /** A boca da bainha, no lado esquerdo da cintura, ou na frente dos olhos em primeira pessoa. */
    private static Vec3 mouth(Entity actor, float partial) {
        if (own(actor)) {
            Vec3 look = actor.getViewVector(partial), right = Pen.side(look);
            return actor.getEyePosition(partial).add(look.scale(.75)).add(right.scale(-.10)).add(right.cross(look).scale(-.34));
        }
        Vec3 ahead = Vec3.directionFromRotation(0, actor instanceof LivingEntity e ? e.yBodyRot : actor.getYRot());
        return feet(actor, partial).add(0, .98, 0).add(ahead.scale(.24)).add(Pen.side(ahead).scale(-.20));
    }

    private static Vec3 tip(Entity actor, float partial) {
        Vec3 look = own(actor) ? actor.getViewVector(partial) : Vec3.directionFromRotation(0, actor instanceof LivingEntity e ? e.yBodyRot : actor.getYRot());
        return own(actor) ? mouth(actor, partial).add(Pen.side(look).scale(-.55)).add(0, -.2, 0) : mouth(actor, partial).subtract(look.scale(.85)).add(Pen.side(look).scale(-.16)).add(0, -.22, 0);
    }

    /** O corpo sumiu daqui e deixou o vulto. */
    static void vanish(LivingEntity p, Vec3 feet, double life, long n) {
        if (own(p) || p.isInvisibleTo(MC.player)) return;
        var ghost = SaqueGhost.of(p, feet, p.yBodyRot);
        if (ghost == null) return;
        long seed = p.getId() * 13L + n;
        FxStage.play(feet, life, (pen, t) -> ghost.draw(pen, .95, Pen.ease((t - 1.5) / (life - 1.5)), seed));
    }

    static void start(Fx f) {
        if (MC.level == null) return;
        Entity actor = MC.level.getEntity(f.actor());
        Vec3 from = f.from(), to = f.to();
        if (actor == null && from.equals(Vec3.ZERO)) return;
        Vec3 here = actor == null ? from : actor.position();
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal() + f.n();
        boolean own = actor != null && own(actor), awake = f.awake();
        double life = f.duration(), light = FxStage.light(from.equals(Vec3.ZERO) ? here : from);
        // p desenha, t = ticks desde o comeco do efeito.
        switch (f.kind()) {
            case SWING -> {
                boolean fixed = f.n() >= 5;
                FxStage.play(here, life, (p, t) -> SaqueFx.swing(p, (fixed && actor != null ? from : feet(actor, p.partial())).add(0, own ? 1.0 : 1.15, 0),
                        fixed ? to : actor.getViewVector(p.partial()), f.n(), awake, own, t, life, seed));
            }
            case COIL -> FxStage.play(here, life, (p, t) -> SaqueFx.coil(p, feet(actor, p.partial()), mouth(actor, p.partial()), light, t, life, seed));
            case BLINK -> {
                if (actor instanceof LivingEntity body) vanish(body, from, 13, seed);
                FxStage.play(from.lerp(to, .5), life, (p, t) -> SaqueFx.blink(p, from, to, awake, light, t, life, seed));
            }
            case RIFT -> FxStage.play(from.lerp(to, .5), life + 12, (p, t) -> SaqueFx.rift(p, from, to, awake || f.n() == 2, own, light, t, life, seed));
            case BOOM -> FxStage.play(from, life, (p, t) -> SaqueFx.boom(p, from, to.x, light, t, life, seed));
            case DECOY -> {
                double[] at = new double[SHAPE_AT.length];
                for (int i = 0; i < at.length; i++) at[i] = SHAPE_AT[i] - BACK_AT;
                var ghost = actor instanceof LivingEntity body ? SaqueGhost.of(body, from, (float) Math.toDegrees(Math.atan2(-to.x, to.z))) : null;
                FxStage.play(from, life + 6, (p, t) -> {
                    SaqueFx.shapes(p, from, to, SHAPE_WIDE, at, light, t, life, seed);
                    if (ghost != null) ghost.draw(p, 1, Pen.ease((t - at[3]) / 7), seed);
                });
            }
            case SLAM -> FxStage.play(from, life, (p, t) -> SaqueFx.slam(p, from, to.x, f.n(), light, t, life, seed));
            case PASS -> FxStage.play(from, life + 3, (p, t) -> SaqueFx.pass(p, from, to, t, life, seed));
            case ZIGZAG -> {
                if (actor == null) return;
                Vec3[] at = new Vec3[ZIGS + 2];
                for (int i = 0; i < at.length; i++) at[i] = zig(MC.level, actor, from, to, i);
                if (actor instanceof LivingEntity body) for (int i = 0; i <= ZIGS; i++) {
                    Vec3 spot = at[i];
                    var ghost = own ? null : SaqueGhost.of(body, spot, body.yBodyRot);
                    int n = i;
                    if (ghost != null) FxStage.play(spot, i * ZIG_EVERY, 14, (p, t) -> ghost.draw(p, .95, Pen.ease((t - 2) / 12), seed + n));
                }
                FxStage.play(from.lerp(to, .5), life + 22, (p, t) -> SaqueFx.zigzag(p, at, ZIG_EVERY, life, light, t, life + 22, seed));
            }
            case FANGS -> {
                Vec3 look = actor == null ? new Vec3(0, 0, 1) : from.subtract(here).multiply(1, 0, 1).lengthSqr() < .1 ? actor.getLookAngle() : from.subtract(here);
                FxStage.play(from, life, (p, t) -> SaqueFx.fangs(p, from, look, to.x, FANGS_AT, BITE_AT, light, t, life, seed));
            }
            case CLICK -> FxStage.play(here, life, (p, t) -> SaqueFx.click(p, mouth(actor, p.partial()), f.n() > 0, t, life, seed));
            case GLINT -> FxStage.play(here, life, (p, t) -> SaqueFx.glint(p, mouth(actor, p.partial()), tip(actor, p.partial()), t, life, seed));
            case DODGE -> {
                if (actor instanceof LivingEntity body) vanish(body, feet(actor, 1), 14, seed);
                FxStage.play(from, life, (p, t) -> SaqueFx.dodge(p, from, light, t, life, seed));
            }
            case GATHER -> FxStage.play(from, life, (p, t) -> SaqueFx.gather(p, from, to.x, t, life, seed));
            case AWAKEN -> FxStage.play(from, life, (p, t) -> SaqueFx.awaken(p, from, to.x, light, t, life, seed));
            case READY -> FxStage.play(here, life, (p, t) -> SaqueFx.ready(p, feet(actor, p.partial()), t, life, seed));
            case STRUCK -> FxStage.play(from, life, (p, t) -> SaqueFx.struck(p, from, to, f.n() == CUT, light, t, life, seed));
            case RUBBLE -> FxStage.play(from, life, (p, t) -> SaqueFx.rubble(p, from, to.x, f.n() / 100.0, light, t, life, seed));
            // O circulo segue a mira, entao quem desenha e paint.
            case OPEN -> {}
        }
    }

    static void slice(Slice s) {
        Vec3 n = s.normal();
        double life = CUT_CLICK - CUT_AT + 22;
        FxStage.play(s.eye().add(s.a().add(s.b()).normalize().scale(12)), life, (p, t) ->
                SaqueFx.slice(p, s.eye(), s.a(), s.b(), n, s.far(), fightingarts.SaqueCut.SPEED, s.scars(), CUT_CLICK - CUT_AT, t, life, s.start()));
    }

    static void paint(Pen p, float partial) {
        MobPresentation.awakened(StyleId.SAQUE, (mob, style) -> {
            if (mob.distanceToSqr(p.eye) > 72 * 72 || mob.isInvisibleTo(MC.player)) return;
            double t = (p.now - style.phaseStart()) / 20, impact = timing("enter_mode_full").impact();
            boolean rising = style.phase().equals(StyleService.AWAKENING);
            if (rising && t < impact) return;
            Vec3 feet = mob.getPosition(partial);
            SaqueFx.aura(p, feet, FxStage.light(feet), mob.getId());
            lord(p, mob, feet, rising ? ease((t - impact) / .5) : 1, partial);
        });
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.SAQUE || style.phase().equals("OFF") || player.distanceToSqr(p.eye) > 72 * 72) continue;
            if (!player.isInvisibleTo(MC.player)) actor(p, player, style, partial);
        }
    }

    /** O chapeu e o olho vao presos na cabeca que foi desenhada, em qualquer pose. */
    private static void lord(Pen p, LivingEntity who, Vec3 feet, double show, float partial) {
        var body = SaqueGhost.of(who, feet, net.minecraft.util.Mth.rotLerp(partial, who.yBodyRotO, who.yBodyRot));
        float pitch = who.getViewXRot(partial), yaw = who.getViewYRot(partial);
        // O pescoco vem da pose, e a cabeca segue o olhar. De ponta-cabeca ela segue so a pose.
        Vec3 up = Vec3.directionFromRotation(pitch - 90, yaw), ahead = Vec3.directionFromRotation(pitch, yaw);
        if (body != null && body.crown().y < .2) {
            up = body.crown();
            ahead = ahead.subtract(up.scale(ahead.dot(up)));
            if (ahead.lengthSqr() < .01) ahead = up.cross(new Vec3(0, 0, 1));
        }
        Vec3 head = (body == null ? feet.add(0, who.getEyeHeight() - .25, 0) : body.head(0)).add(up.scale(.25));
        SaqueFx.lord(p, head, up, ahead.normalize(), show, who.getId());
    }

    private static void actor(Pen p, AbstractClientPlayer player, StyleState style, float partial) {
        Vec3 feet = feet(player, partial);
        boolean inside = own(player), awake = style.mode() == StyleMode.AWAKENED, rising = style.phase().equals(StyleService.AWAKENING);
        double impact = timing("enter_mode_full").impact(), t = (p.now - style.phaseStart()) / 20;
        if (awake && (!rising || t >= impact) && !style.phase().equals("SHEATHING")) {
            double show = rising ? ease((t - impact) / .5) : 1;
            if (!inside) {
                SaqueFx.aura(p, feet, FxStage.light(feet), player.getId());
                lord(p, player, feet, show, partial);
            }
        }
        var s = SaqueClient.state(player);
        if (s == null) return;
        if (s.action() == VOYAGE) {
            var trail = SaqueClient.trail(player);
            if (trail != null && trail.points.size() > 1) {
                double[] ages = new double[trail.points.size()];
                for (int i = 0; i < ages.length; i++) ages[i] = p.now - trail.times.get(i);
                SaqueFx.voyage(p, new ArrayList<>(trail.points), ages, awake, trail.start);
            }
        }
        if (s.action() == CUT) {
            Vec3 eye = player.getEyePosition(partial);
            float pitch = player.getViewXRot(partial), yaw = player.getViewYRot(partial);
            Vec3 ahead = Vec3.directionFromRotation(pitch, yaw), up = Vec3.directionFromRotation(pitch - 90, yaw);
            double[] line = player == MC.player ? SaqueClient.line() : null;
            SaqueFx.circle(p, eye, ahead, ahead.cross(up), up, CIRCLE_AT, CIRCLE_AT * Math.tan(CIRCLE), line,
                    line == null ? null : chord(line[0], line[1], line[2], line[3]), inside, p.now - s.start(), s.start());
        }
    }
}
