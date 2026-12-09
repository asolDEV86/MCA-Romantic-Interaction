package com.mcaromanticinteraction.network;

import com.mcaromanticinteraction.InteractionTest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record PartnerTagsPayload(Map<UUID, String> initials, Map<UUID, String> surnames) implements FabricPacket {
    public static final PacketType<PartnerTagsPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "partner_tags"),
            PartnerTagsPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeMap(this.initials, FriendlyByteBuf::writeUUID, FriendlyByteBuf::writeUtf);
        buf.writeMap(this.surnames, FriendlyByteBuf::writeUUID, FriendlyByteBuf::writeUtf);
    }

    public static PartnerTagsPayload read(FriendlyByteBuf buf) {
        Map<UUID, String> initials = buf.readMap(HashMap::new, FriendlyByteBuf::readUUID, FriendlyByteBuf::readUtf);
        Map<UUID, String> surnames = buf.readMap(HashMap::new, FriendlyByteBuf::readUUID, FriendlyByteBuf::readUtf);
        return new PartnerTagsPayload(initials, surnames);
    }

    public void handleOnClient() {
        InteractionTest.handlePartnerTagsClient(this);
    }
}
