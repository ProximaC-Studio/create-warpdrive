package studio.proximac.warpdrive.math;

import studio.proximac.warpdrive.navigation.TerrainGrid;

public final class TerrainGridTest {
    public static void main(String[] args) {
        require(TerrainGrid.coordinate(100, 0) == 4);
        require(TerrainGrid.coordinate(100, 12) == 100);
        require(TerrainGrid.coordinate(100, 24) == 196);
        require(TerrainGrid.validCenter(256, 0, 0, 0));
        require(!TerrainGrid.validCenter(256, 1, 0, 0));
        require(!TerrainGrid.validCenter(Double.NaN, 0, 0, 0));
        require(!TerrainGrid.validCenter(30_000_000, 0, 30_000_000, 0));
    }
    private static void require(boolean value) {
        if (!value) throw new AssertionError("Unexpected terrain grid");
    }
}
