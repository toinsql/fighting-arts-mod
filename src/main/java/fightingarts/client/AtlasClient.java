package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.FightingArts;
import fightingarts.Atlas;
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
import static fightingarts.Atlas.*;

/** Teclas, camera das cenas, titulo e bolas da HUD. Nada aqui decide dano. */
public final class AtlasClient {
    private static final Minecraft MC = Minecraft.getInstance();

    private static final Map<UUID, Status> STATES = new HashMap<>();
    private static ClientLevel level;

    private AtlasClient() {}

    private static double lens(double partial,boolean roll) {
        if (MC.level==null || MC.player==null || !equipped()) return 0;
        var state=state(MC.player);
        if (state==null || state.action()!=FINISH) return 0;
        double t=MC.level.getGameTime()+partial-state.start();
        double impact=school(StyleClient.local()).impact();
        if (t<0 || t>impact+9) return 0;
        double wind=ease(t/impact)*(1-ease((t-impact)/4));
        double kick=t<impact?0:1-ease((t-impact)/8);
        return (roll ? wind*2*Math.sin(t*.93) : 3*wind + 6*kick)*CombatFeedbackClient.cameraScale();
    }

    static void install() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.client.event.ViewportEvent.ComputeFov e)->{
                if (e.usedConfiguredFov()) e.setFOV(e.getFOV()+lens(e.getPartialTick(),false)*MC.options.fovEffectScale().get());
            });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles e)->
                e.setRoll(e.getRoll()+(float)(lens(e.getPartialTick(),true)*MC.options.damageTiltStrength().get())));
        Atlas.status = s -> {
            world();
            if (level == null) return;
            var old = STATES.put(s.actor(), s);
            if (level.getPlayerByUUID(s.actor()) instanceof AbstractClientPlayer p
                    && (old == null || old.action() != s.action() || old.start() != s.start() || old.combo() != s.combo())) AtlasAnimation.observe(p, s);
        };
        Atlas.effects = f -> {
            world();
            AtlasVfx.start(f);
        };
        // O ceu e o chao escurecem durante o despertar, para quem esta a ate 36 blocos.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0, impact = timing("enter_mode_full").impact();
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.ATLAS || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .3) / .7) * ease((impact + 1.2 - t) / 1.0));
            }
            return NIGHT.sample(amount * .72, .5);
        });
    }

    /** Cor do ceu no despertar (vermelho, verde, azul de 0 a 1), raio e borda em blocos. */
    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(0.43, 0.18, 0.09), 36, 9);

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        STATES.clear();
    }

    static Status state(Entity p) { return p == null ? null : STATES.get(p.getUUID()); }

    static void changed(StyleState s) {
        if (s.style() == StyleId.ATLAS && !s.phase().equals("OFF") && !s.phase().equals("SHEATHING")) return;
        if (MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof AbstractClientPlayer p) AtlasAnimation.forget(p);
    }

    public static boolean equipped() {
        var s = StyleClient.local();
        return s != null && s.style() == StyleId.ATLAS && !s.phase().equals("OFF");
    }

    /** Teclas 1 a 9. A manobra começa ao pressionar 4. */
    static void keys() {
        var s = StyleClient.local();
        var slots = MC.options.keyHotbarSlots;
        for (int i = 0; i < 9; i++) while (slots[i].consumeClick()) {
            int n = i + 1;
            if (!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(), n) || SlowView.slowed()) continue;
            input(n);
        }
    }

    private static boolean down, charging;
    public static boolean waitForRelease() {
        if (!equipped() || MC.screen!=null || !MC.options.keyAttack.isDown()) return false;
        var k=state(MC.player);
        if(k==null || k.action()!=0 && k.action()!=BASIC) return false;
        charging=switch(school(StyleClient.local()).number()) {
            case 9,19,38,40,45 -> true;
            default -> false;
        };
        return charging;
    }
    static void tick() {
        world();
        if (level == null || MC.player == null || !equipped() || MC.screen!=null) { if(down && equipped() && level!=null) input(9); down=charging=false; return; }
        boolean held=MC.options.keyAttack.isDown();
        if(held!=down) { input(held?8:9); down=held; }
        if(!held && charging) {
            charging=false;
            var k=state(MC.player);
            if(k!=null && (k.action()==0 || k.action()==BASIC)) fightingarts.StyleNetwork.requestAttack(false);
        }
    }

    /** Skills em que o jogador nao anda. O servidor tambem segura com still(). */
    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return k.action()==7 && switch(school(StyleClient.local()).number()) {
            case 10,17,21,31,35,45 -> true;
            default -> false;
        };
    }

    // ---------------------------------------------------------------- cenas
    /** Lugar da camera nas cenas de entrada: angulo em volta do jogador, distancia, altura. t em segundos. */
    static double[] camera(float heading, Vec3 feet, StyleState s, double t) {
        double angle = heading, distance, focus, rise, shake = 0;
        if (s.phase().equals(StyleService.AWAKENING)) {
            double hit = timing("enter_mode_full").impact(), near = ease(t / (hit * .8)), after = ease((t - hit) / 1.1);
            angle += -52 + 40*near + 42*after;
            distance = 4.2 - 2.0 * near + 2.4 * after;
            focus = 1.0 + .15 * near;
            rise = -.28 + .55*near + .75*after;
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
        g.blit(ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/atlas"+school(StyleClient.local()).number()+"_seals.png"), x, y, size, size, cell % 4 * 32, cell / 4 * 32, 32, 32, 128, 64);
    }

    /** Emblema e nome do estilo no fim da cena. */
    static void title(GuiGraphics g, StyleState s, double t) {
        boolean wake = s.phase().equals(StyleService.AWAKENING);
        double length = seconds(s.phase(), s.mode()), end = wake ? timing("enter_mode_full").impact() + .12 : length - (s.phase().equals("UPGRADING") ? .35 : .75);
        float a = (float) (ease((t - end) / .18) * ease((length + (wake ? .6 : .9) - t) / .35));
        if (a < .04) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 10 + 6, slide = (int) (7 * (1 - ease((t - end) / .25)));
        var name = Component.literal(wake ? school(s).wake() : school(s).name());
        int half = MC.font.width(name) / 2, light = CombatHud.light(StyleId.ATLAS), accent = CombatHud.accent(StyleId.ATLAS);
        g.setColor(1, 1, 1, a);
        icon(g, 7, x - 20, y - 6 - slide, 40);
        g.setColor(1, 1, 1, 1);
        int reach = (int) (54 * ease((t - end - .05) / .4)), color = (int) (a * 190) << 24 | (wake ? accent : light);
        g.fill(x - half - 8 - reach, y + 40, x - half - 8, y + 41, color);
        g.fill(x + half + 8, y + 40, x + half + 8 + reach, y + 41, color);
        g.fill(x - half - 6, y + 33, x + half + 6, y + 47, (int)(a * 170) << 24 | 0x0b1221);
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
            row.add(new CombatHud.Skill(key, (g, x, y, size) -> icon(g, cell, x - 2, y - 2, size + 4), Math.max(0, k.ready()[key] - now), school(style).moves()[key-1].cooldown(),
                    simple ? "" : Integer.toString(school(style).moves()[key-1].energy()), simple ? shared.hasSimpleCharge(now) : shared.energy() >= school(style).moves()[key-1].energy(),
                    k.action() == key || key == LEAP && k.action() == DIVE));
        }
        return row;
    }

    /** Bolinhas extras do canto, para um recurso proprio do estilo. Vazio = nenhuma. Exemplo pronto em EsgrimaClient.tools. */
    static void tools(List<CombatHud.Tool> tools, double now) {}
}
