package dev.blightworks.block.grinder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.contraption.storage.item.WrapperMountedItemStorage;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.foundation.codec.CreateCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jspecify.annotations.Nullable;

/**
 * A Grinder Head's storage while it rides a contraption. Like the placed head's: only its own kills go in (the rest of
 * the contraption can't put items there), Portable Storage Interfaces and the like can take them out, and sneaking and
 * right-clicking with an empty hand takes everything.
 */
public class GrinderMountedStorage extends WrapperMountedItemStorage<ItemStackHandler> {
    private int kills;

    GrinderMountedStorage(ItemStackHandler items, int kills) {
        super(GrinderContraptionSupport.STORAGE.get(), items);
        this.kills = kills;
    }

    public int kills() {
        return kills;
    }

    void addKills(int more) {
        kills += more;
    }

    /** Puts a kill drop in; returns what did not fit. */
    ItemStack store(ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(wrapped, stack, false);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return stack;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public void unmount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be) {
        if (be instanceof GrinderHeadBlockEntity head) {
            head.unmount(wrapped, kills);
        }
    }

    @Override
    public boolean handleInteraction(ServerPlayer player, Contraption contraption, StructureBlockInfo info) {
        if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) {
            return false;
        }
        boolean any = false;
        for (int slot = 0; slot < wrapped.getSlots(); slot++) {
            ItemStack stack = wrapped.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                any = true;
                wrapped.setStackInSlot(slot, ItemStack.EMPTY);
                player.getInventory().placeItemBackInInventory(stack);
            }
        }
        if (any) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                    1.0F + player.getRandom().nextFloat());
        }
        return true;
    }

    public static class Type extends MountedItemStorageType<GrinderMountedStorage> {
        private static final MapCodec<GrinderMountedStorage> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                CreateCodecs.ITEM_STACK_HANDLER.fieldOf("value").forGetter(s -> s.wrapped),
                Codec.INT.optionalFieldOf("kills", 0).forGetter(s -> s.kills)).apply(i, GrinderMountedStorage::new));

        public Type() {
            super(CODEC);
        }

        @Override
        public @Nullable GrinderMountedStorage mount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be) {
            return be instanceof GrinderHeadBlockEntity head ? head.mount() : null;
        }
    }
}
