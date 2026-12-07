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
 * Sent from the divorce initiator's client to confirm or cancel paying the demanded diamonds.
 */
public record DivorcePaymentResponsePayload(UUID spouseUuid, boolean accepted) implements FabricPacket {
    public static final PacketType<DivorcePaymentResponsePayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "divorce_payment_response"),
            DivorcePaymentResponsePayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.spouseUuid);
        buf.writeBoolean(this.accepted);
    }

    public static DivorcePaymentResponsePayload read(FriendlyByteBuf buf) {
        return new DivorcePaymentResponsePayload(buf.readUUID(), buf.readBoolean());
    }

    public void handleOnServer(ServerPlayer payer) {
        if (FabricLoader.getInstance().isModLoaded("mca")) {
            McaCompat.handleDivorcePaymentResponse(payer, this.spouseUuid, this.accepted);
        }
    }
}
