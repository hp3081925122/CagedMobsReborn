package com.corgam.cagedmobsreborn.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class CagedNetwork {

    private CagedNetwork() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                CageFilterActionPayload.TYPE,
                CageFilterActionPayload.STREAM_CODEC,
                CageFilterActionPayload::handle);
    }
}
