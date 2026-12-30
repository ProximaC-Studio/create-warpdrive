package studio.proximac.warpdrive.content;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import studio.proximac.warpdrive.compat.SableFieldLocator;
import studio.proximac.warpdrive.math.FieldBounds;
import studio.proximac.warpdrive.math.CompressionCurve;
import studio.proximac.warpdrive.warp.JumpService;
import java.util.UUID;

/** Create kinetic input, server-owned field progress and client animation. */
public final class ArmillaryBlockEntity extends KineticBlockEntity implements BlockEntitySubLevelActor {
    private float spin;
    private float previousSpin;
    private float velocity;
    private float fieldProgress;
    private float visualProgress;
    private float previousVisualProgress;
    private Vec3 fieldOffset = Vec3.ZERO;
    private double fieldRadius;
    private long lastShipTick = Long.MIN_VALUE;
    private int shipTicks;
    private long sequenceStart = -1;
    private Vec3 pendingDestination;
    private UUID jumpPlayer;
    private boolean jumpQueued;
    private boolean jumpArrived;
    private ServerSubLevel owningShip;

    public ArmillaryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (!level.isClientSide) {
            if (fieldProgress > 0 && lastShipTick != Long.MIN_VALUE && level.getGameTime() - lastShipTick > 2) {
                fieldProgress = 0;
                fieldRadius = 0;
                sequenceStart = -1;
                jumpArrived = false;
                pendingDestination = null;
                jumpPlayer = null;
                jumpQueued = false;
                sendData();
            }
            return;
        }
        previousSpin = spin;
        float target = Math.max(-1f, Math.min(1f, getSpeed() / 256f)) * 0.28f;
        velocity += (target - velocity) * 0.08f;
        if (Math.abs(velocity) < 0.00001f && target == 0) velocity = 0;
        spin += velocity;
        previousVisualProgress = visualProgress;
        visualProgress += (fieldProgress - visualProgress) * 0.3f;
    }

    @Override
    public void sable$tick(ServerSubLevel ship) {
        if (level == null || level.isClientSide || ship.isRemoved()) return;
        owningShip = ship;
        lastShipTick = level.getGameTime();
        boolean powered = Math.abs(getSpeed()) > 0 && !isOverStressed();
        if (sequenceStart >= 0 && (!powered || level.getGameTime() - sequenceStart >= CompressionCurve.DURATION)) {
            sequenceStart = -1;
            jumpArrived = false;
            pendingDestination = null;
            jumpPlayer = null;
            jumpQueued = false;
            sendData();
        }
        if (sequenceStart >= 0 && pendingDestination != null && !jumpQueued
                && level.getGameTime() - sequenceStart >= 50) {
            jumpQueued = true;
            Vec3 localCenter = Vec3.atLowerCornerOf(worldPosition).add(fieldOffset);
            JumpService.enqueue(ship, this, localCenter, pendingDestination, jumpPlayer);
        }
        float old = fieldProgress;
        fieldProgress = Math.max(0, Math.min(1, fieldProgress + (powered ? 0.01f : -0.02f)));
        if (fieldProgress > 0 && (shipTicks % 10 == 0 || fieldRadius == 0)) {
            FieldBounds bounds = SableFieldLocator.measure(ship, 3);
            if (bounds == null) {
                fieldProgress = 0;
                fieldRadius = 0;
            } else {
                var c = bounds.center();
                fieldOffset = new Vec3(c.x() - worldPosition.getX(),
                        c.y() - worldPosition.getY(), c.z() - worldPosition.getZ());
                fieldRadius = bounds.radius();
            }
        }
        if (old != fieldProgress && (shipTicks % 5 == 0 || fieldProgress == 0 || fieldProgress == 1)
                || fieldProgress > 0 && shipTicks % 10 == 0) {
            sendData();
        }
        shipTicks++;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!clientPacket) return;
        tag.putLong("SequenceStart", sequenceStart);
        tag.putBoolean("JumpArrived", jumpArrived);
        tag.putFloat("FieldProgress", fieldProgress);
        tag.putDouble("FieldRadius", fieldRadius);
        tag.putDouble("FieldX", fieldOffset.x);
        tag.putDouble("FieldY", fieldOffset.y);
        tag.putDouble("FieldZ", fieldOffset.z);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket) return;
        sequenceStart = tag.contains("SequenceStart") ? tag.getLong("SequenceStart") : -1;
        jumpArrived = tag.getBoolean("JumpArrived");
        fieldProgress = tag.getFloat("FieldProgress");
        fieldRadius = tag.getDouble("FieldRadius");
        fieldOffset = new Vec3(tag.getDouble("FieldX"), tag.getDouble("FieldY"), tag.getDouble("FieldZ"));
    }

    /** Starts a visual preview on the server when the field has finished charging. */
    public boolean beginCompression() {
        if (level == null || level.isClientSide || lastShipTick == Long.MIN_VALUE
                || level.getGameTime() - lastShipTick > 2 || fieldProgress < 0.99f
                || fieldRadius <= 0 || sequenceStart >= 0 || getSpeed() == 0 || isOverStressed()) return false;
        jumpArrived = false;
        sequenceStart = level.getGameTime();
        sendData();
        return true;
    }

    public ServerSubLevel owningShip() { return owningShip; }
    public float charge() { return fieldProgress; }
    public Vec3 worldFieldCenter() {
        Vec3 local = Vec3.atLowerCornerOf(worldPosition).add(fieldOffset);
        return owningShip == null ? local : owningShip.logicalPose().transformPosition(local);
    }

    public JumpService.Result beginJump(ServerSubLevel ship, Vec3 destination, UUID player) {
        if (level == null || level.isClientSide || ship.isRemoved() || ship.getLevel() != level
                || lastShipTick == Long.MIN_VALUE || level.getGameTime() - lastShipTick > 2
                || fieldProgress < 0.99f || fieldRadius <= 0 || sequenceStart >= 0
                || getSpeed() == 0 || isOverStressed()) return JumpService.Result.UNAVAILABLE;
        Vec3 localCenter = Vec3.atLowerCornerOf(worldPosition).add(fieldOffset);
        var result = JumpService.check(ship, localCenter, destination, false);
        if (result != JumpService.Result.READY) return result;
        pendingDestination = destination;
        jumpPlayer = player;
        jumpQueued = false;
        jumpArrived = false;
        sequenceStart = level.getGameTime();
        sendData();
        return JumpService.Result.READY;
    }

    public boolean canCross(ServerSubLevel ship, Vec3 destination) {
        return !isRemoved() && owningShip == ship && destination.equals(pendingDestination) && level != null && !level.isClientSide && pendingDestination != null && jumpQueued
                && sequenceStart >= 0 && level.getGameTime() - sequenceStart >= 50
                && getSpeed() != 0 && !isOverStressed() && fieldProgress >= 0.99f;
    }

    public void finishJump(boolean success) {
        jumpArrived = success;
        pendingDestination = null;
        jumpPlayer = null;
        jumpQueued = false;
        if (!success) sequenceStart = -1;
        sendData();
    }

    public boolean jumpArrived() { return jumpArrived; }

    public double sequenceTime(float partialTick) {
        if (sequenceStart < 0 || level == null) return -1;
        double elapsed = level.getGameTime() - sequenceStart + partialTick;
        return elapsed >= CompressionCurve.DURATION ? -1 : Math.max(0, elapsed);
    }

    public float spin(float partialTick) { return previousSpin + (spin - previousSpin) * partialTick; }
    public float activity() { return Math.min(1f, Math.abs(velocity) / 0.28f); }
    public float visualProgress(float partialTick) {
        return previousVisualProgress + (visualProgress - previousVisualProgress) * partialTick;
    }
    public Vec3 fieldOffset() { return fieldOffset; }
    public double fieldRadius() { return fieldRadius; }

    /** Bounds are in the same plot space as the block entity. */
    public AABB fieldRenderBounds() {
        if (fieldRadius <= 0 || fieldProgress <= 0) return new AABB(worldPosition);
        Vec3 center = Vec3.atLowerCornerOf(worldPosition).add(fieldOffset);
        return new AABB(center, center).inflate(fieldRadius + 1).minmax(new AABB(worldPosition));
    }
}
