package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record MarriageSurnameConfirmResponsePayload(
        UUID proposerUuid,
        String surname,
        boolean accepted
) implements FabricPacket {
    public static final PacketType<MarriageSurnameConfirmResponsePayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "marriage_surname_confirm_response"),
            MarriageSurnameConfirmResponsePayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.proposerUuid);
        buf.writeUtf(this.surname);
        buf.writeBoolean(this.accepted);
    }

    public static MarriageSurnameConfirmResponsePayload read(FriendlyByteBuf buf) {
        return new MarriageSurnameConfirmResponsePayload(buf.readUUID(), buf.readUtf(32), buf.readBoolean());
    }

    public void handleOnServer(ServerPlayer responder, PacketSender responseSender) {
        responder.server.execute(() -> {
            if (FabricLoader.getInstance().isModLoaded("mca")) {
                McaCompat.handleMarriageSurnameConfirmResponse(responder, this.proposerUuid, this.accepted);
            }
        });
    }
}
