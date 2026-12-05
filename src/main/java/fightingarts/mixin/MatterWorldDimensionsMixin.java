package fightingarts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Lifecycle;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldDimensions.class)
abstract class MatterWorldDimensionsMixin {
    @Unique private static final ResourceKey<LevelStem> fightingarts$arena = ResourceKey.create(Registries.LEVEL_STEM,
            ResourceLocation.fromNamespaceAndPath("fightingarts", "matter_domain"));
    @Unique private static final Set<ResourceKey<LevelStem>> fightingarts$builtins =
            Set.of(LevelStem.OVERWORLD, LevelStem.NETHER, LevelStem.END, fightingarts$arena);
    @Shadow @Final private Map<ResourceKey<LevelStem>, LevelStem> dimensions;

    @Inject(method = "checkStability", at = @At("HEAD"), cancellable = true)
    private static void fightingarts$knownArena(ResourceKey<LevelStem> key, LevelStem value,
                                                 CallbackInfoReturnable<Lifecycle> callback) {
        if (key.equals(fightingarts$arena) && fightingarts$isStandardArena(value)) callback.setReturnValue(Lifecycle.stable());
    }

    @ModifyExpressionValue(method = "bake", at = @At(value = "INVOKE",
            target = "Lcom/mojang/serialization/Lifecycle;experimental()Lcom/mojang/serialization/Lifecycle;"))
    private Lifecycle fightingarts$arenaDoesNotAddExperimentalLifecycle(Lifecycle original, Registry<LevelStem> registry) {
        if (!fightingarts$builtins.containsAll(registry.registryKeySet()) || !fightingarts$builtins.containsAll(dimensions.keySet()))
            return original;
        LevelStem arena = registry.getOptional(fightingarts$arena).orElse(dimensions.get(fightingarts$arena));
        return fightingarts$isStandardArena(arena) ? Lifecycle.stable() : original;
    }

    @Unique private static boolean fightingarts$isStandardArena(LevelStem stem) {
        if (stem == null || !stem.type().is(BuiltinDimensionTypes.END) || !(stem.generator() instanceof FlatLevelSource flat))
            return false;
        var settings = flat.settings();
        var layers = settings.getLayersInfo();
        return settings.getBiome().is(Biomes.THE_VOID) && settings.structureOverrides().filter(set -> set.size() == 0).isPresent()
                && layers.size() == 1 && layers.getFirst().getHeight() == 1 && layers.getFirst().getBlockState().is(Blocks.BLACK_CONCRETE);
    }
}
