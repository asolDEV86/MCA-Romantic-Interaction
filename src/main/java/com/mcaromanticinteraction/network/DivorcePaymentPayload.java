package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from server to the divorce initiator asking whether they agree to pay the demanded diamonds.
 */
public record DivorcePaymentPayload(
        UUID spouseUuid,
        String spouseName,
        int diamondAmount,
        int timeoutSeconds
) implements FabricPacket {
    public static final PacketType<DivorcePaymentPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "divorce_payment"),
            DivorcePaymentPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.spouseUuid);
        buf.writeUtf(this.spouseName);
        buf.writeVarInt(this.diamondAmount);
        buf.writeVarInt(this.timeoutSeconds);
    }

    public static DivorcePaymentPayload read(FriendlyByteBuf buf) {
        return new DivorcePaymentPayload(
                buf.readUUID(),
                buf.readUtf(),
                buf.readVarInt(),
                buf.readVarInt()
        );
    }

    public void handleOnClient() {
        InteractionTest.handleDivorcePaymentClient(this);
    }
}
