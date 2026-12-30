package studio.proximac.warpdrive.content;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import studio.proximac.warpdrive.navigation.NavigationService;

public final class NavigationConsoleBlock extends Block {
    public NavigationConsoleBlock(Properties properties) { super(properties); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) NavigationService.open(serverPlayer, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
