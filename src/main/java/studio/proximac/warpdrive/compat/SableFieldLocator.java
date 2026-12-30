package studio.proximac.warpdrive.compat;

import dev.ryanhcode.sable.api.SubLevelHelper;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import org.joml.Vector3d;
import studio.proximac.warpdrive.math.FieldBounds;

import java.util.ArrayList;

/** Measures connected Sable hulls in the owning hull's plot coordinates. */
public final class SableFieldLocator {
    private SableFieldLocator() {}

    public static FieldBounds measure(ServerSubLevel owner, double margin) {
        var corners = new ArrayList<FieldBounds.Point>();
        for (SubLevel part : SubLevelHelper.getConnectedChain(owner)) {
            if (part.isRemoved() || part.getPlot() == null) continue;
            BoundingBox3ic b = part.getPlot().getBoundingBox();
            if (b == null || b.minX() > b.maxX() || b.minY() > b.maxY() || b.minZ() > b.maxZ()) continue;
            for (int x = 0; x < 2; x++) {
                for (int y = 0; y < 2; y++) {
                    for (int z = 0; z < 2; z++) {
                        var point = new Vector3d(x == 0 ? b.minX() : b.maxX() + 1.0,
                                y == 0 ? b.minY() : b.maxY() + 1.0,
                                z == 0 ? b.minZ() : b.maxZ() + 1.0);
                        if (part != owner) {
                            part.logicalPose().transformPosition(point);
                            owner.logicalPose().transformPositionInverse(point);
                        }
                        corners.add(new FieldBounds.Point(point.x, point.y, point.z));
                    }
                }
            }
        }
        return corners.isEmpty() ? null : FieldBounds.enclosing(corners, margin);
    }
}
