package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sent from client to server when the player finishes drawing their divorce signature.
 */
public record DivorceSignatureSubmitPayload(String spouseName, byte[] compressedSignature) implements FabricPacket {
    public static final PacketType<DivorceSignatureSubmitPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "divorce_signature_submit"),
            DivorceSignatureSubmitPayload::read
    );

    private static final int MAX_COMPRESSED_BYTES = 16384;

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.spouseName);
        buf.writeByteArray(this.compressedSignature);
    }

    public static DivorceSignatureSubmitPayload read(FriendlyByteBuf buf) {
        return new DivorceSignatureSubmitPayload(buf.readUtf(), buf.readByteArray(MAX_COMPRESSED_BYTES));
    }

    public void handleOnServer(ServerPlayer sender) {
        if (FabricLoader.getInstance().isModLoaded("mca") && this.compressedSignature.length > 0) {
            McaCompat.applyDivorceSignature(sender, this.spouseName, this.compressedSignature);
        }
    }
}
