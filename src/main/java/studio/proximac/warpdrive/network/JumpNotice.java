package studio.proximac.warpdrive.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Marks a discontinuity in a ship's normal Sable snapshot stream. */
public record JumpNotice(UUID ship, Vec3 from, Vec3 delta) implements CustomPacketPayload {
    public static final Type<JumpNotice> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("warpdrive", "jump_notice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JumpNotice> CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeUUID(value.ship());
                writeVector(buf, value.from());
                writeVector(buf, value.delta());
            }, buf -> new JumpNotice(buf.readUUID(), readVector(buf), readVector(buf)));

    private static void writeVector(RegistryFriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x); buf.writeDouble(v.y); buf.writeDouble(v.z);
    }
    private static Vec3 readVector(RegistryFriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }
    @Override public Type<JumpNotice> type() { return TYPE; }
}
