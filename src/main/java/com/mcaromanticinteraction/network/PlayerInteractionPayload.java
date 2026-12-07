package com.mcaromanticinteraction.network;

import java.util.UUID;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.compat.McaCompat;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Sent from client to server when a player picks an option in the player interaction screen.
 */
public record PlayerInteractionPayload(UUID targetUuid, Action action) implements CustomPacketPayload {
    public static final Type<PlayerInteractionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(InteractionTest.MODID, "player_interaction"));

    public static final StreamCodec<ByteBuf, PlayerInteractionPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            PlayerInteractionPayload::targetUuid,
            ByteBufCodecs.VAR_INT.map(Action::fromId, Action::ordinal),
            PlayerInteractionPayload::action,
            PlayerInteractionPayload::new
    );

    private static final double MAX_INTERACT_DISTANCE_SQR = 64.0;

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(PlayerInteractionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer sender)) {
                return;
            }
            if (!ModList.get().isLoaded("mca")) {
                return;
            }
            if (payload.action() != Action.MCA_DEBUG_ADD_POINTS && payload.action() != Action.MCA_DEBUG_SUB_POINTS) {
                InteractionTest.endInteractionSession(sender.getUUID(), payload.targetUuid());
            }
            ServerPlayer target = sender.server.getPlayerList().getPlayer(payload.targetUuid());
            if (target != null) {
                if (target == sender || target.level() != sender.level()
                        || sender.distanceToSqr(target) > MAX_INTERACT_DISTANCE_SQR) {
                    return;
                }
                switch (payload.action()) {
                    case MCA_DECLARE -> McaCompat.sendDeclareRequest(sender, target);
                    case MCA_ENGAGE -> McaCompat.sendEngageRequest(sender, target);
                    case MCA_MARRY -> McaCompat.sendMarriageRequest(sender, target);
                    case MCA_PROCREATE -> McaCompat.sendProcreateRequest(sender, target);
                    case MCA_ADOPT_GIRL -> McaCompat.sendAdoptRequest(sender, target, true);
                    case MCA_ADOPT_BOY -> McaCompat.sendAdoptRequest(sender, target, false);
                    case MCA_KISS -> McaCompat.performKiss(sender, target);
                    case MCA_GIFT_DIAMOND -> McaCompat.performDiamondGift(sender, target);
                    case MCA_DIVORCE -> McaCompat.sendDivorceRequest(sender, target);
                    case MCA_BREAK_UP -> McaCompat.performBreakUp(sender, target);
                }
                return;
            }

            Entity entity = sender.serverLevel().getEntity(payload.targetUuid());
            if (InteractionTest.isDebugPlayer(entity) && sender.distanceToSqr(entity) <= MAX_INTERACT_DISTANCE_SQR) {
                McaCompat.handleDebugMannequinAction(sender, entity, payload.action());
            }
        });
    }

    public enum Action {
        MCA_DECLARE,
        MCA_ENGAGE,
        MCA_MARRY,
        MCA_PROCREATE,
        MCA_ADOPT_GIRL,
        MCA_ADOPT_BOY,
        MCA_KISS,
        MCA_GIFT_DIAMOND,
        MCA_DIVORCE,
        MCA_BREAK_UP,
        MCA_DEBUG_ADD_POINTS,
        MCA_DEBUG_SUB_POINTS;

        public static Action fromId(int id) {
            Action[] values = values();
            if (id < 0 || id >= values.length) {
                return MCA_MARRY;
            }
            return values[id];
        }
    }
}
