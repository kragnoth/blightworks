package dev.blightworks.block.low;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.blightworks.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Low Shaft (Stage 6a): a plain pass-through shaft whose axle sits at y = 4/16 inside a built-in casing that is
 * 8/16 tall (the height of the future half-slab belt). The casing is a normal block model; the axle is drawn by
 * Flywheel with Create's own shaft model, so resource packs retexture it.
 *
 * <p>{@code axis} (Create's HORIZONTAL_AXIS) is the SHAFT axis, x or z. Kinetically it behaves like a Create shaft:
 * it connects to any shaft/cog block on its two axis faces and passes rotation straight through.
 */
public class LowShaftBlock extends HorizontalAxisKineticBlock implements IBE<LowShaftBlockEntity> {
    /** Casing is inset 2px at both ends along the axle so 2px of axle stick out. */
    private static final VoxelShape SHAPE_X = Block.box(2.0D, 0.0D, 0.0D, 14.0D, 8.0D, 16.0D);
    private static final VoxelShape SHAPE_Z = Block.box(0.0D, 0.0D, 2.0D, 16.0D, 8.0D, 14.0D);

    public LowShaftBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HORIZONTAL_AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }


    // ---- the top of this end block carries entities like a belt segment ----

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        BeltCarrier.onEntityInside(level, pos, entity);
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        BeltCarrier.onFallOn(level, entity);
    }

    @Override
    public Class<LowShaftBlockEntity> getBlockEntityClass() {
        return LowShaftBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends LowShaftBlockEntity> getBlockEntityType() {
        return ModBlockEntities.LOW_SHAFT.get();
    }
}
