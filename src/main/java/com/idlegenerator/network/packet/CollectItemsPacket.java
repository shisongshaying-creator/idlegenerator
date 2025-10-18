package com.idlegenerator.network.packet;

import com.idlegenerator.server.IdleGeneratorStateManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CollectItemsPacket() {
    public static void encode(CollectItemsPacket packet, FriendlyByteBuf buf) {
    }

    public static CollectItemsPacket decode(FriendlyByteBuf buf) {
        return new CollectItemsPacket();
    }

    public static void handle(CollectItemsPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                IdleGeneratorStateManager.collect(context.getSender());
            }
        });
        context.setPacketHandled(true);
    }
}
