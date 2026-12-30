package studio.proximac.warpdrive.math;

public final class CompressionCurveTest {
    public static void main(String[] args) {
        if (CompressionCurve.radiusScale(0) != 1 || CompressionCurve.radiusScale(90) != 1)
            throw new AssertionError("Sequence endpoints");
        if (Math.abs(CompressionCurve.radiusScale(48) - 0.025f) > 0.0001f)
            throw new AssertionError("Compression minimum");
        if (CompressionCurve.flash(51) != 1 || CompressionCurve.flash(0) != 0)
            throw new AssertionError("Flash timing");
        for (int i = 0; i <= 90; i++) {
            float s = CompressionCurve.radiusScale(i);
            float l = CompressionCurve.lens(i, 1);
            if (s <= 0 || s > 1.061f || l < 0 || l > 1) throw new AssertionError("Curve bounds");
        }
    }
}
