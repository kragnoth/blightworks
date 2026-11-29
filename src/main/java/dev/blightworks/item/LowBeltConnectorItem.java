package dev.blightworks.item;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.blightworks.block.low.EndLinks;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.blightworks.block.low.LowShaftBlock;
import dev.blightworks.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Two-click belt connector (Stage 6b). Click a Low Shaft / Low Shaft with Gear, then another one on the same
 * horizontal line along the belt travel axis; the blocks between must be replaceable; two ends
 * side by side are belted directly (Create's length-2 belt, see {@link EndLinks}). Fills the gap with
 * {@link LowBeltBlock} segments facing from the first click to the second. Sneak-use clears the first click.
 *
 * <p>Stage 6d, Create-style extension: using the connector on the free OUTER half of a Low Shaft end that already has
 * a belt on its other side moves that end one block outward (the old end becomes a belt segment). Free, like Create's
 * {@code BeltSlicer.useConnector}. The drive end (Low Shaft with Gear) cannot be moved because its vertical feed
 * stays where it is; extend from the other end. Anywhere else the two-click behaviour is unchanged.
 */
public class LowBeltConnectorItem extends Item {
    public static final int MAX_LENGTH = 32;
    private static final String KEY = "first";

    public LowBeltConnectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos clicked = ctx.getClickedPos();
        ItemStack stack = ctx.getItemInHand();
        BlockState state = level.getBlockState(clicked);

        if (player != null && player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                stack.remove(DataComponents.CUSTOM_DATA);
                message(player, "message.blightworks.connector_cleared");
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (LowBeltBlockEntity.endTravelAxis(state) == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        // Extension only when no first end is pending, so a second click on an end that already has a belt is
        // always read as completing the pending connection.
        boolean pending = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(KEY);
        if (!pending) {
            InteractionResult extended = tryExtend(level, player, clicked, state, ctx.getClickLocation());
            if (extended != null) {
                return extended;
            }
        }

        // Create's BeltConnectorItem rules: a stored first end that is no longer a valid end, or is too far away,
        // is dropped and this click starts over; a failed second click keeps the first end; clicking the first end
        // again clears it; a 5-tick cooldown follows every click that sets or completes a belt.
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (tag.contains(KEY)) {
            BlockPos stored = BlockPos.of(tag.getLong(KEY));
            if (LowBeltBlockEntity.endTravelAxis(level.getBlockState(stored)) == null
                    || !stored.closerThan(clicked, MAX_LENGTH * 2)) {
                stack.remove(DataComponents.CUSTOM_DATA);
                tag.remove(KEY);
            }
        }
        if (!tag.contains(KEY)) {
            tag.putLong(KEY, clicked.asLong());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            message(player, "message.blightworks.connector_first");
            cooldown(player);
            return InteractionResult.SUCCESS;
        }

        BlockPos first = BlockPos.of(tag.getLong(KEY));
        if (first.equals(clicked)) {
            stack.remove(DataComponents.CUSTOM_DATA);
            message(player, "message.blightworks.connector_cleared");
            return InteractionResult.SUCCESS;
        }
        String error = connect(level, first, clicked);
        if (error != null) {
            message(player, error);
            return InteractionResult.FAIL; // first end kept, as in Create
        }
        stack.remove(DataComponents.CUSTOM_DATA);
        level.playSound(null, clicked, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5F, 1.0F);
        if (player != null && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        cooldown(player);
        return InteractionResult.SUCCESS;
    }

    private void cooldown(Player player) {
        if (player != null) {
            player.getCooldowns().addCooldown(this, 5);
        }
    }

    /**
     * Create-style extension (see class doc). Returns null when this click is not an extension attempt, so the caller
     * falls through to the two-click behaviour.
     */
    private static InteractionResult tryExtend(Level level, Player player, BlockPos clicked, BlockState state,
            Vec3 hit) {
        Direction.Axis travel = LowBeltBlockEntity.endTravelAxis(state);
        if (travel == null) {
            return null;
        }
        Vec3 rel = hit.subtract(Vec3.atCenterOf(clicked));
        double along = travel.choose(rel.x, rel.y, rel.z);
        Direction out = Direction.get(along > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE,
                travel);
        Direction in = out.getOpposite();

        BlockState innerState = level.getBlockState(clicked.relative(in));
        boolean directPair = EndLinks.pair(state, in, innerState); // a length-2 belt (no segment yet)
        if (!isBeltOnSide(innerState, travel) && !directPair) {
            return null; // nothing to extend on this side
        }
        BlockPos next = clicked.relative(out);
        if (!level.isLoaded(next) || !level.getBlockState(next).canBeReplaced()
                || EndLinks.linked(state, out)) {
            return null; // not a free end: let the two-click logic handle it
        }
        if (!(state.getBlock() instanceof LowShaftBlock)) {
            message(player, "message.blightworks.connector_extend_gear");
            return InteractionResult.FAIL;
        }

        int segments = countRun(level, clicked.relative(in), in, travel);
        if (segments + 2 > MAX_LENGTH) {
            message(player, "message.blightworks.connector_length");
            return InteractionResult.FAIL;
        }

        // facing only sets the axis (movement comes from the speed sign); copy the neighbour's when there is one
        Direction facing = directPair ? out : innerState.getValue(LowBeltBlock.FACING);
        BlockState belt = ModBlocks.LOW_BELT.get().defaultBlockState().setValue(LowBeltBlock.FACING, facing);
        BlockPos innerPos = clicked.relative(in);
        // The end moves outward: the old end block becomes a segment, a copy of it is placed beyond. A direct pair
        // becomes a normal belt with one segment, so both link flags go.
        LowBeltBlockEntity.suppressRunRules(() -> {
            level.setBlock(clicked, belt, 3);
            level.setBlock(next, EndLinks.clear(state), 3);
            if (directPair) {
                KineticBlockEntity.switchToBlockState(level, innerPos, EndLinks.with(innerState, out, false));
            }
        });
        level.playSound(null, clicked, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5F, 1.0F);
        return InteractionResult.SUCCESS;
    }

    private static boolean isBeltOnSide(BlockState state, Direction.Axis axis) {
        return LowBeltBlockEntity.isBeltAlong(state, axis);
    }

    private static int countRun(Level level, BlockPos start, Direction dir, Direction.Axis axis) {
        int count = 0;
        BlockPos pos = start;
        while (count < 128 && level.isLoaded(pos) && LowBeltBlockEntity.isBeltAlong(level.getBlockState(pos), axis)) {
            count++;
            pos = pos.relative(dir);
        }
        return count;
    }

    /** Returns a lang key for the error, or null on success. */
    public static String connect(Level level, BlockPos first, BlockPos second) {
        if (!level.isLoaded(first) || !level.isLoaded(second)) {
            return "message.blightworks.connector_unloaded";
        }
        BlockPos diff = second.subtract(first);
        if (diff.getY() != 0 || (diff.getX() != 0) == (diff.getZ() != 0)) {
            return "message.blightworks.connector_line";
        }
        Direction dir = Direction.getNearest(diff.getX(), 0, diff.getZ());
        int length = Math.abs(diff.getX() + diff.getZ());
        if (length < 1 || length > MAX_LENGTH) {
            return "message.blightworks.connector_length";
        }
        Direction.Axis a = LowBeltBlockEntity.endTravelAxis(level.getBlockState(first));
        Direction.Axis b = LowBeltBlockEntity.endTravelAxis(level.getBlockState(second));
        if (a != dir.getAxis() || b != dir.getAxis()) {
            return "message.blightworks.connector_axis";
        }
        // Create refuses to join two pulleys already turning in opposite directions (it would break the network)
        if (level.getBlockEntity(first) instanceof KineticBlockEntity k1
                && level.getBlockEntity(second) instanceof KineticBlockEntity k2) {
            float s1 = k1.getTheoreticalSpeed();
            float s2 = k2.getTheoreticalSpeed();
            if (s1 != 0 && s2 != 0 && Math.signum(s1) != Math.signum(s2)) {
                return "message.blightworks.connector_speed";
            }
        }
        for (int i = 1; i < length; i++) {
            BlockPos p = first.relative(dir, i);
            if (!level.getBlockState(p).canBeReplaced()) {
                return "message.blightworks.connector_blocked";
            }
        }
        if (length == 1) {
            // two end blocks side by side: a direct belt with no segment, like Create's length-2 belt
            BlockState s1 = level.getBlockState(first);
            BlockState s2 = level.getBlockState(second);
            if (EndLinks.linked(s1, dir) || EndLinks.linked(s2, dir.getOpposite())) {
                return "message.blightworks.connector_blocked";
            }
            KineticBlockEntity.switchToBlockState(level, first, EndLinks.with(s1, dir, true));
            KineticBlockEntity.switchToBlockState(level, second, EndLinks.with(s2, dir.getOpposite(), true));
            return null;
        }
        BlockState belt = ModBlocks.LOW_BELT.get().defaultBlockState().setValue(LowBeltBlock.FACING, dir);
        for (int i = 1; i < length; i++) {
            level.setBlock(first.relative(dir, i), belt, 3);
        }
        return null;
    }

    private static void message(Player player, String key) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key), true);
        }
    }
}
