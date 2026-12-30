package studio.proximac.warpdrive.content;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import studio.proximac.warpdrive.Warpdrive;

public final class ArmillaryBlock extends RotatedPillarKineticBlock implements IBE<ArmillaryBlockEntity> {
    public static final MapCodec<ArmillaryBlock> CODEC = simpleCodec(ArmillaryBlock::new);

    public ArmillaryBlock(Properties properties) { super(properties); }

    @Override
    protected MapCodec<? extends RotatedPillarKineticBlock> codec() { return CODEC; }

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
