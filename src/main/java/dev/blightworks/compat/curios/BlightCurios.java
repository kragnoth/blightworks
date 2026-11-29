package dev.blightworks.compat.curios;

import dev.blightworks.lens.LensWear;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

/**
 * Curios support (only loaded when Curios is installed). The Lens and the Lensed Goggles go in the head slot
 * (data/curios/tags/item/head.json); this lets the wearing checks see them there, the way Create finds its goggles.
 */
public final class BlightCurios {
    private BlightCurios() {}

    public static void init() {
        LensWear.setCuriosSearch(BlightCurios::anyCurio);
    }

    private static boolean anyCurio(Player player, Predicate<ItemStack> test) {
        ICuriosItemHandler inventory = player.getCapability(CuriosCapability.INVENTORY);
        if (inventory == null) {
            return false;
        }
        for (Map.Entry<String, ICurioStacksHandler> entry : inventory.getCurios().entrySet()) {
            ICurioStacksHandler handler = entry.getValue();
            for (int slot = 0; slot < handler.getSlots(); slot++) {
                if (test.test(handler.getStacks().getStackInSlot(slot))) {
                    return true;
                }
            }
        }
        return false;
    }
}
