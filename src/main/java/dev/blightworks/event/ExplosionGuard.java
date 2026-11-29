package dev.blightworks.event;

import dev.blightworks.Blightworks;
import dev.blightworks.config.BlightConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * Every Blightworks block survives explosions set off by mobs: creepers (charged too), and anything a mob is
 * behind, such as ghast fireballs, wither skulls and modded exploding mobs ({@code getIndirectSourceEntity} is a
 * {@link Mob}). Explosions a player is behind (TNT they lit, crystals they hit) and sourceless ones (beds, respawn
 * anchors) still break them normally. Done by filtering the affected-block list, not by raising blast resistance,
 * so this changes nothing else. Entities in the blast (mobs on the belt) are still hurt.
 */
public final class ExplosionGuard {
    private ExplosionGuard() {}

    public static void onDetonate(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        if (level.isClientSide || !BlightConfig.mobExplosionProof()
                || !(event.getExplosion().getIndirectSourceEntity() instanceof Mob)) {
            return;
        }
        event.getAffectedBlocks().removeIf(pos -> Blightworks.MODID.equals(
                BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getNamespace()));
    }
}
