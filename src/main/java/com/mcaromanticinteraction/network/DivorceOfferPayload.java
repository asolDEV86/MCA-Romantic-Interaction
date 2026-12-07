package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from server to the spouse so they can choose 0..64 diamonds to accept the divorce.
 */
public record DivorceOfferPayload(UUID requesterUuid, String requesterName) implements FabricPacket {
    public static final PacketType<DivorceOfferPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "divorce_offer"),
            DivorceOfferPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.requesterUuid);
        buf.writeUtf(this.requesterName);
    }

    public static DivorceOfferPayload read(FriendlyByteBuf buf) {
        return new DivorceOfferPayload(buf.readUUID(), buf.readUtf());
    }

    public void handleOnClient() {
        InteractionTest.handleDivorceOfferClient(this);
    }
}
