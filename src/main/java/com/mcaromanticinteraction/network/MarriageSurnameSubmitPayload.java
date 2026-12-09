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

public record MarriageSurnameSubmitPayload(UUID spouseUuid, String surname) implements FabricPacket {
    public static final PacketType<MarriageSurnameSubmitPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "marriage_surname_submit"),
            MarriageSurnameSubmitPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.spouseUuid);
        buf.writeUtf(this.surname);
    }

    public static MarriageSurnameSubmitPayload read(FriendlyByteBuf buf) {
        return new MarriageSurnameSubmitPayload(buf.readUUID(), buf.readUtf(32));
    }

    public void handleOnServer(ServerPlayer sender, PacketSender responseSender) {
        sender.server.execute(() -> {
            if (FabricLoader.getInstance().isModLoaded("mca")) {
                McaCompat.applyMarriageSurname(sender, this.spouseUuid, this.surname);
            }
        });
    }
}
