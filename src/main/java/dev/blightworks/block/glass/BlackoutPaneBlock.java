package dev.blightworks.block.glass;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/** Blackout Glass Pane: a glass pane that blocks light like its full block. */
public class BlackoutPaneBlock extends IronBarsBlock {
    public BlackoutPaneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected int getLightDampening(BlockState state) {
        return LightEngine.MAX_LEVEL;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return false;
    }
}
