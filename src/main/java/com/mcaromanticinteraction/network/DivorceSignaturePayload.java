package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from server to both players after divorce payment so each can draw their signature on the divorce paper.
 */
public record DivorceSignaturePayload(String spouseName) implements CustomPacketPayload {
    public static final Type<DivorceSignaturePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "divorce_signature"));

    public static final StreamCodec<ByteBuf, DivorceSignaturePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            DivorceSignaturePayload::spouseName,
            DivorceSignaturePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(DivorceSignaturePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleDivorceSignatureClient(payload));
    }
}
