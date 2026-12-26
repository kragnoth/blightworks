package dev.blightworks.block.grinder;

import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.minecraft.world.item.Item;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.ChatFormatting;
import java.util.Map;
import java.util.HashMap;
import java.util.Comparator;
import com.simibubi.create.foundation.utility.LangBuilder;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.Codec;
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
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Server logic of the Grinder Head. Every {@code grinder.hitIntervalTicks} ticks, while turning at 16 RPM or more,
 * it damages living entities touching the disc drum (the head's cell plus 0.45 blocks around it, perpendicular to the axle). Damage steps up every 16 RPM, see {@link #damageFor}.
 * Which mobs it hits can be narrowed with the filter slot next to the axle ends, see {@link MobFilter}.
 * Damage is dealt by a fake player so XP and player-only drops are produced; see {@link GrinderService}.
 */
public class GrinderHeadBlockEntity extends SimpleKineticBlockEntity {
    /**
     * Kill storage: drops and XP nuggets of mobs this head kills go straight in.
     * One Create vault block's worth of slots by default ({@code grinder.storageSlots}). No GUI; emptied through the
     * extract-only capability (funnels, chutes, hoppers). Whatever does not fit drops in the world as before.
     */
    private final Storage storage = new Storage(BlightConfig.grinderStorageSlots());

    /** Clients hear about new contents and kills this often (ticks), not on every hit. */
    private static final int SUMMARY_INTERVAL = 10;
    /** Kinds of items listed on goggles (while sneaking; three otherwise). */
    private static final int SUMMARY_KINDS = 8;

    private int kills;
    private GrinderUpgrades upgrades = GrinderUpgrades.NONE;
    private boolean summaryChanged;
    /** Client side. */
    private Summary summary = Summary.EMPTY;
    /** Which mobs to hit; set in the super constructor ({@link #addBehaviours}), so no initializer here. */
    private FilteringBehaviour filtering;
    private ItemStack parsedFrom;
    private FilterItemStack parsedFilter;

    /** NeoForge transfer-API storage; grows (never shrinks) to the configured slot count when loaded. */
    private final class Storage extends ItemStacksResourceHandler {
        Storage(int size) {
            super(size);
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            summaryChanged = true;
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
        tag.putInt("Kills", kills);
        upgrades.write(tag);
        if (clientPacket) { // the contents stay on the server (no GUI)
            tag.store("Summary", Summary.CODEC, summarize());
        } else {
            storage.serialize(tag.child("Storage"));
        }
    }

    @Override
    protected void read(ValueInput tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        kills = tag.getIntOr("Kills", 0);
        upgrades = GrinderUpgrades.read(tag);
        if (clientPacket) {
            summary = tag.read("Summary", Summary.CODEC).orElse(Summary.EMPTY);
        } else {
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
            for (Item fitted : new Item[] {upgrades.blades().item(), upgrades.module().item()}) {
                if (fitted != null) {
                    net.minecraft.world.level.block.Block.popResource(level, worldPosition, new ItemStack(fitted));
                }
            }
            upgrades = GrinderUpgrades.NONE;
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
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        filtering = new FilteringBehaviour(this, new GrinderFilterSlot()).withPredicate(MobFilter::accepts);
        filtering.setLabel(Component.translatable("blightworks.grinder.filter"));
        behaviours.add(filtering);
    }

    /** The parsed filter; parsing a list filter for every hit would be wasteful. */
    private FilterItemStack filter() {
        ItemStack stack = filtering.getFilter();
        if (stack != parsedFrom) {
            parsedFrom = stack;
            parsedFilter = FilterItemStack.of(stack);
        }
        return parsedFilter;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (summaryChanged && server.getGameTime() % SUMMARY_INTERVAL == 0) {
            summaryChanged = false;
            sendData();
        }
        if (isOverStressed() || server.getGameTime() % BlightConfig.GRINDER_HIT_INTERVAL.get() != 0) {
            return;
        }
        double damage = damageFor(getSpeed()) * upgrades.blades().damage;
        if (damage <= 0.0D) {
            return;
        }
        // the head's own cell, reaching 0.45 out sideways (perpendicular to the axle) so mobs pressed against the discs are caught
        Direction.Axis axle = getBlockState().getValue(GrinderHeadBlock.AXIS);
        double reach = 0.45D + upgrades.extraReach();
        AABB box = new AABB(worldPosition).inflate(
                axle == Direction.Axis.X ? -0.02D : reach,
                axle == Direction.Axis.Y ? -0.02D : reach,
                axle == Direction.Axis.Z ? -0.02D : reach);
        int killed = GrinderService.grind(server, box, Vec3.atCenterOf(worldPosition), damage, filter(), e -> true,
                GrinderService.headSink(server, worldPosition, upgrades));
        if (killed > 0) {
            setKills(kills + killed);
        }
    }

    // ---- contraptions: GrinderMountedStorage carries the contents and the kill count ----

    GrinderMountedStorage mount() {
        ItemStackHandler items = new ItemStackHandler(storage.size());
        for (int slot = 0; slot < storage.size(); slot++) {
            items.setStackInSlot(slot, storage.getResource(slot).toStack(storage.getAmountAsInt(slot)));
        }
        return new GrinderMountedStorage(items, kills);
    }

    void unmount(IItemHandler items, int kills) {
        for (int slot = 0; slot < storage.size(); slot++) {
            ItemStack stack = slot < items.getSlots() ? items.getStackInSlot(slot) : ItemStack.EMPTY;
            storage.set(slot, ItemResource.of(stack), stack.getCount());
        }
        setKills(kills);
    }

    // ---- upgrades ----

    public GrinderUpgrades upgrades() {
        return upgrades;
    }

    public void setUpgrades(GrinderUpgrades upgrades) {
        this.upgrades = upgrades;
        setChanged();
        sendData();
    }

    /** Takes one out, the module first. */
    boolean giveUpgradesTo(Player player) {
        Item out = upgrades.module().item();
        GrinderUpgrades left = new GrinderUpgrades(upgrades.blades(), GrinderUpgrades.Module.NONE);
        if (out == null) {
            out = upgrades.blades().item();
            left = GrinderUpgrades.NONE;
        }
        if (out == null) {
            return false;
        }
        setUpgrades(left);
        player.getInventory().placeItemBackInInventory(new ItemStack(out));
        return true;
    }

    // ---- what the goggles and Display Links show ----

    /** Mobs killed by this head since it was placed (kept through contraptions). */
    public int kills() {
        return kills;
    }

    private void setKills(int kills) {
        if (this.kills < 1000 && kills >= 1000 && level instanceof ServerLevel server) {
            dev.blightworks.registry.ModTriggers.awardNear(server, worldPosition, 32.0D, "thousand_kills");
        }
        this.kills = kills;
        summaryChanged = true;
        setChanged();
    }

    /** Stored items added up per kind, most first. Server side. */
    public List<LootCount> loot() {
        Map<Item, Integer> counts = new HashMap<>();
        for (int slot = 0; slot < storage.size(); slot++) {
            if (!storage.getResource(slot).isEmpty()) {
                counts.merge(storage.getResource(slot).getItem(), storage.getAmountAsInt(slot), Integer::sum);
            }
        }
        return counts.entrySet().stream().map(e -> new LootCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(LootCount::count).reversed()
                        .thenComparing(l -> l.item().getDescriptionId()))
                .toList();
    }

    private int usedSlots() {
        int used = 0;
        for (int slot = 0; slot < storage.size(); slot++) {
            used += storage.getResource(slot).isEmpty() ? 0 : 1;
        }
        return used;
    }

    /** One kind of stored item and how many of it. */
    public record LootCount(Item item, int count) {
        static final Codec<LootCount> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("Item").forGetter(LootCount::item),
                Codec.INT.fieldOf("Count").forGetter(LootCount::count)).apply(i, LootCount::new));

        public MutableComponent name() {
            return new ItemStack(item).getHoverName().copy();
        }
    }

    /** What clients are told about the storage: they never get the contents themselves. */
    private record Summary(int used, int slots, int kinds, List<LootCount> top) {
        static final Summary EMPTY = new Summary(0, 0, 0, List.of());
        static final Codec<Summary> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("Used").forGetter(Summary::used), Codec.INT.fieldOf("Slots").forGetter(Summary::slots),
                Codec.INT.fieldOf("Kinds").forGetter(Summary::kinds),
                LootCount.CODEC.listOf().fieldOf("Top").forGetter(Summary::top)).apply(i, Summary::new));
    }

    private Summary summarize() {
        List<LootCount> loot = loot();
        return new Summary(usedSlots(), storage.size(), loot.size(),
                loot.subList(0, Math.min(SUMMARY_KINDS, loot.size())));
    }

    /** Damage at the current speed, how full it is, the most common contents and the kills, above Create's stress line. */
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        line("title").forGoggles(tooltip);
        double damage = isOverStressed() ? 0.0D : damageFor(getSpeed()) * upgrades.blades().damage;
        if (damage > 0.0D) {
            line("damage", value(CreateLang.number(damage).component(), ChatFormatting.AQUA)).style(ChatFormatting.GRAY)
                    .forGoggles(tooltip, 1);
        } else {
            line("too_slow").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        }
        for (Item fitted : new Item[] {upgrades.blades().item(), upgrades.module().item()}) {
            if (fitted != null) {
                line("fitted", value(new ItemStack(fitted).getHoverName().copy(), ChatFormatting.AQUA)).style(ChatFormatting.GRAY)
                        .forGoggles(tooltip, 1);
            }
        }
        boolean full = summary.slots() > 0 && summary.used() == summary.slots();
        line("storage", value(Component.literal(String.valueOf(summary.used())),
                full ? ChatFormatting.RED : ChatFormatting.AQUA), summary.slots()).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 1);
        int shown = Math.min(isPlayerSneaking ? SUMMARY_KINDS : 3, summary.top().size());
        for (LootCount loot : summary.top().subList(0, shown)) {
            CreateLang.text(loot.count() + "x ").add(loot.name()).style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 2);
        }
        if (summary.kinds() > shown) {
            line("more", summary.kinds() - shown).style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 2);
        }
        line("kills", value(Component.literal(String.valueOf(kills)), ChatFormatting.AQUA)).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 1);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }

    private static LangBuilder line(String key, Object... args) {
        return CreateLang.builder().add(Component.translatable("blightworks.goggles.grinder." + key, args));
    }

    private static Component value(MutableComponent value, ChatFormatting colour) {
        return value.withStyle(colour);
    }
}
