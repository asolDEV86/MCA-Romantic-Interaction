package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record MarriageSurnamePromptPayload(UUID spouseUuid, String spouseName) implements FabricPacket {
    public static final PacketType<MarriageSurnamePromptPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "marriage_surname_prompt"),
            MarriageSurnamePromptPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.spouseUuid);
        buf.writeUtf(this.spouseName);
    }

    public static MarriageSurnamePromptPayload read(FriendlyByteBuf buf) {
        return new MarriageSurnamePromptPayload(buf.readUUID(), buf.readUtf());
    }

    public void handleOnClient() {
        InteractionTest.handleMarriageSurnamePromptClient(this);
    }
}
