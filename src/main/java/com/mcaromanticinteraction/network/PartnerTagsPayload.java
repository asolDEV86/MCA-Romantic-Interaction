package com.mcaromanticinteraction.network;

import java.util.HashMap;
import java.util.Map;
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
 * Syncs married players' partner initials to clients for nametag display.
 */
public record PartnerTagsPayload(Map<UUID, String> initials) implements CustomPacketPayload {
    public static final Type<PartnerTagsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "partner_tags"));

    public static final StreamCodec<ByteBuf, PartnerTagsPayload> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, UUID, String, Map<UUID, String>>map(
                            HashMap::new, UUIDUtil.STREAM_CODEC, ByteBufCodecs.STRING_UTF8)
                    .map(PartnerTagsPayload::new, PartnerTagsPayload::initials);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(PartnerTagsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handlePartnerTagsClient(payload));
    }
}
