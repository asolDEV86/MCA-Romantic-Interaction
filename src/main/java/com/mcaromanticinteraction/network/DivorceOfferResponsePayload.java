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
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Sent from the spouse's client to the server with their diamond demand (0..64) or rejection.
 */
public record DivorceOfferResponsePayload(UUID requesterUuid, boolean accepted, int diamondAmount)
        implements CustomPacketPayload {
    public static final Type<DivorceOfferResponsePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "divorce_offer_response"));

    public static final StreamCodec<ByteBuf, DivorceOfferResponsePayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            DivorceOfferResponsePayload::requesterUuid,
            ByteBufCodecs.BOOL,
            DivorceOfferResponsePayload::accepted,
            ByteBufCodecs.VAR_INT,
            DivorceOfferResponsePayload::diamondAmount,
            DivorceOfferResponsePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(DivorceOfferResponsePayload payload, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            ServerPlayer responder = context.player();
            if (FabricLoader.getInstance().isModLoaded("mca")) {
                McaCompat.handleDivorceOfferResponse(
                        responder,
                        payload.requesterUuid(),
                        payload.accepted(),
                        payload.diamondAmount()
                );
            }
        });
    }
}
