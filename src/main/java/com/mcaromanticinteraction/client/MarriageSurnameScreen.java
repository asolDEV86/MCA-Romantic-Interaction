package com.mcaromanticinteraction.client;

import java.util.UUID;

import com.mcaromanticinteraction.network.MarriageSurnamePromptPayload;
import com.mcaromanticinteraction.network.MarriageSurnameSubmitPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Screen shown right after marriage so the player can choose a shared family surname.
 */
public class MarriageSurnameScreen extends Screen {
    private static final int MAX_SURNAME_LENGTH = 20;

    private final UUID spouseUuid;
    private final String spouseName;
    private EditBox surnameBox;
    private Button confirmButton;
    private boolean submitted = false;

    private MarriageSurnameScreen(UUID spouseUuid, String spouseName) {
        super(Component.translatable("screen.mcaromanticinteraction.surname.title"));
        this.spouseUuid = spouseUuid;
        this.spouseName = spouseName;
    }

    public static void open(MarriageSurnamePromptPayload payload) {
        Minecraft.getInstance().setScreen(new MarriageSurnameScreen(payload.spouseUuid(), payload.spouseName()));
    }

    @Override
    protected void init() {
        super.init();
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        this.surnameBox = new EditBox(
                this.font,
                centerX - 90,
                centerY - 8,
                180,
                20,
                Component.translatable("screen.mcaromanticinteraction.surname.hint")
        );
        this.surnameBox.setMaxLength(MAX_SURNAME_LENGTH);
        this.surnameBox.setHint(Component.translatable("screen.mcaromanticinteraction.surname.hint"));
        this.surnameBox.setResponder(text -> {
            if (this.confirmButton != null) {
                this.confirmButton.active = !text.trim().isEmpty();
            }
        });
        this.addRenderableWidget(this.surnameBox);
        this.setInitialFocus(this.surnameBox);

        this.confirmButton = Button.builder(
                Component.translatable("screen.mcaromanticinteraction.surname.confirm"),
                b -> submit(this.surnameBox.getValue().trim())
        ).bounds(centerX - 95, centerY + 22, 90, Button.DEFAULT_HEIGHT).build();
        this.confirmButton.active = false;
        this.addRenderableWidget(this.confirmButton);

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.surname.skip"),
                b -> submit("")
        ).bounds(centerX + 5, centerY + 22, 90, Button.DEFAULT_HEIGHT).build());
    }

    private void submit(String surname) {
        if (this.submitted) {
            return;
        }
        this.submitted = true;
        PacketDistributor.sendToServer(new MarriageSurnameSubmitPayload(this.spouseUuid, surname));
        super.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter / Numpad Enter
            String value = this.surnameBox != null ? this.surnameBox.getValue().trim() : "";
            if (!value.isEmpty()) {
                submit(value);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (!this.submitted) {
            submit("");
            return;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        guiGraphics.drawCenteredString(this.font, this.title, centerX, centerY - 46, 0xFFFFD166);
        guiGraphics.drawCenteredString(
                this.font,
                Component.translatable("screen.mcaromanticinteraction.surname.subtitle", this.spouseName),
                centerX,
                centerY - 28,
                0xFFD8D8D8
        );
    }
}
