package com.idlegenerator.server;

import com.idlegenerator.state.IdleGeneratorState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IdleGeneratorSavedData extends SavedData {
    private static final String KEY_PLAYERS = "Players";
    private static final String KEY_UUID = "UUID";
    private static final String KEY_STATE = "State";
    private static final String DATA_NAME = "idlegenerator_state";

    private final Map<UUID, IdleGeneratorState> states = new HashMap<>();

    public IdleGeneratorState getOrCreate(UUID uuid) {
        return states.computeIfAbsent(uuid, id -> new IdleGeneratorState());
    }

    public IdleGeneratorState get(UUID uuid) {
        return states.get(uuid);
    }

    public void set(UUID uuid, IdleGeneratorState state) {
        states.put(uuid, state);
        setDirty();
    }

    public static IdleGeneratorSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(IdleGeneratorSavedData::new, IdleGeneratorSavedData::load), DATA_NAME);
    }

    private static IdleGeneratorSavedData load(CompoundTag tag) {
        IdleGeneratorSavedData data = new IdleGeneratorSavedData();
        ListTag players = tag.getList(KEY_PLAYERS, Tag.TAG_COMPOUND);
        for (int i = 0; i < players.size(); i++) {
            CompoundTag entry = players.getCompound(i);
            UUID uuid = entry.getUUID(KEY_UUID);
            CompoundTag stateTag = entry.getCompound(KEY_STATE);
            IdleGeneratorState state = IdleGeneratorState.fromTag(stateTag);
            state.consumeDirty();
            data.states.put(uuid, state);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, IdleGeneratorState> entry : states.entrySet()) {
            CompoundTag playerTag = new CompoundTag();
            playerTag.putUUID(KEY_UUID, entry.getKey());
            playerTag.put(KEY_STATE, entry.getValue().save());
            list.add(playerTag);
        }
        tag.put(KEY_PLAYERS, list);
        return tag;
    }
}
