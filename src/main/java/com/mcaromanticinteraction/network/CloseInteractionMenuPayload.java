package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Sent from server to client to close the interaction menu if the target moved too far away.
 */
public record CloseInteractionMenuPayload() implements FabricPacket {
    public static final CloseInteractionMenuPayload INSTANCE = new CloseInteractionMenuPayload();

    public static final PacketType<CloseInteractionMenuPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "close_interaction_menu"),
            CloseInteractionMenuPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {}

    public static CloseInteractionMenuPayload read(FriendlyByteBuf buf) {
        return INSTANCE;
    }

    public void handleOnClient() {
        InteractionTest.handleCloseInteractionMenuClient();
    }
}
