package dev.blightworks.block.grinder;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.stress.BlockStressValues;
import dev.blightworks.Blightworks;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModTags;
import com.google.common.collect.MapMaker;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/** Shared Grinder Head plumbing: the fake player that gets kill credit, aggro control, XP-to-nugget, stress, contraptions. */
public final class GrinderService {
    private static final UUID FAKE_ID = UUID.nameUUIDFromBytes("blightworks:grinder".getBytes());
    private static final GameProfile PROFILE = new GameProfile(FAKE_ID, "[Blightworks Grinder]");

    /**
     * Damage type used on players (data/blightworks/damage_type/grinder.json). It has no attacker, so the server's
     * PvP setting and team rules do not block it the way a fake-player attack would be blocked.
     */
    public static final ResourceKey<DamageType> GRINDER_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "grinder"));

    /**
     * Which head last damaged each mob, so its kill drops go into that head's storage. Identity-keyed weak map
     * (server thread only): entries vanish with the entity, nothing is saved.
     */
    private static final Map<Entity, KillSink> LAST_HIT = new MapMaker().weakKeys().makeMap();

    /** Where the drops of a grinder kill go: a placed head's storage, or the storage of a moving contraption. */
    public interface KillSink {
        /** Stores what fits; returns the rest (the caller drops it at the mob). */
        ItemStack store(ItemStack stack);
    }

    /** A placed Grinder Head, looked up when the drops arrive (it may have been broken or unloaded since). */
    private record HeadSink(ServerLevel level, GlobalPos at) implements KillSink {
        @Override
        public ItemStack store(ItemStack stack) {
            if (!at.dimension().equals(level.dimension()) || !level.isLoaded(at.pos())
                    || !(level.getBlockEntity(at.pos()) instanceof GrinderHeadBlockEntity head)) {
                return stack;
            }
            return head.store(stack);
        }
    }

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
     * Contraption support: the head works as an actor on bearings, gantries, pistons and trains, and is attached
     * to the block it is mounted on (its support side), so it moves with that block without glue.
     */
    public static void registerContraptionSupport() {
        MovementBehaviour.REGISTRY.register(ModBlocks.GRINDER_HEAD.get(), new GrinderMovementBehaviour());
        BlockMovementChecks.registerAttachedCheck((state, world, pos, direction) ->
                state.getBlock() instanceof GrinderHeadBlock && state.getValue(GrinderHeadBlock.SUPPORT) == direction
                        ? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS);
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

    public static void noteHit(LivingEntity target, ServerLevel level, BlockPos head) {
        LAST_HIT.put(target, new HeadSink(level, GlobalPos.of(level.dimension(), head.immutable())));
    }

    /** A hit by a Grinder Head riding a contraption (see {@link GrinderMovementBehaviour}). */
    public static void noteHit(LivingEntity target, KillSink sink) {
        LAST_HIT.put(target, sink);
    }

    /** Where the killing blow's drops go, if a grinder dealt it. */
    private static KillSink killer(LivingEntity victim, DamageSource source) {
        if (!isGrinder(source.getEntity()) || !(victim.level() instanceof ServerLevel)) {
            return null;
        }
        return LAST_HIT.get(victim);
    }

    /**
     * Kill drops go into the killing head, or the contraption storage of a moving one (LOW priority, so loot changes by other mods, e.g. Mob Rules, and our
     * Witherbile drop are already in the list). What does not fit stays in the list and drops in the world.
     */
    public static void onDrops(LivingDropsEvent event) {
        KillSink head = killer(event.getEntity(), event.getSource());
        if (head == null) {
            return;
        }
        Iterator<ItemEntity> it = event.getDrops().iterator();
        while (it.hasNext()) {
            ItemEntity drop = it.next();
            ItemStack left = head.store(drop.getItem());
            if (left.isEmpty()) {
                it.remove();
            } else {
                drop.setItem(left);
            }
        }
    }

    /**
     * Grinder kills give Create experience nuggets instead of XP orbs (the remainder rolls as a chance). They go
     * into the killing head; any that do not fit (or with no head to credit) drop at the mob.
     */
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
        if (nuggets <= 0) {
            return;
        }
        ItemStack stack = new ItemStack(AllItems.EXP_NUGGET.get(), nuggets);
        KillSink sink = LAST_HIT.get(event.getEntity());
        if (sink != null) {
            stack = sink.store(stack);
        }
        if (!stack.isEmpty()) {
            level.addFreshEntity(new ItemEntity(level, event.getEntity().getX(), event.getEntity().getY() + 0.3D,
                    event.getEntity().getZ(), stack));
        }
    }

    private GrinderService() {}
}
