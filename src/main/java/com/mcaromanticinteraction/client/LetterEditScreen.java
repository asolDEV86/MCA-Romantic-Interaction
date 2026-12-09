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

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.item.LetterItem;
import com.mcaromanticinteraction.network.SaveLetterPayload;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.font.TextFieldHelper;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableInt;

/**
 * Single-page Letter editor mirroring Minecraft's BookEditScreen dimensions (192x192, text box 114x128)
 * centered on screen, with no pages.
 */
public class LetterEditScreen extends Screen {
    public static final ResourceLocation LETTER_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "textures/gui/letter.png");

    private static final int TEXT_WIDTH = 114;
    private static final int TEXT_HEIGHT = 128;
    private static final int IMAGE_WIDTH = 192;
    private static final int IMAGE_HEIGHT = 192;

    private static final Component EDIT_TITLE_LABEL =
            Component.translatable("screen.mcaromanticinteraction.letter.edit_title");
    private static final Component FINALIZE_WARNING_LABEL =
            Component.translatable("screen.mcaromanticinteraction.letter.finalize_warning");
    private static final FormattedCharSequence BLACK_CURSOR = FormattedCharSequence.forward("_", Style.EMPTY);
    private static final FormattedCharSequence GRAY_CURSOR =
            FormattedCharSequence.forward("_", Style.EMPTY.withColor(ChatFormatting.GRAY));

    private final Player owner;
    private final ItemStack letterStack;
    private final InteractionHand hand;
    private final Component ownerText;

    private String text = "";
    private String title = "";
    private boolean isModified;
    private boolean isSigning;
    private int frameTick;
    private long lastClickTime;
    private int lastIndex = -1;

    private final TextFieldHelper pageEdit = new TextFieldHelper(
            () -> this.text,
            this::setText,
            this::getClipboard,
            this::setClipboard,
            candidate -> candidate.length() < 1024 && this.font.wordWrapHeight(candidate, TEXT_WIDTH) <= TEXT_HEIGHT
    );
    private final TextFieldHelper titleEdit = new TextFieldHelper(
            () -> this.title,
            value -> this.title = value,
            this::getClipboard,
            this::setClipboard,
            candidate -> candidate.length() < 16
    );

    private Button doneButton;
    private Button signButton;
    private Button finalizeButton;
    private Button cancelButton;

    @Nullable
    private DisplayCache displayCache = DisplayCache.EMPTY;

    public LetterEditScreen(Player owner, ItemStack letterStack, InteractionHand hand) {
        super(GameNarrator.NO_TITLE);
        this.owner = owner;
        this.letterStack = letterStack;
        this.hand = hand;
        this.text = LetterItem.getText(letterStack);
        this.pageEdit.setCursorToEnd();
        this.ownerText = Component.translatable("book.byAuthor", owner.getName()).withStyle(ChatFormatting.DARK_GRAY);
    }

    private int leftPos() {
        return (this.width - IMAGE_WIDTH) / 2;
    }

    private int topPos() {
        return Math.max(4, (this.height - (IMAGE_HEIGHT + 24)) / 2);
    }

    private void setClipboard(String value) {
        if (this.minecraft != null) {
            TextFieldHelper.setClipboardContents(this.minecraft, value);
        }
    }

    private String getClipboard() {
        return this.minecraft != null ? TextFieldHelper.getClipboardContents(this.minecraft) : "";
    }

    private void setText(String newText) {
        this.text = newText;
        this.isModified = true;
        this.clearDisplayCache();
    }

    @Override
    public void tick() {
        super.tick();
        this.frameTick++;
    }

    @Override
    protected void init() {
        this.clearDisplayCache();
        int left = leftPos();
        int buttonsY = Math.min(topPos() + IMAGE_HEIGHT + 4, this.height - 24);

        this.signButton = this.addRenderableWidget(Button.builder(
                Component.translatable("book.signButton"),
                btn -> {
                    this.isSigning = true;
                    this.updateButtonVisibility();
                }
        ).bounds(left + 2, buttonsY, 92, 20).build());

        this.doneButton = this.addRenderableWidget(Button.builder(
                CommonComponents.GUI_DONE,
                btn -> {
                    this.minecraft.setScreen(null);
                    this.saveChanges(false);
                }
        ).bounds(left + 98, buttonsY, 92, 20).build());

        this.finalizeButton = this.addRenderableWidget(Button.builder(
                Component.translatable("book.finalizeButton"),
                btn -> {
                    if (this.isSigning) {
                        this.saveChanges(true);
                        this.minecraft.setScreen(null);
                    }
                }
        ).bounds(left + 2, buttonsY, 92, 20).build());

        this.cancelButton = this.addRenderableWidget(Button.builder(
                CommonComponents.GUI_CANCEL,
                btn -> {
                    if (this.isSigning) {
                        this.isSigning = false;
                    }
                    this.updateButtonVisibility();
                }
        ).bounds(left + 98, buttonsY, 92, 20).build());

        this.updateButtonVisibility();
    }

    private void updateButtonVisibility() {
        this.doneButton.visible = !this.isSigning;
        this.signButton.visible = !this.isSigning;
        this.cancelButton.visible = this.isSigning;
        this.finalizeButton.visible = this.isSigning;
        this.finalizeButton.active = !this.title.trim().isEmpty();
    }

    private void saveChanges(boolean sign) {
        if (!this.isModified && !sign) {
            return;
        }
        LetterItem.setText(this.letterStack, this.text);
        if (sign && !this.title.trim().isEmpty()) {
            LetterItem.signLetter(this.letterStack, this.title.trim(), this.owner.getName().getString());
        }
        PacketDistributor.sendToServer(new SaveLetterPayload(this.hand, this.text, sign, this.title.trim()));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (this.isSigning) {
            return this.titleKeyPressed(keyCode);
        }
        boolean handled = this.letterKeyPressed(keyCode);
        if (handled) {
            this.clearDisplayCache();
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (super.charTyped(codePoint, modifiers)) {
            return true;
        }
        if (this.isSigning) {
            boolean typed = this.titleEdit.charTyped(codePoint);
            if (typed) {
                this.updateButtonVisibility();
                this.isModified = true;
            }
            return typed;
        }
        if (StringUtil.isAllowedChatCharacter(codePoint)) {
            this.pageEdit.insertText(Character.toString(codePoint));
            this.clearDisplayCache();
            return true;
        }
        return false;
    }

    private boolean letterKeyPressed(int keyCode) {
        if (Screen.isSelectAll(keyCode)) {
            this.pageEdit.selectAll();
            return true;
        }
        if (Screen.isCopy(keyCode)) {
            this.pageEdit.copy();
            return true;
        }
        if (Screen.isPaste(keyCode)) {
            this.pageEdit.paste();
            return true;
        }
        if (Screen.isCut(keyCode)) {
            this.pageEdit.cut();
            return true;
        }
        TextFieldHelper.CursorStep step = Screen.hasControlDown()
                ? TextFieldHelper.CursorStep.WORD
                : TextFieldHelper.CursorStep.CHARACTER;
        return switch (keyCode) {
            case 257, 335 -> {
                this.pageEdit.insertText("\n");
                yield true;
            }
            case 259 -> {
                this.pageEdit.removeFromCursor(-1, step);
                yield true;
            }
            case 261 -> {
                this.pageEdit.removeFromCursor(1, step);
                yield true;
            }
            case 262 -> {
                this.pageEdit.moveBy(1, Screen.hasShiftDown(), step);
                yield true;
            }
            case 263 -> {
                this.pageEdit.moveBy(-1, Screen.hasShiftDown(), step);
                yield true;
            }
            case 264 -> {
                this.changeLine(1);
                yield true;
            }
            case 265 -> {
                this.changeLine(-1);
                yield true;
            }
            case 268 -> {
                this.keyHome();
                yield true;
            }
            case 269 -> {
                this.keyEnd();
                yield true;
            }
            default -> false;
        };
    }

    private void changeLine(int offset) {
        int cursorPos = this.pageEdit.getCursorPos();
        int newPos = this.getDisplayCache().changeLine(cursorPos, offset);
        this.pageEdit.setCursorPos(newPos, Screen.hasShiftDown());
    }

    private void keyHome() {
        if (Screen.hasControlDown()) {
            this.pageEdit.setCursorToStart(Screen.hasShiftDown());
        } else {
            int cursorPos = this.pageEdit.getCursorPos();
            int lineStart = this.getDisplayCache().findLineStart(cursorPos);
            this.pageEdit.setCursorPos(lineStart, Screen.hasShiftDown());
        }
    }

    private void keyEnd() {
        if (Screen.hasControlDown()) {
            this.pageEdit.setCursorToEnd(Screen.hasShiftDown());
        } else {
            DisplayCache cache = this.getDisplayCache();
            int cursorPos = this.pageEdit.getCursorPos();
            int lineEnd = cache.findLineEnd(cursorPos);
            this.pageEdit.setCursorPos(lineEnd, Screen.hasShiftDown());
        }
    }

    private boolean titleKeyPressed(int keyCode) {
        switch (keyCode) {
            case 257, 335 -> {
                if (!this.title.trim().isEmpty()) {
                    this.saveChanges(true);
                    this.minecraft.setScreen(null);
                }
                return true;
            }
            case 259 -> {
                this.titleEdit.removeCharsFromCursor(-1);
                this.updateButtonVisibility();
                this.isModified = true;
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.setFocused(null);

        int left = leftPos();
        int top = topPos();

        if (this.isSigning) {
            boolean blink = this.frameTick / 6 % 2 == 0;
            FormattedCharSequence titleSeq = FormattedCharSequence.composite(
                    FormattedCharSequence.forward(this.title, Style.EMPTY),
                    blink ? BLACK_CURSOR : GRAY_CURSOR
            );
            int editTitleWidth = this.font.width(EDIT_TITLE_LABEL);
            guiGraphics.drawString(this.font, EDIT_TITLE_LABEL, left + 36 + (TEXT_WIDTH - editTitleWidth) / 2, top + 32, 0, false);
            int titleWidth = this.font.width(titleSeq);
            guiGraphics.drawString(this.font, titleSeq, left + 36 + (TEXT_WIDTH - titleWidth) / 2, top + 48, 0, false);
            int ownerWidth = this.font.width(this.ownerText);
            guiGraphics.drawString(this.font, this.ownerText, left + 36 + (TEXT_WIDTH - ownerWidth) / 2, top + 60, 0, false);
            guiGraphics.drawWordWrap(this.font, FINALIZE_WARNING_LABEL, left + 36, top + 82, TEXT_WIDTH, 0);
        } else {
            DisplayCache cache = this.getDisplayCache();
            for (LineInfo line : cache.lines) {
                guiGraphics.drawString(this.font, line.asComponent, line.x, line.y, -16777216, false);
            }
            this.renderHighlight(guiGraphics, cache.selection);
            this.renderCursor(guiGraphics, cache.cursor, cache.cursorAtEnd);
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
        guiGraphics.blit(LETTER_TEXTURE, leftPos(), topPos(), 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
    }

    private void renderCursor(GuiGraphics guiGraphics, Pos2i pos, boolean atEnd) {
        if (this.frameTick / 6 % 2 == 0) {
            Pos2i screenPos = this.convertLocalToScreen(pos);
            if (!atEnd) {
                guiGraphics.fill(screenPos.x, screenPos.y - 1, screenPos.x + 1, screenPos.y + 9, -16777216);
            } else {
                guiGraphics.drawString(this.font, "_", screenPos.x, screenPos.y, 0, false);
            }
        }
    }

    private void renderHighlight(GuiGraphics guiGraphics, Rect2i[] rects) {
        RenderSystem.enableColorLogicOp();
        RenderSystem.logicOp(GlStateManager.LogicOp.OR_REVERSE);
        for (Rect2i rect : rects) {
            int x0 = rect.getX();
            int y0 = rect.getY();
            int x1 = x0 + rect.getWidth();
            int y1 = y0 + rect.getHeight();
            guiGraphics.fill(RenderType.guiTextHighlight(), x0, y0, x1, y1, -16776961);
        }
        RenderSystem.disableColorLogicOp();
    }

    private Pos2i convertScreenToLocal(Pos2i pos) {
        return new Pos2i(pos.x - leftPos() - 36, pos.y - topPos() - 30);
    }

    private Pos2i convertLocalToScreen(Pos2i pos) {
        return new Pos2i(pos.x + leftPos() + 36, pos.y + topPos() + 30);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && !this.isSigning) {
            long now = Util.getMillis();
            DisplayCache cache = this.getDisplayCache();
            int index = cache.getIndexAtPosition(this.font, this.convertScreenToLocal(new Pos2i((int) mouseX, (int) mouseY)));
            if (index >= 0) {
                if (index == this.lastIndex && now - this.lastClickTime < 250L) {
                    if (!this.pageEdit.isSelecting()) {
                        this.selectWord(index);
                    } else {
                        this.pageEdit.selectAll();
                    }
                } else {
                    this.pageEdit.setCursorPos(index, Screen.hasShiftDown());
                }
                this.clearDisplayCache();
            }
            this.lastIndex = index;
            this.lastClickTime = now;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (super.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        if (button == 0 && !this.isSigning) {
            DisplayCache cache = this.getDisplayCache();
            int index = cache.getIndexAtPosition(this.font, this.convertScreenToLocal(new Pos2i((int) mouseX, (int) mouseY)));
            this.pageEdit.setCursorPos(index, true);
            this.clearDisplayCache();
        }
        return true;
    }

    private void selectWord(int index) {
        this.pageEdit.setSelectionRange(
                StringSplitter.getWordPosition(this.text, -1, index, false),
                StringSplitter.getWordPosition(this.text, 1, index, false)
        );
    }

    private DisplayCache getDisplayCache() {
        if (this.displayCache == null) {
            this.displayCache = this.rebuildDisplayCache();
        }
        return this.displayCache;
    }

    private void clearDisplayCache() {
        this.displayCache = null;
    }

    private DisplayCache rebuildDisplayCache() {
        String content = this.text;
        if (content.isEmpty()) {
            return DisplayCache.EMPTY;
        }
        int cursorPos = this.pageEdit.getCursorPos();
        int selectionPos = this.pageEdit.getSelectionPos();
        IntList lineStarts = new IntArrayList();
        List<LineInfo> lines = new ArrayList<>();
        MutableInt lineCount = new MutableInt();
        MutableBoolean endsWithNewline = new MutableBoolean();
        StringSplitter splitter = this.font.getSplitter();

        splitter.splitLines(content, TEXT_WIDTH, Style.EMPTY, true, (style, start, end) -> {
            int lineIdx = lineCount.getAndIncrement();
            String rawLine = content.substring(start, end);
            endsWithNewline.setValue(rawLine.endsWith("\n"));
            String trimmedLine = StringUtils.stripEnd(rawLine, " \n");
            int lineY = lineIdx * 9;
            Pos2i screenPos = this.convertLocalToScreen(new Pos2i(0, lineY));
            lineStarts.add(start);
            lines.add(new LineInfo(style, trimmedLine, screenPos.x, screenPos.y));
        });

        int[] lineStartArray = lineStarts.toIntArray();
        boolean cursorAtEnd = cursorPos == content.length();
        Pos2i cursorPoint;
        if (cursorAtEnd && endsWithNewline.isTrue()) {
            cursorPoint = new Pos2i(0, lines.size() * 9);
        } else {
            int lineIdx = findLineFromPos(lineStartArray, cursorPos);
            int offsetX = this.font.width(content.substring(lineStartArray[lineIdx], cursorPos));
            cursorPoint = new Pos2i(offsetX, lineIdx * 9);
        }

        List<Rect2i> highlights = new ArrayList<>();
        if (cursorPos != selectionPos) {
            int selStart = Math.min(cursorPos, selectionPos);
            int selEnd = Math.max(cursorPos, selectionPos);
            int startLine = findLineFromPos(lineStartArray, selStart);
            int endLine = findLineFromPos(lineStartArray, selEnd);
            if (startLine == endLine) {
                int y = startLine * 9;
                int lineStart = lineStartArray[startLine];
                highlights.add(this.createPartialLineSelection(content, splitter, selStart, selEnd, y, lineStart));
            } else {
                int firstLineEnd = startLine + 1 > lineStartArray.length ? content.length() : lineStartArray[startLine + 1];
                highlights.add(this.createPartialLineSelection(content, splitter, selStart, firstLineEnd, startLine * 9, lineStartArray[startLine]));
                for (int line = startLine + 1; line < endLine; line++) {
                    int y = line * 9;
                    String fullLine = content.substring(lineStartArray[line], lineStartArray[line + 1]);
                    int lineWidth = (int) splitter.stringWidth(fullLine);
                    highlights.add(this.createSelection(new Pos2i(0, y), new Pos2i(lineWidth, y + 9)));
                }
                highlights.add(this.createPartialLineSelection(content, splitter, lineStartArray[endLine], selEnd, endLine * 9, lineStartArray[endLine]));
            }
        }

        return new DisplayCache(
                content,
                cursorPoint,
                cursorAtEnd,
                lineStartArray,
                lines.toArray(new LineInfo[0]),
                highlights.toArray(new Rect2i[0])
        );
    }

    private static int findLineFromPos(int[] lineStarts, int pos) {
        int i = Arrays.binarySearch(lineStarts, pos);
        return i < 0 ? -(i + 2) : i;
    }

    private Rect2i createPartialLineSelection(
            String content,
            StringSplitter splitter,
            int startPos,
            int endPos,
            int y,
            int lineStart
    ) {
        String beforeStart = content.substring(lineStart, startPos);
        String beforeEnd = content.substring(lineStart, endPos);
        Pos2i p0 = new Pos2i((int) splitter.stringWidth(beforeStart), y);
        Pos2i p1 = new Pos2i((int) splitter.stringWidth(beforeEnd), y + 9);
        return this.createSelection(p0, p1);
    }

    private Rect2i createSelection(Pos2i localA, Pos2i localB) {
        Pos2i sA = this.convertLocalToScreen(localA);
        Pos2i sB = this.convertLocalToScreen(localB);
        int x0 = Math.min(sA.x, sB.x);
        int x1 = Math.max(sA.x, sB.x);
        int y0 = Math.min(sA.y, sB.y);
        int y1 = Math.max(sA.y, sB.y);
        return new Rect2i(x0, y0, x1 - x0, y1 - y0);
    }

    private record Pos2i(int x, int y) {}

    private static class LineInfo {
        final Style style;
        final String contents;
        final Component asComponent;
        final int x;
        final int y;

        LineInfo(Style style, String contents, int x, int y) {
            this.style = style;
            this.contents = contents;
            this.x = x;
            this.y = y;
            this.asComponent = Component.literal(contents).setStyle(style);
        }
    }

    private static class DisplayCache {
        static final DisplayCache EMPTY = new DisplayCache(
                "",
                new Pos2i(0, 0),
                true,
                new int[]{0},
                new LineInfo[]{new LineInfo(Style.EMPTY, "", 0, 0)},
                new Rect2i[0]
        );

        private final String fullText;
        final Pos2i cursor;
        final boolean cursorAtEnd;
        private final int[] lineStarts;
        final LineInfo[] lines;
        final Rect2i[] selection;

        DisplayCache(
                String fullText,
                Pos2i cursor,
                boolean cursorAtEnd,
                int[] lineStarts,
                LineInfo[] lines,
                Rect2i[] selection
        ) {
            this.fullText = fullText;
            this.cursor = cursor;
            this.cursorAtEnd = cursorAtEnd;
            this.lineStarts = lineStarts;
            this.lines = lines;
            this.selection = selection;
        }

        int getIndexAtPosition(Font font, Pos2i localPos) {
            int lineIdx = localPos.y / 9;
            if (lineIdx < 0) {
                return 0;
            }
            if (lineIdx >= this.lines.length) {
                return this.fullText.length();
            }
            LineInfo line = this.lines[lineIdx];
            return this.lineStarts[lineIdx] + font.getSplitter().plainIndexAtWidth(line.contents, localPos.x, line.style);
        }

        int changeLine(int cursorPos, int offset) {
            int lineIdx = findLineFromPos(this.lineStarts, cursorPos);
            int targetLine = lineIdx + offset;
            if (targetLine < 0 || targetLine >= this.lineStarts.length) {
                return cursorPos;
            }
            int col = cursorPos - this.lineStarts[lineIdx];
            int targetLen = this.lines[targetLine].contents.length();
            return this.lineStarts[targetLine] + Math.min(col, targetLen);
        }

        int findLineStart(int cursorPos) {
            int lineIdx = findLineFromPos(this.lineStarts, cursorPos);
            return this.lineStarts[lineIdx];
        }

        int findLineEnd(int cursorPos) {
            int lineIdx = findLineFromPos(this.lineStarts, cursorPos);
            return this.lineStarts[lineIdx] + this.lines[lineIdx].contents.length();
        }
    }
}
