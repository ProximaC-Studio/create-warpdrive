package studio.proximac.warpdrive.warp;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/** A snapshot of world-space entities and their riding trees, taken before the hull moves. */
public final class PassengerManifest {
    public static final int MAX_ENTITIES = 64;
    private record Entry(Entity entity, Vec3 position) {}
    private final List<Entry> entries;

    private PassengerManifest(List<Entry> entries) { this.entries = List.copyOf(entries); }

    /**
     * Returns null if a nearby entity cannot be confidently assigned to this ship.
     * Plot-resident entities remain in the plot and are not moved here.
     */
    public static PassengerManifest capture(WarpGroup group) {
        Set<Entity> roots = Collections.newSetFromMap(new IdentityHashMap<>());
        var ships = Set.copyOf(group.ships());
        var level = group.ships().getFirst().getLevel();
        for (ServerSubLevel ship : group.ships()) {
            AABB source = ship.boundingBox().toMojang();
            for (Entity entity : level.getEntities((Entity)null, source.inflate(1), e -> !e.isRemoved())) {
                Entity root = entity.getRootVehicle();
                var tracking = Sable.HELPER.getTrackingOrVehicleSubLevel(root);
                if (!(tracking instanceof ServerSubLevel tracked) || !ships.contains(tracked)) return null;
                roots.add(root);
            }
        }
        List<Entry> entries = new ArrayList<>();
        Set<Entity> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Entity root : roots) {
            for (Entity entity : root.getSelfAndPassengers().toList()) {
                if (!seen.add(entity) || entity.isRemoved() || entity.level() != level
                        || !group.bounds().inflate(4).contains(entity.position())) return null;
                if (entries.size() >= MAX_ENTITIES) return null;
                entries.add(new Entry(entity, entity.position()));
            }
        }
        return new PassengerManifest(entries);
    }

    public boolean landingClear(ServerSubLevel ship, Vec3 delta) {
        var level = ship.getLevel();
        for (Entry entry : entries) {
            AABB target = entry.entity().getBoundingBox().move(delta);
            if (!level.getWorldBorder().isWithinBounds(target) || target.minY < level.getMinBuildHeight()
                    || target.maxY > level.getMaxBuildHeight()
                    || !level.hasChunksAt(net.minecraft.core.BlockPos.containing(target.minX, target.minY, target.minZ),
                    net.minecraft.core.BlockPos.containing(target.maxX, target.maxY, target.maxZ))
                    || !level.noCollision(null, target)
                    || !level.getEntities((Entity)null, target, e -> !e.isRemoved()).isEmpty()) return false;
        }
        return true;
    }

    public void move(Vec3 delta) {
        // Parents precede children in each riding tree. Preserve the existing riding links.
        for (Entry entry : entries) {
            Entity entity = entry.entity();
            if (entity.isRemoved()) continue;
            Vec3 to = entry.position().add(delta);
            try {
                if (entity instanceof ServerPlayer player) {
                    player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
                } else {
                    entity.setPos(to);
                    entity.setDeltaMovement(Vec3.ZERO);
                }
                EntitySubLevelUtil.setOldPosNoMovement(entity);
            } catch (RuntimeException error) {
                System.getLogger("warpdrive").log(System.Logger.Level.ERROR,
                        "Could not move warp passenger " + entity.getUUID(), error);
            }
        }
    }
}
