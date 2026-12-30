package studio.proximac.warpdrive.math;

/** Expansion of the exit wave after the server crosses at tick 50. */
public final class ArrivalCurve {
    private ArrivalCurve() {}

    public static float phase(double sequenceTick, boolean arrived) {
        if (!arrived || !Double.isFinite(sequenceTick) || sequenceTick < 50 || sequenceTick >= 90) return -1;
        return (float)((sequenceTick - 50) / 40);
    }

    public static float radius(float phase) {
        float t = Math.max(0, Math.min(1, phase));
        return 0.06f + 1.34f * t * t * (3 - 2 * t);
    }

    public static float intensity(float phase) {
        if (phase < 0 || phase >= 1) return 0;
        return (float)Math.pow(1 - phase, 1.5);
    }
}
