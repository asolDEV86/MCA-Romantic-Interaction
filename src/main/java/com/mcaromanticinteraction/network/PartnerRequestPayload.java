package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from server to the target player to show a Yes/No confirmation prompt with a countdown.
 */
public record PartnerRequestPayload(
        UUID requesterUuid,
        String requesterName,
        RequestType requestType,
        int timeoutSeconds
) {
    public static void encode(PartnerRequestPayload msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.requesterUuid());
        buf.writeUtf(msg.requesterName());
        buf.writeVarInt(msg.requestType().ordinal());
        buf.writeVarInt(msg.timeoutSeconds());
    }

    public static PartnerRequestPayload decode(FriendlyByteBuf buf) {
        return new PartnerRequestPayload(
                buf.readUUID(),
                buf.readUtf(),
                RequestType.fromId(buf.readVarInt()),
                buf.readVarInt()
        );
    }

    public static void handle(PartnerRequestPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handlePartnerRequestClient(payload);
        ctx.get().setPacketHandled(true);
    }

    public enum RequestType {
        DECLARE("screen.mcaromanticinteraction.request.declare.title"),
        ENGAGE("screen.mcaromanticinteraction.request.engage.title"),
        MARRIAGE("screen.mcaromanticinteraction.request.marriage.title"),
        PROCREATE("screen.mcaromanticinteraction.request.procreate.title"),
        ADOPT_GIRL("screen.mcaromanticinteraction.request.adopt.title"),
        ADOPT_BOY("screen.mcaromanticinteraction.request.adopt.title");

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
