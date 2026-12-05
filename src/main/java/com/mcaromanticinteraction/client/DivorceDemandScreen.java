package com.mcaromanticinteraction.client;

import java.util.UUID;

import com.mcaromanticinteraction.network.DivorceOfferPayload;
import com.mcaromanticinteraction.network.DivorceOfferResponsePayload;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Screen shown to the spouse to pick 0..64 diamonds to accept a divorce, or reject it.
 */
public class DivorceDemandScreen extends Screen {
    private static final int MAX_DIAMONDS = 64;

    private final UUID requesterUuid;
    private int diamondAmount = 0;
    private EditBox amountBox;
    private boolean updatingBox = false;
    private boolean responded = false;

    public DivorceDemandScreen(UUID requesterUuid, String requesterName) {
        super(Component.translatable("screen.mcaromanticinteraction.divorce_demand.title", requesterName));
        this.requesterUuid = requesterUuid;
    }

    public static void open(DivorceOfferPayload payload) {
        Minecraft.getInstance().setScreen(new DivorceDemandScreen(payload.requesterUuid(), payload.requesterName()));
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int rowY = (this.height / 2) - 8;

        this.addRenderableWidget(Button.builder(Component.literal("-10"), b -> adjustAmount(-10))
                .bounds(centerX - 96, rowY, 34, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("-1"), b -> adjustAmount(-1))
                .bounds(centerX - 58, rowY, 28, 20).build());

        this.amountBox = new EditBox(this.font, centerX - 24, rowY, 48, 20, Component.literal("0"));
        this.amountBox.setMaxLength(2);
        this.amountBox.setFilter(text -> text.isEmpty() || text.chars().allMatch(Character::isDigit));
        this.amountBox.setValue(Integer.toString(this.diamondAmount));
        this.amountBox.setResponder(this::onAmountTextChanged);
        this.addRenderableWidget(this.amountBox);

        this.addRenderableWidget(Button.builder(Component.literal("+1"), b -> adjustAmount(1))
                .bounds(centerX + 30, rowY, 28, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("+10"), b -> adjustAmount(10))
                .bounds(centerX + 62, rowY, 34, 20).build());

        int actionY = rowY + 30;
        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.divorce_demand.accept"),
                b -> sendResponse(true)
        ).bounds(centerX - 100, actionY, 96, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.divorce_demand.reject").withStyle(ChatFormatting.RED),
                b -> sendResponse(false)
        ).bounds(centerX + 4, actionY, 96, 20).build());
    }

    private void adjustAmount(int delta) {
        setDiamondAmount(this.diamondAmount + delta);
    }

    private void onAmountTextChanged(String text) {
        if (this.updatingBox) {
            return;
        }
        int parsed = text.isEmpty() ? 0 : Integer.parseInt(text);
        int clamped = Mth.clamp(parsed, 0, MAX_DIAMONDS);
        this.diamondAmount = clamped;
        if (parsed != clamped) {
            this.updatingBox = true;
            this.amountBox.setValue(Integer.toString(clamped));
            this.updatingBox = false;
        }
    }

    private void setDiamondAmount(int value) {
        this.diamondAmount = Mth.clamp(value, 0, MAX_DIAMONDS);
        if (this.amountBox != null) {
            this.updatingBox = true;
            this.amountBox.setValue(Integer.toString(this.diamondAmount));
            this.updatingBox = false;
        }
    }

    private void sendResponse(boolean accepted) {
        if (this.responded) {
            return;
        }
        this.responded = true;
        int finalAmount = accepted ? Mth.clamp(this.diamondAmount, 0, MAX_DIAMONDS) : 0;
        ClientPlayNetworking.send(new DivorceOfferResponsePayload(this.requesterUuid, accepted, finalAmount));
        super.onClose();
    }

    @Override
    public void onClose() {
        if (!this.responded) {
            sendResponse(false);
            return;
        }
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        int titleY = (this.height / 2) - 44;

        guiGraphics.drawCenteredString(this.font, this.title, centerX, titleY, 0xFFFFFF);
        guiGraphics.drawCenteredString(
                this.font,
                Component.translatable("screen.mcaromanticinteraction.divorce_demand.subtitle"),
                centerX,
                titleY + 14,
                0x55FFFF
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
