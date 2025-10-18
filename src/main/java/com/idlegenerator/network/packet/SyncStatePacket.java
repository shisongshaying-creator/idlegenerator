package com.idlegenerator.network.packet;

import com.idlegenerator.client.IdleGeneratorClient;
import com.idlegenerator.state.IdleGeneratorState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncStatePacket {
    private final IdleGeneratorState state;
    private final boolean openScreen;

    public SyncStatePacket(IdleGeneratorState state) {
        this(state, false);
    }

    public SyncStatePacket(IdleGeneratorState state, boolean openScreen) {
        this.state = state.copy();
        this.openScreen = openScreen;
    }

    public static void encode(SyncStatePacket packet, FriendlyByteBuf buf) {
        packet.state.toBuffer(buf);
        buf.writeBoolean(packet.openScreen);
    }

    public static SyncStatePacket decode(FriendlyByteBuf buf) {
        IdleGeneratorState state = IdleGeneratorState.fromBuffer(buf);
        boolean open = buf.readBoolean();
        return new SyncStatePacket(state, open);
    }

    public static void handle(SyncStatePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> IdleGeneratorClient.handleSync(packet.state, packet.openScreen));
        context.setPacketHandled(true);
    }
}
