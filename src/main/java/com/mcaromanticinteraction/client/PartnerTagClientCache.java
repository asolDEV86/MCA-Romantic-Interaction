package com.mcaromanticinteraction.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.network.PartnerTagsPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Client-side cache of married players' partner initials for rendering nametags.
 */
public final class PartnerTagClientCache {
    private static final Map<UUID, String> INITIALS = new ConcurrentHashMap<>();

    private PartnerTagClientCache() {}

    public static void handlePayload(PartnerTagsPayload payload) {
        INITIALS.clear();
        INITIALS.putAll(payload.initials());
    }

    public static String getInitial(UUID playerUuid) {
        return INITIALS.getOrDefault(playerUuid, "");
    }

    public static void clear() {
        INITIALS.clear();
    }
}
