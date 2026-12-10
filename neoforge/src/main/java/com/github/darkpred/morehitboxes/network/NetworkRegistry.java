package com.github.darkpred.morehitboxes.network;

import com.github.darkpred.morehitboxes.internal.HitboxDataLoader;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public class NetworkRegistry {
    private static final String PROTOCOL_VERSION = "1";

    public static void init(RegisterPayloadHandlersEvent event) {
        // Sets the current network version
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToClient(
                SyncHitboxDataPayload.TYPE,
                SyncHitboxDataPayload.STREAM_CODEC,
                ClientPayloadHandler::handle
        );
    }

    /**
     * Sends the hitbox data to the joining player, or to all players after a datapack reload.
     */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncHitboxDataPayload payload = new SyncHitboxDataPayload(HitboxDataLoader.HITBOX_DATA.getHitboxData());
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }
}
