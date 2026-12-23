package dev.blightworks.block.grinder;

import com.simibubi.create.content.logistics.filter.AttributeFilterItem;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.content.logistics.filter.ListFilterItem;
import dev.blightworks.blight.BlightService;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;

/**
 * Reads a Create filter slot as a choice of mobs, for the Grinder Head. No filter: every mob.
 * <ul>
 * <li>Spawn egg: that mob.</li>
 * <li>Named Name Tag (the survival way): a mob type ("Zombie", "wither skeleton", "minecraft:zombie"), a mob's own
 * name ("Bessie"), or "blighted" for every blighted mob.</li>
 * <li>Create's List Filter holding those, as an allow or a deny list.</li>
 * <li>Create's Attribute Filter: tested on the mob's spawn egg (its mod, say).</li>
 * </ul>
 */
public final class MobFilter {
    private MobFilter() {}

    /** Which items the slot takes. */
    public static boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof SpawnEggItem || stack.getItem() instanceof ListFilterItem
                || stack.getItem() instanceof AttributeFilterItem
                || stack.is(Items.NAME_TAG) && stack.has(DataComponents.CUSTOM_NAME);
    }

    public static boolean allows(FilterItemStack filter, LivingEntity target) {
        if (filter.isEmpty()) {
            return true;
        }
        if (filter instanceof FilterItemStack.ListFilterItemStack list) {
            for (FilterItemStack entry : list.containedItems) {
                if (allows(entry, target)) {
                    return !list.isBlacklist;
                }
            }
            return list.isBlacklist;
        }
        ItemStack item = filter.item();
        if (item.is(Items.NAME_TAG)) {
            return named(item.getHoverName().getString(), target);
        }
        if (item.getItem() instanceof SpawnEggItem) {
            return SpawnEggItem.spawnsEntity(item, target.getType());
        }
        return SpawnEggItem.byId(target.getType())
                .map(egg -> filter.test(target.level(), new ItemStack(egg)))
                .orElse(false);
    }

    private static boolean named(String name, LivingEntity target) {
        String wanted = name.strip();
        if (wanted.equalsIgnoreCase(target.getName().getString())) {
            return true;
        }
        if (wanted.equalsIgnoreCase("blighted")) {
            return target instanceof Mob mob && BlightService.isBlighted(mob);
        }
        Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        String id = wanted.toLowerCase(Locale.ROOT).replace(' ', '_');
        return id.equals(type.getPath()) || id.equals(type.toString());
    }
}
