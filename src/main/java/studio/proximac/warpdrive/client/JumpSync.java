package studio.proximac.warpdrive.client;

import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.network.client.SubLevelSnapshotInterpolator.Snapshot;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import studio.proximac.warpdrive.Warpdrive;
import studio.proximac.warpdrive.network.JumpNotice;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Rebase old Sable snapshots across a jump, including late-arriving pre-jump snapshots. */
@EventBusSubscriber(modid = Warpdrive.ID, value = Dist.CLIENT)
public final class JumpSync {
    private record Pending(JumpNotice notice, int ticks, Level level) {}
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private JumpSync() {}

    public static void accept(JumpNotice notice) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !Double.isFinite(notice.delta().lengthSqr())) return;
        PENDING.put(notice.ship(), new Pending(notice, 40, level));
        rebase(notice);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre event) {
        Level level = Minecraft.getInstance().level;
        var iterator = PENDING.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Pending pending = entry.getValue();
            if (pending.level() != level || pending.ticks() <= 0) {
                iterator.remove();
                continue;
            }
            rebase(pending.notice());
            entry.setValue(new Pending(pending.notice(), pending.ticks() - 1, level));
        }
    }

    private static boolean before(Pose3d pose, JumpNotice notice) {
        Vec3 from = notice.from(), delta = notice.delta();
        return studio.proximac.warpdrive.math.SnapshotSide.isBefore(pose.position().x, pose.position().y,
                pose.position().z, from.x, from.y, from.z, delta.x, delta.y, delta.z);
    }

    private static void rebase(JumpNotice notice) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return;
        var container = SubLevelContainer.getContainer(level);
        if (container == null || !(container.getSubLevel(notice.ship()) instanceof ClientSubLevel ship)) return;
        var buffer = ship.getInterpolator().buffer;
        synchronized (buffer) {
            for (int i = 0; i < buffer.size(); i++) {
                Snapshot snapshot = buffer.get(i);
                Pose3d pose = new Pose3d(snapshot.pose());
                if (before(pose, notice)) {
                    pose.position().add(notice.delta().x, notice.delta().y, notice.delta().z);
                    buffer.set(i, new Snapshot(snapshot.gameTick(), pose));
                }
            }
        }
        Pose3d pose = ship.logicalPose();
        if (before(pose, notice)) {
            pose.position().add(notice.delta().x, notice.delta().y, notice.delta().z);
            ship.updateLastPose();
            ship.forceUpdateBounds();
        }
    }
}
