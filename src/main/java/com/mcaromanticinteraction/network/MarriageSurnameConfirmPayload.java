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
 * Sent from server to the responder so they can accept or reject the surname chosen by their partner.
 */
public record MarriageSurnameConfirmPayload(UUID proposerUuid, String proposerName, String surname)
        implements CustomPacketPayload {
    public static final Type<MarriageSurnameConfirmPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "marriage_surname_confirm"));

    public static final StreamCodec<ByteBuf, MarriageSurnameConfirmPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            MarriageSurnameConfirmPayload::proposerUuid,
            ByteBufCodecs.STRING_UTF8,
            MarriageSurnameConfirmPayload::proposerName,
            ByteBufCodecs.STRING_UTF8,
            MarriageSurnameConfirmPayload::surname,
            MarriageSurnameConfirmPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(MarriageSurnameConfirmPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleMarriageSurnameConfirmClient(payload));
    }
}
