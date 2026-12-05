package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from server to the spouse so they can choose 0..64 diamonds to accept the divorce.
 */
public record DivorceOfferPayload(UUID requesterUuid, String requesterName) {
    public static void encode(DivorceOfferPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.requesterUuid());
        buf.writeUtf(msg.requesterName());
    }

    public static DivorceOfferPayload decode(FriendlyByteBuf buf) {
        return new DivorceOfferPayload(buf.readUUID(), buf.readUtf());
    }

    public static void handle(DivorceOfferPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handleDivorceOfferClient(payload);
        ctx.get().setPacketHandled(true);
    }
}
