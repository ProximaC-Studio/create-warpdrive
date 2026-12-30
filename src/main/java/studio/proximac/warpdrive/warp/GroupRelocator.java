package studio.proximac.warpdrive.warp;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/** Moves all bodies in one server tick, before the next physics step. */
public final class GroupRelocator {
    public record Body(ServerSubLevel ship, Pose3d pose, Vector3d linear, Vector3d angular) {}
    private GroupRelocator() {}

    public static List<Body> move(WarpGroup group, PhysicsPipeline pipeline, Vec3 delta) {
        List<Body> bodies = new ArrayList<>();
        for (ServerSubLevel ship : group.ships()) {
            Vector3d linear = new Vector3d(), angular = new Vector3d();
            pipeline.getLinearVelocity(ship, linear);
            pipeline.getAngularVelocity(ship, angular);
            bodies.add(new Body(ship, new Pose3d(ship.logicalPose()), linear, angular));
        }
        int touched = 0;
        try {
            for (Body body : bodies) {
                touched++;
                var ship = body.ship();
                pipeline.resetVelocity(ship);
                pipeline.teleport(ship, new Vector3d(body.pose().position()).add(delta.x, delta.y, delta.z),
                        new Quaterniond(body.pose().orientation()));
                refresh(ship, pipeline);
            }
        } catch (RuntimeException failure) {
            // Best effort recovery if a physics backend rejects a body midway through the group.
            for (int i = touched - 1; i >= 0; i--) {
                Body body = bodies.get(i);
                try {
                    pipeline.resetVelocity(body.ship());
                    pipeline.teleport(body.ship(), body.pose().position(), body.pose().orientation());
                    pipeline.addLinearAndAngularVelocity(body.ship(), body.linear(), body.angular());
                    refresh(body.ship(), pipeline);
                } catch (RuntimeException recovery) {
                    failure.addSuppressed(recovery);
                }
            }
            throw failure;
        }
        return bodies;
    }

    private static void refresh(ServerSubLevel ship, PhysicsPipeline pipeline) {
        ship.updateLastPose();
        ship.updateBoundingBox();
        ship.forceUpdateGlobalBounds();
        pipeline.wakeUp(ship);
    }
}
