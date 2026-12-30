package studio.proximac.warpdrive.math;

import studio.proximac.warpdrive.warp.GroupRules;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ConnectedArrivalTest {
    public static void main(String[] args) {
        Set<Integer> group = Set.of(1, 2);
        Map<Integer, List<Integer>> connected = Map.of(1, List.of(1, 2), 2, List.of(2, 1));
        require(GroupRules.closed(1, group, 8, connected::get, i -> List.of(i)));
        require(!GroupRules.closed(1, group, 1, connected::get, i -> List.of(i)));
        require(!GroupRules.closed(1, group, 8, i -> i == 1 ? group : Set.of(2), i -> List.of(i)));
        require(!GroupRules.closed(1, group, 8, connected::get, i -> List.of(i, 3)));
        require(!GroupRules.closed(3, group, 8, connected::get, i -> List.of(i)));
        require(ArrivalCurve.phase(49, true) < 0);
        require(ArrivalCurve.phase(50, false) < 0);
        require(ArrivalCurve.phase(90, true) < 0);
        require(ArrivalCurve.phase(Double.NaN, true) < 0);
        require(ArrivalCurve.phase(70, true) == 0.5f);
        require(ArrivalCurve.radius(0) < ArrivalCurve.radius(0.5f));
        require(ArrivalCurve.radius(0.5f) < ArrivalCurve.radius(1));
        require(ArrivalCurve.intensity(0) == 1 && ArrivalCurve.intensity(1) == 0);
    }
    private static void require(boolean value) {
        if (!value) throw new AssertionError("Unexpected group or arrival behavior");
    }
}
