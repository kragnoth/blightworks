package dev.blightworks.spawner;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Permanent upgrades for monster spawners. They live in the spawner's own data, so picking it up keeps them. Meant for scripts and rituals: {@link #canApply} first, then {@link #apply}.
 */
public final class SpawnerBoosts {
    public static boolean canApply(ServerLevel level, BlockPos pos, String boost) {
        return level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner && change(spawner.saveCustomOnly(level.registryAccess()), boost);
    }

    /** True if the spawner at this place changed; false without a spawner, for an unknown boost, or at its limit. */
    public static boolean apply(ServerLevel level, BlockPos pos, String boost) {
        if (!(level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner)) {
            return false;
        }
        CompoundTag tag = spawner.saveCustomOnly(level.registryAccess());
        if (!change(tag, boost)) {
            return false;
        }
        // not TypedEntityData.loadInto: it merges, so what a reset removes would stay
        spawner.getPersistentData().remove(MARK_KEY);
        spawner.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        spawner.setChanged();
        level.sendBlockUpdated(pos, spawner.getBlockState(), spawner.getBlockState(), Block.UPDATE_ALL);
        if (!boost.equals("reset")) {
            dev.blightworks.registry.ModTriggers.awardNear(level, pos, 12.0D, "spawner_boosted");
        }
        return true;
    }

    /** Every boost by name, in the order guides should list them. */
    public static final java.util.List<String> NAMES = java.util.List.of(
            "light", "speed", "count", "crowd", "spread", "focus", "range", "always", "silent", "young", "still", "redstone", "reset");

    /** Boosts the game has no setting for: remembered on the spawner, applied to each mob in {@link #onSpawn}. */
    private static final java.util.List<String> MARKS = java.util.List.of("silent", "young", "still", "redstone", "keep");
    private static final String NEO_DATA = "NeoForgeData", MARK_KEY = "blightworks_boosts";

    /** The boost a ritual called {@code <any namespace>:spawner/<boost>} gives, or null for any other. */
    public static @org.jspecify.annotations.Nullable String ofRitual(net.minecraft.resources.Identifier recipe) {
        String path = recipe.getPath();
        String boost = path.startsWith("spawner/") ? path.substring("spawner/".length()) : null;
        return boost != null && NAMES.contains(boost) ? boost : null;
    }

    /** A plain spawner's data after each use of a boost, up to its limit; the first entry is the plain one. For guides. */
    public static java.util.List<CompoundTag> steps(String boost) {
        java.util.List<CompoundTag> steps = new java.util.ArrayList<>();
        CompoundTag tag = new CompoundTag();
        do {
            steps.add(tag.copy());
        } while (steps.size() < 50 && !boost.equals("reset") && change(tag, boost));
        return steps;
    }

    private static boolean change(CompoundTag tag, String boost) {
        return switch (boost) {
            case "light" -> everyMob(tag, SpawnerBoosts::anyLight);
            case "speed" -> step(tag, "MinSpawnDelay", 200, v -> Math.max(60, v * 3 / 4)) | step(tag, "MaxSpawnDelay", 800, v -> Math.max(200, v * 3 / 4));
            case "count" -> step(tag, "SpawnCount", 4, v -> Math.min(12, v + 2));
            case "crowd" -> step(tag, "MaxNearbyEntities", 6, v -> Math.min(30, v + 6));
            case "spread" -> step(tag, "SpawnRange", 4, v -> Math.min(12, v + 2));
            case "focus" -> step(tag, "SpawnRange", 4, v -> Math.max(1, v - 1));
            case "range" -> tag.getIntOr("RequiredPlayerRange", 16) >= 0 && step(tag, "RequiredPlayerRange", 16, v -> Math.min(64, v + 16));
            // below 0 the game takes any player in the dimension; without "keep", mobs far from everyone vanish at once
            case "always" -> step(tag, "RequiredPlayerRange", 16, v -> -1) | mark(tag, "keep");
            case "silent", "young", "still", "redstone" -> mark(tag, boost);
            case "reset" -> reset(tag);
            default -> false;
        };
    }

    /** A step that would not improve the value (already past the limit, by a map maker say) changes nothing. */
    private static boolean step(CompoundTag tag, String key, int normal, java.util.function.IntUnaryOperator next) {
        int now = tag.getIntOr(key, normal), then = next.applyAsInt(now);
        boolean up = next.applyAsInt(normal) > normal;
        if (then == now || !key.equals("RequiredPlayerRange") && up != then > now) {
            return false;
        }
        tag.putShort(key, (short) then);
        return true;
    }

    /** Back to the game's defaults; the mob stays. */
    private static boolean reset(CompoundTag tag) {
        boolean changed = everyMob(tag, data -> data.remove("custom_spawn_rules") != null);
        if (!marks(tag).isEmpty()) {
            tag.getCompoundOrEmpty(NEO_DATA).remove(MARK_KEY);
            changed = true;
        }
        java.util.Map<String, Integer> normal = java.util.Map.of("MinSpawnDelay", 200, "MaxSpawnDelay", 800, "SpawnCount", 4,
                "MaxNearbyEntities", 6, "SpawnRange", 4, "RequiredPlayerRange", 16);
        for (var e : normal.entrySet()) {
            if (tag.getIntOr(e.getKey(), e.getValue()) != e.getValue()) {
                tag.putShort(e.getKey(), e.getValue().shortValue());
                changed = true;
            }
        }
        return changed;
    }

    /** What spawns now and everything the spawner may pick later. */
    private static boolean everyMob(CompoundTag tag, java.util.function.Predicate<CompoundTag> change) {
        boolean changed = tag.get("SpawnData") instanceof CompoundTag now && change.test(now);
        if (tag.get("SpawnPotentials") instanceof ListTag list) {
            for (Tag entry : list) {
                if (entry instanceof CompoundTag e && e.get("data") instanceof CompoundTag data) {
                    changed |= change.test(data);
                }
            }
        }
        return changed;
    }

    /** Custom spawn rules replace the mob's own, light included. */
    private static boolean anyLight(CompoundTag data) {
        CompoundTag rules = new CompoundTag();
        for (String key : new String[] {"block_light_limit", "sky_light_limit"}) {
            CompoundTag range = new CompoundTag();
            range.putInt("min_inclusive", 0);
            range.putInt("max_inclusive", 15);
            rules.put(key, range);
        }
        if (reads(data, 0) && reads(data, 15)) {
            return false;
        }
        data.put("custom_spawn_rules", rules);
        return true;
    }

    /** Whether the mob may already spawn at this light level, however the game wrote the range down. */
    private static boolean reads(CompoundTag data, int light) {
        return net.minecraft.world.level.SpawnData.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, data).result()
                .flatMap(net.minecraft.world.level.SpawnData::getCustomSpawnRules)
                .filter(r -> r.blockLightLimit().isValueInRange(light) && r.skyLightLimit().isValueInRange(light)).isPresent();
    }

    private static boolean mark(CompoundTag tag, String name) {
        CompoundTag neo = tag.getCompoundOrEmpty(NEO_DATA), marks = neo.getCompoundOrEmpty(MARK_KEY);
        if (marks.getBooleanOr(name, false)) {
            return false;
        }
        marks.putBoolean(name, true);
        neo.put(MARK_KEY, marks);
        tag.put(NEO_DATA, neo);
        return true;
    }

    /** The marks set on a saved spawner. */
    public static java.util.List<String> marks(CompoundTag tag) {
        CompoundTag marks = tag.getCompoundOrEmpty(NEO_DATA).getCompoundOrEmpty(MARK_KEY);
        return MARKS.stream().filter(m -> marks.getBooleanOr(m, false)).toList();
    }

    /** Whether the mob a saved spawner makes next ignores light. */
    public static boolean ignoresLight(CompoundTag tag) {
        return tag.getCompound("SpawnData").filter(d -> reads(d, 0) && reads(d, 15)).isPresent();
    }

    public static void onSpawn(FinalizeSpawnEvent event) {
        var owner = event.getSpawner();
        if (owner == null || !(owner.left().orElse(null) instanceof SpawnerBlockEntity spawner)) {
            return;
        }
        CompoundTag marks = spawner.getPersistentData().getCompoundOrEmpty(MARK_KEY);
        if (marks.isEmpty()) {
            return;
        }
        if (marks.getBooleanOr("redstone", false) && spawner.getLevel() != null
                && spawner.getLevel().hasNeighborSignal(spawner.getBlockPos())) {
            event.setSpawnCancelled(true);
            event.setCanceled(true);
            return;
        }
        var mob = event.getEntity();
        if (marks.getBooleanOr("silent", false)) {
            mob.setSilent(true);
        }
        if (marks.getBooleanOr("young", false)) {
            mob.setBaby(true);
        }
        if (marks.getBooleanOr("still", false)) {
            mob.setNoAi(true);
        }
        if (marks.getBooleanOr("keep", false)) {
            mob.setPersistenceRequired();
        }
    }

    private SpawnerBoosts() {}
}
