package dev.blightworks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config. Witherbile drop chance (Stage 1) Grave Loam spread (Stage 2) and spawning (Stage 3a) settings. */
public final class BlightConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue WITHER_SKELETON_DROP_PERCENT;
    public static final ModConfigSpec.BooleanValue SPREAD_ENABLED;
    public static final ModConfigSpec.BooleanValue SPAWNING_ENABLED;
    public static final ModConfigSpec.IntValue MAX_LOOSE_MOBS;
    public static final ModConfigSpec.DoubleValue LOCAL_RADIUS;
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
        SPAWNING_ENABLED = b
                .comment("Master switch for Grave Loam mob spawning.")
                .define("spawningEnabled", true);
        MAX_LOOSE_MOBS = b
                .comment("Max monsters near a loam block before it stops spawning. (Stage 3a: counts ALL monsters; 3b counts only blighted loose mobs.)")
                .defineInRange("maxLooseMobs", 10, 0, 200);
        LOCAL_RADIUS = b
                .comment("Horizontal radius for the nearby-mob count.")
                .defineInRange("localRadius", 8.0D, 1.0D, 64.0D);
        LIGHT_GATE = b
                .comment("Slow spread only runs when the light level above the block is at or below this.")
                .defineInRange("lightGate", 4, 0, 15);
        b.pop();
        SPEC = b.build();
    }

    private BlightConfig() {}
}
