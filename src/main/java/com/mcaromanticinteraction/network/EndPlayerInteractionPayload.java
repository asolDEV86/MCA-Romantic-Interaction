package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from client to server when the player closes or finishes the interaction menu.
 */
public record EndPlayerInteractionPayload(UUID targetUuid) {
    public static void encode(EndPlayerInteractionPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.targetUuid());
    }

    public static EndPlayerInteractionPayload decode(FriendlyByteBuf buf) {
        return new EndPlayerInteractionPayload(buf.readUUID());
    }

    public static void handle(EndPlayerInteractionPayload payload, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer sender = context.getSender();
        if (sender != null) {
            InteractionTest.endInteractionSession(sender.getUUID(), payload.targetUuid());
        }
        context.setPacketHandled(true);
    }
}
