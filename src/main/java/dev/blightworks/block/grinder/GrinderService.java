package dev.blightworks.block.grinder;

import dev.blightworks.registry.ModTriggers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import java.util.function.Predicate;
import java.util.List;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllItems;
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
import net.minecraft.resources.Identifier;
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
            Identifier.fromNamespaceAndPath(Blightworks.MODID, "grinder"));

    /**
     * Which head last damaged each mob, so its kill drops go into that head's storage. Identity-keyed weak map
     * (server thread only): entries vanish with the entity, nothing is saved.
     */
    private static final Map<Entity, KillSink> LAST_HIT = new MapMaker().weakKeys().makeMap();

    /** Where the drops of a grinder kill go: a placed head's storage, or the storage of a moving contraption. */
    public interface KillSink {
        /** Stores what fits; returns the rest (the caller drops it at the mob). */
        ItemStack store(ItemStack stack);

        GrinderUpgrades upgrades();
    }

    /** A placed Grinder Head, looked up when the drops arrive (it may have been broken or unloaded since). */
    private record HeadSink(ServerLevel level, GlobalPos at, GrinderUpgrades upgrades) implements KillSink {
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
                if (mob instanceof Creeper || mob.is(ModTags.GRINDER_NO_AGGRO)) {
                    event.setCanceled(true);
                }
            }
            case NONE -> {
            }
        }
    }

    /** Kill drops go to the Grinder Head placed at {@code head}. */
    public static KillSink headSink(ServerLevel level, BlockPos head, GrinderUpgrades upgrades) {
        return new HeadSink(level, GlobalPos.of(level.dimension(), head.immutable()), upgrades);
    }

    /**
     * One round of hits on everything in {@code box} the filter lets through, by a placed head or a moving one.
     * Mobs: a fake-player attack, so kills count as player kills (XP, player-only loot); retaliation is filtered in
     * {@link #onChangeTarget}. Players: an attacker-less damage type, because a fake-player attack on a player is
     * refused when the server has PvP off.
     *
     * @param extra a further condition on the targets
     * @return how many died
     */
    public static int grind(ServerLevel level, AABB box, Vec3 centre, double damage, FilterItemStack filter,
            Predicate<LivingEntity> extra, KillSink sink) {
        boolean hurtPlayers = BlightConfig.GRINDER_DAMAGES_PLAYERS.get();
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof FakePlayer)
                        && (hurtPlayers || !(e instanceof Player)) && extra.test(e) && MobFilter.allows(filter, e));
        if (targets.isEmpty()) {
            return 0;
        }
        FakePlayer fake = fakePlayer(level);
        fake.setPos(centre.x, centre.y - 0.5D, centre.z);
        DamageSource mobSource = level.damageSources().playerAttack(fake);
        DamageSource playerSource = level.damageSources().source(GRINDER_DAMAGE);
        // loot tables read Looting off the attacker's hand; the blades hold it
        int looting = sink.upgrades().blades().looting;
        if (looting > 0) {
            ItemStack blades = new ItemStack(sink.upgrades().blades().item());
            blades.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), looting);
            fake.setItemInHand(InteractionHand.MAIN_HAND, blades);
        }
        boolean hitAny = false;
        int kills = 0;
        for (LivingEntity target : targets) {
            Vec3 velocity = target.getDeltaMovement();
            // before the hit: a killing blow drops the loot inside hurtServer, and onDrops looks this up
            LAST_HIT.put(target, sink);
            if (target.hurtServer(level, target instanceof Player ? playerSource : mobSource, (float) damage)) {
                hitAny = true;
                // no knockback (it would throw mobs off the belt) and let our own interval decide the next hit
                target.setDeltaMovement(velocity);
                target.invulnerableTime = 0;
                if (!target.isAlive()) {
                    kills++;
                }
            }
        }
        fake.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); // every head shares this player
        if (kills > 0) {
            ModTriggers.awardNear(level, BlockPos.containing(centre), 16.0D, "grinder_kill");
        }
        if (hitAny) {
            level.sendParticles(ParticleTypes.CRIT, centre.x, centre.y, centre.z, 6, 0.25D, 0.25D, 0.25D, 0.15D);
            level.playSound(null, BlockPos.containing(centre), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F,
                    1.0F + level.getRandom().nextFloat() * 0.3F);
        }
        return kills;
    }

    /** Where the killing blow's drops go, if a grinder dealt it. */
    private static final Map<EntityType<?>, Item> HEADS = Map.of(EntityType.ZOMBIE, Items.ZOMBIE_HEAD,
            EntityType.SKELETON, Items.SKELETON_SKULL, EntityType.CREEPER, Items.CREEPER_HEAD,
            EntityType.PIGLIN, Items.PIGLIN_HEAD, EntityType.WITHER_SKELETON, Items.WITHER_SKELETON_SKULL);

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
        if (head.upgrades().destroysLoot()) {
            event.getDrops().clear();
            return;
        }
        LivingEntity victim = event.getEntity();
        Item skull = HEADS.get(victim.getType());
        if (skull != null && victim.getRandom().nextDouble() < head.upgrades().headChance()
                && event.getDrops().stream().noneMatch(d -> d.getItem().is(skull))) {
            event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), new ItemStack(skull)));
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
        KillSink sink = LAST_HIT.get(event.getEntity());
        int xp = event.getDroppedExperience() * (sink == null ? 1 : sink.upgrades().experienceFactor());
        int perNugget = BlightConfig.GRINDER_XP_PER_NUGGET.get();
        int nuggets = xp / perNugget;
        if (level.getRandom().nextInt(perNugget) < xp % perNugget) {
            nuggets++;
        }
        event.setDroppedExperience(0);
        if (nuggets <= 0) {
            return;
        }
        ItemStack stack = new ItemStack(AllItems.EXP_NUGGET.get(), nuggets);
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
