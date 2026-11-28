package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import dev.blightworks.item.WitherbileItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Blightworks.MODID);

    public static final DeferredItem<WitherbileItem> WITHERBILE = ITEMS.registerItem(
            "witherbile", WitherbileItem::new, new Item.Properties().stacksTo(16));

    public static final DeferredItem<BlockItem> GRAVE_LOAM = ITEMS.registerSimpleBlockItem(
            ModBlocks.GRAVE_LOAM, new Item.Properties());
    public static final DeferredItem<BlockItem> COGTREAD_BELT = ITEMS.registerSimpleBlockItem(
            ModBlocks.COGTREAD_BELT, new Item.Properties());

    private ModItems() {}
}
