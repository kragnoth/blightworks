package dev.blightworks.block.grinder;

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
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Server logic of the Grinder Head. Every {@code grinder.hitIntervalTicks} ticks, while turning at 16 RPM or more,
 * it damages living entities touching the disc drum (the head's cell plus 0.45 blocks around it, perpendicular to the axle). Damage steps up every 16 RPM, see {@link #damageFor}.
 * Damage is dealt by a fake player so XP and player-only drops are produced; see {@link GrinderService}.
 */
public class GrinderHeadBlockEntity extends SimpleKineticBlockEntity {
    /**
     * Kill storage (Stage 8, replaces the Death Silo): drops and XP nuggets of mobs this head kills go straight in.
     * One Create vault block's worth of slots by default ({@code grinder.storageSlots}). No GUI; emptied through the
     * extract-only capability (funnels, chutes, hoppers). Whatever does not fit drops in the world as before.
     */
    private final ItemStackHandler storage = new ItemStackHandler(BlightConfig.grinderStorageSlots()) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    };

    /** What automation sees: take only. Nothing can be inserted from outside. */
    private final IItemHandler extractOnly = new IItemHandler() {
        @Override
        public int getSlots() {
            return storage.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return storage.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return storage.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return storage.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    public GrinderHeadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GRINDER_HEAD.get(), pos, state);
    }

    /** Capability view for funnels, chutes and hoppers. */
    public IItemHandler extractOnlyHandler() {
        return extractOnly;
    }

    /** Puts a kill drop into storage; returns what did not fit (the caller drops it in the world). */
    public ItemStack store(ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(storage, stack, false);
    }

    /**
     * Manual emptying (sneak + empty hand on the head), like taking the output out of a Create millstone: every
     * stack goes to the player's inventory, anything that does not fit drops at the player.
     * @return true if anything was taken
     */
    public boolean giveContentsTo(Player player) {
        boolean any = false;
        for (int slot = 0; slot < storage.getSlots(); slot++) {
            ItemStack stack = storage.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            any = true;
            player.getInventory().placeItemBackInInventory(stack.copy());
            storage.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return any;
    }

    public int comparatorSignal() {
        return ItemHandlerHelper.calcRedstoneFromInventory(storage);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (!clientPacket) { // contents are server-side only; clients never need them (no GUI)
            tag.put("Storage", storage.serializeNBT(registries));
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        if (!clientPacket && tag.contains("Storage")) {
            storage.deserializeNBT(registries, tag.getCompound("Storage"));
            // a saved head keeps its own slot count; grow it if the config was raised (never shrink: no item loss)
            int wanted = BlightConfig.grinderStorageSlots();
            if (storage.getSlots() < wanted) {
                List<ItemStack> kept = new ArrayList<>();
                for (int i = 0; i < storage.getSlots(); i++) {
                    kept.add(storage.getStackInSlot(i));
                }
                storage.setSize(wanted);
                for (int i = 0; i < kept.size(); i++) {
                    storage.setStackInSlot(i, kept.get(i));
                }
            }
        }
    }

    /** Broken or replaced: spill the contents like a Create vault (Create's IBE.onRemove calls this). */
    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !level.isClientSide) {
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
            if (target.hurt(target instanceof Player ? playerSource : mobSource, (float) damage)) {
                GrinderService.noteHit(target, server, worldPosition);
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
                    1.0F + server.random.nextFloat() * 0.3F);
        }
    }
}
