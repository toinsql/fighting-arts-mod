package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import fightingarts.Esgrima;
import fightingarts.FightingArts;
import fightingarts.SantoryuSkills;
import fightingarts.SlowField;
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
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import static fightingarts.Esgrima.*;

/** Keys, camera, titles and the sheath in the world for the fencing style. */
public final class EsgrimaClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SEALS = ResourceLocation.fromNamespaceAndPath(FightingArts.MOD_ID, "textures/gui/esgrima_seals.png");
    private static final Map<UUID, Status> STATES = new HashMap<>();
    private static final Map<UUID, Vec3[]> FLIGHT = new HashMap<>();
    /** When each silence began, for the eyes. */
    static final Map<UUID, Long> OPENED = new HashMap<>();
    private static ClientLevel level;
    private static boolean leaping;

    private EsgrimaClient() {}

    static void install() {
        Esgrima.status = s -> {
            world();
            if (level == null) return;
            var old = STATES.put(s.actor(), s);
            if (s.sheath() == Sheath.WORN) FLIGHT.remove(s.actor());
            else {
                Vec3 before = old == null || old.sheath() == Sheath.WORN ? s.at() : old.at();
                FLIGHT.put(s.actor(), new Vec3[]{before, s.at(), new Vec3(level.getGameTime(), 0, 0)});
            }
            if (level.getPlayerByUUID(s.actor()) instanceof AbstractClientPlayer p
                    && (old == null || old.action() != s.action() || old.start() != s.start() || old.combo() != s.combo())) EsgrimaAnimation.observe(p, s);
        };
        Esgrima.effects = f -> {
            world();
            EsgrimaVfx.start(f);
        };
        Esgrima.areas = a -> {
            world();
            if (level == null) return;
            var fields = SlowField.fields(true);
            if (a.end() < 0) {
                fields.remove(a.owner());
                OPENED.remove(a.owner());
                return;
            }
            if (!fields.containsKey(a.owner())) OPENED.put(a.owner(), a.start());
            fields.put(a.owner(), new SlowField.Field(a.owner(), level.dimension(), a.center(), HUSH_RADIUS, a.end()));
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> SlowView.beat());
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Pre e) -> SlowView.veil(e.getGuiGraphics()));
        NeoForge.EVENT_BUS.addListener(EsgrimaClient::sheaths);
        AwakeningAtmosphere.register((viewer, partial) -> {
            double amount = 0;
            if (MC.level != null) for (var p : MC.level.players()) {
                var s = AnimationRenderer.STATES.get(p.getUUID());
                if (s == null || s.style() != StyleId.ESGRIMA || !s.phase().equals(StyleService.AWAKENING)) continue;
                double t = (MC.level.getGameTime() + partial - s.phaseStart()) / 20;
                amount = Math.max(amount, NIGHT.influence(p.position().distanceTo(viewer)) * ease((t - .5) / .7) * ease((4.4 - t) / 1.0));
            }
            return NIGHT.sample(amount * .72, .5);
        });
    }

    private static final AwakeningAtmosphere.Profile NIGHT = new AwakeningAtmosphere.Profile(new Vec3(.07, .12, .30), 36, 9);

    private static void world() {
        if (level == MC.level) return;
        level = MC.level;
        STATES.clear();
        FLIGHT.clear();
        OPENED.clear();
        SlowField.fields(true).clear();
        EsgrimaVfx.clear();
        leaping = false;
    }

    static Status state(Entity p) { return p == null ? null : STATES.get(p.getUUID()); }

    static void changed(StyleState s) {
        if (s.style() == StyleId.ESGRIMA && !s.phase().equals("OFF") && !s.phase().equals("SHEATHING")) return;
        if (MC.level != null && MC.level.getPlayerByUUID(s.playerId()) instanceof AbstractClientPlayer p) EsgrimaAnimation.forget(p);
    }

    public static boolean equipped() {
        var s = StyleClient.local();
        return s != null && s.style() == StyleId.ESGRIMA && !s.phase().equals("OFF");
    }

    /** The bearer of a silence only walks. */
    public static boolean walksOnly() {
        var s = state(MC.player);
        return equipped() && s != null && s.hush() >= 0;
    }

    // ---------------------------------------------------------------- keys
    static void keys() {
        var s = StyleClient.local();
        var slots = MC.options.keyHotbarSlots;
        for (int i = 0; i < 9; i++) while (slots[i].consumeClick()) {
            int n = i + 1;
            if (!s.phase().equals("ACTIVE") || DefenseClient.localGuarding() || !enabled(s.mode(), n) || MasteryScreen.locked(n) || SlowView.slowed()) continue;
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
        return leaping && equipped() && k != null && k.action() == 0 && k.hush() < 0 && k.ready()[LEAP] <= level.getGameTime();
    }

    static void tick() {
        world();
        if (level == null || MC.player == null) return;
        long now = level.getGameTime();
        SlowField.fields(true).values().removeIf(f -> now > f.end() + 60);
        if (leaping && (!equipped() || MC.screen != null || !MC.player.isAlive() || !StyleClient.local().phase().equals("ACTIVE"))) leaping = false;
        if (walksOnly() && MC.player.isSprinting()) MC.player.setSprinting(false);
    }

    static boolean lock() {
        var k = state(MC.player);
        if (k == null || !equipped() || level == null) return false;
        long age = level.getGameTime() - k.start();
        return switch (k.action()) {
            case HUSH -> age < 17;
            case FINALE -> age < 44;
            case LULLABY -> age < 42;
            case PIERCE -> age < 13;
            default -> false;
        };
    }

    static void movement(MovementInputUpdateEvent event) {
        var k = state(MC.player);
        if (k == null || !equipped()) return;
        var input = event.getInput();
        overWater();
        // Who leads a giant walks in its pace.
        if (k.action() == REQUIEM) {
            input.forwardImpulse *= .55f;
            input.leftImpulse *= .55f;
        }
    }

    /** Top of the water under the feet of an awakened runner, or NaN. A soul weighs nothing as long as it runs. */
    static double water(net.minecraft.world.entity.player.Player p) {
        var s = AnimationRenderer.STATES.get(p.getUUID());
        if (s == null || s.style() != StyleId.ESGRIMA || s.mode() != StyleMode.AWAKENED || !s.phase().equals("ACTIVE") || !p.isSprinting() || p.isUnderWater()
                || p.isPassenger() || p.getAbilities().flying) return Double.NaN;
        for (double down : new double[]{-.3, .35}) {
            var at = net.minecraft.core.BlockPos.containing(p.getX(), p.getY() - down, p.getZ());
            var fluid = p.level().getFluidState(at);
            if (!fluid.is(net.minecraft.tags.FluidTags.WATER) || !p.level().getFluidState(at.above()).isEmpty()) continue;
            double top = at.getY() + fluid.getHeight(p.level(), at);
            if (Math.abs(top - p.getY()) < .4) return top;
        }
        return Double.NaN;
    }

    private static void overWater() {
        var p = MC.player;
        double top = water(p);
        if (Double.isNaN(top) || p.getDeltaMovement().y > .1) return;
        var v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, Math.clamp(top + .03 - p.getY(), -.1, .3), v.z);
        p.setOnGround(true);
        p.fallDistance = 0;
    }

    // ---------------------------------------------------------------- the sheath away from its owner
    static Vec3 sheathAt(Entity p, float partial) {
        var path = FLIGHT.get(p.getUUID());
        if (path == null || level == null) return null;
        return path[0].lerp(path[1], Math.clamp(level.getGameTime() - path[2].x + partial, 0, 1));
    }

    private static void sheaths(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || STATES.isEmpty() || level == null || MC.level != level) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        var buffers = MC.renderBuffers().bufferSource();
        boolean any = false;
        for (Status s : STATES.values()) {
            if (s.sheath() == Sheath.WORN || s.at().distanceToSqr(eye) > 96 * 96) continue;
            var owner = level.getPlayerByUUID(s.actor());
            var style = AnimationRenderer.STATES.get(s.actor());
            if (owner == null || style == null || style.style() != StyleId.ESGRIMA || style.swords().isEmpty()) continue;
            double now = level.getGameTime() + (double) partial, age = now - s.since();
            var pose = new PoseStack();
            pose.translate(-eye.x, -eye.y, -eye.z);
            if (s.sheath() == Sheath.FLYING) {
                Vec3 at = sheathAt(owner, partial);
                if (at != null) EsgrimaModel.away(pose, buffers, style.swords().getFirst(), at, s.along().normalize(), .1, age * 1.1);
            } else {
                // It still trembles from the blow.
                Vec3 lean = lean(s.along());
                double shiver = .09 * Math.exp(-age * .22) * Math.sin(age * 2.6);
                EsgrimaModel.away(pose, buffers, style.swords().getFirst(), s.at(), lean.add(shiver, 0, shiver * .6).normalize(), .22, .6);
            }
            any = true;
        }
        if (any) buffers.endBatch();
    }

    // ---------------------------------------------------------------- scenes
    static double[] camera(float heading, Vec3 feet, StyleState s, double t) {
        double angle = heading, distance, focus, rise, shake = 0;
        if (s.phase().equals(StyleService.AWAKENING)) {
            double hit = timing("enter_mode_full").impact(), up = ease((t - 1.1) / .9), down = ease((t - hit + .30) / .26), after = ease((t - hit) / 1.3);
            // On the hand that shuts the sheath, up with the soul, and low when it comes back.
            angle += 24 - 60 * ease(t / 2.6) + 52 * down - 16 * after;
            distance = 1.7 + 3.4 * up - 2.2 * down + 2.0 * after;
            focus = .95 + 1.05 * up * (1 - down);
            rise = .20 + .75 * up * (1 - down) - .55 * down + .75 * after;
            if (t >= hit) shake = 1 - ease((t - hit) / .5);
        } else if (s.phase().equals("UPGRADING")) {
            double k = ease(t / 1.4);
            angle += 48 * (1 - k) - 14;
            distance = 2.9 + .5 * Math.sin(k * Math.PI);
            focus = 1.05;
            rise = .45;
        } else {
            double draw = timing("enter_mode_common").draw();
            double bow = ease((t - .15) / .5) * (1 - ease((t - .95) / .4)), turn = ease((t - .9) / 1.0), flash = ease((t - draw + .05) / .14);
            angle += 40 - 78 * turn + 30 * flash;
            distance = 2.7 - .5 * bow + .5 * turn - .75 * flash + .5 * ease((t - draw - .2) / .8);
            focus = 1.12 - .18 * bow;
            rise = .30 + .25 * turn - .2 * flash;
            if (t >= draw) shake = .4 * (1 - ease((t - draw) / .25));
        }
        double yaw = Math.toRadians(angle);
        rise += Math.sin(t * 121) * shake * .10;
        return new double[]{feet.x - Math.sin(yaw) * distance, feet.y + focus + rise, feet.z + Math.cos(yaw) * distance,
                angle + 180 + Math.sin(t * 93) * shake * 2.1, Math.toDegrees(Math.atan2(rise, distance))};
    }

    static void icon(GuiGraphics g, int cell, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(SEALS, x, y, size, size, cell % 4 * 32, cell / 4 * 32, 32, 32, 128, 64);
    }

    static void title(GuiGraphics g, StyleState s, double t) {
        boolean wake = s.phase().equals(StyleService.AWAKENING);
        double end = wake ? timing("enter_mode_full").impact() + .12 : seconds(s.phase(), s.mode()) - (s.phase().equals("UPGRADING") ? .35 : .75);
        float a = (float) (ease((t - end) / .18) * ease((seconds(s.phase(), s.mode()) + (wake ? .6 : .9) - t) / .35));
        if (a < .04) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 10 + 6, slide = (int) (7 * (1 - ease((t - end) / .25)));
        var name = Component.translatable(wake ? "fightingarts.esgrima.awake" : "fightingarts.esgrima.name");
        int half = MC.font.width(name) / 2;
        g.setColor(1, 1, 1, a);
        icon(g, 7, x - 20, y - 6 - slide, 40);
        g.setColor(1, 1, 1, 1);
        // Five lines on each side, drawn from the middle outwards.
        int reach = (int) (54 * ease((t - end - .05) / .4)), color = (int) (a * 150) << 24 | (wake ? 0x9be4ff : 0xb3a4e0);
        for (int i = 0; i < 5; i++) {
            g.fill(x - half - 8 - reach + i * 3, y + 35 + i * 2, x - half - 8, y + 36 + i * 2, color);
            g.fill(x + half + 8, y + 35 + i * 2, x + half + 8 + reach - i * 3, y + 36 + i * 2, color);
        }
        g.drawCenteredString(MC.font, name, x, y + 36, (int) (a * 255) << 24 | (wake ? 0xdff6ff : 0xf4eeff));
    }

    // ---------------------------------------------------------------- interface
    static List<CombatHud.Skill> row(StyleState style, SantoryuSkills.Status shared, double now) {
        var row = new ArrayList<CombatHud.Skill>();
        var k = state(MC.player);
        if (k == null) return row;
        boolean simple = style.mode() == StyleMode.SIMPLE, still = k.hush() >= 0;
        for (int key = 1; key <= 7; key++) {
            if (!enabled(style.mode(), key)) continue;
            int cell = key - 1;
            // While the time stands still, or the sheath lies far away, the same key does something else and is free.
            boolean again = key == HUSH && still || key == THROW && k.sheath() == Sheath.DROPPED && style.mode() == StyleMode.AWAKENED;
            row.add(new CombatHud.Skill(key, (g, x, y, size) -> icon(g, cell, x - 2, y - 2, size + 4), again ? 0 : Math.max(0, k.ready()[key] - now), move(key).cooldown(),
                    simple || again ? "" : Integer.toString(move(key).energy()),
                    again || !still && (simple ? shared.hasSimpleCharge(now) : shared.energy() >= move(key).energy()),
                    k.action() == key || again || key == LEAP && k.action() == DIVE || key == THROW && k.sheath() != Sheath.WORN));
        }
        return row;
    }

    static void tools(List<CombatHud.Tool> tools, double now) {
        var k = state(MC.player);
        if (k == null) return;
        if (k.hush() >= 0) tools.add(new CombatHud.Tool((g, x, y, size) -> icon(g, 6, x - 1, y - 1, size + 2), "", Math.clamp((k.hush() - now) / HUSH_TICKS, 0, 1), true, -1));
        tools.add(new CombatHud.Tool((g, x, y, size) -> icon(g, 0, x - 1, y - 1, size + 2), "", 1, k.sheath() == Sheath.WORN, -1));
    }
}
