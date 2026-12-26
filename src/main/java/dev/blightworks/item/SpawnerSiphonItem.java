package dev.blightworks.item;

import dev.blightworks.spawner.SilkSpawners;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;

/**
 * Draws the mob out of a spawner or trial spawner as its spawn egg. A plain pig spawner stays behind, also of a trial
 * spawner: one that asked for pigs would hand out trial keys for nothing.
 */
public class SpawnerSiphonItem extends Item {
    public SpawnerSiphonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof SpawnerBlockEntity) && !(be instanceof TrialSpawnerBlockEntity)) {
            return InteractionResult.PASS;
        }
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        EntityType<?> mob = SilkSpawners.mob(be, server).orElse(null);
        var egg = mob == null || mob == EntityType.PIG ? null : SpawnEggItem.byId(mob).orElse(null);
        if (egg == null) {
            if (player != null) {
                player.sendOverlayMessage(mob == null || mob == EntityType.PIG
                        ? Component.translatable("blightworks.siphon.empty")
                        : Component.translatable("blightworks.siphon.no_egg", mob.getDescription()));
            }
            return InteractionResult.FAIL;
        }
        // through air, so the old settings go with the old block entity
        server.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
        server.setBlockAndUpdate(pos, Blocks.SPAWNER.defaultBlockState());
        if (server.getBlockEntity(pos) instanceof SpawnerBlockEntity plain) {
            plain.setEntityId(EntityType.PIG, server.getRandom());
            plain.setChanged();
            server.sendBlockUpdated(pos, plain.getBlockState(), plain.getBlockState(), Block.UPDATE_ALL);
        }
        ItemStack stack = new ItemStack(egg);
        if (player == null || !player.getInventory().add(stack)) {
            Block.popResource(server, pos.relative(context.getClickedFace()), stack);
        }
        server.playSound(null, pos, SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.BLOCKS, 1.0F, 0.7F);
        server.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 20, 0.4D, 0.4D, 0.4D, 0.03D);
        if (player instanceof net.minecraft.server.level.ServerPlayer served) {
            dev.blightworks.registry.ModTriggers.award(served, "siphoned");
        }
        if (player != null) {
            player.getCooldowns().addCooldown(context.getItemInHand(), 20);
        }
        return InteractionResult.SUCCESS;
    }
}
