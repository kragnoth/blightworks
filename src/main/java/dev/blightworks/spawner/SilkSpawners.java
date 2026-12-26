package dev.blightworks.spawner;

import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModItems;
import dev.blightworks.registry.ModTags;
import dev.blightworks.registry.ModTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrialSpawnerBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.Optional;

/**
 * Silk Touch picks up monster spawners with everything they are set to: the mob, spawn potentials, delays, counts and
 * ranges. The Chromatic Pickaxe does it without the enchantment, and is the only tool that picks up trial spawners and
 * vaults. Placing one puts it all back; the game alone only lets operators place spawners with that kind of data.
 */
public final class SilkSpawners {
    /** What a trial spawner remembers of the fight going on; it starts over where it is put down. */
    private static final String[] FIGHT = {"registered_players", "current_mobs", "next_mob_spawns_at", "total_mobs_spawned", "ejecting_loot_table"};

    public static void onDrops(BlockDropsEvent event) {
        BlockEntity be = event.getBlockEntity();
        if (be == null || !event.getState().is(ModTags.MOVABLE_SPAWNERS) || !BlightConfig.SILK_SPAWNERS.get()) {
            return;
        }
        ServerLevel level = event.getLevel();
        if (!event.getTool().is(ModItems.CHROMATIC_PICKAXE.get())) {
            var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
            if (!event.getState().is(Blocks.SPAWNER) || event.getTool().getEnchantmentLevel(silk) <= 0) {
                return;
            }
        }
        event.getDrops().removeIf(e -> e.getItem().is(event.getState().getBlock().asItem())); // another mod's empty one
        event.setDroppedExperience(0); // or placing and mining one again would be an experience farm
        ItemEntity drop = new ItemEntity(level, event.getPos().getX() + 0.5, event.getPos().getY() + 0.5,
                event.getPos().getZ() + 0.5, pickUp(be, level));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
        if (event.getBreaker() instanceof net.minecraft.server.level.ServerPlayer player) {
            ModTriggers.award(player, event.getState().is(Blocks.SPAWNER) ? "spawner_moved" : "trial_moved");
        }
    }

    /** The block as an item with its data, named after its mob. */
    public static ItemStack pickUp(BlockEntity be, ServerLevel level) {
        BlockState state = be.getBlockState();
        ItemStack stack = new ItemStack(state.getBlock());
        CompoundTag data = be.saveCustomOnly(level.registryAccess());
        if (state.getBlock() instanceof TrialSpawnerBlock) {
            // beaten ones keep their cooldown, or moving one would skip it
            boolean beaten = switch (state.getValue(TrialSpawnerBlock.STATE)) {
                case WAITING_FOR_REWARD_EJECTION, EJECTING_REWARD, COOLDOWN -> true;
                default -> false;
            };
            for (String key : FIGHT) {
                data.remove(key);
            }
            if (!beaten) {
                data.remove("cooldown_ends_at");
            }
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY
                    .with(TrialSpawnerBlock.OMINOUS, state)
                    .with(TrialSpawnerBlock.STATE, beaten ? TrialSpawnerState.COOLDOWN : TrialSpawnerState.INACTIVE));
        } else if (state.getBlock() instanceof VaultBlock) {
            // the data also lists who has opened it: nobody gets a second go by moving it
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY
                    .with(VaultBlock.OMINOUS, state).with(VaultBlock.STATE, state));
        }
        stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(be.getType(), data));
        mob(be, level).ifPresent(type -> stack.set(DataComponents.ITEM_NAME, Component.translatable(
                state.is(Blocks.SPAWNER) ? "block.blightworks.mob_spawner" : "block.blightworks.mob_trial_spawner", type.getDescription())));
        return stack;
    }

    /** What this spawner or trial spawner makes; empty for blank ones and other blocks. */
    public static Optional<EntityType<?>> mob(BlockEntity be, ServerLevel level) {
        CompoundTag data = be.saveCustomOnly(level.registryAccess());
        Optional<EntityType<?>> now = mob(data.getCompoundOrEmpty(be instanceof TrialSpawnerBlockEntity ? "spawn_data" : "SpawnData"));
        if (now.isEmpty() && be instanceof TrialSpawnerBlockEntity trial) {
            // nobody has been near it yet
            return trial.getTrialSpawner().activeConfig().spawnPotentialsDefinition().unwrap().stream()
                    .flatMap(w -> type(w.value().getEntityToSpawn()).stream()).findFirst();
        }
        return now;
    }

    private static Optional<EntityType<?>> mob(CompoundTag spawnData) {
        return spawnData.getCompound("entity").flatMap(SilkSpawners::type);
    }

    private static Optional<EntityType<?>> type(CompoundTag entity) {
        return entity.getString("id").map(Identifier::tryParse).flatMap(BuiltInRegistries.ENTITY_TYPE::getOptional);
    }

    /** NeoForge restores the used item for this event, so the hand still holds the spawner that was placed. */
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!event.getPlacedBlock().is(ModTags.MOVABLE_SPAWNERS) || !(event.getEntity() instanceof Player player)
                || !(event.getLevel() instanceof ServerLevel level) || !BlightConfig.SILK_SPAWNERS.get()) {
            return;
        }
        if (player.hasInfiniteMaterials()) {
            return; // creative clients can make up any data; the game's own operator check decides there
        }
        Item item = event.getPlacedBlock().getBlock().asItem();
        ItemStack held = player.getMainHandItem().is(item) ? player.getMainHandItem() : player.getOffhandItem();
        var data = held.is(item) ? held.get(DataComponents.BLOCK_ENTITY_DATA) : null;
        BlockEntity be = level.getBlockEntity(event.getPos());
        if (data == null || be == null || data.type() != be.getType()) {
            return;
        }
        data.loadInto(be, level.registryAccess());
        be.setChanged();
        level.sendBlockUpdated(event.getPos(), event.getPlacedBlock(), event.getPlacedBlock(), Block.UPDATE_ALL);
    }

    private SilkSpawners() {}
}
