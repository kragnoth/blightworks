package dev.blightworks.config;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Server config: Witherbile drops, Grave Loam spread and spawning, blighted mobs, belts and the Grinder Head. */
public final class BlightConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue WITHER_SKELETON_DROP_PERCENT;
    public static final ModConfigSpec.DoubleValue WEAKENED_SOUL_DROP_PERCENT;
    public static final ModConfigSpec.BooleanValue SPREAD_ENABLED;
    public static final ModConfigSpec.BooleanValue SPAWNING_ENABLED;
    public static final ModConfigSpec.IntValue MAX_LOOSE_MOBS;
    public static final ModConfigSpec.DoubleValue LOCAL_RADIUS;
    public static final ModConfigSpec.IntValue MAX_TOTAL_LOOSE_MOBS;
    public static final ModConfigSpec.BooleanValue BONUS_ENABLED;
    public static final ModConfigSpec.DoubleValue BONUS_STRENGTH;
    public static final ModConfigSpec.DoubleValue BONUS_SPEED;
    public static final ModConfigSpec.IntValue LOOSE_LIFETIME_TICKS;
    public static final ModConfigSpec.BooleanValue RESPECT_PROTECTION;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DIMENSION_BLACKLIST;
    public static final ModConfigSpec.IntValue LIGHT_GATE;
    public static final ModConfigSpec.IntValue VARIANT_MOB_WEIGHT;
    public static final ModConfigSpec.BooleanValue BELT_PUSH_PLAYERS;
    public static final ModConfigSpec.BooleanValue BELT_PUSH_ITEMS;
    public static final ModConfigSpec.DoubleValue GRINDER_DAMAGE_AT_16;
    public static final ModConfigSpec.DoubleValue GRINDER_DAMAGE_AT_256;
    public static final ModConfigSpec.DoubleValue GRINDER_DAMAGE_PER_STEP_BEYOND;
    public static final ModConfigSpec.IntValue GRINDER_HIT_INTERVAL;
    public static final ModConfigSpec.BooleanValue GRINDER_DAMAGES_PLAYERS;
    public static final ModConfigSpec.DoubleValue GRINDER_CONTRAPTION_DAMAGE;
    public static final ModConfigSpec.DoubleValue GRINDER_HEAD_CHANCE;
    public static final ModConfigSpec.DoubleValue GLOOM_RADIUS;
    public static final ModConfigSpec.DoubleValue GRINDER_STRESS;
    public static final ModConfigSpec.IntValue GRINDER_XP_PER_NUGGET;
    public static final ModConfigSpec.EnumValue<GrinderAggro> GRINDER_AGGRO;
    public static final ModConfigSpec.IntValue GRINDER_STORAGE_SLOTS;
    public static final ModConfigSpec.BooleanValue SILK_SPAWNERS;

    /** Which mobs ignore the grinder after being hit (same idea as Create's ignoreDeployerAttacks). */
    public enum GrinderAggro {
        /** No mob turns on the grinder. */
        ALL,
        /** Creepers and anything in the blightworks:grinder_no_aggro entity tag (add modded exploding mobs there). */
        EXPLODERS,
        /** Vanilla behaviour: every hit mob targets the grinder. */
        NONE
    }

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("drop");
        WITHER_SKELETON_DROP_PERCENT = b
                .comment("Percent chance (0-100) that a Wither Skeleton drops Witherbile on death. No player kill required.")
                .defineInRange("witherSkeletonWeightPercent", 10.0D, 0.0D, 100.0D);
        WEAKENED_SOUL_DROP_PERCENT = b
                .comment("Percent chance (0-100) that a blighted mob drops a Tarbound Weakened Soul when killed.",
                        "Only used when Tarbound is installed. Grinder Head kills count.")
                .defineInRange("weakenedSoulPercent", 2.0D, 0.0D, 100.0D);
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
                .comment("Safety valve: max loose blighted mobs per dimension, shared by every farm. The per-area cap (maxLooseMobs) is the real limit; keep this high so one big farm cannot starve others.")
                .defineInRange("maxTotalLooseMobs", 1000, 0, 20000);
        RESPECT_PROTECTION = b
                .comment("Before each spread conversion, post NeoForge's BlockEvent.EntityPlaceEvent (no entity) so claim/protection mods that cancel it can stop loam creeping onto protected land. Turn off if another mod misbehaves on a null-entity place event.")
                .define("respectProtection", true);
        DIMENSION_BLACKLIST = b
                .comment("Dimension ids where Grave Loam is inert: no spread and no spawning (Witherbile can still convert blocks). Example: [\"minecraft:the_end\"]. Empty by default.")
                .defineListAllowEmpty("dimensionBlacklist", List.of(), () -> "minecraft:the_end",
                        o -> o instanceof String str && Identifier.tryParse(str) != null);
        LIGHT_GATE = b
                .comment("Slow spread only runs when the light level above the block is at or below this.")
                .defineInRange("lightGate", 4, 0, 15);
        VARIANT_MOB_WEIGHT = b.comment("Spawn weight of the slime (Slime Loam) or magma cube (Magma Loam, Nether only) added to the biome's",
                        "monster list. Most overworld monsters are 100, so 100 means about one spawn in six is the variant's mob.")
                .defineInRange("variantMobWeight", 100, 1, 10000);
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
        b.push("belt");
        BELT_PUSH_PLAYERS = b.comment("Belts carry players (not while sneaking or flying).").define("pushPlayers", true);
        BELT_PUSH_ITEMS = b.comment("Belts carry dropped items.").define("pushItems", true);
        b.pop();
        b.push("grinder");
        GRINDER_DAMAGE_AT_16 = b.comment("Damage per hit at 16 RPM (the first step).")
                .defineInRange("damageAt16", 2.0D, 0.0D, 1000.0D);
        GRINDER_DAMAGE_AT_256 = b.comment("Damage per hit at 256 RPM (a diamond sword is 7). Steps in between are linear, one per 16 RPM.")
                .defineInRange("damageAt256", 7.0D, 0.0D, 1000.0D);
        GRINDER_DAMAGE_PER_STEP_BEYOND = b.comment("Extra damage for every further 16 RPM past 256 (like Sharpness).")
                .defineInRange("damagePerStepBeyond", 0.5D, 0.0D, 1000.0D);
        GRINDER_HIT_INTERVAL = b.comment("Ticks between hits.").defineInRange("hitIntervalTicks", 10, 1, 200);
        GRINDER_DAMAGES_PLAYERS = b.comment("The grinder also hurts players.").define("damagesPlayers", false);
        GRINDER_CONTRAPTION_DAMAGE = b.comment("Damage per hit by a Grinder Head riding a moving contraption (bearing, gantry, piston, train).",
                        "It has no RPM of its own there; it cuts while the contraption moves. Default = 128 RPM on a placed head.")
                .defineInRange("contraptionDamage", 4.5D, 0.0D, 1000.0D);
        GRINDER_HEAD_CHANCE = b.comment("Percent chance that Shadow Steel Blades take the head of a mob that has one.")
                .defineInRange("shadowBladesHeadPercent", 5.0D, 0.0D, 100.0D);
        GRINDER_STRESS = b.comment("Stress impact at 1 RPM (Create's mechanical saw is 4).")
                .defineInRange("stressImpact", 8.0D, 0.0D, 1000.0D);
        GRINDER_XP_PER_NUGGET = b.comment("Experience points per Create experience nugget when a grinder kill drops XP.")
                .defineInRange("xpPerNugget", 3, 1, 100);
        GRINDER_AGGRO = b.comment("Which hit mobs ignore the grinder instead of targeting it (like Create's ignoreDeployerAttacks).",
                        "ALL = none retaliate; EXPLODERS = creepers and the blightworks:grinder_no_aggro entity tag; NONE = all retaliate.")
                .defineEnum("ignoreGrinderAttacks", GrinderAggro.EXPLODERS);
        GRINDER_STORAGE_SLOTS = b.comment("Slots in each Grinder Head's kill storage (default = one Create item vault block).",
                        "Kill drops and XP nuggets go in; what does not fit drops in the world. 0 = no storage, everything drops.",
                        "Existing heads keep their size if this is lowered (no items are lost) and grow if it is raised.")
                .defineInRange("storageSlots", 20, 0, 2048);
        b.pop();
        b.push("gloom");
        GLOOM_RADIUS = b.comment("Gloom Lantern reach in blocks: loam within it spawns and spreads as if dark, whatever the light.")
                .defineInRange("radius", 8.0D, 1.0D, 32.0D);
        b.pop();
        b.push("spawner");
        SILK_SPAWNERS = b.comment("Silk Touch picks up monster spawners with their mob and settings, and survival players can place them again.")
                .define("silkTouch", true);
        b.pop();
        SPEC = b.build();
    }

    /** Safe before the SERVER config is loaded (block entities can be built on the client): falls back to 20. */
    public static int grinderStorageSlots() {
        return SPEC.isLoaded() ? GRINDER_STORAGE_SLOTS.get() : 20;
    }


    public static double grinderStress() {
        return SPEC.isLoaded() ? GRINDER_STRESS.get() : 8.0D;
    }

    // Belt accessors are safe to call before the SERVER config has loaded (client before sync): they fall back to defaults.
    public static boolean beltPushPlayers() {
        return !SPEC.isLoaded() || BELT_PUSH_PLAYERS.get();
    }

    public static boolean beltPushItems() {
        return !SPEC.isLoaded() || BELT_PUSH_ITEMS.get();
    }

    private static List<? extends String> dimSource = null;
    private static Set<String> dimSet = Set.of();

    /** True if Grave Loam must do nothing in this dimension. Empty list (the default) costs one isEmpty() check. */
    public static boolean isDimensionBlacklisted(ServerLevel level) {
        List<? extends String> current = DIMENSION_BLACKLIST.get();
        if (current.isEmpty()) {
            return false;
        }
        if (current != dimSource) { // ConfigValue returns the same list object until the config reloads
            dimSet = new HashSet<>(current);
            dimSource = current;
        }
        return dimSet.contains(level.dimension().identifier().toString());
    }

    private BlightConfig() {}
}
