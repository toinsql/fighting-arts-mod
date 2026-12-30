package fightingarts;

import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** An observer cannot request a cast or change a meter through this payload. */
public record MobFrame(int id, UUID uuid, StyleId style, String action, long start, long contact,
                       long end, boolean empowered, boolean fist, int combo, int energy, int charge, int required,
                       long awakeUntil, int duration, long sent, Vec3 right, Vec3 left) implements CustomPacketPayload {
    static final Type<MobFrame> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("fightingarts","mob_frame"));
    static final StreamCodec<RegistryFriendlyByteBuf,MobFrame> CODEC = StreamCodec.of((b,f) -> {
        b.writeVarInt(f.id); b.writeUUID(f.uuid); b.writeEnum(f.style); b.writeUtf(f.action,32);
        b.writeLong(f.start); b.writeLong(f.contact); b.writeLong(f.end);
        b.writeBoolean(f.empowered); b.writeBoolean(f.fist); b.writeVarInt(f.combo); b.writeVarInt(f.energy);
        b.writeVarInt(f.charge); b.writeVarInt(f.required); b.writeLong(f.awakeUntil);
        b.writeVarInt(f.duration); b.writeLong(f.sent);
        writePoint(b,f.right); writePoint(b,f.left);
    }, b -> new MobFrame(b.readVarInt(), b.readUUID(), b.readEnum(StyleId.class), b.readUtf(32),
            b.readLong(), b.readLong(), b.readLong(), b.readBoolean(), b.readBoolean(), b.readVarInt(), b.readVarInt(),
            b.readVarInt(), b.readVarInt(), b.readLong(), b.readVarInt(), b.readLong(), readPoint(b), readPoint(b)));

    private static void writePoint(RegistryFriendlyByteBuf b, Vec3 v) {
        b.writeBoolean(v != null);
        if (v != null) { b.writeDouble(v.x); b.writeDouble(v.y); b.writeDouble(v.z); }
    }

    private static Vec3 readPoint(RegistryFriendlyByteBuf b) {
        return b.readBoolean() ? new Vec3(b.readDouble(),b.readDouble(),b.readDouble()) : null;
    }
    @Override public Type<MobFrame> type() { return TYPE; }
}
