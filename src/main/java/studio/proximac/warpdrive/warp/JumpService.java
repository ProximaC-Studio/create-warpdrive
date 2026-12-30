package studio.proximac.warpdrive.warp;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import studio.proximac.warpdrive.content.ArmillaryBlockEntity;
import studio.proximac.warpdrive.network.JumpNotice;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-thread only. A complete group is checked again at the crossing. */
public final class JumpService {
    public enum Result { READY, CONNECTED, TOO_LARGE, DISTANCE, BOUNDARY, UNLOADED, OBSTRUCTED, OCCUPIED, COOLDOWN, UNAVAILABLE }
    private record Request(ServerSubLevel ship, ArmillaryBlockEntity armillary, Vec3 localCenter, Vec3 destination, UUID player) {}
    private record Assessment(Result result, WarpGroup group, Vec3 delta, PassengerManifest passengers) {
        static Assessment failed(Result result) { return new Assessment(result, null, null, null); }
    }
    private static final ArrayDeque<Request> QUEUE = new ArrayDeque<>();
    private static final Map<ServerSubLevel, Long> LAST_JUMP = new WeakHashMap<>();

    private JumpService() {}

    public static Result check(ServerSubLevel ship, Vec3 localCenter, Vec3 destination, boolean crossing) {
        return assess(ship, localCenter, destination, crossing).result();
    }

    private static Assessment assess(ServerSubLevel owner, Vec3 localCenter, Vec3 destination, boolean crossing) {
        WarpGroup group = WarpGroup.resolve(owner);
        if (group == null) return Assessment.failed(Result.CONNECTED);
        ServerLevel level = owner.getLevel();
        for (ServerSubLevel ship : group.ships()) {
            Long last = LAST_JUMP.get(ship);
            if (last != null && level.getGameTime() - last < 100) return Assessment.failed(Result.COOLDOWN);
        }
        AABB bounds = group.bounds();
        if (!JumpGeometry.validVolume(bounds.getXsize(), bounds.getYsize(), bounds.getZsize()))
            return Assessment.failed(Result.TOO_LARGE);
        Vec3 delta = destination.subtract(owner.logicalPose().transformPosition(localCenter));
        if (!JumpGeometry.validDistance(delta.x, delta.y, delta.z)) return Assessment.failed(Result.DISTANCE);
        var container = SubLevelContainer.getContainer(level);
        if (container == null) return Assessment.failed(Result.UNAVAILABLE);
        for (ServerSubLevel ship : group.ships()) {
            AABB target = ship.boundingBox().toMojang().move(delta).inflate(0.25);
            if (!level.getWorldBorder().isWithinBounds(target) || target.minY < level.getMinBuildHeight()
                    || target.maxY > level.getMaxBuildHeight()) return Assessment.failed(Result.BOUNDARY);
            BlockPos min = BlockPos.containing(target.minX, target.minY, target.minZ);
            BlockPos max = BlockPos.containing(target.maxX, target.maxY, target.maxZ);
            if (container.inBounds(min) || container.inBounds(max)
                    || container.inBounds(BlockPos.containing(target.minX, target.minY, target.maxZ))
                    || container.inBounds(BlockPos.containing(target.maxX, target.minY, target.minZ)))
                return Assessment.failed(Result.BOUNDARY);
            if (!level.hasChunksAt(min, max)) return Assessment.failed(Result.UNLOADED);
            if (!level.getEntities((Entity)null, target, e -> !e.isRemoved()).isEmpty())
                return Assessment.failed(Result.OCCUPIED);
            if (!level.noCollision(null, target)) return Assessment.failed(Result.OBSTRUCTED);
            for (var other : container.getAllSubLevels()) {
                if (!group.ships().contains(other) && !other.isRemoved() && other.boundingBox().intersects(target))
                    return Assessment.failed(Result.OBSTRUCTED);
            }
        }
        PassengerManifest passengers = null;
        if (crossing) {
            passengers = PassengerManifest.capture(group);
            if (passengers == null) return Assessment.failed(Result.OCCUPIED);
            if (!passengers.landingClear(owner, delta)) return Assessment.failed(Result.OBSTRUCTED);
        }
        var system = SubLevelPhysicsSystem.get(level);
        if (system == null || system.getPipeline() == null) return Assessment.failed(Result.UNAVAILABLE);
        return new Assessment(Result.READY, group, delta, passengers);
    }

    public static void enqueue(ServerSubLevel ship, ArmillaryBlockEntity armillary, Vec3 localCenter, Vec3 destination,
                               UUID player) {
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
                    Assessment assessment = assess(ship, request.localCenter(), request.destination(), true);
                    result = assessment.result();
                    if (result == Result.READY) relocate(level, assessment);
                }
            } catch (RuntimeException error) {
                result = Result.UNAVAILABLE;
                System.getLogger("warpdrive").log(System.Logger.Level.ERROR, "Warp relocation failed; inspect ship positions", error);
            }
            if (!armillary.isRemoved()) armillary.finishJump(result == Result.READY);
            if (player != null) player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "message.warpdrive.jump_" + (result == Result.READY ? "complete" : result.name().toLowerCase(java.util.Locale.ROOT))));
        }
    }

    private static void relocate(ServerLevel level, Assessment assessment) {
        var group = assessment.group();
        Vec3 delta = assessment.delta();
        var pipeline = SubLevelPhysicsSystem.require(level).getPipeline();
        var tracking = new java.util.HashMap<ServerSubLevel, HashSet<UUID>>();
        for (var ship : group.ships()) tracking.put(ship, new HashSet<>(ship.getTrackingPlayers()));
        var bodies = GroupRelocator.move(group, pipeline, delta);
        for (var body : bodies) LAST_JUMP.put(body.ship(), level.getGameTime());
        // Send one discontinuity per body before teleporting the passengers.
        for (var body : bodies) {
            var p = body.pose().position();
            Vec3 from = new Vec3(p.x(), p.y(), p.z());
            JumpNotice notice = new JumpNotice(body.ship().getUniqueId(), from, delta);
            for (var watcher : level.players()) {
                if (tracking.get(body.ship()).contains(watcher.getUUID()) || watcher.position().distanceToSqr(from) < 65536
                        || watcher.position().distanceToSqr(from.add(delta)) < 65536) {
                    try {
                        PacketDistributor.sendToPlayer(watcher, notice);
                    } catch (RuntimeException error) {
                        System.getLogger("warpdrive").log(System.Logger.Level.WARNING, "Could not notify warp observer", error);
                    }
                }
            }
        }
        assessment.passengers().move(delta);
    }
}
