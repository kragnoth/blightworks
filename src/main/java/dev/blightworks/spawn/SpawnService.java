package dev.blightworks.spawn;

import dev.blightworks.blight.BlightService;
import dev.blightworks.block.loam.LoamKind;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Grave Loam spawn pipeline. Deliberately does NOT use vanilla's SpawnPlacements
 * floor check: the floor is Grave Loam by definition and isValidSpawn stays false.
 *
 * <p>Compatibility: spawns use {@link EntitySpawnReason#SPAWNER}, fire the NeoForge PositionCheck event
 * (honoring FAIL) and go through {@link EventHooks#finalizeMobSpawn} so spawn-control mods can see them.
 *
 * <p>Spawned mobs are marked loose-blighted (buffs, 600-tick lifetime, roster) before they are added.
 * Caps count only loose blighted mobs; belt cargo will be exempt.
 */
public final class SpawnService {
    private static final int TYPE_PICK_TRIES = 3;

    /**
     * One spawn attempt on a Grave Loam block. The CALLER must already have applied the dark gate
     * (design step 2) so a random tick that also wants to spread reads light only once.
     */
    public static void tryLoamSpawn(ServerLevel level, BlockPos loamPos, RandomSource random, LoamKind kind) {
        // 1. toggle
        if (!BlightConfig.SPAWNING_ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL
                || BlightConfig.isDimensionBlacklisted(level)) {
            return;
        }
        // 4. spawn space: the block above and the one above that must be free (collision-free, no fluid).
        BlockPos spawnPos = loamPos.above();
        if (!isFree(level, spawnPos) || !isFree(level, spawnPos.above())) {
            return;
        }
        // 3. caps: loose blighted mobs only (per-dimension total is O(1), local count scans the roster)
        if (BlightService.totalLoose(level) >= BlightConfig.MAX_TOTAL_LOOSE_MOBS.get()
                || BlightService.countLooseNear(level, loamPos, BlightConfig.LOCAL_RADIUS.get())
                        >= BlightConfig.MAX_LOOSE_MOBS.get()) {
            return;
        }
        // 5. pick a type from the biome's monster pool (structure overrides + mod hooks included)
        EntityType<?> type = pickType(level, spawnPos, random, kind);
        if (type == null) {
            return;
        }
        // 7. create and position BEFORE finalize
        Entity entity = type.create(level, EntitySpawnReason.SPAWNER);
        if (!(entity instanceof Mob mob)) {
            if (entity != null) {
                entity.discard();
            }
            return;
        }
        // Stand on top of whatever thin collision is in the space (a belt, later), else on the loam surface.
        VoxelShape floor = level.getBlockState(spawnPos).getCollisionShape(level, spawnPos);
        double y = spawnPos.getY() + (floor.isEmpty() ? 0.0D : floor.max(Direction.Axis.Y));
        mob.snapTo(spawnPos.getX() + 0.5D, y, spawnPos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);

        // 6. position check: fire the event, honor FAIL, but skip vanilla's floor rules.
        MobSpawnEvent.PositionCheck check = new MobSpawnEvent.PositionCheck(mob, level, EntitySpawnReason.SPAWNER, null);
        NeoForge.EVENT_BUS.post(check);
        if (check.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL) {
            return;
        }
        if (!level.noCollision(mob) || !mob.checkSpawnObstruction(level)) {
            return;
        }
        // 8. finalize (fires FinalizeSpawnEvent) with SPAWNER type, after positioning
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.SPAWNER, null);
        // finalizeSpawn picks a slime / magma cube size (1, 2 or 4): shrink it until it fits the space
        if (mob instanceof Slime slime) {
            while (!level.noCollision(slime) && slime.getSize() > 1) {
                slime.setSize(slime.getSize() / 2, true);
            }
            if (!level.noCollision(slime)) {
                return;
            }
        }
        // 9. blight BEFORE it joins the level
        BlightService.markLoose(mob, level);
        // 11. plain addFreshEntity (not WithPassengers)
        level.addFreshEntity(mob);
    }

    /** The weighted pool loam of this kind draws from here, and the variant's own mob (exempt from the blacklist). */
    private record Pool(WeightedList<MobSpawnSettings.SpawnerData> list, EntityType<?> extra) {}

    private static Pool pool(ServerLevel level, BlockPos pos, LoamKind kind) {
        if (kind == LoamKind.ENDER) {
            // Ender Loam: only endermen, any dimension
            return new Pool(WeightedList.<MobSpawnSettings.SpawnerData>builder().add(new MobSpawnSettings.SpawnerData(EntityType.ENDERMAN, 1, 1), 1).build(),
                    EntityType.ENDERMAN);
        }
        Holder<Biome> biome = level.getBiome(pos);
        WeightedList<MobSpawnSettings.SpawnerData> list = level.getChunkSource().getGenerator()
                .getMobsAt(biome, level.structureManager(), MobCategory.MONSTER, pos);
        list = EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, pos, list);
        // the variant's own mob joins the biome pool and is exempt from the blacklist
        EntityType<?> extra = switch (kind) {
            case SLIME -> EntityType.SLIME;
            case MAGMA -> level.dimension() == Level.NETHER ? EntityType.MAGMA_CUBE : null;
            case FROZEN -> EntityType.STRAY;
            case DROWNED -> EntityType.DROWNED;
            default -> null;
        };
        if (extra != null) {
            List<Weighted<MobSpawnSettings.SpawnerData>> entries = new ArrayList<>(list.unwrap());
            entries.add(new Weighted<>(new MobSpawnSettings.SpawnerData(extra, 1, 1), BlightConfig.VARIANT_MOB_WEIGHT.get()));
            list = WeightedList.of(entries);
        }
        return new Pool(list, extra);
    }

    /**
     * What loam of this kind can spawn on top of {@code loamPos}, with each type's chance (0..1) after the blacklist.
     * Types listed more than once are merged. Used by the Blight Lens.
     */
    public static Map<EntityType<?>, Double> candidates(ServerLevel level, BlockPos loamPos, LoamKind kind) {
        Pool pool = pool(level, loamPos.above(), kind);
        Map<EntityType<?>, Double> weights = new LinkedHashMap<>();
        double total = 0.0D;
        for (Weighted<MobSpawnSettings.SpawnerData> entry : pool.list().unwrap()) {
            MobSpawnSettings.SpawnerData data = entry.value();
            if (data.type() != pool.extra() && blacklisted(data.type())) {
                continue;
            }
            int w = entry.weight();
            if (w <= 0) {
                continue;
            }
            weights.merge(data.type(), (double) w, Double::sum);
            total += w;
        }
        if (total > 0.0D) {
            for (Map.Entry<EntityType<?>, Double> e : weights.entrySet()) {
                e.setValue(e.getValue() / total);
            }
        }
        return weights;
    }

    private static EntityType<?> pickType(ServerLevel level, BlockPos pos, RandomSource random, LoamKind kind) {
        Pool p = pool(level, pos, kind);
        WeightedList<MobSpawnSettings.SpawnerData> pool = p.list();
        EntityType<?> extra = p.extra();
        if (pool.isEmpty()) {
            return null;
        }
        for (int i = 0; i < TYPE_PICK_TRIES; i++) {
            Optional<MobSpawnSettings.SpawnerData> pick = pool.getRandom(random);
            if (pick.isPresent() && (pick.get().type() == extra || !blacklisted(pick.get().type()))) {
                return pick.get().type();
            }
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    private static boolean blacklisted(EntityType<?> type) {
        return type.builtInRegistryHolder().is(ModTags.GRAVE_LOAM_BLACKLIST);
    }

    /** True if a mob has the two free blocks it needs on top of this loam. */
    public static boolean hasRoom(ServerLevel level, BlockPos loamPos) {
        return isFree(level, loamPos.above()) && isFree(level, loamPos.above(2));
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(ModTags.SPAWN_SPACE_OK)
                || (state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty());
    }

    private SpawnService() {}
}
