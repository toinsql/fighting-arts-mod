package fightingarts.mixin;

import fightingarts.CombatRestrictions;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nothing goes into the second hand while the player fights with a style. */
@Mixin(Slot.class)
abstract class OffhandSlotMixin {
    @Shadow @Final public Container container;
    @Shadow @Final private int slot;

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void fightingarts$keepOffhandFree(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot == Inventory.SLOT_OFFHAND && container instanceof Inventory inventory
                && CombatRestrictions.active(inventory.player)) cir.setReturnValue(false);
    }
}
