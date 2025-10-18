package com.idlegenerator.state;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class IdleGeneratorState {
    private static final String KEY_RUNNING = "Running";
    private static final String KEY_ITEM = "Item";
    private static final String KEY_STORED = "Stored";
    private static final String KEY_PARTIAL = "Partial";
    private static final String KEY_LAST_REAL_TIME = "LastRealTime";
    private static final String KEY_SPEED = "Speed";
    private static final String KEY_YIELD = "Yield";
    private static final String KEY_LOGS = "Logs";

    private boolean running;
    private ResourceLocation itemId;
    private long storedItems;
    private double partialProgress;
    private long lastRealTime;
    private int speedLevel;
    private int yieldLevel;
    private final Deque<String> logs = new ArrayDeque<>();
    private boolean dirty;

    public IdleGeneratorState() {
    }

    public boolean isRunning() {
        return running;
    }

    public void setRunning(boolean running) {
        if (this.running != running) {
            this.running = running;
            markDirty();
        }
    }

    public ResourceLocation getItemId() {
        return itemId;
    }

    public void setItemId(ResourceLocation itemId) {
        if ((this.itemId == null && itemId != null) || (this.itemId != null && !this.itemId.equals(itemId))) {
            this.itemId = itemId;
            markDirty();
        }
    }

    public long getStoredItems() {
        return storedItems;
    }

    public void setStoredItems(long storedItems) {
        if (this.storedItems != storedItems) {
            this.storedItems = storedItems;
            markDirty();
        }
    }

    public double getPartialProgress() {
        return partialProgress;
    }

    public void setPartialProgress(double partialProgress) {
        if (Double.compare(this.partialProgress, partialProgress) != 0) {
            this.partialProgress = partialProgress;
            markDirty();
        }
    }

    public void setPartialProgressSilently(double partialProgress) {
        this.partialProgress = partialProgress;
    }

    public long getLastRealTime() {
        return lastRealTime;
    }

    public void setLastRealTime(long lastRealTime) {
        if (this.lastRealTime != lastRealTime) {
            this.lastRealTime = lastRealTime;
        }
    }

    public void setLastRealTimeSilently(long lastRealTime) {
        this.lastRealTime = lastRealTime;
    }

    public int getSpeedLevel() {
        return speedLevel;
    }

    public void setSpeedLevel(int speedLevel) {
        if (this.speedLevel != speedLevel) {
            this.speedLevel = speedLevel;
            markDirty();
        }
    }

    public int getYieldLevel() {
        return yieldLevel;
    }

    public void setYieldLevel(int yieldLevel) {
        if (this.yieldLevel != yieldLevel) {
            this.yieldLevel = yieldLevel;
            markDirty();
        }
    }

    public List<String> getLogs() {
        return List.copyOf(logs);
    }

    public void setLogs(List<String> entries) {
        logs.clear();
        logs.addAll(entries);
        markDirty();
    }

    public void addLog(String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        logs.addFirst(message);
        while (logs.size() > 8) {
            logs.removeLast();
        }
        markDirty();
    }

    public boolean consumeDirty() {
        boolean result = dirty;
        dirty = false;
        return result;
    }

    public void markDirty() {
        dirty = true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(KEY_RUNNING, running);
        if (itemId != null) {
            tag.putString(KEY_ITEM, itemId.toString());
        }
        tag.putLong(KEY_STORED, storedItems);
        tag.putDouble(KEY_PARTIAL, partialProgress);
        tag.putLong(KEY_LAST_REAL_TIME, lastRealTime);
        tag.putInt(KEY_SPEED, speedLevel);
        tag.putInt(KEY_YIELD, yieldLevel);

        ListTag logTag = new ListTag();
        for (String entry : logs) {
            logTag.add(StringTag.valueOf(entry));
        }
        tag.put(KEY_LOGS, logTag);
        return tag;
    }

    public static IdleGeneratorState fromTag(CompoundTag tag) {
        IdleGeneratorState state = new IdleGeneratorState();
        state.running = tag.getBoolean(KEY_RUNNING);
        if (tag.contains(KEY_ITEM)) {
            state.itemId = new ResourceLocation(tag.getString(KEY_ITEM));
        }
        state.storedItems = tag.getLong(KEY_STORED);
        state.partialProgress = tag.getDouble(KEY_PARTIAL);
        state.lastRealTime = tag.getLong(KEY_LAST_REAL_TIME);
        state.speedLevel = tag.getInt(KEY_SPEED);
        state.yieldLevel = tag.getInt(KEY_YIELD);

        ListTag logTag = tag.getList(KEY_LOGS, 8);
        for (int i = 0; i < logTag.size(); i++) {
            state.logs.addLast(logTag.getString(i));
        }
        state.dirty = false;
        return state;
    }

    public void toBuffer(FriendlyByteBuf buf) {
        buf.writeBoolean(running);
        buf.writeBoolean(itemId != null);
        if (itemId != null) {
            buf.writeResourceLocation(itemId);
        }
        buf.writeLong(storedItems);
        buf.writeDouble(partialProgress);
        buf.writeLong(lastRealTime);
        buf.writeVarInt(speedLevel);
        buf.writeVarInt(yieldLevel);
        buf.writeVarInt(logs.size());
        for (String entry : logs) {
            buf.writeUtf(entry);
        }
    }

    public static IdleGeneratorState fromBuffer(FriendlyByteBuf buf) {
        IdleGeneratorState state = new IdleGeneratorState();
        state.running = buf.readBoolean();
        if (buf.readBoolean()) {
            state.itemId = buf.readResourceLocation();
        }
        state.storedItems = buf.readLong();
        state.partialProgress = buf.readDouble();
        state.lastRealTime = buf.readLong();
        state.speedLevel = buf.readVarInt();
        state.yieldLevel = buf.readVarInt();
        int logCount = buf.readVarInt();
        for (int i = 0; i < logCount; i++) {
            state.logs.addLast(buf.readUtf());
        }
        state.dirty = false;
        return state;
    }

    public IdleGeneratorState copy() {
        IdleGeneratorState state = new IdleGeneratorState();
        state.running = running;
        state.itemId = itemId;
        state.storedItems = storedItems;
        state.partialProgress = partialProgress;
        state.lastRealTime = lastRealTime;
        state.speedLevel = speedLevel;
        state.yieldLevel = yieldLevel;
        state.logs.addAll(logs);
        state.dirty = dirty;
        return state;
    }
}
