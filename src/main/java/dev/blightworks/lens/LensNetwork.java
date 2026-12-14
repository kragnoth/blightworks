package dev.blightworks.lens;

import dev.blightworks.Blightworks;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The worn monocle's overlay: the client asks about the loam block it is looking at, the server answers with a
 * trimmed {@link LensReport}. Only answered for players actually wearing the Lens, within reach of the block.
 */
public final class LensNetwork {
    /** Candidates sent for the overlay. */
    public static final int OVERLAY_CANDIDATES = 3;
    private static final double MAX_DISTANCE_SQR = 24.0D * 24.0D;

    private LensNetwork() {}

    public record Query(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Query> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Blightworks.MODID, "lens_query"));
        public static final StreamCodec<ByteBuf, Query> CODEC =
                StreamCodec.composite(BlockPos.STREAM_CODEC, Query::pos, Query::new);

        @Override
        public Type<Query> type() {
            return TYPE;
        }
    }

    /** {@code total}: how many candidates there were in all (the report carries at most {@link #OVERLAY_CANDIDATES}). */
    public record Reply(LensReport report, int total) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Blightworks.MODID, "lens_reply"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Reply> CODEC = StreamCodec.ofMember(
                (Reply reply, RegistryFriendlyByteBuf buf) -> reply.report().write(buf, OVERLAY_CANDIDATES),
                (RegistryFriendlyByteBuf buf) -> {
                    int[] total = new int[1];
                    LensReport report = LensReport.read(buf, total);
                    return new Reply(report, total[0]);
                });

        @Override
        public Type<Reply> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1").optional();
        registrar.playToServer(Query.TYPE, Query.CODEC, LensNetwork::onQuery);
        registrar.playToClient(Reply.TYPE, Reply.CODEC, LensNetwork::onReply);
    }

    private static void onQuery(Query query, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = query.pos();
        if (!LensWear.isWearingLens(player) || !level.isLoaded(pos)
                || player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > MAX_DISTANCE_SQR) {
            return;
        }
        LensReport report = LensReport.compute(level, pos);
        if (report != null) {
            PacketDistributor.sendToPlayer(player, new Reply(report, report.candidates().size()));
        }
    }

    /** Client side, but plain data only, so this class stays safe to load on a dedicated server. */
    private static void onReply(Reply reply, IPayloadContext context) {
        LensClientState.latest = reply;
        LensClientState.receivedAt = System.currentTimeMillis();
    }

    /** Last overlay answer (client). */
    public static final class LensClientState {
        public static volatile Reply latest;
        public static volatile long receivedAt;

        private LensClientState() {}
    }

    /** Client helper: ask about a block. */
    public static void ask(BlockPos pos) {
        ClientPacketDistributor.sendToServer(new Query(pos.immutable()));
    }
}
