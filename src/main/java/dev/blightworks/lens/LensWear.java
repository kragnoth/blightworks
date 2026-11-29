package dev.blightworks.lens;

import dev.blightworks.registry.ModItems;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Is a player wearing the Blight Lens (or the Lensed Goggles): in the helmet slot, or with Curios in a curio slot. */
public final class LensWear {
    /** Searches the player's curio slots; replaced by the Curios compat when that mod is loaded. */
    private static BiPredicate<Player, Predicate<ItemStack>> curiosSearch = (player, test) -> false;

    private LensWear() {}

    public static void setCuriosSearch(BiPredicate<Player, Predicate<ItemStack>> search) {
        curiosSearch = search;
    }

    public static boolean isLens(ItemStack stack) {
        return stack.is(ModItems.BLIGHT_LENS.get()) || stack.is(ModItems.LENSED_GOGGLES.get());
    }

    public static boolean isLensedGoggles(ItemStack stack) {
        return stack.is(ModItems.LENSED_GOGGLES.get());
    }

    public static boolean isWearingLens(Player player) {
        return isLens(player.getItemBySlot(EquipmentSlot.HEAD)) || curiosSearch.test(player, LensWear::isLens);
    }

    /** For Create's goggles check: only the combined item counts as goggles. */
    public static boolean isWearingLensedGoggles(Player player) {
        return isLensedGoggles(player.getItemBySlot(EquipmentSlot.HEAD))
                || curiosSearch.test(player, LensWear::isLensedGoggles);
    }
}
