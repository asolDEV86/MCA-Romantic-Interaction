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
 * Sent from server to the proposer after marriage so they can choose a shared family surname.
 */
public record MarriageSurnamePromptPayload(UUID spouseUuid, String spouseName) implements CustomPacketPayload {
    public static final Type<MarriageSurnamePromptPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "marriage_surname_prompt"));

    public static final StreamCodec<ByteBuf, MarriageSurnamePromptPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            MarriageSurnamePromptPayload::spouseUuid,
            ByteBufCodecs.STRING_UTF8,
            MarriageSurnamePromptPayload::spouseName,
            MarriageSurnamePromptPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(MarriageSurnamePromptPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleMarriageSurnamePromptClient(payload));
    }
}
