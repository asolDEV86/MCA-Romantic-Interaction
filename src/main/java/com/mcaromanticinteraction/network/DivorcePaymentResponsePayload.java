package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.compat.McaCompat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from the divorce initiator's client to confirm or cancel paying the demanded diamonds.
 */
public record DivorcePaymentResponsePayload(UUID spouseUuid, boolean accepted) {
    public static void encode(DivorcePaymentResponsePayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.spouseUuid());
        buf.writeBoolean(msg.accepted());
    }

    public static DivorcePaymentResponsePayload decode(FriendlyByteBuf buf) {
        return new DivorcePaymentResponsePayload(buf.readUUID(), buf.readBoolean());
    }

    public static void handle(DivorcePaymentResponsePayload payload, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer payer = context.getSender();
        if (payer != null && ModList.get().isLoaded("mca")) {
            McaCompat.handleDivorcePaymentResponse(payer, payload.spouseUuid(), payload.accepted());
        }
        context.setPacketHandled(true);
    }
}
