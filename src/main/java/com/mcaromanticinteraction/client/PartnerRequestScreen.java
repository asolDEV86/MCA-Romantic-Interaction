package com.mcaromanticinteraction.client;

import java.util.UUID;

import com.mcaromanticinteraction.network.PartnerRequestPayload;
import com.mcaromanticinteraction.network.PartnerRequestPayload.RequestType;
import com.mcaromanticinteraction.network.PartnerRequestResponsePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Shared Yes/No confirmation prompt with a 10-second countdown for marriage and baby requests.
 */
public class PartnerRequestScreen extends Screen {
    private static final int BUTTON_WIDTH = 95;
    private static final int BUTTON_HEIGHT = Button.DEFAULT_HEIGHT;
    private static final int BUTTON_GAP = 10;

    private final UUID requesterUuid;
    private final RequestType requestType;
    private int remainingTicks;
    private boolean responded = false;

    public PartnerRequestScreen(UUID requesterUuid, String requesterName, RequestType requestType, int timeoutSeconds) {
        super(Component.translatable(requestType.titleTranslationKey(), requesterName));
        this.requesterUuid = requesterUuid;
        this.requestType = requestType;
        this.remainingTicks = Math.max(1, timeoutSeconds) * 20;
    }

    public static void open(PartnerRequestPayload payload) {
        Minecraft.getInstance().setScreen(new PartnerRequestScreen(
                payload.requesterUuid(),
                payload.requesterName(),
                payload.requestType(),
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
                Component.translatable("screen.mcaromanticinteraction.request.yes"),
                button -> respond(true)
        ).bounds(leftX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.request.no"),
                button -> respond(false)
        ).bounds(leftX + BUTTON_WIDTH + BUTTON_GAP, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void respond(boolean accepted) {
        if (this.responded) {
            return;
        }
        this.responded = true;
        ClientPlayNetworking.send(
                new PartnerRequestResponsePayload(this.requesterUuid, this.requestType, accepted)
        );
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
                secondsLeft <= 3 ? 0xFF6B6B : 0xFFD166
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
