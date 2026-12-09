package com.mcaromanticinteraction;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Persists per-player real-time cooldowns (1h 30m) for having or adopting a baby.
 */
public class BabyCooldownData extends SavedData {
    public static final long COOLDOWN_MILLIS = 90L * 60L * 1000L; // 1 hour 30 minutes
    public static final long KISS_COOLDOWN_MILLIS = 2L * 60L * 1000L; // 2 minutes
    private static final String DATA_NAME = InteractionTest.MODID + "_baby_cooldowns";
    private static final String TAG_COOLDOWNS = "Cooldowns";
    private static final String TAG_KISS_COOLDOWNS = "KissCooldowns";
    private static final String TAG_DATING_PARTNERS = "DatingPartners";
    private static final String TAG_ENGAGED_PARTNERS = "EngagedPartners";
    private static final String TAG_COUPLE_SURNAMES = "CoupleSurnames";

    private final Map<UUID, Long> cooldownExpiryMs = new HashMap<>();
    private final Map<UUID, Long> kissCooldownExpiryMs = new HashMap<>();
    private final Map<UUID, UUID> datingPartners = new HashMap<>();
    private final Map<UUID, UUID> engagedPartners = new HashMap<>();
    private final Map<UUID, String> coupleSurnames = new HashMap<>();

    public BabyCooldownData() {}

    public static BabyCooldownData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                BabyCooldownData::load,
                BabyCooldownData::new,
                DATA_NAME
        );
    }

    public static int getRemainingSeconds(MinecraftServer server, UUID playerUuid) {
        BabyCooldownData data = get(server);
        Long expiresAt = data.cooldownExpiryMs.get(playerUuid);
        if (expiresAt == null) {
            return 0;
        }
        long remainingMs = expiresAt - System.currentTimeMillis();
        if (remainingMs <= 0L) {
            data.cooldownExpiryMs.remove(playerUuid);
            data.setDirty();
            return 0;
        }
        return (int) ((remainingMs + 999L) / 1000L);
    }

    public static void setCooldown(MinecraftServer server, UUID playerUuid) {
        BabyCooldownData data = get(server);
        data.cooldownExpiryMs.put(playerUuid, System.currentTimeMillis() + COOLDOWN_MILLIS);
        data.setDirty();
    }

    public static int getKissRemainingSeconds(MinecraftServer server, UUID playerUuid) {
        BabyCooldownData data = get(server);
        Long expiresAt = data.kissCooldownExpiryMs.get(playerUuid);
        if (expiresAt == null) {
            return 0;
        }
        long remainingMs = expiresAt - System.currentTimeMillis();
        if (remainingMs <= 0L) {
            data.kissCooldownExpiryMs.remove(playerUuid);
            data.setDirty();
            return 0;
        }
        return (int) ((remainingMs + 999L) / 1000L);
    }

    public static void setKissCooldown(MinecraftServer server, UUID playerUuid) {
        BabyCooldownData data = get(server);
        data.kissCooldownExpiryMs.put(playerUuid, System.currentTimeMillis() + KISS_COOLDOWN_MILLIS);
        data.setDirty();
    }

    public static boolean areDating(MinecraftServer server, UUID playerA, UUID playerB) {
        UUID partner = get(server).datingPartners.get(playerA);
        return partner != null && partner.equals(playerB);
    }

    public static boolean isDatingAnyone(MinecraftServer server, UUID playerUuid) {
        return get(server).datingPartners.containsKey(playerUuid);
    }

    public static void setDating(MinecraftServer server, UUID playerA, UUID playerB) {
        BabyCooldownData data = get(server);
        data.datingPartners.put(playerA, playerB);
        data.datingPartners.put(playerB, playerA);
        data.setDirty();
    }

    public static void clearDating(MinecraftServer server, UUID playerA, UUID playerB) {
        BabyCooldownData data = get(server);
        boolean changed = false;
        if (data.datingPartners.remove(playerA) != null) {
            changed = true;
        }
        if (data.datingPartners.remove(playerB) != null) {
            changed = true;
        }
        if (data.engagedPartners.remove(playerA) != null) {
            changed = true;
        }
        if (data.engagedPartners.remove(playerB) != null) {
            changed = true;
        }
        if (changed) {
            data.setDirty();
        }
    }

    public static boolean areEngaged(MinecraftServer server, UUID playerA, UUID playerB) {
        UUID partner = get(server).engagedPartners.get(playerA);
        return partner != null && partner.equals(playerB);
    }

    public static boolean isEngagedAnyone(MinecraftServer server, UUID playerUuid) {
        return get(server).engagedPartners.containsKey(playerUuid);
    }

    public static void setEngaged(MinecraftServer server, UUID playerA, UUID playerB) {
        BabyCooldownData data = get(server);
        data.engagedPartners.put(playerA, playerB);
        data.engagedPartners.put(playerB, playerA);
        data.setDirty();
    }

    public static String getSurname(MinecraftServer server, UUID playerUuid) {
        return get(server).coupleSurnames.getOrDefault(playerUuid, "");
    }

    public static void setCoupleSurname(MinecraftServer server, UUID playerA, UUID playerB, String surname) {
        BabyCooldownData data = get(server);
        if (surname == null || surname.isBlank()) {
            data.coupleSurnames.remove(playerA);
            data.coupleSurnames.remove(playerB);
        } else {
            String trimmed = surname.trim();
            data.coupleSurnames.put(playerA, trimmed);
            data.coupleSurnames.put(playerB, trimmed);
        }
        data.setDirty();
    }

    public static void clearCoupleSurname(MinecraftServer server, UUID playerA, UUID playerB) {
        BabyCooldownData data = get(server);
        boolean changed = data.coupleSurnames.remove(playerA) != null;
        if (data.coupleSurnames.remove(playerB) != null) {
            changed = true;
        }
        if (changed) {
            data.setDirty();
        }
    }

    public static void clearAllForPlayer(MinecraftServer server, UUID playerUuid) {
        BabyCooldownData data = get(server);
        boolean changed = data.cooldownExpiryMs.remove(playerUuid) != null;
        if (data.kissCooldownExpiryMs.remove(playerUuid) != null) {
            changed = true;
        }
        UUID partner = data.datingPartners.remove(playerUuid);
        if (partner != null) {
            data.datingPartners.remove(partner, playerUuid);
            changed = true;
        }
        UUID engagedPartner = data.engagedPartners.remove(playerUuid);
        if (engagedPartner != null) {
            data.engagedPartners.remove(engagedPartner, playerUuid);
            changed = true;
        }
        if (data.coupleSurnames.remove(playerUuid) != null) {
            changed = true;
        }
        if (changed) {
            data.setDirty();
        }
    }

    public static String formatDuration(int totalSeconds) {
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        if (hours > 0) {
            return hours + "h " + minutes + "m " + seconds + "s";
        }
        if (minutes > 0) {
            return minutes + "m " + seconds + "s";
        }
        return seconds + "s";
    }

    private static BabyCooldownData load(CompoundTag tag) {
        BabyCooldownData data = new BabyCooldownData();
        long now = System.currentTimeMillis();
        loadMap(tag.getCompound(TAG_COOLDOWNS), data.cooldownExpiryMs, now);
        loadMap(tag.getCompound(TAG_KISS_COOLDOWNS), data.kissCooldownExpiryMs, now);
        loadUuidMap(tag.getCompound(TAG_DATING_PARTNERS), data.datingPartners);
        loadUuidMap(tag.getCompound(TAG_ENGAGED_PARTNERS), data.engagedPartners);
        loadStringMap(tag.getCompound(TAG_COUPLE_SURNAMES), data.coupleSurnames);
        return data;
    }

    private static void loadStringMap(CompoundTag mapTag, Map<UUID, String> target) {
        for (String key : mapTag.getAllKeys()) {
            try {
                String value = mapTag.getString(key);
                if (!value.isEmpty()) {
                    target.put(UUID.fromString(key), value);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private static void loadUuidMap(CompoundTag mapTag, Map<UUID, UUID> target) {
        for (String key : mapTag.getAllKeys()) {
            try {
                target.put(UUID.fromString(key), UUID.fromString(mapTag.getString(key)));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private static void loadMap(CompoundTag mapTag, Map<UUID, Long> target, long now) {
        for (String key : mapTag.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                long expiresAt = mapTag.getLong(key);
                if (expiresAt > now) {
                    target.put(uuid, expiresAt);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        long now = System.currentTimeMillis();
        tag.put(TAG_COOLDOWNS, saveMap(this.cooldownExpiryMs, now));
        tag.put(TAG_KISS_COOLDOWNS, saveMap(this.kissCooldownExpiryMs, now));
        tag.put(TAG_DATING_PARTNERS, saveUuidMap(this.datingPartners));
        tag.put(TAG_ENGAGED_PARTNERS, saveUuidMap(this.engagedPartners));
        tag.put(TAG_COUPLE_SURNAMES, saveStringMap(this.coupleSurnames));
        return tag;
    }

    private static CompoundTag saveStringMap(Map<UUID, String> source) {
        CompoundTag mapTag = new CompoundTag();
        for (Map.Entry<UUID, String> entry : source.entrySet()) {
            mapTag.putString(entry.getKey().toString(), entry.getValue());
        }
        return mapTag;
    }

    private static CompoundTag saveUuidMap(Map<UUID, UUID> source) {
        CompoundTag mapTag = new CompoundTag();
        for (Map.Entry<UUID, UUID> entry : source.entrySet()) {
            mapTag.putString(entry.getKey().toString(), entry.getValue().toString());
        }
        return mapTag;
    }

    private static CompoundTag saveMap(Map<UUID, Long> source, long now) {
        CompoundTag mapTag = new CompoundTag();
        for (Map.Entry<UUID, Long> entry : source.entrySet()) {
            if (entry.getValue() > now) {
                mapTag.putLong(entry.getKey().toString(), entry.getValue());
            }
        }
        return mapTag;
    }
}
