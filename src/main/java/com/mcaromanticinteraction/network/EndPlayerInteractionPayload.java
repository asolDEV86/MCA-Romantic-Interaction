package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

/**
 * Sent from client to server when the player closes or finishes the interaction menu.
 */
public record EndPlayerInteractionPayload(UUID targetUuid) implements CustomPacketPayload {
    public static final Type<EndPlayerInteractionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "end_player_interaction"));

    public static final StreamCodec<ByteBuf, EndPlayerInteractionPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            EndPlayerInteractionPayload::targetUuid,
            EndPlayerInteractionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(EndPlayerInteractionPayload payload, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            ServerPlayer sender = context.player(); {
                InteractionTest.endInteractionSession(sender.getUUID(), payload.targetUuid());
            }
        });
    }
}
