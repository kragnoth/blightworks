package dev.blightworks.item;

import dev.blightworks.block.grinder.GrinderUpgrades;
import net.minecraft.world.item.Item;

/** Right-click a Grinder Head with it; what sat in the same slot comes back. */
public class GrinderUpgradeItem extends Item {
    private final GrinderUpgrades.Blades blades;
    private final GrinderUpgrades.Module module;

    public GrinderUpgradeItem(Properties properties, GrinderUpgrades.Blades blades, GrinderUpgrades.Module module) {
        super(properties);
        this.blades = blades;
        this.module = module;
    }

    /** These upgrades with this item fitted. */
    public GrinderUpgrades on(GrinderUpgrades now) {
        return blades != GrinderUpgrades.Blades.NONE ? new GrinderUpgrades(blades, now.module())
                : new GrinderUpgrades(now.blades(), module);
    }

    /** What it takes the place of, or null. */
    public Item replaced(GrinderUpgrades now) {
        return blades != GrinderUpgrades.Blades.NONE ? now.blades().item() : now.module().item();
    }
}
