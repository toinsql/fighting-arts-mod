package fightingarts;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class StyleWeaponCheck {
    private static int ticks, stage, next;
    private static Cow target;

    static void install() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            var mc = Minecraft.getInstance();
            mc.options.pauseOnLostFocus = false;
            if (mc.player != null && mc.screen != null) mc.setScreen(null);
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) check(player);
        });
    }

    private static void check(ServerPlayer player) {
        if (++ticks < 40 || ticks < next || stage == 6) return;
        require(ticks < 430, "timed out at stage " + stage);
        var kit = StyleWeapons.of(player);
        var state = StyleService.current(player);
        var enchantments = player.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        switch (stage) {
            case 0 -> {
                StyleService.logout(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
                player.setGameMode(GameType.SURVIVAL);
                player.clearFire();
                player.setSprinting(false);
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                for (int x = 218; x <= 222; x++) for (int z = -295; z <= -287; z++) {
                    player.serverLevel().setBlockAndUpdate(new BlockPos(x, 99, z), Blocks.STONE.defaultBlockState());
                    for (int y = 100; y <= 103; y++)
                        player.serverLevel().setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                }
                player.connection.teleport(220.5, 100, -292.5, 0, 0);
                var sword = new ItemStack(Items.IRON_SWORD);
                sword.enchant(enchantments.getHolderOrThrow(Enchantments.FIRE_ASPECT), 2);
                sword.enchant(enchantments.getHolderOrThrow(Enchantments.SHARPNESS), 2);
                kit.clearContent();
                kit.setItem(0, sword);
                kit.setItem(1, new ItemStack(Items.IRON_SWORD));
                kit.setItem(2, new ItemStack(Items.IRON_SWORD));
                StyleService.toggle(player, StyleMode.SIMPLE);
                next = ticks + 25;
            }
            case 1 -> {
                if (!active(state, StyleId.SANTORYU) || !player.onGround()) return;
                checkLockedSlots(player);
                target = cow(player);
                player.attack(target);
                require(target.getRemainingFireTicks() > 0, "Santoryu right-hand blade applies Fire Aspect");
                require(Math.abs(target.getHealth() - 192.5f) < .02, "Sharpness II adds 1.5 to the six-point hit, health " + target.getHealth());
                target.discard();
                var levelBlade = SwordSweepGeometry.blade(player, 1, 0, .2, 1);
                player.setXRot(45);
                var loweredBlade = SwordSweepGeometry.blade(player, 1, 0, .2, 1);
                player.setXRot(0);
                var expected = levelBlade[1].subtract(levelBlade[0]).xRot((float)-Math.PI / 4);
                require(expected.distanceTo(loweredBlade[1].subtract(loweredBlade[0])) < .005,
                        "the server sweeps the blade at the aimed angle");
                var hidden = new ItemStack(Items.IRON_SWORD);
                hidden.enchant(enchantments.getHolderOrThrow(Enchantments.FIRE_ASPECT), 2);
                player.setItemInHand(InteractionHand.MAIN_HAND, hidden);
                next = ticks + 16;
            }
            case 2 -> {
                target = cow(player);
                player.attack(target);
                require(target.getRemainingFireTicks() <= 0 && target.getHealth() < 200,
                        "left blade hits without hidden hotbar Fire Aspect, combo " + StyleService.current(player).combo()
                                + ", health " + target.getHealth() + ", fire ticks " + target.getRemainingFireTicks());
                target.discard();
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                StyleService.toggle(player, StyleMode.SIMPLE);
            }
            case 3 -> {
                if (state != null && !state.phase().equals("OFF")) return;
                var slot = player.inventoryMenu.slots.stream().filter(StyleWeaponSlot.class::isInstance).findFirst().orElseThrow();
                player.inventoryMenu.clicked(slot.index, 0, ClickType.PICKUP, player);
                require(!player.inventoryMenu.getCarried().isEmpty() && slot.getItem().isEmpty(),
                        "the kit can be removed once the style is off");
                player.inventoryMenu.clicked(slot.index, 0, ClickType.PICKUP, player);
                var hoe = new ItemStack(Items.IRON_HOE);
                hoe.enchant(enchantments.getHolderOrThrow(Enchantments.FIRE_ASPECT), 2);
                kit.clearContent();
                kit.setItem(0, hoe);
                StyleService.toggle(player, StyleMode.SIMPLE);
            }
            case 4 -> {
                if (!active(state, StyleId.ENXADA)) return;
                checkLockedSlots(player);
                target = cow(player);
                StyleService.attack(player, false);
                next = ticks + 8;
            }
            case 5 -> {
                require(target.getHealth() < 200 && target.getRemainingFireTicks() > 0,
                        "Akker normal strike applies Fire Aspect to its target");
                Minecraft.getInstance().execute(StyleWeaponCheck::checkOverlay);
            }
        }
        stage++;
    }

    private static void checkLockedSlots(ServerPlayer player) {
        var menu = player.inventoryMenu;
        for (var slot : menu.slots) {
            if (!(slot instanceof StyleWeaponSlot) || !slot.hasItem()) continue;
            var weapon = slot.getItem().copy();
            menu.clicked(slot.index, 0, ClickType.PICKUP, player);
            menu.clicked(slot.index, 0, ClickType.QUICK_MOVE, player);
            menu.clicked(slot.index, 8, ClickType.SWAP, player);
            menu.clicked(slot.index, 1, ClickType.THROW, player);
            slot.setByPlayer(ItemStack.EMPTY);
            require(ItemStack.matches(weapon, slot.getItem()) && menu.getCarried().isEmpty(),
                    "pickup, shift click, swap, drop and player replacement cannot remove an active weapon");
        }
    }

    private static void checkOverlay() {
        var mc = Minecraft.getInstance();
        var kit = StyleWeapons.of(mc.player);
        kit.setItem(0, new ItemStack(Items.IRON_SWORD));
        var screen = new InventoryScreen(mc.player);
        mc.setScreen(screen);
        var graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        int left = screen.getGuiLeft() + StyleWeaponSlot.SURVIVAL_X - 1;
        int y = screen.getGuiTop() + StyleWeaponSlot.SURVIVAL_Y + 2;
        int overlappingCraft = screen.getGuiLeft() + 101;
        int pin = left + StyleWeaponSlot.SPACING * 3 + 5;
        renderPanel(screen, graphics, left + 4, y);
        require(slotAt(screen, overlappingCraft, y) instanceof StyleWeaponSlot,
                "expanded weapon slot wins the crafting overlap");
        flipPin(screen, pin, y);
        renderPanel(screen, graphics, left - 20, y);
        require(slotAt(screen, overlappingCraft, y) instanceof StyleWeaponSlot, "pin keeps the row open");
        flipPin(screen, pin, y);
        renderPanel(screen, graphics, left - 20, y);
        var uncovered = slotAt(screen, overlappingCraft, y);
        require(uncovered != null && !(uncovered instanceof StyleWeaponSlot), "unpin restores hover-to-close and crafting input");
        mc.setScreen(null);
        System.out.println("FA-REVIEW PASS weapon enchantments, kit lock, crafting overlap and pin");
        mc.stop();
    }

    private static void renderPanel(InventoryScreen screen, GuiGraphics graphics, int x, int y) {
        screen.render(graphics, x, y, 0);
        graphics.flush();
    }

    private static void flipPin(InventoryScreen screen, int x, int y) {
        require(NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonPressed.Pre(screen, x, y, 0)).isCanceled(),
                "pin consumes press before underlying slots");
        require(NeoForge.EVENT_BUS.post(new ScreenEvent.MouseButtonReleased.Pre(screen, x, y, 0)).isCanceled(),
                "pin consumes release before underlying slots");
    }

    private static net.minecraft.world.inventory.Slot slotAt(InventoryScreen screen, double x, double y) {
        try {
            var findSlot = AbstractContainerScreen.class.getDeclaredMethod("findSlot", double.class, double.class);
            findSlot.setAccessible(true);
            return (net.minecraft.world.inventory.Slot)findSlot.invoke(screen, x, y);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static boolean active(StyleState state, StyleId style) {
        return state != null && state.style() == style && state.phase().equals("ACTIVE");
    }

    private static Cow cow(ServerPlayer player) {
        Cow cow = EntityType.COW.create(player.serverLevel());
        cow.setNoAi(true);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        cow.setHealth(200);
        cow.setPos(player.getX(), player.getY(), player.getZ() + 2);
        player.serverLevel().addFreshEntity(cow);
        return cow;
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError("FA-WEAPON FAIL " + message);
    }
}
