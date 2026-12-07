/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.menu;

import com.mcaromanticinteraction.ModRegistry;
import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.item.GiftItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

public class GiftMenu extends AbstractContainerMenu {
    public static final int GIFT_SLOTS = 9;
    public static final int BUTTON_SEAL = 0;

    private final Inventory playerInventory;
    private final int lockedPlayerSlot;
    private final SimpleContainer giftContainer;
    private boolean sealedInSession;

    public static GiftMenu fromNetwork(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        return new GiftMenu(containerId, playerInventory, buf.readVarInt());
    }

    public GiftMenu(int containerId, Inventory playerInventory, int lockedPlayerSlot) {
        super(ModRegistry.GIFT_MENU.get(), containerId);
        this.playerInventory = playerInventory;
        this.lockedPlayerSlot = lockedPlayerSlot;
        this.giftContainer = new SimpleContainer(GIFT_SLOTS);

        if (!playerInventory.player.level().isClientSide) {
            ItemStack giftStack = playerInventory.getItem(lockedPlayerSlot);
            if (giftStack.getItem() instanceof GiftItem) {
                NonNullList<ItemStack> stored = GiftItem.getContents(giftStack, GIFT_SLOTS);
                for (int i = 0; i < GIFT_SLOTS; i++) {
                    this.giftContainer.setItem(i, stored.get(i));
                }
            }
            this.giftContainer.addListener(this::onGiftContainerChanged);
        }

        // 9 gift slots in one row
        for (int col = 0; col < GIFT_SLOTS; col++) {
            this.addSlot(new Slot(this.giftContainer, col, 8 + col * 18, 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !(stack.getItem() instanceof GiftItem);
                }
            });
        }

        // Player inventory (3 rows of 9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int slotIndex = 9 + row * 9 + col;
                this.addSlot(createPlayerSlot(playerInventory, slotIndex, 8 + col * 18, 74 + row * 18));
            }
        }

        // Player hotbar (9 slots)
        for (int col = 0; col < 9; col++) {
            this.addSlot(createPlayerSlot(playerInventory, col, 8 + col * 18, 132));
        }
    }

    private Slot createPlayerSlot(Inventory inventory, int slotIndex, int x, int y) {
        if (slotIndex == this.lockedPlayerSlot) {
            return new Slot(inventory, slotIndex, x, y) {
                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            };
        }
        return new Slot(inventory, slotIndex, x, y);
    }

    private void onGiftContainerChanged(Container container) {
        saveToGiftStack();
    }

    private NonNullList<ItemStack> copyContainerItems() {
        NonNullList<ItemStack> items = NonNullList.withSize(GIFT_SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < GIFT_SLOTS; i++) {
            items.set(i, this.giftContainer.getItem(i).copy());
        }
        return items;
    }

    private void saveToGiftStack() {
        if (this.playerInventory.player.level().isClientSide || this.sealedInSession) {
            return;
        }
        ItemStack giftStack = this.playerInventory.getItem(this.lockedPlayerSlot);
        if (giftStack.getItem() instanceof GiftItem && !GiftItem.isSealed(giftStack)) {
            GiftItem.setContents(giftStack, copyContainerItems());
        }
    }

    public boolean hasAnyItem() {
        for (int i = 0; i < GIFT_SLOTS; i++) {
            if (!this.giftContainer.getItem(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public int getLockedPlayerSlot() {
        return this.lockedPlayerSlot;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_SEAL) {
            return false;
        }
        if (player.level().isClientSide) {
            return true;
        }
        if (this.sealedInSession) {
            return false;
        }
        ItemStack giftStack = this.playerInventory.getItem(this.lockedPlayerSlot);
        if (!(giftStack.getItem() instanceof GiftItem) || GiftItem.isSealed(giftStack)) {
            return false;
        }
        if (!hasAnyItem()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.mcaromanticinteraction.gift.empty_seal")
                                .withStyle(ChatFormatting.RED),
                        true
                );
            }
            return false;
        }

        GiftItem.setContents(giftStack, copyContainerItems());
        String senderName = (ModList.get().isLoaded("mca") && player instanceof ServerPlayer serverPlayer)
                ? McaCompat.getResolvedName(serverPlayer)
                : player.getName().getString();
        GiftItem.setSenderName(giftStack, senderName);
        GiftItem.setSealed(giftStack, true);
        this.sealedInSession = true;

        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS,
                0.9F,
                1.2F
        );
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.mcaromanticinteraction.gift.sealed")
                            .withStyle(ChatFormatting.GREEN),
                    true
            );
            serverPlayer.closeContainer();
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack slotStack = slot.getItem();
        if (slotStack.getItem() instanceof GiftItem && index >= GIFT_SLOTS) {
            return ItemStack.EMPTY;
        }

        ItemStack copy = slotStack.copy();
        if (index < GIFT_SLOTS) {
            if (!this.moveItemStackTo(slotStack, GIFT_SLOTS, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(slotStack, 0, GIFT_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (slotStack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public void removed(Player player) {
        saveToGiftStack();
        super.removed(player);
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.sealedInSession) {
            return false;
        }
        ItemStack giftStack = this.playerInventory.getItem(this.lockedPlayerSlot);
        return giftStack.getItem() instanceof GiftItem && !GiftItem.isSealed(giftStack);
    }
}
