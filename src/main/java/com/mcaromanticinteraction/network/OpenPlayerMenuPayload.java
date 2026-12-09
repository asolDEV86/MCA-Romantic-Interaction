package com.mcaromanticinteraction.network;

import java.util.UUID;
import java.util.function.Supplier;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sent from server to client to open the interaction menu with up-to-date server state.
 */
public record OpenPlayerMenuPayload(
        UUID targetUuid,
        String targetName,
        boolean showDeclare,
        boolean declareEnabled,
        String declareDisabledKey,
        boolean selfHasBouquet,
        boolean showEngage,
        boolean engageEnabled,
        String engageDisabledKey,
        boolean selfHasEngagementRing,
        boolean targetHasEngagementRing,
        boolean showMarry,
        boolean marryEnabled,
        String marryDisabledKey,
        boolean selfHasRing,
        boolean targetHasRing,
        boolean showCoupleActions,
        boolean secondActionEnabled,
        int babyCooldownSeconds,
        int kissCooldownSeconds,
        boolean sameGender,
        boolean showDivorce,
        boolean selfHasDivorcePapers,
        boolean targetHasDivorcePapers,
        boolean selfHasDiamond
) {
    public static void encode(OpenPlayerMenuPayload payload, FriendlyByteBuf buf) {
        buf.writeUUID(payload.targetUuid());
        buf.writeUtf(payload.targetName());
        buf.writeBoolean(payload.showDeclare());
        buf.writeBoolean(payload.declareEnabled());
        buf.writeUtf(payload.declareDisabledKey());
        buf.writeBoolean(payload.selfHasBouquet());
        buf.writeBoolean(payload.showEngage());
        buf.writeBoolean(payload.engageEnabled());
        buf.writeUtf(payload.engageDisabledKey());
        buf.writeBoolean(payload.selfHasEngagementRing());
        buf.writeBoolean(payload.targetHasEngagementRing());
        buf.writeBoolean(payload.showMarry());
        buf.writeBoolean(payload.marryEnabled());
        buf.writeUtf(payload.marryDisabledKey());
        buf.writeBoolean(payload.selfHasRing());
        buf.writeBoolean(payload.targetHasRing());
        buf.writeBoolean(payload.showCoupleActions());
        buf.writeBoolean(payload.secondActionEnabled());
        buf.writeVarInt(payload.babyCooldownSeconds());
        buf.writeVarInt(payload.kissCooldownSeconds());
        buf.writeBoolean(payload.sameGender());
        buf.writeBoolean(payload.showDivorce());
        buf.writeBoolean(payload.selfHasDivorcePapers());
        buf.writeBoolean(payload.targetHasDivorcePapers());
        buf.writeBoolean(payload.selfHasDiamond());
    }

    public static OpenPlayerMenuPayload decode(FriendlyByteBuf buf) {
        return new OpenPlayerMenuPayload(
                buf.readUUID(),
                buf.readUtf(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readUtf(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    public static void handle(OpenPlayerMenuPayload payload, Supplier<NetworkEvent.Context> ctx) {
        InteractionTest.handleOpenPlayerMenuClient(payload);
        ctx.get().setPacketHandled(true);
    }
}
