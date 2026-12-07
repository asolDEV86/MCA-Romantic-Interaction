package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sent from the spouse's client to the server with their diamond demand (0..64) or rejection.
 */
public record DivorceOfferResponsePayload(UUID requesterUuid, boolean accepted, int diamondAmount)
        implements FabricPacket {
    public static final PacketType<DivorceOfferResponsePayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "divorce_offer_response"),
            DivorceOfferResponsePayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.requesterUuid);
        buf.writeBoolean(this.accepted);
        buf.writeVarInt(this.diamondAmount);
    }

    public static DivorceOfferResponsePayload read(FriendlyByteBuf buf) {
        return new DivorceOfferResponsePayload(buf.readUUID(), buf.readBoolean(), buf.readVarInt());
    }

    public void handleOnServer(ServerPlayer responder) {
        if (FabricLoader.getInstance().isModLoaded("mca")) {
            McaCompat.handleDivorceOfferResponse(
                    responder,
                    this.requesterUuid,
                    this.accepted,
                    this.diamondAmount
            );
        }
    }
}
