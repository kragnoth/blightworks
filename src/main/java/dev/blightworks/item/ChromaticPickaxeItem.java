package dev.blightworks.item;

import dev.blightworks.registry.ModTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.state.BlockState;

/** A step above netherite. Picks up spawners, trial spawners and vaults whole: see SilkSpawners. */
public class ChromaticPickaxeItem extends Item {
    public static final ToolMaterial MATERIAL = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2600, 11.0F, 4.0F,
            20, ModTags.CHROMATIC_REPAIR);

    public ChromaticPickaxeItem(Properties properties) {
        super(properties);
    }

    public static Properties properties() {
        return new Properties().pickaxe(MATERIAL, 1.0F, -2.8F).fireResistant().rarity(Rarity.RARE);
    }

    /** No tool counts for trial spawners and vaults in the game, so they would take over a minute. */
    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(ModTags.MOVABLE_SPAWNERS) ? 30.0F : super.getDestroySpeed(stack, state);
    }
}
