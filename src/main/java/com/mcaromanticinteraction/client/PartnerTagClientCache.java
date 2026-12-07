package com.mcaromanticinteraction.client;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.network.PartnerTagsPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/**
 * Client-side cache of married players' partner initials for rendering nametags.
 */
@EventBusSubscriber(modid = InteractionTest.MODID, value = Dist.CLIENT)
public final class PartnerTagClientCache {
    private static final Map<UUID, String> INITIALS = new ConcurrentHashMap<>();
    private static final Map<UUID, String> SURNAMES = new ConcurrentHashMap<>();

    private PartnerTagClientCache() {}

    public static void handlePayload(PartnerTagsPayload payload) {
        INITIALS.clear();
        INITIALS.putAll(payload.initials());
        SURNAMES.clear();
        SURNAMES.putAll(payload.surnames());

        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (Player player : mc.level.players()) {
                player.refreshDisplayName();
            }
        }
    }

    public static String getInitial(UUID playerUuid) {
        return INITIALS.getOrDefault(playerUuid, "");
    }

    public static String getSurname(UUID playerUuid) {
        return SURNAMES.getOrDefault(playerUuid, "");
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        INITIALS.clear();
        SURNAMES.clear();
    }
}
