package dev.blightworks.compat.jei;

import dev.blightworks.Blightworks;
import dev.blightworks.block.loam.LoamConversion;
import dev.blightworks.client.SpawnerRituals;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModItems;
import dev.blightworks.registry.ModTags;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/** JEI pages: how each loam is made, and what it spawns. Only loaded with JEI (found by the annotation). */
@JeiPlugin
public class BlightworksJei implements IModPlugin {
    /** Slots on the left (each a choice of items), slots on the right, a line of text below. */
    public record Page(Identifier id, List<List<ItemStack>> inputs, List<ItemStack> outputs, Component text) {}

    public static final IRecipeType<Page> MAKING = IRecipeType.create(id("making_loam"), Page.class);
    public static final IRecipeType<Page> SPAWNS = IRecipeType.create(id("loam_spawns"), Page.class);

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Blightworks.MODID, path);
    }

    @Override
    public Identifier getPluginUid() {
        return id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new Category(MAKING, "blightworks.jei.making_loam", gui.createDrawableItemLike(ModItems.WITHERBILE.get()), 2),
                new Category(SPAWNS, "blightworks.jei.loam_spawns", gui.createDrawableItemLike(ModItems.GRAVE_LOAM.get()), 1),
                new SpawnerBoostCategory(gui.createDrawableItemLike(Items.SPAWNER), new ItemStack(altar())));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(MAKING, making());
        registration.addRecipes(SPAWNS, spawns());
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level != null) {
            registration.addRecipes(SpawnerBoostCategory.TYPE, SpawnerRituals.all(level.registryAccess()));
        }
    }

    /** Summoning Rituals' altar, or air without that mod (there are no pages then). */
    private static Item altar() {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("summoningrituals", "altar"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (altar() != Items.AIR) {
            registration.addCraftingStation(SpawnerBoostCategory.TYPE, altar(), Items.SPAWNER);
        }
    }

    /** The boosts have their own page: take them off the altar's general one. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        IRecipeManager recipes = runtime.getRecipeManager();
        recipes.getRecipeType(Identifier.fromNamespaceAndPath("summoningrituals", "altar")).ifPresent(type -> hideBoosts(recipes, type));
    }

    private static <T> void hideBoosts(IRecipeManager recipes, IRecipeType<T> type) {
        List<T> boosts = recipes.createRecipeLookup(type).get()
                .filter(r -> r instanceof RecipeHolder<?> holder && SpawnerRituals.isBoost(holder)).toList();
        if (!boosts.isEmpty()) {
            recipes.hideRecipes(type, boosts);
        }
    }

    private static List<Page> making() {
        Block grave = ModBlocks.GRAVE_LOAM.get();
        List<Block> variants = List.copyOf(LoamConversion.conversions().values());
        List<Page> pages = new ArrayList<>();
        List<ItemStack> soils = new ArrayList<>();
        BuiltInRegistries.BLOCK.getTagOrEmpty(ModTags.GRAVE_LOAM_REPLACEABLE).forEach(holder -> {
            Item item = holder.value().asItem();
            if (item != Items.AIR && holder.value() != grave && !variants.contains(holder.value())) {
                soils.add(new ItemStack(item));
            }
        });
        pages.add(new Page(id("making/grave_loam"), List.of(soils, stacks(ModItems.WITHERBILE.get())), stacks(grave),
                text("making.grave_loam")));
        LoamConversion.conversions().forEach((item, loam) -> pages.add(new Page(
                id("making/" + BuiltInRegistries.BLOCK.getKey(loam).getPath()),
                List.of(Stream.concat(Stream.of(grave), variants.stream().filter(b -> b != loam)).map(ItemStack::new).toList(),
                        stacks(item)), stacks(loam), text("making.variant", LoamConversion.MAX_BLOCKS))));
        pages.add(new Page(id("making/revert"), List.of(stacks(variants.toArray(Block[]::new)),
                stacks(ModItems.WITHERBILE.get())), stacks(grave), text("making.revert", LoamConversion.MAX_BLOCKS)));
        return pages;
    }

    /** The biome's own monsters aren't known on the client; the Blight Lens lists them for a given block. */
    private static List<Page> spawns() {
        return List.of(spawn(ModBlocks.GRAVE_LOAM.get()),
                spawn(ModBlocks.SLIME_LOAM.get(), Items.SLIME_SPAWN_EGG),
                spawn(ModBlocks.MAGMA_LOAM.get(), Items.MAGMA_CUBE_SPAWN_EGG),
                spawn(ModBlocks.ENDER_LOAM.get(), Items.ENDERMAN_SPAWN_EGG),
                spawn(ModBlocks.FROZEN_LOAM.get(), Items.STRAY_SPAWN_EGG),
                spawn(ModBlocks.DROWNED_LOAM.get(), Items.DROWNED_SPAWN_EGG));
    }

    private static Page spawn(Block loam, ItemLike... eggs) {
        String name = BuiltInRegistries.BLOCK.getKey(loam).getPath();
        return new Page(id("spawns/" + name), List.of(stacks(loam)), stacks(eggs), text("spawns." + name));
    }

    private static List<ItemStack> stacks(ItemLike... items) {
        return Stream.of(items).map(ItemStack::new).toList();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("blightworks.jei." + key, args);
    }

    private static class Category extends AbstractRecipeCategory<Page> {
        private static final int WIDTH = 160;
        private static final int SLOT = 20;
        private final int inputs;

        Category(IRecipeType<Page> type, String title, IDrawable icon, int inputs) {
            super(type, Component.translatable(title), icon, WIDTH, 72);
            this.inputs = inputs;
        }

        @Override
        public Identifier getIdentifier(Page page) {
            return page.id();
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Page page, IFocusGroup focuses) {
            for (int i = 0; i < page.inputs().size(); i++) {
                builder.addInputSlot(1 + i * SLOT, 3).setStandardSlotBackground().addItemStacks(page.inputs().get(i));
            }
            for (int i = 0; i < page.outputs().size(); i++) {
                builder.addOutputSlot(inputs * SLOT + 36 + i * SLOT, 3).setStandardSlotBackground().add(page.outputs().get(i));
            }
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, Page page, IFocusGroup focuses) {
            if (!page.outputs().isEmpty()) {
                builder.addRecipeArrow().setPosition(inputs * SLOT + 5, 3);
            }
            builder.addText(page.text(), WIDTH, 46).setPosition(0, 25).setColor(0xFF404040);
        }
    }
}
