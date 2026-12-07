package com.mcaromanticinteraction.network;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Syncs married players' partner initials to clients for nametag display.
 */
public record PartnerTagsPayload(Map<UUID, String> initials) implements FabricPacket {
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
    }

    public static PartnerTagsPayload read(FriendlyByteBuf buf) {
        return new PartnerTagsPayload(buf.readMap(HashMap::new, FriendlyByteBuf::readUUID, FriendlyByteBuf::readUtf));
    }

    public void handleOnClient() {
        InteractionTest.handlePartnerTagsClient(this);
    }
}
