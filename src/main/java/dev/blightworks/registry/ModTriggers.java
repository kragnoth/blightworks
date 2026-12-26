package dev.blightworks.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.blightworks.Blightworks;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.criterion.ContextAwarePredicate;
import net.minecraft.advancements.criterion.EntityPredicate;
import net.minecraft.advancements.criterion.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;

/** Advancement criterion {@code blightworks:done}: something this mod did, by name. */
public final class ModTriggers {
    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, Blightworks.MODID);

    public static final DeferredHolder<CriterionTrigger<?>, Done> DONE = TRIGGERS.register("done", Done::new);

    public static class Done extends SimpleCriterionTrigger<Done.Instance> {
        public record Instance(Optional<ContextAwarePredicate> player, String what) implements SimpleInstance {
            static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                    EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                    Codec.STRING.fieldOf("what").forGetter(Instance::what)).apply(i, Instance::new));
        }

        @Override
        public Codec<Instance> codec() {
            return Instance.CODEC;
        }

        void trigger(ServerPlayer player, String what) {
            trigger(player, instance -> instance.what().equals(what));
        }
    }

    public static void award(ServerPlayer player, String what) {
        DONE.get().trigger(player, what);
    }

    /** For what machines and rituals do: everyone close enough to have built or watched it. */
    public static void awardNear(ServerLevel level, BlockPos pos, double range, String what) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= range * range) {
                award(player, what);
            }
        }
    }

    private ModTriggers() {}
}
