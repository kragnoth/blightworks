package dev.blightworks.block.grinder;

import net.minecraft.core.NonNullList;
import net.neoforged.neoforge.transfer.DelegatingResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.foundation.item.ItemHelper;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Server logic of the Grinder Head. Every {@code grinder.hitIntervalTicks} ticks, while turning at 16 RPM or more,
 * it damages living entities touching the disc drum (the head's cell plus 0.45 blocks around it, perpendicular to the axle). Damage steps up every 16 RPM, see {@link #damageFor}.
 * Damage is dealt by a fake player so XP and player-only drops are produced; see {@link GrinderService}.
 */
public class GrinderHeadBlockEntity extends SimpleKineticBlockEntity {
    /**
     * Kill storage: drops and XP nuggets of mobs this head kills go straight in.
     * One Create vault block's worth of slots by default ({@code grinder.storageSlots}). No GUI; emptied through the
     * extract-only capability (funnels, chutes, hoppers). Whatever does not fit drops in the world as before.
     */
    private final Storage storage = new Storage(BlightConfig.grinderStorageSlots());

    /** NeoForge transfer-API storage; grows (never shrinks) to the configured slot count when loaded. */
    private final class Storage extends ItemStacksResourceHandler {
        Storage(int size) {
            super(size);
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        void growTo(int size) {
            if (stacks.size() < size) {
                NonNullList<ItemStack> grown = NonNullList.withSize(size, ItemStack.EMPTY);
                for (int i = 0; i < stacks.size(); i++) {
                    grown.set(i, stacks.get(i));
                }
                setStacks(grown);
            }
        }
    }

    /** What automation sees: take only. Nothing can be inserted from outside. */
    private final ResourceHandler<ItemResource> extractOnly = new DelegatingResourceHandler<>(storage) {
        @Override
        public boolean isValid(int index, ItemResource resource) {
            return false;
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int insert(ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    };

    public GrinderHeadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GRINDER_HEAD.get(), pos, state);
    }

    /** Capability view for funnels, chutes and hoppers. */
    public ResourceHandler<ItemResource> extractOnlyHandler() {
        return extractOnly;
    }

    /** Puts a kill drop into storage; returns what did not fit (the caller drops it in the world). */
    public ItemStack store(ItemStack stack) {
        return ItemHelper.insertItemStacked(storage, stack, false);
    }

    /**
     * Manual emptying (sneak + empty hand on the head), like taking the output out of a Create millstone: every
     * stack goes to the player's inventory, anything that does not fit drops at the player.
     * @return true if anything was taken
     */
    public boolean giveContentsTo(Player player) {
        boolean any = false;
        for (int slot = 0; slot < storage.size(); slot++) {
            ItemResource resource = storage.getResource(slot);
            int amount = storage.getAmountAsInt(slot);
            if (resource.isEmpty() || amount <= 0) {
                continue;
            }
            any = true;
            player.getInventory().placeItemBackInInventory(resource.toStack(amount));
            storage.set(slot, ItemResource.EMPTY, 0);
        }
        return any;
    }

    public int comparatorSignal() {
        return ItemHelper.calcRedstoneFromInventory(storage);
    }

    @Override
    protected void write(ValueOutput tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        if (!clientPacket) { // contents are server-side only; clients never need them (no GUI)
            storage.serialize(tag.child("Storage"));
        }
    }

    @Override
    protected void read(ValueInput tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (!clientPacket) {
            tag.child("Storage").ifPresent(storage::deserialize);
            // a saved head keeps its own slot count; grow it if the config was raised (never shrink: no item loss)
            storage.growTo(BlightConfig.grinderStorageSlots());
        }
    }

    /** Broken or replaced: spill the contents like a Create vault (Create's IBE.onRemove calls this). */
    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !level.isClientSide()) {
            ItemHelper.dropContents(level, worldPosition, storage);
        }
    }

    /** 0 below 16 RPM; 2 at 16 ... 7 at 256 in 16 linear steps; then +0.5 per further 16 RPM (all configurable). */
    public static double damageFor(float rpm) {
        int step = (int) (Math.abs(rpm) / 16.0F);
        if (step < 1) {
            return 0.0D;
        }
        double at16 = BlightConfig.GRINDER_DAMAGE_AT_16.get();
        double at256 = BlightConfig.GRINDER_DAMAGE_AT_256.get();
        if (step <= 16) {
            return at16 + (at256 - at16) * (step - 1) / 15.0D;
        }
        return at256 + (step - 16) * BlightConfig.GRINDER_DAMAGE_PER_STEP_BEYOND.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server) || isOverStressed()) {
            return;
        }
        if (server.getGameTime() % BlightConfig.GRINDER_HIT_INTERVAL.get() != 0) {
            return;
        }
        double damage = damageFor(getSpeed());
        if (damage <= 0.0D) {
            return;
        }
        // the head's own cell, reaching 0.45 out sideways (perpendicular to the axle) so mobs pressed against the discs are caught
        Direction.Axis axle = getBlockState().getValue(GrinderHeadBlock.AXIS);
        AABB box = new AABB(worldPosition).inflate(
                axle == Direction.Axis.X ? -0.02D : 0.45D,
                axle == Direction.Axis.Y ? -0.02D : 0.45D,
                axle == Direction.Axis.Z ? -0.02D : 0.45D);
        boolean hurtPlayers = BlightConfig.GRINDER_DAMAGES_PLAYERS.get();
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof FakePlayer)
                        && (hurtPlayers || !(e instanceof Player)));
        if (targets.isEmpty()) {
            return;
        }
        FakePlayer fake = GrinderService.fakePlayer(server);
        fake.setPos(worldPosition.getX() + 0.5D, worldPosition.getY(), worldPosition.getZ() + 0.5D);
        // Mobs: a fake-player attack, so kills count as player kills (XP, player-only loot); retaliation is filtered
        // in GrinderService.onChangeTarget. Players: an attacker-less grinder damage type, because a fake-player
        // attack on a player is refused when the server has PvP off.
        DamageSource mobSource = server.damageSources().playerAttack(fake);
        DamageSource playerSource = server.damageSources().source(GrinderService.GRINDER_DAMAGE);
        boolean hitAny = false;
        for (LivingEntity target : targets) {
            Vec3 velocity = target.getDeltaMovement();
            // before the hit: a killing blow drops the loot inside hurtServer, and onDrops looks this up
            GrinderService.noteHit(target, server, worldPosition);
            if (target.hurtServer(server, target instanceof Player ? playerSource : mobSource, (float) damage)) {
                hitAny = true;
                // no knockback (it would throw mobs off the belt) and let our own interval decide the next hit
                target.setDeltaMovement(velocity);
                target.invulnerableTime = 0;
            }
        }
        if (hitAny) {
            Vec3 c = box.getCenter();
            server.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 6, 0.25D, 0.25D, 0.25D, 0.15D);
            server.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F,
                    1.0F + server.getRandom().nextFloat() * 0.3F);
        }
    }
}
