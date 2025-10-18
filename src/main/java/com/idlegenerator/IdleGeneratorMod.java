package com.idlegenerator;

import com.idlegenerator.network.IdleGeneratorNetwork;
import com.idlegenerator.server.IdleGeneratorStateManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import com.idlegenerator.client.IdleGeneratorClient;

@Mod(IdleGeneratorMod.MOD_ID)
public class IdleGeneratorMod {
    public static final String MOD_ID = "idlegenerator";

    public IdleGeneratorMod() {
        IdleGeneratorNetwork.register();

        MinecraftForge.EVENT_BUS.register(new ForgeEvents());

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, IdleGeneratorClient::init);
    }

    private static class ForgeEvents {
        @SubscribeEvent
        public void handlePlayerTick(TickEvent.PlayerTickEvent event) {
            IdleGeneratorStateManager.handlePlayerTick(event);
        }
    }
}
