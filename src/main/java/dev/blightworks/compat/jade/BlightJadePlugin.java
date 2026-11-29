package dev.blightworks.compat.jade;

import dev.blightworks.Blightworks;
import dev.blightworks.blight.BlightService;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade line for blighted mobs: "Blighted, 14 s left". Optional: Jade finds this class through its annotation and
 * nothing else in the mod references Jade, so the mod runs without Jade installed. The time left lives on the
 * server (blight attachment, not synced), so a server data provider sends it with each look-at.
 */
@WailaPlugin
public class BlightJadePlugin implements IWailaPlugin {
    static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "blight");
    private static final String KEY = "BlightTicks"; // remaining ticks, -1 = no lifetime

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(Server.INSTANCE, Mob.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(Client.INSTANCE, Mob.class);
    }

    enum Server implements IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (accessor.getEntity() instanceof Mob mob && BlightService.isBlighted(mob)) {
                data.putInt(KEY, BlightService.remainingTicks(mob, mob.level().getGameTime()));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }

    enum Client implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains(KEY)) {
                return;
            }
            int ticks = data.getInt(KEY);
            Component line = ticks < 0
                    ? Component.translatable("jade.blightworks.blighted")
                    : Component.translatable("jade.blightworks.blighted_time", (ticks + 19) / 20);
            tooltip.add(line.copy().withStyle(ChatFormatting.DARK_GREEN));
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
