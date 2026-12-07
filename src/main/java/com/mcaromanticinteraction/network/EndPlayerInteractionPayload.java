package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sent from client to server when the player closes or finishes the interaction menu.
 */
public record EndPlayerInteractionPayload(UUID targetUuid) implements FabricPacket {
    public static final PacketType<EndPlayerInteractionPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "end_player_interaction"),
            EndPlayerInteractionPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.targetUuid);
    }

    public static EndPlayerInteractionPayload read(FriendlyByteBuf buf) {
        return new EndPlayerInteractionPayload(buf.readUUID());
    }

    public void handleOnServer(ServerPlayer sender) {
        InteractionTest.endInteractionSession(sender.getUUID(), this.targetUuid);
    }
}
