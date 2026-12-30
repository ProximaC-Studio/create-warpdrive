package studio.proximac.warpdrive.content;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import studio.proximac.warpdrive.Warpdrive;
import studio.proximac.warpdrive.command.WarpCommands;
import studio.proximac.warpdrive.warp.JumpService;
import net.minecraft.server.level.ServerPlayer;

public final class ArmillaryBlock extends RotatedPillarKineticBlock implements IBE<ArmillaryBlockEntity> {
    public static final MapCodec<ArmillaryBlock> CODEC = simpleCodec(ArmillaryBlock::new);

    public ArmillaryBlock(Properties properties) { super(properties); }

    @Override
    protected MapCodec<? extends RotatedPillarKineticBlock> codec() { return CODEC; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ArmillaryBlockEntity armillary) {
            if (player instanceof ServerPlayer serverPlayer) {
                var destination = WarpCommands.destination(player.getUUID());
                if (destination != null) {
                    if (!destination.dimension().equals(level.dimension()) || armillary.owningShip() == null) {
                        player.displayClientMessage(Component.translatable("message.warpdrive.jump_unavailable"), true);
                        return InteractionResult.sidedSuccess(false);
                    }
                    var result = armillary.beginJump(armillary.owningShip(), destination.position(), player.getUUID());
                    player.displayClientMessage(Component.translatable(result == JumpService.Result.READY
                            ? "message.warpdrive.jump_started"
                            : "message.warpdrive.jump_" + result.name().toLowerCase(java.util.Locale.ROOT)), true);
                    return InteractionResult.sidedSuccess(false);
                }
            }
            boolean started = armillary.beginCompression();
            player.displayClientMessage(Component.translatable(started
                    ? "message.warpdrive.preview_started" : "message.warpdrive.preview_unavailable"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) { return state.getValue(AXIS); }

    @Override
    public Class<ArmillaryBlockEntity> getBlockEntityClass() { return ArmillaryBlockEntity.class; }

    @Override
    public BlockEntityType<? extends ArmillaryBlockEntity> getBlockEntityType() {
        return Warpdrive.ARMILLARY_ENTITY.get();
    }
}
