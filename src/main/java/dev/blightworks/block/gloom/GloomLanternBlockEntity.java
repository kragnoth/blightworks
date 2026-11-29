package dev.blightworks.block.gloom;

import dev.blightworks.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only registers its lantern with {@link Gloom} while loaded (setRemoved also runs when the chunk unloads). */
public class GloomLanternBlockEntity extends BlockEntity {
    public GloomLanternBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GLOOM_LANTERN.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            Gloom.add(server, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server) {
            Gloom.remove(server, worldPosition);
        }
    }
}
