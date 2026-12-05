package com.mcaromanticinteraction.network;

import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from server to client to close the interaction menu if the target moved too far away.
 */
public record CloseInteractionMenuPayload() {
    public static final CloseInteractionMenuPayload INSTANCE = new CloseInteractionMenuPayload();

    public static void encode(CloseInteractionMenuPayload msg, FriendlyByteBuf buf) {}

    public static CloseInteractionMenuPayload decode(FriendlyByteBuf buf) {
        return INSTANCE;
    }

    public static void handle(CloseInteractionMenuPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handleCloseInteractionMenuClient();
        ctx.get().setPacketHandled(true);
    }
}
