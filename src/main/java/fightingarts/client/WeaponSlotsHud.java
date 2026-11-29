package fightingarts.client;

import fightingarts.StyleWeaponSlot;
import fightingarts.StyleWeapons;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

public final class WeaponSlotsHud {
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int SIZE = StyleWeaponSlot.SPACING;
    private static final WeakHashMap<AbstractContainerScreen<?>, Panel> PANELS = new WeakHashMap<>();
    private static boolean pinned;
    private static boolean pinPressed;

    private WeaponSlotsHud() {}

    static void render(ContainerScreenEvent.Render.Background event) {
        var screen = event.getContainerScreen();
        Panel panel = update(screen, event.getMouseX(), event.getMouseY());
        if (panel == null) return;
        var graphics = event.getGuiGraphics();
        for (int i = 0; i < panel.slotCount; i++)
            graphics.blitSprite(SLOT, panel.left + SIZE * i, panel.top, SIZE, SIZE);
        if (!panel.expanded) return;

        int x = panel.pinX(), y = panel.top;
        graphics.blitSprite(SLOT, x, y, SIZE, SIZE);
        boolean hovered = panel.pinContains(event.getMouseX(), event.getMouseY());
        graphics.fill(x + 1, y + 1, x + 17, y + 17, hovered ? 0xff535963 : 0xff353941);
        int metal = pinned ? 0xffffcd70 : 0xffdedfe4;
        graphics.fill(x + 6, y + 4, x + 12, y + 6, metal);
        graphics.fill(x + 7, y + 6, x + 11, y + 9, metal);
        graphics.fill(x + 5, y + 9, x + 13, y + 11, metal);
        graphics.fill(x + 8, y + 11, x + 10, y + 14, metal);
        graphics.fill(x + 8, y + 14, x + 9, y + 15, metal);
    }

    static void tooltip(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        Panel panel = PANELS.get(screen);
        if (panel != null && panel.pinContains(event.getMouseX(), event.getMouseY())) {
            event.getGuiGraphics().renderTooltip(Minecraft.getInstance().font,
                    Component.translatable(pinned ? "gui.fightingarts.weapon_slots.unpin" : "gui.fightingarts.weapon_slots.pin"),
                    event.getMouseX(), event.getMouseY());
        }
    }

    static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() == 0) pinPressed = false;
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        Panel panel = update(screen, event.getMouseX(), event.getMouseY());
        if (panel == null || !panel.pinContains(event.getMouseX(), event.getMouseY())) return;
        if (event.getButton() == 0) {
            pinned = !pinned;
            pinPressed = true;
        }
        event.setCanceled(true);
    }

    static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (event.getButton() == 0 && pinPressed) {
            pinPressed = false;
            event.setCanceled(true);
        }
    }

    private static Panel update(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        boolean creative = screen instanceof CreativeModeInventoryScreen;
        if (!creative && !(screen instanceof InventoryScreen)) return null;
        var player = Minecraft.getInstance().player;
        if (player == null || screen.getMenu().slots.stream().noneMatch(WeaponSlotsHud::isWeaponSlot)) {
            PANELS.remove(screen);
            return null;
        }
        int count = StyleWeapons.of(player).visibleSlots();
        int left = screen.getGuiLeft() + (creative ? StyleWeaponSlot.CREATIVE_X : StyleWeaponSlot.SURVIVAL_X) - 1;
        int top = screen.getGuiTop() + (creative ? StyleWeaponSlot.CREATIVE_Y : StyleWeaponSlot.SURVIVAL_Y) - 1;
        Panel previous = PANELS.get(screen);
        int hoverWidth = SIZE * (previous != null && previous.expanded ? count + 1 : 1);
        boolean expanded = pinned || (mouseX >= left && mouseX < left + hoverWidth && mouseY >= top && mouseY < top + SIZE);
        var panel = new Panel(left, top, expanded ? count : 1, expanded);
        PANELS.put(screen, panel);
        for (Slot slot : player.inventoryMenu.slots) {
            if (slot instanceof StyleWeaponSlot weapon) weapon.setVisible(weapon.position() < panel.slotCount);
        }
        return panel;
    }

    private static boolean isWeaponSlot(Slot slot) {
        return slot.container instanceof StyleWeapons;
    }

    public static boolean coversSlotAt(AbstractContainerScreen<?> screen, Slot slot, double x, double y) {
        return !isWeaponSlot(slot) && coversPoint(screen, x, y);
    }

    public static boolean coversPoint(AbstractContainerScreen<?> screen, double x, double y) {
        Panel panel = PANELS.get(screen);
        return panel != null && x >= panel.left && x < panel.right()
                && y >= panel.top && y < panel.top + SIZE;
    }

    public static void renderUncoveredRecipe(AbstractContainerScreen<?> screen, GuiGraphics graphics, Runnable draw) {
        Panel panel = PANELS.get(screen);
        if (panel == null || !panel.expanded) draw.run();
        else drawOutside(panel, graphics, 0, 0, graphics.guiWidth(), graphics.guiHeight(), draw);
    }

    public static void renderUncoveredSlot(AbstractContainerScreen<?> screen, GuiGraphics graphics, Slot slot, Runnable draw) {
        Panel panel = PANELS.get(screen);
        if (panel == null || isWeaponSlot(slot)) {
            draw.run();
            return;
        }
        int x = screen.getGuiLeft() + slot.x, y = screen.getGuiTop() + slot.y;
        drawOutside(panel, graphics, x - 1, y - 1, x + 20, y + 18, draw);
    }

    private static void drawOutside(Panel panel, GuiGraphics graphics, int left, int top, int right, int bottom, Runnable draw) {
        int cutLeft = Math.max(left, panel.left), cutRight = Math.min(right, panel.right());
        int cutTop = Math.max(top, panel.top), cutBottom = Math.min(bottom, panel.top + SIZE);
        if (cutLeft >= cutRight || cutTop >= cutBottom) {
            draw.run();
            return;
        }
        drawClipped(graphics, left, top, right, cutTop, draw);
        drawClipped(graphics, left, cutBottom, right, bottom, draw);
        drawClipped(graphics, left, cutTop, cutLeft, cutBottom, draw);
        drawClipped(graphics, cutRight, cutTop, right, cutBottom, draw);
    }

    private static void drawClipped(GuiGraphics graphics, int left, int top, int right, int bottom, Runnable draw) {
        if (left >= right || top >= bottom) return;
        graphics.enableScissor(left, top, right, bottom);
        try {
            draw.run();
        } finally {
            graphics.disableScissor();
        }
    }

    private record Panel(int left, int top, int slotCount, boolean expanded) {
        int pinX() { return left + SIZE * slotCount; }
        int right() { return pinX() + (expanded ? SIZE : 0); }
        boolean pinContains(double x, double y) {
            return expanded && x >= pinX() && x < right() && y >= top && y < top + SIZE;
        }
    }
}
