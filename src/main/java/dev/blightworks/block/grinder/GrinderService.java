package dev.blightworks.block.grinder;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.stress.BlockStressValues;
import dev.blightworks.Blightworks;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModTags;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/** Shared Grinder Head plumbing: the fake player that gets kill credit, aggro control, XP-to-nugget, stress. */
public final class GrinderService {
    private static final UUID FAKE_ID = UUID.nameUUIDFromBytes("blightworks:grinder".getBytes());
    private static final GameProfile PROFILE = new GameProfile(FAKE_ID, "[Blightworks Grinder]");

    /**
     * Damage type used on players (data/blightworks/damage_type/grinder.json). It has no attacker, so the server's
     * PvP setting and team rules do not block it the way a fake-player attack would be blocked.
     */
    public static final ResourceKey<DamageType> GRINDER_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "grinder"));

    public static FakePlayer fakePlayer(ServerLevel level) {
        return FakePlayerFactory.get(level, PROFILE);
    }

    public static boolean isGrinder(Entity entity) {
        return entity instanceof FakePlayer fake && FAKE_ID.equals(fake.getUUID());
    }

    /** Registers the stress impact (per RPM) with Create; reads the config lazily. */
    public static void registerStress() {
        BlockStressValues.IMPACTS.register(ModBlocks.GRINDER_HEAD.get(), BlightConfig::grinderStress);
    }

    /**
     * Mobs hurt by the grinder would target its fake player, which stands at the head: creepers would light their
     * fuse there, skeletons shoot at it, and so on. Same approach and options as Create's deployer
     * ({@code DeployerFakePlayer.entitiesDontRetaliate}).
     */
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!isGrinder(event.getNewAboutToBeSetTarget()) || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        switch (BlightConfig.GRINDER_AGGRO.get()) {
            case ALL -> event.setCanceled(true);
            case EXPLODERS -> {
                if (mob instanceof Creeper || mob.getType().is(ModTags.GRINDER_NO_AGGRO)) {
                    event.setCanceled(true);
                }
            }
            case NONE -> {
            }
        }
    }

    /** Grinder kills drop Create experience nuggets instead of XP orbs (the remainder rolls as a chance). */
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (!isGrinder(event.getAttackingPlayer())) {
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
