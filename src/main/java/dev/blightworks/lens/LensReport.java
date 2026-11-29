package dev.blightworks.lens;

import dev.blightworks.blight.BlightService;
import dev.blightworks.block.GraveLoamBlock;
import dev.blightworks.block.gloom.Gloom;
import dev.blightworks.block.loam.LoamKind;
import dev.blightworks.block.loam.LoamVariantBlock;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.spawn.SpawnService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * What the Blight Lens sees on one loam block. Built on the server (only it knows spawn lists, structures and
 * caps), shown in chat by the held Lens and, trimmed down, on the worn monocle's overlay.
 *
 * @param candidates every possible mob with its chance (0..1), most likely first
 */
public record LensReport(BlockPos pos, ResourceLocation block, boolean active, int light, int gate, boolean gloom,
        boolean room, int near, int cap, List<Candidate> candidates) {

    public record Candidate(ResourceLocation type, float chance) {}

    public boolean dark() {
        return light <= gate;
    }

    @Nullable
    public static LoamKind kindOf(BlockState state) {
        if (state.getBlock() instanceof GraveLoamBlock) {
            return LoamKind.GRAVE;
        }
        if (state.getBlock() instanceof LoamVariantBlock variant) {
            return variant.kind();
        }
        return null;
    }

    /** Null if the block is not loam. */
    @Nullable
    public static LensReport compute(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        LoamKind kind = kindOf(state);
        if (kind == null) {
            return null;
        }
        boolean active = BlightConfig.SPAWNING_ENABLED.get() && !BlightConfig.isDimensionBlacklisted(level)
                && level.getDifficulty() != Difficulty.PEACEFUL;
        int light = level.getMaxLocalRawBrightness(pos.above());
        List<Candidate> candidates = new ArrayList<>();
        Map<EntityType<?>, Double> chances = SpawnService.candidates(level, pos, kind);
        chances.entrySet().stream()
                .sorted(Map.Entry.<EntityType<?>, Double>comparingByValue().reversed())
                .forEach(e -> candidates.add(new Candidate(BuiltInRegistries.ENTITY_TYPE.getKey(e.getKey()),
                        e.getValue().floatValue())));
        return new LensReport(pos.immutable(), BuiltInRegistries.BLOCK.getKey(state.getBlock()), active, light,
                BlightConfig.LIGHT_GATE.get(), Gloom.covers(level, pos), SpawnService.hasRoom(level, pos),
                BlightService.countLooseNear(level, pos, BlightConfig.LOCAL_RADIUS.get()),
                BlightConfig.MAX_LOOSE_MOBS.get(), candidates);
    }

    /** Network form, capped at {@code maxCandidates} (the overlay only shows a few). */
    public void write(FriendlyByteBuf buf, int maxCandidates) {
        buf.writeBlockPos(pos);
        buf.writeResourceLocation(block);
        buf.writeBoolean(active);
        buf.writeVarInt(light);
        buf.writeVarInt(gate);
        buf.writeBoolean(gloom);
        buf.writeBoolean(room);
        buf.writeVarInt(near);
        buf.writeVarInt(cap);
        int n = Math.min(maxCandidates, candidates.size());
        buf.writeVarInt(n);
        buf.writeVarInt(candidates.size());
        for (int i = 0; i < n; i++) {
            buf.writeResourceLocation(candidates.get(i).type());
            buf.writeFloat(candidates.get(i).chance());
        }
    }

    /** Reads the network form; {@code totalOut[0]} receives how many candidates there were before trimming. */
    public static LensReport read(FriendlyByteBuf buf, int[] totalOut) {
        BlockPos pos = buf.readBlockPos();
        ResourceLocation block = buf.readResourceLocation();
        boolean active = buf.readBoolean();
        int light = buf.readVarInt();
        int gate = buf.readVarInt();
        boolean gloom = buf.readBoolean();
        boolean room = buf.readBoolean();
        int near = buf.readVarInt();
        int cap = buf.readVarInt();
        int n = buf.readVarInt();
        totalOut[0] = buf.readVarInt();
        List<Candidate> candidates = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            candidates.add(new Candidate(buf.readResourceLocation(), buf.readFloat()));
        }
        return new LensReport(pos, block, active, light, gate, gloom, room, near, cap, candidates);
    }
}
