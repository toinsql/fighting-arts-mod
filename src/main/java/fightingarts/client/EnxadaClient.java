package fightingarts.client;

import com.mojang.math.Axis;
import fightingarts.EnxadaNetwork;
import fightingarts.EnxadaSkills;
import fightingarts.SantoryuSkills;
import fightingarts.StyleId;
import fightingarts.StyleMode;
import fightingarts.StyleService;
import fightingarts.StyleState;
import java.util.ArrayList;
import java.util.List;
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
    private static final ResourceLocation CREST = texture("crest");
    private static final ResourceLocation AWAKENED_CREST = texture("crest_awakened");
    private static final ResourceLocation SOUL = texture("soul");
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

    /** The skill that runs now, or 0. */
    static int running() { return action(); }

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

    static List<CombatHud.Skill> row(StyleState style, SantoryuSkills.Status stamina, double now) {
        var row = new ArrayList<CombatHud.Skill>();
        if (status == null) return row;
        boolean simple = style.mode() == StyleMode.SIMPLE, allCrows = status.scarecrowMask() == 31;
        for (int i = 0; i < ICONS.length; i++) {
            if (!EnxadaSkills.allows(style.mode(), i + 1)) continue;
            var icon = ICONS[i];
            int cost = i == 7 && allCrows ? EnxadaSkills.CROW_UPGRADE_COST : EnxadaSkills.COST[i];
            boolean affordable = simple ? stamina.hasSimpleCharge(now) : stamina.energy() >= cost;
            if (i == 7) affordable &= status.souls() > 0;
            row.add(new CombatHud.Skill(i + 1, (g, x, y, size) -> image(g, icon, x, y, size, size, 64, 64),
                    Math.max(0, (i == 7 ? crowReady() : status.cooldowns().get(i)) - now), EnxadaSkills.COOLDOWN[i],
                    simple ? "" : i == 0 ? "10/s" : i == 3 ? "5/s" : Integer.toString(cost), affordable,
                    held[i] || status.action() == i + 1));
        }
        return row;
    }

    /** When the next free place for a scarecrow opens. */
    private static long crowReady() {
        long ready = Long.MAX_VALUE;
        for (int crow = 0; crow < 5; crow++) if (!status.hasScarecrow(crow)) ready = Math.min(ready, status.scarecrows().get(crow));
        return ready == Long.MAX_VALUE ? 0 : ready;
    }

    static void tools(StyleState style, List<CombatHud.Tool> tools) {
        if (status == null) return;
        tools.add(new CombatHud.Tool((g, x, y, size) -> image(g, SOUL, x, y, size, size, 64, 64), "", 1, status.souls() > 0,
                status.souls(), status.scarecrowMask(), style.mode() == StyleMode.AWAKENED ? 5 : 0));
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

    private static void image(GuiGraphics g, ResourceLocation texture, int x, int y, int w, int h, int tw, int th) {
        g.blit(texture, x, y, w, h, 0, 0, tw, th, tw, th);
    }

}
