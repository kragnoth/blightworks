package dev.blightworks.devtest;

import com.mojang.logging.LogUtils;
import dev.blightworks.compat.jei.BlightworksJei;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;

/** Dev only: keeps the JEI runtime so the screenshot run can open the loam pages. */
@JeiPlugin
public class DevTestJei implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath("blightworks", "devtest");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jei) {
        runtime = jei;
    }

    static void show(boolean making) {
        IRecipeType<BlightworksJei.Page> type = making ? BlightworksJei.MAKING : BlightworksJei.SPAWNS;
        LogUtils.getLogger().info("VISUALTEST jei {}: {} pages", type.getUid(),
                runtime.getRecipeManager().createRecipeLookup(type).get().count());
        runtime.getRecipesGui().showTypes(List.of(type));
    }
}
