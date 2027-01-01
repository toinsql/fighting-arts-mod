package fightingarts;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;

/** A letter of introduction. Opened, it becomes a compass to the nearest master that this world knows. */
final class MasterLetter extends Item {
    MasterLetter(Properties p) { super(p); }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack letter = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel world)) return InteractionResultHolder.success(letter);
        StyleId style = null;
        BlockPos at = null;
        // The weapons somebody carries tell which master is meant.
        StyleId own = StyleService.equippedStyle(player);
        if (Masters.exists(own)) at = DojoBook.nearest(world, style = own, player.blockPosition());
        for (StyleId s : StyleId.values()) if (at == null && Masters.exists(s)) at = DojoBook.nearest(world, style = s, player.blockPosition());
        if (at == null) {
            player.displayClientMessage(Component.translatable("message.fightingarts.master.nowhere"), true);
            return InteractionResultHolder.fail(letter);
        }
        ItemStack compass = new ItemStack(Items.COMPASS);
        compass.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(level.dimension(), at)), false));
        compass.set(DataComponents.ITEM_NAME, Component.translatable("item.fightingarts.master_compass", Component.translatable(Masters.of(style).name())));
        player.playNotifySound(SoundEvents.BOOK_PAGE_TURN, net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
        player.displayClientMessage(Component.translatable("message.fightingarts.master.found", Component.translatable(Masters.of(style).name()),
                (int) Math.hypot(at.getX() - player.getX(), at.getZ() - player.getZ())), false);
        return InteractionResultHolder.consume(compass);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.fightingarts.master_letter.hint").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
