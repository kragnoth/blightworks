package dev.blightworks.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * "Blighted": a marker effect so players can tell blighted mobs apart. It does nothing by itself; the blight data
 * attachment stays the source of truth (bonuses, lifetime, caps). Vanilla syncs effect particles to every client, so
 * the sickly green swirl shows on any server and renderer, and Jade/WTHIT list it with its remaining time.
 */
public class BlightedEffect extends MobEffect {
    public static final int COLOR = 0x5A7A2A; // dark sickly green, like the loam flecks

    public BlightedEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }
}
