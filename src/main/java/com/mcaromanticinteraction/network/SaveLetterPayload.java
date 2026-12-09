/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.item.LetterItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from client to server when saving or signing a single-page Letter.
 */
public record SaveLetterPayload(
        InteractionHand hand,
        String text,
        boolean sign,
        String title
) implements CustomPacketPayload {
    public static final Type<SaveLetterPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "save_letter"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveLetterPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(
                    id -> id == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
                    hand -> hand == InteractionHand.OFF_HAND ? 1 : 0
            ),
            SaveLetterPayload::hand,
            ByteBufCodecs.stringUtf8(2048),
            SaveLetterPayload::text,
            ByteBufCodecs.BOOL,
            SaveLetterPayload::sign,
            ByteBufCodecs.stringUtf8(32),
            SaveLetterPayload::title,
            SaveLetterPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(SaveLetterPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) {
                return;
            }
            ItemStack stack = sender.getItemInHand(payload.hand());
            if (!(stack.getItem() instanceof LetterItem) || LetterItem.isSigned(stack)) {
                return;
            }

            String cleanText = payload.text() == null ? "" : payload.text();
            if (cleanText.length() > 1024) {
                cleanText = cleanText.substring(0, 1024);
            }
            LetterItem.setText(stack, cleanText);

            if (payload.sign()) {
                String cleanTitle = payload.title() == null ? "" : payload.title().trim();
                if (cleanTitle.length() > 16) {
                    cleanTitle = cleanTitle.substring(0, 16);
                }
                if (!cleanTitle.isEmpty()) {
                    String author = ModList.get().isLoaded("mca")
                            ? McaCompat.getResolvedName(sender)
                            : sender.getName().getString();
                    LetterItem.signLetter(stack, cleanTitle, author);
                }
            }
            sender.inventoryMenu.broadcastChanges();
        });
    }
}
