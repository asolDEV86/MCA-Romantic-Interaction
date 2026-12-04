package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from client to server when the player finishes drawing their divorce signature.
 */
public record DivorceSignatureSubmitPayload(String spouseName, byte[] compressedSignature) implements CustomPacketPayload {
    public static final Type<DivorceSignatureSubmitPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "divorce_signature_submit"));

    private static final int MAX_COMPRESSED_BYTES = 16384;

    public static final StreamCodec<ByteBuf, DivorceSignatureSubmitPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            DivorceSignatureSubmitPayload::spouseName,
            ByteBufCodecs.byteArray(MAX_COMPRESSED_BYTES),
            DivorceSignatureSubmitPayload::compressedSignature,
            DivorceSignatureSubmitPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(DivorceSignatureSubmitPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) {
                return;
            }
            if (!ModList.get().isLoaded("mca") || payload.compressedSignature().length == 0) {
                return;
            }
            McaCompat.applyDivorceSignature(sender, payload.spouseName(), payload.compressedSignature());
        });
    }
}
