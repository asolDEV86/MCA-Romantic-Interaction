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
 * Sent from client to server with the chosen shared family surname after marriage.
 */
public record MarriageSurnameSubmitPayload(UUID spouseUuid, String surname) implements CustomPacketPayload {
    public static final Type<MarriageSurnameSubmitPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "marriage_surname_submit"));

    public static final StreamCodec<ByteBuf, MarriageSurnameSubmitPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            MarriageSurnameSubmitPayload::spouseUuid,
            ByteBufCodecs.STRING_UTF8,
            MarriageSurnameSubmitPayload::surname,
            MarriageSurnameSubmitPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(MarriageSurnameSubmitPayload payload, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            ServerPlayer sender = context.player();
            if (FabricLoader.getInstance().isModLoaded("mca")) {
                McaCompat.applyMarriageSurname(sender, payload.spouseUuid(), payload.surname());
            }
        });
    }
}
