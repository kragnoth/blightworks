package dev.blightworks.block.grinder;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import dev.blightworks.config.BlightConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The Grinder Head as a contraption actor (bearing, gantry, piston, train). While the contraption moves, the discs
 * spin and hit living things in and around the head's cell every {@code grinder.hitIntervalTicks} ticks for
 * {@code grinder.contraptionDamage}. Kills count as player kills like a placed head; their drops and XP nuggets go
 * into the head's own storage ({@link GrinderMountedStorage}), then into the contraption's (chests, barrels, vaults on
 * it), and whatever does not fit drops at the mob. The head's mob filter ({@link MobFilter}) applies as when placed.
 *
 * <p>Riders of the same contraption (seated players on a train, say) are never hit. Players elsewhere follow
 * {@code grinder.damagesPlayers}, as with a placed head.
 */
public class GrinderMovementBehaviour implements MovementBehaviour {
    /** How far the cut reaches past the head's own cell, in every direction (a placed head reaches 0.45 sideways). */
    private static final double REACH = 0.45D;

    @Override
    public void tick(MovementContext context) {
        if (!(context.world instanceof ServerLevel server) || context.position == null || context.motion == null) {
            return;
        }
        // trains are harmless for a moment after assembly, like Create's drills and saws
        if (context.contraption.entity instanceof OrientedContraptionEntity oce && oce.nonDamageTicks > 0) {
            return;
        }
        if (context.motion.lengthSqr() < 1.0E-8D || server.getGameTime() % BlightConfig.GRINDER_HIT_INTERVAL.get() != 0) {
            return;
        }
        GrinderUpgrades upgrades = GrinderUpgrades.read(context.blockEntityData);
        double damage = BlightConfig.GRINDER_CONTRAPTION_DAMAGE.get() * upgrades.blades().damage;
        if (damage <= 0.0D) {
            return;
        }
        AbstractContraptionEntity carrier = context.contraption.entity;
        double size = 1.0D + 2 * (REACH + upgrades.extraReach());
        AABB box = AABB.ofSize(context.position, size, size, size);
        int kills = GrinderService.grind(server, box, context.position, damage, context.getFilterFromBE(),
                e -> carrier == null || !e.isPassengerOfSameVehicle(carrier) && e.getRootVehicle() != carrier,
                new ContraptionSink(context, upgrades));
        if (kills > 0 && context.getItemStorage() instanceof GrinderMountedStorage own) {
            own.addKills(kills);
        }
    }

    /** The head's own storage, then the rest of the contraption's, while the contraption still exists. */
    private record ContraptionSink(MovementContext context, GrinderUpgrades upgrades) implements GrinderService.KillSink {
        @Override
        public ItemStack store(ItemStack stack) {
            AbstractContraptionEntity entity = context.contraption == null ? null : context.contraption.entity;
            if (entity == null || !entity.isAlive()) {
                return stack;
            }
            try {
                ItemStack left = context.getItemStorage() instanceof GrinderMountedStorage own ? own.store(stack) : stack;
                return ItemHandlerHelper.insertItemStacked(context.contraption.getStorage().getAllItems(), left, false);
            } catch (IllegalStateException notReady) {
                return stack;
            }
        }
    }

    /** The discs and shaft are drawn spinning by GrinderMovementRender / GrinderActorVisual (client). */
    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }
}
