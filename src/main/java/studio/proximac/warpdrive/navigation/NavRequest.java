package studio.proximac.warpdrive.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public record NavRequest(BlockPos console, boolean engage, int mapX, int mapZ, Vec3 target) implements CustomPacketPayload {
    public static final Type<NavRequest> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("warpdrive", "nav_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NavRequest> CODEC = StreamCodec.of((buf, r) -> {
        buf.writeBlockPos(r.console()); buf.writeBoolean(r.engage()); buf.writeInt(r.mapX()); buf.writeInt(r.mapZ());
        NavReply.writeVec(buf, r.target());
    }, buf -> new NavRequest(buf.readBlockPos(), buf.readBoolean(), buf.readInt(), buf.readInt(), NavReply.readVec(buf)));
    @Override public Type<NavRequest> type() { return TYPE; }
}
