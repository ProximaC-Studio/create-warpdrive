package studio.proximac.warpdrive.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import studio.proximac.warpdrive.content.ArmillaryBlockEntity;

/** A small, independently rotating set of metal hoops around a luminous core. */
public final class ArmillaryRenderer implements BlockEntityRenderer<ArmillaryBlockEntity> {
    private static final RenderType METAL = RenderType.entitySolid(
            ResourceLocation.withDefaultNamespace("textures/block/gold_block.png"));
    private static final RenderType LIGHT = RenderType.entityCutoutNoCull(
            ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png"));
    private static final double TAU = Math.PI * 2;

    public ArmillaryRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ArmillaryBlockEntity entity, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light, int overlay) {
        float spin = entity.spin(partialTick);
        poses.pushPose();
        poses.translate(0.5, 0.61, 0.5);
        VertexConsumer metal = buffers.getBuffer(METAL);
        for (int ring = 0; ring < 3; ring++) {
            poses.pushPose();
            poses.mulPose(Axis.YP.rotation(spin * (0.7f + ring * 0.29f) + ring * 1.1f));
            poses.mulPose(Axis.XP.rotation(ring * 1.0472f + spin * (ring == 1 ? -0.6f : 0.24f)));
            poses.mulPose(Axis.ZP.rotation(spin * (0.2f + ring * 0.13f)));
            torus(poses.last(), metal, 0.24 + ring * 0.037, 0.011, light);
            poses.popPose();
        }
        VertexConsumer glow = buffers.getBuffer(LIGHT);
        sphere(poses.last(), glow, 0.115, 110, 211, 255);
        float activity = entity.activity();
        if (activity > 0.08f) {
            // Short, deterministic arcs change shape several times per second.
            int frame = (int) Math.floor(spin * 9);
            for (int arc = 0; arc < 3; arc++) {
                double angle = frame * 0.71 + arc * TAU / 3;
                for (int step = 0; step < 5; step++) {
                    double a = angle + step * 0.13;
                    double b = angle + (step + 1) * 0.13;
                    double ra = 0.15 + 0.045 * noise(frame, arc, step);
                    double rb = 0.15 + 0.045 * noise(frame, arc, step + 1);
                    double ya = 0.07 * noise(frame + 4, arc, step);
                    double yb = 0.07 * noise(frame + 4, arc, step + 1);
                    // Two crossed narrow strips remain visible from most angles.
                    arcStrip(poses.last(), glow, Math.cos(a)*ra, ya, Math.sin(a)*ra,
                            Math.cos(b)*rb, yb, Math.sin(b)*rb, 0.0025 * activity);
                }
            }
        }
        poses.popPose();
        FieldRenderer.render(entity, partialTick, poses, buffers);
    }

    @Override
    public AABB getRenderBoundingBox(ArmillaryBlockEntity entity) { return entity.fieldRenderBounds(); }

    @Override
    // Sable caches this decision when it builds the sublevel mesh.
    public boolean shouldRenderOffScreen(ArmillaryBlockEntity entity) { return true; }

    @Override
    public int getViewDistance() { return 256; }

    private static double noise(int frame, int arc, int step) {
        double n = Math.sin(frame * 12.9898 + arc * 78.233 + step * 37.719) * 43758.5453;
        return (n - Math.floor(n)) * 2 - 1;
    }

    private static void torus(PoseStack.Pose pose, VertexConsumer out, double radius, double tube, int light) {
        for (int i = 0; i < 48; i++) {
            for (int j = 0; j < 6; j++) {
                hoopVertex(pose, out, radius, tube, i, j, light);
                hoopVertex(pose, out, radius, tube, i, j + 1, light);
                hoopVertex(pose, out, radius, tube, i + 1, j + 1, light);
                hoopVertex(pose, out, radius, tube, i + 1, j, light);
            }
        }
    }

    private static void hoopVertex(PoseStack.Pose p, VertexConsumer v, double r, double t, int i, int j, int light) {
        double a = TAU * i / 48, b = TAU * j / 6;
        float nx = (float)(Math.cos(a) * Math.cos(b));
        float ny = (float)Math.sin(b);
        float nz = (float)(Math.sin(a) * Math.cos(b));
        float x = (float)(Math.cos(a) * (r + t * Math.cos(b)));
        float y = (float)(t * Math.sin(b));
        float z = (float)(Math.sin(a) * (r + t * Math.cos(b)));
        vertex(p, v, x, y, z, nx, ny, nz, i / 48f, j / 6f, 255, 255, 255, light);
    }

    private static void sphere(PoseStack.Pose p, VertexConsumer v, double r, int red, int green, int blue) {
        for (int i = 0; i < 24; i++) {
            for (int j = 0; j < 12; j++) {
                sphereVertex(p, v, r, i, j, red, green, blue);
                sphereVertex(p, v, r, i + 1, j, red, green, blue);
                sphereVertex(p, v, r, i + 1, j + 1, red, green, blue);
                sphereVertex(p, v, r, i, j + 1, red, green, blue);
            }
        }
    }

    private static void sphereVertex(PoseStack.Pose p, VertexConsumer v, double r, int i, int j,
                                     int red, int green, int blue) {
        double a = TAU * i / 24, b = Math.PI * j / 12;
        float x = (float)(Math.sin(b) * Math.cos(a));
        float y = (float)Math.cos(b);
        float z = (float)(Math.sin(b) * Math.sin(a));
        vertex(p, v, x*(float)r, y*(float)r, z*(float)r, x, y, z,
                i / 24f, j / 12f, red, green, blue, LightTexture.FULL_BRIGHT);
    }

    private static void arcStrip(PoseStack.Pose p, VertexConsumer v, double x, double y, double z,
                                 double xx, double yy, double zz, double w) {
        for (int axis = 0; axis < 2; axis++) {
            float dy = axis == 0 ? (float)w : 0;
            float dz = axis == 1 ? (float)w : 0;
            vertex(p,v,(float)x,(float)y-dy,(float)z-dz,0,1,0,0,0,130,220,255,LightTexture.FULL_BRIGHT);
            vertex(p,v,(float)xx,(float)yy-dy,(float)zz-dz,0,1,0,1,0,130,220,255,LightTexture.FULL_BRIGHT);
            vertex(p,v,(float)xx,(float)yy+dy,(float)zz+dz,0,1,0,1,1,130,220,255,LightTexture.FULL_BRIGHT);
            vertex(p,v,(float)x,(float)y+dy,(float)z+dz,0,1,0,0,1,130,220,255,LightTexture.FULL_BRIGHT);
        }
    }

    private static void vertex(PoseStack.Pose p, VertexConsumer v, float x, float y, float z,
                               float nx, float ny, float nz, float u, float w,
                               int r, int g, int b, int light) {
        v.addVertex(p, x, y, z).setColor(r, g, b, 255).setUv(u, w)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }
}
