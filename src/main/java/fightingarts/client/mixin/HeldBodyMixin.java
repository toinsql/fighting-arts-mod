package fightingarts.client.mixin;

import fightingarts.client.CombatFeedbackClient;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A struck body stays in its place during an impact frame and flies right after it. Only the picture waits. */
@Mixin(EntityRenderDispatcher.class)
abstract class HeldBodyMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double fightingarts$heldX(double x, Entity entity) { return x + CombatFeedbackClient.held(entity).x; }

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double fightingarts$heldY(double y, Entity entity) { return y + CombatFeedbackClient.held(entity).y; }

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private double fightingarts$heldZ(double z, Entity entity) { return z + CombatFeedbackClient.held(entity).z; }
}
