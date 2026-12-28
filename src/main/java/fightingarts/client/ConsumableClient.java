package fightingarts.client;

import fightingarts.CombatConsumables;
import fightingarts.StyleNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

public final class ConsumableClient {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final Map<UUID, Use> USES = new HashMap<>();
    private static ClientLevel level;
    private static boolean sentHeld;
    private static boolean windowActive;

    private ConsumableClient() {}

    static void install() {
        NeoForge.EVENT_BUS.addListener(ConsumableClient::key);
        StyleNetwork.clientConsumableReceiver = snapshot -> {
            updateWorld();
            if (!snapshot.stack().isEmpty()) {
                USES.put(snapshot.player(), new Use(snapshot));
            } else {
                Use use = USES.get(snapshot.player());
                if (use != null) use.stop = snapshot.tick();
            }
        };
    }

    private static void updateWorld() {
        if (MC.level == level) return;
        level = MC.level;
        USES.clear();
        sentHeld = false;
    }

    private static void key(InputEvent.Key event) {
        if (event.getKey() != GLFW.GLFW_KEY_Q || event.getAction() == GLFW.GLFW_REPEAT) return;
        updateWorld();
        if (event.getAction() == GLFW.GLFW_RELEASE) sendHeld(false);
        else if (canUseKey()) sendHeld(true);
    }

    private static boolean canUseKey() {
        return level != null && MC.screen == null && MC.getOverlay() == null && MC.player != null
                && MC.player.isAlive() && !MC.player.isSpectator() && StyleClient.attackMode();
    }

    private static void sendHeld(boolean held) {
        if (held == sentHeld || MC.getConnection() == null) return;
        sentHeld = held;
        StyleNetwork.requestConsumable(held, net.minecraft.client.gui.screens.Screen.hasShiftDown());
    }

    static void tick() {
        updateWorld();
        boolean focused = MC.isWindowActive();
        if (!canUseKey() || windowActive && !focused) sendHeld(false);
        windowActive = focused;
        if (level == null) return;
        long now = level.getGameTime();
        USES.values().removeIf(use -> now >= use.end() + 4);
    }

    static Frame frame(Player player, float partialTick) {
        Use use = USES.get(player.getUUID());
        if (use == null) return null;
        double now = player.level().getGameTime() + (double) partialTick;
        double elapsed = Math.max(0, now - use.snapshot.tick());
        double stopAge = Math.max(0, now - use.end());
        double playingTime = Math.max(0, Math.min(elapsed, use.end() - use.snapshot.tick()));
        float draw = (float)(AttackHotbar.ease(playingTime / 2) * (1 - AttackHotbar.ease(stopAge / 4)));
        float progress = (float)Math.clamp(playingTime / use.snapshot.duration(), 0, 1);
        return new Frame(use.snapshot.stack(), draw, progress, now < use.end());
    }

    static void poseLeftArm(PlayerModel<?> model, Player player, float partialTick) {
        var consumption = frame(player, partialTick);
        if (consumption == null) return;
        float draw = consumption.draw();
        float bite = (float)Math.sin(consumption.progress() * Math.PI * 10) * .06f;
        model.leftArm.xRot = Mth.lerp(draw, model.leftArm.xRot, -1.82f + .35f * model.head.xRot + bite);
        model.leftArm.yRot = Mth.lerp(draw, model.leftArm.yRot, .4f);
        model.leftArm.zRot = Mth.lerp(draw, model.leftArm.zRot, -.32f);
    }

    public static int remainingForAnimation(Player player, float partialTick, int vanillaRemaining) {
        Frame frame = frame(player, partialTick);
        return player != MC.player || frame == null || player.isUsingItem() ? vanillaRemaining
                : Math.max(0, Math.round((1 - frame.progress()) * frame.stack().getUseDuration(player)));
    }

    public static float chewPhase(Player player, float partialTick, float vanillaPhase) {
        if (player != MC.player || player.isUsingItem()) return vanillaPhase;
        Use use = USES.get(player.getUUID());
        if (use == null || use.snapshot.stack().getUseAnimation() != UseAnim.EAT) return vanillaPhase;
        // Vanilla takes abs(cos(phase)). A half-turn every six game ticks only changes the visual bob.
        float elapsed = frame(player, partialTick).progress() * use.snapshot.duration();
        return elapsed * ((float)Math.PI / 6);
    }

    /** The food or potion that Q uses, filling while it is being used. Null without one. */
    static CombatHud.Tool tool(float partialTick) {
        int slot = CombatConsumables.firstSlot(MC.player.getInventory(), net.minecraft.client.gui.screens.Screen.hasShiftDown());
        Frame frame = frame(MC.player, partialTick);
        boolean using = frame != null && frame.active();
        if (slot < 0 && !using) return null;
        ItemStack stack = using ? frame.stack() : MC.player.getInventory().getItem(slot);
        return new CombatHud.Tool((graphics, x, y, size) -> {
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(x, y, 0);
            pose.scale(size / 16f, size / 16f, 1);
            graphics.renderItem(stack, 0, 0);
            pose.popPose();
        }, "Q", using ? frame.progress() : 1, true, stack.getCount() > 1 ? stack.getCount() : -1);
    }

    record Frame(ItemStack stack, float draw, float progress, boolean active) {}

    private static final class Use {
        private final CombatConsumables.Snapshot snapshot;
        private long stop = Long.MAX_VALUE;

        private Use(CombatConsumables.Snapshot snapshot) {
            this.snapshot = snapshot;
        }

        private long end() {
            return Math.min(stop, snapshot.tick() + snapshot.duration());
        }
    }
}
