package studio.proximac.warpdrive.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import studio.proximac.warpdrive.Warpdrive;
import studio.proximac.warpdrive.warp.JumpService;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = Warpdrive.ID)
public final class WarpCommands {
    public record Destination(ResourceKey<Level> dimension, Vec3 position) {}
    private static final Map<UUID, Destination> DESTINATIONS = new HashMap<>();

    private WarpCommands() {}

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("warpdrive")
                .then(Commands.literal("destination").then(Commands.argument("position", Vec3Argument.vec3())
                        .executes(ctx -> {
                            var player = ctx.getSource().getPlayerOrException();
                            Vec3 pos = Vec3Argument.getVec3(ctx, "position");
                            if (!Double.isFinite(pos.x) || !Double.isFinite(pos.y) || !Double.isFinite(pos.z)
                                    || Math.abs(pos.x) > 29999984 || Math.abs(pos.z) > 29999984) {
                                ctx.getSource().sendFailure(Component.translatable("message.warpdrive.jump_boundary"));
                                return 0;
                            }
                            DESTINATIONS.put(player.getUUID(), new Destination(player.level().dimension(), pos));
                            ctx.getSource().sendSuccess(() -> Component.translatable("message.warpdrive.destination_set",
                                    pos.x, pos.y, pos.z), false);
                            return 1;
                        })))
                .then(Commands.literal("clear").executes(ctx -> {
                    DESTINATIONS.remove(ctx.getSource().getPlayerOrException().getUUID());
                    ctx.getSource().sendSuccess(() -> Component.translatable("message.warpdrive.destination_cleared"), false);
                    return 1;
                })));
    }

    public static Destination destination(UUID player) { return DESTINATIONS.get(player); }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { DESTINATIONS.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) { JumpService.flush(); }
}
