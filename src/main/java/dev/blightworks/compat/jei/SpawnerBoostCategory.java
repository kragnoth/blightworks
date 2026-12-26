package dev.blightworks.compat.jei;

import dev.blightworks.Blightworks;
import dev.blightworks.client.SpawnerRituals.Ritual;
import dev.blightworks.spawner.SpawnerBoosts;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * One spawner boost: the items around the altar, soul light running over to the spawner, and what the boost does.
 * Boosts that can be repeated step through their levels, one a second.
 */
class SpawnerBoostCategory extends AbstractRecipeCategory<Ritual> {
    static final IRecipeType<Ritual> TYPE = IRecipeType.create(
            Identifier.fromNamespaceAndPath(Blightworks.MODID, "spawner_boosts"), Ritual.class);

    private static final int WIDTH = 170, HEIGHT = 122;
    private static final int SCENE_TOP = 18, SCENE_BOTTOM = 76, ALTAR_X = 68, SPAWNER_X = 136, MIDDLE_Y = 47;
    private static final int BRASS = 0xFFC48E3E, BRASS_DARK = 0xFF6B4622, BRASS_LIGHT = 0xFFF0C86E;
    private static final int TITLE = 0xFFF2B5D4, TEXT = 0xFFC9BCD8, VALUE = 0xFF9FF0EA, DIM = 0xFF7F7193;

    private final ItemStack altar;
    private final ItemStack spawner = new ItemStack(Items.SPAWNER);

    SpawnerBoostCategory(IDrawable icon, ItemStack altar) {
        super(TYPE, Component.translatable("blightworks.jei.spawner_boosts"), icon, WIDTH, HEIGHT);
        this.altar = altar;
    }

    @Override
    public Identifier getIdentifier(Ritual ritual) {
        return ritual.id();
    }

    @Override
    public List<Identifier> getSourceRecipeIds(Ritual ritual) {
        return List.of(ritual.id());
    }

    /** Item slots stand in a column left of the altar; the starter hangs above it. */
    private static int itemY(int index, int count) {
        return MIDDLE_Y - 8 + Math.round((index - (count - 1) / 2.0F) * 19);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Ritual ritual, IFocusGroup focuses) {
        for (int i = 0; i < ritual.items().size(); i++) {
            builder.addInputSlot(12, itemY(i, ritual.items().size())).addItemStacks(ritual.items().get(i));
        }
        builder.addInputSlot(ALTAR_X - 8, SCENE_TOP + 3).addItemStacks(ritual.starter()).addRichTooltipCallback((slot, tooltip) ->
                tooltip.add(Component.translatable("blightworks.jei.boost.last").withStyle(net.minecraft.ChatFormatting.GOLD)));
        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).add(spawner);
    }

    @Override
    public void draw(Ritual ritual, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        float time = Util.getMillis() / 1000.0F;
        String key = "blightworks.jei.boost." + ritual.boost();
        g.fillGradient(0, 0, WIDTH, HEIGHT, 0xFF33254A, 0xFF150F1E);
        g.fillGradient(3, SCENE_TOP - 2, WIDTH - 3, SCENE_BOTTOM, 0xFF1C1429, 0xFF271B3A);
        frame(g);

        shadowed(g, font, Component.translatable(key + ".name").getVisualOrderText(), 5, TITLE);

        // floor under the two blocks
        g.fillGradient(3, SCENE_BOTTOM - 13, WIDTH - 3, SCENE_BOTTOM, 0xFF3A2D52, 0xFF241A35);
        g.fill(3, SCENE_BOTTOM - 13, WIDTH - 3, SCENE_BOTTOM - 12, 0xFF54427A);

        int count = ritual.items().size();
        for (int i = 0; i < count; i++) {
            slot(g, 12, itemY(i, count));
            motes(g, 31, itemY(i, count) + 8, ALTAR_X - 15, MIDDLE_Y + 4, time * 0.55F + i * 0.31F, 3, 0xF2B5D4);
        }
        slot(g, ALTAR_X - 8, SCENE_TOP + 3);
        big(g, altar, ALTAR_X, MIDDLE_Y + 9, 1.9F);
        motes(g, ALTAR_X + 16, MIDDLE_Y + 6, SPAWNER_X - 17, MIDDLE_Y + 4, time * 0.5F, 6, 0x7FE8E4);
        for (int r = 24; r > 0; r -= 3) { // soul light behind the spawner, breathing slowly
            int alpha = (int) (9 + 4 * Mth.sin(time * 1.5F));
            g.fill(SPAWNER_X - r, MIDDLE_Y + 5 - r * 2 / 3, SPAWNER_X + r, MIDDLE_Y + 5 + r * 2 / 3, alpha << 24 | 0x59D8D4);
            g.fill(SPAWNER_X - r * 2 / 3, MIDDLE_Y + 5 - r, SPAWNER_X + r * 2 / 3, MIDDLE_Y + 5 + r, alpha << 24 | 0x59D8D4);
        }
        big(g, spawner, SPAWNER_X, MIDDLE_Y + 5 + Math.round(Mth.sin(time * 2.0F)), 2.1F);
        for (int i = 0; i < 7; i++) { // soul light rising off the spawner
            float life = (time * 0.4F + i / 7.0F) % 1.0F;
            int x = SPAWNER_X - 15 + (i * 37 % 31);
            dot(g, x + Mth.sin(time * 3 + i), MIDDLE_Y + 16 - life * 40, life < 0.6F ? 2 : 1, 0x7FE8E4, Mth.sin(life * Mth.PI) * 0.8F);
        }
        Component near = Component.translatable("blightworks.jei.boost.near");
        small(g, font, near, (ALTAR_X + SPAWNER_X) / 2.0F, SCENE_BOTTOM - 8, 0xFFAE9FCB);

        // what it does, then the numbers
        int y = SCENE_BOTTOM + 4;
        for (FormattedCharSequence line : font.split(Component.translatable(key + ".text"), WIDTH - 14)) {
            g.text(font, line, (WIDTH - font.width(line)) / 2, y, TEXT, false);
            y += 9;
        }
        List<CompoundTag> steps = SpawnerBoosts.steps(ritual.boost());
        if (steps.size() <= 2) {
            return;
        }
        int level = (int) (time % (steps.size() + 1)); // a second longer on the last one
        level = Math.min(level, steps.size() - 1);
        shadowed(g, font, value(ritual.boost(), steps.get(level)).getVisualOrderText(), HEIGHT - 24, level == 0 ? DIM : VALUE);
        int pips = steps.size() - 1, left = WIDTH / 2 - (pips * 11 - 3) / 2;
        for (int i = 0; i < pips; i++) {
            int x = left + i * 11;
            g.fill(x, HEIGHT - 12, x + 8, HEIGHT - 7, BRASS_DARK);
            g.fillGradient(x + 1, HEIGHT - 11, x + 7, HEIGHT - 8, i < level ? 0xFFC8FFFA : 0xFF2A1F38, i < level ? 0xFF4BC4C0 : 0xFF1C1429);
        }
    }

    /** The changed setting in words. */
    private static Component value(String boost, CompoundTag tag) {
        String key = "blightworks.jei.boost." + boost + ".value";
        return switch (boost) {
            case "speed" -> Component.translatable(key, seconds(tag.getIntOr("MinSpawnDelay", 200)), seconds(tag.getIntOr("MaxSpawnDelay", 800)));
            case "count" -> Component.translatable(key, tag.getIntOr("SpawnCount", 4));
            case "crowd" -> Component.translatable(key, tag.getIntOr("MaxNearbyEntities", 6));
            case "spread", "focus" -> Component.translatable(key, tag.getIntOr("SpawnRange", 4));
            case "range" -> Component.translatable(key, tag.getIntOr("RequiredPlayerRange", 16));
            default -> Component.empty();
        };
    }

    private static String seconds(int ticks) {
        float s = Math.round(ticks / 2.0F) / 10.0F;
        return s == (int) s ? String.valueOf((int) s) : String.valueOf(s);
    }

    private static void frame(GuiGraphicsExtractor g) {
        g.outline(0, 0, WIDTH, HEIGHT, BRASS_DARK);
        g.outline(1, 1, WIDTH - 2, HEIGHT - 2, BRASS);
        g.fill(2, SCENE_TOP - 3, WIDTH - 2, SCENE_TOP - 2, BRASS_DARK);
        g.fill(2, SCENE_BOTTOM, WIDTH - 2, SCENE_BOTTOM + 1, BRASS_DARK);
        for (int x : new int[] {0, WIDTH - 5}) {
            for (int y : new int[] {0, HEIGHT - 5}) {
                g.fill(x, y, x + 5, y + 5, BRASS_DARK);
                g.fill(x + 1, y + 1, x + 4, y + 4, BRASS);
                g.fill(x + 1, y + 1, x + 3, y + 2, BRASS_LIGHT);
            }
        }
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, BRASS_DARK);
        g.fillGradient(x, y, x + 16, y + 16, 0xFF120C1A, 0xFF20172E);
    }

    /** An item drawn around a middle point. */
    private static void big(GuiGraphicsExtractor g, ItemStack stack, float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.fakeItem(stack, -8, -8);
        g.pose().popMatrix();
    }

    /** Points of light drifting from one place to another. */
    private static void motes(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float time, int count, int rgb) {
        for (int i = 0; i < count; i++) {
            float t = (time + (float) i / count) % 1.0F;
            float arc = Mth.sin(t * Mth.PI);
            dot(g, Mth.lerp(t, x0, x1), Mth.lerp(t, y0, y1) - arc * 5, i % 2 == 0 ? 2 : 1, rgb, arc * 0.9F);
        }
    }

    private static void dot(GuiGraphicsExtractor g, float x, float y, int size, int rgb, float alpha) {
        g.fill((int) x, (int) y, (int) x + size, (int) y + size, Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb);
    }

    private static void shadowed(GuiGraphicsExtractor g, Font font, FormattedCharSequence line, int y, int colour) {
        g.text(font, line, (WIDTH - font.width(line)) / 2, y, colour, true);
    }

    private static void small(GuiGraphicsExtractor g, Font font, Component text, float x, float y, int colour) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(0.75F, 0.75F);
        g.text(font, text, -font.width(text) / 2, 0, colour, false);
        g.pose().popMatrix();
    }
}
