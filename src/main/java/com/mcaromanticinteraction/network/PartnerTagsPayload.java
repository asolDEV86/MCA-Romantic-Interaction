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
 * Syncs married players' partner initials and family surnames to clients for nametag display.
 */
public record PartnerTagsPayload(Map<UUID, String> initials, Map<UUID, String> surnames)
        implements CustomPacketPayload {
    public static final Type<PartnerTagsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "partner_tags"));

    private static final StreamCodec<ByteBuf, Map<UUID, String>> MAP_CODEC =
            ByteBufCodecs.map(HashMap::new, UUIDUtil.STREAM_CODEC, ByteBufCodecs.STRING_UTF8);

    public static final StreamCodec<ByteBuf, PartnerTagsPayload> STREAM_CODEC = StreamCodec.composite(
            MAP_CODEC,
            PartnerTagsPayload::initials,
            MAP_CODEC,
            PartnerTagsPayload::surnames,
            PartnerTagsPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(PartnerTagsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handlePartnerTagsClient(payload));
    }
}
