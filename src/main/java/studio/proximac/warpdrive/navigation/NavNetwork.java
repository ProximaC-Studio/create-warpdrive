package studio.proximac.warpdrive.navigation;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import studio.proximac.warpdrive.Warpdrive;

@EventBusSubscriber(modid = Warpdrive.ID)
public final class NavNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(NavRequest.TYPE, NavRequest.CODEC, (request, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) NavigationService.handle(player, request);
        }));
        registrar.playToClient(NavReply.TYPE, NavReply.CODEC, (reply, context) ->
                context.enqueueWork(() -> studio.proximac.warpdrive.client.NavigationScreen.receive(reply)));
    }
}
