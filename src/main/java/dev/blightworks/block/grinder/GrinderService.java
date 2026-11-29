package dev.blightworks.block.grinder;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.stress.BlockStressValues;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlocks;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/** Shared Grinder Head plumbing: the fake player that gets kill credit, the XP-to-nugget conversion, stress. */
public final class GrinderService {
    private static final UUID FAKE_ID = UUID.nameUUIDFromBytes("blightworks:grinder".getBytes());
    private static final GameProfile PROFILE = new GameProfile(FAKE_ID, "[Blightworks Grinder]");

    public static FakePlayer fakePlayer(ServerLevel level) {
        return FakePlayerFactory.get(level, PROFILE);
    }

    /** Registers the stress impact (per RPM) with Create; reads the config lazily. */
    public static void registerStress() {
        BlockStressValues.IMPACTS.register(ModBlocks.GRINDER_HEAD.get(), BlightConfig::grinderStress);
    }

    /** Grinder kills drop Create experience nuggets instead of XP orbs (the remainder rolls as a chance). */
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (!(event.getAttackingPlayer() instanceof FakePlayer fake) || !FAKE_ID.equals(fake.getUUID())) {
            return;
        }
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        int xp = event.getDroppedExperience();
        int perNugget = BlightConfig.GRINDER_XP_PER_NUGGET.get();
        int nuggets = xp / perNugget;
        if (level.random.nextInt(perNugget) < xp % perNugget) {
            nuggets++;
        }
        event.setDroppedExperience(0);
        if (nuggets > 0) {
            level.addFreshEntity(new ItemEntity(level, event.getEntity().getX(), event.getEntity().getY() + 0.3D,
                    event.getEntity().getZ(), new ItemStack(AllItems.EXP_NUGGET.get(), nuggets)));
        }
    }

    private GrinderService() {}
}
