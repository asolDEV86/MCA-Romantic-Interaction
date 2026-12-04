package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from server to client to close the interaction menu if the target moved too far away.
 */
public record CloseInteractionMenuPayload() implements CustomPacketPayload {
    public static final CloseInteractionMenuPayload INSTANCE = new CloseInteractionMenuPayload();

    public static final Type<CloseInteractionMenuPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "close_interaction_menu"));

    public static final StreamCodec<ByteBuf, CloseInteractionMenuPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(CloseInteractionMenuPayload payload, IPayloadContext context) {
        context.enqueueWork(InteractionTest::handleCloseInteractionMenuClient);
    }
}
