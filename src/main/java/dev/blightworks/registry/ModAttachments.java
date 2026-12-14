package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import dev.blightworks.blight.BlightData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Blightworks.MODID);

    /** Presence of this attachment == the mob is blighted. Not synced to clients yet (tint comes in the art pass). */
    public static final Supplier<AttachmentType<BlightData>> BLIGHTED = ATTACHMENTS.register("blighted",
            () -> AttachmentType.builder(() -> BlightData.NONE).serialize(BlightData.MAP_CODEC).build());

    private ModAttachments() {}
}
