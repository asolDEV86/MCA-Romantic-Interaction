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

public record MarriageSurnamePromptPayload(UUID spouseUuid, String spouseName) {
    public static void encode(MarriageSurnamePromptPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.spouseUuid());
        buf.writeUtf(msg.spouseName());
    }

    public static MarriageSurnamePromptPayload decode(FriendlyByteBuf buf) {
        return new MarriageSurnamePromptPayload(buf.readUUID(), buf.readUtf(64));
    }

    public static void handle(MarriageSurnamePromptPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handleMarriageSurnamePromptClient(payload);
        ctx.get().setPacketHandled(true);
    }
}
