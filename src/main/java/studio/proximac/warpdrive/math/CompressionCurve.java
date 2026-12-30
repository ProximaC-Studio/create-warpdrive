package studio.proximac.warpdrive.math;

/** Timing and easing for a reversible departure preview, in game ticks. */
public final class CompressionCurve {
    public static final int DURATION = 90;
    private CompressionCurve() {}

    public static float radiusScale(double tick) {
        if (tick < 0 || tick >= DURATION) return 1;
        if (tick < 15) return mix(1, 1.06f, smooth(tick / 15));
        if (tick < 48) return mix(1.06f, 0.025f, smooth((tick - 15) / 33));
        if (tick < 55) return 0.025f;
        return mix(0.025f, 1, smooth((tick - 55) / 35));
    }

    public static float flash(double tick) {
        if (tick < 44 || tick > 62) return 0;
        return tick < 51 ? smooth((tick - 44) / 7) : 1 - smooth((tick - 51) / 11);
    }

    public static float lens(double tick, float charge) {
        if (tick < 0 || tick >= DURATION) return 0.18f * charge;
        float compression = smooth((tick - 10) / 32) * (1 - smooth((tick - 53) / 22));
        return Math.min(1, 0.18f * charge + 0.65f * compression + 0.17f * flash(tick));
    }

    private static float smooth(double x) {
        float t = (float)Math.max(0, Math.min(1, x));
        return t * t * (3 - 2 * t);
    }
    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
}
