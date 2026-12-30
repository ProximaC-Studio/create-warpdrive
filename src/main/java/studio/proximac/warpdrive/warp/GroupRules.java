package studio.proximac.warpdrive.warp;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

/** Requires every member to report the same connected set and no outside dependencies. */
public final class GroupRules {
    private GroupRules() {}

    public static <T> boolean closed(T owner, Set<T> members, int limit,
                                     Function<T, ? extends Collection<? extends T>> connections,
                                     Function<T, ? extends Collection<? extends T>> dependencies) {
        if (owner == null || members.isEmpty() || members.size() > limit || !members.contains(owner)) return false;
        for (T member : members) {
            if (member == null || !members.equals(new HashSet<>(connections.apply(member)))
                    || !members.containsAll(dependencies.apply(member))) return false;
        }
        return true;
    }
}
