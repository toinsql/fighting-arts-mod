package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fightingarts.client.WeaponSlotsHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
abstract class WeaponSlotOverlayMixin {
    @Inject(method = "isHovering(Lnet/minecraft/world/inventory/Slot;DD)Z", at = @At("HEAD"), cancellable = true)
    private void fightingarts$prioritizeWeaponSlots(Slot slot, double x, double y, CallbackInfoReturnable<Boolean> cir) {
        if (WeaponSlotsHud.coversSlotAt((AbstractContainerScreen<?>) (Object) this, slot, x, y))
            cir.setReturnValue(false);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlot(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;)V"))
    private void fightingarts$clipCoveredSlots(AbstractContainerScreen<?> screen, GuiGraphics graphics, Slot slot,
                                             Operation<Void> render) {
        WeaponSlotsHud.renderUncoveredSlot(screen, graphics, slot, () -> render.call(screen, graphics, slot));
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;IIF)V"))
    private void fightingarts$clipCoveredHighlight(AbstractContainerScreen<?> screen, GuiGraphics graphics, Slot slot,
                                                  int x, int y, float partial, Operation<Void> render) {
        WeaponSlotsHud.renderUncoveredSlot(screen, graphics, slot,
                () -> render.call(screen, graphics, slot, x, y, partial));
    }
}
