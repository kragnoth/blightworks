package dev.blightworks.block.grinder;

import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Locale;
import java.util.function.Supplier;

/** What is fitted to a Grinder Head: one set of blades and one module. */
public record GrinderUpgrades(Blades blades, Module module) {
    public static final GrinderUpgrades NONE = new GrinderUpgrades(Blades.NONE, Module.NONE);

    /** Colour multiplies the plain discs' texture. */
    public enum Blades {
        NONE(1.0D, 0, 0xFFFFFFFF, () -> null),
        STEEL(1.5D, 1, 0xFF9FB4C8, () -> ModItems.STEEL_BLADES.get()),
        SHADOW(2.0D, 1, 0xFF6E5A86, () -> ModItems.SHADOW_BLADES.get()),
        RADIANT(1.5D, 3, 0xFFFFF0B8, () -> ModItems.RADIANT_BLADES.get());

        public final double damage;
        public final int looting;
        public final int colour;
        private final Supplier<Item> item;
        private final String id = name().toLowerCase(Locale.ROOT);

        Blades(double damage, int looting, int colour, Supplier<Item> item) {
            this.damage = damage;
            this.looting = looting;
            this.colour = colour;
            this.item = item;
        }

        public Item item() {
            return item.get();
        }
    }

    public enum Module {
        NONE(() -> null),
        /** Destroys the loot, doubles the experience. */
        CONDENSER(() -> ModItems.EXPERIENCE_CONDENSER.get()),
        /** Cuts a block further out. */
        WIDE(() -> ModItems.WIDE_ARBOR.get());

        private final Supplier<Item> item;
        private final String id = name().toLowerCase(Locale.ROOT);

        Module(Supplier<Item> item) {
            this.item = item;
        }

        public Item item() {
            return item.get();
        }
    }

    public double headChance() {
        return blades == Blades.SHADOW ? BlightConfig.GRINDER_HEAD_CHANCE.get() / 100.0D : 0.0D;
    }

    public boolean destroysLoot() {
        return module == Module.CONDENSER;
    }

    public int experienceFactor() {
        return module == Module.CONDENSER ? 2 : 1;
    }

    public double extraReach() {
        return module == Module.WIDE ? 1.0D : 0.0D;
    }

    public boolean complete() {
        return blades != Blades.NONE && module != Module.NONE;
    }

    void write(ValueOutput tag) {
        tag.putString("Blades", blades.id);
        tag.putString("Module", module.id);
    }

    static GrinderUpgrades read(ValueInput tag) {
        return of(tag.getStringOr("Blades", ""), tag.getStringOr("Module", ""));
    }

    /** From a head's saved data, as contraptions carry it. */
    public static GrinderUpgrades read(CompoundTag tag) {
        return tag == null ? NONE : of(tag.getStringOr("Blades", ""), tag.getStringOr("Module", ""));
    }

    private static GrinderUpgrades of(String blades, String module) {
        Blades b = Blades.NONE;
        for (Blades each : Blades.values()) {
            b = each.id.equals(blades) ? each : b;
        }
        Module m = Module.NONE;
        for (Module each : Module.values()) {
            m = each.id.equals(module) ? each : m;
        }
        return new GrinderUpgrades(b, m);
    }
}
