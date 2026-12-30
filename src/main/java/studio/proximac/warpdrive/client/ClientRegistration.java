package studio.proximac.warpdrive.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import studio.proximac.warpdrive.Warpdrive;

@EventBusSubscriber(modid = Warpdrive.ID, value = Dist.CLIENT)
public final class ClientRegistration {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Warpdrive.ARMILLARY_ENTITY.get(), ArmillaryRenderer::new);
    }
}
