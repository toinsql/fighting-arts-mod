package fightingarts;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class MatterDomainEffects {
    public static final int INVENTORY_SLOTS = 41;
    public static final int DURATION = 600;

    private MatterDomainEffects() {}

    public static List<Holder.Reference<MobEffect>> harmful() {
        return BuiltInRegistries.MOB_EFFECT.holders()
                .filter(entry -> entry.key().location().getNamespace().equals("minecraft")
                        && entry.value().getCategory() == MobEffectCategory.HARMFUL && !entry.value().isInstantenous())
                .sorted(Comparator.comparing(entry -> entry.key().location().getPath()))
                .toList();
    }
}
