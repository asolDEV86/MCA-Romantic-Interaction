package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from server to both players after divorce payment so each can draw their signature on the divorce paper.
 */
public record DivorceSignaturePayload(String spouseName) implements FabricPacket {
    public static final PacketType<DivorceSignaturePayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "divorce_signature"),
            DivorceSignaturePayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.spouseName);
    }

    public static DivorceSignaturePayload read(FriendlyByteBuf buf) {
        return new DivorceSignaturePayload(buf.readUtf());
    }

    public void handleOnClient() {
        InteractionTest.handleDivorceSignatureClient(this);
    }
}
