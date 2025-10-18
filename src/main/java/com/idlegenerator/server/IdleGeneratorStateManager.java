package com.idlegenerator.server;

import com.idlegenerator.IdleGeneratorMod;
import com.idlegenerator.data.IdleGeneratorItems;
import com.idlegenerator.network.IdleGeneratorNetwork;
import com.idlegenerator.network.packet.SyncStatePacket;
import com.idlegenerator.state.IdleGeneratorState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;

import java.time.Duration;
import java.util.Locale;

public final class IdleGeneratorStateManager {
    private IdleGeneratorStateManager() {
    }

    public static void handlePlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }

        ServerPlayer player = (ServerPlayer) event.player;
        IdleGeneratorSavedData data = IdleGeneratorSavedData.get(player.serverLevel());
        IdleGeneratorState state = data.getOrCreate(player.getUUID());

        tickState(state);

        if (state.consumeDirty()) {
            data.set(player.getUUID(), state);
            IdleGeneratorNetwork.sendToPlayer(player, new SyncStatePacket(state));
        }
    }

    public static void startGeneration(ServerPlayer player, ResourceLocation itemId) {
        IdleGeneratorSavedData data = IdleGeneratorSavedData.get(player.serverLevel());
        IdleGeneratorState state = data.getOrCreate(player.getUUID());

        if (IdleGeneratorItems.get(itemId).isEmpty()) {
            return;
        }

        state.setItemId(itemId);
        state.setRunning(true);
        state.setPartialProgressSilently(0);
        state.setLastRealTimeSilently(System.currentTimeMillis());

        IdleGeneratorItems.get(itemId).ifPresent(def -> {
            String itemName = def.exampleStack().getHoverName().getString();
            state.addLog(Component.translatable("gui." + IdleGeneratorMod.MOD_ID + ".log.start", itemName).getString());
        });

        data.set(player.getUUID(), state);
        IdleGeneratorNetwork.sendToPlayer(player, new SyncStatePacket(state));
        state.consumeDirty();
    }

    public static void collect(ServerPlayer player) {
        IdleGeneratorSavedData data = IdleGeneratorSavedData.get(player.serverLevel());
        IdleGeneratorState state = data.getOrCreate(player.getUUID());

        tickState(state);

        if (state.getStoredItems() <= 0 || state.getItemId() == null) {
            IdleGeneratorNetwork.sendToPlayer(player, new SyncStatePacket(state));
            state.consumeDirty();
            return;
        }

        IdleGeneratorItems.get(state.getItemId()).ifPresent(def -> {
            long remaining = state.getStoredItems();
            long collected = remaining;
            Inventory inventory = player.getInventory();

            while (remaining > 0) {
                int count = (int) Math.min(remaining, def.exampleStack().getMaxStackSize());
                ItemStack stack = def.exampleStack().copy();
                stack.setCount(count);
                if (!inventory.add(stack)) {
                    player.drop(stack, false);
                }
                remaining -= count;
            }

            state.setStoredItems(0);
            state.addLog(Component.translatable("gui." + IdleGeneratorMod.MOD_ID + ".log.collect", collected, def.exampleStack().getHoverName().getString()).getString());
        });

        data.set(player.getUUID(), state);
        IdleGeneratorNetwork.sendToPlayer(player, new SyncStatePacket(state));
        state.consumeDirty();
    }

    public static void sendStateToPlayer(ServerPlayer player, boolean openScreen) {
        IdleGeneratorSavedData data = IdleGeneratorSavedData.get(player.serverLevel());
        IdleGeneratorState state = data.getOrCreate(player.getUUID());

        tickState(state);
        if (state.consumeDirty()) {
            data.set(player.getUUID(), state);
        }

        IdleGeneratorNetwork.sendToPlayer(player, new SyncStatePacket(state, openScreen));
        state.consumeDirty();
    }

    public static void upgrade(ServerPlayer player, UpgradeType type) {
        IdleGeneratorSavedData data = IdleGeneratorSavedData.get(player.serverLevel());
        IdleGeneratorState state = data.getOrCreate(player.getUUID());

        if (state.getItemId() == null) {
            return;
        }

        IdleGeneratorItems.get(state.getItemId()).ifPresent(def -> {
            ItemStack costStack = def.exampleStack().copy();
            int cost = type == UpgradeType.SPEED ? 8 + state.getSpeedLevel() * 4 : 12 + state.getYieldLevel() * 6;
            costStack.setCount(cost);

            if (!consumeItems(player, costStack)) {
                player.displayClientMessage(Component.translatable("gui." + IdleGeneratorMod.MOD_ID + ".upgrade.failed"), true);
                IdleGeneratorNetwork.sendToPlayer(player, new SyncStatePacket(state));
                state.consumeDirty();
                return;
            }

            int level;
            String key;
            if (type == UpgradeType.SPEED) {
                level = state.getSpeedLevel() + 1;
                state.setSpeedLevel(level);
                key = "gui." + IdleGeneratorMod.MOD_ID + ".log.speed";
            } else {
                level = state.getYieldLevel() + 1;
                state.setYieldLevel(level);
                key = "gui." + IdleGeneratorMod.MOD_ID + ".log.yield";
            }

            state.addLog(Component.translatable(key, level).getString());

            data.set(player.getUUID(), state);
            IdleGeneratorNetwork.sendToPlayer(player, new SyncStatePacket(state));
            state.consumeDirty();
        });
    }

    private static void tickState(IdleGeneratorState state) {
        long now = System.currentTimeMillis();
        long last = state.getLastRealTime();
        if (last <= 0L) {
            state.setLastRealTimeSilently(now);
            return;
        }

        long delta = Math.max(0L, now - last);
        state.setLastRealTimeSilently(now);

        if (!state.isRunning() || state.getItemId() == null) {
            return;
        }

        IdleGeneratorItems.get(state.getItemId()).ifPresentOrElse(def -> {
            double baseIntervalMs = def.baseSeconds() * 1000.0;
            double interval = Math.max(1000.0, baseIntervalMs * Math.pow(0.85, state.getSpeedLevel()));

            double accumulated = state.getPartialProgress() + delta;
            long cycles = (long) (accumulated / interval);
            double remainder = accumulated - cycles * interval;
            state.setPartialProgressSilently(remainder);

            if (cycles > 0) {
                long produced = cycles * (1L + state.getYieldLevel());
                state.setStoredItems(state.getStoredItems() + produced);

                String log = Component.translatable("gui." + IdleGeneratorMod.MOD_ID + ".log.generated",
                        produced,
                        def.exampleStack().getHoverName().getString(),
                        formatDuration(Duration.ofMillis(delta))).getString();
                state.addLog(log);
            }
        }, () -> {
            state.setRunning(false);
            state.addLog(Component.translatable("gui." + IdleGeneratorMod.MOD_ID + ".log.invalid").getString());
        });
    }

    private static boolean consumeItems(Player player, ItemStack required) {
        Inventory inventory = player.getInventory();
        int needed = required.getCount();
        ItemStack probe = required.copy();

        int available = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, probe)) {
                available += stack.getCount();
            }
        }

        if (available < needed) {
            return false;
        }

        int remaining = needed;
        for (int i = 0; i < inventory.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (ItemStack.isSameItemSameComponents(stack, probe)) {
                int removed = Math.min(stack.getCount(), remaining);
                stack.shrink(removed);
                remaining -= removed;
            }
        }

        return true;
    }

    private static String formatDuration(Duration duration) {
        long seconds = duration.getSeconds();
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        if (hours > 0) {
            return String.format(Locale.ROOT, "%dh %dm %ds", hours, minutes, secs);
        }
        if (minutes > 0) {
            return String.format(Locale.ROOT, "%dm %ds", minutes, secs);
        }
        return String.format(Locale.ROOT, "%ds", secs);
    }

    public enum UpgradeType {
        SPEED,
        YIELD
    }
}
