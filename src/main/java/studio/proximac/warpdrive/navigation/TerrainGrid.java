package studio.proximac.warpdrive.navigation;

/** Fixed-size terrain samples in world coordinates. */
public final class TerrainGrid {
    public static final int SIZE = 25, STEP = 8, HALF = (SIZE / 2) * STEP;
    public static final short UNKNOWN = Short.MIN_VALUE;
    private TerrainGrid() {}

    public static int coordinate(int center, int index) { return center + (index - SIZE / 2) * STEP; }
    public static boolean validCenter(double x, double z, double shipX, double shipZ) {
        return Double.isFinite(x) && Double.isFinite(z) && Math.abs(x) < 29999000 && Math.abs(z) < 29999000
                && Math.hypot(x - shipX, z - shipZ) <= 256;
    }
}
