package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.FightingArts;
import fightingarts.Pistolas;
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
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import static fightingarts.Pistolas.*;

/** Teclas, camera das cenas, titulo e bolas da HUD. Nada aqui decide dano. */
public final class PistolasClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SEALS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/pistolas_seals.png");
    private static final Map<UUID, Status> STATES = new HashMap<>();
    private static ClientLevel level;
    /** A tecla da mini uzi esta apertada e o servidor ainda acha que sim. */
    private static boolean firing;
    /** Quando o tambor mudou, para as balas da HUD pularem. */
    private static long changedAt, perfectAt;
    private static int[] shown = {ROUNDS, ROUNDS, 0};

    private PistolasClient() {}

    static void install() {
        Pistolas.status = s -> {
            world();
            if (level == null) return;
            var old = STATES.put(s.actor(), s);
            if (level.getPlayerByUUID(s.actor()) instanceof AbstractClientPlayer p
                    && (old == null || old.action() != s.action() || old.start() != s.start() || s.action() == BASIC && old.combo() != s.combo())) PistolasAnimation.observe(p, s);
            if (MC.player != null && s.actor().equals(MC.player.getUUID())) {
                if (!java.util.Arrays.equals(shown, s.rounds())) changedAt = level.getGameTime();
                shown = s.rounds();
                if (s.action() == PERFECT) perfectAt = s.start();
            }
        };
        Pistolas.effects = f -> {
            world();
            PistolasVfx.start(f);
        };
        NeoForge.EVENT_BUS.addListener(PistolasClient::drum);
        // O ceu e o chao escurecem durante o despertar, para quem esta a ate 36 blocos.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0, impact = timing("enter_mode_full").impact();
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.PISTOLAS || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .3) / .7) * ease((impact + 1.2 - t) / 1.0));
            }
            return NIGHT.sample(amount * .72, .5);
        });
    }

    /** Cor do ceu no despertar (vermelho, verde, azul de 0 a 1), raio e borda em blocos. */
    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(0.20, 0.38, 0.07), 36, 9);

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        STATES.clear();
        firing = false;
        PistolasModel.forget();
    }

    static Status state(Entity p) { return p == null ? null : STATES.get(p.getUUID()); }

    static void changed(StyleState s) {
        if (s.style() == StyleId.PISTOLAS && !s.phase().equals("OFF") && !s.phase().equals("SHEATHING")) return;
        if (MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof AbstractClientPlayer p) PistolasAnimation.forget(p);
    }

    public static boolean equipped() {
        var s = StyleClient.local();
        return s != null && s.style() == StyleId.PISTOLAS && !s.phase().equals("OFF");
    }

    /** Teclas 1 a 9. A mini uzi atira enquanto a tecla esta apertada. */
    static void keys() {
        var s = StyleClient.local();
        var slots = MC.options.keyHotbarSlots;
        for (int i = 0; i < 9; i++) while (slots[i].consumeClick()) {
            int n = i + 1;
            if (!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(), n) || SlowView.slowed()) continue;
            if (n == UZI) firing = true;
            input(n);
        }
    }

    static void tick() {
        world();
        if (level == null || MC.player == null) return;
        if (firing && (!equipped() || MC.screen != null || !MC.player.isAlive() || !MC.options.keyHotbarSlots[UZI - 1].isDown())) {
            firing = false;
            if (MC.getConnection() != null) input(RELEASE);
        }
    }

    /** Skills em que o jogador nao anda. O servidor tambem segura com still(). */
    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return switch (k.action()) {
            case SHOT -> age < (StyleClient.local().mode() == StyleMode.AWAKENED ? BEAM_END : SHOT_AT + 1);
            case BROOD -> age < BROOD_AT + 3;
            case BOIUNA -> age < CANNON_AT + 5;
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
            // Faroeste: primeiro a mao perto do coldre, depois o rosto, e no saque ela pula para tras.
            double draw = timing("enter_mode_common").draw(), low = 1 - ease((t - .55) / .5), flash = ease((t - draw + .04) / .12), ready = ease((t - 2.1) / .5);
            angle += 62 - 30 * ease(t / draw) - 58 * flash + 34 * ease((t - draw - .2) / 1.1);
            distance = 1.9 + .5 * (1 - low) + .75 * flash + .25 * ready;
            focus = .82 + .5 * (1 - low);
            rise = .06 + .22 * flash + .1 * ready;
            if (t >= draw) shake = .55 * (1 - ease((t - draw) / .22));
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
        var name = Component.translatable(wake ? "fightingarts.pistolas.awake" : "fightingarts.pistolas.name");
        int half = MC.font.width(name) / 2, light = CombatHud.light(StyleId.PISTOLAS), accent = CombatHud.accent(StyleId.PISTOLAS);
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
                    k.action() == key || key == RICOCHET && k.action() == ANSWER || key == UZI && k.action() == COOL));
        }
        return row;
    }

    /** As balas Presa que ainda faltam atirar. */
    static void tools(List<CombatHud.Tool> tools, double now) {}

    /**
     * O tambor, dos dois lados da mira: seis balas de cada arma em arco. Na recarga, a linha embaixo mostra onde clicar.
     * Fica colado na mira porque e para la que o jogador olha.
     */
    private static void drum(RenderGuiEvent.Post e) {
        if (MC.player == null || MC.level == null || MC.options.hideGui || MasterClient.staged() || !equipped() || !StyleClient.local().phase().equals("ACTIVE")) return;
        var k = state(MC.player);
        if (k == null) return;
        var g = e.getGuiGraphics();
        boolean awake = StyleClient.local().mode() == StyleMode.AWAKENED;
        double now = MC.level.getGameTime() + (double) e.getPartialTick().getGameTimeDeltaPartialTick(false), age = now - k.start();
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2, accent = awake ? CombatHud.accent(StyleId.PISTOLAS) : CombatHud.light(StyleId.PISTOLAS), gold = 0xfff9c857;
        boolean loading = k.action() == RELOAD && age < LOADED_AT;
        double kick = 1 - ease((now - changedAt) / 4), flash = 1 - ease((now - perfectAt) / 9);
        int left = k.rounds()[2], total = k.rounds()[0] + k.rounds()[1];
        RenderSystem.enableBlend();
        for (int side = 0; side < 2; side++) {
            int have = loading ? 0 : k.rounds()[side], sign = side == 0 ? 1 : -1;
            for (int i = 0; i < ROUNDS; i++) {
                // A de cima e a proxima a sair.
                double up = (i - 2.5) * 5, bow = 21 - up * up * .030;
                boolean full = i >= ROUNDS - have, next = i == ROUNDS - have;
                double out = next ? kick * 1.6 : 0;
                int cx = (int) Math.round(x + sign * (bow + out)), cy = (int) Math.round(y + up);
                // As Presa saem primeiro.
                int order = side + 2 * (i - (ROUNDS - have));
                int color = !full ? 0x50100c08 : left > order && left > 0 ? 0xffb9ef68 : accent == 0xffb9ef68 ? 0xffe8ffc4 : gold;
                bullet(g, cx, cy, sign, color, full);
            }
        }
        if (flash > 0) {
            int a = (int) (flash * 200) << 24, w = (int) (10 + 34 * (1 - flash));
            g.fill(x - w, y + 21, x + w, y + 22, a | 0xb9ef68);
            g.fill(x - w / 2, y + 23, x + w / 2, y + 24, a | 0xffffff);
        }
        if (!loading) {
            if (total == 0) g.fill(x - 9, y + 21, x + 9, y + 22, 0xa0ff5040);
            return;
        }
        int half = 23, y0 = y + 21;
        int[] glint = GLINT[awake ? 1 : 0];
        boolean missed = k.combo() != 0, hot = !missed && age >= glint[0] && age <= glint[1] + 1;
        g.fill(x - half - 1, y0 - 1, x + half + 1, y0 + 4, 0x90100c08);
        int a = x - half + 2 * half * glint[0] / LOADED_AT, b = x - half + 2 * half * (glint[1] + 1) / LOADED_AT;
        g.fill(a, y0, b, y0 + 3, missed ? 0x70704038 : hot ? 0xffeaffc0 : 0xff8fdc3f);
        int c = x - half + (int) (2 * half * Math.min(1, age / LOADED_AT));
        g.fill(c - 1, y0 - 2, c + 1, y0 + 5, missed ? 0xffff6a50 : 0xffffffff);
        if (hot) {
            // O olho abre na hora certa.
            g.fill(x - 4, y0 + 7, x + 4, y0 + 10, 0xffb9ef68);
            g.fill(x - 2, y0 + 6, x + 2, y0 + 11, 0xffb9ef68);
            g.fill(x, y0 + 6, x + 1, y0 + 11, 0xff14131f);
        }
    }

    /** Uma bala deitada, com a ponta para a mira. */
    private static void bullet(GuiGraphics g, int x, int y, int sign, int color, boolean full) {
        int a = Math.min(x, x + 5 * sign), b = Math.max(x, x + 5 * sign);
        if (full) g.fill(Math.min(x - sign, x + 6 * sign), y - 2, Math.max(x - sign, x + 6 * sign), y + 2, 0xa0100c08);
        g.fill(a, y - 1, b, y + 1, color);
        if (!full) return;
        g.fill(Math.min(x, x + sign), y - 1, Math.max(x, x + sign), y + 1, 0xffffffff);
        g.fill(Math.min(x + 4 * sign, x + 5 * sign), y - 1, Math.max(x + 4 * sign, x + 5 * sign), y + 1, 0xff8a5a1c);
    }
}
