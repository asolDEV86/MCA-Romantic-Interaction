package com.mcaromanticinteraction.client;

import java.util.UUID;

import com.mcaromanticinteraction.network.EndPlayerInteractionPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload.Action;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Confirmation warning shown before breaking up a dating or engaged relationship.
 */
public class BreakUpConfirmScreen extends Screen {
    private static final int BUTTON_WIDTH = 95;
    private static final int BUTTON_HEIGHT = Button.DEFAULT_HEIGHT;
    private static final int BUTTON_GAP = 10;

    private final UUID targetUuid;
    private final String targetName;
    private boolean confirmed = false;

    public BreakUpConfirmScreen(UUID targetUuid, String targetName) {
        super(Component.translatable("screen.mcaromanticinteraction.break_up.title"));
        this.targetUuid = targetUuid;
        this.targetName = targetName;
    }

    @Override
    protected void init() {
        super.init();
        int totalWidth = (BUTTON_WIDTH * 2) + BUTTON_GAP;
        int leftX = (this.width - totalWidth) / 2;
        int buttonY = (this.height / 2) + 14;

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.break_up.confirm").withStyle(ChatFormatting.RED),
                b -> confirmBreakUp()
        ).bounds(leftX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

        this.addRenderableWidget(Button.builder(
                Component.translatable("screen.mcaromanticinteraction.break_up.cancel"),
                b -> this.onClose()
        ).bounds(leftX + BUTTON_WIDTH + BUTTON_GAP, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT).build());
    }

    private void confirmBreakUp() {
        if (this.confirmed) {
            return;
        }
        this.confirmed = true;
        ClientPlayNetworking.send(new PlayerInteractionPayload(this.targetUuid, Action.MCA_BREAK_UP));
        super.onClose();
    }

    @Override
    public void removed() {
        super.removed();
        if (!this.confirmed && Minecraft.getInstance().getConnection() != null) {
            ClientPlayNetworking.send(new EndPlayerInteractionPayload(this.targetUuid));
        }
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

        guiGraphics.drawCenteredString(this.font, this.title, centerX, centerY - 38, 0xFFFF5555);
        guiGraphics.drawCenteredString(
                this.font,
                Component.translatable("screen.mcaromanticinteraction.break_up.warning", this.targetName),
                centerX,
                centerY - 18,
                0xFFFFFFFF
        );
    }
}
