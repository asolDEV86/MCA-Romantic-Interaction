package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from the divorce initiator's client to confirm or cancel paying the demanded diamonds.
 */
public record DivorcePaymentResponsePayload(UUID spouseUuid, boolean accepted) implements CustomPacketPayload {
    public static final Type<DivorcePaymentResponsePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "divorce_payment_response"));

    public static final StreamCodec<ByteBuf, DivorcePaymentResponsePayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            DivorcePaymentResponsePayload::spouseUuid,
            ByteBufCodecs.BOOL,
            DivorcePaymentResponsePayload::accepted,
            DivorcePaymentResponsePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(DivorcePaymentResponsePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer payer)) {
                return;
            }
            if (ModList.get().isLoaded("mca")) {
                McaCompat.handleDivorcePaymentResponse(payer, payload.spouseUuid(), payload.accepted());
            }
        });
    }
}
