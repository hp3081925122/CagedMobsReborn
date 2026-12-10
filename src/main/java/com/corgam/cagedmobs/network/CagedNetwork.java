package com.corgam.cagedmobsreborn.network;

import com.corgam.cagedmobsreborn.CagedMobsReborn;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class CagedNetwork {

    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CagedMobsReborn.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static boolean registered = false;

    private CagedNetwork() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.messageBuilder(CageFilterActionPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CageFilterActionPacket::encode)
                .decoder(CageFilterActionPacket::decode)
                .consumerMainThread(CageFilterActionPacket::handle)
                .add();
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }
}
