package dev.blightworks.block.glass;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/**
 * Blackout Glass set: see-through, blocks light like a solid block, blast-proof and wither/dragon immune like every
 * Blightworks block (resistance in ModBlocks, immunity via the minecraft:wither_immune / dragon_immune tags).
 *
 * <p>The set type says "cannot be opened by hand" on purpose: vanilla reads that flag as "wooden door", which is
 * what lets zombies break a door on Hard, villagers walk through it and wind charges blow it open. The door and
 * trapdoor override their own right-click to open by hand anyway, so players get wooden-door behaviour while mobs
 * treat it like an iron door. Redstone opens them as usual.
 */
public final class BlackoutGlass {
    public static final BlockSetType SET = BlockSetType.register(new BlockSetType(
            "blightworks_blackout_glass",
            false, // see class doc: players open it through the overrides, mobs and wind charges cannot
            false,
            false,
            BlockSetType.PressurePlateSensitivity.MOBS,
            SoundType.GLASS,
            SoundEvents.IRON_DOOR_CLOSE,
            SoundEvents.IRON_DOOR_OPEN,
            SoundEvents.IRON_TRAPDOOR_CLOSE,
            SoundEvents.IRON_TRAPDOOR_OPEN,
            SoundEvents.STONE_PRESSURE_PLATE_CLICK_OFF,
            SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON,
            SoundEvents.STONE_BUTTON_CLICK_OFF,
            SoundEvents.STONE_BUTTON_CLICK_ON));

    private BlackoutGlass() {}
}
