package dev.blightworks.block.low;

import com.simibubi.create.content.kinetics.gearbox.GearboxBlockEntity;
import dev.blightworks.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kinetic block entity of the Low Shaft with Gear. Extends Create's GearboxBlockEntity ON PURPOSE: Create's
 * RotationPropagator special-cases {@code instanceof GearboxBlockEntity} to flip rotation between perpendicular
 * shaft faces, and the visual reproduces the same per-face speeds.
 */
public class LowGearBlockEntity extends GearboxBlockEntity implements BeltCarrying {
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
