package com.vincenthuto.lavamotron.common.network;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class LavamotronNetwork {
    private LavamotronNetwork() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(LavamotronNetwork::registerPayloads);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                ToggleMachineModePayload.TYPE,
                ToggleMachineModePayload.STREAM_CODEC,
                ToggleMachineModePayload::handle);
    }
}
