package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from server to the target player to show a Yes/No confirmation prompt with a countdown.
 */
public record PartnerRequestPayload(
        UUID requesterUuid,
        String requesterName,
        RequestType requestType,
        int timeoutSeconds
) implements FabricPacket {
    public static final PacketType<PartnerRequestPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "partner_request"),
            PartnerRequestPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.requesterUuid);
        buf.writeUtf(this.requesterName);
        buf.writeVarInt(this.requestType.ordinal());
        buf.writeVarInt(this.timeoutSeconds);
    }

    public static PartnerRequestPayload read(FriendlyByteBuf buf) {
        return new PartnerRequestPayload(
                buf.readUUID(),
                buf.readUtf(),
                RequestType.fromId(buf.readVarInt()),
                buf.readVarInt()
        );
    }

    public void handleOnClient() {
        InteractionTest.handlePartnerRequestClient(this);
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
