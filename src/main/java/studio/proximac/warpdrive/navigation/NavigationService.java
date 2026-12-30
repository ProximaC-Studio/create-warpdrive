package studio.proximac.warpdrive.navigation;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import studio.proximac.warpdrive.Warpdrive;
import studio.proximac.warpdrive.content.ArmillaryBlockEntity;
import studio.proximac.warpdrive.warp.JumpService;
import studio.proximac.warpdrive.warp.WarpGroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** All map data and jump decisions are produced on the server. */
@EventBusSubscriber(modid = Warpdrive.ID)
public final class NavigationService {
    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();
    private record Session(BlockPos console, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, long expires) {}
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private record Console(ServerSubLevel owner, WarpGroup group, ArmillaryBlockEntity armillary, Vec3 center, float radius) {}
    private NavigationService() {}

    private static Console resolve(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        var containing = Sable.HELPER.getContaining(level, pos);
        if (!(containing instanceof ServerSubLevel ship) || ship.isRemoved()) return null;
        Vec3 world = ship.logicalPose().transformPosition(Vec3.atCenterOf(pos));
        if (player.distanceToSqr(world) > 64 || !level.mayInteract(player, BlockPos.containing(world))
                || !level.getBlockState(pos).is(Warpdrive.NAVIGATION_CONSOLE.get())) return null;
        WarpGroup group = WarpGroup.resolve(ship);
        if (group == null) return null;
        ArmillaryBlockEntity nearest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (ServerSubLevel part : group.ships()) {
            for (var actor : part.getPlot().getBlockEntityActors()) {
                if (actor instanceof ArmillaryBlockEntity a && !a.isRemoved() && a.owningShip() == part) {
                    double d = part.logicalPose().transformPosition(Vec3.atCenterOf(a.getBlockPos())).distanceToSqr(world);
                    if (d < distance) { nearest = a; distance = d; }
                }
            }
        }
        Vec3 center = nearest != null ? nearest.worldFieldCenter() : group.bounds().getCenter();
        float radius = nearest != null && nearest.fieldRadius() > 0 ? (float)nearest.fieldRadius()
                : (float)(Math.sqrt(Math.pow(group.bounds().getXsize(), 2) + Math.pow(group.bounds().getYsize(), 2)
                + Math.pow(group.bounds().getZsize(), 2)) / 2 + 3);
        return new Console(ship, group, nearest, center, radius);
    }

    private static boolean allowed(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        Long last = LAST_REQUEST.get(player.getUUID());
        if (last != null && now >= last && now - last < 10) return false;
        LAST_REQUEST.put(player.getUUID(), now);
        return true;
    }

    public static void open(ServerPlayer player, BlockPos pos) {
        if (!allowed(player)) return;
        Console console = resolve(player, pos);
        if (console == null) {
            player.displayClientMessage(Component.translatable("message.warpdrive.nav_unavailable"), true);
            return;
        }
        SESSIONS.put(player.getUUID(), new Session(pos.immutable(), player.level().dimension(), player.level().getGameTime() + 6000));
        send(player, pos, console, true, NavReply.UPDATE, (int)Math.floor(console.center().x), (int)Math.floor(console.center().z));
    }

    public static void handle(ServerPlayer player, NavRequest request) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !session.console().equals(request.console()) || !session.dimension().equals(player.level().dimension())
                || player.level().getGameTime() > session.expires() || !allowed(player)) return;
        Console console = resolve(player, request.console());
        if (console == null) return;
        if (!TerrainGrid.validCenter(request.mapX(), request.mapZ(), console.center().x, console.center().z)) return;
        int result = NavReply.UPDATE;
        if (request.engage()) {
            Vec3 target = request.target();
            if (console.armillary() == null) result = NavReply.NO_ARMILLARY;
            else if (!Double.isFinite(target.x) || !Double.isFinite(target.y) || !Double.isFinite(target.z)
                    || Math.abs(target.x) > 29999984 || Math.abs(target.z) > 29999984
                    || target.y < player.serverLevel().getMinBuildHeight() || target.y > player.serverLevel().getMaxBuildHeight())
                result = NavReply.INVALID;
            else {
                JumpService.Result jump = console.armillary().beginJump(console.armillary().owningShip(), target, player.getUUID());
                result = jump == JumpService.Result.READY ? NavReply.STARTED : jump.ordinal();
                if (result == NavReply.STARTED) {
                    SESSIONS.remove(player.getUUID());
                    player.displayClientMessage(Component.translatable("message.warpdrive.jump_started"), true);
                }
            }
        }
        send(player, request.console(), console, false, result, request.mapX(), request.mapZ());
    }

    private static void send(ServerPlayer player, BlockPos pos, Console console, boolean open, int result, int x, int z) {
        ServerLevel level = player.serverLevel();
        short[] heights = new short[TerrainGrid.SIZE * TerrainGrid.SIZE];
        Arrays.fill(heights, TerrainGrid.UNKNOWN);
        var container = dev.ryanhcode.sable.api.sublevel.SubLevelContainer.getContainer(level);
        for (int row = 0; row < TerrainGrid.SIZE; row++) {
            for (int col = 0; col < TerrainGrid.SIZE; col++) {
                int bx = TerrainGrid.coordinate(x, col), bz = TerrainGrid.coordinate(z, row);
                if (Math.abs(bx) >= 29999984 || Math.abs(bz) >= 29999984 || !level.hasChunk(bx >> 4, bz >> 4)
                        || container.inBounds(bx >> 4, bz >> 4)) continue;
                int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
                heights[row * TerrainGrid.SIZE + col] = (short)Math.max(Short.MIN_VALUE + 1, Math.min(Short.MAX_VALUE, height));
            }
        }
        var hull = new ArrayList<Vec3>();
        for (ServerSubLevel part : console.group().ships()) {
            var b = part.getPlot().getBoundingBox();
            if (b == null) continue;
            for (int i = 0; i < 8; i++) {
                Vec3 local = new Vec3((i & 1) == 0 ? b.minX() : b.maxX() + 1.0,
                        (i & 2) == 0 ? b.minY() : b.maxY() + 1.0,
                        (i & 4) == 0 ? b.minZ() : b.maxZ() + 1.0);
                hull.add(part.logicalPose().transformPosition(local).subtract(console.center()));
            }
        }
        PacketDistributor.sendToPlayer(player, new NavReply(pos.immutable(), open, result, console.center(), console.radius(),
                console.armillary() == null ? 0 : console.armillary().charge(), x, z, heights, hull));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_REQUEST.remove(event.getEntity().getUUID());
        SESSIONS.remove(event.getEntity().getUUID());
    }
}
