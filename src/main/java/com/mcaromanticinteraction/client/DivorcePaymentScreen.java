package com.mcaromanticinteraction.client;

import java.util.UUID;

import com.mcaromanticinteraction.network.DivorcePaymentPayload;
import com.mcaromanticinteraction.network.DivorcePaymentResponsePayload;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Confirmation screen shown to the divorce initiator when their spouse demands diamonds.
 */
public class DivorcePaymentScreen extends Screen {
    private static final int BUTTON_WIDTH = 115;
    private static final int BUTTON_HEIGHT = Button.DEFAULT_HEIGHT;
    private static final int BUTTON_GAP = 10;

    private final UUID spouseUuid;
    private int remainingTicks;
    private boolean responded = false;

    public DivorcePaymentScreen(UUID spouseUuid, String spouseName, int diamondAmount, int timeoutSeconds) {
        super(Component.translatable("screen.mcaromanticinteraction.divorce_payment.title", spouseName, diamondAmount));
        this.spouseUuid = spouseUuid;
        this.remainingTicks = Math.max(1, timeoutSeconds) * 20;
    }

    public static void open(DivorcePaymentPayload payload) {
        Minecraft.getInstance().setScreen(new DivorcePaymentScreen(
                payload.spouseUuid(),
                payload.spouseName(),
                payload.diamondAmount(),
                payload.timeoutSeconds()
        ));
    }

    @Override
    protected void init() {
        super.init();
        int totalWidth = (BUTTON_WIDTH * 2) + BUTTON_GAP;
        int leftX = (this.width - totalWidth) / 2;
        int buttonY = (this.height / 2) + 4;

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.divorce_payment.pay").withStyle(ChatFormatting.AQUA),
                b -> respond(true)
        ).bounds(leftX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.divorce_payment.cancel"),
                b -> respond(false)
        ).bounds(leftX + BUTTON_WIDTH + BUTTON_GAP, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void respond(boolean accepted) {
        if (this.responded) {
            return;
        }
        this.responded = true;
        ClientPlayNetworking.send(new DivorcePaymentResponsePayload(this.spouseUuid, accepted));
        super.onClose();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.responded) {
            return;
        }
        this.remainingTicks--;
        if (this.remainingTicks <= 0) {
            this.responded = true;
            super.onClose();
        }
    }

    @Override
    public void onClose() {
        if (!this.responded) {
            respond(false);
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
        int titleY = (this.height / 2) - 34;
        int secondsLeft = Math.max(0, (this.remainingTicks + 19) / 20);

        guiGraphics.drawCenteredString(this.font, this.title, centerX, titleY, 0xFFFFFF);
        guiGraphics.drawCenteredString(
                this.font,
                Component.translatable("screen.mcaromanticinteraction.request.timer", secondsLeft),
                centerX,
                titleY + 16,
                secondsLeft <= 5 ? 0xFF6B6B : 0xFFD166
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
