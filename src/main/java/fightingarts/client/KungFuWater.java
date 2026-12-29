package fightingarts.client;

import fightingarts.KungFu;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import fightingarts.client.fx.Cell;
import fightingarts.client.fx.CombatFx;
import fightingarts.client.fx.KungFuFx;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.DoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.KungFu.*;

/** Decides which tide or gust each effect of Kung Fu becomes. The shapes live in {@link KungFuFx}. */
final class KungFuWater {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final double TRACE = 5.5;

    private record Sample(double at, Vec3 tip, long start) {}

    private static final Map<Entity, ArrayDeque<Sample>> TRAILS = new WeakHashMap<>();

    private KungFuWater() {}

    /** Records where the fist or the foot goes. */
    static void trace(Entity p, Status k, Vec3 tip, float partial) {
        double time = p.level().getGameTime() + partial;
        var trail = TRAILS.computeIfAbsent(p, x -> new ArrayDeque<>());
        if (!trail.isEmpty() && (trail.getLast().start != k.start() || trail.getLast().tip.distanceToSqr(tip) > 4)) trail.clear();
        if (trail.isEmpty() || time - trail.getLast().at >= .18) trail.addLast(new Sample(time, tip, k.start()));
        while (trail.size() > 34) trail.removeFirst();
    }

    /** Effects that run on their own once they started. The others are read from the live list every frame. */
    static void start(Fx f) {
        if (MC.level == null) return;
        Vec3 from = f.from(), to = f.to();
        double light = FxStage.light(from);
        long seed = f.start() * 31 + f.actor() * 7L + f.kind().ordinal();
        boolean own = MC.player != null && f.actor() == MC.player.getId() && SkillEffects.firstPerson();
        double small = own ? .72 : 1;
        Vec3 hand = from.add(0, own ? -.34 : -.22, 0);
        switch (f.kind()) {
            case WIND, WATER -> FxStage.play(from, 10, (p, t) ->
                    KungFuFx.blow(p, hand, to, f.kind() == Effect.WATER, small, t, 10, seed));
            case PALM -> FxStage.play(from, 16, (p, t) -> KungFuFx.palm(p, hand, to, awakened(f.actor()), own, light, t, 14, seed));
            case HEEL -> FxStage.play(from, 20, (p, t) -> KungFuFx.heel(p, from.add(0, -.6, 0), to, light, t, 14, seed));
            case SLAM -> FxStage.play(from, 34, (p, t) -> KungFuFx.crash(p, from, Pen.UP, false, 1.35, light, t, seed));
            case WALL -> {
                Vec3 out = to.multiply(-1, 0, -1).normalize(), face = from.add(0, 1, 0).subtract(out.scale(.35));
                FxStage.play(from, 34, (p, t) -> KungFuFx.crash(p, face, out, false, 1.5, light, t, seed));
            }
            case WAVE -> FxStage.play(from, 34, (p, t) -> KungFuFx.tide(p, from, light, t, seed));
            case JUMP -> FxStage.play(from, 18, (p, t) -> KungFuFx.jump(p, from, light, t, seed));
            case DRAG -> {
                Vec3 back = from.subtract(to.multiply(1, 0, 1));
                FxStage.play(from, CombatFx.SKID, (p, t) -> CombatFx.skid(p, back, from, .8, Ramp.WATER, light, t, seed));
            }
            case SURGE -> FxStage.play(to, 9, (p, t) -> KungFuFx.surge(p, from, to, .36, t, 9, seed));
            case RAIN -> FxStage.play(to, 7, (p, t) -> KungFuFx.drop(p, from, to, t, 7, seed));
            case SPLASH -> FxStage.play(from, 20, (p, t) -> KungFuFx.burst(p, from, to, light, t, seed));
            default -> {}
        }
    }

    private static boolean awakened(int entity) {
        var actor = MC.level.getEntity(entity);
        var style = actor == null ? null : AnimationRenderer.STATES.get(actor.getUUID());
        return style != null && style.mode() == StyleMode.AWAKENED;
    }

    static void paint(Pen p, float partial) {
        MobPresentation.awakened(StyleId.KUNGFU, (mob, style) -> {
            if (mob.distanceToSqr(p.eye) < 64 * 64) actor(p, mob, style, null, partial);
        });
        for (var player : MC.level.players()) {
            var style = AnimationRenderer.STATES.get(player.getUUID());
            if (style == null || style.style() != StyleId.KUNGFU || player.distanceToSqr(p.eye) > 64 * 64 || player.isInvisibleTo(MC.player)) continue;
            actor(p, player, style, KungFuClient.state(player), partial);
        }
        for (Fx f : KungFuClient.effects) lasting(p, f, partial);
    }

    private static void actor(Pen p, net.minecraft.world.entity.LivingEntity player, StyleState style, Status k, float partial) {
        Vec3 feet = player.getPosition(partial);
        boolean inside = player == MC.player && SkillEffects.firstPerson();
        follow(p, player, feet, style.mode() == StyleMode.AWAKENED);
        boolean scene = style.phase().equals(StyleService.AWAKENING);
        double t = (p.now - style.phaseStart()) / 20;
        boolean flying = k != null && k.action() == 6 && !k.fist();
        if (scene && t > .29) {
            Vec3 floor = player instanceof net.minecraft.world.entity.Mob ? feet : feet.add(0, -height(t), 0);
            KungFuFx.aura(p, feet, 1 + 1.3 * ease((t - .29) / .45) * (1 - ease((t - 2.25) / .45)), ease((t - .29) / 1.15),
                    ease((t - 1.05) / .58), p.now, true);
            if (t < 2.65) KungFuFx.spring(p, floor, ease((t - .29) * 5), ease((t - 2.25) / .4), p.now);
        } else if (style.mode() == StyleMode.AWAKENED && style.phase().equals("ACTIVE") && !flying && !inside) {
            KungFuFx.aura(p, feet, 1, 1, 1, p.now, p.eye.distanceToSqr(feet) < 24 * 24);
        }
        if (k != null && k.action() == 2 && !k.fist() && !player.onGround() && !inside) {
            KungFuFx.tumble(p, feet.add(0, 1.1, 0), player.getViewVector(partial), style.mode() == StyleMode.AWAKENED, p.now - k.start(), k.start());
        }
        if (k != null && k.action() == 6 && k.fist()) {
            Vec3 look = player.getViewVector(partial), hub = player.getEyePosition(partial).add(look.scale(1.24));
            int next = (int) ((p.now - k.start()) / 2);
            Vec3[] drops = new Vec3[10];
            for (int i = 0; i < drops.length; i++) drops[i] = hub.add(dropOffset(look, next + i));
            KungFuFx.gather(p, hub, look, drops, p.now);
        }
    }

    private static void follow(Pen p, Entity actor, Vec3 feet, boolean water) {
        var trail = TRAILS.get(actor);
        if (trail == null) return;
        while (!trail.isEmpty() && p.now - trail.getFirst().at > TRACE) trail.removeFirst();
        int n = trail.size(), i = 0;
        if (n < 2) return;
        var tip = new Vec3[n];
        var root = new Vec3[n];
        var age = new double[n];
        Vec3 body = feet.add(0, 1, 0);
        for (var sample : trail) {
            tip[i] = sample.tip;
            root[i] = body;
            age[i++] = p.now - sample.at;
        }
        KungFuFx.follow(p, tip, root, age, water, TRACE);
    }

    private static void lasting(Pen p, Fx f, float partial) {
        double age = p.now - f.start(), life = f.duration();
        if (age < 0 || age >= life) return;
        Entity target = MC.level.getEntity(f.target());
        Vec3 from = f.from(), to = f.to();
        Vec3 feet = target == null ? to : target.getPosition(partial);
        Vec3 head = target == null ? to : target.getEyePosition(partial);
        if (from.distanceToSqr(p.eye) > 80 * 80 && feet.distanceToSqr(p.eye) > 80 * 80) return;
        long seed = f.start() + f.actor();
        switch (f.kind()) {
            case PIN -> KungFuFx.pin(p, feet, age, life);
            case POOL -> KungFuFx.pool(p, from, to, POOL_RADIUS, age, life, seed);
            case DROWN -> {
                if (target != null && target.isAlive())
                    KungFuFx.drown(p, from, head, age, life, target == MC.player && SkillEffects.firstPerson(), seed);
            }
            case RISE -> {
                double rise = ease(age / 9);
                KungFuFx.dragon(p, u -> from.lerp(head, u * rise).add(Pen.polar(3 * u + age * .12, 1.6 * (1 - u), Math.sin(Math.PI * u) * 1.5 - 1 + rise)),
                        .26 * rise, ease((age / life - .65) / .35), FxStage.light(head), seed);
                if (age < 13) KungFuFx.splash(p, from, 1.5, FxStage.light(from), age, seed);
            }
            case DRAGONS -> {
                if (target != null && target.isAlive()) dragons(p, from, feet, head, age, seed);
            }
            default -> {}
        }
    }

    private static void dragons(Pen p, Vec3 from, Vec3 feet, Vec3 head, double age, long seed) {
        double light = FxStage.light(head);
        for (int i = 0; i < KungFu.DRAGONS; i++) {
            double phase = i * 2 * Math.PI / 3 + age * .128, hit = 39 + i * 7;
            if (age >= hit && age < hit + 9) {
                p.ink(Ramp.WATER).seed(seed + i);
                p.board(Cell.BURST_BIG, Pen.frame(Cell.BURST_BIG, (age - hit) / 9), head, 1.9, i);
                p.ink(Ramp.FOAM, 1, Pen.ease((age - hit) / 9)).seed(seed + i);
                p.ring(head, p.right, p.up, .5 + 2.2 * Pen.out((age - hit) / 9), .35 * (1 - (age - hit) / 9) + .02);
                KungFuFx.drops(p, head, Pen.UP, 1.5, 22, 3.2, age - hit, 9, .085, seed + i);
            }
            if (age >= hit + 4) continue;
            double flight = ease(age / 12), coil = ease((age - 10) / 5), squeeze = ease((age - 18) / 6), ascent = ease((age - hit + 9) / 9);
            int lane = i;
            Vec3 base = feet.add(0, -10 * ease((age - 25) / 10), 0);
            DoubleFunction<Vec3> path = u -> {
                Vec3 missile = from.lerp(head, u * flight).add(Pen.polar(phase + u * 1.45, 1.35 * flight, (lane - 1) * .72 + Math.sin(u * Math.PI) * .66));
                // The neck bends inward for the bite and the coils stay apart.
                double bite = ease((u - .72) / .4);
                Vec3 loop = base.add(Pen.polar(phase + u * 3.8, 1.85 - squeeze * .83 - .54 * bite, .32 + lane * .94 + u * .68 + .15 * Math.sin(phase + u * 6)));
                Vec3 rise = base.lerp(head, Math.max(0, 1 - (1 - u) * .6)).add(Pen.polar(phase + u * 2.9, 1.72 * (1 - u), 0));
                return missile.lerp(loop, coil).lerp(rise, ascent);
            };
            KungFuFx.dragon(p, path, .24 * ease(age / 6), ease((age - hit) / 4), light, seed + i);
        }
    }
}
