package dev.blightworks.block.low;

/** Implemented by every block entity that carries entities on its top (belt segments and shaft end blocks). */
public interface BeltCarrying {
    BeltCarrier beltCarrier();
}
