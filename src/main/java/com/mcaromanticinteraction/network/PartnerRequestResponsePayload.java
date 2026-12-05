package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.network.PartnerRequestPayload.RequestType;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from the target player's client back to the server with their Yes/No choice.
 */
public record PartnerRequestResponsePayload(
        UUID requesterUuid,
        RequestType requestType,
        boolean accepted
) {
    public static void encode(PartnerRequestResponsePayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.requesterUuid());
        buf.writeVarInt(msg.requestType().ordinal());
        buf.writeBoolean(msg.accepted());
    }

    public static PartnerRequestResponsePayload decode(FriendlyByteBuf buf) {
        return new PartnerRequestResponsePayload(
                buf.readUUID(),
                RequestType.fromId(buf.readVarInt()),
                buf.readBoolean()
        );
    }

    public static void handle(PartnerRequestResponsePayload payload, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer responder = context.getSender();
        if (responder != null && ModList.get().isLoaded("mca")) {
            McaCompat.handleRequestResponse(
                    responder,
                    payload.requesterUuid(),
                    payload.requestType(),
                    payload.accepted()
            );
        }
        context.setPacketHandled(true);
    }
}
