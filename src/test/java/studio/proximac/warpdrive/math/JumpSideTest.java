package studio.proximac.warpdrive.math;

public final class JumpSideTest {
    public static void main(String[] args) {
        require(SnapshotSide.isBefore(10, 20, 30, 10, 20, 30, 100, 0, 0));
        require(SnapshotSide.isBefore(12, 21, 29, 10, 20, 30, 100, 0, 0));
        require(!SnapshotSide.isBefore(110, 20, 30, 10, 20, 30, 100, 0, 0));
        require(!SnapshotSide.isBefore(60, 20, 30, 10, 20, 30, 100, 0, 0));
        require(!SnapshotSide.isBefore(-100, 20, 30, 10, 20, 30, 100, 0, 0));
        require(SnapshotSide.isBefore(110, 20, 30, 110, 20, 30, -100, 0, 0));
        require(!SnapshotSide.isBefore(10, 20, 30, 110, 20, 30, -100, 0, 0));
        require(!SnapshotSide.isBefore(10, 20, 30, 10, 20, 30, 0, 0, 0));
    }
    private static void require(boolean value) {
        if (!value) throw new AssertionError("Unexpected snapshot side");
    }
}
