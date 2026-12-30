package studio.proximac.warpdrive.warp;

import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** A closed set of Sable-reported connections, all in one server level. */
public record WarpGroup(List<ServerSubLevel> ships, AABB bounds) {
    public static final int MAX_SHIPS = 8;

    public static WarpGroup resolve(ServerSubLevel owner) {
        if (owner.isRemoved()) return null;
        Set<SubLevel> connected = new HashSet<>(SubLevelHelper.getConnectedChain(owner));
        if (!GroupRules.closed(owner, connected, MAX_SHIPS, SubLevelHelper::getConnectedChain,
                part -> part instanceof ServerSubLevel server ? SubLevelHelper.getLoadingDependencyChain(server) : List.of())) return null;
        List<ServerSubLevel> ships = new ArrayList<>();
        AABB bounds = null;
        for (SubLevel part : connected) {
            if (!(part instanceof ServerSubLevel ship) || ship.isRemoved() || ship.getLevel() != owner.getLevel()) return null;
            ships.add(ship);
            AABB box = ship.boundingBox().toMojang();
            bounds = bounds == null ? box : bounds.minmax(box);
        }
        // Stable ordering makes recovery and client notices predictable.
        ships.sort(Comparator.comparing(ServerSubLevel::getUniqueId));
        return bounds == null ? null : new WarpGroup(List.copyOf(ships), bounds);
    }
}
