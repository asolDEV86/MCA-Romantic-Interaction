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

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.ModRegistry;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class LetterItem extends Item {
    public LetterItem(Properties properties) {
        super(properties);
    }

    public static String getText(ItemStack stack) {
        String text = stack.get(ModRegistry.LETTER_TEXT.get());
        return text != null ? text : "";
    }

    public static void setText(ItemStack stack, String text) {
        if (text == null || text.isEmpty()) {
            stack.remove(ModRegistry.LETTER_TEXT.get());
        } else {
            stack.set(ModRegistry.LETTER_TEXT.get(), text);
        }
    }

    public static boolean isSigned(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModRegistry.LETTER_SIGNED.get()));
    }

    public static String getTitle(ItemStack stack) {
        String title = stack.get(ModRegistry.LETTER_TITLE.get());
        return title != null ? title : "";
    }

    public static String getAuthor(ItemStack stack) {
        String author = stack.get(ModRegistry.LETTER_AUTHOR.get());
        return author != null ? author : "";
    }

    public static void signLetter(ItemStack stack, String title, String author) {
        stack.set(ModRegistry.LETTER_SIGNED.get(), true);
        stack.set(ModRegistry.LETTER_TITLE.get(), title);
        stack.set(ModRegistry.LETTER_AUTHOR.get(), author);
    }

    @Override
    public Component getName(ItemStack stack) {
        if (isSigned(stack)) {
            String title = getTitle(stack);
            if (!title.isEmpty()) {
                return Component.literal(title);
            }
        }
        return super.getName(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            InteractionTest.handleOpenLetterClient(stack, hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            List<Component> tooltipComponents,
            TooltipFlag tooltipFlag
    ) {
        if (isSigned(stack)) {
            String author = getAuthor(stack);
            if (!author.isEmpty()) {
                tooltipComponents.add(
                        Component.translatable("book.byAuthor", author).withStyle(ChatFormatting.GRAY)
                );
            }
        }
    }
}
