package studio.proximac.warpdrive.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import studio.proximac.warpdrive.content.ArmillaryBlockEntity;

/** A translucent, world-space preview surface with latitude and longitude bands. */
public final class FieldRenderer {
    private static final RenderType SURFACE = RenderType.entityTranslucent(
            ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png"));
    private static final double TAU = Math.PI * 2;

    private FieldRenderer() {}

    public static void render(ArmillaryBlockEntity entity, float partialTick, PoseStack poses,
                              MultiBufferSource buffers) {
        float progress = entity.visualProgress(partialTick);
        double radius = entity.fieldRadius() * progress * progress * (3 - 2 * progress);
        if (radius < 0.15) return;
        Vec3 offset = entity.fieldOffset();
        poses.pushPose();
        poses.translate(offset.x, offset.y, offset.z);
        VertexConsumer out = buffers.getBuffer(SURFACE);
        int alpha = Math.min(24, (int)(progress * 24));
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
        for (int lat = 1; lat < 8; lat++) {
            double angle = Math.PI * lat / 8;
            for (int lon = 0; lon < 48; lon++) {
                double a = TAU * lon / 48, b = TAU * (lon + 1) / 48;
                point(poses.last(), out, radius * 1.001, angle, a, 95);
                point(poses.last(), out, radius * 1.001, angle, b, 95);
                point(poses.last(), out, radius * 1.001, angle + 0.006, b, 95);
                point(poses.last(), out, radius * 1.001, angle + 0.006, a, 95);
            }
        }
        poses.popPose();
    }

    private static void point(PoseStack.Pose pose, VertexConsumer out, double r,
                              double latitude, double longitude, int alpha) {
        float x = (float)(Math.sin(latitude) * Math.cos(longitude));
        float y = (float)Math.cos(latitude);
        float z = (float)(Math.sin(latitude) * Math.sin(longitude));
        out.addVertex(pose, x * (float)r, y * (float)r, z * (float)r)
                .setColor(95, 190, 255, alpha).setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, x, y, z);
    }
}
