package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.network.PartnerRequestPayload.RequestType;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sent from the target player's client back to the server with their Yes/No choice.
 */
public record PartnerRequestResponsePayload(
        UUID requesterUuid,
        RequestType requestType,
        boolean accepted
) implements FabricPacket {
    public static final PacketType<PartnerRequestResponsePayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "partner_request_response"),
            PartnerRequestResponsePayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.requesterUuid);
        buf.writeVarInt(this.requestType.ordinal());
        buf.writeBoolean(this.accepted);
    }

    public static PartnerRequestResponsePayload read(FriendlyByteBuf buf) {
        return new PartnerRequestResponsePayload(
                buf.readUUID(),
                RequestType.fromId(buf.readVarInt()),
                buf.readBoolean()
        );
    }

    public void handleOnServer(ServerPlayer responder) {
        if (FabricLoader.getInstance().isModLoaded("mca")) {
            McaCompat.handleRequestResponse(responder, this.requesterUuid, this.requestType, this.accepted);
        }
    }
}
