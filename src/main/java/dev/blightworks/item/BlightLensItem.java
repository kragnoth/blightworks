package dev.blightworks.item;

import dev.blightworks.lens.LensReport;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Blight Lens: a snooty brass monocle. Use it on any loam block and it reports, with appropriate disdain, what
 * could spawn on that block (with chances, structure spawn lists included), how dark it is, whether there is room,
 * and how crowded the neighbourhood already is. Reads only; changes nothing.
 *
 * <p>It can be worn (helmet slot, or a Curios head slot): worn, it shows a short version of the report on screen
 * while you look at loam, and sits on your right eye.
 */
public class BlightLensItem extends Item implements Equipable {
    private static final String KEY = "item.blightworks.blight_lens.";
    private static final int MAX_LINES = 12;

    public BlightLensItem(Properties properties) {
        super(properties);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    /** Use in the air: put it on (like Create's goggles). */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if (LensReport.kindOf(state) == null) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() != null) {
            LensReport report = LensReport.compute(level, context.getClickedPos());
            if (report != null) {
                for (Component line : chatLines(report, state, level.random.nextInt(3))) {
                    context.getPlayer().sendSystemMessage(line);
                }
            }
            level.playSound(null, context.getClickedPos(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.8F, 1.3F);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private static List<Component> chatLines(LensReport report, BlockState state, int quip) {
        List<Component> lines = new ArrayList<>();
        lines.add(tr("header." + quip, state.getBlock().getName()).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        if (!report.active()) {
            lines.add(tr("disabled").withStyle(ChatFormatting.RED));
        }
        if (report.dark()) {
            lines.add(tr("dark", report.light(), report.gate()).withStyle(ChatFormatting.GREEN));
        } else if (report.gloom()) {
            lines.add(tr("gloom", report.light()).withStyle(ChatFormatting.DARK_PURPLE));
        } else {
            lines.add(tr("bright", report.light(), report.gate()).withStyle(ChatFormatting.RED));
        }
        lines.add(report.room() ? tr("room").withStyle(ChatFormatting.GREEN) : tr("cramped").withStyle(ChatFormatting.RED));
        lines.add(tr("crowd", report.near(), report.cap())
                .withStyle(report.near() >= report.cap() ? ChatFormatting.RED : ChatFormatting.GRAY));
        if (report.candidates().isEmpty()) {
            lines.add(tr("none").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            return lines;
        }
        lines.add(tr("candidates").withStyle(ChatFormatting.GOLD));
        int shown = 0;
        for (LensReport.Candidate c : report.candidates()) {
            if (shown++ >= MAX_LINES) {
                break;
            }
            lines.add(Component.literal("  ").append(candidateLine(c)));
        }
        if (report.candidates().size() > MAX_LINES) {
            lines.add(tr("more", report.candidates().size() - MAX_LINES).withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    /** "Zombie 31%", shared with the worn overlay. */
    public static MutableComponent candidateLine(LensReport.Candidate c) {
        Component name = BuiltInRegistries.ENTITY_TYPE.getOptional(c.type())
                .map(t -> t.getDescription())
                .orElse(Component.literal(c.type().toString()));
        return name.copy().withStyle(ChatFormatting.WHITE)
                .append(Component.literal(String.format(" %.0f%%", c.chance() * 100.0F)).withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent tr(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }
}
