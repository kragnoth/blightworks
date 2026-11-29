package dev.blightworks.block.grinder;

import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;
import dev.blightworks.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Grinder Head (Stage 7): a kinetic consumer you can place facing any of the six directions (the front is the side
 * with the blades). Same orientation model as Create's mechanical saw ({@link DirectionalAxisKineticBlock}): the
 * axle runs perpendicular to the facing, shafts connect to both axle ends, and it is also a small cog, so a cogwheel
 * next to it (above, below or beside, with a parallel axis) drives it too.
 */
public class GrinderHeadBlock extends DirectionalAxisKineticBlock implements IBE<GrinderHeadBlockEntity>, ICogWheel {
    private static final VoxelShape SHAPE_X = Block.box(0.0D, 1.0D, 1.0D, 16.0D, 15.0D, 15.0D);
    private static final VoxelShape SHAPE_Y = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);
    private static final VoxelShape SHAPE_Z = Block.box(1.0D, 1.0D, 0.0D, 15.0D, 15.0D, 16.0D);

    public GrinderHeadBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (getRotationAxis(state)) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }

    /** The 1x1 cell in front of the blades. */
    public static BlockPos frontCell(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING));
    }

    /**
     * Blockstate rotation (degrees) that turns a base model to this state, as {x, y, model}. model 0 = base with the
     * axle along X, model 1 = base with the axle along Y (front is north in both); blockstates cannot rotate about Z,
     * so the vertical-axle case has its own model. Must match the generator of blockstates/grinder_head.json.
     */
    public static int[] modelRotation(Direction facing, Direction.Axis axle) {
        int[][] bases = {{1, 0, 0}, {0, 1, 0}};
        for (int m = 0; m < 2; m++) {
            for (int x = 0; x < 360; x += 90) {
                for (int y = 0; y < 360; y += 90) {
                    int[] f = rotate(new int[] {0, 0, -1}, x, y);
                    int[] a = rotate(bases[m], x, y);
                    Direction.Axis axisOfA = a[0] != 0 ? Direction.Axis.X : a[1] != 0 ? Direction.Axis.Y : Direction.Axis.Z;
                    if (f[0] == facing.getStepX() && f[1] == facing.getStepY() && f[2] == facing.getStepZ()
                            && axisOfA == axle) {
                        return new int[] {x, y, m};
                    }
                }
            }
        }
        return new int[] {0, 0, 0};
    }

    /** Vanilla blockstate rotation: x first, then y, both clockwise-positive (so the math angle is negative). */
    private static int[] rotate(int[] v, int xDeg, int yDeg) {
        int cx = (int) Math.round(Math.cos(Math.toRadians(-xDeg)));
        int sx = (int) Math.round(Math.sin(Math.toRadians(-xDeg)));
        int y1 = v[1] * cx - v[2] * sx;
        int z1 = v[1] * sx + v[2] * cx;
        int cy = (int) Math.round(Math.cos(Math.toRadians(-yDeg)));
        int sy = (int) Math.round(Math.sin(Math.toRadians(-yDeg)));
        int x2 = v[0] * cy + z1 * sy;
        int z2 = -v[0] * sy + z1 * cy;
        return new int[] {x2, y1, z2};
    }

    @Override
    public Class<GrinderHeadBlockEntity> getBlockEntityClass() {
        return GrinderHeadBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GrinderHeadBlockEntity> getBlockEntityType() {
        return ModBlockEntities.GRINDER_HEAD.get();
    }
}
