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
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;


/**
 * Sent from the responder's client back to the server accepting or rejecting the proposed family surname.
 */
public record MarriageSurnameConfirmResponsePayload(UUID proposerUuid, boolean accepted)
        implements CustomPacketPayload {
    public static final Type<MarriageSurnameConfirmResponsePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "marriage_surname_confirm_response"));

    public static final StreamCodec<ByteBuf, MarriageSurnameConfirmResponsePayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            MarriageSurnameConfirmResponsePayload::proposerUuid,
            ByteBufCodecs.BOOL,
            MarriageSurnameConfirmResponsePayload::accepted,
            MarriageSurnameConfirmResponsePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(MarriageSurnameConfirmResponsePayload payload, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            ServerPlayer responder = context.player();
            if (FabricLoader.getInstance().isModLoaded("mca")) {
                McaCompat.handleMarriageSurnameConfirmResponse(responder, payload.proposerUuid(), payload.accepted());
            }
        });
    }
}
