package com.idlegenerator.client;

import com.idlegenerator.client.screen.IdleGeneratorScreen;
import com.idlegenerator.network.IdleGeneratorNetwork;
import com.idlegenerator.network.packet.RequestStatePacket;
import com.idlegenerator.state.IdleGeneratorState;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

public final class IdleGeneratorClient {
    private static IdleGeneratorState clientState = new IdleGeneratorState();
    private static KeyMapping openKey;

    private IdleGeneratorClient() {
    }

    public static void init() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(IdleGeneratorClient::onRegisterKeyMappings);
        MinecraftForge.EVENT_BUS.register(new ForgeHandlers());
    }

    private static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        openKey = new KeyMapping("key.idlegenerator.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.misc");
        event.register(openKey);
    }

    public static void handleSync(IdleGeneratorState state, boolean openScreen) {
        clientState = state.copy();
        Minecraft minecraft = Minecraft.getInstance();
        if (openScreen) {
            minecraft.execute(() -> minecraft.setScreen(new IdleGeneratorScreen(getClientState())));
        } else {
            Screen screen = minecraft.screen;
            if (screen instanceof IdleGeneratorScreen idleScreen) {
                minecraft.execute(() -> idleScreen.updateState(getClientState()));
            }
        }
    }

    public static IdleGeneratorState getClientState() {
        return clientState.copy();
    }

    private static class ForgeHandlers {
        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            if (openKey != null && openKey.consumeClick()) {
                IdleGeneratorNetwork.sendToServer(new RequestStatePacket());
            }
        }
    }
}
