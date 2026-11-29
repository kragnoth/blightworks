package dev.blightworks.blight;

import dev.blightworks.Blightworks;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModAttachments;
import dev.blightworks.registry.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.monster.EnderMan;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Blighted-mob state, attribute bonuses, loose-mob roster and lifetime sweep.
 *
 * <p>Roster: per-dimension set of LOOSE blighted mobs only (cargo is never in it). Entries are added on
 * EntityJoinLevelEvent (covers fresh spawns and chunk reloads) and removed on EntityLeaveLevelEvent
 * (death, discard, chunk unload). Counting nearby mobs is a linear scan bounded by
 * {@code soil.maxTotalLooseMobs}, which replaces the legacy getEntitiesOfClass call (D7).
 * Deviation from the design: a flat set, not chunk buckets; the total cap keeps the scan small.
 */
public final class BlightService {
    private static final ResourceLocation STRENGTH_ID =
            ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "blight_strength");
    private static final ResourceLocation SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "blight_speed");
    private static final int SWEEP_INTERVAL_TICKS = 20;

    private static final Map<ResourceKey<Level>, Set<Mob>> LOOSE = new HashMap<>();

    /**
     * Scoreboard tag on every blighted mob, so other mods, datapacks and commands can find them
     * (Mob Rules {@code has_tags} / {@code lacks_tags}, {@code @e[tag=blightworks.blighted]}). Saved with the mob.
     */
    public static final String BLIGHTED_TAG = "blightworks.blighted";

    // ---- state ----

    /** Mark a not-yet-added mob as a loose blighted mob. Call BEFORE addFreshEntity. */
    public static void markLoose(Mob mob, ServerLevel level) {
        mob.addTag(BLIGHTED_TAG);
        long deadline = level.getGameTime() + BlightConfig.LOOSE_LIFETIME_TICKS.get();
        mob.setData(ModAttachments.BLIGHTED.get(), new BlightData(false, deadline));
        showMarker(mob, BlightConfig.LOOSE_LIFETIME_TICKS.get());
        // Persistent mobs are skipped by vanilla's mob-cap count and far-away despawn, so loam farms do not
        // suppress natural spawns. Our own deadline (swept every second) removes them.
        mob.setPersistenceRequired();
    }

    /**
     * The visible "Blighted" effect (particles, Jade/WTHIT line). Its duration mirrors the remaining lifetime; cargo
     * (no lifetime) gets an infinite one. Re-applied by the sweep if something cleared it.
     */
    private static void showMarker(Mob mob, int ticks) {
        mob.addEffect(new MobEffectInstance(ModEffects.BLIGHTED, ticks < 0 ? MobEffectInstance.INFINITE_DURATION : ticks,
                0, false, true, true));
    }

    /** Remaining lifetime in ticks, or -1 for cargo / no lifetime. */
    public static int remainingTicks(Mob mob, long gameTime) {
        BlightData data = mob.getData(ModAttachments.BLIGHTED.get());
        return data.cargo() ? -1 : (int) Math.max(0L, data.deadline() - gameTime);
    }

    public static boolean isBlighted(Mob mob) {
        return mob.hasData(ModAttachments.BLIGHTED.get());
    }

    // ---- roster queries (used by SpawnService) ----

    public static int totalLoose(ServerLevel level) {
        Set<Mob> set = LOOSE.get(level.dimension());
        return set == null ? 0 : set.size();
    }

    /** Loose blighted mobs within {@code radius} horizontally and 4 blocks vertically of {@code center}. */
    public static int countLooseNear(ServerLevel level, BlockPos center, double radius) {
        Set<Mob> set = LOOSE.get(level.dimension());
        if (set == null || set.isEmpty()) {
            return 0;
        }
        int n = 0;
        for (Mob m : set) {
            if (Math.abs(m.getX() - (center.getX() + 0.5D)) <= radius
                    && Math.abs(m.getZ() - (center.getZ() + 0.5D)) <= radius
                    && Math.abs(m.getY() - center.getY()) <= 4.0D) {
                n++;
            }
        }
        return n;
    }

    // ---- events ----

    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        if (!mob.hasData(ModAttachments.BLIGHTED.get())) {
            return;
        }
        applyBonuses(mob);
        if (!mob.getData(ModAttachments.BLIGHTED.get()).cargo()) {
            LOOSE.computeIfAbsent(level.dimension(), k -> new HashSet<>()).add(mob);
        }
    }

    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        Set<Mob> set = LOOSE.get(level.dimension());
        if (set != null) {
            set.remove(mob);
        }
    }

    /** Batched lifetime sweep, once per second per dimension. */
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % SWEEP_INTERVAL_TICKS != 0) {
            return;
        }
        Set<Mob> set = LOOSE.get(level.dimension());
        if (set == null || set.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        List<Mob> expired = new ArrayList<>();
        for (Iterator<Mob> it = set.iterator(); it.hasNext(); ) {
            Mob m = it.next();
            if (m.isRemoved() || !m.hasData(ModAttachments.BLIGHTED.get())) {
                it.remove();
            } else if (now >= m.getData(ModAttachments.BLIGHTED.get()).deadline()) {
                expired.add(m);
            } else if (!m.hasEffect(ModEffects.BLIGHTED)) {
                showMarker(m, remainingTicks(m, now));
            }
        }
        // Discard after iterating: discard() fires the leave event, which edits the set.
        for (Mob m : expired) {
            m.discard();
        }
    }

    /** Slime / magma cube children inherit the parent's blight (same deadline), so they time out and count too. */
    public static void onSplit(MobSplitEvent event) {
        Mob parent = event.getParent();
        if (!parent.hasData(ModAttachments.BLIGHTED.get())) {
            return;
        }
        BlightData data = parent.getData(ModAttachments.BLIGHTED.get());
        int left = remainingTicks(parent, parent.level().getGameTime());
        for (Mob child : event.getChildren()) {
            child.setData(ModAttachments.BLIGHTED.get(), data);
            showMarker(child, left);
        }
    }

    /** Blighted endermen (Ender Loam) never teleport, so damage, water and daylight cannot carry them off the line. */
    public static void onEnderTeleport(EntityTeleportEvent.EnderEntity event) {
        if (event.getEntityLiving() instanceof EnderMan enderman && isBlighted(enderman)) {
            event.setCanceled(true);
        }
    }

    /** Blighted endermen do not pick up blocks (Grave Loam counts as dirt, which endermen grab). */
    public static void onGriefing(EntityMobGriefingEvent event) {
        if (event.getEntity() instanceof EnderMan enderman && isBlighted(enderman)) {
            event.setCanGrief(false);
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        LOOSE.clear();
        dev.blightworks.block.gloom.Gloom.clear();
    }

    // ---- attributes ----

    /** Transient modifiers, re-applied on every join, so nothing is double-stacked or persisted. */
    private static void applyBonuses(Mob mob) {
        if (!BlightConfig.BONUS_ENABLED.get()) {
            return;
        }
        addBonus(mob, Attributes.ATTACK_DAMAGE, STRENGTH_ID, BlightConfig.BONUS_STRENGTH.get());
        addBonus(mob, Attributes.MOVEMENT_SPEED, SPEED_ID, BlightConfig.BONUS_SPEED.get());
    }

    private static void addBonus(Mob mob, Holder<Attribute> attribute, ResourceLocation id, double amount) {
        AttributeInstance inst = mob.getAttribute(attribute); // null if the mob lacks the attribute
        if (inst != null) {
            inst.addOrUpdateTransientModifier(
                    new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private BlightService() {}
}
