package dev.blightworks.block.low;

import dev.blightworks.config.BlightConfig;
import net.minecraft.world.entity.item.ItemEntity;
import com.google.common.collect.MapMaker;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Entity carrying shared by belt segments and the shaft end blocks. Same pattern as Create's
 * belt: blocks only REGISTER entities from entityInside (move() re-enters it), the block entity moves them on its
 * tick. Speed = RPM / 480 blocks per tick; direction = Create's getMovementFacing rule.
 */
public final class BeltCarrier {
    /**
     * Game tick in which each entity was last moved by ANY carrier (an entity on a border touches two blocks).
     * Keyed by object identity, one map per side: {@link Entity#equals} compares network ids, and on a local
     * client the client copy and the server copy of an entity share an id, so an equals-keyed map shared by both
     * threads made one side skip moves the other side had just made. Weak keys let removed entities be collected.
     */
    private static final Map<Entity, Long> LAST_MOVED_SERVER = new MapMaker().weakKeys().makeMap();
    private static final Map<Entity, Long> LAST_MOVED_CLIENT = new MapMaker().weakKeys().makeMap();

    private final Map<Entity, int[]> passengers = new HashMap<>();
    private final Map<Entity, int[]> pending = new HashMap<>();
    private boolean moving;

    /** Create's rule (BeltBlockEntity.getMovementFacing): axis of travel and speed sign only. */
    public static Direction movementFacing(Direction.Axis axis, float speed) {
        boolean negative = speed < 0 ^ axis == Direction.Axis.X;
        return Direction.fromAxisAndDirection(axis,
                negative ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE);
    }

    /** Mobs and (configurable) players and items ride the belt. */
    public static boolean canTransport(Entity entity) {
        if (!entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player) {
            return BlightConfig.beltPushPlayers() && !player.isShiftKeyDown() && !player.getAbilities().flying;
        }
        if (entity instanceof ItemEntity) {
            return BlightConfig.beltPushItems();
        }
        return entity instanceof LivingEntity;
    }

    public void add(Entity entity) {
        int[] existing = passengers.get(entity);
        if (existing == null) {
            existing = pending.get(entity);
        }
        if (existing != null) {
            existing[0] = 0;
            return;
        }
        if (moving) {
            pending.put(entity, new int[] {0});
        } else {
            passengers.put(entity, new int[] {0});
        }
        entity.setOnGround(true);
    }

    public void clear() {
        passengers.clear();
        pending.clear();
    }

    /** @param rpm the block entity's getSpeed() */
    public void tick(Level level, BlockPos pos, float rpm, Direction.Axis axis) {
        if (level == null || passengers.isEmpty() && pending.isEmpty()) {
            return;
        }
        float speed = Math.abs(rpm / 480.0F);
        if (speed == 0.0F) {
            clear();
            return;
        }
        Direction facing = movementFacing(axis, rpm);
        long now = level.getGameTime();
        moving = true;
        try {
            Iterator<Map.Entry<Entity, int[]>> it = passengers.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<Entity, int[]> entry = it.next();
                Entity entity = entry.getKey();
                int[] contact = entry.getValue();
                if (entity.isRemoved() || entity.level() != level || !canTransport(entity)
                        || contact[0] > 1) {
                    it.remove();
                    continue;
                }
                contact[0]++;
                transport(level, pos, entity, facing, speed, now);
            }
        } finally {
            moving = false;
        }
        if (!pending.isEmpty()) {
            passengers.putAll(pending);
            pending.clear();
        }
    }

    private static void transport(Level level, BlockPos pos, Entity entity, Direction facing, float speed, long now) {
        // Below the belt top (a tall mob whose head is in this cell): leave it alone.
        if (entity.getY() < pos.getY() + 0.4D) {
            return;
        }
        Map<Entity, Long> lastMoved = level.isClientSide() ? LAST_MOVED_CLIENT : LAST_MOVED_SERVER;
        Long last = lastMoved.get(entity);
        if (last != null && last == now) {
            return;
        }
        Direction.Axis lateral = facing.getClockWise().getAxis();
        double diffCenter = lateral == Direction.Axis.X
                ? pos.getX() + 0.5D - entity.getX()
                : pos.getZ() + 0.5D - entity.getZ();
        if (Math.abs(diffCenter) > 0.75D) {
            return;
        }
        lastMoved.put(entity, now);

        Vec3 movement = Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(speed);
        boolean steering = entity instanceof LivingEntity steerer && (steerer.zza != 0 || steerer.xxa != 0);
        if (!steering) {
            Vec3 centering = Vec3.atLowerCornerOf(Direction.get(Direction.AxisDirection.POSITIVE, lateral).getUnitVec3i())
                    .scale(diffCenter * Math.min(speed, 0.1D) * 4.0D);
            movement = movement.add(centering);
        }
        // Slowness II keeps riding mobs from walking off the belt.
        if (!level.isClientSide() && entity instanceof LivingEntity living && !(entity instanceof Player) && needsSlowness(living)) {
            living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 1, false, false));
        }
        entity.fallDistance = 0;
        entity.move(MoverType.SELF, movement);
        entity.setOnGround(true);
    }

    /** Renewing an effect recalculates attributes and fires an event, so not every tick. */
    private static boolean needsSlowness(LivingEntity living) {
        MobEffectInstance now = living.getEffect(MobEffects.SLOWNESS);
        return now == null || now.getAmplifier() < 1 || now.getAmplifier() == 1 && now.endsWithin(5);
    }

    // ---- block-side hooks ----

    public static void onEntityInside(Level level, BlockPos pos, Entity entity) {
        if (!canTransport(entity)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof BeltCarrying carrying) {
            carrying.beltCarrier().add(entity);
        }
    }

    public static void onFallOn(BlockGetter getter, Entity entity) {
        if (!(getter instanceof Level level)) {
            return;
        }
        BlockPos at = entity.blockPosition();
        if (level.getBlockEntity(at) instanceof BeltCarrying) {
            onEntityInside(level, at, entity);
        } else if (level.getBlockEntity(at.below()) instanceof BeltCarrying) {
            onEntityInside(level, at.below(), entity);
        }
    }
}
