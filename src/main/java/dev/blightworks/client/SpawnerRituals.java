package dev.blightworks.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import dev.blightworks.spawner.SpawnerBoosts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;

/**
 * The rituals a pack gives {@link SpawnerBoosts}, for the guide page: Summoning Rituals recipes called
 * {@code <any namespace>:spawner/<boost>}. Read through their JSON form, so nothing here needs that mod.
 */
public final class SpawnerRituals {
    private static final String TYPE = "summoningrituals:altar";
    private static List<RecipeHolder<?>> received = List.of();

    public record Ritual(Identifier id, String boost, List<ItemStack> starter, List<List<ItemStack>> items) {}

    public static void onRecipes(RecipesReceivedEvent event) {
        received = event.getRecipeMap().values().stream().filter(SpawnerRituals::isBoost).<RecipeHolder<?>>map(r -> r).toList();
    }

    public static boolean isBoost(RecipeHolder<?> recipe) {
        return SpawnerBoosts.ofRitual(recipe.id().identifier()) != null;
    }

    /** In the order of {@link SpawnerBoosts#NAMES}. */
    public static List<Ritual> all(RegistryAccess registries) {
        var ops = registries.createSerializationContext(JsonOps.INSTANCE);
        List<Ritual> rituals = new ArrayList<>();
        for (RecipeHolder<?> holder : received) {
            JsonElement json = Recipe.CODEC.encodeStart(ops, holder.value()).result().orElse(null);
            if (!(json instanceof JsonObject recipe) || !recipe.has("type") || !recipe.get("type").getAsString().equals(TYPE)
                    || !recipe.has("item_inputs") || !recipe.has("initiator")) {
                continue;
            }
            List<List<ItemStack>> items = new ArrayList<>();
            for (JsonElement input : recipe.getAsJsonArray("item_inputs")) {
                JsonObject o = input.getAsJsonObject();
                items.add(stacks(Ingredient.CODEC.parse(ops, o.get("ingredient")).result().orElse(null), o.has("count") ? o.get("count").getAsInt() : 1));
            }
            rituals.add(new Ritual(holder.id().identifier(), SpawnerBoosts.ofRitual(holder.id().identifier()),
                    stacks(Ingredient.CODEC.parse(ops, recipe.get("initiator")).result().orElse(null), 1), items));
        }
        rituals.sort(java.util.Comparator.comparingInt(r -> SpawnerBoosts.NAMES.indexOf(r.boost())));
        return rituals;
    }

    private static List<ItemStack> stacks(Ingredient ingredient, int count) {
        return ingredient == null ? List.of() : ingredient.items().map(item -> new ItemStack(item, count)).toList();
    }

    private SpawnerRituals() {}
}
