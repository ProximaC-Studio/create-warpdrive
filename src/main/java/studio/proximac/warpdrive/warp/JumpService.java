package studio.proximac.warpdrive.warp;

import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.BlockPos;
import studio.proximac.warpdrive.content.ArmillaryBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/** Server-thread only. A jump is checked again at the moment of relocation. */
public final class JumpService {
    public enum Result { READY, CONNECTED, TOO_LARGE, DISTANCE, BOUNDARY, UNLOADED, OBSTRUCTED, OCCUPIED, COOLDOWN, UNAVAILABLE }
    private record Request(ServerSubLevel ship, ArmillaryBlockEntity armillary, Vec3 localCenter, Vec3 destination,
                           java.util.UUID player) {}
    private static final ArrayDeque<Request> QUEUE = new ArrayDeque<>();
    private static final java.util.Map<ServerSubLevel, Long> LAST_JUMP = new java.util.WeakHashMap<>();

    private JumpService() {}

    public static Result check(ServerSubLevel ship, Vec3 localCenter, Vec3 destination) {
        return check(ship, localCenter, destination, true);
    }

    public static Result check(ServerSubLevel ship, Vec3 localCenter, Vec3 destination, boolean crossing) {
        if (ship.isRemoved()) return Result.UNAVAILABLE;
        ServerLevel level = ship.getLevel();
        Long last = LAST_JUMP.get(ship);
        if (last != null && level.getGameTime() - last < 100) return Result.COOLDOWN;
        var chain = SubLevelHelper.getConnectedChain(ship);
        if (chain.size() != 1 || !chain.contains(ship)) return Result.CONNECTED;
        AABB source = ship.boundingBox().toMojang();
        if (!JumpGeometry.validVolume(source.getXsize(), source.getYsize(), source.getZsize())) return Result.TOO_LARGE;
        Vec3 center = ship.logicalPose().transformPosition(localCenter);
        Vec3 delta = destination.subtract(center);
        if (!JumpGeometry.validDistance(delta.x, delta.y, delta.z)) return Result.DISTANCE;
        AABB target = source.move(delta).inflate(0.25);
        if (!level.getWorldBorder().isWithinBounds(target) || target.minY < level.getMinBuildHeight()
                || target.maxY > level.getMaxBuildHeight()) return Result.BOUNDARY;
        BlockPos min = BlockPos.containing(target.minX, target.minY, target.minZ);
        BlockPos max = BlockPos.containing(target.maxX, target.maxY, target.maxZ);
        var container = SubLevelContainer.getContainer(level);
        if (container == null || container.inBounds(min) || container.inBounds(max)
                || container.inBounds(BlockPos.containing(target.minX, target.minY, target.maxZ))
                || container.inBounds(BlockPos.containing(target.maxX, target.minY, target.minZ))) return Result.BOUNDARY;
        if (!level.hasChunksAt(min, max)) return Result.UNLOADED;
        // Conservative boxes also reject nearby bystanders and entities in empty parts of a hull.
        if ((crossing && !level.getEntities((net.minecraft.world.entity.Entity) null, source.inflate(1), e -> !e.isRemoved()).isEmpty())
                || !level.getEntities((net.minecraft.world.entity.Entity) null, target, e -> !e.isRemoved()).isEmpty())
            return Result.OCCUPIED;
        if (!level.noCollision(null, target)) return Result.OBSTRUCTED;
        for (var other : container.getAllSubLevels()) {
            if (other != ship && !other.isRemoved() && other.boundingBox().intersects(target)) return Result.OBSTRUCTED;
        }
        var system = SubLevelPhysicsSystem.get(level);
        return system == null || system.getPipeline() == null ? Result.UNAVAILABLE : Result.READY;
    }

    public static void enqueue(ServerSubLevel ship, ArmillaryBlockEntity armillary, Vec3 localCenter, Vec3 destination,
                               java.util.UUID player) {
        QUEUE.add(new Request(ship, armillary, localCenter, destination, player));
    }

    public static void flush() {
        Request request;
        while ((request = QUEUE.poll()) != null) {
            ServerSubLevel ship = request.ship();
            ServerLevel level = ship.getLevel();
            var player = level.getServer().getPlayerList().getPlayer(request.player());
            ArmillaryBlockEntity armillary = request.armillary();
            Result result = Result.UNAVAILABLE;
            try {
                if (!ship.isRemoved() && armillary.canCross(ship, request.destination())) {
                    result = check(ship, request.localCenter(), request.destination());
                    if (result == Result.READY) {
                        var pipeline = SubLevelPhysicsSystem.require(level).getPipeline();
                        Vec3 center = ship.logicalPose().transformPosition(request.localCenter());
                        Vec3 delta = request.destination().subtract(center);
                        var position = new org.joml.Vector3d(ship.logicalPose().position()).add(delta.x, delta.y, delta.z);
                        var orientation = new org.joml.Quaterniond(ship.logicalPose().orientation());
                        pipeline.resetVelocity(ship);
                        pipeline.teleport(ship, position, orientation);
                        LAST_JUMP.put(ship, level.getGameTime());
                        ship.updateLastPose();
                        ship.updateBoundingBox();
                        ship.forceUpdateGlobalBounds();
                        pipeline.wakeUp(ship);
                    }
                }
            } catch (RuntimeException error) {
                result = Result.UNAVAILABLE;
                System.getLogger("warpdrive").log(System.Logger.Level.ERROR, "Warp relocation failed; inspect ship position", error);
            }
            if (!armillary.isRemoved()) armillary.finishJump(result == Result.READY);
            if (player != null) player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "message.warpdrive.jump_" + (result == Result.READY ? "complete" : result.name().toLowerCase(java.util.Locale.ROOT))));
        }
    }
}
