package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.network.PartnerRequestPayload.RequestType;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Sent from the target player's client back to the server with their Yes/No choice.
 */
public record PartnerRequestResponsePayload(
        UUID requesterUuid,
        RequestType requestType,
        boolean accepted
) implements CustomPacketPayload {
    public static final Type<PartnerRequestResponsePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "partner_request_response"));

    public static final StreamCodec<ByteBuf, PartnerRequestResponsePayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            PartnerRequestResponsePayload::requesterUuid,
            RequestType.STREAM_CODEC,
            PartnerRequestResponsePayload::requestType,
            ByteBufCodecs.BOOL,
            PartnerRequestResponsePayload::accepted,
            PartnerRequestResponsePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(PartnerRequestResponsePayload payload, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            ServerPlayer responder = context.player();
            if (FabricLoader.getInstance().isModLoaded("mca")) {
                McaCompat.handleRequestResponse(
                        responder,
                        payload.requesterUuid(),
                        payload.requestType(),
                        payload.accepted()
                );
            }
        });
    }
}
