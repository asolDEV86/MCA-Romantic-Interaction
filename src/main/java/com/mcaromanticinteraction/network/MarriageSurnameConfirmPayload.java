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
import net.minecraftforge.network.NetworkEvent;

public record MarriageSurnameConfirmPayload(UUID proposerUuid, String proposerName, String surname) {
    public static void encode(MarriageSurnameConfirmPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.proposerUuid());
        buf.writeUtf(msg.proposerName());
        buf.writeUtf(msg.surname());
    }

    public static MarriageSurnameConfirmPayload decode(FriendlyByteBuf buf) {
        return new MarriageSurnameConfirmPayload(buf.readUUID(), buf.readUtf(64), buf.readUtf(32));
    }

    public static void handle(MarriageSurnameConfirmPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handleMarriageSurnameConfirmClient(payload);
        ctx.get().setPacketHandled(true);
    }
}
