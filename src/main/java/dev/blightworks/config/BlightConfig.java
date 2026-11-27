package dev.blightworks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config. Stage 1 only has the (now truly wired) Witherbile drop chance. */
public final class BlightConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue WITHER_SKELETON_DROP_PERCENT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("drop");
        WITHER_SKELETON_DROP_PERCENT = b
                .comment("Percent chance (0-100) that a Wither Skeleton drops Witherbile on death. No player kill required.")
                .defineInRange("witherSkeletonWeightPercent", 10.0D, 0.0D, 100.0D);
        b.pop();
        SPEC = b.build();
    }

    private BlightConfig() {}
}
