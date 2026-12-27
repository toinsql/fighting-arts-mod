package fightingarts.mixin;

import fightingarts.CombatRestrictions;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The swap key over an item, in any screen, skips the check of the slot. */
@Mixin(AbstractContainerMenu.class)
abstract class OffhandSwapMixin {
    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void fightingarts$keepOffhandFree(int index, int button, ClickType click, Player player, CallbackInfo ci) {
        if (click == ClickType.SWAP && button == Inventory.SLOT_OFFHAND && CombatRestrictions.active(player)) ci.cancel();
    }
}
