package studio.proximac.warpdrive.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import studio.proximac.warpdrive.Warpdrive;

@EventBusSubscriber(modid = Warpdrive.ID, value = Dist.CLIENT)
public final class ClientRegistration {
    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(Warpdrive.ID, "lens"), DefaultVertexFormat.POSITION),
                    LensPass::setShader);
        } catch (IOException | RuntimeException error) {
            System.getLogger("warpdrive").log(System.Logger.Level.WARNING, "Lens shader unavailable", error);
            LensPass.setShader(null);
        }
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Warpdrive.ARMILLARY_ENTITY.get(), ArmillaryRenderer::new);
    }
}
