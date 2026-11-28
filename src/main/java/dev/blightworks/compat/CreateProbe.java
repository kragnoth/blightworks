package dev.blightworks.compat;

import com.simibubi.create.AllDamageTypes;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlock;

/**
 * Stage 4 compile probe: touches the Create classes and fields that Stages 5-7 rely on, so a successful
 * build proves the Create 6.0.10 classpath resolves. Safe to delete once real Create code exists.
 */
public final class CreateProbe {
    private CreateProbe() {
    }

    public static String describe() {
        return KineticBlock.class.getSimpleName()
                + ", " + KineticBlockEntity.class.getSimpleName()
                + ", " + BeltBlock.class.getSimpleName()
                + ", stress registry " + BlockStressValues.IMPACTS.getClass().getSimpleName()
                + ", damage types " + AllDamageTypes.SAW.location()
                + " / " + AllDamageTypes.DRILL.location()
                + " / " + AllDamageTypes.CRUSH.location();
    }
}
