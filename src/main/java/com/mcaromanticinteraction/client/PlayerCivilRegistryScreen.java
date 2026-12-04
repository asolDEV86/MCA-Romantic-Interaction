package com.mcaromanticinteraction.client;

import java.util.ArrayList;
import java.util.List;

import com.mcaromanticinteraction.network.OpenPlayerCivilRegistryPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

/**
 * Book-styled screen displaying married player couples across all villages.
 */
public class PlayerCivilRegistryScreen extends Screen {
    private static final ResourceLocation BOOK_LOCATION =
            ResourceLocation.withDefaultNamespace("textures/gui/book.png");

    private static final int IMAGE_WIDTH = 192;
    private static final int IMAGE_HEIGHT = 192;
    private static final int TEXT_WIDTH = 114;
    private static final int LINES_PER_PAGE = 11;
    private static final int TEXT_COLOR = 0xFF2B2219;

    private final List<List<FormattedCharSequence>> pages = new ArrayList<>();
    private int currentPage = 0;
    private PageButton forwardButton;
    private PageButton backButton;

    public PlayerCivilRegistryScreen(List<String> rawEntries) {
        super(Component.translatable("item.mcaromanticinteraction.player_civil_registry"));
        buildPages(rawEntries);
    }

    public static void open(OpenPlayerCivilRegistryPayload payload) {
        Minecraft.getInstance().setScreen(new PlayerCivilRegistryScreen(payload.entries()));
    }

    private void buildPages(List<String> rawEntries) {
        this.pages.clear();
        var font = Minecraft.getInstance().font;
        List<FormattedCharSequence> currentLines = new ArrayList<>();

        if (rawEntries.isEmpty()) {
            currentLines.addAll(font.split(
                    Component.translatable("screen.mcaromanticinteraction.player_civil_registry.empty"),
                    TEXT_WIDTH
            ));
            this.pages.add(currentLines);
            return;
        }

        for (String entry : rawEntries) {
            String[] parts = entry.split("\\|", 2);
            Component lineComp = parts.length == 2
                    ? Component.translatable("screen.mcaromanticinteraction.player_civil_registry.entry", parts[0], parts[1])
                    : Component.literal(entry);
            List<FormattedCharSequence> wrapped = font.split(lineComp, TEXT_WIDTH);
            if (!currentLines.isEmpty() && currentLines.size() + wrapped.size() > LINES_PER_PAGE) {
                this.pages.add(currentLines);
                currentLines = new ArrayList<>();
            }
            currentLines.addAll(wrapped);
            if (currentLines.size() < LINES_PER_PAGE) {
                currentLines.add(FormattedCharSequence.EMPTY);
            }
        }
        if (!currentLines.isEmpty()) {
            this.pages.add(currentLines);
        }
    }

    @Override
    protected void init() {
        super.init();
        int leftPos = (this.width - IMAGE_WIDTH) / 2;
        int topPos = 2;

        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                        .bounds(this.width / 2 - 100, 196, 200, 20)
                        .build()
        );
        this.forwardButton = this.addRenderableWidget(
                new PageButton(leftPos + 116, topPos + 159, true, b -> pageForward(), true)
        );
        this.backButton = this.addRenderableWidget(
                new PageButton(leftPos + 43, topPos + 159, false, b -> pageBack(), true)
        );
        updateButtonVisibility();
    }

    private void pageForward() {
        if (this.currentPage < this.pages.size() - 1) {
            this.currentPage++;
            updateButtonVisibility();
        }
    }

    private void pageBack() {
        if (this.currentPage > 0) {
            this.currentPage--;
            updateButtonVisibility();
        }
    }

    private void updateButtonVisibility() {
        this.forwardButton.visible = this.currentPage < this.pages.size() - 1;
        this.backButton.visible = this.currentPage > 0;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
        int leftPos = (this.width - IMAGE_WIDTH) / 2;
        guiGraphics.blit(BOOK_LOCATION, leftPos, 2, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int leftPos = (this.width - IMAGE_WIDTH) / 2;

        Component pageIndicator = Component.translatable(
                "book.pageIndicator",
                this.currentPage + 1,
                Math.max(1, this.pages.size())
        );
        int indicatorWidth = this.font.width(pageIndicator);
        guiGraphics.drawString(this.font, pageIndicator, leftPos - indicatorWidth + 192 - 44, 18, 0, false);

        guiGraphics.drawString(this.font, this.title, leftPos + 36, 30, TEXT_COLOR, false);

        List<FormattedCharSequence> lines = this.pages.get(this.currentPage);
        int y = 44;
        for (FormattedCharSequence line : lines) {
            guiGraphics.drawString(this.font, line, leftPos + 36, y, TEXT_COLOR, false);
            y += 9;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
