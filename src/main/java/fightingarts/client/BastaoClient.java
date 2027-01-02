package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fightingarts.FightingArts;
import fightingarts.Bastao;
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
import static fightingarts.Bastao.*;

/** Teclas, camera das cenas, titulo e bolas da HUD. Nada aqui decide dano. */
public final class BastaoClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SEALS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/bastao_seals.png");
    private static final ResourceLocation EXTRA = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/bastao_extra.png");
    private static final Map<UUID, Status> STATES = new HashMap<>();
    private static ClientLevel level;
    private static boolean leaping;

    private BastaoClient() {}

    static void install() {
        Bastao.status = s -> {
            world();
            if (level == null) return;
            var old = STATES.put(s.actor(), s);
            if (level.getPlayerByUUID(s.actor()) instanceof AbstractClientPlayer p
                    && (old == null || old.action() != s.action() || old.start() != s.start() || old.combo() != s.combo())) BastaoAnimation.observe(p, s);
        };
        Bastao.effects = f -> {
            world();
            BastaoVfx.start(f);
        };
        Bastao.works = w -> {
            world();
            BastaoStage.work(w);
        };
        BastaoStage.install();
        // O ceu e o chao escurecem durante o despertar, para quem esta a ate 36 blocos.
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0, impact = timing("enter_mode_full").impact();
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.BASTAO || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .3) / .7) * ease((impact + 1.2 - t) / 1.0));
            }
            return NIGHT.sample(amount * .72, .5);
        });
    }

    /** Cor do ceu no despertar (vermelho, verde, azul de 0 a 1), raio e borda em blocos. */
    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(0.20, 0.34, 0.26), 36, 9);

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        STATES.clear();
        BastaoModel.forget();
        BastaoStage.forget();
        leaping = false;
    }

    static Status state(Entity p) { return p == null ? null : STATES.get(p.getUUID()); }

    static void changed(StyleState s) {
        if (s.style() == StyleId.BASTAO && !s.phase().equals("OFF") && !s.phase().equals("SHEATHING")) return;
        if (MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof AbstractClientPlayer p) BastaoAnimation.forget(p);
    }

    public static boolean equipped() {
        var s = StyleClient.local();
        return s != null && s.style() == StyleId.BASTAO && !s.phase().equals("OFF");
    }

    /** Teclas 1 a 9. O salto espera soltar, para dar tempo de mirar. */
    static void keys() {
        var s = StyleClient.local();
        var slots = MC.options.keyHotbarSlots;
        for (int i = 0; i < 9; i++) while (slots[i].consumeClick()) {
            int n = i + 1;
            if (!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(), n) || SlowView.slowed()) continue;
            if (n == LEAP) leaping = true;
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
        if (level == null || MC.player == null) return;
        if (leaping && (!equipped() || MC.screen != null || !MC.player.isAlive() || !StyleClient.local().phase().equals("ACTIVE"))) leaping = false;
        glide();
    }

    /** Caindo do salto ele plana: desce devagar e vai para onde olha. Agachar solta a helice. */
    private static void glide() {
        var p = MC.player;
        var k = state(p);
        if (k == null || !equipped() || k.action() != LEAP || p.onGround() || p.isInWater() || p.isShiftKeyDown() || p.getAbilities().flying || level.getGameTime() - k.start() < 9) return;
        Vec3 v = p.getDeltaMovement();
        if (v.y >= 0) return;
        Vec3 want = Vec3.directionFromRotation(0, p.getYRot()).scale(p.input.forwardImpulse < 0 ? .08 : .40);
        p.setDeltaMovement(v.x + (want.x - v.x) * .10, Math.max(v.y, -.13), v.z + (want.z - v.z) * .10);
        p.resetFallDistance();
    }

    /** Skills em que o jogador nao anda. O servidor tambem segura com still(). */
    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return switch (k.action()) {
            case POLE -> age < 22;
            case PILE -> age < PILE_AT + 4 || StyleClient.local().mode() == StyleMode.AWAKENED && age < PILE_ERUPT;
            case BUILD -> k.combo() == WALL ? age < WALL_AT + 3 : k.combo() == TOWER && age < TOWER_AT + TOWER_HIGH;
            case COLUMN -> age < FALL_AT + 4;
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

    /** Folha de icones: 4 colunas e 2 linhas de 32 pixels. 0 a 6 sao as teclas 1 a 7, 7 e o emblema. Na outra folha, 8 a torre, 9 o escudo, 10 as placas voando e 11 o anel da Crosta. */
    private static void icon(GuiGraphics g, int cell, int x, int y, int size) {
        RenderSystem.enableBlend();
        if (cell < 8) g.blit(SEALS, x, y, size, size, cell % 4 * 32, cell / 4 * 32, 32, 32, 128, 64);
        else g.blit(EXTRA, x, y, size, size, (cell - 8) * 32, 0, 32, 32, 128, 32);
    }

    /** Emblema e nome do estilo no fim da cena. */
    static void title(GuiGraphics g, StyleState s, double t) {
        boolean wake = s.phase().equals(StyleService.AWAKENING);
        double length = seconds(s.phase(), s.mode()), end = wake ? timing("enter_mode_full").impact() + .12 : length - (s.phase().equals("UPGRADING") ? .35 : .75);
        float a = (float) (ease((t - end) / .18) * ease((length + (wake ? .6 : .9) - t) / .35));
        if (a < .04) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 10 + 6, slide = (int) (7 * (1 - ease((t - end) / .25)));
        var name = Component.translatable(wake ? "fightingarts.bastao.awake" : "fightingarts.bastao.name");
        int half = MC.font.width(name) / 2, light = CombatHud.light(StyleId.BASTAO), accent = CombatHud.accent(StyleId.BASTAO);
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
            int cell = key == BUILD ? build(now) : key - 1;
            row.add(new CombatHud.Skill(key, (g, x, y, size) -> icon(g, cell, x - 2, y - 2, size + 4), Math.max(0, k.ready()[key] - now), move(key).cooldown(),
                    simple ? "" : Integer.toString(move(key).energy()), simple ? shared.hasSimpleCharge(now) : shared.energy() >= move(key).energy(),
                    k.action() == key || key == LEAP && k.action() == DIVE || key == SKIP && k.thrown()));
        }
        return row;
    }

    /** O desenho da tecla 6 muda com o jeito que ele esta, para mostrar antes o que vai subir. */
    private static int build(double now) {
        var shield = BastaoStage.shield(MC.player);
        if (MC.player.isShiftKeyDown()) return shield != null && now < shield.start() + shield.duration() ? 10 : 9;
        return MC.player.getXRot() > 42 && MC.player.onGround() ? 8 : 5;
    }

    /** A Crosta: quantos aneis ha no bastao, e quanto falta para eles cairem. */
    static void tools(List<CombatHud.Tool> tools, double now) {
        var k = state(MC.player);
        if (k == null || StyleClient.local().mode() == StyleMode.SIMPLE && k.layers() == 0) return;
        tools.add(new CombatHud.Tool((g, x, y, size) -> {
            if (k.layers() == 0) icon(g, 11, x - 1, y - 1, size + 2);
            else {
                var item = net.minecraft.world.level.block.Block.stateById(k.earth()).getBlock().asItem().getDefaultInstance();
                g.pose().pushPose();
                g.pose().translate(x + size / 2f, y + size / 2f, 0);
                g.pose().scale(size / 18f, size / 18f, 1);
                g.renderItem(item, -8, -8);
                g.pose().popPose();
            }
        }, k.layers() + "/" + CRUST, k.layers() == 0 ? 0 : Math.clamp((k.until() - now) / 500, 0, 1), k.layers() == CRUST, -1));
    }
}
