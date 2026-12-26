package dev.blightworks.client;

import dev.blightworks.Blightworks;
import dev.blightworks.item.BlightLensItem;
import dev.blightworks.lens.LensNetwork;
import dev.blightworks.lens.LensReport;
import dev.blightworks.lens.LensWear;
import dev.blightworks.registry.ModTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The worn monocle's glance: while a player wears the Blight Lens (or the Lensed Goggles) and looks at loam, a small
 * panel next to the crosshair shows darkness, headroom, crowding and the three likeliest mobs. The server is asked
 * when the target changes and once a second while it stays the same.
 */
public final class LensOverlay {
    public static final Identifier LAYER = Identifier.fromNamespaceAndPath(Blightworks.MODID, "lens_overlay");
    private static final String KEY = "blightworks.lens.hud.";
    private static final int REFRESH_TICKS = 20;
    private static final long STALE_MS = 3000L;

    private static BlockPos asked;
    private static int sinceAsked;
    private static LensNetwork.Reply shown;
    private static List<ClientTooltipComponent> panel = List.of();

    private LensOverlay() {}

    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, LAYER, LensOverlay::render);
    }

    /** NeoForge ClientTickEvent.Post: ask the server about the looked-at loam block. */
    public static void onClientTick(ClientTickEvent.Post event) {
        BlockPos target = target();
        if (target == null) {
            asked = null;
            return;
        }
        sinceAsked++;
        if (!target.equals(asked) || sinceAsked >= REFRESH_TICKS) {
            asked = target.immutable();
            sinceAsked = 0;
            LensNetwork.ask(asked);
        }
    }

    /** The loam block under the crosshair, if the player wears the Lens; else null. */
    private static BlockPos target() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null || !LensWear.isWearingLens(mc.player)) {
            return null;
        }
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos pos = blockHit.getBlockPos();
        return mc.level.getBlockState(pos).is(ModTags.LOAM) ? pos : null;
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) {
            return;
        }
        BlockPos target = target();
        LensNetwork.Reply reply = LensNetwork.LensClientState.latest;
        if (target == null || reply == null || !reply.report().pos().equals(target)
                || System.currentTimeMillis() - LensNetwork.LensClientState.receivedAt > STALE_MS) {
            return;
        }
        if (reply != shown) {
            shown = reply;
            panel = panel(reply).stream().map(c -> ClientTooltipComponent.create(c.getVisualOrderText())).toList();
        }
        int x = graphics.guiWidth() / 2 + 14;
        int y = graphics.guiHeight() / 2 - 10;
        graphics.tooltip(mc.font, panel, x, y, DefaultTooltipPositioner.INSTANCE, null);
    }

    private static List<Component> panel(LensNetwork.Reply reply) {
        LensReport r = reply.report();
        List<Component> lines = new ArrayList<>();
        lines.add(BuiltInRegistries.BLOCK.getValue(r.block()).getName().copy().withStyle(ChatFormatting.GOLD));
        if (!r.active()) {
            lines.add(tr("off").withStyle(ChatFormatting.RED));
        }
        MutableComponent status = r.dark() ? tr("dark").withStyle(ChatFormatting.GREEN)
                : r.gloom() ? tr("gloom").withStyle(ChatFormatting.DARK_PURPLE)
                : tr("bright", r.light()).withStyle(ChatFormatting.RED);
        status.append(Component.literal("  ")).append(r.room() ? tr("room").withStyle(ChatFormatting.GREEN)
                : tr("cramped").withStyle(ChatFormatting.RED));
        lines.add(status);
        lines.add(tr("crowd", r.near(), r.cap()).withStyle(r.near() >= r.cap() ? ChatFormatting.RED : ChatFormatting.GRAY));
        if (r.candidates().isEmpty()) {
            lines.add(tr("none").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            for (LensReport.Candidate c : r.candidates()) {
                lines.add(BlightLensItem.candidateLine(c));
            }
            if (reply.total() > r.candidates().size()) {
                lines.add(tr("more", reply.total() - r.candidates().size()).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        return lines;
    }

    private static MutableComponent tr(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }
}
