package dev.blightworks.event;

import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Wither Skeleton -> Witherbile, chance read live from config (fixes legacy defect D5). */
public final class WitherbileDrops {
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.getType() != EntityType.WITHER_SKELETON || entity.level().isClientSide) {
            return;
        }
        double percent = BlightConfig.WITHER_SKELETON_DROP_PERCENT.get();
        if (percent <= 0.0D || entity.getRandom().nextDouble() * 100.0D >= percent) {
            return;
        }
        event.getDrops().add(new ItemEntity(entity.level(),
                entity.getX(), entity.getY(), entity.getZ(),
                new ItemStack(ModItems.WITHERBILE.get())));
    }

    private WitherbileDrops() {}
}
