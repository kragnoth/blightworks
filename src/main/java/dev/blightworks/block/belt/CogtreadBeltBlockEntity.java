package dev.blightworks.block.belt;

import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlockEntities;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Controller logic of a Cogtread Belt line (Stage 5a). Only the segment with {@code drive=true} does anything:
 * it keeps a map of passengers registered by the belt blocks' entityInside and moves them every tick, the same
 * way Create's BeltBlockEntity / BeltMovementHandler do. Plain BlockEntity for now; Stage 6 turns it kinetic.
 */
public class CogtreadBeltBlockEntity extends BlockEntity {
    private static final class Passenger {
        int ticksSinceContact;
        BlockPos pos;
        BlockState state;

        Passenger(BlockPos pos, BlockState state) {
            refresh(pos, state);
        }

        void refresh(BlockPos newPos, BlockState newState) {
            ticksSinceContact = 0;
            pos = newPos.immutable();
            state = newState;
        }
    }

    private final Map<Entity, Passenger> passengers = new HashMap<>();
    /** Entities that touched a belt while the passenger map was being iterated (move() can re-enter addPassenger). */
    private final Map<Entity, Passenger> pending = new HashMap<>();
    private boolean ticking;

    public CogtreadBeltBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COGTREAD_BELT.get(), pos, state);
    }

    /** Blocks per tick along {@code facing}; negative reverses. Fixed test value until Stage 6 (RPM / 480 like Create). */
    public double getBeltSpeed() {
        return BlightConfig.beltTestSpeed();
    }

    void addPassenger(Entity entity, BlockPos pos, BlockState state) {
        Passenger existing = passengers.get(entity);
        if (existing == null) {
            existing = pending.get(entity);
        }
        if (existing != null) {
            if (existing.ticksSinceContact != 0 || pos.equals(entity.blockPosition())) {
                existing.refresh(pos, state);
            }
            return;
        }
        Passenger created = new Passenger(pos, state);
        if (ticking) {
            pending.put(entity, created);
        } else {
            passengers.put(entity, created);
        }
        entity.setOnGround(true);
    }

    public void tick() {
        if (level == null) {
            return;
        }
        if (!getBlockState().getValue(CogtreadBeltBlock.DRIVE)) {
            // Not a controller (anymore): drop anything registered while this was the line start.
            if (!passengers.isEmpty()) {
                passengers.clear();
            }
            return;
        }
        if (passengers.isEmpty()) {
            return;
        }
        double speed = getBeltSpeed();
        if (speed == 0.0D) {
            passengers.clear();
            return;
        }
        ticking = true;
        try {
            Iterator<Map.Entry<Entity, Passenger>> it = passengers.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Entity, Passenger> entry = it.next();
                Entity entity = entry.getKey();
                Passenger info = entry.getValue();
                if (entity.isRemoved() || entity.level() != level || !CogtreadBeltBlock.canTransport(entity)
                        || info.ticksSinceContact > 1) {
                    it.remove();
                    continue;
                }
                info.ticksSinceContact++;
                transport(entity, info, speed);
            }
        } finally {
            ticking = false;
        }
        if (!pending.isEmpty()) {
            passengers.putAll(pending);
            pending.clear();
        }
    }

    private void transport(Entity entity, Passenger info, double speed) {
        BlockPos pos = info.pos;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CogtreadBeltBlock)) {
            return;
        }
        // Below the belt surface (e.g. a tall mob whose head is in this cell): leave it alone.
        if (entity.getY() < pos.getY()) {
            return;
        }
        Direction facing = state.getValue(CogtreadBeltBlock.FACING);
        Direction.Axis lateral = facing.getClockWise().getAxis();
        double diffCenter = lateral == Direction.Axis.X
                ? pos.getX() + 0.5D - entity.getX()
                : pos.getZ() + 0.5D - entity.getZ();
        if (Math.abs(diffCenter) > 0.75D) {
            return;
        }

        Vec3 movement = Vec3.atLowerCornerOf(facing.getNormal()).scale(speed);
        // Nudge toward the belt's centre line unless the entity is steering itself (same rule as Create).
        boolean steering = entity instanceof LivingEntity steerer && (steerer.zza != 0 || steerer.xxa != 0);
        if (!steering) {
            Vec3 centering = Vec3.atLowerCornerOf(Direction.get(Direction.AxisDirection.POSITIVE, lateral).getNormal())
                    .scale(diffCenter * Math.min(Math.abs(speed), 0.1D) * 4.0D);
            movement = movement.add(centering);
        }

        // "Lock entities in place": non-player mobs get Slowness II so their own AI cannot out-walk the belt.
        if (!level.isClientSide && entity instanceof LivingEntity living && !(entity instanceof Player)) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 1, false, false));
        }

        entity.fallDistance = 0;
        entity.move(MoverType.SELF, movement);
        entity.setOnGround(true);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        passengers.clear();
        pending.clear();
    }
}
