package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from server to the divorce initiator asking whether they agree to pay the demanded diamonds.
 */
public record DivorcePaymentPayload(
        UUID spouseUuid,
        String spouseName,
        int diamondAmount,
        int timeoutSeconds
) {
    public static void encode(DivorcePaymentPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.spouseUuid());
        buf.writeUtf(msg.spouseName());
        buf.writeVarInt(msg.diamondAmount());
        buf.writeVarInt(msg.timeoutSeconds());
    }

    public static DivorcePaymentPayload decode(FriendlyByteBuf buf) {
        return new DivorcePaymentPayload(
                buf.readUUID(),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readVarInt()
        );
    }

    public static void handle(DivorcePaymentPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handleDivorcePaymentClient(payload);
        ctx.get().setPacketHandled(true);
    }
}
