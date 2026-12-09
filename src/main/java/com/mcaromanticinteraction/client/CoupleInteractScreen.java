package com.mcaromanticinteraction.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mcaromanticinteraction.BabyCooldownData;
import com.mcaromanticinteraction.network.EndPlayerInteractionPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload.Action;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Submenu under "Interactuar" containing couple interactions like Kiss and Give Gift.
 */
public class CoupleInteractScreen extends Screen {
    private static final int BUTTON_WIDTH = Button.DEFAULT_WIDTH;
    private static final int BUTTON_HEIGHT = Button.DEFAULT_HEIGHT;
    private static final int NORMAL_STEP = 26;
    private static final int DISABLED_STEP = 36;
    private static final float REASON_SCALE = 0.75f;
    private static final int COLOR_REASON = 0xFFB8B8B8;

    private record OptionEntry(Component label, Runnable onPress, boolean enabled, Component disabledReason) {}

    private record PlacedReason(Component text, int y) {}

    private static final Component KISS_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.kiss");
    private static final Component GIVE_GIFT_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.give_gift");
    private static final Component BACK_LABEL =
            Component.translatable("screen.mcaromanticinteraction.option.back");

    private final PlayerInteractionScreen parentScreen;
    private final UUID targetUuid;
    private final String targetName;
    private final int kissCooldownSeconds;
    private final List<PlacedReason> placedReasons = new ArrayList<>();
    private boolean interactionEnded = false;
    private boolean returningToParent = false;

    public CoupleInteractScreen(
            PlayerInteractionScreen parentScreen,
            UUID targetUuid,
            String targetName,
            int kissCooldownSeconds,
            boolean selfHasDiamond
    ) {
        super(Component.translatable("screen.mcaromanticinteraction.interact.title", targetName));
        this.parentScreen = parentScreen;
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.kissCooldownSeconds = kissCooldownSeconds;
    }

    @Override
    protected void init() {
        super.init();
        this.placedReasons.clear();

        List<OptionEntry> options = new ArrayList<>();
        boolean kissEnabled = this.kissCooldownSeconds == 0;
        Component kissReason = kissEnabled
                ? null
                : Component.translatable(
                        "screen.mcaromanticinteraction.reason.kiss_cooldown",
                        BabyCooldownData.formatDuration(this.kissCooldownSeconds)
                );
        options.add(new OptionEntry(
                KISS_LABEL,
                () -> selectOption(Action.MCA_KISS),
                kissEnabled,
                kissReason
        ));

        options.add(new OptionEntry(
                GIVE_GIFT_LABEL,
                () -> selectOption(Action.MCA_GIFT_DIAMOND),
                true,
                null
        ));

        options.add(new OptionEntry(
                BACK_LABEL,
                this::goBack,
                true,
                null
        ));

        int totalHeight = 0;
        for (int i = 0; i < options.size(); i++) {
            OptionEntry entry = options.get(i);
            totalHeight += (i == options.size() - 1)
                    ? BUTTON_HEIGHT + (entry.disabledReason() != null ? 10 : 0)
                    : (entry.disabledReason() != null ? DISABLED_STEP : NORMAL_STEP);
        }

        int buttonX = (this.width - BUTTON_WIDTH) / 2;
        int currentY = Math.max(48, (this.height - totalHeight) / 2);

        for (OptionEntry entry : options) {
            Button button = Button.builder(
                    entry.label(),
                    b -> entry.onPress().run()
            ).bounds(buttonX, currentY, BUTTON_WIDTH, BUTTON_HEIGHT).build();
            button.active = entry.enabled();
            this.addRenderableWidget(button);
            if (entry.disabledReason() != null) {
                this.placedReasons.add(new PlacedReason(entry.disabledReason(), currentY + BUTTON_HEIGHT + 3));
                currentY += DISABLED_STEP;
            } else {
                currentY += NORMAL_STEP;
            }
        }
    }

    private void selectOption(Action action) {
        this.interactionEnded = true;
        ClientPlayNetworking.send(new PlayerInteractionPayload(this.targetUuid, action));
        this.onClose();
    }

    private void goBack() {
        this.returningToParent = true;
        this.parentScreen.resetSubscreenTransition();
        Minecraft.getInstance().setScreen(this.parentScreen);
    }

    @Override
    public void tick() {
        super.tick();
        if (!PlayerInteractionScreen.isTargetWithinRange(this.targetUuid)) {
            this.onClose();
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (!this.returningToParent && !this.interactionEnded && Minecraft.getInstance().getConnection() != null) {
            this.interactionEnded = true;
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
        int titleY = Math.max(20, ((this.height - 80) / 2) - 24);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, titleY, 0xFFFFB3CF);

        for (PlacedReason reason : this.placedReasons) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(this.width / 2.0f, reason.y(), 0.0f);
            guiGraphics.pose().scale(REASON_SCALE, REASON_SCALE, 1.0f);
            guiGraphics.drawCenteredString(this.font, reason.text(), 0, 0, COLOR_REASON);
            guiGraphics.pose().popPose();
        }
    }
}
