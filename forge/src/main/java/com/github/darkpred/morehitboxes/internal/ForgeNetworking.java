package com.github.darkpred.morehitboxes.internal;

import com.github.darkpred.morehitboxes.MoreHitboxesMod;
import com.github.darkpred.morehitboxes.network.SyncHitboxDataPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class ForgeNetworking {
    private static final int PROTOCOL_VERSION = 1;
    private static final SimpleChannel CHANNEL = ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath(MoreHitboxesMod.MOD_ID, "main"))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .simpleChannel();

    private ForgeNetworking() {
    }

    public static void init() {
        CHANNEL.messageBuilder(SyncHitboxDataPayload.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((payload, buf) -> SyncHitboxDataPayload.STREAM_CODEC.encode(buf, payload))
                .decoder(SyncHitboxDataPayload.STREAM_CODEC::decode)
                .consumerMainThread(ForgeNetworking::handleSyncHitboxData)
                .add();
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncHitboxDataPayload payload = new SyncHitboxDataPayload(HitboxDataLoader.HITBOX_DATA.getHitboxData());
        if (event.getPlayer() != null) {
            CHANNEL.send(payload, PacketDistributor.PLAYER.with(event.getPlayer()));
        } else {
            CHANNEL.send(payload, PacketDistributor.ALL.noArg());
        }
    }

    private static void handleSyncHitboxData(SyncHitboxDataPayload payload, CustomPayloadEvent.Context context) {
        HitboxDataLoader.HITBOX_DATA.replaceData(payload.hitboxes());
        context.setPacketHandled(true);
    }
}
