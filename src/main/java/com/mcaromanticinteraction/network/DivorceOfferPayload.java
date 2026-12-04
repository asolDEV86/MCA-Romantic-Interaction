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
 * Sent from server to the spouse so they can choose 0..64 diamonds to accept the divorce.
 */
public record DivorceOfferPayload(UUID requesterUuid, String requesterName) implements CustomPacketPayload {
    public static final Type<DivorceOfferPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "divorce_offer"));

    public static final StreamCodec<ByteBuf, DivorceOfferPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            DivorceOfferPayload::requesterUuid,
            ByteBufCodecs.STRING_UTF8,
            DivorceOfferPayload::requesterName,
            DivorceOfferPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(DivorceOfferPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleDivorceOfferClient(payload));
    }
}
