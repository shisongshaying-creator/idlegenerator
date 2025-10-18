package com.idlegenerator.network.packet;

import com.idlegenerator.server.IdleGeneratorStateManager;
import com.idlegenerator.server.IdleGeneratorStateManager.UpgradeType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record UpgradePacket(UpgradeType type) {
    public static void encode(UpgradePacket packet, FriendlyByteBuf buf) {
        buf.writeEnum(packet.type);
    }

    public static UpgradePacket decode(FriendlyByteBuf buf) {
        return new UpgradePacket(buf.readEnum(UpgradeType.class));
    }

    public static void handle(UpgradePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getSender() != null) {
                IdleGeneratorStateManager.upgrade(context.getSender(), packet.type);
            }
        });
        context.setPacketHandled(true);
    }
}
