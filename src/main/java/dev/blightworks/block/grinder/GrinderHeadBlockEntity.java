package dev.blightworks.block.grinder;

import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Server logic of the Grinder Head. Every {@code grinder.hitIntervalTicks} ticks, while turning at 16 RPM or more,
 * it damages living entities touching the disc drum (the head's cell plus 0.45 blocks around it, perpendicular to the axle). Damage steps up every 16 RPM, see {@link #damageFor}.
 * Damage is dealt by a fake player so XP and player-only drops are produced; see {@link GrinderService}.
 */
public class GrinderHeadBlockEntity extends SimpleKineticBlockEntity {
    public GrinderHeadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GRINDER_HEAD.get(), pos, state);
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
        // the head's own cell, reaching 0.45 out sideways (perpendicular to the axle) so mobs pressed against the discs are caught
        Direction.Axis axle = getBlockState().getValue(GrinderHeadBlock.AXIS);
        AABB box = new AABB(worldPosition).inflate(
                axle == Direction.Axis.X ? -0.02D : 0.45D,
                axle == Direction.Axis.Y ? -0.02D : 0.45D,
                axle == Direction.Axis.Z ? -0.02D : 0.45D);
        boolean hurtPlayers = BlightConfig.GRINDER_DAMAGES_PLAYERS.get();
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof FakePlayer)
                        && (hurtPlayers || !(e instanceof Player)));
        if (targets.isEmpty()) {
            return;
        }
        FakePlayer fake = GrinderService.fakePlayer(server);
        fake.setPos(worldPosition.getX() + 0.5D, worldPosition.getY(), worldPosition.getZ() + 0.5D);
        // Mobs: a fake-player attack, so kills count as player kills (XP, player-only loot); retaliation is filtered
        // in GrinderService.onChangeTarget. Players: an attacker-less grinder damage type, because a fake-player
        // attack on a player is refused when the server has PvP off.
        DamageSource mobSource = server.damageSources().playerAttack(fake);
        DamageSource playerSource = server.damageSources().source(GrinderService.GRINDER_DAMAGE);
        boolean hitAny = false;
        for (LivingEntity target : targets) {
            Vec3 velocity = target.getDeltaMovement();
            if (target.hurt(target instanceof Player ? playerSource : mobSource, (float) damage)) {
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
