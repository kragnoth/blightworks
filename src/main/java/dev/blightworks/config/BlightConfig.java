package dev.blightworks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config. Witherbile drop chance (Stage 1) and Grave Loam spread settings (Stage 2). */
public final class BlightConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue WITHER_SKELETON_DROP_PERCENT;
    public static final ModConfigSpec.BooleanValue SPREAD_ENABLED;
    public static final ModConfigSpec.IntValue LIGHT_GATE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("drop");
        WITHER_SKELETON_DROP_PERCENT = b
                .comment("Percent chance (0-100) that a Wither Skeleton drops Witherbile on death. No player kill required.")
                .defineInRange("witherSkeletonWeightPercent", 10.0D, 0.0D, 100.0D);
        b.pop();
        b.push("soil");
        SPREAD_ENABLED = b
                .comment("Master switch for Grave Loam slow (random-tick) spread. Witherbile bursts always run.")
                .define("spreadEnabled", true);
        LIGHT_GATE = b
                .comment("Slow spread only runs when the light level above the block is at or below this.")
                .defineInRange("lightGate", 4, 0, 15);
        b.pop();
        SPEC = b.build();
    }

    private BlightConfig() {}
}
