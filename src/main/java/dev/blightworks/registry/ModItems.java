package dev.blightworks.registry;

import dev.blightworks.block.grinder.GrinderUpgrades;
import dev.blightworks.item.BlightLensItem;
import dev.blightworks.item.GrinderUpgradeItem;
import dev.blightworks.item.ChromaticPickaxeItem;
import dev.blightworks.item.LensedGogglesItem;
import dev.blightworks.item.SpawnerSiphonItem;
import dev.blightworks.Blightworks;
import dev.blightworks.item.LowBeltConnectorItem;
import dev.blightworks.item.WitherbileItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Blightworks.MODID);

    public static final DeferredItem<WitherbileItem> WITHERBILE = ITEMS.registerItem(
            "witherbile", WitherbileItem::new, () -> new Item.Properties().stacksTo(16));

    public static final DeferredItem<BlockItem> GRAVE_LOAM = ITEMS.registerSimpleBlockItem(
            ModBlocks.GRAVE_LOAM, () -> new Item.Properties());

    public static final DeferredItem<BlockItem> LOW_SHAFT = ITEMS.registerSimpleBlockItem(
            ModBlocks.LOW_SHAFT, () -> new Item.Properties());
    public static final DeferredItem<BlockItem> LOW_GEAR = ITEMS.registerSimpleBlockItem(
            ModBlocks.LOW_GEAR, () -> new Item.Properties());

    public static final DeferredItem<LowBeltConnectorItem> LOW_BELT_CONNECTOR = ITEMS.registerItem(
            "low_belt_connector", LowBeltConnectorItem::new, () -> new Item.Properties());

    public static final DeferredItem<BlockItem> GRINDER_HEAD = ITEMS.registerSimpleBlockItem(
            ModBlocks.GRINDER_HEAD, () -> new Item.Properties());

    public static final DeferredItem<BlockItem> BLACKOUT_GLASS = ITEMS.registerSimpleBlockItem(
            ModBlocks.BLACKOUT_GLASS, () -> new Item.Properties());
    public static final DeferredItem<BlockItem> BLACKOUT_GLASS_PANE = ITEMS.registerSimpleBlockItem(
            ModBlocks.BLACKOUT_GLASS_PANE, () -> new Item.Properties());
    public static final DeferredItem<DoubleHighBlockItem> BLACKOUT_GLASS_DOOR = ITEMS.registerItem(
            "blackout_glass_door", p -> new DoubleHighBlockItem(ModBlocks.BLACKOUT_GLASS_DOOR.get(), p),
            () -> new Item.Properties());
    public static final DeferredItem<BlockItem> BLACKOUT_GLASS_TRAPDOOR = ITEMS.registerSimpleBlockItem(
            ModBlocks.BLACKOUT_GLASS_TRAPDOOR, () -> new Item.Properties());

    public static final DeferredItem<BlockItem> LAPIS_LIGHT = ITEMS.registerSimpleBlockItem(
            ModBlocks.LAPIS_LIGHT, () -> new Item.Properties());
    public static final DeferredItem<BlockItem> LAPIS_LAMP = ITEMS.registerSimpleBlockItem(
            ModBlocks.LAPIS_LAMP, () -> new Item.Properties());
    public static final DeferredItem<BlockItem> INVERTED_LAPIS_LAMP = ITEMS.registerSimpleBlockItem(
            ModBlocks.INVERTED_LAPIS_LAMP, () -> new Item.Properties());

    public static final DeferredItem<BlockItem> GLOOM_LANTERN = ITEMS.registerSimpleBlockItem(
            ModBlocks.GLOOM_LANTERN, () -> new Item.Properties());

    public static final DeferredItem<BlockItem> SLIME_LOAM = ITEMS.registerSimpleBlockItem(
            ModBlocks.SLIME_LOAM, () -> new Item.Properties());
    public static final DeferredItem<BlockItem> MAGMA_LOAM = ITEMS.registerSimpleBlockItem(
            ModBlocks.MAGMA_LOAM, () -> new Item.Properties());
    public static final DeferredItem<BlockItem> ENDER_LOAM = ITEMS.registerSimpleBlockItem(
            ModBlocks.ENDER_LOAM, () -> new Item.Properties());
    public static final DeferredItem<BlockItem> FROZEN_LOAM = ITEMS.registerSimpleBlockItem(
            ModBlocks.FROZEN_LOAM, () -> new Item.Properties());
    public static final DeferredItem<BlockItem> DROWNED_LOAM = ITEMS.registerSimpleBlockItem(
            ModBlocks.DROWNED_LOAM, () -> new Item.Properties());

    public static final DeferredItem<BlightLensItem> BLIGHT_LENS = ITEMS.registerItem(
            "blight_lens", BlightLensItem::new, () -> new Item.Properties().stacksTo(1).equippable(EquipmentSlot.HEAD));

    public static final DeferredItem<LensedGogglesItem> LENSED_GOGGLES = ITEMS.registerItem(
            "lensed_goggles", LensedGogglesItem::new, () -> new Item.Properties().stacksTo(1).equippable(EquipmentSlot.HEAD));

    public static final DeferredItem<ChromaticPickaxeItem> CHROMATIC_PICKAXE = ITEMS.registerItem(
            "chromatic_pickaxe", ChromaticPickaxeItem::new, ChromaticPickaxeItem::properties);

    public static final DeferredItem<SpawnerSiphonItem> SPAWNER_SIPHON = ITEMS.registerItem(
            "spawner_siphon", SpawnerSiphonItem::new, () -> new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON));

    public static final DeferredItem<GrinderUpgradeItem> STEEL_BLADES = ITEMS.registerItem("steel_blades",
            p -> new GrinderUpgradeItem(p, GrinderUpgrades.Blades.STEEL, GrinderUpgrades.Module.NONE),
            () -> new Item.Properties().stacksTo(16));
    public static final DeferredItem<GrinderUpgradeItem> SHADOW_BLADES = ITEMS.registerItem("shadow_blades",
            p -> new GrinderUpgradeItem(p, GrinderUpgrades.Blades.SHADOW, GrinderUpgrades.Module.NONE),
            () -> new Item.Properties().stacksTo(16).fireResistant().rarity(net.minecraft.world.item.Rarity.RARE));
    public static final DeferredItem<GrinderUpgradeItem> RADIANT_BLADES = ITEMS.registerItem("radiant_blades",
            p -> new GrinderUpgradeItem(p, GrinderUpgrades.Blades.RADIANT, GrinderUpgrades.Module.NONE),
            () -> new Item.Properties().stacksTo(16).fireResistant().rarity(net.minecraft.world.item.Rarity.RARE));
    public static final DeferredItem<GrinderUpgradeItem> EXPERIENCE_CONDENSER = ITEMS.registerItem("experience_condenser",
            p -> new GrinderUpgradeItem(p, GrinderUpgrades.Blades.NONE, GrinderUpgrades.Module.CONDENSER),
            () -> new Item.Properties().stacksTo(16));
    public static final DeferredItem<GrinderUpgradeItem> WIDE_ARBOR = ITEMS.registerItem("wide_arbor",
            p -> new GrinderUpgradeItem(p, GrinderUpgrades.Blades.NONE, GrinderUpgrades.Module.WIDE),
            () -> new Item.Properties().stacksTo(16));

    private ModItems() {}
}
