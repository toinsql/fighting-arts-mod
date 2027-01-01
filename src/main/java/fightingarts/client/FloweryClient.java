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
    private static final Map<UUID, Status> STATES = new HashMap<>();
    private static ClientLevel level;
    private static boolean leaping;
    /** A camera que o jogador usava antes do palco. */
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
        Flowery.petals = FloweryVfx::petals;
        PaperStage.install();
        PaperStage.add(FloweryVfx::props);
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre e) -> { if (gone(e.getEntity())) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener(FloweryClient::victim);
        // O palco tem o ceu dele: um fim de tarde pintado.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0;
            if (MC.level != null) for (var p : MC.level.players()) {
                var k = state(p);
                if (k == null || k.action() != STAGE) continue;
                double t = MC.level.getGameTime() + partial - k.start();
                amount = Math.max(amount, DUSK.influence(p.position().distanceTo(viewer)) * ease(t / 12) * ease((STAGE_TICKS - t) / 8));
            }
            return DUSK.sample(amount * .55, .5);
        });
        Flowery.effects = f -> {
            world();
            FloweryVfx.start(f);
        };
        // O ceu e o chao escurecem durante o despertar, para quem esta a ate 36 blocos.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0, impact = timing("enter_mode_full").impact();
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.FLOWERY || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .3) / .7) * ease((impact + 1.2 - t) / 1.0));
            }
            return NIGHT.sample(amount * .72, .5);
        });
    }

    /** Cor do ceu no despertar (vermelho, verde, azul de 0 a 1), raio e borda em blocos. */
    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(0.75, 0.45, 0.09), 36, 9);

    private static final AwakeningAtmosphere.Profile DUSK = new AwakeningAtmosphere.Profile(new Vec3(.56, .20, .52), 30, 8);

    /** Ele esta sumido: nem corpo, nem aura, nem placa. */
    static boolean gone(Entity p) {
        var k = state(p);
        return k != null && level != null && level.getGameTime() < k.gone();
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
            if (!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(), n) || SlowView.slowed()) continue;
            var k = state(MC.player);
            // No ar a tecla 4 chama a nuvem na hora.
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
        boolean show = equipped() && state(MC.player) != null && state(MC.player).action() == STAGE;
        if (show) {
            if (previous == null) previous = MC.options.getCameraType();
            MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (previous != null) {
            MC.options.setCameraType(previous);
            previous = null;
        }
        if (leaping && (!equipped() || MC.screen != null || !MC.player.isAlive() || !StyleClient.local().phase().equals("ACTIVE"))) leaping = false;
    }

    /** Skills em que o jogador nao anda. O servidor tambem segura com still(). */
    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return switch (k.action()) {
            case CAST, STAGE -> true;
            case SIGN -> age < 8;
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
        for (int key = 1; key <= 7; key++) {
            if (!enabled(style.mode(), key)) continue;
            int cell = key - 1;
            row.add(new CombatHud.Skill(key, (g, x, y, size) -> icon(g, cell, x - 2, y - 2, size + 4), Math.max(0, k.ready()[key] - now), move(key).cooldown(),
                    simple ? "" : Integer.toString(move(key).energy()), simple ? shared.hasSimpleCharge(now) : shared.energy() >= move(key).energy(),
                    k.action() == key || key == LEAP && k.action() == DIVE || key == WALL && (k.props() & 1) > 0 || key == DOUBLE && (k.props() & 2) > 0 || key == SIGN && k.sign() > now));
        }
        return row;
    }

    /** A flor mais cheia que ele plantou, e a placa de vida infinita com os golpes que ela ainda aguenta. */
    static void tools(List<CombatHud.Tool> tools, double now) {
        var k = state(MC.player);
        if (k == null || StyleClient.local() == null || !StyleClient.local().mode().hasSkills()) return;
        if (k.sign() > now) tools.add(new CombatHud.Tool((g, x, y, size) -> paper(g, Paper.sign(k.hits()), x - 1, y + size / 5, size + 2, (size + 2) * 62 / 95), "", (k.sign() - now) / 120, true, SIGN_HITS - k.hits()));
        var best = FloweryVfx.best(MC.player, now);
        int count = best == null ? 0 : best.petals().count();
        tools.add(new CombatHud.Tool((g, x, y, size) -> paper(g, Paper.flower(count), x - 1, y - 1, size + 2, size + 2), "", best == null ? 0 : (best.petals().until() - now) / PETAL_TICKS, count > 0, count));
    }

    private static void paper(GuiGraphics g, Paper p, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        g.blit(PaperStage.SHEET, x, y, w, h, p.x, p.y, p.w, p.h, (int) Paper.WIDTH, (int) Paper.HEIGHT);
    }

    /** Quem esta com petalas ve a flor perto da mira: cada uma vai doer no proximo golpe de verdade. */
    private static void victim(RenderGuiEvent.Post e) {
        if (MC.player == null || MC.options.hideGui || level == null) return;
        var flower = FloweryVfx.flower(MC.player);
        if (flower == null || flower.petals().count() == 0) return;
        double now = level.getGameTime() + (double) SkillEffects.partial(), t = now - flower.changed(), hit = Math.max(0, 1 - t / 7);
        var g = e.getGuiGraphics();
        int size = (int) (22 + 14 * hit), x = g.guiWidth() / 2 - size / 2, y = (int) (g.guiHeight() * .30) - size / 2, left = (int) (22 * Math.clamp((flower.petals().until() - now) / PETAL_TICKS, 0, 1));
        paper(g, Paper.flower(flower.petals().count()), x, y, size, size);
        g.fill(g.guiWidth() / 2 - 11, y + size + 2, g.guiWidth() / 2 + 11, y + size + 4, 0x90201008);
        g.fill(g.guiWidth() / 2 - 11, y + size + 2, g.guiWidth() / 2 - 11 + left, y + size + 4, 0xfffcd45a);
    }
}
