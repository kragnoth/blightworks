package dev.blightworks.devtest;

import com.almostreliable.summoningrituals.altar.AltarBlockEntity;
import com.almostreliable.summoningrituals.recipe.AltarRecipe;
import dev.blightworks.Blightworks;
import dev.blightworks.spawner.SpawnerBoosts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Every boost's ritual on a real altar: refused without a spawner or at the limit, otherwise takes the items and boosts. */
final class RitualPlaytest {
    static void run(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3)), near = at.offset(2, 0, 0);
        level.setBlockAndUpdate(at, BuiltInRegistries.BLOCK.getValue(Identifier.parse("summoningrituals:altar")).defaultBlockState());
        var altar = (AltarBlockEntity) level.getBlockEntity(at);
        for (String boost : SpawnerBoosts.NAMES) {
            level.setBlockAndUpdate(near, Blocks.AIR.defaultBlockState());
            var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Blightworks.MODID, "spawner/" + boost));
            var recipe = (AltarRecipe) level.recipeAccess().byKey(key).orElseThrow(() -> new IllegalStateException("no ritual " + boost)).value();
            for (var input : recipe.inputs().itemInputs()) {
                var rest = altar.handleItemInsertion(null, new ItemStack(input.ingredient().items().findFirst().orElseThrow(), input.count()), false);
                h.assertTrue(rest.remainder().isEmpty(), boost + " left " + rest.remainder());
            }
            var starter = new ItemStack(recipe.initiator().items().findFirst().orElseThrow());
            altar.handleItemInsertion(null, starter.copy(), false);
            h.assertTrue(altar.getCurrentRecipeInfo() == null, boost + " started without a spawner");
            level.setBlockAndUpdate(near, Blocks.SPAWNER.defaultBlockState());
            if (boost.equals("light")) {
                altar.handleItemInsertion(null, starter.copy(), false);
                h.assertTrue(altar.getCurrentRecipeInfo() == null, "light started on a spawner without a mob");
            }
            Playtests.load(h, near, Blocks.SPAWNER.defaultBlockState(), "{SpawnData:{entity:{id:'minecraft:zombie'}}}");
            if (boost.equals("reset")) {
                altar.handleItemInsertion(null, starter.copy(), false);
                h.assertTrue(altar.getCurrentRecipeInfo() == null, "reset started on a plain spawner");
                SpawnerBoosts.apply(level, near, "speed");
            }
            var before = level.getBlockEntity(near).saveCustomOnly(level.registryAccess());
            altar.handleItemInsertion(null, starter.copy(), false);
            h.assertTrue(altar.getCurrentRecipeInfo() != null, boost + " did not start");
            for (int i = 0; i <= recipe.ticks() + 1; i++) {
                altar.tick(level);
            }
            var after = level.getBlockEntity(near).saveCustomOnly(level.registryAccess());
            h.assertTrue(altar.getCurrentRecipeInfo() == null && !after.equals(before), boost + " changed nothing: " + after);
            Playtests.LOG.info("ritual {} done: {}", boost, after);
        }
        level.setBlockAndUpdate(near, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        h.succeed();
    }
}
