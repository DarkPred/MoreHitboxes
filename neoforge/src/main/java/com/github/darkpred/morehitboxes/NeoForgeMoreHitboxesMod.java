package com.github.darkpred.morehitboxes;

import com.github.darkpred.morehitboxes.api.HitboxData;
import com.github.darkpred.morehitboxes.internal.GeckoLibEvents;
import com.github.darkpred.morehitboxes.internal.HitboxDataLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;
import net.neoforged.neoforge.network.handling.PlayPayloadContext;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

@ApiStatus.Internal
@Mod(MoreHitboxesMod.MOD_ID)
public class NeoForgeMoreHitboxesMod {
    private static final String PROTOCOL_VERSION = "1";

    public NeoForgeMoreHitboxesMod(IEventBus modEventBus) {
        MoreHitboxesMod.init();
        if (ModList.get().isLoaded("geckolib") && FMLLoader.getDist() == Dist.CLIENT) {
            NeoForge.EVENT_BUS.addListener(GeckoLibEvents::incrementCurrentRenderTick);
        }
        NeoForge.EVENT_BUS.addListener(this::onDatapackSyncEvent);
        modEventBus.addListener(this::registerPayloads);
    }

    private void registerPayloads(RegisterPayloadHandlerEvent event) {
        event.registrar(MoreHitboxesMod.MOD_ID)
                .versioned(PROTOCOL_VERSION)
                .play(SyncHitboxDataPayload.ID, SyncHitboxDataPayload::new, handler -> handler.client(SyncHitboxDataPayload::handle));
    }

    private void onDatapackSyncEvent(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            PacketDistributor.PLAYER.with(event.getPlayer()).send(new SyncHitboxDataPayload(HitboxDataLoader.HITBOX_DATA.getHitboxData()));
        } else {
            for (ServerPlayer player : event.getPlayerList().getPlayers()) {
                PacketDistributor.PLAYER.with(player).send(new SyncHitboxDataPayload(HitboxDataLoader.HITBOX_DATA.getHitboxData()));
            }
        }
    }

    private record SyncHitboxDataPayload(Map<ResourceLocation, List<HitboxData>> hitboxes) implements CustomPacketPayload {
        public static final ResourceLocation ID = new ResourceLocation(MoreHitboxesMod.MOD_ID, "sync_hitbox_data");

        public SyncHitboxDataPayload(FriendlyByteBuf buf) {
            this(buf.readMap(FriendlyByteBuf::readResourceLocation, HitboxDataLoader::readBuf));
        }

        @Override
        public void write(@NotNull FriendlyByteBuf buf) {
            HitboxDataLoader.HITBOX_DATA.writeBuf(buf);
        }

        @Override
        public @NotNull ResourceLocation id() {
            return ID;
        }

        // Registered as client-only. Payload handlers run on the network thread, so hand the work to the main thread
        public void handle(PlayPayloadContext context) {
            context.workHandler().execute(() -> HitboxDataLoader.HITBOX_DATA.replaceData(hitboxes));
        }
    }
}
