package com.idlegenerator.network;

import com.idlegenerator.IdleGeneratorMod;
import com.idlegenerator.network.packet.CollectItemsPacket;
import com.idlegenerator.network.packet.RequestStatePacket;
import com.idlegenerator.network.packet.StartGenerationPacket;
import com.idlegenerator.network.packet.SyncStatePacket;
import com.idlegenerator.network.packet.UpgradePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public final class IdleGeneratorNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static SimpleChannel channel;
    private static int packetId = 0;

    private IdleGeneratorNetwork() {
    }

    public static void register() {
        channel = NetworkRegistry.newSimpleChannel(new ResourceLocation(IdleGeneratorMod.MOD_ID, "main"),
                () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals,
                PROTOCOL_VERSION::equals);

        channel.registerMessage(packetId++, RequestStatePacket.class, RequestStatePacket::encode, RequestStatePacket::decode, RequestStatePacket::handle);
        channel.registerMessage(packetId++, SyncStatePacket.class, SyncStatePacket::encode, SyncStatePacket::decode, SyncStatePacket::handle);
        channel.registerMessage(packetId++, StartGenerationPacket.class, StartGenerationPacket::encode, StartGenerationPacket::decode, StartGenerationPacket::handle);
        channel.registerMessage(packetId++, CollectItemsPacket.class, CollectItemsPacket::encode, CollectItemsPacket::decode, CollectItemsPacket::handle);
        channel.registerMessage(packetId++, UpgradePacket.class, UpgradePacket::encode, UpgradePacket::decode, UpgradePacket::handle);
    }

    public static void sendToServer(Object packet) {
        channel.sendToServer(packet);
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        channel.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
