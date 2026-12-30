package studio.proximac.warpdrive.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import studio.proximac.warpdrive.math.ArrivalCurve;

/** World-space exit wave, radial streaks and short electric arcs. */
public final class ArrivalRenderer {
    private static final double TAU = Math.PI * 2;
    private ArrivalRenderer() {}

    public static void render(PoseStack.Pose pose, VertexConsumer out, double fieldRadius, float phase) {
        float intensity = ArrivalCurve.intensity(phase);
        if (intensity <= 0.01f) return;
        double radius = fieldRadius * ArrivalCurve.radius(phase);
        int alpha = (int)(210 * intensity);
        int frame = (int)(phase * 14);
        // Fibonacci directions distribute streaks over the whole sphere.
        for (int i = 0; i < 80; i++) {
            double y = 1 - 2 * (i + 0.5) / 80;
            double ring = Math.sqrt(1 - y * y), angle = i * 2.3999632297;
            Vec3 dir = new Vec3(ring * Math.cos(angle), y, ring * Math.sin(angle));
            double length = radius * (0.05 + 0.18 * noise(i, 2));
            Vec3 end = dir.scale(radius * (0.91 + 0.12 * noise(i, 5)));
            ribbon(pose, out, end.subtract(dir.scale(length)), end, Math.max(0.002, radius * 0.0015), alpha);
        }
        // Curved arcs on different planes remain visible from above and below.
        for (int arc = 0; arc < 12; arc++) {
            double yaw = arc * 2.3999632297, tilt = Math.PI * noise(arc, 8);
            double start = TAU * noise(arc, 10);
            Vec3 last = null;
            for (int step = 0; step <= 9; step++) {
                double a = start + step * 0.045;
                double r = radius * (1 + 0.035 * (noise(arc * 13 + step, frame + 20) * 2 - 1));
                Vec3 p = new Vec3(Math.cos(a) * r, Math.sin(a) * r * Math.cos(tilt),
                        Math.sin(a) * r * Math.sin(tilt)).yRot((float)yaw);
                if (last != null) ribbon(pose, out, last, p, Math.max(0.003, radius * 0.002), alpha);
                last = p;
            }
        }
        // A thin expanding wavefront, with three intersecting great circles.
        for (int plane = 0; plane < 3; plane++) {
            for (int i = 0; i < 64; i++) {
                Vec3 a = circle(plane, TAU * i / 64, radius);
                Vec3 b = circle(plane, TAU * (i + 1) / 64, radius);
                ribbon(pose, out, a, b, Math.max(0.002, radius * 0.001), alpha / 2);
            }
        }
    }

    private static Vec3 circle(int plane, double angle, double radius) {
        double a = Math.cos(angle) * radius, b = Math.sin(angle) * radius;
        return switch (plane) {
            case 0 -> new Vec3(a, b, 0);
            case 1 -> new Vec3(a, 0, b);
            default -> new Vec3(0, a, b);
        };
    }

    private static double noise(int a, int b) {
        double n = Math.sin(a * 12.9898 + b * 78.233) * 43758.5453;
        return n - Math.floor(n);
    }

    private static void ribbon(PoseStack.Pose pose, VertexConsumer out, Vec3 a, Vec3 b, double width, int alpha) {
        Vec3 direction = b.subtract(a);
        Vec3 side = direction.cross(a).normalize().scale(width);
        if (side.lengthSqr() < 1e-12) side = direction.cross(new Vec3(0, 1, 0)).normalize().scale(width);
        vertex(pose, out, a.subtract(side), alpha);
        vertex(pose, out, a.add(side), alpha);
        vertex(pose, out, b.add(side), alpha);
        vertex(pose, out, b.subtract(side), alpha);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Vec3 p, int alpha) {
        Vec3 n = p.normalize();
        out.addVertex(pose, (float)p.x, (float)p.y, (float)p.z).setColor(180, 230, 255, alpha)
                .setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, (float)n.x, (float)n.y, (float)n.z);
    }
}
