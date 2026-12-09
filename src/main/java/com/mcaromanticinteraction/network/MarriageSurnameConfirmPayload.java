package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record MarriageSurnameConfirmPayload(
        UUID proposerUuid,
        String proposerName,
        String surname
) implements FabricPacket {
    public static final PacketType<MarriageSurnameConfirmPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "marriage_surname_confirm"),
            MarriageSurnameConfirmPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.proposerUuid);
        buf.writeUtf(this.proposerName);
        buf.writeUtf(this.surname);
    }

    public static MarriageSurnameConfirmPayload read(FriendlyByteBuf buf) {
        return new MarriageSurnameConfirmPayload(buf.readUUID(), buf.readUtf(), buf.readUtf(32));
    }

    public void handleOnClient() {
        InteractionTest.handleMarriageSurnameConfirmClient(this);
    }
}
