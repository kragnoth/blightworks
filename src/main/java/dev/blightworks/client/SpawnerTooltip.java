package dev.blightworks.client;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** What a picked up spawner is set to. Missing values are the game's defaults. */
public final class SpawnerTooltip {
    public static void onTooltip(ItemTooltipEvent event) {
        var data = event.getItemStack().is(Items.SPAWNER) ? event.getItemStack().get(DataComponents.BLOCK_ENTITY_DATA) : null;
        if (data == null) {
            return;
        }
        var tag = data.getUnsafe();
        event.getToolTip().add(Math.min(1, event.getToolTip().size()), Component.translatable("blightworks.spawner.stats",
                tag.getIntOr("SpawnCount", 4), tag.getIntOr("MinSpawnDelay", 200) / 20, tag.getIntOr("MaxSpawnDelay", 800) / 20)
                .withStyle(ChatFormatting.GRAY));
        event.getToolTip().add(Math.min(2, event.getToolTip().size()), Component.translatable(
                tag.getIntOr("RequiredPlayerRange", 16) < 0 ? "blightworks.spawner.limits_always" : "blightworks.spawner.limits",
                tag.getIntOr("RequiredPlayerRange", 16), tag.getIntOr("MaxNearbyEntities", 6)).withStyle(ChatFormatting.GRAY));
        int line = 3;
        if (dev.blightworks.spawner.SpawnerBoosts.ignoresLight(tag)) {
            event.getToolTip().add(Math.min(line++, event.getToolTip().size()), boost("light"));
        }
        for (String mark : dev.blightworks.spawner.SpawnerBoosts.marks(tag)) {
            event.getToolTip().add(Math.min(line++, event.getToolTip().size()), boost(mark));
        }
    }

    private static Component boost(String name) {
        return Component.translatable("blightworks.spawner.boost." + name).withStyle(ChatFormatting.AQUA);
    }

    private SpawnerTooltip() {}
}
