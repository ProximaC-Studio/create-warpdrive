package studio.proximac.warpdrive.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import studio.proximac.warpdrive.Warpdrive;

@EventBusSubscriber(modid = Warpdrive.ID)
public final class WarpNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(JumpNotice.TYPE, JumpNotice.CODEC,
                (notice, context) -> context.enqueueWork(() -> studio.proximac.warpdrive.client.JumpSync.accept(notice)));
    }
}
