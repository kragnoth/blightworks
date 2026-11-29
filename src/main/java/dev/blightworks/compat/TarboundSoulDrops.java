package dev.blightworks.compat;

import dev.blightworks.blight.BlightService;
import dev.blightworks.config.BlightConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Tarbound compat (registered only when Tarbound is loaded): blighted mobs sometimes drop a Weakened Soul.
 * Runs at normal priority, so the Grinder Head (LOW) stores the soul with the rest of the loot.
 */
public final class TarboundSoulDrops {
    private static final ResourceLocation WEAKENED_SOUL = ResourceLocation.fromNamespaceAndPath("tarbound", "weakened_soul");

    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide || !BlightService.isBlighted(mob)) {
            return;
        }
        double percent = BlightConfig.WEAKENED_SOUL_DROP_PERCENT.get();
        if (percent <= 0.0D || mob.getRandom().nextDouble() * 100.0D >= percent) {
            return;
        }
        Item soul = BuiltInRegistries.ITEM.get(WEAKENED_SOUL);
        if (soul == Items.AIR) {
            return;
        }
        event.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(soul)));
    }

    private TarboundSoulDrops() {}
}
