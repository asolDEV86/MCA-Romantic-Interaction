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
 * Sent from server to the target player to show a Yes/No confirmation prompt with a countdown.
 */
public record PartnerRequestPayload(
        UUID requesterUuid,
        String requesterName,
        RequestType requestType,
        int timeoutSeconds
) implements CustomPacketPayload {
    public static final Type<PartnerRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "partner_request"));

    public static final StreamCodec<ByteBuf, PartnerRequestPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            PartnerRequestPayload::requesterUuid,
            ByteBufCodecs.STRING_UTF8,
            PartnerRequestPayload::requesterName,
            RequestType.STREAM_CODEC,
            PartnerRequestPayload::requestType,
            ByteBufCodecs.VAR_INT,
            PartnerRequestPayload::timeoutSeconds,
            PartnerRequestPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(PartnerRequestPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handlePartnerRequestClient(payload));
    }

    public enum RequestType {
        DECLARE("screen.mcaromanticinteraction.request.declare.title"),
        ENGAGE("screen.mcaromanticinteraction.request.engage.title"),
        MARRIAGE("screen.mcaromanticinteraction.request.marriage.title"),
        PROCREATE("screen.mcaromanticinteraction.request.procreate.title"),
        ADOPT_GIRL("screen.mcaromanticinteraction.request.adopt.title"),
        ADOPT_BOY("screen.mcaromanticinteraction.request.adopt.title");

        public static final StreamCodec<ByteBuf, RequestType> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(RequestType::fromId, RequestType::ordinal);

        private final String titleTranslationKey;

        RequestType(String titleTranslationKey) {
            this.titleTranslationKey = titleTranslationKey;
        }

        public String titleTranslationKey() {
            return this.titleTranslationKey;
        }

        public static RequestType fromId(int id) {
            RequestType[] values = values();
            if (id < 0 || id >= values.length) {
                return MARRIAGE;
            }
            return values[id];
        }
    }
}
