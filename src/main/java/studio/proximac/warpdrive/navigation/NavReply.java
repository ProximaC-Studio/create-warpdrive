package studio.proximac.warpdrive.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public record NavReply(BlockPos console, boolean open, int result, Vec3 center, float radius, float charge,
                       int mapX, int mapZ, short[] heights, List<Vec3> hull) implements CustomPacketPayload {
    public static final int UPDATE = -1, STARTED = -2, NO_ARMILLARY = -3, INVALID = -4;
    public static final Type<NavReply> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("warpdrive", "nav_reply"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NavReply> CODEC = StreamCodec.of((buf, r) -> {
        buf.writeBlockPos(r.console()); buf.writeBoolean(r.open()); buf.writeInt(r.result());
        writeVec(buf, r.center()); buf.writeFloat(r.radius()); buf.writeFloat(r.charge());
        buf.writeInt(r.mapX()); buf.writeInt(r.mapZ());
        for (short h : r.heights()) buf.writeShort(h);
        buf.writeVarInt(r.hull().size());
        for (Vec3 point : r.hull()) writeVec(buf, point);
    }, buf -> {
        BlockPos console = buf.readBlockPos(); boolean open = buf.readBoolean(); int result = buf.readInt();
        Vec3 center = readVec(buf); float radius = buf.readFloat(), charge = buf.readFloat();
        int x = buf.readInt(), z = buf.readInt();
        short[] heights = new short[TerrainGrid.SIZE * TerrainGrid.SIZE];
        for (int i = 0; i < heights.length; i++) heights[i] = buf.readShort();
        int count = buf.readVarInt();
        if (count < 0 || count > 64 || count % 8 != 0) throw new IllegalArgumentException("Invalid hull count");
        List<Vec3> hull = new ArrayList<>();
        for (int i = 0; i < count; i++) hull.add(readVec(buf));
        return new NavReply(console, open, result, center, radius, charge, x, z, heights, List.copyOf(hull));
    });
    static void writeVec(RegistryFriendlyByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x); buf.writeDouble(v.y); buf.writeDouble(v.z);
    }
    static Vec3 readVec(RegistryFriendlyByteBuf buf) { return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()); }
    @Override public Type<NavReply> type() { return TYPE; }
}
