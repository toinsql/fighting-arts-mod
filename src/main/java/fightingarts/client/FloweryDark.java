package fightingarts.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fightingarts.FloweryFountain;
import fightingarts.FloweryTricks;
import fightingarts.FloweryTricks.Ground;
import fightingarts.client.PaperStage.Board;
import fightingarts.client.fx.Cell;
import fightingarts.client.fx.FloweryFx;
import fightingarts.client.fx.Pen;
import fightingarts.client.fx.Ramp;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import static fightingarts.Flowery.*;
import static fightingarts.FloweryFountain.*;
import static fightingarts.FloweryTricks.*;
import static fightingarts.client.PaperStage.pop;
import static fightingarts.client.fx.Pen.ease;
import static fightingarts.client.fx.Pen.out;
import static fightingarts.client.fx.Pen.polar;

/** Tudo que se ve da Fonte Escura: o ceu, o chao, a fonte, a caixa, os sete padroes, os recrutas e a faixa dos turnos. */
final class FloweryDark {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<UUID, Dark> OPEN = new HashMap<>();
    private static ClientLevel level;
    private static final int NIGHT = 0xff08080f, TILE = 0xff131326, GREEN = 0xff35e05a, RED = 0xffff3048;
    private static final AwakeningAtmosphere.Profile VOID = new AwakeningAtmosphere.Profile(new Vec3(.015, .012, .05), RADIUS + 12, 9);

    private FloweryDark() {}

    /** Uma fonte que este cliente conhece. */
    private static final class Dark {
        State s;
        /** A caixa de agora ou a ultima, quando abriu e quando fechou. */
        Ground box;
        double boxed = -99, freed = -99, closed = -1;
        /** A altura do chao por bloco, lida aos poucos. NaN = ainda nao viu. */
        final float[] floor = new float[SPAN * SPAN];
        /** Quando cada lasca do lacre caiu. */
        final double[] broke = new double[SEAL];

        Dark() {
            java.util.Arrays.fill(floor, Float.NaN);
            java.util.Arrays.fill(broke, -1);
        }
    }

    private static final int SPAN = (int) RADIUS * 2 + 2;

    static void install() {
        FloweryFountain.state = FloweryDark::receive;
        PaperStage.add(FloweryDark::props);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() == MC.player) hold(); });
        NeoForge.EVENT_BUS.addListener(FloweryDark::bar);
        AwakeningAtmosphere.register((viewer, partial) -> {
            double most = 0;
            if (MC.level != null) for (var d : OPEN.values()) {
                double now = MC.level.getGameTime() + partial;
                most = Math.max(most, VOID.influence(d.s.at().distanceTo(viewer)) * ease((now - d.s.opened()) / 16) * (d.closed < 0 ? 1 : 1 - ease((now - d.closed) / 24)));
            }
            return most <= 0 ? VOID.sample(0, 0) : new AwakeningAtmosphere.Sample(VOID.tint(), most * .94, .96, 0, .22);
        });
    }

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        OPEN.clear();
    }

    private static double now() { return level.getGameTime() + (double) SkillEffects.partial(); }

    private static void receive(State s) {
        world();
        if (level == null) return;
        var d = OPEN.get(s.owner());
        if (d != null && d.s.opened() != s.opened()) d = null;
        if (d == null) {
            if (s.phase() == CLOSED) return;
            OPEN.put(s.owner(), d = new Dark());
            d.s = s;
            born(s);
        }
        var old = d.s;
        d.s = s;
        for (int i = s.seal(); i < old.seal(); i++) if (i >= 0) d.broke[i] = level.getGameTime();
        if (s.phase() == HIS && (d.box == null || old.phase() != HIS || old.since() != s.since())) {
            d.box = new Ground(level, s.box());
            d.boxed = s.since();
            d.freed = -99;
            Vec3 o = s.box();
            FxStage.play(o, 26, (p, t) -> { for (int i = 0; i < 3; i++) { double k = (t - i * 3) / 14; if (k > 0 && k < 1) { p.ink(i == 1 ? Ramp.WIND : Ramp.WHITE, 1, ease(k)).seed(i); p.ring(o.add(0, .2, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 1 + 6.5 * out(k), .3 * (1 - k) + .02); } } });
        }
        if (s.phase() != HIS && old.phase() == HIS) d.freed = s.since();
        if (s.phase() == CLOSED && d.closed < 0) {
            d.closed = s.since();
            Vec3 o = s.at();
            FxStage.play(o, 30, (p, t) -> {
                FloweryFx.star(p, o.add(0, 1.6, 0), 3.2, .4, t / 12);
                FloweryFx.petals(p, o.add(0, 1, 0), Pen.UP, 40, 7, .16, true, t, 30, s.opened());
                for (int i = 0; i < 7; i++) { double k = (t - i * 1.1) / 14; if (k > 0 && k < 1) { p.ink(FloweryFx.seven(i), 1, ease(k)).seed(i); p.ring(o.add(0, .3, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 10 * (1 - out(k)) + .3, .35 * (1 - k) + .02); } }
            });
        }
    }

    /** O estouro de quando ela nasce. */
    private static void born(State s) {
        Vec3 o = s.at();
        FxStage.play(o, 46, (p, t) -> {
            for (int i = 0; i < 7; i++) {
                double k = (t - i * 1.6) / 20;
                if (k <= 0 || k >= 1) continue;
                p.ink(FloweryFx.seven(i), 1, ease(k)).seed(i);
                p.ring(o.add(0, .15 + .1 * i, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .8 + RADIUS * .8 * out(k), .8 * (1 - k) + .04);
            }
            for (int i = 0; i < 26; i++) {
                double k = t / (16 + 12 * Pen.chance(s.opened(), i));
                if (k >= 1) continue;
                Vec3 w = polar(i * 2.39996, .7 + 1.4 * Pen.chance(s.opened(), i + 40), 0), a = o.add(w).add(0, 14 * out(k) * (.5 + Pen.chance(s.opened(), i + 80)), 0);
                p.ink(i % 3 == 0 ? Ramp.WHITE : FloweryFx.seven(i), 1, ease(k));
                p.streak(a, a.add(0, 2.6 * (1 - k), 0), .09 * (1 - k));
            }
            FloweryFx.petals(p, o.add(0, 1, 0), Pen.UP, 46, 8, .17, true, t, 46, s.opened());
        });
    }

    // ---------------------------------------------------------------- quem pergunta
    /** O dono esta com a fonte aberta. */
    static boolean open(Entity p) {
        var d = p == null ? null : OPEN.get(p.getUUID());
        return d != null && d.closed < 0;
    }

    static State state(Entity p) {
        var d = p == null ? null : OPEN.get(p.getUUID());
        return d == null || d.closed >= 0 ? null : d.s;
    }

    static boolean hisTurn(Entity p) { var s = state(p); return s != null && s.phase() == HIS; }

    private static boolean has(int[] all, int id) {
        for (int i : all) if (i == id) return true;
        return false;
    }

    /** O jogador deste computador esta preso na caixa de alguem. */
    private static Dark mine() {
        if (MC.player == null) return null;
        for (var d : OPEN.values()) if (d.closed < 0 && d.s.phase() == HIS && has(d.s.captives(), MC.player.getId())) return d;
        return null;
    }

    private static void hold() {
        world();
        if (level == null) return;
        OPEN.values().removeIf(d -> d.closed >= 0 && level.getGameTime() - d.closed > 50 || d.closed < 0 && level.getGameTime() - d.s.since() > 1200);
        var d = mine();
        if (d == null || d.box == null) return;
        var p = MC.player;
        double side = HALF - p.getBbWidth() / 2 - .05, x = p.getX() - d.s.box().x, z = p.getZ() - d.s.box().z, cx = Math.clamp(x, -side, side), cz = Math.clamp(z, -side, side);
        if (cx == x && cz == z) return;
        p.setPos(d.s.box().x + cx, p.getY(), d.s.box().z + cz);
        var v = p.getDeltaMovement();
        p.setDeltaMovement(cx == x ? v.x : 0, v.y, cz == z ? v.z : 0);
    }

    // ---------------------------------------------------------------- pecas que ficam
    private static void props(Board b) {
        world();
        if (level == null) return;
        for (var d : OPEN.values()) {
            if (b.far(d.s.at(), 110)) continue;
            double age = b.now() - d.s.opened(), gone = d.closed < 0 ? 0 : ease((b.now() - d.closed) / 26);
            if (gone >= 1) continue;
            floor(b, d, age, gone);
            fountain(b, d, age, gone);
            box(b, d);
            hearts(b, d);
            recruits(b, d);
        }
    }

    private static void quad(Board b, VertexConsumer out, double x0, double y, double z0, double x1, double z1, int c) {
        var m = b.pose().last().pose();
        float a = (float) (x0 - b.eye().x), e = (float) (x1 - b.eye().x), f = (float) (z0 - b.eye().z), g = (float) (z1 - b.eye().z), h = (float) (y - b.eye().y);
        out.addVertex(m, a, h, f).setColor(c);
        out.addVertex(m, a, h, g).setColor(c);
        out.addVertex(m, e, h, g).setColor(c);
        out.addVertex(m, e, h, f).setColor(c);
    }

    /** O tabuleiro escuro cobre o chao a partir da fonte. Uma luz colorida corre nele a cada troca de vez. */
    private static void floor(Board b, Dark d, double age, double gone) {
        Vec3 o = d.s.at();
        int bx = (int) Math.floor(o.x), bz = (int) Math.floor(o.z), look = 160;
        double grow = RADIUS * out(age / 26) * (1 - gone), wave = (b.now() - d.s.since()) * 1.25;
        var out = b.buffers().getBuffer(Flora.type());
        for (int i = 0; i < SPAN * SPAN; i++) {
            int x = bx + i % SPAN - SPAN / 2, z = bz + i / SPAN - SPAN / 2;
            double far = Math.hypot(x + .5 - o.x, z + .5 - o.z);
            if (far > grow) continue;
            float y = d.floor[i];
            if (Float.isNaN(y)) {
                if (--look < 0) continue;
                var hit = level.clip(new ClipContext(new Vec3(x + .5, o.y + 7, z + .5), new Vec3(x + .5, o.y - 9, z + .5), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty()));
                y = d.floor[i] = hit.getType() == HitResult.Type.MISS || hit.isInside() ? Float.NEGATIVE_INFINITY : (float) hit.getLocation().y;
            }
            if (y == Float.NEGATIVE_INFINITY) continue;
            boolean one = (Math.floorDiv(x, 2) + Math.floorDiv(z, 2) & 1) == 0;
            int c = one ? NIGHT : TILE;
            double edge = ease((far - RADIUS + 2.2) / 1.6), lit = Math.max(0, 1 - Math.abs(far - wave) / 2.2) * (1 - ease(wave / (RADIUS * 1.5)));
            if (edge > 0) c = PaperStage.mix(c, Flora.rainbow(b.now() / 16 + Math.atan2(z + .5 - o.z, x + .5 - o.x) * 7 / Math.TAU), edge * .55);
            if (lit > 0) c = PaperStage.mix(c, Flora.rainbow(far / 3.5), lit * .6);
            quad(b, out, x, y + .018, z, x + 1, z + 1, c);
        }
    }

    /** A fonte: um jato escuro que ondula, com a borda trocando de cor, e as doze lascas do lacre em volta. */
    private static void fountain(Board b, Dark d, double age, double gone) {
        Vec3 o = d.s.at();
        double grow = pop((age) / 16) * (1 - gone), t = b.now();
        if (grow < .02) return;
        b.at(o, 0);
        var f = Flora.of(b);
        int layers = 15;
        for (int i = 0; i < layers; i++) {
            double u = i / (double) layers, y = u * u * 15 * grow + i * .25 * grow, high = (1.0 + 1.55 * u) * grow + .05;
            double near = Math.hypot(b.eye().x - o.x, b.eye().z - o.z), r = (1.25 - .75 * u + 1.5 * u * u * u + .16 * Math.sin(t * .34 - i * .9)) * (.35 + .65 * Math.min(1, grow)), side = .10 * i * Math.sin(t * .11 - i * .5) * u;
            // Com a camera dentro do jato, o pedaco em volta dela some em vez de tapar a tela.
            if (near < r + .55 && b.eye().y > o.y + y - .5 && b.eye().y < o.y + y + high + .5) continue;
            f.edge(Flora.rainbow(t / 9 - i * .45)).line(.05 + .07 * u).push().go(side, y, .1 * i * Math.cos(t * .09 - i * .4) * u).turn(Axis.YP, t * 2.4 + i * 21);
            f.prism(r, r * (1.02 + .05 * Math.sin(t * .3 + i)), 0, high, 7, i % 2 == 0 ? 0xff050509 : 0xff0d0d1c).pop();
        }
        // A poca: sete pedras escuras em volta do jato.
        for (int i = 0; i < 9; i++) {
            double w = i * Math.TAU / 9, r = 1.55 + .1 * (i % 2);
            f.edge(Flora.rainbow(t / 9 + i * .7)).line(.035).push().go(Math.cos(w) * r * grow, 0, Math.sin(w) * r * grow).turn(Axis.YP, -Math.toDegrees(w) + 90).turn(Axis.XP, -22);
            f.prism(.34 * grow, .05, -.1, (.75 + .4 * (i % 3)) * grow, 4, 0xff0b0b16).pop();
        }
        // O lacre. Na vez deles ele acende, para todo mundo ver onde bater.
        boolean open = d.s.phase() == FREE && d.s.round() > 0;
        for (int i = 0; i < SEAL; i++) {
            double w = i * Math.TAU / SEAL + t * .035, fall = d.broke[i] < 0 ? 0 : t - d.broke[i];
            if (fall > 22) continue;
            double r = 2.15 + fall * .14, y = 1.5 + .12 * Math.sin(t * .14 + i * 1.3) + fall * .16 - fall * fall * .02, size = (open ? 1 : .62) * grow * (1 - ease((fall - 12) / 10));
            f.edge(Flora.INK).line(.03).push().go(Math.cos(w) * r, y, Math.sin(w) * r).turn(Axis.YP, -Math.toDegrees(w) + 90 + fall * 30).turn(Axis.ZP, fall * 24);
            f.prism(0, .13 * size, -.34 * size, 0, 4, open ? Flora.WHITE : 0xff5a6490).prism(.13 * size, 0, 0, .34 * size, 4, open ? Flora.WHITE : 0xff5a6490).pop();
        }
        b.pop();
        f.edge(Flora.INK);
    }

    /** A caixa verde de chao preto. Abre girando de um ponto e fecha do mesmo jeito. */
    private static void box(Board b, Dark d) {
        if (d.box == null) return;
        double in = b.now() - d.boxed, off = d.freed < 0 ? d.closed < 0 ? -1 : b.now() - d.closed : b.now() - d.freed;
        double k = pop(in / 9) * (1 - ease(off / 8));
        if (k < .02) return;
        Vec3 m = d.s.box();
        var out = b.buffers().getBuffer(Flora.type());
        boolean still = k > .995 && k < 1.005;
        if (still) {
            double white = charge(d, b.now());
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) quad(b, out, m.x + x - .5, d.box.at(x, z) + .035, m.z + z - .5, m.x + x + .5, m.z + z + .5, PaperStage.mix((x + z & 1) == 0 ? 0xff020204 : 0xff07070d, Flora.WHITE, white));
        }
        b.at(new Vec3(m.x, d.box.at(0, 0), m.z), 180);
        var f = Flora.of(b).line(.03);
        f.turn(Axis.YP, 180 * (1 - Math.min(1, k)));
        double h = HALF * k;
        if (!still) f.line(0).box(-h, .03, -h, h, .04, h, 0xff020204).line(.03);
        for (int s = -1; s <= 1; s += 2) for (int i = -4; i <= 4; i++) {
            // Cada pedaco da moldura segue o degrau do chao.
            double a = (i - .5) * k, c = (i + .5) * k, y0 = still ? d.box.at(i, s * HALF) - d.box.at(0, 0) : 0, y1 = still ? d.box.at(s * HALF, i) - d.box.at(0, 0) : 0, in0 = s * h, in1 = s * (h + .22);
            f.line(0).box(a, y0, Math.min(in0, in1), c, y0 + .24, Math.max(in0, in1), GREEN).box(Math.min(in0, in1), y1, a, Math.max(in0, in1), y1 + .24, c, GREEN);
        }
        // Quatro cantos altos e uma linha em cima: de longe ja se ve que e uma caixa.
        for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) f.line(.03).box(x * (h + .11) - .11, 0, z * (h + .11) - .11, x * (h + .11) + .11, 3.1 * k, z * (h + .11) + .11, GREEN);
        for (int s = -1; s <= 1; s += 2) f.line(.02).box(-h, 2.98 * k, s * (h + .11) - .05, h, 3.1 * k, s * (h + .11) + .05, GREEN).box(s * (h + .11) - .05, 2.98 * k, -h, s * (h + .11) + .05, 3.1 * k, h, GREEN);
        b.pop();
    }

    /** O branco da setima enche o chao da caixa antes de estourar. */
    private static final Map<UUID, Double> CHARGE = new HashMap<>();

    private static double charge(Dark d, double now) {
        Double at = CHARGE.get(d.s.owner());
        if (at == null) return 0;
        double t = now - at;
        if (t > 14) { CHARGE.remove(d.s.owner()); return 0; }
        return t < 0 ? ease((t + 22) / 22) * .75 : 1 - ease(t / 14);
    }

    /** Um coracao simples em cima de quem esta na caixa. Ele pisca quando a pessoa apanha. */
    private static void hearts(Board b, Dark d) {
        if (d.s.phase() != HIS || d.closed >= 0) return;
        int n = 0;
        for (int id : d.s.captives()) {
            var e = level.getEntity(id);
            if (e == null || !e.isAlive() || e == MC.player && SkillEffects.firstPerson()) continue;
            Vec3 at = e.getPosition(b.partial()).add(0, e.getBbHeight() + .55 + .06 * Math.sin(b.now() * .2 + n++), 0);
            boolean blink = e instanceof net.minecraft.world.entity.LivingEntity l && l.hurtTime > 0 && l.hurtTime % 4 < 2;
            b.at(at, MC.gameRenderer.getMainCamera().getYRot() + 180);
            heart(Flora.of(b).scale(pop((b.now() - d.boxed - 6) / 6)), .2, blink ? Flora.WHITE : RED);
            b.pop();
        }
    }

    private static void heart(Flora f, double r, int color) {
        // Primeiro o contorno das tres pecas, depois a cor por cima: as emendas somem.
        for (int pass = 0; pass < 2; pass++) {
            double z = r * (pass == 0 ? .26 : .34);
            f.line(pass == 0 ? .035 : 0).push().turn(Axis.ZP, 45).box(-r * .62, -r * .62, -z, r * .62, r * .62, z, color).pop();
            for (int s = -1; s <= 1; s += 2) f.push().go(s * r * .44, r * .44, 0).turn(Axis.XP, 90).prism(r * .62, r * .62, -z, z, 10, color).pop();
        }
    }

    /** Recruta: a flor dele na cabeca, presa por uma mola. */
    private static void recruits(Board b, Dark d) {
        int n = 0;
        for (int id : d.s.recruits()) {
            int i = n++;
            if (!(level.getEntity(id) instanceof net.minecraft.world.entity.LivingEntity e) || !e.isAlive()) continue;
            Vec3 at = e.getPosition(b.partial()).add(0, e.getBbHeight() + .12, 0);
            b.at(at, e.getViewYRot(b.partial()));
            var f = Flora.of(b).line(.025).turn(Axis.ZP, 10 * Math.sin(b.now() * .22 + i));
            f.prism(.03, .025, -.15, .3, 5, Flora.LEAF).go(0, .46, 0).flower(.24 + .02 * Math.sin(b.now() * .3 + i), new int[]{6, 5, 8, 5, 7, 6}[i % 6], b.now() * 2, Flora.FRIEND[i % 6], Flora.WHITE);
            b.pop();
        }
    }

    /** Faiscas e petalas que sobem da fonte. */
    static void paint(Pen p) {
        for (var d : OPEN.values()) {
            if (d.closed >= 0 || d.s.at().distanceToSqr(p.eye) > 80 * 80) continue;
            Vec3 o = d.s.at();
            long seed = d.s.opened();
            for (int i = 0; i < 34; i++) {
                double k = (p.now * (.012 + .010 * Pen.chance(seed, i)) + Pen.chance(seed, i + 50)) % 1, w = i * 2.39996 + p.now * .03, r = 1.5 + 2.4 * Pen.chance(seed, i + 90) + 2 * k;
                p.ink(i % 3 == 0 ? Ramp.WHITE : FloweryFx.seven(i), Math.sin(Math.PI * k));
                Vec3 at = o.add(polar(w, r, 12 * k));
                if (i % 2 == 0) p.streak(at, at.add(0, .6 + .6 * k, 0), .035);
                else p.board(Cell.PETAL, i + (int) (p.now * .4), at, .15, w + p.now * .1);
            }
            for (int i = 0; i < 2; i++) {
                double k = (p.now / 34 + i * .5) % 1;
                p.ink(FloweryFx.seven((int) (p.now / 17) + i), .9, ease(k)).seed(seed + i);
                p.ring(o.add(0, .12, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 1.6 + 5 * k, .22 * (1 - k) + .02);
            }
        }
    }

    // ---------------------------------------------------------------- os sete padroes
    /** Uma tira de aviso no chao da caixa. */
    private static void warn(Board b, Ground g, double x0, double z0, double x1, double z1, int color) {
        var out = b.buffers().getBuffer(Flora.type());
        Vec3 m = g.place(0, 0, 0);
        x0 = Math.max(x0, -HALF); z0 = Math.max(z0, -HALF); x1 = Math.min(x1, HALF); z1 = Math.min(z1, HALF);
        for (int x = (int) Math.round(x0); x <= Math.round(x1); x++) for (int z = (int) Math.round(z0); z <= Math.round(z1); z++) {
            double a = Math.max(x0, x - .5), c = Math.min(x1, x + .5), e = Math.max(z0, z - .5), f = Math.min(z1, z + .5);
            if (a < c && e < f) quad(b, out, m.x + a, g.at(x, z) + .05, m.z + e, m.x + c, m.z + f, color);
        }
    }

    /** Vermelho que pisca cada vez mais rapido. k de 0 a 1. */
    private static int alarm(double k) { return Flora.alpha(PaperStage.mix(RED, Flora.WHITE, .5 + .5 * Math.sin(k * k * 26) > .6 ? .5 : 0), .20 + .45 * ease(k)); }

    static void trick(Fx f, AbstractClientPlayer skin) {
        world();
        int key = f.n();
        long seed = (long) f.to().x;
        var g = new Ground(level, f.from());
        double late = Math.max(0, f.start() - level.getGameTime()), life = f.duration() + late;
        Vec3 m = f.from();
        if (key == 7 && skin != null) CHARGE.put(skin.getUUID(), (double) f.start() + BLAST_AT);
        PaperStage.play(life, (b, all) -> {
            double t = all - late;
            if (t < 0) return;
            switch (key) {
                case 1 -> lanes(b, g, skin, seed, t);
                case 2 -> stalks(b, g, seed, t);
                case 3 -> sweeps(b, g, seed, t);
                case 4 -> knives(b, g, seed, t);
                case 5 -> friends(b, g, seed, t);
                case 6 -> gloves(b, g, seed, t);
                default -> rings(b, g, seed, t);
            }
        });
        // O brilho de cada batida.
        if (key == 2) for (int w = 0; w < STALK_AT.length; w++) { int q = w; FxStage.play(m, late + STALK_AT[w], 14, (p, t) -> { var s = FloweryTricks.stalks(seed, q); for (int c = 0; c < STALK_LANES; c++) if (c != s[1]) for (int j = -1; j <= 1; j++) FloweryFx.sprout(p, s[0] == 1 ? g.place(j * 3, 0, stalk(c)) : g.place(stalk(c), 0, j * 3), .7, FxStage.light(m), t, seed + c * 7L + j); }); }
        if (key == 6) for (int w = 0; w < PUNCH_AT.length; w++) {
            int q = w;
            for (var r : punches(seed, q)) {
                Vec3 o = g.place((r[0] + r[2]) / 2, .1, (r[1] + r[3]) / 2);
                FxStage.play(o, late + PUNCH_AT[w], 20, (p, t) -> {
                    FloweryFx.star(p, o.add(0, .8, 0), 2.4, .3 + q, t / 9);
                    for (int i = 0; i < 3; i++) { double k = (t - i * 1.5) / 13; if (k > 0 && k < 1) { p.ink(i == 1 ? Ramp.FIRE : Ramp.WHITE, 1, ease(k)).seed(seed + i); p.ring(o, new Vec3(1, 0, 0), new Vec3(0, 0, 1), .8 + 3.6 * out(k), .4 * (1 - k) + .02); } }
                    p.ink(Ramp.DUSTY).place(FxStage.light(o));
                    p.dust(o, 2.6, 12, .5, t / 20, seed);
                });
            }
        }
        if (key == 7) FxStage.play(m, late + BLAST_AT, 26, (p, t) -> {
            Vec3 o = m.add(0, 1.2, 0);
            FloweryFx.star(p, o, 6, .4, t / 14);
            for (int i = 0; i < 7; i++) { double k = (t - i * .8) / 18; if (k > 0 && k < 1) { p.ink(FloweryFx.seven(i), 1, ease(k)).seed(seed + i); p.ring(m.add(0, .2 + .25 * i, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 1 + (6 + i) * out(k), .55 * (1 - k) + .03); } }
            FloweryFx.petals(p, o, Pen.UP, 50, 8, .18, true, t, 26, seed);
        });
    }

    /** 1: as sombras dele cruzam a caixa voando, de pe na frente. */
    private static void lanes(Board b, Ground g, AbstractClientPlayer skin, long seed, double t) {
        for (int i = 0; i < LANE_AT.length; i++) {
            double age = t - LANE_AT[i];
            if (age < -LANE_WARN || age > LANE_RUN + 9) continue;
            var l = lane(seed, i);
            boolean along = l[0] == 1;
            if (age < 2) warn(b, g, along ? -HALF : l[1] - .62, along ? l[1] - .62 : -HALF, along ? HALF : l[1] + .62, along ? l[1] + .62 : HALF, alarm((age + LANE_WARN) / LANE_WARN));
            if (age < 0 || skin == null) continue;
            Vec3 way = along ? new Vec3(l[2], 0, 0) : new Vec3(0, 0, l[2]);
            for (int j = 0; j < 7; j++) {
                double u = (age - j * .55) / LANE_RUN, k = j == 0 ? age < LANE_RUN ? 1 : 0 : .8 * (1 - ease((age - LANE_RUN * .4 - j * .2) / 8));
                if (u < 0 || u > 1 || k <= 0) continue;
                double at = (-LANE_FAR + 2 * LANE_FAR * u) * l[2];
                Flora.shadow(b, skin, "skill1", .9, along ? g.place(at, .1, l[1]) : g.place(l[1], .1, at), way, 0, 1.12, Flora.alpha(j == 0 ? Flora.WHITE : Flora.shade(Flora.SEVEN[i % 7], 1 - .09 * j), k));
            }
        }
    }

    /** 2: o bambuzal sobe da caixa inteira, menos numa fileira. */
    private static void stalks(Board b, Ground g, long seed, double t) {
        for (int w = 0; w < STALK_AT.length; w++) {
            double age = t - STALK_AT[w];
            if (age < -STALK_WARN || age > STALK_LIVE + 7) continue;
            var s = FloweryTricks.stalks(seed, w);
            for (int c = 0; c < STALK_LANES; c++) {
                double at = stalk(c);
                boolean safe = c == s[1];
                if (age < 0) warn(b, g, s[0] == 1 ? -HALF : at - .7, s[0] == 1 ? at - .7 : -HALF, s[0] == 1 ? HALF : at + .7, s[0] == 1 ? at + .7 : HALF, safe ? Flora.alpha(Flora.BLUE, .35) : alarm((age + STALK_WARN) / STALK_WARN));
                if (safe || age < 0) continue;
                for (int j = 0; j < 7; j++) {
                    double x = -4 + j * 1.33 + .3 * (Pen.chance(seed, j + c * 9 + w * 70) - .5), high = (2.3 + .9 * Pen.chance(seed, j * 3 + c + w * 50)) * pop((age + .6 - .12 * (j % 3)) / 2.6) * (1 - ease((age - STALK_LIVE) / 6));
                    if (high < .05) continue;
                    b.at(s[0] == 1 ? g.place(x, 0, at) : g.place(at, 0, x), 40 * j);
                    Flora.of(b).line(.03).bamboo(high, .11, (j + c) % 3 == 0 ? PaperStage.mix(Flora.WHITE, Flora.SEVEN[(j + c) % 7], .5) : Flora.WHITE, 5 * Math.sin(age * .9 + j));
                    b.pop();
                }
            }
        }
    }

    /** 3: uma parede de espinhos varre a caixa. So da para passar no vao. */
    private static void sweeps(Board b, Ground g, long seed, double t) {
        for (int w = 0; w < SWEEP_AT.length; w++) {
            double age = t - SWEEP_AT[w];
            if (age < -8 || age > SWEEP_RUN + 6) continue;
            var s = sweep(seed, w);
            double at = sweepAt(age) * s[1], k = pop((age + 7) / 7) * (1 - ease((age - SWEEP_RUN) / 6));
            boolean along = s[0] == 1;
            // O vao fica marcado no chao, para dar tempo de correr ate la.
            warn(b, g, along ? -HALF : s[2] - SWEEP_GAP, along ? s[2] - SWEEP_GAP : -HALF, along ? HALF : s[2] + SWEEP_GAP, along ? s[2] + SWEEP_GAP : HALF, Flora.alpha(Flora.LEAF, .24 * k));
            var f = Flora.of(b).line(.03);
            for (int side = -1; side <= 1; side += 2) {
                double a = s[2] + side * SWEEP_GAP, e = side * (HALF + .2);
                if ((e - a) * side < .3) continue;
                int parts = Math.max(3, (int) Math.ceil(Math.abs(e - a) / .8));
                for (int vine = 0; vine < 3; vine++) {
                    Vec3[] path = new Vec3[parts + 1];
                    for (int j = 0; j <= parts; j++) {
                        double u = a + (e - a) * j / parts, up = (.25 + .62 * vine + .24 * Math.sin(j * 1.7 + vine * 2 + t * .35)) * k, off = .22 * Math.sin(j * 1.3 + vine * 2.1 + t * .5);
                        path[j] = along ? g.place(at + off, up, u) : g.place(u, up, at + off);
                    }
                    FloweryVfx.bramble(b, f, path, .12 * k, 1.1, vine == 1 ? Flora.LEAF : Flora.VINE, seed + vine * 31L + side);
                }
                b.at(along ? g.place(at, .95 * k, a) : g.place(a, .95 * k, at), along ? 90 : 0);
                f.line(.025).flower(.36 * k, 6, t * 9, 0xffff5f8a, Flora.WHITE).line(.03);
                b.pop();
            }
        }
    }

    /** 4: facas aparecem na borda, miram e disparam. */
    private static void knives(Board b, Ground g, long seed, double t) {
        for (int i = 0; i < KNIVES; i++) {
            double age = t - knifeAt(i) - KNIFE_WARN;
            if (age < -KNIFE_WARN || age > KNIFE_RUN) continue;
            var k = knife(seed, i);
            double in = (age + KNIFE_WARN) / KNIFE_WARN, go = age < 0 ? -.7 * ease(in) : 2 * KNIFE_FAR * age / KNIFE_RUN, turn = Math.toDegrees(Math.atan2(-k[2], k[3]));
            if (age < 1) {
                b.at(g.place(k[0], .09, k[1]), turn);
                Flora.of(b).line(0).box(-.035, 0, -2 * KNIFE_FAR * ease(in * 1.6), .035, .01, 0, Flora.alpha(RED, .55));
                b.pop();
            }
            b.at(g.place(k[0] + k[2] * go, .95, k[1] + k[3] * go), turn);
            FloweryVfx.knife(Flora.of(b).line(.022).turn(Axis.XP, -90).turn(Axis.YP, age < 0 ? (1 - ease(in * 1.4)) * 540 : 0).scale(2.1 * pop(in * 2) * (1 - ease((age - KNIFE_RUN + 2) / 2))));
            b.pop();
        }
    }

    /** 5: os seis amigos em volta da caixa atiram em espiral. */
    private static void friends(Board b, Ground g, long seed, double t) {
        double k = pop(t / 9) * (1 - ease((t - 64) / 10));
        for (int n = 0; n < 6; n++) {
            var at = friend(n);
            double beat = Math.max(0, Math.sin((t - 12) * .9 + n));
            FloweryVfx.friend(b, n, g.place(at[0], 1.25 + .15 * Math.sin(t * .2 + n), at[1]), Math.toDegrees(at[2]) + 90, (.55 + .10 * beat) * k, b.now());
        }
        for (int i = 0; i < SHOTS; i++) {
            double age = t - shotAt(i);
            if (age < 0 || age > SHOT_LIFE + 4) continue;
            var p = shot(seed, i, t);
            double size = .19 * pop(age / 3) * (1 - ease((age - SHOT_LIFE) / 4));
            b.at(g.place(p[0], .85, p[1]), 0);
            Flora.of(b).line(.03).turn(Axis.YP, t * 16 + i * 40).turn(Axis.ZP, 30).ball(size, size * .62, size * 1.25, 6, 4, i % 3 == 0 ? Flora.WHITE : Flora.FRIEND[i % 6]);
            b.pop();
        }
    }

    /** 6: luvas gigantes caem do ceu e amassam pedacos da caixa. */
    private static void gloves(Board b, Ground g, long seed, double t) {
        for (int w = 0; w < PUNCH_AT.length; w++) {
            double age = t - PUNCH_AT[w];
            if (age < -PUNCH_WARN || age > 13) continue;
            for (var r : punches(seed, w)) {
                if (age < 1) warn(b, g, r[0], r[1], r[2], r[3], alarm((age + PUNCH_WARN) / PUNCH_WARN));
                boolean wide = r[2] - r[0] > HALF + 1, deep = r[3] - r[1] > HALF + 1;
                for (int n = 0; n < (wide || deep ? 2 : 1); n++) {
                    double x = (r[0] + r[2]) / 2 + (wide ? (n * 2 - 1) * HALF / 2 : 0), z = (r[1] + r[3]) / 2 + (deep ? (n * 2 - 1) * HALF / 2 : 0);
                    // Espera no alto, recua um pouco, desce, achata no chao e volta.
                    double in = ease((age + PUNCH_WARN) / 7), drop = Math.clamp((age + 3) / 3, 0, 1), up = age < 0 ? 7.2 + 1.2 * ease((age + 8) / 5) - 8.4 * drop * drop : 7 * Pen.in((age - 5) / 8), flat = age < 0 ? 1 + .25 * drop : 1 - .35 * Math.exp(-age * .5) * Math.cos(age * 1.1);
                    double k = 1.75 * in * (1 - ease((age - 8) / 5));
                    if (k < .03) continue;
                    Vec3 o = g.place(x, Math.max(0, up) + 1.5 * k / 1.75 * flat, z), see = b.eye().subtract(o);
                    b.at(o, Math.toDegrees(Math.atan2(-see.x, see.z)));
                    b.pose().scale((float) (k * 1.22 / Math.sqrt(flat)), (float) (k * flat), (float) (k * 1.22 / Math.sqrt(flat)));
                    FloweryVfx.fist(Flora.of(b).line(.05), (w + n) % 2 == 0 ? 0xffff6a2e : 0xff3f6bff);
                    b.pop();
                }
            }
        }
    }

    /** 7: sete aneis de petalas, um de cada cor, fecham com um vao. No fim o chao fica branco e estoura. */
    private static void rings(Board b, Ground g, long seed, double t) {
        for (int i = 0; i < 7; i++) {
            double age = t - RING_AT - i * RING_STEP;
            if (age < -5 || age > RING_RUN) continue;
            double r = ringAt(i, t), gap = ringGap(seed, i), k = pop((age + 5) / 5) * (1 - ease((age - RING_RUN + 4) / 4));
            int count = Math.max(8, (int) (Math.TAU * r / .42));
            for (int j = 0; j < count; j++) {
                double w = j * Math.TAU / count + t * .01;
                if (Math.abs(wrap(w - gap)) < RING_GAP) continue;
                double x = Math.cos(w) * r, z = Math.sin(w) * r;
                b.at(g.place(x, 0, z), Math.toDegrees(w) + 90);
                Flora.of(b).line(.025).turn(Axis.XP, 14).prism(.16 * k, .02, 0, (.95 + .25 * Math.sin(j * 1.9 + t * .5)) * k, 4, j % 6 == 0 ? Flora.WHITE : Flora.SEVEN[i]);
                b.pop();
            }
        }
        double boom = t - BLAST_AT;
        if (boom < -1 || boom > 16) return;
        // A coluna branca com a borda das sete cores.
        double k = pop((boom + 1) / 3), fade = 1 - ease((boom - 3) / 11);
        b.at(g.place(0, 0, 0), 180);
        var f = Flora.of(b).line(0).shaded(false).fade(fade * .86);
        f.box(-HALF * k, 0, -HALF * k, HALF * k, 15 * out((boom + 1) / 6), HALF * k, Flora.WHITE);
        for (int i = 0; i < 7; i++) { double h = (HALF + .15 + .22 * i) * k; f.fade(fade * .30).box(-h, 0, -h, h, (14 - 1.5 * i) * out((boom + 1) / (6 + i)), h, Flora.SEVEN[i]); }
        f.fade(1).shaded(true);
        b.pop();
    }

    // ---------------------------------------------------------------- avisos curtos
    static void stung(Fx f) {
        Vec3 o = f.from();
        boolean hurt = f.to().x > 0;
        long seed = f.start() * 13 + (long) (o.x * 50);
        FxStage.play(o, 14, (p, t) -> {
            FloweryFx.star(p, o, hurt ? 1.5 : .8, .5, t / 7);
            p.ink(f.n() == 0 ? Ramp.WHITE : FloweryFx.seven(f.n() - 1), 1, 0);
            p.sparks(o, Pen.UP, 3.1, 10, 2, t, 12, .035, seed);
            double k = t / 9;
            if (k < 1) { p.ink(FloweryFx.seven(f.n()), 1, ease(k)).seed(seed); p.ring(o, p.right, p.up, .3 + 1.3 * out(k), .2 * (1 - k) + .02); }
        });
    }

    static void recruit(Fx f, Entity e) {
        Vec3 from = f.from(), to = f.to();
        double late = Math.max(0, f.start() - level.getGameTime());
        long seed = f.start() + f.n() * 77L;
        Ramp c = new Ramp[]{Ramp.THUNDER, Ramp.JADE, Ramp.FIRE, Ramp.WIND, Ramp.SPARK, Ramp.GUARD}[f.n() % 6];
        FxStage.play(from, late, 26, (p, t) -> {
            FloweryFx.star(p, from.add(0, 1, 0), 1.6, .2, t / 9);
            FloweryFx.petals(p, from.add(0, 1, 0), Pen.UP, 18, 2.2, .13, true, t, 24, seed);
            // Um arco de luz leva o bicho ate a fonte.
            for (int i = 0; i < 16; i++) {
                double u = t / 8 - i * .05, k = 1 - ease((t - 8) / 10);
                if (u < 0 || u > 1 || k <= 0) continue;
                Vec3 a = from.lerp(to, u).add(0, 1 + 3 * Math.sin(Math.PI * u), 0), z = from.lerp(to, Math.min(1, u + .07)).add(0, 1 + 3 * Math.sin(Math.PI * Math.min(1, u + .07)), 0);
                p.ink(i % 2 == 0 ? Ramp.WHITE : c, k);
                p.streak(a, z, .10 * (1 - i / 18.0));
            }
        });
        FxStage.play(to, late + 7, 20, (p, t) -> {
            for (int i = 0; i < 2; i++) { double k = (t - i * 2) / 14; if (k > 0 && k < 1) { p.ink(i == 0 ? Ramp.WHITE : c, 1, ease(k)).seed(seed + i); p.ring(to.add(0, .15, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), .3 + 1.9 * out(k), .25 * (1 - k) + .02); } }
            FloweryFx.petals(p, to.add(0, .4, 0), Pen.UP, 14, 1.6, .12, true, t, 20, seed + 5);
        });
    }

    /** Ele volta: o coracao quebrado se junta e sete aneis abrem. */
    static void again(Fx f, Entity e) {
        Vec3 o = f.from();
        FxStage.play(o, 40, (p, t) -> {
            FloweryFx.star(p, o.add(0, 1.1, 0), 3, .4, (t - 10) / 14);
            for (int i = 0; i < 7; i++) { double k = (t - 10 - i * 1.2) / 15; if (k > 0 && k < 1) { p.ink(FloweryFx.seven(i), 1, ease(k)).seed(i); p.ring(o.add(0, 1.1, 0), p.right, p.up, .4 + (2 + .4 * i) * out(k), .25 * (1 - k) + .02); } }
            FloweryFx.petals(p, o.add(0, 1, 0), Pen.UP, 34, 3.4, .14, true, t - 10, 30, f.start());
        });
        PaperStage.play(34, (b, t) -> {
            double join = ease((t - 3) / 7), fade = 1 - ease((t - 24) / 9);
            Vec3 at = e.getPosition(b.partial()).add(0, e.getBbHeight() + .8 + .1 * Math.sin(t * .3), 0);
            if (e == MC.player && SkillEffects.firstPerson()) at = e.getEyePosition(b.partial()).add(e.getViewVector(b.partial()).scale(2.2));
            for (int s = -1; s <= 1; s += 2) {
                double off = s * .35 * (1 - join);
                b.at(at, MC.gameRenderer.getMainCamera().getYRot() + 180);
                heart(Flora.of(b).go(off, 0, 0).turn(Axis.ZP, s * -18 * (1 - join)).scale((join < 1 ? .8 : 1 + .25 * Math.max(0, Math.sin((t - 10) * .8))) * fade), .34, join < 1 ? 0xff8a1f30 : RED);
                b.pop();
                if (join >= 1) break;
            }
        });
    }

    /** A faca que ele crava: desce com a mao, entra no chao e racha em sete cores. */
    static void plunge(Fx f, Entity actor) {
        double way = actor.getYRot();
        Vec3 look = Vec3.directionFromRotation(0, (float) way), o = f.from().add(look.scale(1.3)), run = f.to().subtract(o);
        FxStage.play(o, PLUNGE_AT, (p, t) -> FloweryFx.gather(p, actor.getPosition(p.partial()).add(0, 1.3, 0), 9, ease(t / 10), f.start()));
        PaperStage.play(PLUNGE_AT + 14, (b, t) -> {
            Vec3 body = actor.getPosition(b.partial());
            double lift = t < 7 ? 0 : t < PLUNGE_AT - 5 ? 1.5 * out((t - 7) / 7) : 1.5 * (1 - Pen.in((t - PLUNGE_AT + 5) / 5)), stab = Pen.in((t - PLUNGE_AT + 5) / 5), size = 2.1 * pop(t / 7) * (1 - ease((t - PLUNGE_AT - 4) / 8));
            if (size < .03) return;
            Vec3 held = body.add(look.scale(.45)).add(0, 2.25 + lift, 0), at = held.lerp(o.add(0, .75, 0), stab);
            b.at(at, way);
            FloweryVfx.knife(Flora.of(b).line(.03).edge(Flora.rainbow(b.now() / 3)).turn(Axis.XP, 180 - 14 * (1 - stab)).turn(Axis.YP, t < 8 ? (1 - out(t / 8)) * 720 : 0).scale(size));
            b.pop();
            double crack = t - PLUNGE_AT;
            // A rachadura corre pelo chao ate onde a fonte vai nascer.
            if (crack > 0) for (int i = 0; i < 9; i++) {
                double u = i / 9.0, k = Pen.ease((crack / 5 - u) * 4), side = .30 * (i % 2 == 0 ? 1 : -1), long0 = run.horizontalDistance() / 9;
                if (k <= 0) continue;
                b.at(o.add(run.scale(u)).add(0, .07, 0), Math.toDegrees(Math.atan2(-run.x, run.z)));
                Flora.of(b).line(0).shaded(false).go(side * .5, 0, 0).turn(Axis.YP, side * 110).box(-.12, 0, -long0 * 1.3 * k, .12, .012, 0, Flora.rainbow(b.now() / 4 + i));
                b.pop();
            }
            if (crack > 0) for (int i = 0; i < 12; i++) {
                double w = i * Math.TAU / 12 + .2, far = (2.2 + 1.5 * (i % 3)) * out(crack / 6);
                b.at(o.add(0, .06, 0), Math.toDegrees(w));
                Flora.of(b).line(0).shaded(false).box(-.05, 0, -far, .05, .012, -.2, Flora.SEVEN[i % 7]);
                b.pop();
            }
        });
    }

    // ---------------------------------------------------------------- faixa dos turnos
    /** De quem e a vez, para todo mundo perto da fonte, com o tempo correndo e o lacre embaixo. */
    private static void bar(RenderGuiEvent.Post e) {
        world();
        if (MC.player == null || MC.options.hideGui || level == null) return;
        for (var d : OPEN.values()) {
            var s = d.s;
            boolean owner = s.owner().equals(MC.player.getUUID());
            if (d.closed >= 0 || !owner && MC.player.position().distanceTo(s.at()) > RADIUS + 6) continue;
            double now = now(), t = now - s.since();
            boolean his = s.phase() == HIS, caught = his && has(s.captives(), MC.player.getId()), start = s.round() == 0;
            String key = start ? "open" : owner ? his ? "yours" : "theirs" : caught ? "dodge" : his ? "his" : "free";
            GuiGraphics g = e.getGuiGraphics();
            var words = Component.translatable("fightingarts.flowery.turn." + key);
            int w = Math.max(120, MC.font.width(words) + 16), x = g.guiWidth() / 2, y = 26 - (int) (10 * (1 - ease(t / 5)));
            int line = owner == his && !start ? GREEN : caught ? RED : his ? 0xffb56bff : 0xfff2f7ff;
            double left = Math.clamp(1 - t / Math.max(1, s.length()), 0, 1);
            g.fill(x - w / 2 - 2, y - 2, x + w / 2 + 2, y + 16, line);
            g.fill(x - w / 2, y, x + w / 2, y + 14, 0xff050508);
            g.fill(x - w / 2 + 2, y + 11, x - w / 2 + 2 + (int) ((w - 4) * left), y + 13, line);
            g.drawCenteredString(MC.font, words, x, y + 2, 0xffffffff);
            // Os golpes que faltam para fechar a fonte.
            for (int i = 0; i < SEAL; i++) {
                int px = x - SEAL * 4 + i * 8 + 1;
                g.fill(px - 1, y + 18, px + 6, y + 23, 0xff050508);
                g.fill(px, y + 19, px + 5, y + 22, i < s.seal() ? Flora.SEVEN[i % 7] : 0xff2a2d3a);
            }
            return;
        }
    }
}
