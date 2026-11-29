package dev.blightworks.item;

import dev.blightworks.block.loam.LoamConversion;
import dev.blightworks.block.loam.LoamVariantBlock;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Right-click a dirt-type block to turn it into Grave Loam. */
public class WitherbileItem extends Item {
    public WitherbileItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();

        // Witherbile on Slime / Magma / Ender Loam turns the patch (up to 16 blocks) back into Grave Loam.
        if (state.getBlock() instanceof LoamVariantBlock) {
            if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
                return InteractionResult.FAIL;
            }
            if (level instanceof ServerLevel server && LoamConversion.revert(server, pos) > 0) {
                level.playSound(null, pos, SoundEvents.SOUL_SAND_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
                context.getItemInHand().consume(1, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        // Client and server agree: only valid targets report success (no arm-swing on junk).
        if (!state.is(ModTags.GRAVE_LOAM_REPLACEABLE) || state.is(ModBlocks.GRAVE_LOAM.get())) {
            return InteractionResult.PASS;
        }
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL; // adventure mode / spawn protection
        }

        if (!level.isClientSide) {
            ModBlocks.GRAVE_LOAM.get().placeAndBurst((ServerLevel) level, pos);
            level.playSound(null, pos, SoundEvents.SOUL_SAND_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            // consume() is a no-op in creative.
            context.getItemInHand().consume(1, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
