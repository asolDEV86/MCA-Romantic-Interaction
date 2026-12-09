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
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

public record ProposalAnimationPayload(
        UUID playerUuid,
        boolean active,
        float bodyYaw,
        ItemStack ringStack
) {
    public static void encode(ProposalAnimationPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerUuid());
        buf.writeBoolean(msg.active());
        buf.writeFloat(msg.bodyYaw());
        buf.writeItem(msg.ringStack());
    }

    public static ProposalAnimationPayload decode(FriendlyByteBuf buf) {
        return new ProposalAnimationPayload(buf.readUUID(), buf.readBoolean(), buf.readFloat(), buf.readItem());
    }

    public static void handle(ProposalAnimationPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handleProposalAnimationClient(payload);
        ctx.get().setPacketHandled(true);
    }
}
