package studio.proximac.warpdrive.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import studio.proximac.warpdrive.Warpdrive;

import java.util.ArrayList;
import java.util.Comparator;

/** Screen-space refraction of the scene behind visible fields. Render thread only. */
@EventBusSubscriber(modid = Warpdrive.ID, value = Dist.CLIENT)
public final class LensPass {
    private record Field(Vector3f relativeCenter, float radius, float strength) {}
    private record Lens(float x, float y, float radius, float depth, float strength) {}
    private static final ArrayList<Field> FIELDS = new ArrayList<>();
    private static ShaderInstance shader;
    private static TextureTarget scene;

    private LensPass() {}

    public static void setShader(ShaderInstance loaded) { shader = loaded; }

    /** The block renderer's pose already includes the Sable transform and camera translation. */
    public static void submit(PoseStack.Pose pose, Vec3 offset, float radius, float strength) {
        if (radius <= 0 || strength <= 0.01f || shader == null) return;
        Vector3f relative = new Vector3f((float)offset.x, (float)offset.y, (float)offset.z)
                .mulPosition(pose.pose());
        FIELDS.add(new Field(relative, radius, strength));
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        try {
            // Shader packs and Fabulous use additional render targets that this pass cannot safely sample.
            if (FIELDS.isEmpty() || shader == null || Minecraft.useShaderTransparency()
                    || ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus")) return;
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            float aspect = (float)main.width / main.height;
            if (!Float.isFinite(aspect) || aspect <= 0) return;
            var lenses = new ArrayList<Lens>();
            for (Field field : FIELDS) {
                Vector3f view = new Vector3f(field.relativeCenter()).mulPosition(event.getModelViewMatrix());
                float distance = -view.z;
                if (distance <= field.radius() || view.length() <= field.radius() * 1.05f) continue;
                Vector4f clip = new Vector4f(view, 1).mul(event.getProjectionMatrix());
                if (clip.w <= 0) continue;
                float x = clip.x / clip.w * 0.5f + 0.5f;
                float y = clip.y / clip.w * 0.5f + 0.5f;
                float radius = Math.abs(event.getProjectionMatrix().m11()) * field.radius()
                        / (2 * (float)Math.sqrt(distance * distance - field.radius() * field.radius()));
                if (!Float.isFinite(radius) || radius < 0.001f || radius > 2) continue;
                float reach = radius * 1.7f;
                if (x + reach / aspect < 0 || x - reach / aspect > 1 || y + reach < 0 || y - reach > 1) continue;
                Vector4f front = new Vector4f(0, 0, view.z + field.radius(), 1)
                        .mul(event.getProjectionMatrix());
                float depth = front.z / front.w * 0.5f + 0.5f;
                lenses.add(new Lens(x, y, radius, Math.max(0, Math.min(1, depth)), field.strength()));
            }
            if (lenses.isEmpty()) return;
            lenses.sort(Comparator.comparingDouble(Lens::radius).reversed());
            capture(main);
            for (int i = 0; i < Math.min(4, lenses.size()); i++) draw(lenses.get(i), aspect);
        } finally {
            FIELDS.clear();
        }
    }

    private static void capture(RenderTarget main) {
        int draw = GlStateManager._getInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int read = GlStateManager._getInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        try {
            if (scene == null) {
                scene = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
                scene.setFilterMode(GL11.GL_LINEAR);
            } else if (scene.width != main.width || scene.height != main.height) {
                scene.resize(main.width, main.height, Minecraft.ON_OSX);
                scene.setFilterMode(GL11.GL_LINEAR);
            }
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, scene.width, scene.height,
                    GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
        } finally {
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            GlStateManager._viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        }
    }

    private static void draw(Lens lens, float aspect) {
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        ShaderInstance previous = RenderSystem.getShader();
        try {
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            shader.setSampler("SceneSampler", scene.getColorTextureId());
            shader.setSampler("DepthSampler", scene.getDepthTextureId());
            shader.safeGetUniform("LensCenter").set(lens.x(), lens.y());
            shader.safeGetUniform("LensRadius").set(lens.radius());
            shader.safeGetUniform("Aspect").set(aspect);
            shader.safeGetUniform("Strength").set(lens.strength());
            shader.safeGetUniform("FrontDepth").set(lens.depth());
            RenderSystem.setShader(() -> shader);
            var vertices = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            vertices.addVertex(-1, -1, 0);
            vertices.addVertex(1, -1, 0);
            vertices.addVertex(1, 1, 0);
            vertices.addVertex(-1, 1, 0);
            BufferUploader.drawWithShader(vertices.buildOrThrow());
        } finally {
            RenderSystem.depthMask(depthMask);
            if (depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
            if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
            RenderSystem.setShader(() -> previous);
        }
    }
}
