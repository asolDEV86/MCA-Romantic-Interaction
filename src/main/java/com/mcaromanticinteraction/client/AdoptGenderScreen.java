package com.mcaromanticinteraction.client;

import java.util.UUID;

import com.mcaromanticinteraction.compat.McaClientCompat;
import com.mcaromanticinteraction.network.EndPlayerInteractionPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload;
import com.mcaromanticinteraction.network.PlayerInteractionPayload.Action;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * Chest-styled 2-slot selection screen for choosing the adopted baby's gender.
 */
public class AdoptGenderScreen extends Screen {
    private static final ResourceLocation CHEST_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

    private static final int IMAGE_WIDTH = 176;
    private static final int IMAGE_HEIGHT = 72;
    private static final int TOP_HEIGHT = 17;
    private static final int BOTTOM_HEIGHT = 7;
    private static final int BORDER_WIDTH = 7;
    private static final int SLOT_SIZE = 18;
    private static final int LEFT_SLOT_OFFSET_X = 62;
    private static final int RIGHT_SLOT_OFFSET_X = 96;
    private static final int SLOT_OFFSET_Y = 32;
    private static final int CONTAINER_BG_COLOR = 0xFFC6C6C6;
    private static final int TITLE_COLOR = 0x404040;

    private final UUID targetUuid;
    private final ItemStack femaleBaby;
    private final ItemStack maleBaby;

    private int leftPos;
    private int topPos;
    private boolean interactionEnded = false;

    public AdoptGenderScreen(UUID targetUuid) {
        super(Component.translatable("screen.mcaromanticinteraction.adopt_gender.title"));
        this.targetUuid = targetUuid;
        this.femaleBaby = McaClientCompat.createDisplayBabyStack(true);
        this.maleBaby = McaClientCompat.createDisplayBabyStack(false);
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - IMAGE_WIDTH) / 2;
        this.topPos = (this.height - IMAGE_HEIGHT) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // Chest top bar and bottom border
        guiGraphics.blit(CHEST_TEXTURE, this.leftPos, this.topPos, 0, 0, IMAGE_WIDTH, TOP_HEIGHT);
        int middleTop = this.topPos + TOP_HEIGHT;
        int middleBottom = this.topPos + IMAGE_HEIGHT - BOTTOM_HEIGHT;
        guiGraphics.fill(
                this.leftPos + BORDER_WIDTH,
                middleTop,
                this.leftPos + IMAGE_WIDTH - BORDER_WIDTH,
                middleBottom,
                CONTAINER_BG_COLOR
        );

        // Tile side borders across the 48px middle panel
        int y = middleTop;
        while (y < middleBottom) {
            int slice = Math.min(18, middleBottom - y);
            guiGraphics.blit(CHEST_TEXTURE, this.leftPos, y, 0, 17, BORDER_WIDTH, slice);
            guiGraphics.blit(
                    CHEST_TEXTURE,
                    this.leftPos + IMAGE_WIDTH - BORDER_WIDTH,
                    y,
                    169,
                    17,
                    BORDER_WIDTH,
                    slice
            );
            y += slice;
        }
        guiGraphics.blit(CHEST_TEXTURE, this.leftPos, middleBottom, 0, 215, IMAGE_WIDTH, BOTTOM_HEIGHT);

        guiGraphics.drawString(this.font, this.title, this.leftPos + 8, this.topPos + 6, TITLE_COLOR, false);

        int leftSlotX = this.leftPos + LEFT_SLOT_OFFSET_X;
        int rightSlotX = this.leftPos + RIGHT_SLOT_OFFSET_X;
        int slotY = this.topPos + SLOT_OFFSET_Y;

        guiGraphics.blit(CHEST_TEXTURE, leftSlotX, slotY, 7, 17, SLOT_SIZE, SLOT_SIZE);
        guiGraphics.blit(CHEST_TEXTURE, rightSlotX, slotY, 7, 17, SLOT_SIZE, SLOT_SIZE);

        guiGraphics.renderItem(this.femaleBaby, leftSlotX + 1, slotY + 1);
        guiGraphics.renderItem(this.maleBaby, rightSlotX + 1, slotY + 1);

        if (isHoveringSlot(leftSlotX, slotY, mouseX, mouseY)) {
            AbstractContainerScreen.renderSlotHighlight(guiGraphics, leftSlotX + 1, slotY + 1, 0);
            guiGraphics.renderTooltip(this.font, this.femaleBaby, mouseX, mouseY);
        } else if (isHoveringSlot(rightSlotX, slotY, mouseX, mouseY)) {
            AbstractContainerScreen.renderSlotHighlight(guiGraphics, rightSlotX + 1, slotY + 1, 0);
            guiGraphics.renderTooltip(this.font, this.maleBaby, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int leftSlotX = this.leftPos + LEFT_SLOT_OFFSET_X;
            int rightSlotX = this.leftPos + RIGHT_SLOT_OFFSET_X;
            int slotY = this.topPos + SLOT_OFFSET_Y;
            if (isHoveringSlot(leftSlotX, slotY, (int) mouseX, (int) mouseY)) {
                chooseGender(Action.MCA_ADOPT_GIRL);
                return true;
            }
            if (isHoveringSlot(rightSlotX, slotY, (int) mouseX, (int) mouseY)) {
                chooseGender(Action.MCA_ADOPT_BOY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
        if (!this.interactionEnded) {
            this.interactionEnded = true;
            if (Minecraft.getInstance().getConnection() != null) {
                ClientPlayNetworking.send(new EndPlayerInteractionPayload(this.targetUuid));
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void chooseGender(Action action) {
        this.interactionEnded = true;
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)
        );
        ClientPlayNetworking.send(new PlayerInteractionPayload(this.targetUuid, action));
        this.onClose();
    }

    private static boolean isHoveringSlot(int slotX, int slotY, int mouseX, int mouseY) {
        return mouseX >= slotX + 1 && mouseX < slotX + 17 && mouseY >= slotY + 1 && mouseY < slotY + 17;
    }
}
