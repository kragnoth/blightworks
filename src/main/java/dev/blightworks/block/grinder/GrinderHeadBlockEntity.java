package dev.blightworks.block.grinder;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Server logic of the Grinder Head. Every {@code grinder.hitIntervalTicks} ticks, while turning at 16 RPM or more,
 * it damages living entities in the cell in front of it (two blocks tall for horizontal facings, so a mob standing
 * on a half-slab belt beside or below the head is caught). Damage steps up every 16 RPM, see {@link #damageFor}.
 * Damage is dealt by a fake player so XP and player-only drops are produced; see {@link GrinderService}.
 */
public class GrinderHeadBlockEntity extends KineticBlockEntity {
    public GrinderHeadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GRINDER_HEAD.get(), pos, state);
    }

    @Override
    protected boolean isNoisy() {
        return false;
    }

    /** 0 below 16 RPM; 2 at 16 ... 7 at 256 in 16 linear steps; then +0.5 per further 16 RPM (all configurable). */
    public static double damageFor(float rpm) {
        int step = (int) (Math.abs(rpm) / 16.0F);
        if (step < 1) {
            return 0.0D;
        }
        double at16 = BlightConfig.GRINDER_DAMAGE_AT_16.get();
        double at256 = BlightConfig.GRINDER_DAMAGE_AT_256.get();
        if (step <= 16) {
            return at16 + (at256 - at16) * (step - 1) / 15.0D;
        }
        return at256 + (step - 16) * BlightConfig.GRINDER_DAMAGE_PER_STEP_BEYOND.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server) || isOverStressed()) {
            return;
        }
        if (server.getGameTime() % BlightConfig.GRINDER_HIT_INTERVAL.get() != 0) {
            return;
        }
        double damage = damageFor(getSpeed());
        if (damage <= 0.0D) {
            return;
        }
        Direction facing = getBlockState().getValue(GrinderHeadBlock.FACING);
        BlockPos front = worldPosition.relative(facing);
        // the cell in front, reaching half a block back into the head so mobs pressed against the discs are caught
        AABB box = new AABB(front).inflate(-0.02D)
                .expandTowards(-facing.getStepX() * 0.5D, -facing.getStepY() * 0.5D, -facing.getStepZ() * 0.5D);
        if (facing.getAxis().isHorizontal()) {
            box = box.expandTowards(0.0D, 1.0D, 0.0D);
        }
        boolean hurtPlayers = BlightConfig.GRINDER_DAMAGES_PLAYERS.get();
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof FakePlayer)
                        && (hurtPlayers || !(e instanceof Player)));
        if (targets.isEmpty()) {
            return;
        }
        FakePlayer fake = GrinderService.fakePlayer(server);
        fake.setPos(worldPosition.getX() + 0.5D, worldPosition.getY(), worldPosition.getZ() + 0.5D);
        boolean hitAny = false;
        for (LivingEntity target : targets) {
            Vec3 velocity = target.getDeltaMovement();
            if (target.hurt(server.damageSources().playerAttack(fake), (float) damage)) {
                hitAny = true;
                // no knockback (it would throw mobs off the belt) and let our own interval decide the next hit
                target.setDeltaMovement(velocity);
                target.invulnerableTime = 0;
            }
        }
        if (hitAny) {
            Vec3 c = box.getCenter();
            server.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 6, 0.25D, 0.25D, 0.25D, 0.15D);
            server.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F,
                    1.0F + server.random.nextFloat() * 0.3F);
        }
    }
}
