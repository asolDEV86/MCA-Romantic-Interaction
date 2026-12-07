package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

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
        int relationshipPoints,
        int relationshipMaxPoints,
        boolean isDebugTarget,
        boolean selfHasDiamond
) implements CustomPacketPayload {
    public static final Type<OpenPlayerMenuPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "open_player_menu"));

    public static final StreamCodec<ByteBuf, OpenPlayerMenuPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                UUIDUtil.STREAM_CODEC.encode(buf, payload.targetUuid());
                ByteBufCodecs.STRING_UTF8.encode(buf, payload.targetName());
                ByteBufCodecs.BOOL.encode(buf, payload.showDeclare());
                ByteBufCodecs.BOOL.encode(buf, payload.declareEnabled());
                ByteBufCodecs.STRING_UTF8.encode(buf, payload.declareDisabledKey());
                ByteBufCodecs.BOOL.encode(buf, payload.selfHasBouquet());
                ByteBufCodecs.BOOL.encode(buf, payload.showEngage());
                ByteBufCodecs.BOOL.encode(buf, payload.engageEnabled());
                ByteBufCodecs.STRING_UTF8.encode(buf, payload.engageDisabledKey());
                ByteBufCodecs.BOOL.encode(buf, payload.selfHasEngagementRing());
                ByteBufCodecs.BOOL.encode(buf, payload.targetHasEngagementRing());
                ByteBufCodecs.BOOL.encode(buf, payload.showMarry());
                ByteBufCodecs.BOOL.encode(buf, payload.marryEnabled());
                ByteBufCodecs.STRING_UTF8.encode(buf, payload.marryDisabledKey());
                ByteBufCodecs.BOOL.encode(buf, payload.selfHasRing());
                ByteBufCodecs.BOOL.encode(buf, payload.targetHasRing());
                ByteBufCodecs.BOOL.encode(buf, payload.showCoupleActions());
                ByteBufCodecs.BOOL.encode(buf, payload.secondActionEnabled());
                ByteBufCodecs.VAR_INT.encode(buf, payload.babyCooldownSeconds());
                ByteBufCodecs.VAR_INT.encode(buf, payload.kissCooldownSeconds());
                ByteBufCodecs.BOOL.encode(buf, payload.sameGender());
                ByteBufCodecs.BOOL.encode(buf, payload.showDivorce());
                ByteBufCodecs.BOOL.encode(buf, payload.selfHasDivorcePapers());
                ByteBufCodecs.BOOL.encode(buf, payload.targetHasDivorcePapers());
                ByteBufCodecs.VAR_INT.encode(buf, payload.relationshipPoints());
                ByteBufCodecs.VAR_INT.encode(buf, payload.relationshipMaxPoints());
                ByteBufCodecs.BOOL.encode(buf, payload.isDebugTarget());
                ByteBufCodecs.BOOL.encode(buf, payload.selfHasDiamond());
            },
            buf -> new OpenPlayerMenuPayload(
                    UUIDUtil.STREAM_CODEC.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf),
                    ByteBufCodecs.BOOL.decode(buf)
            )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnClient(OpenPlayerMenuPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> InteractionTest.handleOpenPlayerMenuClient(payload));
    }
}
