package com.idlegenerator.data;

import com.google.common.collect.ImmutableList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class IdleGeneratorItems {
    public record Definition(ResourceLocation id, ItemStack exampleStack, int baseSeconds) {
    }

    private static final Map<ResourceLocation, Definition> DEFINITIONS = new LinkedHashMap<>();

    static {
        register(Items.COAL, 30);
        register(Items.IRON_INGOT, 60);
        register(Items.GOLD_INGOT, 80);
        register(Items.NETHERITE_SCRAP, 180);
        register(Items.REDSTONE, 45);
        register(Items.DIAMOND, 120);
    }

    private IdleGeneratorItems() {
    }

    private static void register(Item item, int baseSeconds) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);

        DEFINITIONS.put(id, new Definition(id, new ItemStack(item), baseSeconds));
    }

    public static Optional<Definition> get(ResourceLocation id) {
        return Optional.ofNullable(DEFINITIONS.get(id));
    }

    public static Collection<Definition> all() {
        return ImmutableList.copyOf(DEFINITIONS.values());
    }
}
