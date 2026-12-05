package com.mcaromanticinteraction.network;

import java.util.function.Supplier;

import com.mcaromanticinteraction.compat.McaCompat;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from client to server when the player finishes drawing their divorce signature.
 */
public record DivorceSignatureSubmitPayload(String spouseName, byte[] compressedSignature) {
    private static final int MAX_COMPRESSED_BYTES = 16384;

    public static void encode(DivorceSignatureSubmitPayload msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.spouseName());
        buf.writeByteArray(msg.compressedSignature());
    }

    public static DivorceSignatureSubmitPayload decode(FriendlyByteBuf buf) {
        return new DivorceSignatureSubmitPayload(buf.readUtf(), buf.readByteArray(MAX_COMPRESSED_BYTES));
    }

    public static void handle(DivorceSignatureSubmitPayload payload, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer sender = context.getSender();
        if (sender != null && ModList.get().isLoaded("mca") && payload.compressedSignature().length > 0) {
            McaCompat.applyDivorceSignature(sender, payload.spouseName(), payload.compressedSignature());
        }
        context.setPacketHandled(true);
    }
}
