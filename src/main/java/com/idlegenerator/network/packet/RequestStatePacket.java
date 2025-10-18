package com.idlegenerator.network.packet;

import com.idlegenerator.server.IdleGeneratorStateManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record RequestStatePacket() {
    public static void encode(RequestStatePacket packet, FriendlyByteBuf buf) {
    }

    public static RequestStatePacket decode(FriendlyByteBuf buf) {
        return new RequestStatePacket();
    }

    public static void handle(RequestStatePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                IdleGeneratorStateManager.sendStateToPlayer(context.getSender(), true);
            }
        });
        context.setPacketHandled(true);
    }
}
