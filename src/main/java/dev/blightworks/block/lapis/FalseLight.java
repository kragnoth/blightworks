package dev.blightworks.block.lapis;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * "False light" (the Random Things / Irregular Implements Lapis Lamp idea, written fresh here): the block reports
 * light only to the CLIENT's light engine. The server computes it as dark, so mob spawning, Mob Rules, Grave Loam's
 * light gate and every other game rule see darkness, while players see glowstone-level light.
 *
 * <p>Works with Sodium/Embeddium/Iris because it goes through the client's real light engine (they read its data)
 * rather than any rendering code. The server keeps sending its own (dark) light data and overwrites the client's;
 * the blocks re-check their light from {@code animateTick} (client, nearby blocks only) to light up again.
 */
final class FalseLight {
    static final int LEVEL = 15; // glowstone

    private FalseLight() {}

    /** True only when the light engine asking belongs to a client world. */
    static boolean onClient(BlockGetter getter) {
        if (getter instanceof Level level) {
            return level.isClientSide();
        }
        if (getter instanceof LevelChunk chunk) {
            return chunk.getLevel().isClientSide();
        }
        return false; // worldgen / proto chunks / unknown: server rules, no light
    }
}
