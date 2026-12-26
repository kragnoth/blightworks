package dev.blightworks.compat.summoning;

import com.almostreliable.summoningrituals.altar.AltarBlockEntity;
import com.almostreliable.summoningrituals.recipe.container.RecipeInfo;
import dev.blightworks.spawner.SpawnerBoosts;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * What the rituals called {@code <any namespace>:spawner/<boost>} do to the nearest monster spawner within 3 blocks of
 * the altar. Only touched when Summoning Rituals is installed.
 */
public final class SpawnerRitualEffects {
    private static final int REACH = 3;

    public static void init() {
        // an observer returning true stops the ritual before it takes anything
        AltarBlockEntity.SUMMONING_START.register((altar, info, player) -> {
            String boost = boost(info);
            if (boost == null || !(altar.getLevel() instanceof ServerLevel level)) {
                return false;
            }
            BlockPos at = nearest(level, altar.getBlockPos());
            String problem = at == null ? "no_spawner" : SpawnerBoosts.canApply(level, at, boost) ? null
                    : boost.equals("reset") ? "nothing_to_reset"
                    : boost.equals("light") && !level.getBlockEntity(at).saveCustomOnly(level.registryAccess()).contains("SpawnData") ? "empty"
                    : "at_limit";
            if (problem != null) {
                say(player, Component.translatable("blightworks.ritual." + problem).withStyle(ChatFormatting.RED));
            }
            return problem != null;
        });
        AltarBlockEntity.SUMMONING_COMPLETE.register((altar, info, player) -> {
            String boost = boost(info);
            if (boost != null && altar.getLevel() instanceof ServerLevel level) {
                BlockPos at = nearest(level, altar.getBlockPos());
                String key = "blightworks.jei.boost." + boost;
                say(player, at != null && SpawnerBoosts.apply(level, at, boost)
                        ? Component.translatable(key + ".name").append(": ").withStyle(ChatFormatting.LIGHT_PURPLE)
                                .append(Component.translatable(key + ".text").withStyle(ChatFormatting.GRAY))
                        : Component.translatable("blightworks.ritual.spawner_gone").withStyle(ChatFormatting.RED));
            }
            return false;
        });
    }

    private static @Nullable String boost(RecipeInfo info) {
        return SpawnerBoosts.ofRitual(info.getRecipeId());
    }

    /** Nearest first, so moving a spawner one block closer is enough to choose between two. */
    private static @Nullable BlockPos nearest(ServerLevel level, BlockPos altar) {
        return BlockPos.findClosestMatch(altar, REACH, REACH, pos -> level.getBlockState(pos).is(Blocks.SPAWNER)).orElse(null);
    }

    private static void say(@Nullable ServerPlayer player, Component text) {
        if (player != null) {
            player.sendSystemMessage(text);
        }
    }

    private SpawnerRitualEffects() {}
}
