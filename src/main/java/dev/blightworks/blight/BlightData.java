package dev.blightworks.blight;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * State carried by a blighted mob (attachment {@code blightworks:blighted}).
 * LOOSE (cargo=false): free-roaming, counted in the roster, expires at {@code deadline} (game time).
 * CARGO (cargo=true): reserved for belt cargo: no lifetime, uncounted. Not produced at present.
 */
public record BlightData(boolean cargo, long deadline) {
    public static final MapCodec<BlightData> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.fieldOf("cargo").forGetter(BlightData::cargo),
            Codec.LONG.fieldOf("deadline").forGetter(BlightData::deadline)
    ).apply(i, BlightData::new));
    public static final Codec<BlightData> CODEC = MAP_CODEC.codec();

    /** Default for the attachment builder only. Always check hasData() before reading. */
    public static final BlightData NONE = new BlightData(false, 0L);
}
