package fightingarts;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Verifies player messages survive the weapon wrapper and leave other deaths unchanged. */
final class DeathMessageCheck {
    private static volatile boolean done;
    static void install() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (done || !(e.getEntity() instanceof ServerPlayer player)) return;
            var original = player.damageSources().playerAttack(player);
            var weapon = new ItemStack(Items.IRON_SWORD);
            for (String key : List.of("santoryu_basic", "santoryu_1", "santoryu_2", "santoryu_3", "santoryu_5", "santoryu_7", "santoryu_awakening",
                    "enxada_basic", "enxada_1", "enxada_2", "enxada_3", "enxada_6", "enxada_7", "enxada_awakening",
                    "materia_basic", "materia_1", "materia_2", "materia_3", "materia_6", "materia_7", "materia_awakening",
                    "kungfu_basic", "kungfu_awakening", "kungfu_kicks", "kungfu_fists",
                    "kungfu_throw", "kungfu_palm", "kungfu_heel", "kungfu_surge",
                    "kungfu_drown", "kungfu_pool", "kungfu_dragons", "kungfu_rain")) {
                var source = StyleWeaponEffects.source(StyleDeathMessage.source(original, key), List.of(weapon));
                var message = source.getLocalizedDeathMessage(player);
                if (!(message.getContents() instanceof TranslatableContents translated)
                        || !translated.getKey().equals("death.attack.fightingarts." + key)
                        || translated.getArgs().length != 2 || source.getEntity() != player
                        || source.getWeaponItem() != weapon || source.typeHolder() != original.typeHolder())
                    throw new AssertionError("FA-DEATH FAIL " + key);
                var zombie = EntityType.ZOMBIE.create(player.serverLevel());
                if (!source.getLocalizedDeathMessage(zombie).equals(original.getLocalizedDeathMessage(zombie)))
                    throw new AssertionError("FA-DEATH FAIL non-player " + key);
            }
            System.out.println("FA-DEATH verified player messages, attackers, weapons, damage types and non-player fallback");
            done = true;
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (done) { System.out.println("FA-REVIEW PASS"); Minecraft.getInstance().stop(); }
        });
    }
}
