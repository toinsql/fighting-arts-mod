package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.FightingArts;
import fightingarts.Saque;
import fightingarts.SantoryuSkills;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import static fightingarts.Saque.*;

/** Teclas, camera das cenas, titulo e bolas da HUD. Nada aqui decide dano. */
public final class SaqueClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SEALS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/saque_seals.png");
    private static final Map<UUID, Status> STATES = new HashMap<>();
    private static final Map<UUID, Trail> TRAILS = new HashMap<>();
    private static final Map<UUID, Stitch> STITCHES = new HashMap<>();
    private static ClientLevel level;
    /** Viagem que ja recebeu o aviso de tecla solta. */
    private static long released = Long.MIN_VALUE;
    private static CameraType previous;
    /** O caminho que a camera do proprio jogador ainda deve depois de um teleporte. */
    private static Vec3 debt = Vec3.ZERO;
    private static double debtStart, debtTicks = 1;
    /** O corte sendo riscado: onde comecou e onde a ponta esta, de -1 a 1. */
    private static boolean drawing;
    private static double startX, startY, brushX, brushY;
    /** O corte que ja foi mandado, pelo tick em que a skill comecou. */
    private static long sent = Long.MIN_VALUE;

    /** Pontos em que o corpo apareceu durante a viagem. */
    static final class Trail {
        final long start;
        final List<Vec3> points = new ArrayList<>();
        final List<Long> times = new ArrayList<>();
        Vec3 before = Vec3.ZERO, offset = Vec3.ZERO;
        long at;
        int hop;

        Trail(long start) { this.start = start; }
    }

    /** O caminho da skill 5. */
    record Stitch(long start, Vec3[] at) {}

    private SaqueClient() {}

    static void install() {
        Saque.status = s -> {
            world();
            if (level == null) return;
            var old = STATES.put(s.actor(), s);
            if (level.getPlayerByUUID(s.actor()) instanceof AbstractClientPlayer p
                    && (old == null || old.action() != s.action() || old.start() != s.start() || old.combo() != s.combo())) SaqueAnimation.observe(p, s);
        };
        Saque.effects = f -> {
            world();
            if (level != null) arrive(f);
            SaqueVfx.start(f);
        };
        Saque.slices = s -> {
            world();
            SaqueVfx.slice(s);
        };
        Saque.pieces = p -> {
            world();
            SaquePieces.add(p);
        };
        SaquePieces.install();
        NeoForge.EVENT_BUS.addListener(SaqueClient::hint);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.client.event.ViewportEvent.ComputeFov e) -> {
            if (e.usedConfiguredFov()) fov = e.getFOV();
        });
        // O corpo aparece fora do lugar do jogador na viagem, no zigue-zague e nos golpes.
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre e) -> shift(e, 1));
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Post e) -> shift(e, -1));
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0;
            if (MC.level != null) for (var p : MC.level.players()) {
                var k = state(p);
                if (k == null || k.action() != CUT && k.action() != RELEASE) continue;
                double t = MC.level.getGameTime() + partial - k.start();
                double dark = k.action() == CUT ? ease(t / 14) : ease((CUT_CLICK + 14 - t) / 12);
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * dark);
            }
            return NIGHT.sample(amount * .62, .5);
        });
        // O ceu e o chao escurecem durante o despertar, para quem esta a ate 36 blocos.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0, impact = timing("enter_mode_full").impact();
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.SAQUE || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .3) / .7) * ease((impact + 1.2 - t) / 1.0));
            }
            return NIGHT.sample(amount * .72, .5);
        });
    }

    /** Cor do ceu no despertar e no corte (vermelho, verde, azul de 0 a 1), raio e borda em blocos. */
    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(0.28, 0.03, 0.06), 36, 9);

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        STATES.clear();
        TRAILS.clear();
        STITCHES.clear();
        SaquePieces.clear();
        debt = Vec3.ZERO;
        drawing = false;
    }

    static Status state(Entity p) { return p == null ? null : STATES.get(p.getUUID()); }

    static void changed(StyleState s) {
        if (s.style() == StyleId.SAQUE && !s.phase().equals("OFF") && !s.phase().equals("SHEATHING")) return;
        TRAILS.remove(s.playerId());
        STITCHES.remove(s.playerId());
        if (MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof AbstractClientPlayer p) SaqueAnimation.forget(p);
    }

    public static boolean equipped() {
        var s = StyleClient.local();
        return s != null && s.style() == StyleId.SAQUE && !s.phase().equals("OFF");
    }

    /** Teclas 1 a 9. A viagem dura enquanto a 4 estiver apertada, e a 7 de novo desiste do corte. */
    static void keys() {
        var s = StyleClient.local();
        var slots = MC.options.keyHotbarSlots;
        for (int i = 0; i < 9; i++) while (slots[i].consumeClick()) {
            int n = i + 1;
            if (!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(), n) || SlowView.slowed()) continue;
            input(n == CUT && acting(CUT) ? GIVE_UP : n);
        }
    }

    static boolean acting(int action) {
        var k = state(MC.player);
        return k != null && k.action() == action && equipped();
    }

    static void tick() {
        world();
        if (level == null || MC.player == null) {
            if (previous != null) MC.options.setCameraType(previous);
            previous = null;
            drawing = false;
            return;
        }
        long now = level.getGameTime();
        for (var p : level.players()) follow(p, now);
        var k = state(MC.player);
        boolean travelling = acting(VOYAGE), aiming = acting(CUT);
        if (travelling || aiming) {
            if (previous == null) previous = MC.options.getCameraType();
            MC.options.setCameraType(travelling ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            if (travelling && released != k.start() && (MC.screen != null || !MC.options.keyHotbarSlots[VOYAGE - 1].isDown())) {
                released = k.start();
                input(LET_GO);
            }
        } else if (previous != null) {
            MC.options.setCameraType(previous);
            previous = null;
        }
        // O cursor fica solto enquanto o circulo espera o risco.
        if (!aiming) {
            drawing = false;
            if (MC.screen instanceof SaqueBrushScreen) MC.setScreen(null);
        } else if (MC.screen == null && MC.getOverlay() == null) MC.setScreen(new SaqueBrushScreen());
    }

    /** Skills em que o jogador nao anda. O servidor tambem segura com still(). */
    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return switch (k.action()) {
            case RUSH -> age < RUSH_AT + 2;
            case RETREAT -> age < BACK_AT + 5;
            case STOMP -> true;
            case VOYAGE, CUT, RELEASE -> true;
            case ZIGZAG -> age < ZIG_FROM + ZIGS * ZIG_EVERY + 2;
            case FANGS -> age < BITE_AT + 2;
            default -> false;
        };
    }

    /** O proprio jogador voa na viagem e flutua devagar enquanto risca o corte. Roda antes do passo de cada tick. */
    static void movement() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return;
        long age = level.getGameTime() - k.start();
        if (k.action() == VOYAGE) {
            double speed = switch (StyleClient.local().mode()) { case SIMPLE -> .60; case COMMON -> .68; default -> .82; };
            Vec3 want = MC.player.getLookAngle().scale(speed * Math.min(1, .4 + age * .15));
            MC.player.setDeltaMovement(MC.player.getDeltaMovement().lerp(want, .7));
        } else if (k.action() == CUT || k.action() == RELEASE && age < CUT_CLICK) {
            double rise = k.action() == CUT && age < 18 ? .16 * (1 - age / 18.0) : .010 * Math.cos(age * .13);
            MC.player.setDeltaMovement(MC.player.getDeltaMovement().multiply(.6, 0, .6).add(0, rise, 0));
        }
    }

    // ---------------------------------------------------------------- mira do corte
    /** Enquanto o cursor esta solto quem gira a camera e a borda do circulo. Depois do corte ela gira devagar. */
    public static double turning() { return acting(CUT) ? 0 : acting(RELEASE) ? .25 : 1; }

    /** Abertura vertical da camera, em graus, no ultimo quadro. */
    static double fov = 70;

    /** O cursor esta solto para riscar o corte. */
    public static boolean brushing() { return MC.screen instanceof SaqueBrushScreen; }

    private static boolean waiting() { return acting(CUT) && sent != state(MC.player).start(); }

    /** O botao desceu num ponto do circulo. */
    static void start(double x, double y) {
        if (!waiting()) return;
        drawing = true;
        brush(x, y);
        startX = brushX;
        startY = brushY;
    }

    /** O cursor andou. A ponta do risco nao sai do circulo. */
    static void brush(double x, double y) {
        if (!drawing || !waiting()) return;
        double far = Math.max(1, Math.hypot(x, y));
        brushX = x / far;
        brushY = y / far;
    }

    /** O botao subiu: corta, ou apaga um risco curto demais. O risco fica na tela ate o servidor responder. */
    public static void drop() {
        if (!drawing || !waiting()) return;
        if (chord(startX, startY, brushX, brushY) == null) {
            drawing = false;
            return;
        }
        sent = state(MC.player).start();
        release((float) startX, (float) startY, (float) brushX, (float) brushY);
    }

    /** O risco do proprio jogador, ou null. */
    static double[] line() { return drawing ? new double[]{startX, startY, brushX, brushY} : null; }

    /** Para os testes e as fotos riscarem sem mouse. */
    public static void pose(double ax, double ay, double bx, double by) {
        drawing = true;
        startX = ax;
        startY = ay;
        brushX = bx;
        brushY = by;
    }

    private static void hint(RenderGuiEvent.Post e) {
        if (!acting(CUT) || MC.options.hideGui || !(MC.screen instanceof SaqueBrushScreen)) return;
        var g = e.getGuiGraphics();
        double t = level.getGameTime() + (double) SkillEffects.partial() - state(MC.player).start();
        int a = (int) (255 * ease(t / 8));
        if (a < 12) return;
        var text = drawing ? Component.translatable("fightingarts.saque.let_go") : Component.translatable("fightingarts.saque.draw", MC.options.keyHotbarSlots[CUT - 1].getTranslatedKeyMessage());
        int wide = MC.font.width(text) / 2 + 6;
        g.fill(g.guiWidth() / 2 - wide, (int) (g.guiHeight() * .72) - 4, g.guiWidth() / 2 + wide, (int) (g.guiHeight() * .72) + 17, a * 5 / 9 << 24 | 0x10040a);
        g.drawCenteredString(MC.font, text, g.guiWidth() / 2, (int) (g.guiHeight() * .72), a << 24 | 0xfff1ea);
        // O tempo que ainda resta para riscar.
        int half = 46, y = (int) (g.guiHeight() * .72) + 12;
        double left = Math.clamp(1 - t / LIMIT, 0, 1);
        g.fill(g.guiWidth() / 2 - half, y, g.guiWidth() / 2 + half, y + 2, a / 2 << 24);
        g.fill(g.guiWidth() / 2 - (int) (half * left), y, g.guiWidth() / 2 + (int) (half * left), y + 2, a << 24 | CombatHud.accent(StyleId.SAQUE));
    }

    // ---------------------------------------------------------------- onde o corpo aparece
    private static void arrive(Fx f) {
        if (!(level.getEntity(f.actor()) instanceof LivingEntity p)) return;
        if (f.kind() == Effect.BLINK) {
            glide(p, f.from(), f.to(), f.n());
        } else if (f.kind() == Effect.ZIGZAG) {
            Vec3[] at = new Vec3[ZIGS + 2];
            for (int i = 0; i < at.length; i++) at[i] = zig(level, p, f.from(), f.to(), i);
            STITCHES.put(p.getUUID(), new Stitch(f.start(), at));
            glide(p, f.from(), f.to(), ZIGS * ZIG_EVERY);
        }
    }

    private static void glide(LivingEntity p, Vec3 from, Vec3 to, int ticks) {
        if (p == MC.player) {
            debt = from.subtract(to);
            debtStart = level.getGameTime() + (double) SkillEffects.partial();
            debtTicks = Math.max(1, ticks);
        } else {
            // Os outros veem o salto na hora, sem o corpo correndo entre os dois lugares.
            p.setPos(to);
            p.xo = p.xOld = to.x;
            p.yo = p.yOld = to.y;
            p.zo = p.zOld = to.z;
            p.lerpTo(to.x, to.y, to.z, p.getYRot(), p.getXRot(), 1);
        }
    }

    /** Quanto a camera do proprio jogador ainda esta atras do corpo. */
    public static Vec3 cameraShift(float partial) {
        if (level == null || debt == Vec3.ZERO) return Vec3.ZERO;
        double k = (level.getGameTime() + (double) partial - debtStart) / debtTicks;
        if (k >= 1 || k < 0) {
            debt = Vec3.ZERO;
            return Vec3.ZERO;
        }
        return debt.scale(Math.pow(1 - k, 3));
    }

    static Trail trail(Entity p) { return TRAILS.get(p.getUUID()); }

    private static void follow(AbstractClientPlayer p, long now) {
        var k = state(p);
        if (k == null || k.action() != VOYAGE) {
            TRAILS.remove(p.getUUID());
            return;
        }
        var trail = TRAILS.get(p.getUUID());
        if (trail == null || trail.start != k.start()) {
            TRAILS.put(p.getUUID(), trail = new Trail(k.start()));
            trail.points.add(p.position());
            trail.times.add(now);
            trail.hop = -1;
        }
        int i = (int) (now - k.start()) / HOP;
        if (i == trail.hop || i < 0) return;
        trail.hop = i;
        Vec3 from = p.position().add(trail.offset);
        Vec3 look = p.getLookAngle(), at = beside(level, p, p.position().add(look.scale(1.4)), fightingarts.SaqueSkills.turned(p.getYRot(), hop(k.start() * 31 + p.getId(), i)));
        SaqueVfx.vanish(p, from, 11, i);
        trail.before = trail.offset;
        trail.offset = at.subtract(p.position());
        trail.at = now;
        trail.points.add(at);
        trail.times.add(now);
        if (trail.points.size() > 6) {
            trail.points.removeFirst();
            trail.times.removeFirst();
        }
    }

    /** Onde o corpo e desenhado, visto do lugar em que o jogador esta. */
    static Vec3 body(AbstractClientPlayer p, float partial) {
        var k = state(p);
        if (k == null || k.action() == 0 || level == null) return Vec3.ZERO;
        double now = level.getGameTime() + (double) partial, t = now - k.start();
        if (k.action() == VOYAGE) {
            var trail = TRAILS.get(p.getUUID());
            return trail == null ? Vec3.ZERO : trail.before.lerp(trail.offset, ease((now - trail.at) / .7));
        }
        if (k.action() == ZIGZAG) {
            var stitch = STITCHES.get(p.getUUID());
            double s = stitch == null ? -1 : now - stitch.start;
            if (s < 0 || s >= (ZIGS + 1) * ZIG_EVERY) return Vec3.ZERO;
            int i = (int) (s / ZIG_EVERY);
            return stitch.at[i].lerp(stitch.at[i + 1], ease((s - i * ZIG_EVERY) / .8)).subtract(p.getPosition(partial));
        }
        if (k.action() == BASIC) {
            // O golpe simples tambem pisca: o corpo some, aparece um passo a frente e volta.
            int combo = Math.clamp(k.combo(), 1, 3);
            double at = new double[]{0, 1, 1, 3}[combo], back = new double[]{0, 4.5, 4.5, 9}[combo];
            return Vec3.directionFromRotation(0, p.getViewYRot(partial)).scale(.75 * ease((t - at + .5) / .7) * (1 - ease((t - back) / 2)));
        }
        return Vec3.ZERO;
    }

    private static void shift(RenderPlayerEvent e, int way) {
        if (!(e.getEntity() instanceof AbstractClientPlayer p) || STATES.isEmpty()) return;
        Vec3 by = body(p, e.getPartialTick());
        if (by != Vec3.ZERO) e.getPoseStack().translate(by.x * way, by.y * way, by.z * way);
    }

    // ---------------------------------------------------------------- cenas
    /** Lugar da camera nas cenas de entrada: angulo em volta do jogador, distancia, altura. t em segundos. */
    static double[] camera(float heading, Vec3 feet, StyleState s, double t) {
        double angle = heading, distance, focus, rise, shake = 0;
        if (s.phase().equals(StyleService.AWAKENING)) {
            double hit = timing("enter_mode_full").impact(), near = ease(t / (hit * .8)), after = ease((t - hit) / 1.1);
            angle += 40 - 70 * ease(t / hit) + 20 * after;
            distance = 4.2 - 2.0 * near + 2.4 * after;
            focus = 1.0 + .15 * near;
            rise = .9 - .6 * near + .7 * after;
            if (t >= hit) shake = 1 - ease((t - hit) / .5);
        } else if (s.phase().equals("UPGRADING")) {
            double k = ease(t / 1.2);
            angle += 48 * (1 - k) - 14;
            distance = 2.9 + .5 * Math.sin(k * Math.PI);
            focus = 1.05;
            rise = .45;
        } else {
            double draw = timing("enter_mode_common").out()[0], turn = ease(t / 1.4), flash = ease((t - draw + .05) / .14);
            angle += 40 - 78 * turn + 30 * flash;
            distance = 2.7 + .5 * turn - .75 * flash + .5 * ease((t - draw - .2) / .8);
            focus = 1.12;
            rise = .30 + .25 * turn - .2 * flash;
            if (t >= draw) shake = .4 * (1 - ease((t - draw) / .25));
        }
        double yaw = Math.toRadians(angle);
        rise += Math.sin(t * 121) * shake * .10;
        return new double[]{feet.x - Math.sin(yaw) * distance, feet.y + focus + rise, feet.z + Math.cos(yaw) * distance,
                angle + 180 + Math.sin(t * 93) * shake * 2.1, Math.toDegrees(Math.atan2(rise, distance))};
    }

    /** Folha de icones: 4 colunas e 2 linhas de 32 pixels. 0 a 6 sao as teclas 1 a 7 e 7 e o emblema. */
    private static void icon(GuiGraphics g, int cell, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(SEALS, x, y, size, size, cell % 4 * 32, cell / 4 * 32, 32, 32, 128, 64);
    }

    /** Emblema e nome do estilo no fim da cena. */
    static void title(GuiGraphics g, StyleState s, double t) {
        boolean wake = s.phase().equals(StyleService.AWAKENING);
        double length = seconds(s.phase(), s.mode()), end = wake ? timing("enter_mode_full").impact() + .12 : length - (s.phase().equals("UPGRADING") ? .35 : .75);
        float a = (float) (ease((t - end) / .18) * ease((length + (wake ? .6 : .9) - t) / .35));
        if (a < .04) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 10 + 6, slide = (int) (7 * (1 - ease((t - end) / .25)));
        var name = Component.translatable(wake ? "fightingarts.saque.awake" : "fightingarts.saque.name");
        int half = MC.font.width(name) / 2, light = CombatHud.light(StyleId.SAQUE), accent = CombatHud.accent(StyleId.SAQUE);
        g.setColor(1, 1, 1, a);
        icon(g, 7, x - 20, y - 6 - slide, 40);
        g.setColor(1, 1, 1, 1);
        int reach = (int) (54 * ease((t - end - .05) / .4)), color = (int) (a * 190) << 24 | (wake ? accent : light);
        g.fill(x - half - 8 - reach, y + 40, x - half - 8, y + 41, color);
        g.fill(x + half + 8, y + 40, x + half + 8 + reach, y + 41, color);
        g.drawCenteredString(MC.font, name, x, y + 36, (int) (a * 255) << 24 | (wake ? accent : light));
    }

    // ---------------------------------------------------------------- HUD
    static List<CombatHud.Skill> row(StyleState style, SantoryuSkills.Status shared, double now) {
        var row = new ArrayList<CombatHud.Skill>();
        var k = state(MC.player);
        if (k == null) return row;
        boolean simple = style.mode() == StyleMode.SIMPLE;
        for (int key = 1; key <= 7; key++) {
            if (!enabled(style.mode(), key)) continue;
            int cell = key - 1;
            // A viagem gasta por segundo.
            String cost = simple ? "" : move(key).energy() + (key == VOYAGE ? "/s" : "");
            boolean running = k.action() == key || key == VOYAGE && k.action() == EXIT || key == CUT && k.action() == RELEASE;
            row.add(new CombatHud.Skill(key, (g, x, y, size) -> icon(g, cell, x - 2, y - 2, size + 4), Math.max(0, k.ready()[key] - now), move(key).cooldown(),
                    cost, simple ? shared.hasSimpleCharge(now) : shared.energy() >= move(key).energy(),
                    running));
        }
        return row;
    }

    /** A bolinha enche enquanto a lamina descansa. Cheia, o proximo golpe sai mais forte. */
    static void tools(List<CombatHud.Tool> tools, double now) {
        var k = state(MC.player);
        if (k == null) return;
        double rest = k.calm() == 0 ? 0 : Math.clamp(1 - (k.calm() - now) / REST, 0, 1);
        tools.add(new CombatHud.Tool((g, x, y, size) -> icon(g, 7, x - 1, y - 1, size + 2), "", rest, rest >= 1 || k.keen(), -1));
    }
}
