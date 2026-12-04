package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from server to the divorce initiator asking whether they agree to pay the demanded diamonds.
 */
public record DivorcePaymentPayload(
        UUID spouseUuid,
        String spouseName,
        int diamondAmount,
        int timeoutSeconds
) implements CustomPacketPayload {
    public static final Type<DivorcePaymentPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "divorce_payment"));

    public static final StreamCodec<ByteBuf, DivorcePaymentPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            DivorcePaymentPayload::spouseUuid,
            ByteBufCodecs.STRING_UTF8,
            DivorcePaymentPayload::spouseName,
            ByteBufCodecs.VAR_INT,
            DivorcePaymentPayload::diamondAmount,
            ByteBufCodecs.VAR_INT,
            DivorcePaymentPayload::timeoutSeconds,
            DivorcePaymentPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(DivorcePaymentPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleDivorcePaymentClient(payload));
    }
}
