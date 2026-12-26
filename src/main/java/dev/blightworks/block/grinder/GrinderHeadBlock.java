package dev.blightworks.block.grinder;

import dev.blightworks.item.GrinderUpgradeItem;
import dev.blightworks.registry.ModTriggers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.blightworks.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Grinder Head: a saw-disc drum on a shaft, held by a bracket. State = the shaft {@code axis} plus the
 * {@code support} side (the face it is bolted to, always perpendicular to the axis), so every state is locked to a
 * valid combination. Placing it against a surface sets {@code support} to that surface; the axis prefers an
 * adjacent shaft/cog line (like Create's own placement), else the direction the player looks, sneak picks the other
 * one. Create's wrench rotates both about the clicked face. Shafts connect to both axle ends. Not a cog: put a cogwheel on a shaft end to drive it.
 */
public class GrinderHeadBlock extends RotatedPillarKineticBlock implements IBE<GrinderHeadBlockEntity> {
    public static final EnumProperty<Direction> SUPPORT = EnumProperty.create("support", Direction.class, Direction.values());

    private static final VoxelShape[][] SHAPES = new VoxelShape[3][6];

    static {
        for (Direction.Axis axis : Direction.Axis.values()) {
            for (Direction support : Direction.values()) {
                if (support.getAxis() == axis) {
                    continue; // filled below with the default bracket
                }
                VoxelShape axle = switch (axis) {
                    case X -> Block.box(0.0D, 1.0D, 1.0D, 16.0D, 15.0D, 15.0D);
                    case Y -> Block.box(1.0D, 0.0D, 1.0D, 15.0D, 16.0D, 15.0D);
                    case Z -> Block.box(1.0D, 1.0D, 0.0D, 15.0D, 15.0D, 16.0D);
                };
                // brackets: full length along the axle, 14 wide across (Create bracket base), support surface to shaft centre
                double[] lo = {1.0D, 1.0D, 1.0D};
                double[] hi = {15.0D, 15.0D, 15.0D};
                lo[axis.ordinal()] = 0.0D;
                hi[axis.ordinal()] = 16.0D;
                int a = support.getAxis().ordinal();
                lo[a] = support.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 8.0D : 0.0D;
                hi[a] = support.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 16.0D : 8.0D;
                SHAPES[axis.ordinal()][support.ordinal()] =
                        Shapes.or(axle, Block.box(lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]));
            }
            // States with support on the axle axis are never placed, but a debug stick or /setblock can make them;
            // give them the same shape (and, in the blockstate file, the same model) as the default bracket.
            Direction fallback = defaultSupport(axis);
            for (Direction support : Direction.values()) {
                if (support.getAxis() == axis) {
                    SHAPES[axis.ordinal()][support.ordinal()] = SHAPES[axis.ordinal()][fallback.ordinal()];
                }
            }
        }
    }

    private static Direction defaultSupport(Direction.Axis axis) {
        return axis == Direction.Axis.Y ? Direction.EAST : Direction.DOWN;
    }

    public GrinderHeadBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(SUPPORT, Direction.DOWN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SUPPORT);
        super.createBlockStateDefinition(builder); // adds AXIS
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction support = context.getClickedFace().getOpposite();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();

        // candidate axes are the two perpendicular to the support; horizontal ones first
        List<Direction.Axis> candidates = new ArrayList<>(2);
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z, Direction.Axis.Y}) {
            if (axis != support.getAxis()) {
                candidates.add(axis);
            }
        }
        Direction.Axis chosen = null;
        for (Direction.Axis axis : candidates) {
            for (Direction.AxisDirection sign : Direction.AxisDirection.values()) {
                Direction dir = Direction.get(sign, axis);
                BlockPos neighbourPos = pos.relative(dir);
                BlockState neighbour = level.getBlockState(neighbourPos);
                if (neighbour.getBlock() instanceof IRotate rotate
                        && rotate.hasShaftTowards(level, neighbourPos, neighbour, dir.getOpposite())) {
                    chosen = axis;
                }
            }
            if (chosen != null) {
                break;
            }
        }
        if (chosen == null) {
            Direction.Axis look = context.getHorizontalDirection().getAxis();
            chosen = candidates.contains(look) ? look : candidates.get(0);
            if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
                chosen = candidates.get(0) == chosen ? candidates.get(1) : candidates.get(0);
            }
        }
        return defaultBlockState().setValue(AXIS, chosen).setValue(SUPPORT, support);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(AXIS).ordinal()][state.getValue(SUPPORT).ordinal()];
    }

    // ---- IRotate: RotatedPillarKineticBlock provides neither method (KineticBlock.hasShaftTowards returns false) ----

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    // ---- rotation / wrench keep axis and support perpendicular ----

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        Direction axle = rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS)));
        return state.setValue(AXIS, axle.getAxis()).setValue(SUPPORT, rotation.rotate(state.getValue(SUPPORT)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        // the axle axis is unchanged by a mirror; only the bracket side flips
        return state.setValue(SUPPORT, mirror.mirror(state.getValue(SUPPORT)));
    }

    /** Create's wrench: turn the whole head a quarter about the clicked face. */
    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction targetedFace) {
        Direction.Axis turn = targetedFace.getAxis();
        Direction axle = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS));
        Direction support = state.getValue(SUPPORT);
        Direction newAxle = axle.getAxis() == turn ? axle : axle.getClockWise(turn);
        Direction newSupport = support.getAxis() == turn ? support : support.getClockWise(turn);
        return state.setValue(AXIS, newAxle.getAxis()).setValue(SUPPORT, newSupport);
    }

    // ---- upgrades: right-click with one; sneak + empty hand on an empty head takes them out again ----

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof GrinderUpgradeItem upgrade)
                || !(level.getBlockEntity(pos) instanceof GrinderHeadBlockEntity head)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }
        if (head.upgrades().equals(upgrade.on(head.upgrades()))) {
            return InteractionResult.CONSUME; // already fitted
        }
        if (level instanceof ServerLevel server) {
            Item old = upgrade.replaced(head.upgrades());
            head.setUpgrades(upgrade.on(head.upgrades()));
            stack.consume(1, player);
            if (old != null) {
                player.getInventory().placeItemBackInInventory(new ItemStack(old));
            }
            level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
            ModTriggers.awardNear(server, pos, 8.0D, "grinder_upgraded");
            if (head.upgrades().complete()) {
                ModTriggers.awardNear(server, pos, 8.0D, "grinder_complete");
            }
        }
        return InteractionResult.SUCCESS;
    }

    // ---- manual emptying: sneak + right-click with an empty hand (like a Create millstone's output) ----

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof GrinderHeadBlockEntity head && (head.giveContentsTo(player) || head.giveUpgradesTo(player))) {
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                    1.0F + level.getRandom().nextFloat());
        }
        return InteractionResult.SUCCESS;
    }

    // ---- comparator: storage fill level, like a Create vault ----

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, net.minecraft.core.Direction direction) {
        return level.getBlockEntity(pos) instanceof GrinderHeadBlockEntity head ? head.comparatorSignal() : 0;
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
