package studio.proximac.warpdrive.content;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Client animation follows the kinetic network's synchronized speed. */
public final class ArmillaryBlockEntity extends KineticBlockEntity {
    private float spin;
    private float previousSpin;
    private float velocity;

    public ArmillaryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || !level.isClientSide) return;
        previousSpin = spin;
        float target = Math.max(-1f, Math.min(1f, getSpeed() / 256f)) * 0.28f;
        velocity += (target - velocity) * 0.08f;
        if (Math.abs(velocity) < 0.00001f && target == 0) velocity = 0;
        spin += velocity;
    }

    public float spin(float partialTick) {
        return previousSpin + (spin - previousSpin) * partialTick;
    }

    public float activity() { return Math.min(1f, Math.abs(velocity) / 0.28f); }
}
