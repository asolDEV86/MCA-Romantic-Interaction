package com.mcaromanticinteraction.network;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Syncs married players' partner initials to clients for nametag display.
 */
public record PartnerTagsPayload(Map<UUID, String> initials) {
    public static void encode(PartnerTagsPayload msg, FriendlyByteBuf buf) {
        buf.writeMap(msg.initials(), FriendlyByteBuf::writeUUID, FriendlyByteBuf::writeUtf);
    }

    public static PartnerTagsPayload decode(FriendlyByteBuf buf) {
        return new PartnerTagsPayload(buf.readMap(HashMap::new, FriendlyByteBuf::readUUID, FriendlyByteBuf::readUtf));
    }

    public static void handle(PartnerTagsPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handlePartnerTagsClient(payload);
        ctx.get().setPacketHandled(true);
    }
}
