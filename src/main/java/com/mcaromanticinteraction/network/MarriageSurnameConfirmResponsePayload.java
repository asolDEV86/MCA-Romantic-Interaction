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

public record MarriageSurnameConfirmResponsePayload(UUID proposerUuid, String surname, boolean accepted) {
    public static void encode(MarriageSurnameConfirmResponsePayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.proposerUuid());
        buf.writeUtf(msg.surname());
        buf.writeBoolean(msg.accepted());
    }

    public static MarriageSurnameConfirmResponsePayload decode(FriendlyByteBuf buf) {
        return new MarriageSurnameConfirmResponsePayload(buf.readUUID(), buf.readUtf(32), buf.readBoolean());
    }

    public static void handle(MarriageSurnameConfirmResponsePayload payload, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer responder = ctx.get().getSender();
        if (responder != null && ModList.get().isLoaded("mca")) {
            McaCompat.handleMarriageSurnameConfirmResponse(responder, payload.proposerUuid(), payload.accepted());
        }
        ctx.get().setPacketHandled(true);
    }
}
