package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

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
) implements FabricPacket {
    public static final PacketType<OpenPlayerMenuPayload> TYPE = PacketType.create(
            new ResourceLocation(InteractionTest.MODID, "open_player_menu"),
            OpenPlayerMenuPayload::read
    );

    @Override
    public PacketType<?> getType() {
        return TYPE;
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(this.targetUuid);
        buf.writeUtf(this.targetName);
        buf.writeBoolean(this.showDeclare);
        buf.writeBoolean(this.declareEnabled);
        buf.writeUtf(this.declareDisabledKey);
        buf.writeBoolean(this.selfHasBouquet);
        buf.writeBoolean(this.showEngage);
        buf.writeBoolean(this.engageEnabled);
        buf.writeUtf(this.engageDisabledKey);
        buf.writeBoolean(this.selfHasEngagementRing);
        buf.writeBoolean(this.targetHasEngagementRing);
        buf.writeBoolean(this.showMarry);
        buf.writeBoolean(this.marryEnabled);
        buf.writeUtf(this.marryDisabledKey);
        buf.writeBoolean(this.selfHasRing);
        buf.writeBoolean(this.targetHasRing);
        buf.writeBoolean(this.showCoupleActions);
        buf.writeBoolean(this.secondActionEnabled);
        buf.writeVarInt(this.babyCooldownSeconds);
        buf.writeVarInt(this.kissCooldownSeconds);
        buf.writeBoolean(this.sameGender);
        buf.writeBoolean(this.showDivorce);
        buf.writeBoolean(this.selfHasDivorcePapers);
        buf.writeBoolean(this.targetHasDivorcePapers);
        buf.writeBoolean(this.selfHasDiamond);
    }

    public static OpenPlayerMenuPayload read(FriendlyByteBuf buf) {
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

    public void handleOnClient() {
        InteractionTest.handleOpenPlayerMenuClient(this);
    }
}
