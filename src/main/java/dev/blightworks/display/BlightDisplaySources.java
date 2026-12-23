package dev.blightworks.display;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.NumericSingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.source.ValueListDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import dev.blightworks.Blightworks;
import dev.blightworks.blight.BlightService;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlocks;
import java.util.List;
import java.util.stream.Stream;
import com.simibubi.create.foundation.lib.data.IntAttached;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What a Display Link can read: a Grinder Head's kills and stored loot, and the blighted mobs around it, around any
 * loam and around a Gloom Lantern. Names: {@code blightworks.display_source.<id>} in the language file.
 */
public final class BlightDisplaySources {
    public static final DeferredRegister<DisplaySource> SOURCES =
            DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, Blightworks.MODID);

    public static final DeferredHolder<DisplaySource, Kills> KILLS = SOURCES.register("grinder_kills", Kills::new);
    public static final DeferredHolder<DisplaySource, Loot> LOOT = SOURCES.register("grinder_loot", Loot::new);
    public static final DeferredHolder<DisplaySource, Blighted> BLIGHTED = SOURCES.register("blighted_mobs", Blighted::new);

    private BlightDisplaySources() {}

    /** Common setup. */
    public static void registerBlocks() {
        DisplaySource.BY_BLOCK.add(ModBlocks.GRINDER_HEAD.get(), KILLS.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.GRINDER_HEAD.get(), LOOT.get());
        for (var block : List.of(ModBlocks.GRINDER_HEAD, ModBlocks.GRAVE_LOAM, ModBlocks.SLIME_LOAM, ModBlocks.MAGMA_LOAM,
                ModBlocks.ENDER_LOAM, ModBlocks.FROZEN_LOAM, ModBlocks.DROWNED_LOAM, ModBlocks.GLOOM_LANTERN)) {
            DisplaySource.BY_BLOCK.add(block.get(), BLIGHTED.get());
        }
    }

    /** One number, with Create's optional label in front. */
    private abstract static class Count extends NumericSingleLineDisplaySource {
        abstract int count(DisplayLinkContext context);

        @Override
        protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
            return Component.literal(String.valueOf(count(context)));
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }
    }

    public static class Kills extends Count {
        @Override
        int count(DisplayLinkContext context) {
            return context.getSourceBlockEntity() instanceof GrinderHeadBlockEntity head ? head.kills() : 0;
        }
    }

    /** Loose blighted mobs in the area the loam's own mob cap looks at. */
    public static class Blighted extends Count {
        @Override
        int count(DisplayLinkContext context) {
            return context.level() instanceof ServerLevel level
                    ? BlightService.countLooseNear(level, context.getSourcePos(), BlightConfig.LOCAL_RADIUS.get()) : 0;
        }

        /** Mobs come and go faster than Create's default of 5 seconds. */
        @Override
        public int getPassiveRefreshTicks() {
            return 40;
        }
    }

    public static class Loot extends ValueListDisplaySource {
        @Override
        protected Stream<IntAttached<MutableComponent>> provideEntries(DisplayLinkContext context, int maxRows) {
            return context.getSourceBlockEntity() instanceof GrinderHeadBlockEntity head
                    ? head.loot().stream().limit(maxRows).map(l -> IntAttached.with(l.count(), l.name())) : Stream.empty();
        }

        @Override
        protected boolean valueFirst() {
            return true;
        }
    }
}
