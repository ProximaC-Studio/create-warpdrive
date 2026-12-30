package studio.proximac.warpdrive.warp;

/** Pure calculations shared by jump validation and the physics adapter. */
public final class JumpGeometry {
    public static final double MAX_DISTANCE = 256;
    public static final double MAX_BOX_VOLUME = 32768;

    private JumpGeometry() {}

    public static boolean validDistance(double dx, double dy, double dz) {
        double distance = Math.hypot(Math.hypot(dx, dy), dz);
        return Double.isFinite(distance) && distance >= 8 && distance <= MAX_DISTANCE;
    }

    public static boolean validVolume(double x, double y, double z) {
        double volume = x * y * z;
        return x > 0 && y > 0 && z > 0 && x <= 64 && y <= 64 && z <= 64
                && Double.isFinite(volume) && volume <= MAX_BOX_VOLUME;
    }
}
