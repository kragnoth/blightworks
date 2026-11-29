package dev.blightworks.block;

import com.mojang.serialization.MapCodec;
import dev.blightworks.block.loam.LoamConversion;
import dev.blightworks.block.loam.LoamKind;
import dev.blightworks.config.BlightConfig;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import dev.blightworks.registry.ModTags;
import dev.blightworks.spawn.SpawnService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Grave Loam: spreading dark soil. Never a vanilla spawn platform (isValidSpawn stays false).
 *
 * <p>Stage 2 behavior (legacy spec 5.2.2-5.2.3, daylight burn deliberately removed):
 * <ul>
 *   <li>Random tick ("slow"): dark gate, then 4 random samples in the 5x5x5 cube.</li>
 *   <li>Scheduled tick ("burst"): all 45 cells (3x5x3), light ignored, each conversion
 *       schedules its own burst 2..10 ticks later, so it cascades.</li>
 *   <li>Reach is limited by {@code decay}: a new block gets (lowest neighbor decay) + 1..2, max 15.</li>
 * </ul>
 * A block at decay 15 cannot seed anything (needs a neighbor below 15), so it skips work entirely.
 */
public class GraveLoamBlock extends Block {
    public static final MapCodec<GraveLoamBlock> CODEC = simpleCodec(GraveLoamBlock::new);
    public static final IntegerProperty DECAY = IntegerProperty.create("decay", 0, 15);
    public static final int MAX_DECAY = 15;
    /** Max light-block value allowed in the space above a spread target. */
    private static final int MAX_ABOVE_OPACITY = 2;

    public GraveLoamBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DECAY, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DECAY);
    }

    /** Slimeball / magma cream / chorus fruit: convert this patch into a variant (see LoamConversion). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        return LoamConversion.tryConvert(stack, state, level, pos, player, hitResult);
    }

    /** Used by Witherbile: place a decay-0 block and queue the burst tick. */
    public void placeAndBurst(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, defaultBlockState());
        level.scheduleTick(pos, this, 1);
    }

    // ---- ticking: cheapest checks first ----

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (BlightConfig.isDimensionBlacklisted(level)) {
            return;
        }
        // Dark gate: one light read.
        if (level.getMaxLocalRawBrightness(pos.above()) > BlightConfig.LIGHT_GATE.get()) {
            return;
        }
        // Max-decay (edge) loam no longer spreads, but it STILL spawns (v0.8.1: edge loam used to be inert).
        if (state.getValue(DECAY) >= MAX_DECAY || !BlightConfig.SPREAD_ENABLED.get()) {
            SpawnService.tryLoamSpawn(level, pos, random, LoamKind.GRAVE);
            return;
        }
        for (BlockPos sample : BlockPos.randomInCube(random, 4, pos, 2)) {
            // The iterable reuses one mutable pos; trySpread must not retain it (it doesn't).
            if (trySpread(level, sample, random, false)) {
                return; // spreading suppresses spawning this tick
            }
        }
        // Dark gate already passed above; hand off to the spawn pipeline.
        SpawnService.tryLoamSpawn(level, pos, random, LoamKind.GRAVE);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(DECAY) >= MAX_DECAY || BlightConfig.isDimensionBlacklisted(level)) {
            return;
        }
        // Burst: 3 wide, 5 tall, 3 deep around this block. Light is ignored on this path.
        for (BlockPos target : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, 2, 1))) {
            trySpread(level, target, random, true);
        }
    }

    private boolean trySpread(ServerLevel level, BlockPos target, RandomSource random, boolean burst) {
        if (!level.isLoaded(target)) {
            return false;
        }
        BlockState current = level.getBlockState(target);
        if (current.is(this) || !current.is(ModTags.GRAVE_LOAM_REPLACEABLE)) {
            return false;
        }
        // Space above must be near-transparent. Belts will be built with lightBlock 0 so they pass.
        BlockPos above = target.above();
        if (level.getBlockState(above).getLightBlock(level, above) > MAX_ABOVE_OPACITY) {
            return false;
        }
        int decay = decayFor(level, target, random);
        if (decay > MAX_DECAY) {
            return false;
        }
        // Immutable copy: the caller's pos may be a shared mutable.
        BlockPos immutable = target.immutable();
        if (!isSpreadAllowed(level, immutable)) {
            return false;
        }
        level.setBlockAndUpdate(immutable, defaultBlockState().setValue(DECAY, decay));
        if (burst) {
            level.scheduleTick(immutable, this, 2 + random.nextInt(9)); // 2..10 ticks
        }
        return true;
    }

    /**
     * Claim/protection hook: post a place event with no entity, as for other automated block changes.
     * A claim mod that cancels it stops the spread. Cost is one event post per conversion.
     */
    private static boolean isSpreadAllowed(ServerLevel level, BlockPos target) {
        if (!BlightConfig.RESPECT_PROTECTION.get()) {
            return true;
        }
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, target);
        BlockEvent.EntityPlaceEvent event =
                new BlockEvent.EntityPlaceEvent(snapshot, level.getBlockState(target.below()), null);
        NeoForge.EVENT_BUS.post(event);
        return !event.isCanceled();
    }

    /** Lowest decay among Grave Loam in the 3x3x3 cube, plus 1 or 2. No loam nearby yields 16+ (rejected). */
    private int decayFor(ServerLevel level, BlockPos target, RandomSource random) {
        int lowest = MAX_DECAY;
        for (BlockPos p : BlockPos.betweenClosed(target.offset(-1, -1, -1), target.offset(1, 1, 1))) {
            BlockState s = level.getBlockState(p);
            if (s.is(this)) {
                lowest = Math.min(lowest, s.getValue(DECAY));
            }
        }
        return lowest + 1 + random.nextInt(2);
    }
}
