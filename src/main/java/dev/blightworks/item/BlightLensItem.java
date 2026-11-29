package dev.blightworks.item;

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
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Blight Lens: a snooty brass monocle. Use it on any loam block and it reports, with appropriate disdain, what
 * could spawn on that block (with chances, structure spawn lists included), how dark it is, whether there is room,
 * and how crowded the neighbourhood already is. Reads only; changes nothing.
 */
public class BlightLensItem extends Item {
    private static final String KEY = "item.blightworks.blight_lens.";
    private static final int MAX_LINES = 12;

    public BlightLensItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        LoamKind kind = kindOf(state);
        if (kind == null) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() != null) {
            report(level, context.getClickedPos(), state, kind, context.getPlayer());
            level.playSound(null, context.getClickedPos(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private static LoamKind kindOf(BlockState state) {
        if (state.getBlock() instanceof GraveLoamBlock) {
            return LoamKind.GRAVE;
        }
        if (state.getBlock() instanceof LoamVariantBlock variant) {
            return variant.kind();
        }
        return null;
    }

    private static void report(ServerLevel level, BlockPos pos, BlockState state, LoamKind kind, Player player) {
        List<Component> lines = new ArrayList<>();
        int quip = level.random.nextInt(3);
        lines.add(tr("header." + quip, state.getBlock().getName()).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));

        // why it might not spawn at all
        if (!BlightConfig.SPAWNING_ENABLED.get() || BlightConfig.isDimensionBlacklisted(level)) {
            lines.add(tr("disabled").withStyle(ChatFormatting.RED));
        } else if (level.getDifficulty() == Difficulty.PEACEFUL) {
            lines.add(tr("peaceful").withStyle(ChatFormatting.RED));
        }

        // darkness
        int light = level.getMaxLocalRawBrightness(pos.above());
        int gate = BlightConfig.LIGHT_GATE.get();
        if (light <= gate) {
            lines.add(tr("dark", light, gate).withStyle(ChatFormatting.GREEN));
        } else if (Gloom.covers(level, pos)) {
            lines.add(tr("gloom", light).withStyle(ChatFormatting.DARK_PURPLE));
        } else {
            lines.add(tr("bright", light, gate).withStyle(ChatFormatting.RED));
        }

        // room and crowding
        lines.add(SpawnService.hasRoom(level, pos)
                ? tr("room").withStyle(ChatFormatting.GREEN)
                : tr("cramped").withStyle(ChatFormatting.RED));
        int near = BlightService.countLooseNear(level, pos, BlightConfig.LOCAL_RADIUS.get());
        int cap = BlightConfig.MAX_LOOSE_MOBS.get();
        lines.add(tr("crowd", near, cap).withStyle(near >= cap ? ChatFormatting.RED : ChatFormatting.GRAY));

        // candidates
        Map<EntityType<?>, Double> candidates = SpawnService.candidates(level, pos, kind);
        if (candidates.isEmpty()) {
            lines.add(tr("none").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            lines.add(tr("candidates").withStyle(ChatFormatting.GOLD));
            candidates.entrySet().stream()
                    .sorted(Map.Entry.<EntityType<?>, Double>comparingByValue().reversed())
                    .limit(MAX_LINES)
                    .forEach(e -> lines.add(Component.literal("  ")
                            .append(e.getKey().getDescription().copy().withStyle(ChatFormatting.WHITE))
                            .append(Component.literal(String.format(" %.0f%%", e.getValue() * 100.0D))
                                    .withStyle(ChatFormatting.GRAY))));
            if (candidates.size() > MAX_LINES) {
                lines.add(tr("more", candidates.size() - MAX_LINES).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        for (Component line : lines) {
            player.sendSystemMessage(line);
        }
    }

    private static MutableComponent tr(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }
}
