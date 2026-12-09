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

import com.mcaromanticinteraction.item.LetterItem;
import java.util.List;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * Single-page read-only Letter viewer using the same centered 192x192 letter texture
 * and 114x128 text dimensions as LetterEditScreen.
 */
public class LetterViewScreen extends Screen {
    private static final int TEXT_WIDTH = 114;
    private static final int IMAGE_WIDTH = 192;
    private static final int IMAGE_HEIGHT = 192;

    private final List<FormattedCharSequence> cachedLines;
    private final String text;

    public LetterViewScreen(ItemStack letterStack) {
        super(GameNarrator.NO_TITLE);
        this.text = LetterItem.getText(letterStack);
        this.cachedLines = List.of();
    }

    private int leftPos() {
        return (this.width - IMAGE_WIDTH) / 2;
    }

    private int topPos() {
        return Math.max(4, (this.height - (IMAGE_HEIGHT + 24)) / 2);
    }

    @Override
    protected void init() {
        int left = leftPos();
        int buttonY = Math.min(topPos() + IMAGE_HEIGHT + 4, this.height - 24);
        this.addRenderableWidget(Button.builder(
                CommonComponents.GUI_DONE,
                btn -> this.minecraft.setScreen(null)
        ).bounds(left + 2, buttonY, IMAGE_WIDTH - 4, 20).build());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int textX = leftPos() + 36;
        int textY = topPos() + 30;
        List<FormattedCharSequence> lines = this.font.split(Component.literal(this.text), TEXT_WIDTH);
        int maxLines = Math.min(14, lines.size());
        for (int i = 0; i < maxLines; i++) {
            guiGraphics.drawString(this.font, lines.get(i), textX, textY + i * 9, 0, false);
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
        guiGraphics.blit(LetterEditScreen.LETTER_TEXTURE, leftPos(), topPos(), 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
    }
}
