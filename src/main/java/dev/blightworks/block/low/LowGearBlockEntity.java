package dev.blightworks.block.low;

import dev.blightworks.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kinetic block entity of the Low Shaft with Gear. Deliberately a plain KineticBlockEntity and NOT Create's
 * GearboxBlockEntity: Create's RotationPropagator gives gearboxes a bevel rule that makes two opposite axle stubs
 * turn opposite ways when fed from the side-perpendicular face. Here every connected shaft face gets ratio 1, so a
 * feed from below turns both axle stubs the same way and lanes can chain out of both sides in one travel
 * direction. Reversing the source reverses everything.
 */
public class LowGearBlockEntity extends KineticBlockEntity implements BeltCarrying {
    private final BeltCarrier carrier = new BeltCarrier();

    public LowGearBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LOW_GEAR.get(), pos, state);
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo,
            BlockPos diff, boolean connectedViaAxes, boolean connectedViaCogs) {
        return LowBeltBlockEntity.link(stateFrom, stateTo, diff);
    }

    @Override
    public BeltCarrier beltCarrier() {
        return carrier;
    }

    @Override
    public void tick() {
        super.tick();
        carrier.tick(level, worldPosition, getSpeed(), LowBeltBlockEntity.endTravelAxis(getBlockState()));
    }

    /** SmartBlockEntity.setRemoved() is final; its hook is remove(). */
    @Override
    public void remove() {
        super.remove();
        carrier.clear();
    }
}
