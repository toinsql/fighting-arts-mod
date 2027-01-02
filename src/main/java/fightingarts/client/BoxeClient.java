package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.FightingArts;
import fightingarts.Boxe;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import static fightingarts.Boxe.*;

/** Teclas, camera das cenas, titulo e bolas da HUD. Nada aqui decide dano. */
public final class BoxeClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SEALS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/boxe_seals.png");
    private static final Map<UUID, Status> STATES = new HashMap<>();
    private static ClientLevel level;

    private BoxeClient() {}

    static void install() {
        Boxe.status = s -> {
            world();
            if (level == null) return;
            var old = STATES.put(s.actor(), s);
            if (level.getPlayerByUUID(s.actor()) instanceof AbstractClientPlayer p
                    && (old == null || old.action() != s.action() || old.start() != s.start() || old.combo() != s.combo())) BoxeAnimation.observe(p, s);
        };
        Boxe.effects = f -> {
            world();
            BoxeVfx.start(f);
        };
        // O ceu e o chao escurecem durante o despertar, para quem esta a ate 36 blocos.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0, impact = timing("enter_mode_full").impact();
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.BOXE || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .3) / .7) * ease((impact + 1.2 - t) / 1.0));
            }
            return NIGHT.sample(amount * .72, .5);
        });
    }

    /** Cor do ceu no despertar (vermelho, verde, azul de 0 a 1), raio e borda em blocos. */
    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(0.57, 0.13, 0.04), 36, 9);

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        STATES.clear();
    }

    static Status state(Entity p) { return p == null ? null : STATES.get(p.getUUID()); }

    static void changed(StyleState s) {
        if (s.style() == StyleId.BOXE && !s.phase().equals("OFF") && !s.phase().equals("SHEATHING")) return;
        if (MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof AbstractClientPlayer p) BoxeAnimation.forget(p);
    }

    public static boolean equipped() {
        var s = StyleClient.local();
        return s != null && s.style() == StyleId.BOXE && !s.phase().equals("OFF");
    }

    /** Teclas 1 a 9. Nenhuma espera soltar: a investida sai na hora. */
    static void keys() {
        var s = StyleClient.local();
        var slots = MC.options.keyHotbarSlots;
        for (int i = 0; i < 9; i++) while (slots[i].consumeClick())
            if (s.phase().equals("ACTIVE") && !DefenseClient.localGuarding() && enabled(s.mode(), i + 1) && !SlowView.slowed()) input(i + 1);
    }

    static void tick() { world(); }

    /** Skills em que o jogador nao anda. O servidor tambem segura com still(). */
    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return switch (k.action()) {
            case RISE -> age < RISE_AT;
            case RISE_LAND, KNEE, DASH, SMASH, QUAKE, PHOENIX -> true;
            case HADOUKEN -> age < WAVE_AT + 4;
            default -> false;
        };
    }

    // ---------------------------------------------------------------- cenas
    /** Lugar da camera nas cenas de entrada: angulo em volta do jogador, distancia, altura. t em segundos. */
    static double[] camera(float heading, Vec3 feet, StyleState s, double t) {
        double angle = heading, distance, focus, rise, shake = 0;
        if (s.phase().equals(StyleService.AWAKENING)) {
            double hit = timing("enter_mode_full").impact(), near = ease(t / (hit * .8)), after = ease((t - hit) / 1.1);
            angle += 40 - 70 * ease(t / hit) + 20 * after;
            distance = 4.2 - 1.6 * near + 4.4 * after;
            focus = 1.0 + .15 * near + 1.55 * after; // olha de baixo para cima: as asas cabem na tela
            rise = .9 - .5 * near - 2.1 * after;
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
        var name = Component.translatable(wake ? "fightingarts.boxe.awake" : "fightingarts.boxe.name");
        int half = MC.font.width(name) / 2, light = CombatHud.light(StyleId.BOXE), accent = CombatHud.accent(StyleId.BOXE);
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
                    k.action() == key || key == DASH && (k.action() == SMASH || k.action() == GAZELLE) || key == RISE && k.action() == RISE_LAND));
        }
        return row;
    }

    private static final ResourceLocation TOOLS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/boxe_tools.png");

    /** As brasas: cinco pontos em volta da bola, e a bola acende quando a proxima skill sai em chamas. Ao lado, a Fenix que ainda guarda a vida dele. */
    static void tools(List<CombatHud.Tool> tools, double now) {
        var s = StyleClient.local();
        var k = state(MC.player);
        if (s == null || k == null) return;
        if (k.rebirth() > now) tools.add(new CombatHud.Tool((g, x, y, size) -> {
            RenderSystem.enableBlend();
            g.blit(TOOLS, x - 1, y - 1, size + 2, size + 2, 64, 0, 32, 32, 96, 32);
        }, "", Math.clamp((k.rebirth() - now) / REBIRTH_TICKS, 0, 1), true, -1));
        if (s.mode() == StyleMode.SIMPLE) return;
        boolean full = k.embers() >= EMBERS;
        tools.add(new CombatHud.Tool((g, x, y, size) -> {
            RenderSystem.enableBlend();
            g.blit(TOOLS, x - 1, y - 1, size + 2, size + 2, full ? 32 : 0, 0, 32, 32, 96, 32);
        }, "", k.embers() == 0 ? 0 : Math.clamp((k.emberEnd() - now) / EMBER_TICKS, 0, 1), full, -1, (1 << k.embers()) - 1, EMBERS));
    }
}
