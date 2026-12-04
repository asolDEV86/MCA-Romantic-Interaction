package com.mcaromanticinteraction.network;

import java.util.List;

import com.mcaromanticinteraction.InteractionTest;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from server to client with all recorded player marriages regardless of village.
 */
public record OpenPlayerCivilRegistryPayload(List<String> entries) implements CustomPacketPayload {
    public static final Type<OpenPlayerCivilRegistryPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "open_player_civil_registry"));

    public static final StreamCodec<ByteBuf, OpenPlayerCivilRegistryPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
            OpenPlayerCivilRegistryPayload::entries,
            OpenPlayerCivilRegistryPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(OpenPlayerCivilRegistryPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleOpenPlayerCivilRegistryClient(payload));
    }
}
