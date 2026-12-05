package com.mcaromanticinteraction.network;

import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from server to both players after divorce payment so each can draw their signature on the divorce paper.
 */
public record DivorceSignaturePayload(String spouseName) {
    public static void encode(DivorceSignaturePayload msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.spouseName());
    }

    public static DivorceSignaturePayload decode(FriendlyByteBuf buf) {
        return new DivorceSignaturePayload(buf.readUtf());
    }

    public static void handle(DivorceSignaturePayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handleDivorceSignatureClient(payload);
        ctx.get().setPacketHandled(true);
    }
}
