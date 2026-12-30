package studio.proximac.warpdrive.math;

/** Identifies snapshots close enough to the departure point to rebase. */
public final class SnapshotSide {
    private SnapshotSide() {}

    public static boolean isBefore(double x, double y, double z, double fromX, double fromY, double fromZ,
                                   double dx, double dy, double dz) {
        double length = Math.hypot(Math.hypot(dx, dy), dz);
        double ox = x - fromX, oy = y - fromY, oz = z - fromZ;
        double distance = Math.hypot(Math.hypot(ox, oy), oz);
        double dot = ox * dx + oy * dy + oz * dz;
        return Double.isFinite(length) && length >= 8 && distance < Math.min(32, length * 0.4)
                && dot < length * length * 0.5;
    }
}
