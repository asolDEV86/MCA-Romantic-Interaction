package com.mcaromanticinteraction.client;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mcaromanticinteraction.network.PartnerTagsPayload;

/**
 * Client-side cache of married players' partner initials and family surnames.
 */
public final class PartnerTagClientCache {
    private static Map<UUID, String> INITIALS = Collections.emptyMap();
    private static Map<UUID, String> SURNAMES = Collections.emptyMap();

    private PartnerTagClientCache() {}

    public static void handlePayload(PartnerTagsPayload payload) {
        INITIALS = payload.initials() == null || payload.initials().isEmpty()
                ? Collections.emptyMap()
                : new HashMap<>(payload.initials());
        SURNAMES = payload.surnames() == null || payload.surnames().isEmpty()
                ? Collections.emptyMap()
                : new HashMap<>(payload.surnames());
    }

    public static String getInitial(UUID playerUuid) {
        if (playerUuid == null) {
            return "";
        }
        return INITIALS.getOrDefault(playerUuid, "");
    }

    public static String getSurname(UUID playerUuid) {
        if (playerUuid == null) {
            return "";
        }
        return SURNAMES.getOrDefault(playerUuid, "");
    }

    public static void clear() {
        INITIALS = Collections.emptyMap();
        SURNAMES = Collections.emptyMap();
    }
}
