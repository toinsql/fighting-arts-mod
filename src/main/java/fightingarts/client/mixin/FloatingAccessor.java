package fightingarts.client.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Runs on the server: how long it has seen somebody in the air without being allowed to fly. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FloatingAccessor {
    @Accessor("aboveGroundTickCount")
    void fightingarts$floating(int ticks);
}
