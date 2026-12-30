package studio.proximac.warpdrive.math;

import java.util.Collection;

/** Computes a conservative sphere from hull corners in one shared coordinate space. */
public record FieldBounds(FieldBounds.Point center, double radius) {
    public record Point(double x, double y, double z) {
        public Point {
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z))
                throw new IllegalArgumentException("Coordinates must be finite");
        }
    }

    /**
     * The center is the midpoint of the union's axis-aligned bounds. The radius encloses
     * every supplied corner. Supply all eight transformed corners of each connected hull.
     */
    public static FieldBounds enclosing(Collection<Point> corners, double margin) {
        if (corners.isEmpty() || !Double.isFinite(margin) || margin < 0)
            throw new IllegalArgumentException("Corners and a finite nonnegative margin are required");
        double minX = Double.POSITIVE_INFINITY, minY = minX, minZ = minX;
        double maxX = Double.NEGATIVE_INFINITY, maxY = maxX, maxZ = maxX;
        for (Point p : corners) {
            minX = Math.min(minX, p.x); minY = Math.min(minY, p.y); minZ = Math.min(minZ, p.z);
            maxX = Math.max(maxX, p.x); maxY = Math.max(maxY, p.y); maxZ = Math.max(maxZ, p.z);
        }
        Point center = new Point(minX / 2 + maxX / 2, minY / 2 + maxY / 2, minZ / 2 + maxZ / 2);
        double radius = 0;
        for (Point p : corners) {
            radius = Math.max(radius, Math.hypot(Math.hypot(p.x - center.x, p.y - center.y), p.z - center.z));
        }
        if (!Double.isFinite(radius + margin)) throw new IllegalArgumentException("Bounds are too large");
        return new FieldBounds(center, radius + margin);
    }
}
