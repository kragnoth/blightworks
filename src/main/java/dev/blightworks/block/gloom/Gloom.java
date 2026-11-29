package dev.blightworks.block.gloom;

import dev.blightworks.config.BlightConfig;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/**
 * Where Gloom Lanterns are, per dimension (server side, rebuilt as their chunks load; nothing is saved).
 * A loam block within {@code gloom.radius} blocks of a lantern counts as dark for spawning and spreading,
 * whatever the real light level is.
 */
public final class Gloom {
    private static final Map<ResourceKey<Level>, Set<BlockPos>> LANTERNS = new HashMap<>();

    private Gloom() {}

    static void add(ServerLevel level, BlockPos pos) {
        LANTERNS.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(pos.immutable());
    }

    static void remove(ServerLevel level, BlockPos pos) {
        Set<BlockPos> set = LANTERNS.get(level.dimension());
        if (set != null) {
            set.remove(pos);
        }
    }

    public static void clear() {
        LANTERNS.clear();
    }

    /** True if a Gloom Lantern covers this block. */
    public static boolean covers(ServerLevel level, BlockPos pos) {
        Set<BlockPos> set = LANTERNS.get(level.dimension());
        if (set == null || set.isEmpty()) {
            return false;
        }
        double radius = BlightConfig.GLOOM_RADIUS.get();
        double r2 = radius * radius;
        for (BlockPos lantern : set) {
            if (lantern.distSqr(pos) <= r2) {
                return true;
            }
        }
        return false;
    }

    /** The loam dark gate: the space above is dark enough, or a Gloom Lantern covers the loam. */
    public static boolean isDark(ServerLevel level, BlockPos loamPos) {
        return level.getMaxLocalRawBrightness(loamPos.above()) <= BlightConfig.LIGHT_GATE.get() || covers(level, loamPos);
    }
}
