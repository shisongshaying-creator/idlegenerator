package com.idlegenerator.client.screen;

import com.idlegenerator.data.IdleGeneratorItems;
import com.idlegenerator.data.IdleGeneratorItems.Definition;
import com.idlegenerator.network.IdleGeneratorNetwork;
import com.idlegenerator.network.packet.CollectItemsPacket;
import com.idlegenerator.network.packet.StartGenerationPacket;
import com.idlegenerator.network.packet.UpgradePacket;
import com.idlegenerator.server.IdleGeneratorStateManager;
import com.idlegenerator.state.IdleGeneratorState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class IdleGeneratorScreen extends Screen {
    private static final int LEFT_PANEL_WIDTH = 170;
    private static final int MARGIN = 20;

    private IdleGeneratorState state;
    private final List<Definition> definitions = new ArrayList<>(IdleGeneratorItems.all());
    private final Map<ResourceLocation, Button> itemButtons = new HashMap<>();
    private ResourceLocation selectedItem;
    private Button startButton;
    private Button collectButton;
    private Button speedButton;
    private Button yieldButton;
    private double partialProgressAtSync;
    private long syncTimestamp;

    public IdleGeneratorScreen(IdleGeneratorState initialState) {
        super(Component.translatable("screen.idlegenerator.title"));
        this.state = initialState.copy();
        this.partialProgressAtSync = this.state.getPartialProgress();
        this.syncTimestamp = System.currentTimeMillis();
        this.selectedItem = this.state.getItemId();
        if (this.selectedItem == null && !definitions.isEmpty()) {
            this.selectedItem = definitions.get(0).id();
        }
    }

    @Override
    protected void init() {
        super.init();
        itemButtons.clear();
        int x = MARGIN;
        int y = MARGIN + 30;

        for (Definition definition : definitions) {
            ResourceLocation id = definition.id();
            Button button = Button.builder(Component.literal(definition.exampleStack().getHoverName().getString()), btn -> {
                selectedItem = id;
                refreshItemButtons();
                updateButtonStates();
            }).bounds(x + 10, y, LEFT_PANEL_WIDTH - 20, 20).build();
            itemButtons.put(id, button);
            addRenderableWidget(button);
            y += 24;
        }

        int rightX = x + LEFT_PANEL_WIDTH + 10;
        int buttonWidth = 110;
        int buttonHeight = 20;
        int bottomAreaY = height - MARGIN - buttonHeight * 2 - 10;

        startButton = addRenderableWidget(Button.builder(Component.translatable("gui.idlegenerator.run"), btn -> {
            if (selectedItem != null) {
                IdleGeneratorNetwork.sendToServer(new StartGenerationPacket(selectedItem));
            }
        }).bounds(rightX, bottomAreaY, buttonWidth, buttonHeight).build());

        collectButton = addRenderableWidget(Button.builder(Component.translatable("gui.idlegenerator.collect"), btn -> IdleGeneratorNetwork.sendToServer(new CollectItemsPacket()))
                .bounds(rightX + buttonWidth + 10, bottomAreaY, buttonWidth, buttonHeight).build());

        speedButton = addRenderableWidget(Button.builder(Component.translatable("gui.idlegenerator.upgrade.speed"), btn -> IdleGeneratorNetwork.sendToServer(new UpgradePacket(IdleGeneratorStateManager.UpgradeType.SPEED)))
                .bounds(rightX, bottomAreaY + buttonHeight + 6, buttonWidth, buttonHeight).build());

        yieldButton = addRenderableWidget(Button.builder(Component.translatable("gui.idlegenerator.upgrade.yield"), btn -> IdleGeneratorNetwork.sendToServer(new UpgradePacket(IdleGeneratorStateManager.UpgradeType.YIELD)))
                .bounds(rightX + buttonWidth + 10, bottomAreaY + buttonHeight + 6, buttonWidth, buttonHeight).build());

        refreshItemButtons();
        updateButtonStates();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int leftX = MARGIN;
        int rightX = leftX + LEFT_PANEL_WIDTH + 10;
        int rightWidth = width - rightX - MARGIN;
        int logHeight = 150;

        graphics.fill(leftX, MARGIN, leftX + LEFT_PANEL_WIDTH, height - MARGIN, 0x44000000);
        graphics.fill(rightX, MARGIN, rightX + rightWidth, MARGIN + logHeight, 0x44000000);
        graphics.fill(rightX, MARGIN + logHeight + 10, rightX + rightWidth, height - MARGIN - 70, 0x44000000);

        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawString(font, title, (width - font.width(title)) / 2, 8, 0xFFFFFF, false);

        graphics.drawString(font, Component.translatable("gui.idlegenerator.available_items"), leftX + 10, MARGIN + 10, 0xFFD070, false);
        graphics.drawString(font, Component.translatable("gui.idlegenerator.logs"), rightX + 8, MARGIN + 8, 0xFFD070, false);

        List<String> logs = state.getLogs();
        int logY = MARGIN + 26;
        for (int i = 0; i < logs.size(); i++) {
            graphics.drawString(font, logs.get(i), rightX + 10, logY + i * (font.lineHeight + 2), 0xFFFFFF, false);
        }

        Optional<Definition> maybeDefinition = selectedItem != null ? IdleGeneratorItems.get(selectedItem) : Optional.empty();
        int infoY = MARGIN + logHeight + 20;
        if (maybeDefinition.isPresent()) {
            Definition definition = maybeDefinition.get();
            graphics.drawString(font, Component.translatable("gui.idlegenerator.selected", definition.exampleStack().getHoverName()), rightX + 10, infoY, 0xFFFFFF, false);

            double intervalMs = computeIntervalMillis(definition);
            double perItemMs = intervalMs / Math.max(1, 1 + state.getYieldLevel());
            double partial = partialProgressAtSync + Math.max(0L, System.currentTimeMillis() - syncTimestamp);
            double remaining = Math.max(0.0, intervalMs - partial);

            graphics.drawString(font, Component.translatable("gui.idlegenerator.time_per_cycle", formatSeconds(intervalMs / 1000.0)), rightX + 10, infoY + 16, 0xD0D0D0, false);
            graphics.drawString(font, Component.translatable("gui.idlegenerator.time_per_item", formatSeconds(perItemMs / 1000.0)), rightX + 10, infoY + 30, 0xD0D0D0, false);
            graphics.drawString(font, Component.translatable("gui.idlegenerator.next_item", formatSeconds(remaining / 1000.0)), rightX + 10, infoY + 44, 0xD0D0D0, false);
        } else {
            graphics.drawString(font, Component.translatable("gui.idlegenerator.no_selection"), rightX + 10, infoY, 0xFFFFFF, false);
        }

        int statusY = height - MARGIN - 70 + 12;
        graphics.drawString(font, Component.translatable("gui.idlegenerator.status.running", Component.translatable(state.isRunning() ? "gui.idlegenerator.status.on" : "gui.idlegenerator.status.off")), rightX + 10, statusY, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.idlegenerator.status.stored", state.getStoredItems()), rightX + 10, statusY + 14, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.idlegenerator.status.speed", state.getSpeedLevel()), rightX + 10, statusY + 28, 0xFFFFFF, false);
        graphics.drawString(font, Component.translatable("gui.idlegenerator.status.yield", state.getYieldLevel()), rightX + 10, statusY + 42, 0xFFFFFF, false);

        maybeDefinition.ifPresent(def -> {
            int costSpeed = 8 + state.getSpeedLevel() * 4;
            int costYield = 12 + state.getYieldLevel() * 6;
            graphics.drawString(font, Component.translatable("gui.idlegenerator.upgrade.cost", def.exampleStack().getHoverName(), costSpeed), rightX + 10, statusY + 56, 0xA0E0FF, false);
            graphics.drawString(font, Component.translatable("gui.idlegenerator.upgrade.cost_yield", def.exampleStack().getHoverName(), costYield), rightX + 10, statusY + 70, 0xA0E0FF, false);
        });
    }

    public void updateState(IdleGeneratorState newState) {
        this.state = newState.copy();
        this.partialProgressAtSync = state.getPartialProgress();
        this.syncTimestamp = System.currentTimeMillis();
        if (state.getItemId() != null) {
            this.selectedItem = state.getItemId();
        }
        refreshItemButtons();
        updateButtonStates();
    }

    private void refreshItemButtons() {
        for (Definition definition : definitions) {
            Button button = itemButtons.get(definition.id());
            if (button != null) {
                boolean selected = definition.id().equals(selectedItem);
                Component name = definition.exampleStack().getHoverName();
                Component message = Component.literal(selected ? "▶ " : "  ").append(name);
                button.setMessage(message);
            }
        }
    }

    private void updateButtonStates() {
        if (startButton != null) {
            startButton.active = selectedItem != null;
        }
        if (collectButton != null) {
            collectButton.active = state.getStoredItems() > 0;
        }
        boolean hasSelection = selectedItem != null;
        if (speedButton != null) {
            speedButton.active = hasSelection;
        }
        if (yieldButton != null) {
            yieldButton.active = hasSelection;
        }
    }

    private double computeIntervalMillis(Definition definition) {
        double base = definition.baseSeconds() * 1000.0;
        return Math.max(1000.0, base * Math.pow(0.85, state.getSpeedLevel()));
    }

    private String formatSeconds(double seconds) {
        if (seconds >= 60) {
            int minutes = (int) (seconds / 60);
            int secs = (int) Math.round(seconds % 60);
            return String.format("%d:%02d", minutes, secs);
        }
        return String.format("%.1fs", seconds);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
