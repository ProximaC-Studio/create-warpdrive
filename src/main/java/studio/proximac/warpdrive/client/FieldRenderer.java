package studio.proximac.warpdrive.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import studio.proximac.warpdrive.content.ArmillaryBlockEntity;
import studio.proximac.warpdrive.math.CompressionCurve;
import studio.proximac.warpdrive.math.ArrivalCurve;

/** A translucent, world-space preview surface with latitude and longitude bands. */
public final class FieldRenderer {
    private static final RenderType SURFACE = RenderType.entityTranslucent(
            ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png"));
    private static final double TAU = Math.PI * 2;

    private FieldRenderer() {}

    public static void render(ArmillaryBlockEntity entity, float partialTick, PoseStack poses,
                              MultiBufferSource buffers) {
        float progress = entity.visualProgress(partialTick);
        double time = entity.sequenceTime(partialTick);
        float flash = CompressionCurve.flash(time);
        double radius = entity.fieldRadius() * progress * progress * (3 - 2 * progress)
                * CompressionCurve.radiusScale(time);
        if (radius < 0.001) return;
        Vec3 offset = entity.fieldOffset();
        float arrival = ArrivalCurve.phase(time, entity.jumpArrived());
        if (arrival >= 0) {
            LensPass.submit(poses.last(), offset, (float)(entity.fieldRadius() * ArrivalCurve.radius(arrival)),
                    0.8f * ArrivalCurve.intensity(arrival));
        } else {
            LensPass.submit(poses.last(), offset, (float)radius, CompressionCurve.lens(time, progress));
        }
        poses.pushPose();
        poses.translate(offset.x, offset.y, offset.z);
        VertexConsumer out = buffers.getBuffer(SURFACE);
        int alpha = Math.min(225, (int)(progress * (24 + 190 * flash)));
        for (int lat = 0; lat < 12; lat++) {
            double a = Math.PI * lat / 12;
            double b = Math.PI * (lat + 1) / 12;
            for (int lon = 0; lon < 32; lon++) {
                double c = TAU * lon / 32, d = TAU * (lon + 1) / 32;
                point(poses.last(), out, radius, a, c, alpha);
                point(poses.last(), out, radius, a, d, alpha);
                point(poses.last(), out, radius, b, d, alpha);
                point(poses.last(), out, radius, b, c, alpha);
            }
        }
        // Thin bands are geometry, so they remain visible from any viewing angle.
        int bandAlpha = (int)(95 * progress);
        for (int lat = 1; lat < 8; lat++) {
            double angle = Math.PI * lat / 8;
            for (int lon = 0; lon < 48; lon++) {
                double a = TAU * lon / 48, b = TAU * (lon + 1) / 48;
                point(poses.last(), out, radius * 1.001, angle, a, bandAlpha);
                point(poses.last(), out, radius * 1.001, angle, b, bandAlpha);
                point(poses.last(), out, radius * 1.001, angle + 0.006, b, bandAlpha);
                point(poses.last(), out, radius * 1.001, angle + 0.006, a, bandAlpha);
            }
        }
        double rotation = entity.spin(partialTick) * 0.15;
        for (int lon = 0; lon < 8; lon++) {
            double angle = TAU * lon / 8 + rotation;
            for (int lat = 1; lat < 23; lat++) {
                double a = Math.PI * lat / 24, b = Math.PI * (lat + 1) / 24;
                point(poses.last(), out, radius * 1.002, a, angle, bandAlpha / 2);
                point(poses.last(), out, radius * 1.002, a, angle + 0.006, bandAlpha / 2);
                point(poses.last(), out, radius * 1.002, b, angle + 0.006, bandAlpha / 2);
                point(poses.last(), out, radius * 1.002, b, angle, bandAlpha / 2);
            }
        }
        if (arrival >= 0) ArrivalRenderer.render(poses.last(), out, entity.fieldRadius(), arrival);
        if (flash > 0.01f) {
            double flashRadius = entity.fieldRadius() * (0.025 + 0.10 * flash);
            for (int lat = 0; lat < 8; lat++) {
                for (int lon = 0; lon < 24; lon++) {
                    double a = Math.PI * lat / 8, b = Math.PI * (lat + 1) / 8;
                    double c = TAU * lon / 24, d = TAU * (lon + 1) / 24;
                    int brightness = (int)(220 * flash);
                    point(poses.last(), out, flashRadius, a, c, brightness, true);
                    point(poses.last(), out, flashRadius, a, d, brightness, true);
                    point(poses.last(), out, flashRadius, b, d, brightness, true);
                    point(poses.last(), out, flashRadius, b, c, brightness, true);
                }
            }
        }
        poses.popPose();
    }

    private static void point(PoseStack.Pose pose, VertexConsumer out, double r,
                              double latitude, double longitude, int alpha) {
        point(pose, out, r, latitude, longitude, alpha, false);
    }

    private static void point(PoseStack.Pose pose, VertexConsumer out, double r,
                              double latitude, double longitude, int alpha, boolean white) {
        float x = (float)(Math.sin(latitude) * Math.cos(longitude));
        float y = (float)Math.cos(latitude);
        float z = (float)(Math.sin(latitude) * Math.sin(longitude));
        out.addVertex(pose, x * (float)r, y * (float)r, z * (float)r)
                .setColor(white ? 235 : 95, white ? 248 : 190, 255, alpha).setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, x, y, z);
    }
}
