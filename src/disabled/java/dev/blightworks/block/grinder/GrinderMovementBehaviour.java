package dev.blightworks.block.grinder;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ActorVisual;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import dev.blightworks.client.render.GrinderContraptionRenderer;
import dev.blightworks.client.visual.GrinderActorVisual;
import dev.blightworks.config.BlightConfig;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jspecify.annotations.Nullable;

/**
 * The Grinder Head as a contraption actor (bearing, gantry, piston, train). While the contraption moves, the discs
 * spin and hit living things in and around the head's cell every {@code grinder.hitIntervalTicks} ticks for
 * {@code grinder.contraptionDamage}. Kills count as player kills like a placed head; their drops and XP nuggets go
 * into the contraption's storage (chests, barrels, vaults on it), and whatever does not fit drops at the mob.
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
        double damage = BlightConfig.GRINDER_CONTRAPTION_DAMAGE.get();
        if (damage <= 0.0D) {
            return;
        }
        AbstractContraptionEntity carrier = context.contraption.entity;
        AABB box = AABB.ofSize(context.position, 1.0D + 2 * REACH, 1.0D + 2 * REACH, 1.0D + 2 * REACH);
        boolean hurtPlayers = BlightConfig.GRINDER_DAMAGES_PLAYERS.get();
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof FakePlayer)
                        && (hurtPlayers || !(e instanceof Player))
                        && (carrier == null || !e.isPassengerOfSameVehicle(carrier) && e.getRootVehicle() != carrier));
        if (targets.isEmpty()) {
            return;
        }
        FakePlayer fake = GrinderService.fakePlayer(server);
        fake.setPos(context.position.x, context.position.y - 0.5D, context.position.z);
        DamageSource mobSource = server.damageSources().playerAttack(fake);
        DamageSource playerSource = server.damageSources().source(GrinderService.GRINDER_DAMAGE);
        GrinderService.KillSink sink = new ContraptionSink(context);
        boolean hitAny = false;
        for (LivingEntity target : targets) {
            Vec3 velocity = target.getDeltaMovement();
            GrinderService.noteHit(target, sink); // before the hit: a killing blow drops loot inside hurtServer
            if (target.hurtServer(server, target instanceof Player ? playerSource : mobSource, (float) damage)) {  // PORT~ 0.89 applied rename: hurt -> hurtServer (check) | 0.89 applied args: + -> server,  (check)
                hitAny = true;
                target.setDeltaMovement(velocity);
                target.invulnerableTime = 0;
            }
        }
        if (hitAny) {
            Vec3 c = context.position;
            server.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 6, 0.25D, 0.25D, 0.25D, 0.15D);
            server.playSound(null, BlockPos.containing(c), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F,
                    1.0F + server.random.nextFloat() * 0.3F);  // PORT? 0.97 Level.random : RandomSource still works (callers_moved); vanilla uses Level.getRandom() -> RandomSource [callsite 128.5/146]
        }
    }

    /** The contraption's combined item storage, while the contraption still exists. */
    private record ContraptionSink(MovementContext context) implements GrinderService.KillSink {
        @Override
        public ItemStack store(ItemStack stack) {
            AbstractContraptionEntity entity = context.contraption == null ? null : context.contraption.entity;
            if (entity == null || !entity.isAlive()) {
                return stack;
            }
            try {
                return ItemHelper.insertItemStacked(context.contraption.getStorage().getAllItems(), stack, false);
            } catch (IllegalStateException notReady) {
                return stack;
            }
        }
    }

    /** The discs and shaft are drawn by the actor visual (or the fallback renderer) so they can spin. */
    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld, ContraptionMatrices matrices,
            MultiBufferSource buffer) {
        if (!VisualizationManager.supportsVisualization(context.world)) {
            GrinderContraptionRenderer.render(context, renderWorld, matrices, buffer);
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    @Nullable
    public ActorVisual createVisual(VisualizationContext visualizationContext, VirtualRenderWorld simulationWorld,
            MovementContext movementContext) {
        return new GrinderActorVisual(visualizationContext, simulationWorld, movementContext);
    }
}
