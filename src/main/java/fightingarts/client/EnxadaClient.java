package fightingarts.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import fightingarts.EnxadaNetwork;
import fightingarts.EnxadaSkills;
import fightingarts.SantoryuSkills;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class EnxadaClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation CREST = texture("crest");
    private static final ResourceLocation AWAKENED_CREST = texture("crest_awakened");
    private static final ResourceLocation METER = texture("meter");
    private static final ResourceLocation RAIL = texture("rose_rail");
    private static final ResourceLocation SOUL = texture("soul");
    private static final ResourceLocation PANEL = texture("hud_parts");
    private static final HudTile FRAME_VINE = new HudTile(texture("rose_frame"), 64, 64, 16, 0, 32, 64, 4);
    private static final HudTile PANEL_GRAIN = new HudTile(PANEL, 256, 192, 0, 80, 96, 40, 2);
    private static final HudTile PANEL_TOP = new HudTile(PANEL, 256, 192, 0, 120, 128, 36, 2);
    private static final HudTile PANEL_BASE = new HudTile(PANEL, 256, 192, 128, 120, 116, 26, 2);
    private static final HudTile PANEL_DIVIDER = new HudTile(PANEL, 256, 192, 0, 160, 108, 12, 2);
    private static final HudTile METER_START = new HudTile(METER, 128, 36, 8, 0, 28, 36, 4);
    private static final HudTile METER_TRACK = new HudTile(METER, 128, 36, 36, 0, 16, 36, 4);
    private static final HudTile METER_END = new HudTile(METER, 128, 36, 92, 0, 32, 36, 4);
    private static final ResourceLocation[] ICONS = {
            texture("charge"), texture("slash_icon"), texture("chop"), texture("slide"), texture("vines"),
            texture("burial"), texture("ambush"), texture("souls")
    };
    private static final boolean[] held = new boolean[8];
    private static ClientLevel level;
    private static EnxadaNetwork.Status status;
    private static boolean jumpHeld;
    private static long slideJumpUntil;
    private static Vec3 lastMovePosition;
    private static Vec3 groundSlide = Vec3.ZERO;
    private static Vec3 takeoff = Vec3.ZERO;
    private static Vec3 flight = Vec3.ZERO;
    private static long flightUntil;
    private static boolean airborne;

    private EnxadaClient() {}

    static void install(IEventBus modBus) {
        EnxadaNetwork.clientStatus = packet -> {
            updateWorld();
            status = packet;
        };
        NeoForge.EVENT_BUS.addListener(EnxadaClient::tick);
        NeoForge.EVENT_BUS.addListener(EnxadaClient::fov);
        NeoForge.EVENT_BUS.addListener(EnxadaClient::camera);
        AwakeningAtmosphere.register(EnxadaCinematic::atmosphere);
        EnxadaEffects.install(modBus);
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("fightingarts", "textures/enxada/" + name + ".png");
    }

    static boolean equipped() {
        StyleState style = StyleClient.local();
        return style != null && style.style() == StyleId.ENXADA && !style.phase().equals("OFF");
    }

    public static boolean mainHandOnly() { return equipped(); }

    public static boolean guardPose(AbstractClientPlayer player) {
        StyleState style = AnimationRenderer.STATES.get(player.getUUID());
        var pose = style != null && style.style() == StyleId.ENXADA ? DefenseClient.pose(player, style) : null;
        return pose != null && pose.held();
    }

    public static boolean renderHand(RenderHandEvent event) {
        if (!equipped()) return false;
        if (event.getHand() != InteractionHand.MAIN_HAND || MC.player.isInvisible()) return true;
        var player = MC.player;
        var state = StyleClient.local();
        if (state.swords().isEmpty()) return true;
        EnxadaAnimation.firstPerson(player, state, event);
        var consumption = state.phase().equals("ACTIVE") ? ConsumableClient.frame(player, event.getPartialTick()) : null;
        if (consumption != null && consumption.draw() > .4f
                && MC.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)
            FirstPersonStyleRenderer.renderConsumable(MC, player, renderer.getModel(), event, consumption);
        return true;
    }

    public static boolean interceptAttack() { return equipped() || EnxadaEffects.restrained(); }

    public static boolean canAttack() { return equipped() && !EnxadaSkills.fogAttackOnly(action()); }

    static int aimTarget() { return equipped() && status != null && (held[5] || held[6]) ? status.aimTarget() : -1; }

    public static double grabSpin(AbstractClientPlayer player, float partial) { return EnxadaAnimation.spin(player, partial); }

    private static void camera(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) {
        if (MC.player != null && MC.options.getCameraType().isFirstPerson())
            event.setYaw(event.getYaw() + (float)grabSpin(MC.player, (float)event.getPartialTick()));
    }

    private static int action() { return equipped() && status != null ? status.action() : 0; }

    static void keys() {
        var state = StyleClient.local();
        for (int i = 0; i < MC.options.keyHotbarSlots.length; i++) {
            while (MC.options.keyHotbarSlots[i].consumeClick()) {
                int id = i + 1;
                if (!EnxadaSkills.allows(state.mode(), id) || !state.phase().equals("ACTIVE")
                        || DefenseClient.localGuarding() || EnxadaEffects.restrained()) continue;
                if (id == 1 || id == 4 || id == 6 || id == 7) {
                    if (held[i]) continue;
                    held[i] = true;
                }
                EnxadaNetwork.input(id);
            }
        }
    }

    private static void updateWorld() {
        if (MC.level == level) return;
        level = MC.level;
        status = null;
        jumpHeld = false;
        slideJumpUntil = 0;
        lastMovePosition = null;
        groundSlide = Vec3.ZERO;
        takeoff = Vec3.ZERO;
        flight = Vec3.ZERO;
        flightUntil = 0;
        airborne = false;
        java.util.Arrays.fill(held, false);
    }

    private static void tick(ClientTickEvent.Post event) {
        updateWorld();
        if (level == null || MC.player == null || MC.getConnection() == null) return;
        for (int id : new int[]{1, 4, 6, 7}) {
            if (!held[id - 1]) continue;
            boolean cancel = MC.screen != null || !equipped() || EnxadaEffects.restrained();
            if (!cancel && MC.options.keyHotbarSlots[id - 1].isDown()) continue;
            held[id - 1] = false;
            EnxadaNetwork.input(cancel && (id == 6 || id == 7) ? EnxadaSkills.CANCEL_AIM : -id);
        }
        boolean jump = MC.options.keyJump.isDown();
        long now = level.getGameTime();
        if (action() == 4 && held[3] && MC.screen == null) {
            if (jump && !jumpHeld && flightUntil == 0) slideJumpUntil = now + 5;
            if (now < slideJumpUntil && MC.player.onGround()) {
                slideJumpUntil = 0;
                takeoff = groundSlide.lengthSqr() > .001 ? groundSlide
                        : Vec3.directionFromRotation(0, MC.player.getYRot())
                                .scale(.28 * EnxadaSkills.movementMultiplier(4, StyleClient.local().mode()));
                EnxadaNetwork.input(EnxadaSkills.SLIDE_JUMP);
            }
        } else {
            slideJumpUntil = 0;
        }
        jumpHeld = jump;
    }

    static boolean movement(MovementInputUpdateEvent event) {
        boolean restrained = EnxadaEffects.restrained();
        if (!equipped() && !restrained) {
            flightUntil = 0;
            groundSlide = Vec3.ZERO;
            lastMovePosition = null;
            return false;
        }
        int id = action();
        Vec3 position = MC.player.position();
        if (id == 4 && flightUntil == 0 && lastMovePosition != null && MC.player.onGround()) {
            Vec3 displacement = position.subtract(lastMovePosition).multiply(1, 0, 1);
            double distance = displacement.horizontalDistanceSqr();
            if (distance > .001 && distance < 4) groundSlide = displacement;
        } else if (id != 4) groundSlide = Vec3.ZERO;
        lastMovePosition = position;
        StyleState state = StyleClient.local();
        boolean lock = restrained || SantoryuSkills.stunned(MC.player) || id == 3 || id == 10
                || state != null && (state.phase().equals("DRAWING") || state.phase().equals("UPGRADING")
                || state.phase().equals(StyleService.AWAKENING));
        var input = event.getInput();
        if (flightUntil > 0) {
            airborne |= !MC.player.onGround();
            if (lock || MC.level.getGameTime() >= flightUntil || airborne && MC.player.onGround()) flightUntil = 0;
            else {
                Vec3 heading = Vec3.directionFromRotation(0, MC.player.getYRot());
                input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
                input.forwardImpulse = input.leftImpulse = 0;
                Vec3 horizontal = heading.scale(flight.horizontalDistance());
                MC.player.setDeltaMovement(horizontal.x, MC.player.getDeltaMovement().y, horizontal.z);
                return true;
            }
        }
        if (lock || id == 1 || id == 4) {
            input.up = !lock;
            input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
            input.forwardImpulse = lock ? 0 : 1;
            input.leftImpulse = 0;
        }
        if (!lock && (id == 1 || id == 4 || id == 7 && input.forwardImpulse > 0)) MC.player.setSprinting(true);
        return true;
    }

    static void slideFlight(EnxadaNetwork.Effect effect) {
        if (MC.player == null || MC.player.getId() != effect.subject()) return;
        updateWorld();
        flight = takeoff;
        takeoff = Vec3.ZERO;
        flightUntil = effect.start() + effect.duration();
        airborne = false;
    }

    private static void fov(ComputeFovModifierEvent event) {
        int id = action();
        if (event.getPlayer() == MC.player && (id == 1 || id == 4 || id == 7))
            event.setNewFovModifier(Math.min(event.getNewFovModifier(), 1.13f));
    }

    static void hotbar(GuiGraphics g, StyleState style, int x, int y, double now) {
        RenderSystem.enableBlend();
        int railWidth = Math.min(82, Math.max(35, g.guiWidth() / 2 - 22));
        tiledRail(g, x - railWidth - 2, y - 6, railWidth, false);
        tiledRail(g, x + 20, y - 6, railWidth, true);
        g.blitSprite(SLOT, x, y, 18, 18);
        if (!style.swords().isEmpty()) g.renderItem(style.swords().getFirst(), x + 1, y + 1);
        if (style.mode() == StyleMode.SIMPLE && SkillHud.local() != null) {
            var stamina = SkillHud.local();
            for (int i = 0; i < SantoryuSkills.SIMPLE_CHARGES; i++) {
                int left = x + 1 + i * 4;
                g.fill(left, y - 4, left + 2, y - 2, stamina.guardReady(i) <= now ? 0xffcc9f68 : 0xff483427);
            }
            if (style.phase().equals("ACTIVE") && status != null) {
                int iconX = Math.min(g.guiWidth() - 34, x + railWidth + 23);
                boolean ready = stamina.hasSimpleCharge(now) && status.cooldowns().get(3) <= now;
                g.setColor(ready ? 1 : .55f, ready ? 1 : .55f, ready ? 1 : .55f, 1);
                image(g, ICONS[3], iconX, y, 15, 15, 64, 64);
                g.setColor(1, 1, 1, 1);
                g.drawString(MC.font, MC.options.keyHotbarSlots[3].getTranslatedKeyMessage(), iconX + 17, y + 5, 0xffebc7a1);
                drawSoulCount(g, iconX + 33, y - 12);
            }
        }
        RenderSystem.disableBlend();
    }

    private static void tiledRail(GuiGraphics g, int x, int y, int width, boolean mirror) {
        // Keep the rose and branches next to the slot on the same uninterrupted piece of artwork.
        int motifWidth = Math.min(width, 64);
        int extension = width - motifWidth;
        if (extension > 0) railSlice(g, x, y, width, 0, 14, extension + 3, mirror);

        int solid = motifWidth - 6;
        railSlice(g, x, y, width, extension, 64 - motifWidth, solid, mirror);
        for (int i = 0; i < 6; i++) {
            float opacity = (float)AttackHotbar.ease((5 - i) / 6.0);
            g.setColor(1, 1, 1, opacity);
            railSlice(g, x, y, width, width - 6 + i, 58 + i, 1, mirror);
        }
        g.setColor(1, 1, 1, 1);
    }

    private static void railSlice(GuiGraphics g, int x, int y, int railWidth, int offset, int u, int span, boolean mirror) {
        int left = x + (mirror ? railWidth - offset - span : offset);
        g.blit(RAIL, left, y, span, 26, mirror ? u + span : u, 21, mirror ? -span : span, 26, 64, 64);
    }

    static void hud(GuiGraphics g, StyleState style, SantoryuSkills.Status stamina, double now, double visibility,
                    float energyFill, float awakeningFill) {
        if (status == null || MC.player.isSpectator()) return;
        boolean awakened = style.mode() == StyleMode.AWAKENED;
        int rows = awakened ? 8 : 4;
        int rowHeight = awakened ? Math.clamp((g.guiHeight() - 75) / rows, 14, 24) : 24;
        var layout = SkillHud.panelLayout(g, rows, rowHeight, visibility);
        int x = layout.x(), y = layout.y(), extra = layout.extra();
        int frameHeight = 129 + extra;
        ConsumableClient.renderSlot(g, x, y + 3, MC.getTimer().getGameTimeDeltaPartialTick(false));
        RenderSystem.enableBlend();
        g.fill(x + 4, y + 11, x + 56, y + 11 + frameHeight, 0xf2191516);
        PANEL_GRAIN.fill(g, x + 6, y + 11, 48, frameHeight, false);
        for (int edge : new int[]{x + 4, x + 53}) {
            g.fill(edge, y + 11, edge + 3, y + 11 + frameHeight, 0xff342525);
            g.fill(edge + 1, y + 12, edge + 2, y + 10 + frameHeight, 0xff7d5a3f);
        }
        long crowWait = 0;
        if (status.scarecrowMask() != 31) {
            crowWait = Long.MAX_VALUE;
            for (int crow = 0; crow < 5; crow++) if (!status.hasScarecrow(crow))
                crowWait = Math.min(crowWait, status.scarecrows().get(crow));
        }
        for (int i = 0; i < rows; i++) {
            int skill = i;
            int row = y + 14 + i * rowHeight;
            int size = Math.min(18, rowHeight - 3);
            int left = x + 30 - size / 2, top = row + 2;
            String cost = switch (skill) {
                case 0 -> "10/s";
                case 3 -> "5/s";
                default -> Integer.toString(skill == 7 && status.scarecrowMask() == 31
                        ? EnxadaSkills.CROW_UPGRADE_COST : EnxadaSkills.COST[skill]);
            };
            double remaining = (skill == 7 ? crowWait : status.cooldowns().get(skill)) - now;
            remaining = Math.clamp(remaining, 0, EnxadaSkills.COOLDOWN[skill]);
            int plateHeight = Math.min(20, rowHeight - 2);
            int plateY = row + (rowHeight - 2 - plateHeight) / 2;
            int plateU = 96 * (i % 2), plateV = 40 * (i / 2 % 2) + 20 - plateHeight;
            g.setColor(.94f, .84f, .79f, 1);
            g.blit(PANEL, x + 6, plateY, 48, plateHeight, plateU, plateV, 96, plateHeight * 2, 256, 192);
            PANEL_DIVIDER.draw(g, x + 3, row + rowHeight - 4, false);
            g.setColor(1, 1, 1, 1);
            if (remaining > 0) g.setColor(.50f, .43f, .41f, 1);
            image(g, ICONS[skill], left, top, size, size, 64, 64);
            g.setColor(1, 1, 1, 1);
            int labelY = row + Math.min(11, rowHeight / 2);
            if (remaining > 0) SkillHud.drawNumber(g, Long.toString((long)Math.ceil(remaining / 20)), x + 30, labelY,
                    0xfff7e1cb);
            SkillHud.drawNumber(g, MC.options.keyHotbarSlots[skill].getTranslatedKeyMessage().getString(),
                    x + 13, labelY, 0xffefc698);
            int required = skill == 7 && status.scarecrowMask() == 31
                    ? EnxadaSkills.CROW_UPGRADE_COST : EnxadaSkills.COST[skill];
            boolean ready = stamina.energy() >= required;
            if (skill == 7) ready &= status.souls() > 0 && crowWait <= now;
            SkillHud.drawNumber(g, cost, x + 46, labelY, ready ? 0xffddbb8c : 0xffd88b81);
            if (skill == 7) {
                for (int crow = 0; crow < 5; crow++) {
                    int mark = x + 22 + crow * 3;
                    int color = status.hasScarecrow(crow) ? 0xffe2ba79
                            : status.scarecrows().get(crow) > now ? 0xffad7955 : 0xff4a342b;
                    g.fill(mark, row + rowHeight - 4, mark + 2, row + rowHeight - 2, color);
                }
            }
        }
        meter(g, x + 8, y + 111 + extra, 44, energyFill, 0xffbd7f4d);
        g.drawCenteredString(MC.font, stamina.energy() + "/" + SantoryuSkills.MAX_ENERGY, x + 30, y + 120 + extra,
                0xfff2dfc9);
        meter(g, x + 8, y + 130 + extra, awakened ? 44 : 35, awakeningFill, 0xff85985c);
        if (!awakened) g.drawCenteredString(MC.font, "V", x + 47, y + 130 + extra, 0xfff2dfc9);
        FRAME_VINE.fill(g, x, y + 13, FRAME_VINE.width(), frameHeight - 4, false);
        FRAME_VINE.fill(g, x + 52, y + 13, FRAME_VINE.width(), frameHeight - 4, true);
        g.setColor(.95f, .88f, .89f, 1);
        PANEL_TOP.draw(g, x - 2, y + 2, false);
        PANEL_BASE.draw(g, x + 1, y + 138 + extra, false);
        g.setColor(1, 1, 1, 1);
        image(g, awakened ? AWAKENED_CREST : CREST, x + 20, y - 1, 20, 20, 64, 64);
        image(g, CREST, x + 24, y + 138 + extra, 12, 12, 64, 64);
        drawSoulCount(g, x + 58, y + 1);
        RenderSystem.disableBlend();
    }

    private static void drawSoulCount(GuiGraphics g, int right, int y) {
        String souls = Integer.toString(status.souls());
        int x = right - MC.font.width(souls);
        image(g, SOUL, x - 10, y, 9, 9, 64, 64);
        g.drawString(MC.font, souls, x, y + 1, 0xffcdf7da);
    }

    static void title(GuiGraphics g, int center, int top, int size, float alpha) {
        title(g, center, top, size, alpha, false);
    }

    static void title(GuiGraphics g, int center, int top, int size, float alpha, boolean awakened) {
        g.setColor(1, 1, 1, alpha);
        image(g, awakened ? AWAKENED_CREST : CREST, center - size / 2, top, size, size, 64, 64);
        g.setColor(1, 1, 1, 1);
        if (alpha > .05f) g.drawCenteredString(MC.font, net.minecraft.network.chat.Component.translatable(
                awakened ? "style.fightingarts.akker.awakened" : "style.fightingarts.akker"), center, top + size + 4,
                (Math.round(alpha * 255) << 24) | (awakened ? 0xf4a8a3 : 0xfac98e));
    }

    private static void meter(GuiGraphics g, int x, int y, int width, float fraction, int color) {
        int track = width - METER_START.width() - METER_END.width();
        METER_START.draw(g, x, y, false);
        METER_TRACK.fill(g, x + METER_START.width(), y, track, METER_TRACK.height(), false);
        METER_END.draw(g, x + width - METER_END.width(), y, false);
        int filled = (int)((width - 8) * Math.clamp(fraction, 0, 1));
        if (filled > 0) g.fill(x + 4, y + 4, x + 4 + filled, y + 6, color);
    }

    private static void image(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h, int tw, int th) {
        g.blit(texture, x, y, w, h, 0, 0, tw, th, tw, th);
    }

}
