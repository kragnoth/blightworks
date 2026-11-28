package dev.blightworks.item;

import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowBeltBlockEntity;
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

/**
 * Two-click belt connector (Stage 6b). Click a Low Shaft / Low Shaft with Gear, then another one on the same
 * horizontal line along the belt travel axis; the blocks between must be replaceable. Fills the gap with
 * {@link LowBeltBlock} segments facing from the first click to the second. Sneak-use clears the first click.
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

        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.contains(KEY)) {
            tag.putLong(KEY, clicked.asLong());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            message(player, "message.blightworks.connector_first");
            return InteractionResult.SUCCESS;
        }

        BlockPos first = BlockPos.of(tag.getLong(KEY));
        stack.remove(DataComponents.CUSTOM_DATA);
        String error = connect(level, first, clicked);
        if (error != null) {
            message(player, error);
            return InteractionResult.FAIL;
        }
        level.playSound(null, clicked, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5F, 1.0F);
        if (player != null && !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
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
        if (length < 2 || length > MAX_LENGTH) {
            return "message.blightworks.connector_length";
        }
        Direction.Axis a = LowBeltBlockEntity.endTravelAxis(level.getBlockState(first));
        Direction.Axis b = LowBeltBlockEntity.endTravelAxis(level.getBlockState(second));
        if (a != dir.getAxis() || b != dir.getAxis()) {
            return "message.blightworks.connector_axis";
        }
        for (int i = 1; i < length; i++) {
            BlockPos p = first.relative(dir, i);
            if (!level.getBlockState(p).canBeReplaced()) {
                return "message.blightworks.connector_blocked";
            }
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
