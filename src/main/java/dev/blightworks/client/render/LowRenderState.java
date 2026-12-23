package dev.blightworks.client.render;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Everything the low-belt / grinder renderers read from the block entity, captured in extract. */
public class LowRenderState extends BlockEntityRenderState {
    public BlockState state;
    public float speed;
    /** Create render time (ticks, wrapped), for the belt scroll. */
    public float renderTime;
    /** Create's overstress flash on the turning parts (ARGB); -1 for none. */
    public int tint = -1;
    /** Kinetic angle (radians) about {@link #axis}. */
    public float angle;
    public Direction.Axis axis = Direction.Axis.Y;
    /** Low Shaft with Gear: angle of the DOWN input (Y axis). */
    public float yAngle;
    /** End blocks: travel axis of the belt top, or null (no belt top drawn). */
    public Direction.@Nullable Axis travel;
    /** End blocks: a belt segment joins on the negative / positive side of {@link #travel}. */
    public boolean beltNeg;
    public boolean beltPos;
    /** Belt segments: facing of the piece. */
    public Direction facing = Direction.NORTH;
}
