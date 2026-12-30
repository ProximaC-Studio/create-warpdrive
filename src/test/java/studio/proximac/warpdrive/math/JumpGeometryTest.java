package studio.proximac.warpdrive.math;

import studio.proximac.warpdrive.warp.JumpGeometry;

public final class JumpGeometryTest {
    public static void main(String[] args) {
        require(JumpGeometry.validDistance(8, 0, 0));
        require(JumpGeometry.validDistance(0, 0, 256));
        require(JumpGeometry.validDistance(100, 100, 100));
        require(!JumpGeometry.validDistance(7.99, 0, 0));
        require(!JumpGeometry.validDistance(256, 1, 0));
        require(!JumpGeometry.validDistance(Double.NaN, 0, 0));
        require(!JumpGeometry.validDistance(Double.POSITIVE_INFINITY, 0, 0));
        require(JumpGeometry.validVolume(32, 32, 32));
        require(!JumpGeometry.validVolume(33, 32, 32));
        require(!JumpGeometry.validVolume(65, 1, 1));
        require(!JumpGeometry.validVolume(0, 1, 1));
        require(!JumpGeometry.validVolume(1, Double.NaN, 1));
    }

    private static void require(boolean value) {
        if (!value) throw new AssertionError("Unexpected jump geometry");
    }
}
