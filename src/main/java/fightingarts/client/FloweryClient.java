package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.FightingArts;
import fightingarts.Flowery;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import static fightingarts.Flowery.*;

/** Teclas, camera das cenas, titulo e bolas da HUD. Nada aqui decide dano. */
public final class FloweryClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SEALS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/flowery_seals.png");
    private static final ResourceLocation TRICKS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/flowery_fonte.png");
    private static final Map<UUID, Status> STATES = new HashMap<>();
    private static ClientLevel level;
    private static boolean leaping;
    /** A camera que o jogador usava antes da Ultima Jarona. */
    private static CameraType previous;

    private FloweryClient() {}

    static void install() {
        Flowery.status = s -> {
            world();
            if (level == null) return;
            var old = STATES.put(s.actor(), s);
            if (level.getPlayerByUUID(s.actor()) instanceof AbstractClientPlayer p
                    && (old == null || old.action() != s.action() || old.start() != s.start() || old.combo() != s.combo())) FloweryAnimation.observe(p, s);
        };
        Flowery.effects = f -> {
            world();
            FloweryVfx.start(f);
        };
        PaperStage.add(FloweryVfx::props);
        FloweryDark.install();
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre e) -> { if (gone(e.getEntity())) e.setCanceled(true); });
        // Na Ultima Jarona a camera recua para caber a area inteira.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent e) -> {
            var k = state(MC.player);
            if (k == null || level == null || k.action() != LAST && k.action() != RETURN) return;
            double t = level.getGameTime() + (double) SkillEffects.partial() - k.start();
            e.setDistance(e.getDistance() * (float) (1 + 1.3 * (k.action() == LAST ? ease(t / 22) : 1 - ease(t / 20))));
        });
        NeoForge.EVENT_BUS.addListener(FloweryClient::beat);
        NeoForge.EVENT_BUS.addListener(FloweryVfx::white);
        // O ceu da Ultima Jarona: por do sol, e uma cor nova a cada batida.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double most = 0;
            Vec3 color = FloweryVfx.SKY[0];
            if (MC.level != null) for (var p : MC.level.players()) {
                var k = state(p);
                if (k == null || k.action() != LAST && k.action() != RETURN) continue;
                double t = MC.level.getGameTime() + partial - k.start() + (k.action() == RETURN ? LAST_AT[6] + 4 : 0);
                double amount = DUSK.influence(p.position().distanceTo(viewer)) * ease(t / 14) * ease((LAST_TICKS - t) / 14);
                if (amount <= most) continue;
                most = amount;
                int n = FloweryVfx.clashes(t);
                Vec3 old = n <= 0 ? FloweryVfx.SKY[0] : FloweryVfx.SKY[n - 1], now = FloweryVfx.SKY[Math.max(0, n)];
                double since = n < 0 ? 9 : t - LAST_AT[n];
                color = old.lerp(now, ease(since / 2)).lerp(new Vec3(1, 1, 1), .55 * (1 - ease(since / 4)));
            }
            return most <= 0 ? DUSK.sample(0, 0) : new AwakeningAtmosphere.Sample(color, most * .92, .97);
        });
        // O ceu escurece enquanto as flores giram, para quem esta a ate 36 blocos.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0, impact = timing("enter_mode_full").impact();
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.FLOWERY || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .3) / .7) * ease((impact + 1.2 - t) / 1.0));
            }
            return NIGHT.sample(amount * .78, .5);
        });
    }

    /** Cor do ceu no despertar (vermelho, verde, azul de 0 a 1), raio e borda em blocos. */
    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(.10, .12, .42), 36, 9);

    private static final AwakeningAtmosphere.Profile DUSK = new AwakeningAtmosphere.Profile(new Vec3(.98, .46, .20), 40, 10);

    /** Ele esta sumido: nem corpo, nem aura. */
    static boolean gone(Entity p) {
        var k = state(p);
        if (k == null || level == null || k.action() != LAST) return false;
        long age = level.getGameTime() - k.start();
        return age >= OFF_AT && age < LAST_AT[6] + 3;
    }

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        STATES.clear();
        leaping = false;
    }

    static Status state(Entity p) { return p == null ? null : STATES.get(p.getUUID()); }

    static void changed(StyleState s) {
        if (s.style() == StyleId.FLOWERY && !s.phase().equals("OFF") && !s.phase().equals("SHEATHING")) return;
        if (MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof AbstractClientPlayer p) FloweryAnimation.forget(p);
    }

    public static boolean equipped() {
        var s = StyleClient.local();
        return s != null && s.style() == StyleId.FLOWERY && !s.phase().equals("OFF");
    }

    /** Teclas 1 a 9. O salto espera soltar, para dar tempo de mirar. */
    static void keys() {
        var s = StyleClient.local();
        var slots = MC.options.keyHotbarSlots;
        for (int i = 0; i < 9; i++) while (slots[i].consumeClick()) {
            int n = i + 1;
            // Na vez dele, com a fonte aberta, cada tecla solta um padrao na hora.
            if (FloweryDark.hisTurn(MC.player) && s.phase().equals("ACTIVE") && n <= 7) {
                leaping = false;
                input(n);
                continue;
            }
            if (!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(), n) || SlowView.slowed()) continue;
            var k = state(MC.player);
            // No ar a tecla 4 chama a folha na hora.
            if (n == LEAP && k != null && k.action() == LEAP) input(LEAP);
            else if (n == LEAP) leaping = true;
            else input(n);
        }
        if (leaping && !slots[LEAP - 1].isDown()) {
            leaping = false;
            if (s.phase().equals("ACTIVE") && !DefenseClient.localGuarding()) input(LEAP);
        }
    }

    static boolean aiming() {
        var k = state(MC.player);
        return leaping && equipped() && k != null && k.action() == 0 && k.ready()[LEAP] <= level.getGameTime();
    }

    static void tick() {
        world();
        if (level == null || MC.player == null) {
            if (previous != null) MC.options.setCameraType(previous);
            previous = null;
            return;
        }
        boolean show = equipped() && state(MC.player) != null && (state(MC.player).action() == LAST || state(MC.player).action() == RETURN || state(MC.player).action() == PLUNGE);
        if (show) {
            if (previous == null) previous = MC.options.getCameraType();
            MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (previous != null) {
            MC.options.setCameraType(previous);
            previous = null;
        }
        FloweryVfx.remember();
        if (leaping && (!equipped() || MC.screen != null || !MC.player.isAlive() || !StyleClient.local().phase().equals("ACTIVE"))) leaping = false;
    }

    /** Skills em que o jogador nao anda. O servidor tambem segura com still(). */
    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return switch (k.action()) {
            case LAST -> true;
            case PLUNGE -> age < PLUNGE_AT + 6;
            case FALL -> age < 26;
            case RETURN -> age < 8;
            default -> false;
        };
    }

    // ---------------------------------------------------------------- cenas
    /** Lugar da camera nas cenas de entrada: angulo em volta do jogador, distancia, altura. t em segundos. */
    static double[] camera(float heading, Vec3 feet, StyleState s, double t) {
        double angle = heading, distance, focus, rise, shake = 0;
        if (s.phase().equals(StyleService.AWAKENING)) {
            double hit = timing("enter_mode_full").impact(), near = ease(t / (hit * .8)), after = ease((t - hit) / 1.1);
            angle += 26 - 44 * ease(t / hit) + 18 * after;
            distance = 5.9 - 1.2 * near + .6 * after;
            focus = 1.0 + .15 * near;
            rise = 1.5 - .8 * near + .3 * after;
            if (t >= hit) shake = 1 - ease((t - hit) / .5);
        } else if (s.phase().equals("UPGRADING")) {
            double k = ease(t / 1.2);
            angle += 48 * (1 - k) - 14;
            distance = 2.9 + .5 * Math.sin(k * Math.PI);
            focus = 1.05;
            rise = .45;
        } else {
            double draw = timing("enter_mode_common").draw(), turn = ease(t / 1.4), flash = ease((t - draw + .05) / .14);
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

    /** A segunda folha: 0 a 6 sao os padroes da caixa e 7 e a fonte. */
    private static void trick(GuiGraphics g, int cell, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(TRICKS, x, y, size, size, cell % 4 * 32, cell / 4 * 32, 32, 32, 128, 64);
    }

    /** Quanto da segunda barra encheu, de 0 a 1, ou -1 quando ela nao aparece. */
    static double dark() {
        var s = StyleClient.local();
        var k = state(MC.player);
        return s == null || k == null || s.style() != StyleId.FLOWERY || s.mode() != StyleMode.AWAKENED || FloweryDark.open(MC.player) || k.action() == PLUNGE ? -1 : k.dark() / (double) DARK_FULL;
    }

    /** A segunda barra, embaixo das outras: preta, com as sete cores dentro. Cheia, ela pisca e mostra a tecla. */
    static void second(GuiGraphics g, int x, int y, int wide, double now) {
        double k = dark();
        if (k < 0) return;
        boolean full = k >= 1;
        g.fill(x - 1, y - 1, x + wide + 1, y + 6, full && Math.sin(now * .35) > 0 ? 0xffffffff : 0xff0b0b16);
        g.fill(x, y, x + wide, y + 5, 0xff20222e);
        int fill = (int) Math.round(wide * k);
        for (int i = 0; i < fill; i++) g.fill(x + wide - i - 1, y, x + wide - i, y + 5, Flora.rainbow(i * 7.0 / wide + (full ? now / 5 : now / 40)));
        g.fill(x + wide - fill, y, x + wide, y + 1, 0x80ffffff);
        if (full) CombatHud.plate(g, CombatHud.label(StyleClient.awakeningKey(), 24), x - 9, y - 1, 0xffffffff, 0xff0b0b16);
        else trick(g, 7, x - 15, y - 5, 14);
    }

    /** Emblema e nome do estilo no fim da cena. */
    static void title(GuiGraphics g, StyleState s, double t) {
        boolean wake = s.phase().equals(StyleService.AWAKENING);
        double length = seconds(s.phase(), s.mode()), end = wake ? timing("enter_mode_full").impact() + .12 : length - (s.phase().equals("UPGRADING") ? .35 : .75);
        float a = (float) (ease((t - end) / .18) * ease((length + (wake ? .6 : .9) - t) / .35));
        if (a < .04) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 10 + 6, slide = (int) (7 * (1 - ease((t - end) / .25)));
        var name = Component.translatable(wake ? "fightingarts.flowery.awake" : "fightingarts.flowery.name");
        int half = MC.font.width(name) / 2, light = CombatHud.light(StyleId.FLOWERY), accent = CombatHud.accent(StyleId.FLOWERY);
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
        var fountain = FloweryDark.state(MC.player);
        if (fountain != null && fountain.phase() == fightingarts.FloweryFountain.HIS) {
            for (int key = 1; key <= 7; key++) {
                int cell = key - 1, cost = fightingarts.FloweryTricks.COST[key];
                row.add(new CombatHud.Skill(key, (g, x, y, size) -> trick(g, cell, x - 2, y - 2, size + 4), Math.max(0, fountain.ready()[key] - now), fightingarts.FloweryTricks.WAIT[key],
                        Integer.toString(cost), shared.energy() >= cost, k.action() == CONDUCT && k.combo() == key && now - k.start() < 8));
            }
            return row;
        }
        for (int key = 1; key <= 7; key++) {
            if (!enabled(style.mode(), key)) continue;
            int cell = key - 1;
            row.add(new CombatHud.Skill(key, (g, x, y, size) -> icon(g, cell, x - 2, y - 2, size + 4), Math.max(0, k.ready()[key] - now), move(key).cooldown(),
                    simple ? "" : Integer.toString(move(key).energy()), simple ? shared.hasSimpleCharge(now) : shared.energy() >= move(key).energy(),
                    k.action() == key || key == LEAP && k.action() == DIVE || key == JARONA && k.action() == SKID));
        }
        return row;
    }

    /** A flor de sete petalas: uma por cor acesa. Cheia, ela gira e a proxima skill sai Omega. */
    static void tools(List<CombatHud.Tool> tools, double now) {
        var k = state(MC.player);
        if (k == null || StyleClient.local() == null || !StyleClient.local().mode().hasSkills()) return;
        tools.add(new CombatHud.Tool((g, x, y, size) -> petals(g, x + size / 2, y + size / 2, size * .34, k.lit(), k.lit() >= COLORS ? now * .12 : 0, Math.max(3, size / 4)), "",
                k.lit() == 0 ? 0 : Math.clamp((k.litUntil() - now) / COLOR_TICKS, 0, 1), k.lit() > 0, k.lit()));
        var fountain = FloweryDark.state(MC.player);
        if (fountain != null) tools.add(new CombatHud.Tool((g, x, y, size) -> trick(g, 7, x - 1, y - 1, size + 2), "", 1, true, fountain.recruits().length));
    }

    /** Sete quadradinhos em roda, com contorno preto. */
    private static void petals(GuiGraphics g, double x, double y, double r, int lit, double spin, int size) {
        for (int i = 0; i < COLORS; i++) {
            double w = spin + i * Math.TAU / COLORS - Math.PI / 2;
            int px = (int) Math.round(x + Math.cos(w) * r - size / 2.0), py = (int) Math.round(y + Math.sin(w) * r - size / 2.0);
            g.fill(px - 1, py - 1, px + size + 1, py + size + 1, 0xff0b0b16);
            g.fill(px, py, px + size, py + size, i < lit ? Flora.SEVEN[i] : 0xff3a4156);
        }
    }

    /**
     * O instante do branco, perto da mira: quatro tracos fecham, ficam brancos na hora de apertar e mudam de cor quando acertou.
     * Em primeira pessoa e so isto que mostra a hora certa.
     */
    private static void beat(RenderGuiEvent.Post e) {
        if (MC.player == null || MC.options.hideGui && !equipped() || level == null) return;
        var k = state(MC.player);
        int[] white = k == null || !equipped() ? null : k.white();
        if (white == null) return;
        double t = level.getGameTime() + (double) SkillEffects.partial() - k.start();
        if (t > white[1] + 5 || t < white[0] - 6) return;
        var g = e.getGuiGraphics();
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2, color = k.has(PRESSED) ? Flora.SEVEN[Math.floorMod(k.lit() - 1, COLORS)] : t >= white[0] && t <= white[1] + 1 ? 0xffffffff : 0xff2c62ff;
        boolean open = t >= white[0] && t <= white[1] + 1 || k.has(PRESSED);
        double far = 9 + 16 * (1 - ease((t - white[0] + 6) / 6)), fade = 1 - ease((t - white[1] - 1) / 4);
        int c = Flora.alpha(color, fade), ink = Flora.alpha(0xff0b0b16, fade), d = (int) Math.round(far), w = open ? 3 : 2, l = open ? 9 : 6;
        for (int s = -1; s <= 1; s += 2) {
            int cx = x + s * d, cy = y + s * d;
            g.fill(cx - l / 2 - 1, y - w / 2 - 1, cx + l / 2 + 2, y - w / 2 + w + 1, ink);
            g.fill(cx - l / 2, y - w / 2, cx + l / 2 + 1, y - w / 2 + w, c);
            g.fill(x - w / 2 - 1, cy - l / 2 - 1, x - w / 2 + w + 1, cy + l / 2 + 2, ink);
            g.fill(x - w / 2, cy - l / 2, x - w / 2 + w, cy + l / 2 + 1, c);
        }
    }
}
