/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.item;

import com.mcaromanticinteraction.menu.GiftMenu;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class GiftItem extends Item {
    private static final String TAG_SEALED = "GiftSealed";
    private static final String TAG_SENDER = "GiftSender";

    public GiftItem(Properties properties) {
        super(properties);
    }

    public static boolean isSealed(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_SEALED);
    }

    public static void setSealed(ItemStack stack, boolean sealed) {
        stack.getOrCreateTag().putBoolean(TAG_SEALED, sealed);
    }

    public static String getSenderName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getString(TAG_SENDER) : "";
    }

    public static void setSenderName(ItemStack stack, String senderName) {
        if (senderName == null || senderName.isEmpty()) {
            if (stack.hasTag()) {
                stack.getTag().remove(TAG_SENDER);
            }
        } else {
            stack.getOrCreateTag().putString(TAG_SENDER, senderName);
        }
    }

    public static NonNullList<ItemStack> getContents(ItemStack stack, int size) {
        NonNullList<ItemStack> items = NonNullList.withSize(size, ItemStack.EMPTY);
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            ContainerHelper.loadAllItems(tag, items);
        }
        return items;
    }

    public static void setContents(ItemStack stack, NonNullList<ItemStack> items) {
        ContainerHelper.saveAllItems(stack.getOrCreateTag(), items);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        if (isSealed(stack)) {
            NonNullList<ItemStack> contents = getContents(stack, GiftMenu.GIFT_SLOTS);
            List<ItemStack> itemsToGive = new ArrayList<>();
            for (ItemStack contained : contents) {
                if (!contained.isEmpty()) {
                    itemsToGive.add(contained.copy());
                }
            }

            stack.shrink(1);
            for (ItemStack giftPart : itemsToGive) {
                if (!player.getInventory().add(giftPart)) {
                    player.drop(giftPart, false);
                }
            }
            player.inventoryMenu.broadcastChanges();

            level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.BUNDLE_DROP_CONTENTS,
                    SoundSource.PLAYERS,
                    1.0F,
                    1.0F
            );
            level.playSound(
                    null,
                    player.getX(),
                    player.getY(),
                    player.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS,
                    0.65F,
                    1.15F
            );

            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(
                        Component.translatable("message.mcaromanticinteraction.gift.opened")
                                .withStyle(ChatFormatting.GOLD),
                        true
                );
            }
            return InteractionResultHolder.consume(player.getItemInHand(hand));
        }

        if (player instanceof ServerPlayer serverPlayer) {
            int lockedPlayerSlot = hand == InteractionHand.MAIN_HAND
                    ? player.getInventory().selected
                    : Inventory.SLOT_OFFHAND;
            serverPlayer.openMenu(new ExtendedScreenHandlerFactory() {
                @Override
                public void writeScreenOpeningData(ServerPlayer sp, FriendlyByteBuf buf) {
                    buf.writeVarInt(lockedPlayerSlot);
                }

                @Override
                public Component getDisplayName() {
                    return Component.translatable("screen.mcaromanticinteraction.gift.title");
                }

                @Override
                public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player p) {
                    return new GiftMenu(containerId, playerInventory, lockedPlayerSlot);
                }
            });
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            @Nullable Level level,
            List<Component> tooltipComponents,
            TooltipFlag tooltipFlag
    ) {
        if (isSealed(stack)) {
            tooltipComponents.add(
                    Component.translatable("item.mcaromanticinteraction.gift.tooltip.sealed")
                            .withStyle(ChatFormatting.GOLD)
            );
            String senderName = getSenderName(stack);
            if (!senderName.isEmpty()) {
                tooltipComponents.add(
                        Component.translatable("item.mcaromanticinteraction.gift.tooltip.from", senderName)
                                .withStyle(ChatFormatting.AQUA)
                );
            }
            return;
        }

        tooltipComponents.add(
                Component.translatable("item.mcaromanticinteraction.gift.tooltip.unsealed")
                        .withStyle(ChatFormatting.GRAY)
        );
        NonNullList<ItemStack> contents = getContents(stack, GiftMenu.GIFT_SLOTS);
        int occupiedSlots = 0;
        for (ItemStack contained : contents) {
            if (!contained.isEmpty()) {
                occupiedSlots++;
            }
        }
        if (occupiedSlots > 0) {
            tooltipComponents.add(
                    Component.translatable("item.mcaromanticinteraction.gift.tooltip.count", occupiedSlots, GiftMenu.GIFT_SLOTS)
                            .withStyle(ChatFormatting.YELLOW)
            );
        }
    }
}
