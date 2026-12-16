package fightingarts.mixin;

import fightingarts.StyleWeapons;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.enchantment.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(ExperienceOrb.class)
abstract class HighwoodMending {
    @ModifyVariable(method="repairPlayerItems", at=@At("STORE"), ordinal=0)
    private Optional<EnchantedItemInUse> highwood$repair(Optional<EnchantedItemInUse> selected, ServerPlayer player, int xp) {
        var kit = StyleWeapons.of(player);
        if (!kit.highwood()) return selected;
        var bow = kit.getItem(0);
        if (!bow.isDamaged() || !EnchantmentHelper.has(bow, EnchantmentEffectComponents.REPAIR_WITH_XP)) return selected;
        int candidates = 0;
        for (var stack : player.getAllSlots())
            if (stack.isDamaged() && EnchantmentHelper.has(stack, EnchantmentEffectComponents.REPAIR_WITH_XP)) candidates++;
        if (selected.isPresent() && player.getRandom().nextInt(candidates+1)!=0) return selected;
        return Optional.of(new EnchantedItemInUse(bow,EquipmentSlot.MAINHAND,player));
    }
}
