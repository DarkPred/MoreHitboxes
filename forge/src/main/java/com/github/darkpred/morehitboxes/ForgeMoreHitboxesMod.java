package com.github.darkpred.morehitboxes;

import com.github.darkpred.morehitboxes.api.HitboxData;
import com.github.darkpred.morehitboxes.internal.GeckoLibEvents;
import com.github.darkpred.morehitboxes.internal.HitboxDataLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;
import java.util.Map;

@ApiStatus.Internal
@Mod(MoreHitboxesMod.MOD_ID)
public class ForgeMoreHitboxesMod {
    private static final int PROTOCOL_VERSION = 1;
    public static final SimpleChannel INSTANCE = ChannelBuilder.named(new ResourceLocation(MoreHitboxesMod.MOD_ID, "main"))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .simpleChannel();

    public ForgeMoreHitboxesMod() {
        MoreHitboxesMod.init();
        if (ModList.get().isLoaded("geckolib") && FMLLoader.getDist() == Dist.CLIENT) {
            MinecraftForge.EVENT_BUS.addListener(GeckoLibEvents::incrementCurrentRenderTick);
        }
        MinecraftForge.EVENT_BUS.addListener(this::onDatapackSyncEvent);
        INSTANCE.messageBuilder(SyncHitboxDataMessage.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncHitboxDataMessage::write)
                .decoder(SyncHitboxDataMessage::new)
                .consumerMainThread(SyncHitboxDataMessage::handle)
                .add();
    }

    private void onDatapackSyncEvent(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            INSTANCE.send(new SyncHitboxDataMessage(HitboxDataLoader.HITBOX_DATA.getHitboxData()), PacketDistributor.PLAYER.with(event.getPlayer()));
        } else {
            for (ServerPlayer player : event.getPlayerList().getPlayers()) {
                INSTANCE.send(new SyncHitboxDataMessage(HitboxDataLoader.HITBOX_DATA.getHitboxData()), PacketDistributor.PLAYER.with(player));
            }
        }

    }

    private static class SyncHitboxDataMessage {
        private final Map<ResourceLocation, List<HitboxData>> hitboxes;

        public SyncHitboxDataMessage(FriendlyByteBuf buf) {
            this.hitboxes = buf.readMap(FriendlyByteBuf::readResourceLocation, HitboxDataLoader::readBuf);
        }

        public SyncHitboxDataMessage(Map<ResourceLocation, List<HitboxData>> hitboxes) {
            this.hitboxes = hitboxes;
        }

        public void write(FriendlyByteBuf buf) {
            HitboxDataLoader.HITBOX_DATA.writeBuf(buf);
        }

        public void handle(CustomPayloadEvent.Context ctx) {
            HitboxDataLoader.HITBOX_DATA.replaceData(hitboxes);
        }
    }
}