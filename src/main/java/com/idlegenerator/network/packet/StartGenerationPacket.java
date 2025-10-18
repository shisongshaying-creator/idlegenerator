package com.idlegenerator.network.packet;

import com.idlegenerator.server.IdleGeneratorStateManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record StartGenerationPacket(ResourceLocation itemId) {
    public static void encode(StartGenerationPacket packet, FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.itemId);
    }

    public static StartGenerationPacket decode(FriendlyByteBuf buf) {
        return new StartGenerationPacket(buf.readResourceLocation());
    }

    public static void handle(StartGenerationPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                IdleGeneratorStateManager.startGeneration(context.getSender(), packet.itemId);
            }
        });
        context.setPacketHandled(true);
    }
}
