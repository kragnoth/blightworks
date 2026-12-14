package dev.blightworks.block.glass;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;

/** Blackout Glass Trapdoor: blocks light while closed; opens by hand like a wooden trapdoor. */
public class BlackoutTrapDoorBlock extends TrapDoorBlock {
    public BlackoutTrapDoorBlock(Properties properties) {
        super(BlackoutGlass.SET, properties);
    }

    /** Same as vanilla's private toggle, without the "can open by hand" check (see BlackoutGlass). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        BlockState next = state.cycle(OPEN);
        level.setBlock(pos, next, 2);
        if (next.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        playSound(player, level, pos, next.getValue(OPEN));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected int getLightDampening(BlockState state) {
        return state.getValue(OPEN) ? 0 : LightEngine.MAX_LEVEL;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return state.getValue(OPEN) && !state.getValue(WATERLOGGED);
    }
}
