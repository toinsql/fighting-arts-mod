package fightingarts;

import com.mojang.blaze3d.platform.InputConstants;
import fightingarts.client.SkillHud;
import fightingarts.client.StyleClient;
import java.io.File;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

final class AuroraCheck {
    private static final Minecraft MC = Minecraft.getInstance();
    private static CombatConsumables.Snapshot start, stop;
    private static int stage, timeout;
    private static String capture;
    private static long aimTick;
    private static Vec3 launchPosition;
    private static double upgradeHeight;
    private static int launchEnergy;
    private static volatile boolean prepared;

    static void install() {
        var receiver = StyleNetwork.clientConsumableReceiver;
        StyleNetwork.clientConsumableReceiver = snapshot -> {
            receiver.accept(snapshot);
            if (MC.player != null && MC.player.getUUID().equals(snapshot.player())) {
                if (snapshot.duration() > 0) start = snapshot;
                else stop = snapshot;
            }
        };
        FixtureCommands.prepareAfterClearingKit(player -> {
            prepare(player);
            prepared = true;
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post event) -> {
            if (capture == null) return;
            event.getGuiGraphics().flush();
            Screenshot.grab(new File("."), capture + ".png", MC.getMainRenderTarget(), text -> System.out.println(text.getString()));
            capture = null;
        });
    }

    private static void tick() {
        if (MC.player == null || MC.getSingleplayerServer() == null) return;
        MC.options.pauseOnLostFocus = false;
        if (MC.screen != null) MC.setScreen(null);
        var inventory = MC.player.getInventory();
        require(++timeout < 430, "teclado etapa " + stage);
        switch (stage) {
            case 0 -> {
                if (!prepared || !active(StyleMode.COMMON,22) || inventory.getItem(32).isEmpty()) return;
                require(CombatConsumables.firstSlot(inventory)==2,"fila normal");
                capture = "aurora_antes";
                try {
                    new ProcessBuilder("xdotool","search","--onlyvisible","--name","Minecraft","windowfocus","sleep","0.5","keydown","Shift_L","sleep","0.18","keydown","q","sleep","2.5","keyup","q","keyup","Shift_L").inheritIO().start();
                } catch(Exception ex) { throw new AssertionError(ex); }
                stage++;
            }
            case 1 -> {
                if (start == null) return;
                require(start.stack().is(CombatConsumables.AURORA.get()),"prioridade pelo teclado");
                stage++;
            }
            case 2 -> {
                if (MC.level.getGameTime() - start.tick() < 13) return;
                capture = "aurora_comendo";
                stage++;
            }
            case 3 -> {
                if (stop == null || MC.level.getGameTime()-stop.tick()<12) return;
                require(inventory.getItem(2).is(Items.APPLE) && inventory.getItem(32).isEmpty(),"consumo");
                require(SkillHud.local().awakening()==100,"despertar cheio");
                capture = "aurora_cheia";
                stage++;
            }
            case 4 -> {
                if (MC.level.getGameTime()-stop.tick()<47) return;
                require(inventory.getItem(2).is(Items.APPLE) && inventory.selected == 8,"sem consumo extra");
                System.out.println("FA-REVIEW PASS Shift + Q via X11, 100% no HUD, maçã preservada");
                MC.stop();
                stage++;
            }
        }
    }

    private static void prepare(ServerPlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        // Saturation and Speed can be inherited from the copied player's save.
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
        player.serverLevel().setDayTime(6000);
        for (int x = 214; x <= 227; x++) for (int z = -297; z <= -263; z++) {
            player.level().setBlock(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState(), 3);
            for (int y = 100; y <= 121; y++) player.level().setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
        }
        player.connection.teleport(220.5, 100, -290.5, 0, 0);
        player.getInventory().selected = 8;
        for (int i = 0; i < 9; i++) player.getInventory().setItem(i, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.getInventory().setItem(2, new ItemStack(Items.APPLE));
        player.getInventory().setItem(5, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
        player.getInventory().setItem(7, new ItemStack(Items.COOKED_BEEF));
        player.getInventory().setItem(32,new ItemStack(CombatConsumables.AURORA.get()));
        player.getFoodData().setFoodLevel(8);
        player.getFoodData().setSaturation(0);
        player.connection.send(new ClientboundSetCarriedItemPacket(8));
        for (int i = 0; i < 3; i++) StyleWeapons.of(player).setItem(i, new ItemStack(Items.IRON_SWORD));
        StyleService.toggle(player, StyleMode.COMMON);
        var state = StyleService.current(player);
        require(state != null && state.mode() == StyleMode.COMMON,
                "Simple accepts prepared kit: selected=" + player.getInventory().selected + " main=" + player.getMainHandItem()
                        + " off=" + player.getOffhandItem() + " living=" + player.isAlive()
                        + " valid=" + StyleService.validKit(player, StyleId.SANTORYU));
        MC.execute(() -> {
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            bindDrop(GLFW.GLFW_KEY_Q);
            MC.options.renderDistance().set(6);
            MC.options.simulationDistance().set(5);
        });
    }

    private static double leapRange(StyleMode mode) {
        return LeapTrajectory.aim(MC.player, launchPosition, MC.player.getEyePosition(), MC.player.getLookAngle(), mode)
                .landing().subtract(launchPosition).horizontalDistance();
    }

    private static boolean active(StyleMode mode, int age) {
        var state = StyleClient.local();
        return state != null && state.mode() == mode && state.phase().equals("ACTIVE")
                && MC.level.getGameTime() - state.phaseStart() >= age;
    }

    private static void press() {
        start = stop = null;
        keyboard(GLFW.GLFW_KEY_Q, GLFW.GLFW_PRESS);
    }

    private static void release() {
        keyboard(GLFW.GLFW_KEY_Q, GLFW.GLFW_RELEASE);
    }

    private static void keyboard(int key, int action) {
        MC.keyboardHandler.keyPress(MC.getWindow().getWindow(), key, GLFW.glfwGetKeyScancode(key), action, 0);
    }

    private static void bindDrop(int key) {
        MC.options.keyDrop.setKey(InputConstants.Type.KEYSYM.getOrCreate(key));
        KeyMapping.resetMapping();
    }

    private static void server(Consumer<ServerPlayer> action) {
        var server = MC.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError("FA-CONSUMABLE FAIL " + message);
    }
}
