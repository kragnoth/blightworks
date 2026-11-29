package dev.blightworks.spawn;

import dev.blightworks.blight.BlightService;
import dev.blightworks.block.loam.LoamKind;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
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
import java.util.List;
import java.util.Optional;

/**
 * Grave Loam spawn pipeline (design 5.1). Deliberately does NOT use vanilla's SpawnPlacements
 * floor check: the floor is Grave Loam by definition and isValidSpawn stays false.
 *
 * <p>Compatibility: spawns use {@link MobSpawnType#SPAWNER}, fire the NeoForge PositionCheck event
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
        // 7. create and position BEFORE finalize (fixes legacy D4)
        Entity entity = type.create(level);
        if (!(entity instanceof Mob mob)) {
            if (entity != null) {
                entity.discard();
            }
            return;
        }
        // Stand on top of whatever thin collision is in the space (a belt, later), else on the loam surface.
        VoxelShape floor = level.getBlockState(spawnPos).getCollisionShape(level, spawnPos);
        double y = spawnPos.getY() + (floor.isEmpty() ? 0.0D : floor.max(Direction.Axis.Y));
        mob.moveTo(spawnPos.getX() + 0.5D, y, spawnPos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);

        // 6. position check: fire the event, honor FAIL, but skip vanilla's floor rules.
        MobSpawnEvent.PositionCheck check = new MobSpawnEvent.PositionCheck(mob, level, MobSpawnType.SPAWNER, null);
        NeoForge.EVENT_BUS.post(check);
        if (check.getResult() == MobSpawnEvent.PositionCheck.Result.FAIL) {
            return;
        }
        if (!level.noCollision(mob) || !mob.checkSpawnObstruction(level)) {
            return;
        }
        // 8. finalize (fires FinalizeSpawnEvent) with SPAWNER type, after positioning
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.SPAWNER, null);
        // finalizeSpawn picks a slime / magma cube size (1, 2 or 4): shrink it until it fits the space
        if (mob instanceof Slime slime) {
            while (!level.noCollision(slime) && slime.getSize() > 1) {
                slime.setSize(slime.getSize() / 2, true);
            }
            if (!level.noCollision(slime)) {
                return;
            }
        }
        // 9. blight BEFORE it joins the level (fixes legacy D6)
        BlightService.markLoose(mob, level);
        // 11. plain addFreshEntity (not WithPassengers)
        level.addFreshEntity(mob);
    }

    private static EntityType<?> pickType(ServerLevel level, BlockPos pos, RandomSource random, LoamKind kind) {
        if (kind == LoamKind.ENDER) {
            return EntityType.ENDERMAN; // Ender Loam: only endermen, any dimension
        }
        Holder<Biome> biome = level.getBiome(pos);
        WeightedRandomList<MobSpawnSettings.SpawnerData> pool = level.getChunkSource().getGenerator()
                .getMobsAt(biome, level.structureManager(), MobCategory.MONSTER, pos);
        pool = EventHooks.getPotentialSpawns(level, MobCategory.MONSTER, pos, pool);
        // the variant's own mob joins the biome pool and is exempt from the blacklist
        EntityType<?> extra = switch (kind) {
            case SLIME -> EntityType.SLIME;
            case MAGMA -> level.dimension() == Level.NETHER ? EntityType.MAGMA_CUBE : null;
            default -> null;
        };
        if (extra != null) {
            List<MobSpawnSettings.SpawnerData> entries = new ArrayList<>(pool.unwrap());
            entries.add(new MobSpawnSettings.SpawnerData(extra, BlightConfig.VARIANT_MOB_WEIGHT.get(), 1, 1));
            pool = WeightedRandomList.create(entries);
        }
        if (pool.isEmpty()) {
            return null;
        }
        for (int i = 0; i < TYPE_PICK_TRIES; i++) {
            Optional<MobSpawnSettings.SpawnerData> pick = pool.getRandom(random);
            if (pick.isPresent() && (pick.get().type == extra || !pick.get().type.is(ModTags.GRAVE_LOAM_BLACKLIST))) {
                return pick.get().type;
            }
        }
        return null;
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(ModTags.SPAWN_SPACE_OK)
                || (state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty());
    }

    private SpawnService() {}
}
