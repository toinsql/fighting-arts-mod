package fightingarts.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import fightingarts.client.WeaponSlotsHud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InventoryScreen.class)
abstract class InventoryWeaponOverlayMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;renderGhostRecipe(Lnet/minecraft/client/gui/GuiGraphics;IIZF)V"))
    private void fightingarts$clipGhostRecipe(RecipeBookComponent book, GuiGraphics graphics, int left, int top,
                                               boolean bigResult, float partial, Operation<Void> render) {
        // A clipped recipe may draw several times, but its animation advances only once.
        float[] delta = {partial};
        WeaponSlotsHud.renderUncoveredRecipe((InventoryScreen) (Object) this, graphics, () -> {
            render.call(book, graphics, left, top, bigResult, delta[0]);
            delta[0] = 0;
        });
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;renderTooltip(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"))
    private void fightingarts$prioritizeWeaponTooltip(RecipeBookComponent book, GuiGraphics graphics, int left, int top,
                                                     int x, int y, Operation<Void> render) {
        if (!WeaponSlotsHud.coversPoint((InventoryScreen) (Object) this, x, y))
            render.call(book, graphics, left, top, x, y);
    }
}
