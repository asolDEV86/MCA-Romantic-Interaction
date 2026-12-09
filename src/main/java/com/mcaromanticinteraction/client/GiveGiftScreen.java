/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.client;

import com.mcaromanticinteraction.menu.GiveGiftMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class GiveGiftScreen extends AbstractContainerScreen<GiveGiftMenu> {
    private static final int ACTION_BUTTON_WIDTH = 76;
    private static final int ACTION_BUTTON_HEIGHT = 18;

    private Button sendButton;

    public GiveGiftScreen(GiveGiftMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 156;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 63;
    }

    @Override
    protected void init() {
        super.init();
        int buttonY = this.topPos + 40;
        int sendButtonX = this.leftPos + 8;
        int backButtonX = this.leftPos + this.imageWidth - 8 - ACTION_BUTTON_WIDTH;

        this.sendButton = Button.builder(
                        Component.translatable("screen.mcaromanticinteraction.give_gift.send"),
                        btn -> {
                            if (this.minecraft != null && this.minecraft.gameMode != null) {
                                this.minecraft.gameMode.handleInventoryButtonClick(
                                        this.menu.containerId,
                                        GiveGiftMenu.BUTTON_SEND
                                );
                            }
                        }
                )
                .bounds(sendButtonX, buttonY, ACTION_BUTTON_WIDTH, ACTION_BUTTON_HEIGHT)
                .build();
        this.sendButton.active = this.menu.hasGift();
        this.addRenderableWidget(this.sendButton);

        Button backButton = Button.builder(
                        Component.translatable("screen.mcaromanticinteraction.option.back"),
                        btn -> {
                            if (this.minecraft != null && this.minecraft.gameMode != null) {
                                this.minecraft.gameMode.handleInventoryButtonClick(
                                        this.menu.containerId,
                                        GiveGiftMenu.BUTTON_BACK
                                );
                            }
                        }
                )
                .bounds(backButtonX, buttonY, ACTION_BUTTON_WIDTH, ACTION_BUTTON_HEIGHT)
                .build();
        this.addRenderableWidget(backButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.sendButton != null) {
            this.sendButton.active = this.menu.hasGift();
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (this.sendButton != null) {
            this.sendButton.active = this.menu.hasGift();
        }
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;

        // Vanilla-style panel background
        guiGraphics.fill(x, y, x + w, y + h, 0xFF000000);
        guiGraphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        guiGraphics.fill(x + 1, y + 1, x + w - 2, y + 2, 0xFFFFFFFF);
        guiGraphics.fill(x + 1, y + 1, x + 2, y + h - 2, 0xFFFFFFFF);
        guiGraphics.fill(x + 2, y + h - 2, x + w - 1, y + h - 1, 0xFF555555);
        guiGraphics.fill(x + w - 2, y + 2, x + w - 1, y + h - 1, 0xFF555555);

        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            drawVanillaSlot(guiGraphics, sx, sy);
            if (slot.index < GiveGiftMenu.GIFT_SLOTS) {
                // Subtle warm tint to highlight the gift placement slots
                guiGraphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x26E53935);
            }
        }
    }

    private static void drawVanillaSlot(GuiGraphics guiGraphics, int x, int y) {
        guiGraphics.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
        guiGraphics.fill(x, y, x + 17, y + 1, 0xFF373737);
        guiGraphics.fill(x, y, x + 1, y + 17, 0xFF373737);
        guiGraphics.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        guiGraphics.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
    }
}
