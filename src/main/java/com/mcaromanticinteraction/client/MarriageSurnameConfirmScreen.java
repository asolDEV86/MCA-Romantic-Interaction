package com.mcaromanticinteraction.client;

import java.util.UUID;

import com.mcaromanticinteraction.network.MarriageSurnameConfirmPayload;
import com.mcaromanticinteraction.network.MarriageSurnameConfirmResponsePayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Confirmation screen shown to the partner to accept or reject the chosen family surname.
 */
public class MarriageSurnameConfirmScreen extends Screen {
    private static final int BUTTON_WIDTH = 95;
    private static final int BUTTON_HEIGHT = Button.DEFAULT_HEIGHT;
    private static final int BUTTON_GAP = 10;

    private final UUID proposerUuid;
    private final String proposerName;
    private final String surname;
    private boolean responded = false;

    private MarriageSurnameConfirmScreen(UUID proposerUuid, String proposerName, String surname) {
        super(Component.translatable("screen.mcaromanticinteraction.surname_confirm.title"));
        this.proposerUuid = proposerUuid;
        this.proposerName = proposerName;
        this.surname = surname;
    }

    public static void open(MarriageSurnameConfirmPayload payload) {
        Minecraft.getInstance().setScreen(new MarriageSurnameConfirmScreen(
                payload.proposerUuid(),
                payload.proposerName(),
                payload.surname()
        ));
    }

    @Override
    protected void init() {
        super.init();
        int totalWidth = (BUTTON_WIDTH * 2) + BUTTON_GAP;
        int leftX = (this.width - totalWidth) / 2;
        int buttonY = (this.height / 2) + 8;

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.request.yes"),
                b -> respond(true)
        ).bounds(leftX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.request.no"),
                b -> respond(false)
        ).bounds(leftX + BUTTON_WIDTH + BUTTON_GAP, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void respond(boolean accepted) {
        if (this.responded) {
            return;
        }
        this.responded = true;
        ClientPlayNetworking.send(new MarriageSurnameConfirmResponsePayload(this.proposerUuid, this.surname, accepted));
        super.onClose();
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
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics) {
        super.renderBackground(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        guiGraphics.drawCenteredString(this.font, this.title, centerX, centerY - 36, 0xFFFFD166);
        guiGraphics.drawCenteredString(
                this.font,
                Component.translatable("screen.mcaromanticinteraction.surname_confirm.subtitle", this.proposerName, this.surname),
                centerX,
                centerY - 18,
                0xFFFFFFFF
        );
    }
}
