package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.compat.McaCompat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from the spouse's client to the server with their diamond demand (0..64) or rejection.
 */
public record DivorceOfferResponsePayload(UUID requesterUuid, boolean accepted, int diamondAmount) {
    public static void encode(DivorceOfferResponsePayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.requesterUuid());
        buf.writeBoolean(msg.accepted());
        buf.writeVarInt(msg.diamondAmount());
    }

    public static DivorceOfferResponsePayload decode(FriendlyByteBuf buf) {
        return new DivorceOfferResponsePayload(buf.readUUID(), buf.readBoolean(), buf.readVarInt());
    }

    public static void handle(DivorceOfferResponsePayload payload, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer responder = context.getSender();
        if (responder != null && ModList.get().isLoaded("mca")) {
            McaCompat.handleDivorceOfferResponse(
                    responder,
                    payload.requesterUuid(),
                    payload.accepted(),
                    payload.diamondAmount()
            );
        }
        context.setPacketHandled(true);
    }
}
