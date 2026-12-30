package studio.proximac.warpdrive.math;

import java.util.List;
import static studio.proximac.warpdrive.math.FieldBounds.Point;

public final class FieldBoundsTest {
    public static void main(String[] args) {
        var bounds = FieldBounds.enclosing(List.of(new Point(100, 10, 0), new Point(110, 10, 0)), 3);
        if (!bounds.center().equals(new Point(105, 10, 0)) || Math.abs(bounds.radius() - 8) > 1e-9)
            throw new AssertionError("Off-center hull bounds");
        var connected = FieldBounds.enclosing(List.of(new Point(-3, -4, 0), new Point(3, 4, 0)), 2);
        if (Math.abs(connected.radius() - 7) > 1e-9) throw new AssertionError("Connected hull bounds");
        try {
            FieldBounds.enclosing(List.of(), 0);
            throw new AssertionError("Empty hull accepted");
        } catch (IllegalArgumentException expected) { }
    }
}
