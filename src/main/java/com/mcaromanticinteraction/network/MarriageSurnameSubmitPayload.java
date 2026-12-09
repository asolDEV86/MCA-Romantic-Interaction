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

import com.mcaromanticinteraction.compat.McaCompat;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;

public record MarriageSurnameSubmitPayload(UUID spouseUuid, String surname) {
    public static void encode(MarriageSurnameSubmitPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.spouseUuid());
        buf.writeUtf(msg.surname());
    }

    public static MarriageSurnameSubmitPayload decode(FriendlyByteBuf buf) {
        return new MarriageSurnameSubmitPayload(buf.readUUID(), buf.readUtf(32));
    }

    public static void handle(MarriageSurnameSubmitPayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null && ModList.get().isLoaded("mca")) {
            McaCompat.applyMarriageSurname(sender, payload.spouseUuid(), payload.surname());
        }
        ctx.get().setPacketHandled(true);
    }
}
