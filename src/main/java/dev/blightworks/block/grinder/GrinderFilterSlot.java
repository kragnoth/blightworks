package dev.blightworks.block.grinder;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The mob filter's place: on both axle ends, on the bracket's foot, so a shaft or cog on one end leaves the other. */
public class GrinderFilterSlot extends ValueBoxTransform.Sided {
    /** From the block's centre towards the bracket's foot, and out to the axle end. */
    private static final double DOWN = 5.0D / 16.0D;
    private static final double OUT = 7.75D / 16.0D;

    @Override
    public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
        return new Vec3(0.5D, 0.5D, 0.5D)
                .add(Vec3.atLowerCornerOf(getSide().getUnitVec3i()).scale(OUT))
                .add(Vec3.atLowerCornerOf(state.getValue(GrinderHeadBlock.SUPPORT).getUnitVec3i()).scale(DOWN));
    }

    @Override
    public boolean isSideActive(BlockState state, Direction direction) {
        return direction.getAxis() == state.getValue(GrinderHeadBlock.AXIS);
    }

    @Override
    protected Vec3 getSouthLocation() {
        return Vec3.ZERO; // unused: getLocalOffset does it all
    }
}
