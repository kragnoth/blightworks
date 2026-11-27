package dev.blightworks.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config. Witherbile drop chance (Stage 1) Grave Loam spread (2), spawning (3a) and blight (3b) settings. */
public final class BlightConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue WITHER_SKELETON_DROP_PERCENT;
    public static final ModConfigSpec.BooleanValue SPREAD_ENABLED;
    public static final ModConfigSpec.BooleanValue SPAWNING_ENABLED;
    public static final ModConfigSpec.IntValue MAX_LOOSE_MOBS;
    public static final ModConfigSpec.DoubleValue LOCAL_RADIUS;
    public static final ModConfigSpec.IntValue MAX_TOTAL_LOOSE_MOBS;
    public static final ModConfigSpec.BooleanValue BONUS_ENABLED;
    public static final ModConfigSpec.DoubleValue BONUS_STRENGTH;
    public static final ModConfigSpec.DoubleValue BONUS_SPEED;
    public static final ModConfigSpec.IntValue LOOSE_LIFETIME_TICKS;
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
                .comment("Max loose blighted mobs near a loam block before it stops spawning. Belt cargo is never counted.")
                .defineInRange("maxLooseMobs", 10, 0, 200);
        LOCAL_RADIUS = b
                .comment("Horizontal radius for the nearby-mob count.")
                .defineInRange("localRadius", 8.0D, 1.0D, 64.0D);
        MAX_TOTAL_LOOSE_MOBS = b
                .comment("Max loose blighted mobs per dimension.")
                .defineInRange("maxTotalLooseMobs", 200, 0, 5000);
        LIGHT_GATE = b
                .comment("Slow spread only runs when the light level above the block is at or below this.")
                .defineInRange("lightGate", 4, 0, 15);
        b.pop();
        b.push("blight");
        BONUS_ENABLED = b.comment("Apply the attack and speed bonus to blighted mobs.").define("bonusEnabled", true);
        BONUS_STRENGTH = b.comment("Attack damage bonus (ADD_MULTIPLIED_BASE, 1.5 = +150%).")
                .defineInRange("bonusStrength", 1.5D, 0.0D, 20.0D);
        BONUS_SPEED = b.comment("Movement speed bonus (ADD_MULTIPLIED_BASE, 0.2 = +20%).")
                .defineInRange("bonusSpeed", 0.2D, 0.0D, 5.0D);
        LOOSE_LIFETIME_TICKS = b.comment("Lifetime of loose blighted mobs in ticks (600 = 30 s). Belt cargo has none.")
                .defineInRange("looseLifetimeTicks", 600, 20, 1_000_000);
        b.pop();
        SPEC = b.build();
    }

    private BlightConfig() {}
}
